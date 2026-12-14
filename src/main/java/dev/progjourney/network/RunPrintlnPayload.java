package dev.progjourney.network;

import dev.progjourney.ProgrammingJourney;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Client -> server: "run the println brick at this position". */
public record RunPrintlnPayload(BlockPos pos) implements CustomPacketPayload {
	public static final Type<RunPrintlnPayload> TYPE = new Type<>(ProgrammingJourney.id("run_println"));
	public static final StreamCodec<RegistryFriendlyByteBuf, RunPrintlnPayload> CODEC = StreamCodec.composite(
			BlockPos.STREAM_CODEC, RunPrintlnPayload::pos,
			RunPrintlnPayload::new);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
