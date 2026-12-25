package dev.progjourney.network;

import dev.progjourney.brick.ModBricks;
import dev.progjourney.brick.SequenceBrickBlockEntity;
import dev.progjourney.brick.StringBrickBlockEntity;
import dev.progjourney.circuit.Runner;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;

public final class ModNetworking {
	private static final double MAX_REACH = 8.0;

	private ModNetworking() {
	}

	public static void register() {
		PayloadTypeRegistry.clientboundPlay().register(OpenPrintlnScreenPayload.TYPE, OpenPrintlnScreenPayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(OpenStringEditorPayload.TYPE, OpenStringEditorPayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(OpenSequenceScreenPayload.TYPE, OpenSequenceScreenPayload.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(RunPrintlnPayload.TYPE, RunPrintlnPayload.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(SetStringValuePayload.TYPE, SetStringValuePayload.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(SequenceActionPayload.TYPE, SequenceActionPayload.CODEC);

		ServerPlayNetworking.registerGlobalReceiver(RunPrintlnPayload.TYPE, (payload, context) -> {
			ServerPlayer player = context.player();
			BlockPos pos = payload.pos();
			if (inReach(player, pos) && player.level().getBlockState(pos).is(ModBricks.PRINTLN_BRICK)) {
				Runner.runPrintln(player.level(), pos, player);
			}
		});

		ServerPlayNetworking.registerGlobalReceiver(SetStringValuePayload.TYPE, (payload, context) -> {
			ServerPlayer player = context.player();
			if (inReach(player, payload.pos())
					&& player.level().getBlockEntity(payload.pos()) instanceof StringBrickBlockEntity brick) {
				brick.setValue(payload.value());
			}
		});

		ServerPlayNetworking.registerGlobalReceiver(SequenceActionPayload.TYPE, (payload, context) -> {
			ServerPlayer player = context.player();
			if (inReach(player, payload.pos())
					&& player.level().getBlockEntity(payload.pos()) instanceof SequenceBrickBlockEntity brick) {
				brick.setSpeed(payload.speed());
				brick.setCount(payload.count());
				switch (payload.action()) {
					case SequenceActionPayload.RUN -> brick.start(player);
					case SequenceActionPayload.STOP -> brick.stop();
					default -> {
					}
				}
			}
		});
	}

	/** Never trust the client: the brick must be close to the player. */
	private static boolean inReach(ServerPlayer player, BlockPos pos) {
		return pos.closerToCenterThan(player.position(), MAX_REACH);
	}
}
