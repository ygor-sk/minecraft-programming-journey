package dev.progjourney.circuit;

import dev.progjourney.quest.QuestManager;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;

/** Executes bricks. The "console" is the chat of the player who started the program. */
public final class Runner {
	private Runner() {
	}

	/**
	 * Runs {@code print(input)} for the println at {@code pos}.
	 *
	 * @param player who sees the output; may be null (e.g. in tests), then nothing is shown
	 */
	public static void runPrintln(Level level, BlockPos pos, ServerPlayer player) {
		Input input = Circuit.resolveInput(level, pos);
		if (input instanceof Input.Value value) {
			if (player != null) {
				player.sendSystemMessage(Component.translatable("progjourney.console.output")
						.withStyle(ChatFormatting.DARK_GRAY)
						.append(" ").append(Component.literal(value.text()).withStyle(ChatFormatting.WHITE)));
			}
			level.playSound(null, pos, SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.BLOCKS, 1.0f, 1.2f);
			if (player != null) {
				QuestManager.onPrintln(player, value.text());
			}
		} else {
			if (player != null) {
				sendError(player, input.text());
			}
			level.playSound(null, pos, SoundEvents.NOTE_BLOCK_BASS.value(), SoundSource.BLOCKS, 1.0f, 0.6f);
		}
	}

	public static void sendError(ServerPlayer player, String key) {
		player.sendSystemMessage(Component.translatable("progjourney.console.error").withStyle(ChatFormatting.RED)
				.append(" ").append(Component.translatable(key).withStyle(ChatFormatting.WHITE)));
	}
}
