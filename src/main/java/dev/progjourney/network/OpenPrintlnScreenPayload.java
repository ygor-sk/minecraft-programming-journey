package dev.progjourney.network;

import dev.progjourney.ProgrammingJourney;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Server -> client: "show the println brick at this position".
 *
 * @param hasValue true when {@code text} is the value to print, false when it explains what is wrong
 */
public record OpenPrintlnScreenPayload(BlockPos pos, boolean hasValue, String text) implements CustomPacketPayload {
	public static final Type<OpenPrintlnScreenPayload> TYPE = new Type<>(ProgrammingJourney.id("open_println_screen"));
	public static final StreamCodec<RegistryFriendlyByteBuf, OpenPrintlnScreenPayload> CODEC = StreamCodec.composite(
			BlockPos.STREAM_CODEC, OpenPrintlnScreenPayload::pos,
			ByteBufCodecs.BOOL, OpenPrintlnScreenPayload::hasValue,
			ByteBufCodecs.stringUtf8(256), OpenPrintlnScreenPayload::text,
			OpenPrintlnScreenPayload::new);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
