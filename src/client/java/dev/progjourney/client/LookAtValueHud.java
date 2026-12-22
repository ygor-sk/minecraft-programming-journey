package dev.progjourney.client;

import dev.progjourney.ProgrammingJourney;
import dev.progjourney.brick.ModBricks;
import dev.progjourney.circuit.Circuit;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/**
 * When the crosshair points at a code brick, shows its value just below the crosshair:
 * a String shows its text, a connection what it carries, a println what it would print, a sequence its speed.
 */
public final class LookAtValueHud {
	private static final int BACKDROP = 0x90000000;

	/** Recomputed once per tick (not every frame), because following a long wire takes a moment. */
	private static Component current;

	private LookAtValueHud() {
	}

	public static void register() {
		ClientTickEvents.END_CLIENT_TICK.register(client -> current = lookedAtValue(client));
		HudElementRegistry.attachElementAfter(VanillaHudElements.CROSSHAIR, ProgrammingJourney.id("look_at_value"),
				LookAtValueHud::extract);
	}

	private static Component lookedAtValue(Minecraft client) {
		if (client.level == null
				|| !(client.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) {
			return null;
		}
		Level level = client.level;
		BlockPos pos = hit.getBlockPos();
		BlockState state = level.getBlockState(pos);
		if (state.is(ModBricks.CONNECTION_BRICK)) {
			return Circuit.connectionValue(level, pos);
		}
		if (state.is(ModBricks.STRING_BRICK)) {
			return Circuit.stringBrickValue(level, pos);
		}
		if (state.is(ModBricks.PRINTLN_BRICK)) {
			return Circuit.printlnValue(level, pos);
		}
		if (Circuit.isSequence(state)) {
			return Circuit.sequenceValue(level, pos);
		}
		return null;
	}

	private static void extract(GuiGraphicsExtractor graphics) {
		Component text = current;
		if (text == null) {
			return;
		}
		Minecraft client = Minecraft.getInstance();
		int width = client.font.width(text);
		int x = (graphics.guiWidth() - width) / 2;
		int y = graphics.guiHeight() / 2 + 12;
		graphics.fill(x - 3, y - 2, x + width + 3, y + 10, BACKDROP);
		graphics.text(client.font, text, x, y, 0xFFFFFFFF);
	}
}
