package dev.progjourney.client;

import dev.progjourney.network.RunPrintlnPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;

/**
 * Shows the line of code a println brick stands for, with its current input filled in:
 * <pre>print("hello")</pre>
 * The input cannot be edited here: it comes from the String brick on the other end of the connection.
 */
public class PrintlnScreen extends CodeBrickScreen {
	private static final String CODE_BEFORE = "print(";
	private static final String CODE_AFTER = ")";
	private static final String MISSING = "???";

	private final BlockPos pos;
	private final boolean hasValue;
	private final String text;

	public PrintlnScreen(BlockPos pos, boolean hasValue, String text) {
		super(Component.translatable("block.progjourney.println_brick"));
		this.pos = pos;
		this.hasValue = hasValue;
		this.text = text;
	}

	@Override
	protected void init() {
		addRenderableWidget(Button.builder(Component.translatable("progjourney.screen.run"), button -> run())
				.bounds(width / 2 - 104, centerY() + 32, 100, 20).build());
		addRenderableWidget(Button.builder(Component.translatable("progjourney.screen.close"), button -> onClose())
				.bounds(width / 2 + 4, centerY() + 32, 100, 20).build());
	}

	private void run() {
		ClientPlayNetworking.send(new RunPrintlnPayload(pos));
		onClose();
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (event.isConfirmation()) {
			run();
			return true;
		}
		return super.keyPressed(event);
	}

	@Override
	void extractPanel(GuiGraphicsExtractor graphics, int y) {
		String argument = hasValue ? "\"" + text + "\"" : MISSING;
		int total = font.width(CODE_BEFORE) + font.width(argument) + font.width(CODE_AFTER);
		int x = (width - total) / 2;
		graphics.text(font, CODE_BEFORE, x, y, COLOR_KEYWORD);
		x += font.width(CODE_BEFORE);
		graphics.text(font, argument, x, y, hasValue ? COLOR_STRING : COLOR_ERROR);
		x += font.width(argument);
		graphics.text(font, CODE_AFTER, x, y, COLOR_KEYWORD);
	}

	@Override
	Component helpText() {
		return Component.translatable(hasValue ? "progjourney.screen.println.help" : text);
	}

	@Override
	int helpColor() {
		return hasValue ? COLOR_HELP : COLOR_ERROR;
	}
}
