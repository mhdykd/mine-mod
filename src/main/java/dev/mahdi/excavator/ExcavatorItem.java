package dev.mahdi.excavator;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

public class ExcavatorItem extends Item {
	public ExcavatorItem(Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult useOn(UseOnContext context) {
		Level level = context.getLevel();
		if (level.isClientSide()) return InteractionResult.SUCCESS;

		BlockPos pos = context.getClickedPos().relative(context.getClickedFace());
		Player player = context.getPlayer();
		if (player != null && (!player.getAbilities().mayBuild || !level.mayInteract(player, pos))) {
			return InteractionResult.FAIL;
		}

		ExcavatorEntity excavator = new ExcavatorEntity(ExcavatorMod.EXCAVATOR, level);
		excavator.setPos(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
		if (player != null) excavator.setYRot(player.getYRot());
		if (!level.noCollision(excavator)) return InteractionResult.FAIL;

		level.addFreshEntity(excavator);
		if (player == null || !player.getAbilities().instabuild) context.getItemInHand().shrink(1);
		return InteractionResult.SUCCESS;
	}
}
