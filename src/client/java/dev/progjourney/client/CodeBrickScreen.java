package dev.progjourney.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Common look for brick screens: a dark "code editor" panel in the middle of the screen. */
abstract class CodeBrickScreen extends Screen {
	static final int COLOR_KEYWORD = 0xFFCC7832;
	static final int COLOR_STRING = 0xFF6A8759;
	static final int COLOR_ERROR = 0xFFFF6B68;
	static final int COLOR_HELP = 0xFFAAAAAA;
	static final int COLOR_TITLE = 0xFFFFFFFF;
	private static final int COLOR_PANEL = 0xE01E1F22;
	private static final int COLOR_PANEL_BORDER = 0xFF4E5157;
	static final int PANEL_WIDTH = 280;

	CodeBrickScreen(Component title) {
		super(title);
	}

	int centerY() {
		return height / 2 - 10;
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics) {
		int left = (width - PANEL_WIDTH) / 2;
		int right = left + PANEL_WIDTH;
		int y = centerY();
		graphics.fill(left - 1, y - 45, right + 1, y + 23, COLOR_PANEL_BORDER);
		graphics.fill(left, y - 44, right, y + 22, COLOR_PANEL);
		graphics.centeredText(font, title, width / 2, y - 38, COLOR_TITLE);
		extractPanel(graphics, y);
		super.extractRenderState(graphics);
	}

	/** Draws the brick-specific text inside the panel; {@code y} is the code line. */
	abstract void extractPanel(GuiGraphicsExtractor graphics, int y);

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
