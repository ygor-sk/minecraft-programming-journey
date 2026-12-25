package dev.progjourney.brick;

import dev.progjourney.circuit.Circuit;
import dev.progjourney.circuit.Runner;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderGetter;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * Remembers a "do" brick's speed and count and, while it runs, how far along its line it has got.
 * Each step lights the next wire piece; when that piece touches a println, the println runs.
 * At the end, "do n times" starts over until it has done its count, "do forever" until it is stopped.
 *
 * <p>When the line reaches a nested "do" brick, that brick's whole line runs first (with its own
 * speed and count), and then the outer line continues. Only the topmost brick is started and keeps
 * the running program: a stack with one {@link Frame} per brick that is running right now.
 */
public class SequenceBrickBlockEntity extends BlockEntity {
	public static final int MIN_SPEED = 1;
	public static final int MAX_SPEED = 10;
	public static final int DEFAULT_SPEED = 5;
	public static final int MIN_COUNT = 1;
	public static final int MAX_COUNT = 10;
	public static final int DEFAULT_COUNT = 3;
	/** How many "do" bricks may run inside each other. */
	private static final int MAX_DEPTH = 16;

	private int speed = DEFAULT_SPEED;
	/** How many times "do n times" runs its line. */
	private int count = DEFAULT_COUNT;

	/** One "do" brick that is running: its line, the next step and the round it is in. */
	private static final class Frame {
		final BlockPos brick;
		List<Circuit.Step> steps;
		int nextStep;
		int round = 1;

		Frame(BlockPos brick, List<Circuit.Step> steps) {
			this.brick = brick;
			this.steps = steps;
		}
	}

	// The running program (only in the topmost brick). Not saved: it stops when the world is closed.
	private List<Frame> frames;
	private int ticksUntilNextStep;
	private UUID starter;
	/** In a nested brick: the topmost brick running it, and its round, for players to see. */
	private BlockPos runBy;
	private int roundRunBy;
	/** After loading, switch off wires that were still lit when the world was saved. */
	private boolean switchOffAfterLoad;
	/** On the player's side: what the server says (shown under the crosshair). */
	private boolean runningOnClient;
	private int roundOnClient;

	public SequenceBrickBlockEntity(BlockPos pos, BlockState state) {
		super(ModBricks.SEQUENCE_BRICK_ENTITY, pos, state);
	}

	public int getSpeed() {
		return speed;
	}

	public void setSpeed(int speed) {
		this.speed = Math.clamp(speed, MIN_SPEED, MAX_SPEED);
		setChanged();
		sendToPlayers();
	}

	public int getCount() {
		return count;
	}

	public void setCount(int count) {
		this.count = Math.clamp(count, MIN_COUNT, MAX_COUNT);
		setChanged();
		sendToPlayers();
	}

	private boolean isClient() {
		return level != null && level.isClientSide();
	}

	/** True while this brick's line runs, also when a brick above is running it. */
	public boolean isRunning() {
		return isClient() ? runningOnClient : frames != null || runBy != null;
	}

	/** The round running now (1 for the first), or 0 when not running. */
	public int getRound() {
		if (isClient()) {
			return runningOnClient ? roundOnClient : 0;
		}
		if (frames != null) {
			return frames.get(0).round;
		}
		return runBy != null ? roundRunBy : 0;
	}

	public DoMode getMode() {
		return getBlockState().getBlock() instanceof SequenceBrickBlock block ? block.getMode() : DoMode.ONCE;
	}

	/** Tells nearby players about the new settings or running state. */
	private void sendToPlayers() {
		if (level != null && !level.isClientSide()) {
			level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
		}
	}

	private SequenceBrickBlockEntity brickAt(BlockPos pos) {
		return level.getBlockEntity(pos) instanceof SequenceBrickBlockEntity brick ? brick : null;
	}

	/** Game ticks between two steps of {@code frame}: speed 1 is one step per second, speed 10 ten per second. */
	private int ticksPerStep(Frame frame) {
		SequenceBrickBlockEntity brick = brickAt(frame.brick);
		return 22 - 2 * (brick != null ? brick.speed : DEFAULT_SPEED);
	}

	/** Whether {@code frame} goes round again after finishing its current round. */
	private boolean goAgain(Frame frame) {
		SequenceBrickBlockEntity brick = brickAt(frame.brick);
		if (brick == null) {
			return false;
		}
		return switch (brick.getMode()) {
			case ONCE -> false;
			case TIMES -> frame.round < brick.count;
			case FOREVER -> true;
		};
	}

	private ServerPlayer player() {
		return starter == null ? null : level.getServer().getPlayerList().getPlayer(starter);
	}

	private void error(String key) {
		ServerPlayer player = player();
		if (player != null) {
			Runner.sendError(player, key);
		}
	}

	/**
	 * Starts the program. Only a topmost "do" brick can be started.
	 *
	 * @param player sees the output and any errors; may be null (e.g. in tests)
	 */
	public void start(ServerPlayer player) {
		if (level == null || level.isClientSide()) {
			return;
		}
		starter = player == null ? null : player.getUUID();
		if (isRunning()) {
			error("progjourney.sequence.already_running");
			return;
		}
		Circuit.Plan plan = Circuit.planSequence(level, worldPosition, null);
		if (plan instanceof Circuit.Plan.Problem problem) {
			error(problem.key());
			return;
		}
		frames = new ArrayList<>();
		frames.add(new Frame(worldPosition, ((Circuit.Plan.Steps) plan).steps()));
		sendToPlayers();
		step();
	}

