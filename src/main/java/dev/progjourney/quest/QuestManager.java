package dev.progjourney.quest;

import com.mojang.serialization.Codec;
import dev.progjourney.ModSounds;
import dev.progjourney.ProgrammingJourney;
import java.util.function.Supplier;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSoundEntityPacket;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;

/** Tracks which quest each player is on and reacts to what their bricks do. */
public final class QuestManager {
	/** Index into {@link Quests#ALL}. Unset = player has never started the journey. Saved with the player. */
	public static final AttachmentType<Integer> QUEST_INDEX = AttachmentRegistry.create(
			ProgrammingJourney.id("quest_index"), builder -> builder.persistent(Codec.INT).copyOnDeath());

	private static final int XP_REWARD = 50;

	private QuestManager() {
	}

	public static void register() {
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> onJoin(handler.player));

		CommandRegistrationCallback.EVENT.register((dispatcher, buildContext, selection) -> dispatcher.register(
				Commands.literal("quest")
						.executes(ctx -> {
							showCurrentQuest(ctx.getSource().getPlayerOrException());
							return 1;
						})
						.then(Commands.literal("restart").executes(ctx -> {
							ServerPlayer player = ctx.getSource().getPlayerOrException();
							player.removeAttached(QUEST_INDEX);
							onJoin(player);
							return 1;
						}))));
	}

	private static void onJoin(ServerPlayer player) {
		Integer index = player.getAttached(QUEST_INDEX);
		if (index == null) {
			player.sendSystemMessage(Component.translatable("progjourney.quest.welcome")
					.withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
			playVoice(player, ModSounds.WELCOME);
			startQuest(player, 0);
		} else {
			showCurrentQuest(player);
		}
	}

	private static void startQuest(ServerPlayer player, int index) {
		player.setAttached(QUEST_INDEX, index);
		if (index >= Quests.ALL.size()) {
			player.sendSystemMessage(Component.translatable("progjourney.quest.finished_all")
					.withStyle(ChatFormatting.GOLD));
			return;
		}
		Quest quest = Quests.ALL.get(index);
		for (Supplier<ItemStack> item : quest.kit()) {
			player.getInventory().add(item.get());
		}
		player.sendSystemMessage(Component.translatable("progjourney.quest.new",
				Component.translatable(quest.title()).withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD))
				.withStyle(ChatFormatting.YELLOW));
		showCurrentQuest(player);
	}

	/** Plays a voice line that only this player hears, following them as they move. */
	private static void playVoice(ServerPlayer player, Holder<SoundEvent> voice) {
		player.connection.send(new ClientboundSoundEntityPacket(voice, SoundSource.VOICE, player, 1.0f, 1.0f,
				player.getRandom().nextLong()));
	}

	public static void showCurrentQuest(ServerPlayer player) {
		int index = player.getAttachedOrElse(QUEST_INDEX, 0);
		if (index >= Quests.ALL.size()) {
			player.sendSystemMessage(Component.translatable("progjourney.quest.all_done")
					.withStyle(ChatFormatting.GOLD));
			return;
		}
		Quest quest = Quests.ALL.get(index);
		player.sendSystemMessage(Component.translatable("progjourney.quest.current", index + 1,
				Component.translatable(quest.title()).withStyle(ChatFormatting.AQUA))
				.withStyle(ChatFormatting.YELLOW));
		player.sendSystemMessage(Component.literal("  ").append(Component.translatable(quest.task())).withStyle(ChatFormatting.GRAY));
	}

	/** Called every time a println brick runs. */
	public static void onPrintln(ServerPlayer player, String message) {
		int index = player.getAttachedOrElse(QUEST_INDEX, 0);
		if (index >= Quests.ALL.size()) {
			return;
		}
		Quest quest = Quests.ALL.get(index);
		if (quest.solvedBy().test(message)) {
			completeQuest(player, index, quest);
		} else {
			player.sendSystemMessage(Component.translatable("progjourney.quest.not_quite").withStyle(ChatFormatting.RED)
					.append(" ").append(Component.translatable(quest.hint()).withStyle(ChatFormatting.GRAY)));
		}
	}

	private static void completeQuest(ServerPlayer player, int index, Quest quest) {
		player.connection.send(new ClientboundSetTitleTextPacket(
				Component.translatable("progjourney.quest.complete").withStyle(ChatFormatting.GOLD)));
		player.connection.send(new ClientboundSetSubtitleTextPacket(
				Component.translatable(quest.title()).withStyle(ChatFormatting.AQUA)));
		player.level().playSound(null, player.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE.value(),
				SoundSource.PLAYERS, 1.0f, 1.0f);
		player.giveExperiencePoints(XP_REWARD);
		player.sendSystemMessage(Component.translatable(quest.lesson()).withStyle(ChatFormatting.GREEN));
		startQuest(player, index + 1);
	}
}
