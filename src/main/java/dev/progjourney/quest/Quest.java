package dev.progjourney.quest;

import java.util.List;
import java.util.function.Predicate;
import java.util.function.Supplier;
import net.minecraft.world.item.ItemStack;

/**
 * One step on the journey. The texts are translation keys, see assets/progjourney/lang.
 *
 * @param title    short name shown in the quest log
 * @param task     what the player must do, in kid-friendly words
 * @param solvedBy decides whether a printed message completes the quest
 * @param hint     shown when the player prints something else
 * @param lesson   what the player just learned, shown when the quest is completed
 * @param kit      items handed out when the quest starts
 */
public record Quest(String title, String task, Predicate<String> solvedBy, String hint, String lesson,
		List<Supplier<ItemStack>> kit) {
}
