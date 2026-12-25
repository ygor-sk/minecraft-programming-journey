package dev.progjourney.client;

import dev.progjourney.brick.DoMode;
import dev.progjourney.brick.SequenceBrickBlockEntity;
import dev.progjourney.network.SequenceActionPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;

/**
 * Screen of a "do" brick: set the speed (1 to 10), for "do n times" also the count (1 to 10),
 * then start it, or stop it when it is already running. A nested brick (inside another "do" brick's
 * line) only has its settings: it runs when the brick above gets to it.
 */
public class SequenceScreen extends CodeBrickScreen {
	/** Vertical distance between the speed row and the count row. */
	private static final int ROW_HEIGHT = 24;

	private final BlockPos pos;
	private final int initialSpeed;
	private final int initialCount;
	private final boolean running;
	private final DoMode mode;
	private final boolean nested;
	private int speed;
	private int count;
	private boolean sent;

	public SequenceScreen(BlockPos pos, int speed, int count, boolean running, DoMode mode, boolean nested) {
		super(Component.translatable(switch (mode) {
			case ONCE -> "block.progjourney.sequence_brick";
			case TIMES -> "block.progjourney.repeat_brick";
			case FOREVER -> "block.progjourney.loop_brick";
		}));
		this.pos = pos;
		this.initialSpeed = speed;
		this.initialCount = count;
		this.speed = speed;
		this.count = count;
		this.running = running;
		this.mode = mode;
		this.nested = nested;
	}

	@Override
	int extraHeight() {
		return mode == DoMode.TIMES ? ROW_HEIGHT : 0;
	}

	/** A "−  value  +" setting centered at {@code x}. */
	private void addStepper(int x, int y, Runnable minus, Runnable plus) {
		addRenderableWidget(Button.builder(Component.literal("−"), button -> minus.run())
				.bounds(x - 62, y - 6, 20, 20).build());
		addRenderableWidget(Button.builder(Component.literal("+"), button -> plus.run())
				.bounds(x + 42, y - 6, 20, 20).build());
	}

	@Override
	protected void init() {
		int y = centerY();
		addStepper(width / 2, y, () -> changeSpeed(-1), () -> changeSpeed(1));
		if (mode == DoMode.TIMES) {
			addStepper(width / 2, y + ROW_HEIGHT, () -> changeCount(-1), () -> changeCount(1));
		}
		int buttonsY = y + 32 + extraHeight();

		Component mainLabel = Component.translatable(running ? "progjourney.screen.stop" : "progjourney.screen.run");
		Button main = addRenderableWidget(Button.builder(mainLabel, button -> runOrStop())
				.bounds(width / 2 - 104, buttonsY, 100, 20).build());
		main.active = !nested;
		addRenderableWidget(Button.builder(Component.translatable("progjourney.screen.close"), button -> onClose())
				.bounds(width / 2 + 4, buttonsY, 100, 20).build());
	}

	private void changeSpeed(int delta) {
		speed = Math.clamp(speed + delta, SequenceBrickBlockEntity.MIN_SPEED, SequenceBrickBlockEntity.MAX_SPEED);
	}

	private void changeCount(int delta) {
		count = Math.clamp(count + delta, SequenceBrickBlockEntity.MIN_COUNT, SequenceBrickBlockEntity.MAX_COUNT);
	}

	private void send(int action) {
		ClientPlayNetworking.send(new SequenceActionPayload(pos, speed, count, action));
		sent = true;
	}

	private void runOrStop() {
		send(running ? SequenceActionPayload.STOP : SequenceActionPayload.RUN);
		onClose();
	}

	@Override
	public void onClose() {
		// Closing keeps changed settings.
		if (!sent && (speed != initialSpeed || count != initialCount)) {
			send(SequenceActionPayload.SAVE);
		}
		super.onClose();
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (event.isConfirmation()) {
			if (nested) {
				onClose();
			} else {
				runOrStop();
			}
			return true;
		}
		return super.keyPressed(event);
	}

	@Override
	Component helpText() {
		String help = nested ? "progjourney.screen.do.nested" : running ? "progjourney.screen.sequence.running" : switch (mode) {
			case ONCE -> "progjourney.screen.sequence.help";
			case TIMES -> "progjourney.screen.repeat.help";
			case FOREVER -> "progjourney.screen.loop.help";
		};
		return Component.translatable(help);
	}

	@Override
	void extractPanel(GuiGraphicsExtractor graphics, int y) {
		graphics.centeredText(font, Component.translatable("progjourney.screen.sequence.speed", speed), width / 2, y,
				COLOR_KEYWORD);
		if (mode == DoMode.TIMES) {
			graphics.centeredText(font, Component.translatable("progjourney.screen.repeat.count", count), width / 2,
					y + ROW_HEIGHT, COLOR_KEYWORD);
		}
	}
}
