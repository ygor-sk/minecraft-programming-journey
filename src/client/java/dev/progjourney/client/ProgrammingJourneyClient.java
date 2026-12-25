package dev.progjourney.client;

import dev.progjourney.brick.DoMode;
import dev.progjourney.network.OpenPrintlnScreenPayload;
import dev.progjourney.network.OpenSequenceScreenPayload;
import dev.progjourney.network.OpenStringEditorPayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;

public class ProgrammingJourneyClient implements ClientModInitializer {
	/** Minecraft's own default for "Text Background Opacity". */
	private static final double DEFAULT_CHAT_BACKGROUND = 0.5;

	@Override
	public void onInitializeClient() {
		LookAtValueHud.register();
		ClientLifecycleEvents.CLIENT_STARTED.register(ProgrammingJourneyClient::clearChatBackground);
		ClientPlayNetworking.registerGlobalReceiver(OpenPrintlnScreenPayload.TYPE, (payload, context) ->
				context.client().setScreenAndShow(
						new PrintlnScreen(payload.pos(), payload.hasValue(), payload.text())));
		ClientPlayNetworking.registerGlobalReceiver(OpenStringEditorPayload.TYPE, (payload, context) ->
				context.client().setScreenAndShow(new StringEditScreen(payload.pos(), payload.value())));
		ClientPlayNetworking.registerGlobalReceiver(OpenSequenceScreenPayload.TYPE, (payload, context) ->
				context.client().setScreenAndShow(new SequenceScreen(payload.pos(), payload.speed(),
						payload.count(), payload.running(), DoMode.values()[payload.mode()],
						payload.nested())));
	}

	/**
	 * The console prints to the chat, whose dark background would hide the bricks behind it.
	 * Makes it fully transparent, unless the player has picked an opacity of their own.
	 */
	private static void clearChatBackground(Minecraft client) {
		if (client.options.textBackgroundOpacity().get() == DEFAULT_CHAT_BACKGROUND) {
			client.options.textBackgroundOpacity().set(0.0);
			client.options.save();
		}
	}
}
