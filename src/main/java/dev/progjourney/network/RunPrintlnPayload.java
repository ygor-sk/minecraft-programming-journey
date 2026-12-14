package dev.progjourney.network;

import dev.progjourney.ProgrammingJourney;
import dev.progjourney.brick.PrintlnBrickBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Client -> server: "save this message into the brick and run it". */
public record RunPrintlnPayload(BlockPos pos, String message) implements CustomPacketPayload {
	public static final Type<RunPrintlnPayload> TYPE = new Type<>(ProgrammingJourney.id("run_println"));
	public static final StreamCodec<RegistryFriendlyByteBuf, RunPrintlnPayload> CODEC = StreamCodec.composite(
			BlockPos.STREAM_CODEC, RunPrintlnPayload::pos,
			ByteBufCodecs.stringUtf8(PrintlnBrickBlockEntity.MAX_MESSAGE_LENGTH), RunPrintlnPayload::message,
			RunPrintlnPayload::new);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
