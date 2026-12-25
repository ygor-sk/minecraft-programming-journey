package dev.progjourney.network;

import dev.progjourney.ProgrammingJourney;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Server -> client: "open the screen of the "do" brick at this position".
 *
 * @param mode   the brick's {@link dev.progjourney.brick.DoMode}, as its ordinal
 * @param nested it sits inside another "do" brick, so it cannot be started or stopped by itself
 */
public record OpenSequenceScreenPayload(BlockPos pos, int speed, int count, boolean running, int mode, boolean nested)
		implements CustomPacketPayload {
	public static final Type<OpenSequenceScreenPayload> TYPE = new Type<>(ProgrammingJourney.id("open_sequence_screen"));
	public static final StreamCodec<RegistryFriendlyByteBuf, OpenSequenceScreenPayload> CODEC = StreamCodec.composite(
			BlockPos.STREAM_CODEC, OpenSequenceScreenPayload::pos,
			ByteBufCodecs.VAR_INT, OpenSequenceScreenPayload::speed,
			ByteBufCodecs.VAR_INT, OpenSequenceScreenPayload::count,
			ByteBufCodecs.BOOL, OpenSequenceScreenPayload::running,
			ByteBufCodecs.VAR_INT, OpenSequenceScreenPayload::mode,
			ByteBufCodecs.BOOL, OpenSequenceScreenPayload::nested,
			OpenSequenceScreenPayload::new);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
