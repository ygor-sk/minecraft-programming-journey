package dev.progjourney.brick;

import dev.progjourney.circuit.Circuit;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Shared placement/removal hooks: whenever a brick appears or disappears,
 * the wiring around it is re-checked so the colors stay correct.
 */
final class CircuitBrick {
	private CircuitBrick() {
	}

	static void placed(BlockState state, Level level, BlockPos pos, BlockState oldState) {
		// onPlace also fires when only our color changes; ignore those.
		if (!level.isClientSide() && !oldState.is(state.getBlock())) {
			Circuit.update(level, pos);
		}
	}

	static void removed(BlockState state, ServerLevel level, BlockPos pos) {
		if (!level.getBlockState(pos).is(state.getBlock())) {
			Circuit.update(level, pos);
		}
	}
}
