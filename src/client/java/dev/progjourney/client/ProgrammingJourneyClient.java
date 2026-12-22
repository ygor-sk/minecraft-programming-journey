package dev.progjourney.client;

import dev.progjourney.network.OpenPrintlnScreenPayload;
import dev.progjourney.network.OpenSequenceScreenPayload;
import dev.progjourney.network.OpenStringEditorPayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

public class ProgrammingJourneyClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		LookAtValueHud.register();
		ClientPlayNetworking.registerGlobalReceiver(OpenPrintlnScreenPayload.TYPE, (payload, context) ->
				context.client().setScreenAndShow(
						new PrintlnScreen(payload.pos(), payload.hasValue(), payload.text())));
		ClientPlayNetworking.registerGlobalReceiver(OpenStringEditorPayload.TYPE, (payload, context) ->
				context.client().setScreenAndShow(new StringEditScreen(payload.pos(), payload.value())));
		ClientPlayNetworking.registerGlobalReceiver(OpenSequenceScreenPayload.TYPE, (payload, context) ->
				context.client().setScreenAndShow(new SequenceScreen(payload.pos(), payload.speed(), payload.running(), payload.loop())));
	}
}
