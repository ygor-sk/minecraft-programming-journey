package dev.progjourney.circuit;

import dev.progjourney.brick.ConnectionBrickBlock;
import dev.progjourney.brick.ConnectionStatus;
import dev.progjourney.brick.ModBricks;
import dev.progjourney.brick.PrintlnBrickBlock;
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
 * A network is
 * <ul>
 *   <li><b>red</b> when it touches two or more Strings (a value can only come from one place),</li>
 *   <li><b>green</b> when it touches exactly one String and at least one println,</li>
 *   <li><b>grey</b> otherwise (not fully connected yet).</li>
 * </ul>
 * A println accepts one input: when more than one connection brick touches it, it turns red.
 * A String can be touched on all six sides.
 */
public final class Circuit {
	public static final String ONLY_ONE_INPUT = "Only one input possible.";

	/** Stop following a connection after this many bricks, so huge builds cannot lag the game. */
	private static final int MAX_NETWORK_SIZE = 512;

	private Circuit() {
	}

	/** Everything one network of connection bricks touches. */
	public record Network(Set<BlockPos> wires, List<BlockPos> strings, List<BlockPos> printlns) {
		public ConnectionStatus status() {
			if (strings.size() > 1) {
				return ConnectionStatus.RED;
			}
			if (strings.size() == 1 && !printlns.isEmpty()) {
				return ConnectionStatus.GREEN;
			}
			return ConnectionStatus.GREY;
		}

		String redReason() {
			return "A connection cannot connect two Strings.";
		}
	}

	/** True for every brick a wire attaches to (other wires, Strings and printlns). */
	public static boolean isCircuitBrick(BlockState state) {
		return isConnection(state) || state.is(ModBricks.STRING_BRICK) || state.is(ModBricks.PRINTLN_BRICK);
	}

	private static boolean isConnection(BlockState state) {
		return state.is(ModBricks.CONNECTION_BRICK);
	}

	/** Collects the connection network containing {@code start} (which must be a connection brick). */
	public static Network network(Level level, BlockPos start) {
		Set<BlockPos> wires = new HashSet<>();
		Set<BlockPos> strings = new LinkedHashSet<>();
		Set<BlockPos> printlns = new LinkedHashSet<>();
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
				}
			}
		}
		return new Network(wires, new ArrayList<>(strings), new ArrayList<>(printlns));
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

	/**
	 * Re-checks the wiring around {@code changed} (a brick was just placed or removed there)
	 * and recolors the affected bricks.
	 */
	public static void update(Level level, BlockPos changed) {
		Set<BlockPos> seeds = new HashSet<>();
		seeds.add(changed);
		for (Direction direction : Direction.values()) {
			seeds.add(changed.relative(direction));
		}

		Set<BlockPos> done = new HashSet<>();
		for (BlockPos seed : seeds) {
			BlockState state = level.getBlockState(seed);
			if (isConnection(state) && !done.contains(seed)) {
				Network network = network(level, seed);
				done.addAll(network.wires());
				ConnectionStatus status = network.status();
				for (BlockPos wire : network.wires()) {
					setIfChanged(level, wire, level.getBlockState(wire).setValue(ConnectionBrickBlock.STATUS, status));
				}
			} else if (state.is(ModBricks.PRINTLN_BRICK)) {
				boolean error = adjacentConnections(level, seed).size() > 1;
				setIfChanged(level, seed, state.setValue(PrintlnBrickBlock.ERROR, error));
			}
		}
	}

	private static void setIfChanged(Level level, BlockPos pos, BlockState newState) {
		if (level.getBlockState(pos) != newState) {
			// Only tell clients about the new color; no neighbor updates, so nothing cascades.
			level.setBlock(pos, newState, Block.UPDATE_CLIENTS);
		}
	}

	/** Works out what the println at {@code pos} would print. */
	public static Input resolveInput(Level level, BlockPos pos) {
		List<BlockPos> connections = adjacentConnections(level, pos);
		if (connections.isEmpty()) {
			return new Input.Problem("Nothing is connected. Use a connection brick to connect a String brick.");
		}
		if (connections.size() > 1) {
			return new Input.Problem(ONLY_ONE_INPUT);
		}
		Network network = network(level, connections.get(0));
		if (network.status() == ConnectionStatus.RED) {
			return new Input.Problem(network.redReason());
		}
		if (network.strings().isEmpty()) {
			return new Input.Problem("The connection does not lead to a String brick yet.");
		}
		return new Input.Value(stringValue(level, network.strings().get(0)));
	}

	private static String stringValue(Level level, BlockPos pos) {
		return level.getBlockEntity(pos) instanceof StringBrickBlockEntity brick ? brick.getValue() : "";
	}

	/** The chat line shown when a connection brick is right-clicked. */
	public static Component describeConnection(Level level, BlockPos pos) {
		Network network = network(level, pos);
		Component prefix = Component.literal("[Connection] ").withStyle(ChatFormatting.GRAY);
		return switch (network.status()) {
			case RED -> Component.empty().append(prefix)
					.append(Component.literal(network.redReason()).withStyle(ChatFormatting.RED));
			case GREEN -> Component.empty().append(prefix)
					.append(Component.literal("carries ").withStyle(ChatFormatting.WHITE))
					.append(quoted(stringValue(level, network.strings().get(0))));
			case GREY -> network.strings().isEmpty()
					? Component.empty().append(prefix).append(Component.literal(
							"carries nothing. Connect it to a String brick.").withStyle(ChatFormatting.WHITE))
					: Component.empty().append(prefix)
							.append(Component.literal("carries ").withStyle(ChatFormatting.WHITE))
							.append(quoted(stringValue(level, network.strings().get(0))))
							.append(Component.literal(", but no println reads it yet.").withStyle(ChatFormatting.WHITE));
		};
	}

	private static Component quoted(String value) {
		return Component.literal("\"" + value + "\"").withStyle(ChatFormatting.GREEN);
	}
}
