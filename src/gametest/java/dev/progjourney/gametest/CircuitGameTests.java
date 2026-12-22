package dev.progjourney.gametest;

import dev.progjourney.brick.ConnectionBrickBlock;
import dev.progjourney.brick.ConnectionStatus;
import dev.progjourney.brick.ModBricks;
import dev.progjourney.brick.PrintlnBrickBlock;
import dev.progjourney.brick.StringBrickBlockEntity;
import dev.progjourney.circuit.Circuit;
import dev.progjourney.circuit.Input;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.PipeBlock;

/** Checks the wiring rules by building small circuits in a test world. */
public class CircuitGameTests {
	private static final BlockPos A = new BlockPos(1, 1, 1);
	private static final BlockPos B = new BlockPos(2, 1, 1);
	private static final BlockPos C = new BlockPos(3, 1, 1);
	private static final BlockPos D = new BlockPos(4, 1, 1);
	private static final BlockPos E = new BlockPos(5, 1, 1);

	private static void assertWire(GameTestHelper helper, BlockPos pos, ConnectionStatus status) {
		helper.assertBlockProperty(pos, ConnectionBrickBlock.STATUS, status);
	}

	private static void setString(GameTestHelper helper, BlockPos pos, String value) {
		helper.setBlock(pos, ModBricks.STRING_BRICK);
		if (helper.getLevel().getBlockEntity(helper.absolutePos(pos)) instanceof StringBrickBlockEntity brick) {
			brick.setValue(value);
		}
	}

	private static Input input(GameTestHelper helper, BlockPos println) {
		return Circuit.resolveInput(helper.getLevel(), helper.absolutePos(println));
	}

	@GameTest
	public void loneConnectionIsGrey(GameTestHelper helper) {
		helper.setBlock(A, ModBricks.CONNECTION_BRICK);
		assertWire(helper, A, ConnectionStatus.GREY);
		helper.succeed();
	}

	@GameTest
	public void stringToPrintlnIsGreenAndCarriesValue(GameTestHelper helper) {
		setString(helper, A, "hello");
		helper.setBlock(B, ModBricks.CONNECTION_BRICK);
		helper.setBlock(C, ModBricks.CONNECTION_BRICK);
		assertWire(helper, B, ConnectionStatus.GREY);
		helper.setBlock(D, ModBricks.PRINTLN_BRICK);
		assertWire(helper, B, ConnectionStatus.GREEN);
		assertWire(helper, C, ConnectionStatus.GREEN);
		helper.assertValueEqual(input(helper, D), new Input.Value("hello"), "println input");

		// Breaking the String makes the connection grey again.
		helper.destroyBlock(A);
		assertWire(helper, B, ConnectionStatus.GREY);
		helper.succeed();
	}

	@GameTest
	public void twoStringsIsRed(GameTestHelper helper) {
		setString(helper, A, "a");
		helper.setBlock(B, ModBricks.CONNECTION_BRICK);
		setString(helper, C, "b");
		assertWire(helper, B, ConnectionStatus.RED);
		helper.succeed();
	}

	@GameTest
	public void twoPrintlnsWithoutStringIsGrey(GameTestHelper helper) {
		helper.setBlock(A, ModBricks.PRINTLN_BRICK);
		helper.setBlock(B, ModBricks.CONNECTION_BRICK);
		helper.setBlock(C, ModBricks.PRINTLN_BRICK);
		assertWire(helper, B, ConnectionStatus.GREY);
		helper.succeed();
	}

	@GameTest
	public void oneWireFeedsTwoPrintlns(GameTestHelper helper) {
		// println - wire - println, with the String hanging off the wire's side.
		helper.setBlock(A, ModBricks.PRINTLN_BRICK);
		helper.setBlock(B, ModBricks.CONNECTION_BRICK);
		helper.setBlock(C, ModBricks.PRINTLN_BRICK);
		setString(helper, B.north(), "both");
		assertWire(helper, B, ConnectionStatus.GREEN);
		helper.assertValueEqual(input(helper, A), new Input.Value("both"), "left println input");
		helper.assertValueEqual(input(helper, C), new Input.Value("both"), "right println input");

		// A second String on the same wire makes it red.
		setString(helper, B.south(), "other");
		assertWire(helper, B, ConnectionStatus.RED);
		helper.succeed();
	}

