package dev.progjourney.network;

import dev.progjourney.brick.ModBricks;
import dev.progjourney.brick.StringBrickBlockEntity;
import dev.progjourney.circuit.Circuit;
import dev.progjourney.circuit.Input;
import dev.progjourney.quest.QuestManager;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

public final class ModNetworking {
	private static final double MAX_REACH = 8.0;

	private ModNetworking() {
	}

	public static void register() {
		PayloadTypeRegistry.clientboundPlay().register(OpenPrintlnScreenPayload.TYPE, OpenPrintlnScreenPayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(OpenStringEditorPayload.TYPE, OpenStringEditorPayload.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(RunPrintlnPayload.TYPE, RunPrintlnPayload.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(SetStringValuePayload.TYPE, SetStringValuePayload.CODEC);

		ServerPlayNetworking.registerGlobalReceiver(RunPrintlnPayload.TYPE, (payload, context) -> {
			ServerPlayer player = context.player();
			BlockPos pos = payload.pos();
			if (inReach(player, pos) && player.level().getBlockState(pos).is(ModBricks.PRINTLN_BRICK)) {
				runPrintln(player, pos);
			}
		});

		ServerPlayNetworking.registerGlobalReceiver(SetStringValuePayload.TYPE, (payload, context) -> {
			ServerPlayer player = context.player();
			if (inReach(player, payload.pos())
					&& player.level().getBlockEntity(payload.pos()) instanceof StringBrickBlockEntity brick) {
				brick.setValue(payload.value());
			}
		});
	}

	/** Never trust the client: the brick must be close to the player. */
	private static boolean inReach(ServerPlayer player, BlockPos pos) {
		return pos.closerToCenterThan(player.position(), MAX_REACH);
	}

	/** "Executes" System.out.println(input): the console is the player's chat. */
	private static void runPrintln(ServerPlayer player, BlockPos pos) {
		Input input = Circuit.resolveInput(player.level(), pos);
		if (input instanceof Input.Value value) {
			player.sendSystemMessage(Component.literal("[Console] ").withStyle(ChatFormatting.DARK_GRAY)
					.append(Component.literal(value.text()).withStyle(ChatFormatting.WHITE)));
			player.level().playSound(null, pos, SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.BLOCKS, 1.0f, 1.2f);
			QuestManager.onPrintln(player, value.text());
		} else {
			player.sendSystemMessage(Component.literal("[Error] ").withStyle(ChatFormatting.RED)
					.append(Component.literal(input.text()).withStyle(ChatFormatting.WHITE)));
			player.level().playSound(null, pos, SoundEvents.NOTE_BLOCK_BASS.value(), SoundSource.BLOCKS, 1.0f, 0.6f);
		}
	}
}
