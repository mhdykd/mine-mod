package dev.mahdi.excavator;

import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;

/** The vehicle. All movement and digging is decided on the server. */
public class ExcavatorEntity extends Entity {
	public static final int DIG_TIME = 24;

	private static final EntityDataAccessor<Float> TURRET = SynchedEntityData.defineId(ExcavatorEntity.class, EntityDataSerializers.FLOAT);
	private static final EntityDataAccessor<Float> BOOM = SynchedEntityData.defineId(ExcavatorEntity.class, EntityDataSerializers.FLOAT);
	private static final EntityDataAccessor<Float> BUCKET = SynchedEntityData.defineId(ExcavatorEntity.class, EntityDataSerializers.FLOAT);
	private static final EntityDataAccessor<Float> LEFT_TRACK = SynchedEntityData.defineId(ExcavatorEntity.class, EntityDataSerializers.FLOAT);
	private static final EntityDataAccessor<Float> RIGHT_TRACK = SynchedEntityData.defineId(ExcavatorEntity.class, EntityDataSerializers.FLOAT);
	private static final EntityDataAccessor<Integer> DIG = SynchedEntityData.defineId(ExcavatorEntity.class, EntityDataSerializers.INT);

	private final SimpleContainer storage = new SimpleContainer(54) {
		@Override
		public boolean stillValid(Player player) {
			return ExcavatorEntity.this.isAlive() && player.distanceToSqr(ExcavatorEntity.this) < 64.0;
		}
	};

	private int input;
	private int inputAge;

	// Client-side animation values: previous and current tick.
	public float turretO, turretA, boomO, boomA = 35, bucketO, bucketA, digO, digA;
	public float leftO, leftA, rightO, rightA;

	public ExcavatorEntity(EntityType<? extends ExcavatorEntity> type, Level level) {
		super(type, level);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		builder.define(TURRET, 0f);
		builder.define(BOOM, 35f);
		builder.define(BUCKET, 0f);
		builder.define(LEFT_TRACK, 0f);
		builder.define(RIGHT_TRACK, 0f);
		builder.define(DIG, 0);
	}

	public void setInput(int flags) {
		input = flags;
		inputAge = 0;
	}

	private boolean held(int flag) {
		return (input & flag) != 0;
	}

	@Override
	public void tick() {
		super.tick();
		if (level() instanceof ServerLevel serverLevel) {
			serverTick(serverLevel);
		} else {
			clientTick();
		}
	}

	private void clientTick() {
		turretO = turretA;
		turretA += Mth.wrapDegrees(entityData.get(TURRET) - turretA);
		boomO = boomA;
		boomA = entityData.get(BOOM);
		bucketO = bucketA;
		bucketA = entityData.get(BUCKET);
		digO = digA;
		digA = entityData.get(DIG);
		leftO = leftA;
		leftA += entityData.get(LEFT_TRACK);
		rightO = rightA;
		rightA += entityData.get(RIGHT_TRACK);
	}

	private void serverTick(ServerLevel level) {
		Player driver = getFirstPassenger() instanceof Player p ? p : null;
		// Stale or missing input stops the machine.
		if (driver == null || ++inputAge > 10) input = 0;

		float speed = held(ControlPayload.FORWARD) ? 0.15f : held(ControlPayload.BACK) ? -0.09f : 0f;
		float turn = (held(ControlPayload.RIGHT) ? 2.5f : 0f) - (held(ControlPayload.LEFT) ? 2.5f : 0f);
		setYRot(Mth.wrapDegrees(getYRot() + turn));

		Vec3 forward = Vec3.directionFromRotation(0, getYRot());
		double fall = onGround() ? -0.08 : Math.max(getDeltaMovement().y - 0.08, -1.5);
		setDeltaMovement(forward.x * speed, fall, forward.z * speed);
		move(MoverType.SELF, getDeltaMovement());

		entityData.set(LEFT_TRACK, speed + turn * 0.03f);
		entityData.set(RIGHT_TRACK, speed - turn * 0.03f);

		if (driver != null) {
			// Mouse: look sideways to swing the cab, up and down to move boom and arm.
			float turret = entityData.get(TURRET);
			float wanted = Mth.wrapDegrees(driver.getYRot() - getYRot());
			float swing = Math.clamp(Mth.wrapDegrees(wanted - turret), -4f, 4f);
			entityData.set(TURRET, Mth.wrapDegrees(turret + swing));

			float boom = Math.clamp(35f - driver.getXRot() * 0.6f, 5f, 65f);
			entityData.set(BOOM, Mth.approach(entityData.get(BOOM), boom, 2f));

			// Mouse buttons: curl or open the bucket.
			float bucket = entityData.get(BUCKET)
					+ (held(ControlPayload.CURL) ? 4f : 0f) - (held(ControlPayload.DUMP) ? 4f : 0f);
			entityData.set(BUCKET, Math.clamp(bucket, -45f, 70f));
		}

		int dig = entityData.get(DIG);
		if (dig > 0) {
			dig++;
			if (dig == DIG_TIME / 2 && driver != null) dig(level, driver);
			if (dig > DIG_TIME) dig = 0;
		} else if (held(ControlPayload.DIG)) {
			dig = 1;
		}
		entityData.set(DIG, dig);
	}