	@GameTest
	public void wireBendsAndBranchesTowardsBricks(GameTestHelper helper) {
		helper.setBlock(B, ModBricks.CONNECTION_BRICK);
		helper.setBlock(B.east(), ModBricks.CONNECTION_BRICK);
		helper.setBlock(B.north(), ModBricks.STRING_BRICK);
		// B now bends: arms east and north only.
		helper.assertBlockProperty(B, PipeBlock.EAST, true);
		helper.assertBlockProperty(B, PipeBlock.NORTH, true);
		helper.assertBlockProperty(B, PipeBlock.WEST, false);
		helper.assertBlockProperty(B, PipeBlock.UP, false);
		helper.assertBlockProperty(B.east(), PipeBlock.WEST, true);

		// A println below makes it branch; removing the String takes that arm away.
		helper.setBlock(B.below(), ModBricks.PRINTLN_BRICK);
		helper.assertBlockProperty(B, PipeBlock.DOWN, true);
		helper.destroyBlock(B.north());
		helper.assertBlockProperty(B, PipeBlock.NORTH, false);
		helper.succeed();
	}

	@GameTest
	public void printlnWithTwoConnectionsIsRed(GameTestHelper helper) {
		helper.setBlock(B, ModBricks.PRINTLN_BRICK);
		helper.setBlock(A, ModBricks.CONNECTION_BRICK);
		helper.assertBlockProperty(B, PrintlnBrickBlock.ERROR, false);
		helper.setBlock(C, ModBricks.CONNECTION_BRICK);
		helper.assertBlockProperty(B, PrintlnBrickBlock.ERROR, true);
		helper.assertValueEqual(input(helper, B), new Input.Problem(Circuit.ONLY_ONE_INPUT), "println input");

		helper.destroyBlock(C);
		helper.assertBlockProperty(B, PrintlnBrickBlock.ERROR, false);
		helper.succeed();
	}

	@GameTest
	public void stringFeedsTwoPrintlnsThroughSeparateConnections(GameTestHelper helper) {
		helper.setBlock(A, ModBricks.PRINTLN_BRICK);
		helper.setBlock(B, ModBricks.CONNECTION_BRICK);
		setString(helper, C, "hi");
		helper.setBlock(D, ModBricks.CONNECTION_BRICK);
		helper.setBlock(E, ModBricks.PRINTLN_BRICK);
		assertWire(helper, B, ConnectionStatus.GREEN);
		assertWire(helper, D, ConnectionStatus.GREEN);
		helper.assertValueEqual(input(helper, A), new Input.Value("hi"), "left println input");
		helper.assertValueEqual(input(helper, E), new Input.Value("hi"), "right println input");
		helper.succeed();
	}
	@GameTest
	public void stackedWiresCarryValueUpwards(GameTestHelper helper) {
		// String on the ground, a 3-high wire tower, println on top.
		setString(helper, A, "up");
		helper.setBlock(A.above(), ModBricks.CONNECTION_BRICK);
		helper.setBlock(A.above(2), ModBricks.CONNECTION_BRICK);
		helper.setBlock(A.above(3), ModBricks.CONNECTION_BRICK);
		helper.setBlock(A.above(4), ModBricks.PRINTLN_BRICK);
		helper.assertBlockProperty(A.above(2), PipeBlock.UP, true);
		helper.assertBlockProperty(A.above(2), PipeBlock.DOWN, true);
		assertWire(helper, A.above(2), ConnectionStatus.GREEN);
		helper.assertValueEqual(input(helper, A.above(4)), new Input.Value("up"), "println input");
		helper.succeed();
	}

	@GameTest
	public void stringTextIsSentToPlayers(GameTestHelper helper) {
		setString(helper, A, "visible");
		var brick = (StringBrickBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(A));
		var tag = brick.getUpdateTag(helper.getLevel().registryAccess());
		helper.assertValueEqual(tag.getStringOr("value", ""), "visible", "value in update tag");
		helper.succeed();
	}
}
