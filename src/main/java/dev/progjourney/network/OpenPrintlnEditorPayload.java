package dev.progjourney.network;

import dev.progjourney.ProgrammingJourney;
import dev.progjourney.brick.PrintlnBrickBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Server -> client: "open the editor for the println brick at this position". */
public record OpenPrintlnEditorPayload(BlockPos pos, String message) implements CustomPacketPayload {
	public static final Type<OpenPrintlnEditorPayload> TYPE = new Type<>(ProgrammingJourney.id("open_println_editor"));
	public static final StreamCodec<RegistryFriendlyByteBuf, OpenPrintlnEditorPayload> CODEC = StreamCodec.composite(
			BlockPos.STREAM_CODEC, OpenPrintlnEditorPayload::pos,
			ByteBufCodecs.stringUtf8(PrintlnBrickBlockEntity.MAX_MESSAGE_LENGTH), OpenPrintlnEditorPayload::message,
			OpenPrintlnEditorPayload::new);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
