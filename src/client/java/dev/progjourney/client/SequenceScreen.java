package dev.progjourney.client;

import dev.progjourney.brick.SequenceBrickBlockEntity;
import dev.progjourney.network.SequenceActionPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;

/**
 * Screen of a sequence or "forever" brick: set the speed (1 to 10), then start it,
 * or stop it when it is already running.
 */
public class SequenceScreen extends CodeBrickScreen {
	private final BlockPos pos;
	private final int initialSpeed;
	private final boolean running;
	private final boolean loop;
	private int speed;
	private boolean sent;

	public SequenceScreen(BlockPos pos, int speed, boolean running, boolean loop) {
		super(Component.translatable(loop ? "block.progjourney.loop_brick" : "block.progjourney.sequence_brick"));
		this.pos = pos;
		this.initialSpeed = speed;
		this.speed = speed;
		this.running = running;
		this.loop = loop;
	}

	@Override
	protected void init() {
		int y = centerY();
		addRenderableWidget(Button.builder(Component.literal("−"), button -> changeSpeed(-1))
				.bounds(width / 2 - 70, y - 6, 20, 20).build());
		addRenderableWidget(Button.builder(Component.literal("+"), button -> changeSpeed(1))
				.bounds(width / 2 + 50, y - 6, 20, 20).build());

		Component mainLabel = Component.translatable(running ? "progjourney.screen.stop" : "progjourney.screen.run");
		addRenderableWidget(Button.builder(mainLabel, button -> runOrStop())
				.bounds(width / 2 - 104, y + 32, 100, 20).build());
		addRenderableWidget(Button.builder(Component.translatable("progjourney.screen.close"), button -> onClose())
				.bounds(width / 2 + 4, y + 32, 100, 20).build());
	}

	private void changeSpeed(int delta) {
		speed = Math.clamp(speed + delta, SequenceBrickBlockEntity.MIN_SPEED, SequenceBrickBlockEntity.MAX_SPEED);
	}

	private void runOrStop() {
		int action = running ? SequenceActionPayload.STOP : SequenceActionPayload.RUN;
		ClientPlayNetworking.send(new SequenceActionPayload(pos, speed, action));
		sent = true;
		onClose();
	}

	@Override
	public void onClose() {
		// Closing keeps a changed speed.
		if (!sent && speed != initialSpeed) {
			ClientPlayNetworking.send(new SequenceActionPayload(pos, speed, SequenceActionPayload.SAVE));
			sent = true;
		}
		super.onClose();
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (event.isConfirmation()) {
			runOrStop();
			return true;
		}
		return super.keyPressed(event);
	}

	@Override
	void extractPanel(GuiGraphicsExtractor graphics, int y) {
		String help = running ? "progjourney.screen.sequence.running"
				: loop ? "progjourney.screen.loop.help" : "progjourney.screen.sequence.help";
		graphics.centeredText(font, Component.translatable(help), width / 2, y - 24, COLOR_HELP);
		graphics.centeredText(font, Component.translatable("progjourney.screen.sequence.speed", speed), width / 2, y,
				COLOR_KEYWORD);
	}
}
