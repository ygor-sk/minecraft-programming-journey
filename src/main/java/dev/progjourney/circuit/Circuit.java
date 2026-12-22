package dev.progjourney.circuit;

import dev.progjourney.brick.ConnectionBrickBlock;
import dev.progjourney.brick.ConnectionStatus;
import dev.progjourney.brick.ModBricks;
import dev.progjourney.brick.PrintlnBrickBlock;
import dev.progjourney.brick.SequenceBrickBlock;
import dev.progjourney.brick.SequenceBrickBlockEntity;
import dev.progjourney.brick.StringBrickBlockEntity;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The wiring rules.
 *
 * <p>Connection bricks that touch each other form one <em>network</em> (one longer connection).
 * There are two kinds:
 *
 * <p><b>Data</b> networks carry a value from a String to printlns:
 * <ul>
 *   <li><b>green</b> when they touch exactly one String and at least one println,</li>
 *   <li><b>red</b> when they touch two or more Strings,</li>
 *   <li><b>grey</b> otherwise (not fully connected yet).</li>
 * </ul>
 *
 * <p><b>Control</b> networks start at a sequence and run printlns one after another. They must be a
 * single line: each wire piece may continue the line in at most two directions and may branch into at
 * most one println (a T). A three-way split would run things at the same time, which is not allowed.
 * <ul>
 *   <li><b>green</b> when the line is valid and reaches at least one println,</li>
 *   <li><b>red</b> when it splits into three, touches two sequences, or also touches a String,</li>
 *   <li><b>grey</b> when it does not reach a println yet,</li>
 *   <li><b>lit</b> (yellow) while a running sequence passes through it.</li>
 * </ul>
 *
 * <p>A println accepts one data input and one control input. A sequence accepts one connection.
 * A String can be touched on all six sides.
 */
public final class Circuit {
	public static final String ONLY_ONE_INPUT = "progjourney.problem.only_one_input";
	public static final String SEQUENCE_ONE_OUTPUT = "progjourney.problem.sequence_one_output";

	/** Stop following a connection after this many bricks, so huge builds cannot lag the game. */
	private static final int MAX_NETWORK_SIZE = 512;

	private Circuit() {
	}

	/**
	 * Everything one network of connection bricks touches.
	 *
	 * @param splitsTooMuch    some wire piece continues in more than two directions or branches into two printlns
	 * @param sequenceContacts how many wire pieces touch a sequence
	 */
	public record Network(Set<BlockPos> wires, List<BlockPos> strings, List<BlockPos> printlns,
			List<BlockPos> sequences, boolean splitsTooMuch, int sequenceContacts) {

		/** A control network starts at a sequence; anything else carries data. */
		public boolean isControl() {
			return !sequences.isEmpty() && strings.isEmpty();
		}

		/** Translation key of what is wrong, or null when nothing is. */
		public String problem() {
			if (!strings.isEmpty() && !sequences.isEmpty()) {
				return "progjourney.problem.mixed";
			}
			if (strings.size() > 1) {
				return "progjourney.problem.two_strings";
			}
			if (sequences.size() > 1) {
				return "progjourney.problem.two_sequences";
			}
			if (isControl() && sequenceContacts > 1) {
				return SEQUENCE_ONE_OUTPUT;
			}
			if (isControl() && splitsTooMuch) {
				return "progjourney.problem.split_three";
			}
			return null;
		}

		public ConnectionStatus status() {
			if (problem() != null) {
				return ConnectionStatus.RED;
			}
			if (isControl()) {
				return printlns.isEmpty() ? ConnectionStatus.GREY : ConnectionStatus.GREEN;
			}
			return strings.size() == 1 && !printlns.isEmpty() ? ConnectionStatus.GREEN : ConnectionStatus.GREY;
		}
	}

	/** True for every brick a wire attaches to (other wires, Strings, printlns and sequences). */
	public static boolean isCircuitBrick(BlockState state) {
		return isConnection(state) || state.is(ModBricks.STRING_BRICK) || state.is(ModBricks.PRINTLN_BRICK)
				|| isSequence(state);
	}

	/** True for sequence bricks, including the "forever" brick. */
	public static boolean isSequence(BlockState state) {
		return state.getBlock() instanceof SequenceBrickBlock;
	}

	private static boolean isConnection(BlockState state) {
		return state.is(ModBricks.CONNECTION_BRICK);
	}

