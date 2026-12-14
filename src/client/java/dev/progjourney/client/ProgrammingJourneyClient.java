package dev.progjourney.client;

import dev.progjourney.network.OpenPrintlnEditorPayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

public class ProgrammingJourneyClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		ClientPlayNetworking.registerGlobalReceiver(OpenPrintlnEditorPayload.TYPE, (payload, context) ->
				context.client().setScreenAndShow(new PrintlnEditScreen(payload.pos(), payload.message())));
	}
}