	/** Stops the running program and switches its lights off. A nested brick cannot be stopped by itself. */
	public void stop() {
		if (level != null && !level.isClientSide() && frames != null) {
			finish();
		}
	}

	public static void serverTick(Level level, BlockPos pos, BlockState state, SequenceBrickBlockEntity brick) {
		if (brick.switchOffAfterLoad) {
			brick.switchOffAfterLoad = false;
			Circuit.update(level, pos);
		}
		if (brick.runBy != null) {
			// The brick above was broken or stopped without telling us.
			SequenceBrickBlockEntity top = brick.brickAt(brick.runBy);
			if (top == null || top.frames == null || top.frames.stream().noneMatch(f -> f.brick.equals(pos))) {
				brick.setRunBy(null, 0);
			}
		}
		if (brick.frames != null && --brick.ticksUntilNextStep <= 0) {
			brick.step();
		}
	}

	private void setRunBy(BlockPos top, int round) {
		runBy = top;
		roundRunBy = round;
		sendToPlayers();
	}

	/** Shows a frame's round on its brick (the topmost brick shows its own from {@link #frames}). */
	private void showRound(Frame frame) {
		if (frame.brick.equals(worldPosition)) {
			sendToPlayers();
		} else {
			SequenceBrickBlockEntity brick = brickAt(frame.brick);
			if (brick != null) {
				brick.setRunBy(worldPosition, frame.round);
			}
		}
	}

	private Frame top() {
		return frames.get(frames.size() - 1);
	}

	private void step() {
		Frame frame = top();
		if (frame.nextStep >= frame.steps.size()) {
			endOfLine(frame);
			return;
		}
		Circuit.Step step = frame.steps.get(frame.nextStep++);
		if (!level.getBlockState(step.wire()).is(ModBricks.CONNECTION_BRICK)) {
			// Someone broke the line while it was running.
			finish();
			return;
		}
		Circuit.light(level, step.wire());
		if (step.println() != null && level.getBlockState(step.println()).is(ModBricks.PRINTLN_BRICK)) {
			Runner.runPrintln(level, step.println(), player());
		}
		if (step.inner() != null && Circuit.isSequence(level.getBlockState(step.inner()))) {
			if (frames.size() >= MAX_DEPTH) {
				error("progjourney.problem.too_deep");
				finish();
				return;
			}
			Circuit.Plan plan = Circuit.planSequence(level, step.inner(), step.wire());
			if (plan instanceof Circuit.Plan.Problem problem) {
				error(problem.key());
				finish();
				return;
			}
			Frame inner = new Frame(step.inner(), ((Circuit.Plan.Steps) plan).steps());
			frames.add(inner);
			showRound(inner);
		}
		ticksUntilNextStep = ticksPerStep(top());
	}

	/** {@code frame} has run its whole line: go round again, or return to the brick above. */
	private void endOfLine(Frame frame) {
		Circuit.refresh(level, frame.steps.get(0).wire());
		if (goAgain(frame)) {
			// The line may have changed meanwhile.
			Circuit.Plan plan = Circuit.planSequence(level, frame.brick,
					frames.size() > 1 ? frames.get(frames.size() - 2).steps.get(previousStep()).wire() : null);
			if (plan instanceof Circuit.Plan.Problem problem) {
				error(problem.key());
				finish();
				return;
			}
			frame.steps = ((Circuit.Plan.Steps) plan).steps();
			frame.nextStep = 0;
			frame.round++;
			showRound(frame);
			ticksUntilNextStep = ticksPerStep(frame);
			return;
		}
		frames.remove(frames.size() - 1);
		if (frames.isEmpty()) {
			finish();
			return;
		}
		SequenceBrickBlockEntity inner = brickAt(frame.brick);
		if (inner != null) {
			inner.setRunBy(null, 0);
		}
		ticksUntilNextStep = ticksPerStep(top());
	}

	/** Index of the step in the frame below the top one that reached the top one. */
	private int previousStep() {
		return frames.get(frames.size() - 2).nextStep - 1;
	}

	private void finish() {
		if (frames != null) {
			for (Frame frame : frames) {
				if (!frame.steps.isEmpty()) {
					Circuit.refresh(level, frame.steps.get(0).wire());
				}
				SequenceBrickBlockEntity brick = frame.brick.equals(worldPosition) ? null : brickAt(frame.brick);
				if (brick != null) {
					brick.setRunBy(null, 0);
				}
			}
		}
		frames = null;
		starter = null;
		// Recoloring the wires around the brick switches any remaining light off.
		Circuit.update(level, worldPosition);
		sendToPlayers();
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		output.putInt("speed", speed);
		output.putInt("count", count);
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		speed = Math.clamp(input.getIntOr("speed", DEFAULT_SPEED), MIN_SPEED, MAX_SPEED);
		count = Math.clamp(input.getIntOr("count", DEFAULT_COUNT), MIN_COUNT, MAX_COUNT);
		switchOffAfterLoad = true;
		runningOnClient = input.getBooleanOr("running", false);
		roundOnClient = input.getIntOr("round", 0);
	}

	@Override
	public Packet<ClientGamePacketListener> getUpdatePacket() {
		return ClientboundBlockEntityDataPacket.create(this);
	}

	@Override
	public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
		CompoundTag tag = saveCustomOnly(registries);
		tag.putBoolean("running", isRunning());
		tag.putInt("round", getRound());
		return tag;
	}
}
