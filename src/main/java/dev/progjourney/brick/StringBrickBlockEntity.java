package dev.progjourney.brick;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** Remembers the text a String brick holds. Saved with the world. */
public class StringBrickBlockEntity extends BlockEntity {
	public static final int MAX_LENGTH = 64;

	private String value = "";

	public StringBrickBlockEntity(BlockPos pos, BlockState state) {
		super(ModBricks.STRING_BRICK_ENTITY, pos, state);
	}

	public String getValue() {
		return value;
	}

	public void setValue(String value) {
		this.value = value;
		setChanged();
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		output.putString("value", value);
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		value = input.getStringOr("value", "");
	}
}
