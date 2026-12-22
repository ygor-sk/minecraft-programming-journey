package dev.progjourney.network;

import dev.progjourney.ProgrammingJourney;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Server -> client: "open the screen of the sequence brick at this position".
 *
 * @param loop true for the "forever" brick
 */
public record OpenSequenceScreenPayload(BlockPos pos, int speed, boolean running, boolean loop)
		implements CustomPacketPayload {
	public static final Type<OpenSequenceScreenPayload> TYPE = new Type<>(ProgrammingJourney.id("open_sequence_screen"));
	public static final StreamCodec<RegistryFriendlyByteBuf, OpenSequenceScreenPayload> CODEC = StreamCodec.composite(
			BlockPos.STREAM_CODEC, OpenSequenceScreenPayload::pos,
			ByteBufCodecs.VAR_INT, OpenSequenceScreenPayload::speed,
			ByteBufCodecs.BOOL, OpenSequenceScreenPayload::running,
			ByteBufCodecs.BOOL, OpenSequenceScreenPayload::loop,
			OpenSequenceScreenPayload::new);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
