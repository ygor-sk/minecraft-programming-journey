package dev.progjourney.network;

import dev.progjourney.ProgrammingJourney;
import dev.progjourney.brick.StringBrickBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Client -> server: "store this text in the String brick". */
public record SetStringValuePayload(BlockPos pos, String value) implements CustomPacketPayload {
	public static final Type<SetStringValuePayload> TYPE = new Type<>(ProgrammingJourney.id("set_string_value"));
	public static final StreamCodec<RegistryFriendlyByteBuf, SetStringValuePayload> CODEC = StreamCodec.composite(
			BlockPos.STREAM_CODEC, SetStringValuePayload::pos,
			ByteBufCodecs.stringUtf8(StringBrickBlockEntity.MAX_LENGTH), SetStringValuePayload::value,
			SetStringValuePayload::new);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
