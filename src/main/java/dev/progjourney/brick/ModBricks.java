package dev.progjourney.brick;

import dev.progjourney.ProgrammingJourney;
import java.util.Set;
import java.util.function.Function;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

/** Registers every code brick (block + item, and a block entity where the brick stores data). */
public final class ModBricks {
	public static final Block PRINTLN_BRICK = registerBrick("println_brick", PrintlnBrickBlock::new,
			BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).strength(1.0f).lightLevel(state -> 7));

	public static final Block STRING_BRICK = registerBrick("string_brick", StringBrickBlock::new,
			BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GREEN).strength(1.0f).lightLevel(state -> 7));

	public static final Block CONNECTION_BRICK = registerBrick("connection_brick", ConnectionBrickBlock::new,
			BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY).strength(0.2f).noOcclusion()
					.lightLevel(state -> state.getValue(ConnectionBrickBlock.STATUS) == ConnectionStatus.LIT ? 10 : 0));

	/** "Do once". (Its id is still sequence_brick, so bricks in existing worlds keep working.) */
	public static final Block SEQUENCE_BRICK = registerBrick("sequence_brick",
			properties -> new SequenceBrickBlock(properties, DoMode.ONCE),
			BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLUE).strength(1.0f).lightLevel(state -> 7));

	/** "Do n times": runs its line 1 to 10 times. */
	public static final Block REPEAT_BRICK = registerBrick("repeat_brick",
			properties -> new SequenceBrickBlock(properties, DoMode.TIMES),
			BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_ORANGE).strength(1.0f).lightLevel(state -> 7));

	/** "Do forever": starts again each time it reaches the end. */
	public static final Block LOOP_BRICK = registerBrick("loop_brick",
			properties -> new SequenceBrickBlock(properties, DoMode.FOREVER),
			BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE).strength(1.0f).lightLevel(state -> 7));

	public static final BlockEntityType<StringBrickBlockEntity> STRING_BRICK_ENTITY = Registry.register(
			BuiltInRegistries.BLOCK_ENTITY_TYPE,
			ProgrammingJourney.id("string_brick"),
			new BlockEntityType<>(StringBrickBlockEntity::new, Set.of(STRING_BRICK)));

	public static final BlockEntityType<SequenceBrickBlockEntity> SEQUENCE_BRICK_ENTITY = Registry.register(
			BuiltInRegistries.BLOCK_ENTITY_TYPE,
			ProgrammingJourney.id("sequence_brick"),
			new BlockEntityType<>(SequenceBrickBlockEntity::new, Set.of(SEQUENCE_BRICK, REPEAT_BRICK, LOOP_BRICK)));

	private ModBricks() {
	}

	private static Block registerBrick(String name, Function<BlockBehaviour.Properties, Block> factory,
			BlockBehaviour.Properties properties) {
		ResourceKey<Block> blockKey = ResourceKey.create(Registries.BLOCK, ProgrammingJourney.id(name));
		Block block = Registry.register(BuiltInRegistries.BLOCK, blockKey, factory.apply(properties.setId(blockKey)));

		ResourceKey<Item> itemKey = ResourceKey.create(Registries.ITEM, ProgrammingJourney.id(name));
		Registry.register(BuiltInRegistries.ITEM, itemKey,
				new BlockItem(block, new Item.Properties().setId(itemKey).useBlockDescriptionPrefix()));
		return block;
	}

	public static void register() {
		// The static fields above do the registering; calling this makes sure the class is loaded.
		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.FUNCTIONAL_BLOCKS).register(output -> {
			output.accept(STRING_BRICK);
			output.accept(CONNECTION_BRICK);
			output.accept(PRINTLN_BRICK);
			output.accept(SEQUENCE_BRICK);
			output.accept(REPEAT_BRICK);
			output.accept(LOOP_BRICK);
		});
	}
}
