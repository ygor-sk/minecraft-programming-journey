package dev.progjourney.brick;

import dev.progjourney.circuit.Circuit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * A connection brick: a thin wire that carries a value from a String to printlns. It reaches out
 * towards every neighboring brick (other wires, Strings, printlns), so it bends around corners and
 * branches by itself. Touching wires join into one longer connection. Right-click to see the value it carries.
 */
public class ConnectionBrickBlock extends PipeBlock {
	public static final EnumProperty<ConnectionStatus> STATUS = EnumProperty.create("status", ConnectionStatus.class);

	/** Wire thickness in pixels (a full block is 16). */
	private static final float WIRE_WIDTH = 4.0f;

	public ConnectionBrickBlock(Properties properties) {
		super(WIRE_WIDTH, properties);
		BlockState state = defaultBlockState().setValue(STATUS, ConnectionStatus.GREY);
		for (Direction direction : Direction.values()) {
			state = state.setValue(PROPERTY_BY_DIRECTION.get(direction), false);
		}
		registerDefaultState(state);
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(NORTH, EAST, SOUTH, WEST, UP, DOWN, STATUS);
	}

	/** Which sides the wire reaches out to, based on the bricks around it. */
	private BlockState withArms(BlockState state, BlockGetter level, BlockPos pos) {
		for (Direction direction : Direction.values()) {
			boolean attached = Circuit.isCircuitBrick(level.getBlockState(pos.relative(direction)));
			state = state.setValue(PROPERTY_BY_DIRECTION.get(direction), attached);
		}
		return state;
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		return withArms(defaultBlockState(), context.getLevel(), context.getClickedPos());
	}

	@Override
	protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
			Direction direction, BlockPos neighborPos, BlockState neighborState, RandomSource random) {
		return state.setValue(PROPERTY_BY_DIRECTION.get(direction), Circuit.isCircuitBrick(neighborState));
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
			BlockHitResult hit) {
		if (player instanceof ServerPlayer serverPlayer) {
			serverPlayer.sendSystemMessage(Circuit.describeConnection(level, pos));
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
		CircuitBrick.placed(state, level, pos, oldState);
	}

	@Override
	protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
		CircuitBrick.removed(state, level, pos);
	}
}
