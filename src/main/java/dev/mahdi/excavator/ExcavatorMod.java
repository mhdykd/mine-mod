package dev.mahdi.excavator;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;

public class ExcavatorMod implements ModInitializer {
	public static final String MOD_ID = "mahdis_excavator";

	private static final ResourceKey<EntityType<?>> ENTITY_KEY = ResourceKey.create(Registries.ENTITY_TYPE, id("excavator"));
	private static final ResourceKey<Item> ITEM_KEY = ResourceKey.create(Registries.ITEM, id("excavator"));

	public static final EntityType<ExcavatorEntity> EXCAVATOR = Registry.register(BuiltInRegistries.ENTITY_TYPE, ENTITY_KEY,
			EntityType.Builder.<ExcavatorEntity>of(ExcavatorEntity::new, MobCategory.MISC)
					.sized(3.0f, 3.0f)
					.clientTrackingRange(10)
					.updateInterval(1)
					.build(ENTITY_KEY));

	public static final Item EXCAVATOR_ITEM = Registry.register(BuiltInRegistries.ITEM, ITEM_KEY,
			new ExcavatorItem(new Item.Properties().setId(ITEM_KEY).stacksTo(1)));

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}

	private static boolean driving(Player player) {
		return player.getVehicle() instanceof ExcavatorEntity;
	}

	@Override
	public void onInitialize() {
		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.TOOLS_AND_UTILITIES)
				.register(output -> output.accept(EXCAVATOR_ITEM));

		PayloadTypeRegistry.serverboundPlay().register(ControlPayload.TYPE, ControlPayload.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(ControlPayload.TYPE, (payload, context) -> {
			// Only the seated driver may control a vehicle.
			if (context.player().getVehicle() instanceof ExcavatorEntity excavator
					&& excavator.getFirstPassenger() == context.player()) {
				excavator.setInput(payload.flags());
			}
		});

		// The mouse buttons move the bucket while driving, so block their normal actions.
		AttackBlockCallback.EVENT.register((player, level, hand, pos, side) ->
				driving(player) ? InteractionResult.FAIL : InteractionResult.PASS);
		AttackEntityCallback.EVENT.register((player, level, hand, entity, hit) ->
				driving(player) ? InteractionResult.FAIL : InteractionResult.PASS);
		UseBlockCallback.EVENT.register((player, level, hand, hit) ->
				driving(player) ? InteractionResult.FAIL : InteractionResult.PASS);
		UseItemCallback.EVENT.register((player, level, hand) ->
				driving(player) ? InteractionResult.FAIL : InteractionResult.PASS);

		// Right-click to drive; sneak + right-click to open the storage.
		UseEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
			if (!(entity instanceof ExcavatorEntity excavator) || player.isSpectator()
					|| hand != InteractionHand.MAIN_HAND) {
				return InteractionResult.PASS;
			}
			if (!level.isClientSide()) {
				if (player.isShiftKeyDown()) {
					excavator.openStorage(player);
				} else if (excavator.getPassengers().isEmpty()) {
					player.startRiding(excavator);
				}
			}
			return InteractionResult.SUCCESS;
		});
	}
}
