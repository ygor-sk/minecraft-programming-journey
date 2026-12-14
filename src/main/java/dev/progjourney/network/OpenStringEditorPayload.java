package dev.progjourney.network;

import dev.progjourney.ProgrammingJourney;
import dev.progjourney.brick.StringBrickBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Server -> client: "open the editor for the String brick at this position". */
public record OpenStringEditorPayload(BlockPos pos, String value) implements CustomPacketPayload {
	public static final Type<OpenStringEditorPayload> TYPE = new Type<>(ProgrammingJourney.id("open_string_editor"));
	public static final StreamCodec<RegistryFriendlyByteBuf, OpenStringEditorPayload> CODEC = StreamCodec.composite(
			BlockPos.STREAM_CODEC, OpenStringEditorPayload::pos,
			ByteBufCodecs.stringUtf8(StringBrickBlockEntity.MAX_LENGTH), OpenStringEditorPayload::value,
			OpenStringEditorPayload::new);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
