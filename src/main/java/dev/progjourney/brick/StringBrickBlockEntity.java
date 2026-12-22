package dev.progjourney.brick;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderGetter;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** Remembers the text a String brick holds. Saved with the world and sent to players, so they can see it. */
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
		if (level != null && !level.isClientSide()) {
			// Tell nearby players about the new text.
			level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
		}
	}

	@Override
	public Packet<ClientGamePacketListener> getUpdatePacket() {
		return ClientboundBlockEntityDataPacket.create(this);
	}

	@Override
	public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
		return saveCustomOnly(registries);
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