	/** Digs one 3x3 layer in front of the cab. Looking up or down chooses the layer. */
	private void dig(ServerLevel level, Player driver) {
		if (driver.isSpectator() || !driver.getAbilities().mayBuild) return;

		Direction facing = Direction.fromYRot(getYRot() + entityData.get(TURRET));
		Direction side = facing.getClockWise();
		int height = driver.getXRot() > 20f ? -1 : driver.getXRot() < -20f ? 1 : 0;
		BlockPos center = blockPosition().relative(facing, 4).above(height);

		for (int depth = -1; depth <= 1; depth++) {
			for (int width = -1; width <= 1; width++) {
				breakBlock(level, driver, center.relative(facing, depth).relative(side, width));
			}
		}
		storage.setChanged();
	}

	private void breakBlock(ServerLevel level, Player driver, BlockPos pos) {
		if (!level.isLoaded(pos) || !level.mayInteract(driver, pos)) return;

		BlockState state = level.getBlockState(pos);
		// Skip air, liquids, unbreakable blocks and blocks holding data (chests, spawners...).
		if (state.isAir() || state.getShape(level, pos).isEmpty()) return;
		if (state.getDestroySpeed(level, pos) < 0 || state.hasBlockEntity()) return;

		// Lets claim and protection mods veto the break.
		BlockEntity blockEntity = level.getBlockEntity(pos);
		if (!PlayerBlockBreakEvents.BEFORE.invoker().beforeBlockBreak(level, driver, pos, state, blockEntity)) return;

		var drops = state.getDrops(new LootParams.Builder(level)
				.withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(pos))
				.withParameter(LootContextParams.TOOL, ItemStack.EMPTY));
		// Drops are only collected if this call really removed the block, so nothing is duplicated.
		if (!level.destroyBlock(pos, false, driver)) return;

		for (ItemStack drop : drops) {
			ItemStack left = storage.addItem(drop);
			if (!left.isEmpty()) spawnAtLocation(level, left);
		}
	}

	public void openStorage(Player player) {
		player.openMenu(new SimpleMenuProvider(
				(id, inventory, p) -> ChestMenu.sixRows(id, inventory, storage),
				Component.translatable("container.mahdis_excavator.storage")));
	}

	/** Sneak + punch an empty excavator to pick it up. */
	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
		if (isRemoved() || !(source.getEntity() instanceof Player player) || !player.isShiftKeyDown()
				|| !getPassengers().isEmpty() || !player.getAbilities().mayBuild
				|| !level.mayInteract(player, blockPosition())) {
			return false;
		}
		for (int i = 0; i < storage.getContainerSize(); i++) {
			ItemStack stack = storage.removeItemNoUpdate(i);
			if (!stack.isEmpty()) spawnAtLocation(level, stack);
		}
		if (!player.getAbilities().instabuild) spawnAtLocation(level, new ItemStack(ExcavatorMod.EXCAVATOR_ITEM));
		discard();
		return true;
	}

	@Override
	public boolean isPickable() {
		return !isRemoved();
	}

	@Override
	public float maxUpStep() {
		return 1.0f;
	}

	@Override
	protected boolean canAddPassenger(Entity passenger) {
		return getPassengers().isEmpty() && passenger instanceof Player;
	}

	/** The seat rides inside the cab and swings with it. */
	@Override
	protected Vec3 getPassengerAttachmentPoint(Entity passenger, EntityDimensions dimensions, float scale) {
		float turret = level().isClientSide() ? turretA : entityData.get(TURRET);
		return new Vec3(0.9, 1.9, 0.3).yRot(-(getYRot() + turret) * Mth.DEG_TO_RAD);
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
		ContainerHelper.saveAllItems(output, storage.getItems());
		output.putFloat("turret", entityData.get(TURRET));
		output.putFloat("bucket", entityData.get(BUCKET));
	}

	@Override
	protected void readAdditionalSaveData(ValueInput in) {
		NonNullList<ItemStack> items = NonNullList.withSize(storage.getContainerSize(), ItemStack.EMPTY);
		ContainerHelper.loadAllItems(in, items);
		for (int i = 0; i < items.size(); i++) storage.setItem(i, items.get(i));
		entityData.set(TURRET, in.getFloatOr("turret", 0f));
		entityData.set(BUCKET, in.getFloatOr("bucket", 0f));
	}
}
