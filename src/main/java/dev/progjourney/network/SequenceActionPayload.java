package dev.progjourney.network;

import dev.progjourney.ProgrammingJourney;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Client -> server: "set the brick's speed and count, then do {@code action}" (one of the constants below). */
public record SequenceActionPayload(BlockPos pos, int speed, int count, int action) implements CustomPacketPayload {
	public static final int SAVE = 0;
	public static final int RUN = 1;
	public static final int STOP = 2;

	public static final Type<SequenceActionPayload> TYPE = new Type<>(ProgrammingJourney.id("sequence_action"));
	public static final StreamCodec<RegistryFriendlyByteBuf, SequenceActionPayload> CODEC = StreamCodec.composite(
			BlockPos.STREAM_CODEC, SequenceActionPayload::pos,
			ByteBufCodecs.VAR_INT, SequenceActionPayload::speed,
			ByteBufCodecs.VAR_INT, SequenceActionPayload::count,
			ByteBufCodecs.VAR_INT, SequenceActionPayload::action,
			SequenceActionPayload::new);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
