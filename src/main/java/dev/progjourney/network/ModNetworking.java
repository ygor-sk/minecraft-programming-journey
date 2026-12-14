package dev.progjourney.network;

import dev.progjourney.brick.PrintlnBrickBlockEntity;
import dev.progjourney.quest.QuestManager;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

public final class ModNetworking {
	private static final double MAX_EDIT_DISTANCE = 8.0;

	private ModNetworking() {
	}

	public static void register() {
		PayloadTypeRegistry.clientboundPlay().register(OpenPrintlnEditorPayload.TYPE, OpenPrintlnEditorPayload.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(RunPrintlnPayload.TYPE, RunPrintlnPayload.CODEC);

		ServerPlayNetworking.registerGlobalReceiver(RunPrintlnPayload.TYPE, (payload, context) -> {
			ServerPlayer player = context.player();
			// Never trust the client: the brick must exist and be close by.
			if (!payload.pos().closerToCenterThan(player.position(), MAX_EDIT_DISTANCE)) {
				return;
			}
			if (!(player.level().getBlockEntity(payload.pos()) instanceof PrintlnBrickBlockEntity brick)) {
				return;
			}
			String message = payload.message();
			brick.setMessage(message);
			runPrintln(player, brick, message);
		});
	}

	/** "Executes" System.out.println(message): the console is the player's chat. */
	private static void runPrintln(ServerPlayer player, PrintlnBrickBlockEntity brick, String message) {
		player.sendSystemMessage(Component.literal("[Console] ").withStyle(ChatFormatting.DARK_GRAY)
				.append(Component.literal(message).withStyle(ChatFormatting.WHITE)));
		player.level().playSound(null, brick.getBlockPos(), SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.BLOCKS,
				1.0f, 1.2f);
		QuestManager.onPrintln(player, message);
	}
}
