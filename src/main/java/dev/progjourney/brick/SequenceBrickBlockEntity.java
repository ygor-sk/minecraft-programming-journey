package dev.progjourney.brick;

import dev.progjourney.circuit.Circuit;
import dev.progjourney.circuit.Runner;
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
 * Remembers a sequence's speed and, while it runs, how far along the line it has got.
 * Each step lights the next wire piece; when that piece touches a println, the println runs.
 * A "forever" brick starts over at the end, until it is stopped.
 */
public class SequenceBrickBlockEntity extends BlockEntity {
	public static final int MIN_SPEED = 1;
	public static final int MAX_SPEED = 10;
	public static final int DEFAULT_SPEED = 5;

	private int speed = DEFAULT_SPEED;

	// The running program. Not saved: a sequence stops when the world is closed.
	private List<Circuit.Step> steps;
	private int nextStep;
	private int ticksUntilNextStep;
	private UUID starter;
	/** After loading, switch off wires that were still lit when the world was saved. */
	private boolean switchOffAfterLoad;
	/** On the player's side: whether the server says it is running (shown under the crosshair). */
	private boolean runningOnClient;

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

	public boolean isRunning() {
		return level != null && level.isClientSide() ? runningOnClient : steps != null;
	}

	private boolean isLoop() {
		return getBlockState().getBlock() instanceof SequenceBrickBlock block && block.isLoop();
	}

	/** Tells nearby players about the new speed or running state. */
	private void sendToPlayers() {
		if (level != null && !level.isClientSide()) {
			level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
		}
	}

	/** Game ticks between two steps: speed 1 is one step per second, speed 10 is ten per second. */
	private int ticksPerStep() {
		return 22 - 2 * speed;
	}

	/**
	 * Starts the program.
	 *
	 * @param player sees the output and any errors; may be null (e.g. in tests)
	 */
	public void start(ServerPlayer player) {
		if (level == null || level.isClientSide()) {
			return;
		}
		if (isRunning()) {
			if (player != null) {
				Runner.sendError(player, "progjourney.sequence.already_running");
			}
			return;
		}
		Circuit.Plan plan = Circuit.planSequence(level, worldPosition);
		if (plan instanceof Circuit.Plan.Problem problem) {
			if (player != null) {
				Runner.sendError(player, problem.key());
			}
			return;
		}
		steps = ((Circuit.Plan.Steps) plan).steps();
		nextStep = 0;
		starter = player == null ? null : player.getUUID();
		sendToPlayers();
		step();
	}

	/** Stops a running sequence and switches its light off. */
	public void stop() {
		if (level != null && !level.isClientSide() && isRunning()) {
			finish();
		}
	}

	public static void serverTick(Level level, BlockPos pos, BlockState state, SequenceBrickBlockEntity brick) {
		if (brick.switchOffAfterLoad) {
			brick.switchOffAfterLoad = false;
			Circuit.update(level, pos);
		}
		if (brick.isRunning() && --brick.ticksUntilNextStep <= 0) {
			brick.step();
		}
	}

	private void step() {
		if (nextStep >= steps.size()) {
			if (isLoop()) {
				startOver();
			} else {
				finish();
			}
			return;
		}
		Circuit.Step step = steps.get(nextStep++);
		if (!level.getBlockState(step.wire()).is(ModBricks.CONNECTION_BRICK)) {
			// Someone broke the line while it was running.
			finish();
			return;
		}
		Circuit.light(level, step.wire());
		if (step.println() != null && level.getBlockState(step.println()).is(ModBricks.PRINTLN_BRICK)) {
			ServerPlayer player = starter == null ? null : level.getServer().getPlayerList().getPlayer(starter);
			Runner.runPrintln(level, step.println(), player);
		}
		ticksUntilNextStep = ticksPerStep();
	}

	/** Forever: switch the light off, then go round again (the line may have changed meanwhile). */
	private void startOver() {
		Circuit.update(level, worldPosition);
		Circuit.Plan plan = Circuit.planSequence(level, worldPosition);
		if (plan instanceof Circuit.Plan.Problem problem) {
			ServerPlayer player = starter == null ? null : level.getServer().getPlayerList().getPlayer(starter);
			if (player != null) {
				Runner.sendError(player, problem.key());
			}
			finish();
			return;
		}
		steps = ((Circuit.Plan.Steps) plan).steps();
		nextStep = 0;
		ticksUntilNextStep = ticksPerStep();
	}

	private void finish() {
		steps = null;
		starter = null;
		// Recoloring the wires around the sequence switches the light off again.
		Circuit.update(level, worldPosition);
		sendToPlayers();
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		output.putInt("speed", speed);
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		speed = Math.clamp(input.getIntOr("speed", DEFAULT_SPEED), MIN_SPEED, MAX_SPEED);
		switchOffAfterLoad = true;
		runningOnClient = input.getBooleanOr("running", false);
	}

	@Override
	public Packet<ClientGamePacketListener> getUpdatePacket() {
		return ClientboundBlockEntityDataPacket.create(this);
	}

	@Override
	public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
		CompoundTag tag = saveCustomOnly(registries);
		tag.putBoolean("running", isRunning());
		return tag;
	}
}
