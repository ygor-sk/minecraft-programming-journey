package dev.progjourney.brick;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** Remembers the message a println brick prints. Saved with the world. */
public class PrintlnBrickBlockEntity extends BlockEntity {
	public static final int MAX_MESSAGE_LENGTH = 64;

	private String message = "";

	public PrintlnBrickBlockEntity(BlockPos pos, BlockState state) {
		super(ModBricks.PRINTLN_BRICK_ENTITY, pos, state);
	}

	public String getMessage() {
		return message;
	}

	public void setMessage(String message) {
		this.message = message;
		setChanged();
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		output.putString("message", message);
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		message = input.getStringOr("message", "");
	}
}