	/** Collects the connection network containing {@code start} (which must be a connection brick). */
	public static Network network(Level level, BlockPos start) {
		Set<BlockPos> wires = new HashSet<>();
		Set<BlockPos> strings = new LinkedHashSet<>();
		Set<BlockPos> printlns = new LinkedHashSet<>();
		Set<BlockPos> sequences = new LinkedHashSet<>();
		boolean splitsTooMuch = false;
		int sequenceContacts = 0;
		ArrayDeque<BlockPos> todo = new ArrayDeque<>();
		todo.add(start.immutable());
		wires.add(start.immutable());
		while (!todo.isEmpty() && wires.size() < MAX_NETWORK_SIZE) {
			BlockPos pos = todo.poll();
			int lineArms = 0;
			int printlnArms = 0;
			boolean touchesSequence = false;
			for (Direction direction : Direction.values()) {
				BlockPos next = pos.relative(direction);
				BlockState state = level.getBlockState(next);
				if (isConnection(state)) {
					lineArms++;
					if (wires.add(next)) {
						todo.add(next);
					}
				} else if (state.is(ModBricks.STRING_BRICK)) {
					strings.add(next);
				} else if (state.is(ModBricks.PRINTLN_BRICK)) {
					printlnArms++;
					printlns.add(next);
				} else if (isSequence(state)) {
					lineArms++;
					touchesSequence = true;
					sequences.add(next);
				}
			}
			if (lineArms > 2 || printlnArms > 1) {
				splitsTooMuch = true;
			}
			if (touchesSequence) {
				sequenceContacts++;
			}
		}
		return new Network(wires, new ArrayList<>(strings), new ArrayList<>(printlns), new ArrayList<>(sequences),
				splitsTooMuch, sequenceContacts);
	}

	private static List<BlockPos> adjacentConnections(Level level, BlockPos pos) {
		List<BlockPos> result = new ArrayList<>();
		for (Direction direction : Direction.values()) {
			BlockPos next = pos.relative(direction);
			if (isConnection(level.getBlockState(next))) {
				result.add(next);
			}
		}
		return result;
	}

	/** The wire pieces next to a println that bring it a value (not the ones from a sequence). */
	private static List<BlockPos> dataConnections(Level level, BlockPos println) {
		List<BlockPos> result = new ArrayList<>();
		for (BlockPos wire : adjacentConnections(level, println)) {
			if (!network(level, wire).isControl()) {
				result.add(wire);
			}
		}
		return result;
	}

	private static boolean printlnHasError(Level level, BlockPos pos) {
		List<BlockPos> wires = adjacentConnections(level, pos);
		long data = dataConnections(level, pos).size();
		long control = wires.size() - data;
		return data > 1 || control > 1;
	}

	/**
	 * Re-checks the wiring around {@code changed} (a brick was just placed or removed there)
	 * and recolors the affected bricks. This also switches off any lit wires nearby.
	 */
	public static void update(Level level, BlockPos changed) {
		Set<BlockPos> seeds = new HashSet<>();
		seeds.add(changed);
		for (Direction direction : Direction.values()) {
			seeds.add(changed.relative(direction));
		}

		Set<BlockPos> done = new HashSet<>();
		Set<BlockPos> bricksToCheck = new HashSet<>();
		for (BlockPos seed : seeds) {
			BlockState state = level.getBlockState(seed);
			if (isConnection(state) && !done.contains(seed)) {
				Network network = network(level, seed);
				done.addAll(network.wires());
				ConnectionStatus status = network.status();
				for (BlockPos wire : network.wires()) {
					setIfChanged(level, wire, level.getBlockState(wire).setValue(ConnectionBrickBlock.STATUS, status));
				}
				// A println's or sequence's color depends on the networks touching it.
				bricksToCheck.addAll(network.printlns());
				bricksToCheck.addAll(network.sequences());
			} else if (state.is(ModBricks.PRINTLN_BRICK) || isSequence(state)) {
				bricksToCheck.add(seed);
			}
		}
		for (BlockPos pos : bricksToCheck) {
			BlockState state = level.getBlockState(pos);
			if (state.is(ModBricks.PRINTLN_BRICK)) {
				setIfChanged(level, pos, state.setValue(PrintlnBrickBlock.ERROR, printlnHasError(level, pos)));
			} else if (isSequence(state)) {
				boolean error = adjacentConnections(level, pos).size() > 1;
				setIfChanged(level, pos, state.setValue(SequenceBrickBlock.ERROR, error));
			}
		}
	}

	private static void setIfChanged(Level level, BlockPos pos, BlockState newState) {
		if (level.getBlockState(pos) != newState) {
			// Only tell clients about the new color; no neighbor updates, so nothing cascades.
			level.setBlock(pos, newState, Block.UPDATE_CLIENTS);
		}
	}

	/** Lights up one wire piece of a running sequence. */
	public static void light(Level level, BlockPos wire) {
		BlockState state = level.getBlockState(wire);
		if (isConnection(state)) {
			setIfChanged(level, wire, state.setValue(ConnectionBrickBlock.STATUS, ConnectionStatus.LIT));
		}
	}

	/** Works out what the println at {@code pos} would print. */
	public static Input resolveInput(Level level, BlockPos pos) {
		List<BlockPos> connections = dataConnections(level, pos);
		if (connections.isEmpty()) {
			return new Input.Problem("progjourney.problem.nothing_connected");
		}
		if (connections.size() > 1) {
			return new Input.Problem(ONLY_ONE_INPUT);
		}
		Network network = network(level, connections.get(0));
		if (network.problem() != null) {
			return new Input.Problem(network.problem());
		}
		if (network.strings().isEmpty()) {
			return new Input.Problem("progjourney.problem.no_string");
		}
		return new Input.Value(stringValue(level, network.strings().get(0)));
	}

	/** One step of a running sequence: light {@code wire}, then run {@code println} if it is not null. */
	public record Step(BlockPos wire, BlockPos println) {
	}

