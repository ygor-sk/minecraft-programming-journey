package dev.progjourney;

import dev.progjourney.brick.ModBricks;
import dev.progjourney.network.ModNetworking;
import dev.progjourney.quest.QuestManager;
import net.fabricmc.api.ModInitializer;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ProgrammingJourney implements ModInitializer {
	public static final String MOD_ID = "progjourney";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}

	@Override
	public void onInitialize() {
		ModSounds.register();
		ModBricks.register();
		ModNetworking.register();
		QuestManager.register();
		LOGGER.info("Programming Journey loaded. Hello, world!");
	}
}
