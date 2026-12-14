package dev.progjourney;

import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

/** Sounds and voice lines. The audio files live in assets/progjourney/sounds, listed in sounds.json. */
public final class ModSounds {
	/** "Vitaj vo svete programovania. Dokážeš splniť všetky úlohy?" (Slovak, generated with Piper). */
	public static final Holder<SoundEvent> WELCOME = register("welcome");

	private ModSounds() {
	}

	private static Holder<SoundEvent> register(String name) {
		Identifier id = ProgrammingJourney.id(name);
		return Registry.registerForHolder(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id));
	}

	public static void register() {
		// The static fields above do the registering; calling this makes sure the class is loaded.
	}
}