	/** The steps a sequence will take, in order, or the reason it cannot run. */
	public sealed interface Plan {
		record Steps(List<Step> steps) implements Plan {
		}

		record Problem(String key) implements Plan {
		}
	}

	/** Follows the line from the sequence at {@code sequence} and lists its steps. */
	public static Plan planSequence(Level level, BlockPos sequence) {
		List<BlockPos> outputs = adjacentConnections(level, sequence);
		if (outputs.isEmpty()) {
			return new Plan.Problem("progjourney.problem.sequence_nothing");
		}
		if (outputs.size() > 1) {
			return new Plan.Problem(SEQUENCE_ONE_OUTPUT);
		}
		Network network = network(level, outputs.get(0));
		if (network.problem() != null) {
			return new Plan.Problem(network.problem());
		}
		if (network.printlns().isEmpty()) {
			return new Plan.Problem("progjourney.problem.sequence_no_println");
		}

		List<Step> steps = new ArrayList<>();
		Set<BlockPos> visited = new HashSet<>();
		BlockPos current = outputs.get(0);
		while (current != null && visited.add(current)) {
			BlockPos println = null;
			BlockPos next = null;
			for (Direction direction : Direction.values()) {
				BlockPos neighbor = current.relative(direction);
				BlockState state = level.getBlockState(neighbor);
				if (state.is(ModBricks.PRINTLN_BRICK)) {
					println = neighbor;
				} else if (isConnection(state) && !visited.contains(neighbor)) {
					next = neighbor;
				}
			}
			steps.add(new Step(current, println));
			current = next;
		}
		return new Plan.Steps(steps);
	}

	private static String stringValue(Level level, BlockPos pos) {
		return level.getBlockEntity(pos) instanceof StringBrickBlockEntity brick ? brick.getValue() : "";
	}

	/** The chat line shown when a connection brick is right-clicked. */
	public static Component describeConnection(Level level, BlockPos pos) {
		return Component.empty()
				.append(Component.translatable("progjourney.connection.prefix").withStyle(ChatFormatting.GRAY))
				.append(" ")
				.append(connectionValue(level, pos));
	}

	/** What a connection carries, e.g. {@code carries "hello"}, or what is wrong with it. */
	public static Component connectionValue(Level level, BlockPos pos) {
		Network network = network(level, pos);
		if (network.problem() != null) {
			return Component.translatable(network.problem()).withStyle(ChatFormatting.RED);
		}
		if (network.isControl()) {
			return network.printlns().isEmpty()
					? Component.translatable("progjourney.connection.controls_nothing").withStyle(ChatFormatting.WHITE)
					: Component.translatable("progjourney.connection.controls", network.printlns().size())
							.withStyle(ChatFormatting.WHITE);
		}
		if (network.strings().isEmpty()) {
			return Component.translatable("progjourney.connection.carries_nothing").withStyle(ChatFormatting.WHITE);
		}
		Component value = quoted(stringValue(level, network.strings().get(0)));
		return network.printlns().isEmpty()
				? Component.translatable("progjourney.connection.carries_unread", value).withStyle(ChatFormatting.WHITE)
				: Component.translatable("progjourney.connection.carries", value).withStyle(ChatFormatting.WHITE);
	}

	/** What a String holds, e.g. {@code "hello"}. */
	public static Component stringBrickValue(Level level, BlockPos pos) {
		String value = stringValue(level, pos);
		return value.isEmpty()
				? Component.translatable("progjourney.string.empty").withStyle(ChatFormatting.GRAY)
				: quoted(value);
	}

	/** What a println would print, e.g. {@code prints "hello"}, or why it cannot. */
	public static Component printlnValue(Level level, BlockPos pos) {
		Input input = resolveInput(level, pos);
		return input instanceof Input.Value value
				? Component.translatable("progjourney.println.prints", quoted(value.text())).withStyle(ChatFormatting.WHITE)
				: Component.translatable(input.text()).withStyle(ChatFormatting.RED);
	}

	/** A sequence's speed and whether it is running, or what stops it from running. */
	public static Component sequenceValue(Level level, BlockPos pos) {
		SequenceBrickBlockEntity brick = level.getBlockEntity(pos) instanceof SequenceBrickBlockEntity found ? found : null;
		int speed = brick != null ? brick.getSpeed() : SequenceBrickBlockEntity.DEFAULT_SPEED;
		Component speedText = Component.translatable("progjourney.sequence.speed", speed).withStyle(ChatFormatting.AQUA);
		if (brick != null && brick.isRunning()) {
			return Component.empty().append(speedText).append(" \u2013 ")
					.append(Component.translatable("progjourney.sequence.running").withStyle(ChatFormatting.YELLOW));
		}
		if (planSequence(level, pos) instanceof Plan.Problem problem) {
			return Component.empty().append(speedText).append(" – ")
					.append(Component.translatable(problem.key()).withStyle(ChatFormatting.RED));
		}
		return speedText;
	}

	private static Component quoted(String value) {
		return Component.literal("\"" + value + "\"").withStyle(ChatFormatting.GREEN);
	}
}
