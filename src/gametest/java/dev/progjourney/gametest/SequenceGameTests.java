package dev.progjourney.gametest;

import dev.progjourney.brick.ConnectionBrickBlock;
import dev.progjourney.brick.ConnectionStatus;
import dev.progjourney.brick.ModBricks;
import dev.progjourney.brick.PrintlnBrickBlock;
import dev.progjourney.brick.SequenceBrickBlock;
import dev.progjourney.brick.SequenceBrickBlockEntity;
import dev.progjourney.brick.StringBrickBlockEntity;
import dev.progjourney.circuit.Circuit;
import dev.progjourney.circuit.Input;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;

/** Checks sequence lines: colors, the order printlns run in, and the running light. */
public class SequenceGameTests {
	private static BlockPos at(int x, int z) {
		return new BlockPos(x, 1, z);
	}

	private static void wire(GameTestHelper helper, BlockPos pos) {
		helper.setBlock(pos, ModBricks.CONNECTION_BRICK);
	}

	private static void assertWire(GameTestHelper helper, BlockPos pos, ConnectionStatus status) {
		helper.assertBlockProperty(pos, ConnectionBrickBlock.STATUS, status);
	}

	private static Circuit.Plan plan(GameTestHelper helper, BlockPos sequence) {
		return Circuit.planSequence(helper.getLevel(), helper.absolutePos(sequence));
	}

	@GameTest
	public void lineFromSequenceToPrintlnIsGreen(GameTestHelper helper) {
		helper.setBlock(at(1, 1), ModBricks.SEQUENCE_BRICK);
		wire(helper, at(2, 1));
		wire(helper, at(3, 1));
		assertWire(helper, at(2, 1), ConnectionStatus.GREY);
		helper.setBlock(at(4, 1), ModBricks.PRINTLN_BRICK);
		assertWire(helper, at(2, 1), ConnectionStatus.GREEN);
		assertWire(helper, at(3, 1), ConnectionStatus.GREEN);
		helper.succeed();
	}

	@GameTest
	public void tJunctionRunsPrintlnsInLineOrder(GameTestHelper helper) {
		// sequence - w - w(T to println above) - w - w - println at the end
		helper.setBlock(at(0, 2), ModBricks.SEQUENCE_BRICK);
		for (int x = 1; x <= 4; x++) {
			wire(helper, at(x, 2));
		}
		helper.setBlock(at(2, 1), ModBricks.PRINTLN_BRICK);
		helper.setBlock(at(5, 2), ModBricks.PRINTLN_BRICK);
		assertWire(helper, at(2, 2), ConnectionStatus.GREEN);

		if (!(plan(helper, at(0, 2)) instanceof Circuit.Plan.Steps(List<Circuit.Step> steps))) {
			helper.fail("expected a runnable plan");
			return;
		}
		helper.assertValueEqual(steps.size(), 4, "number of steps");
		helper.assertValueEqual(steps.get(0).wire(), helper.absolutePos(at(1, 2)), "first wire");
		helper.assertValueEqual(steps.get(1).println(), helper.absolutePos(at(2, 1)), "first println");
		helper.assertValueEqual(steps.get(3).println(), helper.absolutePos(at(5, 2)), "second println");
		helper.succeed();
	}

	@GameTest
	public void splitIntoThreeIsRed(GameTestHelper helper) {
		helper.setBlock(at(1, 2), ModBricks.SEQUENCE_BRICK);
		wire(helper, at(2, 2));
		wire(helper, at(3, 2));
		helper.setBlock(at(4, 2), ModBricks.PRINTLN_BRICK);
		assertWire(helper, at(3, 2), ConnectionStatus.GREEN);
		// Two more wires off the same piece: in from the left, out three ways.
		wire(helper, at(3, 1));
		wire(helper, at(3, 3));
		assertWire(helper, at(3, 2), ConnectionStatus.RED);
		helper.assertValueEqual(plan(helper, at(1, 2)),
				new Circuit.Plan.Problem("progjourney.problem.split_three"), "plan");
		helper.succeed();
	}

	@GameTest
	public void twoPrintlnsAtTheSameSpotIsRed(GameTestHelper helper) {
		helper.setBlock(at(1, 2), ModBricks.SEQUENCE_BRICK);
		wire(helper, at(2, 2));
		helper.setBlock(at(2, 1), ModBricks.PRINTLN_BRICK);
		helper.setBlock(at(2, 3), ModBricks.PRINTLN_BRICK);
		assertWire(helper, at(2, 2), ConnectionStatus.RED);
		helper.succeed();
	}

