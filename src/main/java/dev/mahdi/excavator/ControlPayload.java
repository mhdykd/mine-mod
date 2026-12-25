package dev.mahdi.excavator;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Client to server: which driving keys are held. */
public record ControlPayload(int flags) implements CustomPacketPayload {
	public static final int FORWARD = 1, BACK = 2, LEFT = 4, RIGHT = 8, DIG = 16, CURL = 32, DUMP = 64;

	public static final CustomPacketPayload.Type<ControlPayload> TYPE =
			new CustomPacketPayload.Type<>(ExcavatorMod.id("control"));
	public static final StreamCodec<RegistryFriendlyByteBuf, ControlPayload> CODEC =
			StreamCodec.composite(ByteBufCodecs.VAR_INT, ControlPayload::flags, ControlPayload::new);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
