package dev.mahdi.excavator.client;

import dev.mahdi.excavator.ControlPayload;
import dev.mahdi.excavator.ExcavatorEntity;
import dev.mahdi.excavator.ExcavatorMod;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.renderer.entity.EntityRenderers;

public class ExcavatorClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, ExcavatorMod.EXCAVATOR, ExcavatorRenderer::new);

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			if (client.player == null || !(client.player.getVehicle() instanceof ExcavatorEntity)) return;
			var keys = client.options;
			int flags = 0;
			if (keys.keyUp.isDown()) flags |= ControlPayload.FORWARD;
			if (keys.keyDown.isDown()) flags |= ControlPayload.BACK;
			if (keys.keyLeft.isDown()) flags |= ControlPayload.LEFT;
			if (keys.keyRight.isDown()) flags |= ControlPayload.RIGHT;
			if (keys.keyJump.isDown()) flags |= ControlPayload.DIG;
			if (keys.keyAttack.isDown()) flags |= ControlPayload.CURL;
			if (keys.keyUse.isDown()) flags |= ControlPayload.DUMP;
			ClientPlayNetworking.send(new ControlPayload(flags));
		});
	}
}
