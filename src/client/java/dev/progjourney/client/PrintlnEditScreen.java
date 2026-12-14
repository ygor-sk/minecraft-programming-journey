package dev.progjourney.client;

import dev.progjourney.brick.PrintlnBrickBlockEntity;
import dev.progjourney.network.RunPrintlnPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;

/**
 * The code editor for a println brick. It shows the line of Java the brick represents,
 * with a text box where the message goes:
 *
 * <pre>System.out.println("[ hello ]");</pre>
 */
public class PrintlnEditScreen extends Screen {
	private static final String CODE_BEFORE = "System.out.println(\"";
	private static final String CODE_AFTER = "\");";

	private static final int COLOR_CODE = 0xFFCC7832;
	private static final int COLOR_HELP = 0xFFAAAAAA;
	private static final int COLOR_PANEL = 0xE01E1F22;
	private static final int COLOR_PANEL_BORDER = 0xFF4E5157;
	private static final int BOX_WIDTH = 120;

	private final BlockPos pos;
	private final String initialMessage;
	private EditBox messageBox;

	public PrintlnEditScreen(BlockPos pos, String message) {
		super(Component.literal("println brick"));
		this.pos = pos;
		this.initialMessage = message;
	}

	private int codeLineX() {
		int total = font.width(CODE_BEFORE) + BOX_WIDTH + font.width(CODE_AFTER);
		return (width - total) / 2;
	}

	private int codeLineY() {
		return height / 2 - 10;
	}

	@Override
	protected void init() {
		int boxX = codeLineX() + font.width(CODE_BEFORE);
		messageBox = new EditBox(font, boxX, codeLineY() - 6, BOX_WIDTH, 20, Component.literal("message"));
		messageBox.setMaxLength(PrintlnBrickBlockEntity.MAX_MESSAGE_LENGTH);
		messageBox.setValue(initialMessage);
		messageBox.setHint(Component.literal("your message"));
		addRenderableWidget(messageBox);
		setInitialFocus(messageBox);

		addRenderableWidget(Button.builder(Component.literal("▶ Run"), button -> run())
				.bounds(width / 2 - 104, codeLineY() + 30, 100, 20).build());
		addRenderableWidget(Button.builder(Component.literal("Cancel"), button -> onClose())
				.bounds(width / 2 + 4, codeLineY() + 30, 100, 20).build());
	}

	private void run() {
		ClientPlayNetworking.send(new RunPrintlnPayload(pos, messageBox.getValue()));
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
	public void extractRenderState(GuiGraphicsExtractor graphics) {
		int x = codeLineX();
		int y = codeLineY();
		int panelLeft = x - 12;
		int panelRight = width - x + 12;
		graphics.fill(panelLeft - 1, y - 45, panelRight + 1, y + 21, COLOR_PANEL_BORDER);
		graphics.fill(panelLeft, y - 44, panelRight, y + 20, COLOR_PANEL);

		graphics.centeredText(font, title, width / 2, y - 38, 0xFFFFFFFF);
		graphics.centeredText(font, "What should this brick print?", width / 2, y - 24, COLOR_HELP);
		graphics.text(font, CODE_BEFORE, x, y, COLOR_CODE);
		graphics.text(font, CODE_AFTER, x + font.width(CODE_BEFORE) + BOX_WIDTH + 2, y, COLOR_CODE);

		super.extractRenderState(graphics);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
