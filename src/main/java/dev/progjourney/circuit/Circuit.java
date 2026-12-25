package dev.progjourney.circuit;

import dev.progjourney.brick.ConnectionBrickBlock;
import dev.progjourney.brick.ConnectionStatus;
import dev.progjourney.brick.DoMode;
import dev.progjourney.brick.ModBricks;
import dev.progjourney.brick.PrintlnBrickBlock;
import dev.progjourney.brick.SequenceBrickBlock;
import dev.progjourney.brick.SequenceBrickBlockEntity;
import dev.progjourney.brick.StringBrickBlockEntity;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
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
 *   <li><b>blue</b> when they touch exactly one String and at least one println,</li>
 *   <li><b>red</b> when they touch two or more Strings,</li>
 *   <li><b>grey</b> otherwise (not fully connected yet).</li>
 * </ul>
 *
 * <p><b>Control</b> networks start at a "do" brick and run printlns one after another. They are a main
 * line with any number of branches, but a branch may not branch again. Branches run in order, never at
 * the same time (see {@link TreeWalk}). A nested "do" brick has two connections: the line it hangs on,
 * and its own line, which it runs (once, n times or forever) whenever the outer line gets to it.
 * <ul>
 *   <li><b>green</b> when the line is valid and reaches at least one println,</li>
 *   <li><b>red</b> when a branch branches again, the wires form a loop, two "do" bricks would start it,
 *       or it also touches a String,</li>
 *   <li><b>grey</b> when it does not reach a println yet,</li>
 *   <li><b>lit</b> (yellow) while a running sequence passes through it.</li>
 * </ul>
 *
 * <p>A println accepts one data input and one control input. A "do" brick accepts one connection,
 * or two when it is nested.
 * A String can be touched on all six sides.
 */
public final class Circuit {
	public static final String ONLY_ONE_INPUT = "progjourney.problem.only_one_input";
	public static final String SEQUENCE_ONE_OUTPUT = "progjourney.problem.sequence_one_output";
	/** A nested "do" brick runs when the brick above gets to it, not by itself. */
	public static final String NOT_TOP = "progjourney.problem.not_top";

	/** Stop following a connection after this many bricks, so huge builds cannot lag the game. */
	private static final int MAX_NETWORK_SIZE = 512;

	private Circuit() {
	}

	/** How deep "do" bricks may sit inside each other. */
	private static final int MAX_DEPTH = 16;

	/**
	 * Everything one network of connection bricks touches.
	 *
	 * @param doBricks   the "do" bricks touching it, each with how many wire pieces touch it
	 */
	public record Network(Set<BlockPos> wires, List<BlockPos> strings, List<BlockPos> printlns,
			Map<BlockPos, Integer> doBricks) {

		/** A control network belongs to "do" bricks; anything else carries data. */
		public boolean isControl() {
			return !doBricks.isEmpty() && strings.isEmpty();
		}

		/** Translation key of what is wrong that can be seen from this network alone, or null. */
		public String localProblem() {
			if (!strings.isEmpty() && !doBricks.isEmpty()) {
				return "progjourney.problem.mixed";
			}
			if (strings.size() > 1) {
				return "progjourney.problem.two_strings";
			}
			if (isControl() && doBricks.values().stream().anyMatch(contacts -> contacts > 1)) {
				return SEQUENCE_ONE_OUTPUT;
			}
			return null;
		}
	}

	/** True for every brick a wire attaches to (other wires, Strings, printlns and "do" bricks). */
	public static boolean isCircuitBrick(BlockState state) {
		return isConnection(state) || state.is(ModBricks.STRING_BRICK) || state.is(ModBricks.PRINTLN_BRICK)
				|| isSequence(state);
	}

