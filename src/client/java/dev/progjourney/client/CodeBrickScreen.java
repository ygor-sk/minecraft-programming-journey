package dev.progjourney.client;

import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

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
	private static final int HELP_WIDTH = PANEL_WIDTH - 20;
	private static final int HELP_LINE_HEIGHT = 11;

	CodeBrickScreen(Component title) {
		super(title);
	}

	int centerY() {
		return height / 2 - 10;
	}

	/** Extra panel height below the code line, for screens with more rows. */
	int extraHeight() {
		return 0;
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics) {
		int left = (width - PANEL_WIDTH) / 2;
		int right = left + PANEL_WIDTH;
		int y = centerY();
		int bottom = y + 22 + extraHeight();
		// Long help wraps; the panel grows upwards, so everything below the help stays in place.
		List<FormattedCharSequence> helpLines = font.split(helpText(), HELP_WIDTH);
		int helpY = y - 24 - Math.max(0, helpLines.size() - 1) * HELP_LINE_HEIGHT;
		graphics.fill(left - 1, helpY - 21, right + 1, bottom + 1, COLOR_PANEL_BORDER);
		graphics.fill(left, helpY - 20, right, bottom, COLOR_PANEL);
		graphics.centeredText(font, title, width / 2, helpY - 14, COLOR_TITLE);
		for (FormattedCharSequence line : helpLines) {
			graphics.centeredText(font, line, width / 2, helpY, helpColor());
			helpY += HELP_LINE_HEIGHT;
		}
		extractPanel(graphics, y);
		super.extractRenderState(graphics);
	}

	/** The explanation (or error) under the title; it wraps when it is too long for one line. */
	abstract Component helpText();

	int helpColor() {
		return COLOR_HELP;
	}

	/** Draws the brick-specific text inside the panel; {@code y} is the code line. */
	abstract void extractPanel(GuiGraphicsExtractor graphics, int y);

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
