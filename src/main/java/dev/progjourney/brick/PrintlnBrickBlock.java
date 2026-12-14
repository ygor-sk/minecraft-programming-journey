package dev.progjourney.brick;

import dev.progjourney.network.OpenPrintlnEditorPayload;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * The println brick: a block that holds one line of code, {@code System.out.println("...")}.
 * Right-click it to open the code editor.
 */
public class PrintlnBrickBlock extends BaseEntityBlock {
	public PrintlnBrickBlock(Properties properties) {
		super(properties);
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new PrintlnBrickBlockEntity(pos, state);
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
			BlockHitResult hit) {
		if (player instanceof ServerPlayer serverPlayer
				&& level.getBlockEntity(pos) instanceof PrintlnBrickBlockEntity brick) {
			ServerPlayNetworking.send(serverPlayer, new OpenPrintlnEditorPayload(pos, brick.getMessage()));
		}
		return InteractionResult.SUCCESS;
	}
}