	/** True for the "do" bricks (once, n times, forever). */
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
		Map<BlockPos, Integer> doBricks = new LinkedHashMap<>();
		ArrayDeque<BlockPos> todo = new ArrayDeque<>();
		todo.add(start.immutable());
		wires.add(start.immutable());
		while (!todo.isEmpty() && wires.size() < MAX_NETWORK_SIZE) {
			BlockPos pos = todo.poll();
			for (Direction direction : Direction.values()) {
				BlockPos next = pos.relative(direction);
				BlockState state = level.getBlockState(next);
				if (isConnection(state)) {
					if (wires.add(next)) {
						todo.add(next);
					}
				} else if (state.is(ModBricks.STRING_BRICK)) {
					strings.add(next);
				} else if (state.is(ModBricks.PRINTLN_BRICK)) {
					printlns.add(next);
				} else if (isSequence(state)) {
					doBricks.merge(next, 1, Integer::sum);
				}
			}
		}
		return new Network(wires, new ArrayList<>(strings), new ArrayList<>(printlns), doBricks);
	}

	/** The different networks touching a brick, in no particular order. */
	private static List<Network> networksAround(Level level, BlockPos brick) {
		List<Network> result = new ArrayList<>();
		for (BlockPos wire : adjacentConnections(level, brick)) {
			if (result.stream().noneMatch(network -> network.wires().contains(wire))) {
				result.add(network(level, wire));
			}
		}
		return result;
	}

	/**
	 * Whether the "do" brick at {@code brick} starts {@code network}: it does when that is its only
	 * network (it is a topmost brick), or when its other network is started by another "do" brick
	 * (it hangs on that brick's line and repeats what follows).
	 */
	private static boolean starts(Level level, BlockPos brick, Network network, int depth) {
		if (depth > MAX_DEPTH) {
			return false;
		}
		List<Network> around = networksAround(level, brick);
		if (around.size() == 1) {
			return true;
		}
		if (around.size() != 2) {
			return false;
		}
		Network other = around.get(0).wires().contains(network.wires().iterator().next()) ? around.get(1) : around.get(0);
		return startedFromOutside(level, other, brick, depth + 1);
	}

	/** Whether some "do" brick other than {@code except} starts {@code network}. */
	private static boolean startedFromOutside(Level level, Network network, BlockPos except, int depth) {
		for (BlockPos other : network.doBricks().keySet()) {
			if (!other.equals(except) && starts(level, other, network, depth)) {
				return true;
			}
		}
		return false;
	}

	/** The "do" bricks that start {@code network} (a valid one has exactly one). */
	private static List<BlockPos> startersOf(Level level, Network network) {
		List<BlockPos> result = new ArrayList<>();
		for (BlockPos brick : network.doBricks().keySet()) {
			if (starts(level, brick, network, 0)) {
				result.add(brick);
			}
		}
		return result;
	}

	/**
	 * True when the "do" brick at {@code brick} sits inside another "do" brick's line, so it runs
	 * when that one gets there and cannot be started by itself.
	 */
	public static boolean isNested(Level level, BlockPos brick) {
		List<Network> around = networksAround(level, brick);
		return around.size() == 2 && around.stream().anyMatch(network -> startedFromOutside(level, network, brick, 1));
	}

	/** Translation key of what is wrong with {@code network}, or null when nothing is. */
	public static String problem(Level level, Network network) {
		String local = network.localProblem();
		if (local != null || !network.isControl()) {
			return local;
		}
		List<BlockPos> starters = startersOf(level, network);
		if (starters.size() > 1) {
			return "progjourney.problem.two_sequences";
		}
		if (starters.isEmpty()) {
			return "progjourney.problem.no_start";
		}
		return new TreeWalk(level, network, starters.get(0)).problem;
	}

	/**
	 * Follows a control network from its "do" brick and puts what it finds in running order.
	 *
	 * <p>The network is a main line with branches. A branch may not branch again. At each spot,
	 * things attached directly (printlns, nested "do" bricks) come first, then the branches one
	 * after another (left before right), and then the main line goes on. The main line is the way
	 * that branches further; when none does, it is the way straight ahead.
	 */
	private static final class TreeWalk {
		private final Level level;
		private final Network network;
		private final BlockPos starter;
		private final Set<BlockPos> visited = new HashSet<>();
		final List<Step> steps;
		/** Translation key of what is wrong, or null. */
		String problem;

		/** The steps from some wire piece onwards, and whether there is a branching point among them. */
		private record Part(List<Step> steps, boolean branches) {
		}

		TreeWalk(Level level, Network network, BlockPos starter) {
			this.level = level;
			this.network = network;
			this.starter = starter;
			List<Step> found = List.of();
			for (Direction direction : Direction.values()) {
				BlockPos first = starter.relative(direction);
				if (network.wires().contains(first)) {
					found = walk(first, direction).steps();
					break;
				}
			}
			steps = found;
		}

		private Part walk(BlockPos wire, Direction travel) {
			visited.add(wire);
			List<Step> result = new ArrayList<>();
			List<Part> ways = new ArrayList<>();
			for (Direction direction : onwards(travel)) {
				BlockPos next = wire.relative(direction);
				BlockState state = level.getBlockState(next);
				if (state.is(ModBricks.PRINTLN_BRICK)) {
					result.add(new Step(wire, next, null));
				} else if (isSequence(state) && !next.equals(starter)) {
					result.add(new Step(wire, null, next));
				} else if (network.wires().contains(next)) {
					if (visited.contains(next)) {
						problem = "progjourney.problem.wire_loop";
					} else {
						ways.add(walk(next, direction));
					}
				}
			}
			boolean branchesHere = result.size() + ways.size() > 1;
			if (result.isEmpty()) {
				result.add(new Step(wire, null, null));
			}

			List<Part> branching = ways.stream().filter(Part::branches).toList();
			if (branching.size() > 1 && problem == null) {
				problem = "progjourney.problem.branch_twice";
			}
			if (!branching.isEmpty()) {
				// The way that branches further is the main line: it goes last.
				Part mainLine = branching.get(0);
				ways.remove(mainLine);
				ways.add(mainLine);
			}
			for (Part way : ways) {
				result.addAll(way.steps());
			}
			return new Part(result, branchesHere || !branching.isEmpty());
		}

		/** Every direction except back, in running order: the sides first, straight ahead last. */
		private static List<Direction> onwards(Direction travel) {
			List<Direction> sides = travel.getAxis().isVertical()
					? List.of(Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST)
					: List.of(travel.getCounterClockWise(), travel.getClockWise(), Direction.UP, Direction.DOWN);
			List<Direction> result = new ArrayList<>(sides);
			result.add(travel);
			return result;
		}
	}

	public static ConnectionStatus status(Level level, Network network) {
		if (problem(level, network) != null) {
			return ConnectionStatus.RED;
		}
		if (network.isControl()) {
			return network.printlns().isEmpty() && network.doBricks().size() < 2
					? ConnectionStatus.GREY : ConnectionStatus.GREEN;
		}
		return network.strings().size() == 1 && !network.printlns().isEmpty() ? ConnectionStatus.BLUE : ConnectionStatus.GREY;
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
		ArrayDeque<BlockPos> todo = new ArrayDeque<>();
		todo.add(changed);
		for (Direction direction : Direction.values()) {
			todo.add(changed.relative(direction));
		}

		Set<BlockPos> done = new HashSet<>();
		Set<BlockPos> bricksToCheck = new HashSet<>();
		while (!todo.isEmpty() && done.size() < MAX_NETWORK_SIZE * 4) {
			BlockPos seed = todo.poll();
			BlockState state = level.getBlockState(seed);
			if (isConnection(state) && !done.contains(seed)) {
				Network network = network(level, seed);
				done.addAll(network.wires());
				recolor(level, network);
				// A println's or "do" brick's color depends on the networks touching it.
				bricksToCheck.addAll(network.printlns());
				for (BlockPos brick : network.doBricks().keySet()) {
					bricksToCheck.add(brick);
					// Who starts which line can change further along nested "do" bricks.
					todo.addAll(adjacentConnections(level, brick));
				}
			} else if (state.is(ModBricks.PRINTLN_BRICK) || isSequence(state)) {
				bricksToCheck.add(seed);
			}
		}
		for (BlockPos pos : bricksToCheck) {
			BlockState state = level.getBlockState(pos);
			if (state.is(ModBricks.PRINTLN_BRICK)) {
				setIfChanged(level, pos, state.setValue(PrintlnBrickBlock.ERROR, printlnHasError(level, pos)));
			} else if (isSequence(state)) {
				List<BlockPos> wires = adjacentConnections(level, pos);
				boolean error = wires.size() > 2 || networksAround(level, pos).size() < wires.size();
				setIfChanged(level, pos, state.setValue(SequenceBrickBlock.ERROR, error));
			}
		}
	}

	private static void recolor(Level level, Network network) {
		ConnectionStatus status = status(level, network);
		for (BlockPos wire : network.wires()) {
			setIfChanged(level, wire, level.getBlockState(wire).setValue(ConnectionBrickBlock.STATUS, status));
		}
	}

	/** Gives the network at {@code wire} its normal color again (switches its light off). */
	public static void refresh(Level level, BlockPos wire) {
		if (isConnection(level.getBlockState(wire))) {
			recolor(level, network(level, wire));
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
		String problem = problem(level, network);
		if (problem != null) {
			return new Input.Problem(problem);
		}
		if (network.strings().isEmpty()) {
			return new Input.Problem("progjourney.problem.no_string");
		}
		return new Input.Value(stringValue(level, network.strings().get(0)));
	}

	/**
	 * One step of a running "do" brick: light {@code wire}, then run {@code println} or the nested
	 * "do" brick {@code inner} (at most one is not null; a wire with more things has a step for each).
	 */
	public record Step(BlockPos wire, BlockPos println, BlockPos inner) {
	}

	/** The steps a "do" brick will take, in order, or the reason it cannot run. */
	public sealed interface Plan {
		record Steps(List<Step> steps) implements Plan {
		}

		record Problem(String key) implements Plan {
		}
	}

	/**
	 * Follows the line the "do" brick at {@code brick} starts and lists its steps.
	 *
	 * @param from the wire piece it is reached from when it is nested, or null when it is started itself
	 */
	public static Plan planSequence(Level level, BlockPos brick, BlockPos from) {
		List<BlockPos> wires = adjacentConnections(level, brick);
		if (wires.isEmpty()) {
			return new Plan.Problem("progjourney.problem.sequence_nothing");
		}
		List<Network> around = networksAround(level, brick);
		if (wires.size() > 2 || around.size() < wires.size()) {
			return new Plan.Problem(SEQUENCE_ONE_OUTPUT);
		}
		Network network;
		if (from == null) {
			if (isNested(level, brick)) {
				return new Plan.Problem(NOT_TOP);
			}
			if (around.size() == 2) {
				return new Plan.Problem("progjourney.problem.two_connections");
			}
			network = around.get(0);
		} else {
			List<Network> out = around.stream().filter(n -> !n.wires().contains(from)).toList();
			if (out.isEmpty()) {
				return new Plan.Problem("progjourney.problem.sequence_nothing");
			}
			network = out.get(0);
		}
		String problem = problem(level, network);
		if (problem != null) {
			return new Plan.Problem(problem);
		}
		if (!startersOf(level, network).equals(List.of(brick))) {
			return new Plan.Problem("progjourney.problem.two_sequences");
		}
		if (network.printlns().isEmpty() && network.doBricks().size() < 2) {
			return new Plan.Problem("progjourney.problem.sequence_no_println");
		}

		return new Plan.Steps(new TreeWalk(level, network, brick).steps);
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
		String problem = problem(level, network);
		if (problem != null) {
			return Component.translatable(problem).withStyle(ChatFormatting.RED);
		}
		if (network.isControl()) {
			if (network.printlns().isEmpty() && network.doBricks().size() > 1) {
				return Component.translatable("progjourney.connection.controls_inner").withStyle(ChatFormatting.WHITE);
			}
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

	/** A "do" brick's speed (and count), whether it is running, or what stops it from running. */
	public static Component sequenceValue(Level level, BlockPos pos) {
		SequenceBrickBlockEntity brick = level.getBlockEntity(pos) instanceof SequenceBrickBlockEntity found ? found : null;
		int speed = brick != null ? brick.getSpeed() : SequenceBrickBlockEntity.DEFAULT_SPEED;
		Component speedText = Component.translatable("progjourney.sequence.speed", speed).withStyle(ChatFormatting.AQUA);
		if (brick != null && brick.getMode() == DoMode.TIMES) {
			speedText = Component.empty().append(speedText).append(", ")
					.append(Component.translatable("progjourney.sequence.count", brick.getCount())
							.withStyle(ChatFormatting.AQUA));
		}
		if (brick != null && brick.isRunning()) {
			Component running = brick.getMode() == DoMode.TIMES
					? Component.translatable("progjourney.sequence.running_round", brick.getRound(), brick.getCount())
					: Component.translatable("progjourney.sequence.running");
			return Component.empty().append(speedText).append(" \u2013 ")
					.append(running.copy().withStyle(ChatFormatting.YELLOW));
		}
		if (planSequence(level, pos, null) instanceof Plan.Problem problem) {
			if (problem.key().equals(NOT_TOP)) {
				return Component.empty().append(speedText).append(" \u2013 ")
						.append(Component.translatable("progjourney.sequence.inner").withStyle(ChatFormatting.GRAY));
			}
			return Component.empty().append(speedText).append(" – ")
					.append(Component.translatable(problem.key()).withStyle(ChatFormatting.RED));
		}
		return speedText;
	}

	private static Component quoted(String value) {
		return Component.literal("\"" + value + "\"").withStyle(ChatFormatting.GREEN);
	}
}
