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
import java.util.Objects;
import java.util.stream.Stream;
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
		return Circuit.planSequence(helper.getLevel(), helper.absolutePos(sequence), null);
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

	/** Checks which bricks the program starting at {@code start} runs, and in which order. */
	private static void assertRunOrder(GameTestHelper helper, BlockPos start, BlockPos... expected) {
		if (!(plan(helper, start) instanceof Circuit.Plan.Steps(List<Circuit.Step> steps))) {
			throw helper.assertionException("expected a runnable plan, got " + plan(helper, start));
		}
		List<BlockPos> actual = steps.stream().map(step -> step.println() != null ? step.println() : step.inner())
				.filter(Objects::nonNull).toList();
		helper.assertValueEqual(actual, Stream.of(expected).map(helper::absolutePos).toList(), "run order");
	}

	@GameTest
	public void branchesRunLeftThenRightThenStraight(GameTestHelper helper) {
		// Heading east from (0,3): the wire at (2,3) goes on in three directions.
		helper.setBlock(at(0, 3), ModBricks.SEQUENCE_BRICK);
		for (BlockPos pos : List.of(at(1, 3), at(2, 3), at(3, 3), at(2, 2), at(2, 4))) {
			wire(helper, pos);
		}
		helper.setBlock(at(4, 3), ModBricks.PRINTLN_BRICK);
		helper.setBlock(at(2, 5), ModBricks.PRINTLN_BRICK);
		helper.setBlock(at(2, 1), ModBricks.PRINTLN_BRICK);
		assertWire(helper, at(2, 3), ConnectionStatus.GREEN);
		assertRunOrder(helper, at(0, 3), at(2, 1), at(2, 5), at(4, 3));
		helper.succeed();
	}

	@GameTest
	public void twoPrintlnsAtTheSameSpotRunInOrder(GameTestHelper helper) {
		helper.setBlock(at(1, 2), ModBricks.SEQUENCE_BRICK);
		wire(helper, at(2, 2));
		helper.setBlock(at(2, 1), ModBricks.PRINTLN_BRICK);
		helper.setBlock(at(2, 3), ModBricks.PRINTLN_BRICK);
		assertWire(helper, at(2, 2), ConnectionStatus.GREEN);
		assertRunOrder(helper, at(1, 2), at(2, 1), at(2, 3));
		helper.succeed();
	}

	@GameTest(maxTicks = 200)
	public void nestedDoBrickOnABranchRunsBeforeTheRestOfTheLine(GameTestHelper helper) {
		// Do (5,3) heads west; a branch goes up to Do n times (3,1), the line goes on to println (1,3).
		helper.setBlock(at(5, 3), ModBricks.SEQUENCE_BRICK);
		for (BlockPos pos : List.of(at(4, 3), at(3, 3), at(2, 3), at(3, 2), at(4, 1))) {
			wire(helper, pos);
		}
		helper.setBlock(at(1, 3), ModBricks.PRINTLN_BRICK);
		helper.setBlock(at(3, 1), ModBricks.REPEAT_BRICK);
		helper.setBlock(at(5, 1), ModBricks.PRINTLN_BRICK);
		assertWire(helper, at(3, 3), ConnectionStatus.GREEN);
		assertWire(helper, at(3, 2), ConnectionStatus.GREEN);
		assertWire(helper, at(4, 1), ConnectionStatus.GREEN);
		assertRunOrder(helper, at(5, 3), at(3, 1), at(1, 3));

		SequenceBrickBlockEntity outer = sequenceAt(helper, at(5, 3));
		SequenceBrickBlockEntity inner = sequenceAt(helper, at(3, 1));
		outer.setSpeed(10);
		inner.setSpeed(10);
		outer.start(null);
		boolean[] innerRan = {false};
		boolean[] wentOnTooEarly = {false};
		helper.succeedWhen(() -> {
			if (inner.isRunning()) {
				innerRan[0] = true;
				// The rest of the line waits until the inner brick is done.
				wentOnTooEarly[0] |= helper.getBlockState(at(2, 3)).getValue(ConnectionBrickBlock.STATUS)
						== ConnectionStatus.LIT;
			}
			helper.assertTrue(!wentOnTooEarly[0], "the line went on while the inner brick was running");
			helper.assertTrue(innerRan[0] && !outer.isRunning(), "both should have run and finished");
			assertWire(helper, at(3, 3), ConnectionStatus.GREEN);
		});
	}

	@GameTest
	public void manyBranchesOffOneLineAreGreenButABranchCannotBranch(GameTestHelper helper) {
		helper.setBlock(at(0, 3), ModBricks.SEQUENCE_BRICK);
		for (int x = 1; x <= 5; x++) {
			wire(helper, at(x, 3));
		}
		// Branches at x = 1, 3 and 5, each one wire long.
		for (int x = 1; x <= 5; x += 2) {
			wire(helper, at(x, 2));
			helper.setBlock(at(x, 1), ModBricks.PRINTLN_BRICK);
		}
		helper.setBlock(at(5, 4), ModBricks.PRINTLN_BRICK);
		assertWire(helper, at(1, 3), ConnectionStatus.GREEN);
		assertRunOrder(helper, at(0, 3), at(1, 1), at(3, 1), at(5, 4), at(5, 1));
		// A second println on the first branch makes that branch branch again.
		helper.setBlock(at(0, 2), ModBricks.PRINTLN_BRICK);
		assertWire(helper, at(1, 3), ConnectionStatus.RED);
		helper.assertValueEqual(plan(helper, at(0, 3)), new Circuit.Plan.Problem("progjourney.problem.branch_twice"),
				"plan");
		helper.succeed();
	}

	@GameTest
	public void wiresInALoopAreRed(GameTestHelper helper) {
		helper.setBlock(at(0, 1), ModBricks.SEQUENCE_BRICK);
		for (BlockPos pos : List.of(at(1, 1), at(2, 1), at(2, 2), at(1, 2))) {
			wire(helper, pos);
		}
		helper.setBlock(at(3, 1), ModBricks.PRINTLN_BRICK);
		helper.assertValueEqual(plan(helper, at(0, 1)), new Circuit.Plan.Problem("progjourney.problem.wire_loop"), "plan");
		assertWire(helper, at(1, 1), ConnectionStatus.RED);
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
	public void doBrickWithThreeConnectionsIsRed(GameTestHelper helper) {
		helper.setBlock(at(2, 2), ModBricks.SEQUENCE_BRICK);
		wire(helper, at(1, 2));
		wire(helper, at(3, 2));
		// Two connections are fine (one in, one out, when nested); a third is not.
		helper.assertBlockProperty(at(2, 2), SequenceBrickBlock.ERROR, false);
		wire(helper, at(2, 3));
		helper.assertBlockProperty(at(2, 2), SequenceBrickBlock.ERROR, true);
		helper.succeed();
	}

	@GameTest
	public void twoConnectionsWithoutOuterBrickCannotStart(GameTestHelper helper) {
		helper.setBlock(at(2, 2), ModBricks.SEQUENCE_BRICK);
		wire(helper, at(1, 2));
		wire(helper, at(3, 2));
		helper.assertValueEqual(plan(helper, at(2, 2)), new Circuit.Plan.Problem("progjourney.problem.two_connections"),
				"plan");
		helper.succeed();
	}

	/**
	 * Do once (1,1) - wire (2,1) - Do n times (3,1) - wire (4,1) - println (5,1);
	 * data wire (5,2) - String (5,3).
	 */
	private static void buildNested(GameTestHelper helper) {
		helper.setBlock(at(1, 1), ModBricks.SEQUENCE_BRICK);
		wire(helper, at(2, 1));
		helper.setBlock(at(3, 1), ModBricks.REPEAT_BRICK);
		wire(helper, at(4, 1));
		helper.setBlock(at(5, 1), ModBricks.PRINTLN_BRICK);
		wire(helper, at(5, 2));
		helper.setBlock(at(5, 3), ModBricks.STRING_BRICK);
	}

	@GameTest
	public void nestedDoBrickIsGreenAndNotTopmost(GameTestHelper helper) {
		buildNested(helper);
		assertWire(helper, at(2, 1), ConnectionStatus.GREEN);
		assertWire(helper, at(4, 1), ConnectionStatus.GREEN);
		assertWire(helper, at(5, 2), ConnectionStatus.BLUE);
		helper.assertTrue(Circuit.isNested(helper.getLevel(), helper.absolutePos(at(3, 1))), "inner is nested");
		helper.assertTrue(!Circuit.isNested(helper.getLevel(), helper.absolutePos(at(1, 1))), "outer is topmost");
		helper.assertValueEqual(plan(helper, at(3, 1)), new Circuit.Plan.Problem(Circuit.NOT_TOP), "inner plan");
		SequenceBrickBlockEntity inner = sequenceAt(helper, at(3, 1));
		inner.start(null);
		helper.assertTrue(!inner.isRunning(), "a nested brick cannot be started by itself");
		helper.succeed();
	}

	@GameTest(maxTicks = 200)
	public void nestedDoNTimesRunsAllItsRoundsInsideTheOuterOne(GameTestHelper helper) {
		buildNested(helper);
		SequenceBrickBlockEntity outer = sequenceAt(helper, at(1, 1));
		SequenceBrickBlockEntity inner = sequenceAt(helper, at(3, 1));
		outer.setSpeed(10);
		inner.setSpeed(10);
		inner.setCount(3);
		outer.start(null);
		helper.assertTrue(inner.isRunning(), "the outer line reached the inner brick at once");
		int[] highestRound = {0};
		helper.succeedWhen(() -> {
			highestRound[0] = Math.max(highestRound[0], inner.getRound());
			helper.assertTrue(!outer.isRunning(), "outer should have finished");
			helper.assertTrue(!inner.isRunning(), "inner should have finished");
			helper.assertValueEqual(highestRound[0], 3, "rounds of the inner brick");
			assertWire(helper, at(2, 1), ConnectionStatus.GREEN);
			assertWire(helper, at(4, 1), ConnectionStatus.GREEN);
		});
	}

	@GameTest
	public void twoTopmostDoBricksOnOneConnectionAreRed(GameTestHelper helper) {
		helper.setBlock(at(1, 1), ModBricks.LOOP_BRICK);
		wire(helper, at(2, 1));
		helper.setBlock(at(3, 1), ModBricks.REPEAT_BRICK);
		assertWire(helper, at(2, 1), ConnectionStatus.RED);
		// Giving the inner one its own line makes it nested, and everything valid.
		wire(helper, at(4, 1));
		helper.setBlock(at(5, 1), ModBricks.PRINTLN_BRICK);
		assertWire(helper, at(2, 1), ConnectionStatus.GREEN);
		assertWire(helper, at(4, 1), ConnectionStatus.GREEN);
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
		assertWire(helper, at(3, 2), ConnectionStatus.BLUE);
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

	@GameTest(maxTicks = 200)
	public void doNTimesRunsItsRoundsThenStopsByItself(GameTestHelper helper) {
		buildProgram(helper, ModBricks.REPEAT_BRICK);
		SequenceBrickBlockEntity repeat = sequenceAt(helper, at(1, 1));
		repeat.setSpeed(10);
		repeat.setCount(3);
		repeat.start(null);
		helper.assertValueEqual(repeat.getRound(), 1, "round right after start");
		// At speed 10 a one-wire round takes 4 ticks, so after 4 ticks the second round runs.
		helper.runAfterDelay(4, () -> helper.assertValueEqual(repeat.getRound(), 2, "round after 4 ticks"));
		helper.succeedWhen(() -> {
			helper.assertTrue(!repeat.isRunning(), "do n times should have finished by itself");
			assertWire(helper, at(2, 1), ConnectionStatus.GREEN);
		});
	}
}
