package dev.progjourney.brick;

import dev.progjourney.circuit.Circuit;
import dev.progjourney.circuit.Runner;
import dev.progjourney.network.OpenSequenceScreenPayload;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * The sequence brick: runs the printlns on its line one after another, at an adjustable speed.
 * The "forever" brick is the same block with {@code loop} set: it starts over each time it reaches the end.
 * Both accept one connection; with more they turn red.
 */
public class SequenceBrickBlock extends BaseEntityBlock {
	/** True when more than one connection touches this brick. */
	public static final BooleanProperty ERROR = BooleanProperty.create("error");

	private final boolean loop;

	public SequenceBrickBlock(Properties properties, boolean loop) {
		super(properties);
		this.loop = loop;
		registerDefaultState(defaultBlockState().setValue(ERROR, false));
	}

	/** True for the "forever" brick. */
	public boolean isLoop() {
		return loop;
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(ERROR);
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new SequenceBrickBlockEntity(pos, state);
	}

	@Override
	public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state,
			BlockEntityType<T> type) {
		return level.isClientSide() ? null
				: createTickerHelper(type, ModBricks.SEQUENCE_BRICK_ENTITY, SequenceBrickBlockEntity::serverTick);
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
			BlockHitResult hit) {
		if (player instanceof ServerPlayer serverPlayer
				&& level.getBlockEntity(pos) instanceof SequenceBrickBlockEntity brick) {
			if (state.getValue(ERROR)) {
				Runner.sendError(serverPlayer, Circuit.SEQUENCE_ONE_OUTPUT);
			} else {
				ServerPlayNetworking.send(serverPlayer, new OpenSequenceScreenPayload(pos, brick.getSpeed(), brick.isRunning(), loop));
			}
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
