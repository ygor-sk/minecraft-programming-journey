package dev.progjourney.quest;

import dev.progjourney.brick.ModBricks;
import java.util.List;
import java.util.Locale;
import net.minecraft.world.item.ItemStack;

/** The quest line, in order. Add new quests to the end of {@link #ALL}. */
public final class Quests {
	public static final Quest HELLO_WORLD = new Quest(
			"Hello, World!",
			"Place the println brick, right-click it and make it print: hello",
			message -> normalize(message).equals("hello"),
			"Type exactly hello into the brick, then press Run.",
			"You wrote your first program! Real programmers start with exactly this: System.out.println(\"hello\");",
			List.of(() -> new ItemStack(ModBricks.PRINTLN_BRICK)));

	public static final List<Quest> ALL = List.of(HELLO_WORLD);

	private Quests() {
	}

	/** Be kind to beginners: ignore case, spaces around the text and quotes they may have typed. */
	static String normalize(String message) {
		String s = message.strip();
		if (s.length() >= 2 && s.startsWith("\"") && s.endsWith("\"")) {
			s = s.substring(1, s.length() - 1).strip();
		}
		return s.toLowerCase(Locale.ROOT);
	}
}