	@GameTest
	public void stringAndSequenceOnOneConnectionIsRed(GameTestHelper helper) {
		helper.setBlock(at(1, 1), ModBricks.SEQUENCE_BRICK);
		wire(helper, at(2, 1));
		helper.setBlock(at(3, 1), ModBricks.STRING_BRICK);
		assertWire(helper, at(2, 1), ConnectionStatus.RED);
		helper.succeed();
	}

	@GameTest
	public void sequenceWithTwoConnectionsIsRed(GameTestHelper helper) {
		helper.setBlock(at(2, 2), ModBricks.SEQUENCE_BRICK);
		wire(helper, at(1, 2));
		helper.assertBlockProperty(at(2, 2), SequenceBrickBlock.ERROR, false);
		wire(helper, at(3, 2));
		helper.assertBlockProperty(at(2, 2), SequenceBrickBlock.ERROR, true);
		helper.succeed();
	}

	/** sequence (1,1) - wire (2,1) - println (3,1); data wire (3,2) - String (3,3). */
	private static void buildProgram(GameTestHelper helper) {
		buildProgram(helper, ModBricks.SEQUENCE_BRICK);
	}

	private static void buildProgram(GameTestHelper helper, net.minecraft.world.level.block.Block starter) {
		helper.setBlock(at(1, 1), starter);
		wire(helper, at(2, 1));
		helper.setBlock(at(3, 1), ModBricks.PRINTLN_BRICK);
		wire(helper, at(3, 2));
		helper.setBlock(at(3, 3), ModBricks.STRING_BRICK);
		if (helper.getLevel().getBlockEntity(helper.absolutePos(at(3, 3))) instanceof StringBrickBlockEntity brick) {
			brick.setValue("x");
		}
	}

	@GameTest
	public void printlnTakesOneDataAndOneControlConnection(GameTestHelper helper) {
		buildProgram(helper);
		helper.assertBlockProperty(at(3, 1), PrintlnBrickBlock.ERROR, false);
		assertWire(helper, at(2, 1), ConnectionStatus.GREEN);
		assertWire(helper, at(3, 2), ConnectionStatus.GREEN);
		helper.assertValueEqual(Circuit.resolveInput(helper.getLevel(), helper.absolutePos(at(3, 1))),
				new Input.Value("x"), "println input");
		helper.succeed();
	}

	@GameTest
	public void runningSequenceLightsTheLineThenSwitchesOff(GameTestHelper helper) {
		buildProgram(helper);
		SequenceBrickBlockEntity sequence =
				(SequenceBrickBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(at(1, 1)));
		sequence.setSpeed(10);
		sequence.start(null);
		assertWire(helper, at(2, 1), ConnectionStatus.LIT);
		helper.assertTrue(sequence.isRunning(), "sequence should be running");
		helper.succeedWhen(() -> {
			helper.assertTrue(!sequence.isRunning(), "sequence should have finished");
			assertWire(helper, at(2, 1), ConnectionStatus.GREEN);
		});
	}

	private static SequenceBrickBlockEntity sequenceAt(GameTestHelper helper, BlockPos pos) {
		return (SequenceBrickBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(pos));
	}

	@GameTest
	public void sequenceCanBeStopped(GameTestHelper helper) {
		buildProgram(helper);
		SequenceBrickBlockEntity sequence = sequenceAt(helper, at(1, 1));
		sequence.setSpeed(1);
		sequence.start(null);
		assertWire(helper, at(2, 1), ConnectionStatus.LIT);
		sequence.stop();
		helper.assertTrue(!sequence.isRunning(), "sequence should have stopped");
		assertWire(helper, at(2, 1), ConnectionStatus.GREEN);
		helper.succeed();
	}

	@GameTest(maxTicks = 200)
	public void foreverKeepsGoingUntilStopped(GameTestHelper helper) {
		buildProgram(helper, ModBricks.LOOP_BRICK);
		SequenceBrickBlockEntity loop = sequenceAt(helper, at(1, 1));
		loop.setSpeed(10);
		loop.start(null);
		// One round takes a few ticks at speed 10; after many rounds it must still be running.
		helper.runAfterDelay(60, () -> {
			helper.assertTrue(loop.isRunning(), "forever should still be running");
			loop.stop();
			helper.assertTrue(!loop.isRunning(), "forever should have stopped");
			assertWire(helper, at(2, 1), ConnectionStatus.GREEN);
			helper.succeed();
		});
	}
}
