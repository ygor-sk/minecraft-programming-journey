package dev.progjourney.brick;

import dev.progjourney.circuit.Circuit;
import dev.progjourney.circuit.Input;
import dev.progjourney.network.OpenPrintlnScreenPayload;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * The println brick: {@code print(input)}. It prints whatever value arrives
 * through its single connection. Turns red when more than one connection touches it.
 */
public class PrintlnBrickBlock extends Block {
	/** True when more than one connection touches this brick. */
	public static final BooleanProperty ERROR = BooleanProperty.create("error");

	public PrintlnBrickBlock(Properties properties) {
		super(properties);
		registerDefaultState(defaultBlockState().setValue(ERROR, false));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(ERROR);
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
			BlockHitResult hit) {
		if (player instanceof ServerPlayer serverPlayer) {
			if (state.getValue(ERROR)) {
				serverPlayer.sendSystemMessage(Component.translatable("progjourney.console.error").withStyle(ChatFormatting.RED)
						.append(" ").append(Component.translatable(Circuit.ONLY_ONE_INPUT).withStyle(ChatFormatting.WHITE)));
			} else {
				Input input = Circuit.resolveInput(level, pos);
				ServerPlayNetworking.send(serverPlayer, new OpenPrintlnScreenPayload(pos, input.isValue(), input.text()));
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
