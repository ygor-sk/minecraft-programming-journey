package dev.progjourney.client;

import dev.progjourney.brick.StringBrickBlockEntity;
import dev.progjourney.network.SetStringValuePayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;

/** Editor for a String brick: {@code "[ text box ]"}. */
public class StringEditScreen extends CodeBrickScreen {
	private static final int BOX_WIDTH = 160;

	private final BlockPos pos;
	private final String initialValue;
	private EditBox valueBox;

	public StringEditScreen(BlockPos pos, String value) {
		super(Component.translatable("block.progjourney.string_brick"));
		this.pos = pos;
		this.initialValue = value;
	}

	private int boxX() {
		return (width - BOX_WIDTH) / 2;
	}

	@Override
	protected void init() {
		valueBox = new EditBox(font, boxX(), centerY() - 6, BOX_WIDTH, 20, Component.translatable("progjourney.screen.string.box"));
		valueBox.setMaxLength(StringBrickBlockEntity.MAX_LENGTH);
		valueBox.setValue(initialValue);
		valueBox.setHint(Component.translatable("progjourney.screen.string.hint"));
		addRenderableWidget(valueBox);
		setInitialFocus(valueBox);

		addRenderableWidget(Button.builder(Component.translatable("progjourney.screen.save"), button -> save())
				.bounds(width / 2 - 104, centerY() + 32, 100, 20).build());
		addRenderableWidget(Button.builder(Component.translatable("progjourney.screen.close"), button -> onClose())
				.bounds(width / 2 + 4, centerY() + 32, 100, 20).build());
	}

	private void save() {
		ClientPlayNetworking.send(new SetStringValuePayload(pos, valueBox.getValue()));
		onClose();
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (event.isConfirmation()) {
			save();
			return true;
		}
		return super.keyPressed(event);
	}

	@Override
	void extractPanel(GuiGraphicsExtractor graphics, int y) {
		graphics.centeredText(font, Component.translatable("progjourney.screen.string.help"), width / 2, y - 24, COLOR_HELP);
		graphics.text(font, "\"", boxX() - 8, y, COLOR_STRING);
		graphics.text(font, "\"", boxX() + BOX_WIDTH + 4, y, COLOR_STRING);
	}
}
