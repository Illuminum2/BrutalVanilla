package brutalvanilla.lab.test;

import brutalvanilla.kit.FlitDriver;
import brutalvanilla.kit.FlitRoutine;
import brutalvanilla.kit.GroundPlan;
import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.Species;
import brutalvanilla.lab.gen.CommonPipistrelleFlit;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/** A bat in a cave: out by night through a passage it never flew, home by day, and quiet where there is no way out. */
public final class CaveBatGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int SECOND = 20, FLOOR_Y = 1, SIZE = 25, NIGHT = 18000, DAY = 6000;
	/** Its roost, under the roof of the cave's hall. */
	private static final BlockPos ROOST = new BlockPos(18, FLOOR_Y + 6, 12);
	/** The corners of the passage, a block wide and high: from the hall round three bends and out at the side. */
	private static final List<BlockPos> PASSAGE = List.of(new BlockPos(12, FLOOR_Y + 2, 4), new BlockPos(8, FLOOR_Y + 2, 4),
			new BlockPos(8, FLOOR_Y + 2, 14), new BlockPos(8, FLOOR_Y + 5, 14), new BlockPos(0, FLOOR_Y + 5, 14));
	/** The most blocks one of them may read of the world in a tick in which it looks for a way. */
	private static final int MOST_READS = 2500;

	@GameTest(structure = PAD, maxTicks = 1600, padding = 48, skyAccess = true)
	public void aBatGetsOutOfACaveFromItsRoost(GameTestHelper helper) {
		getsOut(helper, Vec3.atBottomCenterOf(ROOST));
	}

	@GameTest(structure = PAD, maxTicks = 1600, padding = 48, skyAccess = true)
	public void aBatGetsOutOfACaveFromItsFarCorner(GameTestHelper helper) {
		getsOut(helper, new Vec3(23.5, FLOOR_Y + 1, 22.5));
	}

	@GameTest(structure = PAD, maxTicks = 1600, padding = 48, skyAccess = true)
	public void aBatGetsOutOfACaveFromItsPassage(GameTestHelper helper) {
		getsOut(helper, new Vec3(8.5, FLOOR_Y + 2, 9.5));
	}

	@GameTest(structure = PAD, maxTicks = 1600, padding = 48, skyAccess = true)
	public void tenBatsGetOutOfOneCave(GameTestHelper helper) {
		getsOut(helper, IntStream.range(0, 10).mapToObj(i -> new Vec3(14.5 + i % 5 * 2, FLOOR_Y + 1, 8.5 + i / 5 * 6))
				.toArray(Vec3[]::new));
	}

	/** Out on the wing as day breaks, over a cave it never left: it finds the way in and hangs at its roost. */
	@GameTest(structure = PAD, maxTicks = 1200, padding = 48, skyAccess = true)
	public void aBatGetsHomeIntoItsCaveFromOverIt(GameTestHelper helper) {
		getsHome(helper, new Vec3(18.5, FLOOR_Y + 14, 12.5));
	}

	/** Beside the cave, low down and with all of it between the bat and the way in. */
	@GameTest(structure = PAD, maxTicks = 1200, padding = 48, skyAccess = true)
	public void aBatGetsHomeIntoItsCaveFromBehindIt(GameTestHelper helper) {
		// Without ground there it would dive under the pad.
		fill(helper, new BlockPos(SIZE, FLOOR_Y, -10), new BlockPos(SIZE + 14, FLOOR_Y, SIZE + 10), Blocks.STONE);
		getsHome(helper, new Vec3(29.5, FLOOR_Y + 4, 12.5));
	}

	private static void getsHome(GameTestHelper helper, Vec3 from) {
		cave(helper, true);
		Bat bat = new Bat(helper, from, DAY);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(bat.hangs(helper), "is not home: " + bat))
				.thenExecute(() -> System.out.println("CAVE home at " + bat.mob.tickCount + ": " + bat))
				.thenSucceed();
	}

	/** Hungry in a closed cave: it hawks in there, hangs at its roost in between and seldom looks for a way out. */
	@GameTest(structure = PAD, maxTicks = 7000, padding = 48, skyAccess = true)
	public void aBatInAClosedCaveSettles(GameTestHelper helper) {
		cave(helper, false);
		Bat bat = new Bat(helper, Vec3.atBottomCenterOf(ROOST), NIGHT);
		int[] hung = {0};
		int minutes = 5;
		helper.startSequence()
				.thenExecuteFor(minutes * 60 * SECOND, () -> hung[0] += bat.hangs(helper) ? 1 : 0)
				.thenExecute(() -> {
					System.out.println("CAVE shut in, hung " + hung[0] + " ticks: " + bat);
					helper.assertTrue(hung[0] > minutes * 60 * SECOND / 2, "seldom hung, " + hung[0] + " ticks: " + bat);
					helper.assertTrue(bat.searches > 0 && bat.searches <= 3, "searched so often: " + bat);
				})
				.thenSucceed();
	}

	/** With a wolf in sight in a closed cave: they are on the far side from it, and still look for a way out. */
	@GameTest(structure = PAD, maxTicks = 2000, padding = 48, skyAccess = true)
	public void batsInAClosedCaveKeepAwayFromAWolfAtItsEnd(GameTestHelper helper) {
		keepsAway(helper, new Vec3(18.5, FLOOR_Y + 1, 3.5), Vec3.atBottomCenterOf(ROOST), SECOND);
	}

	@GameTest(structure = PAD, maxTicks = 2000, padding = 48, skyAccess = true)
	public void batsInAClosedCaveKeepAwayFromAWolfInItsMiddle(GameTestHelper helper) {
		keepsAway(helper, new Vec3(18.5, FLOOR_Y + 1, 12.5), new Vec3(20.5, FLOOR_Y + 3, 9.5), 6 * SECOND);
	}

	@GameTest(structure = PAD, maxTicks = 2000, padding = 48, skyAccess = true)
	public void batsInAClosedCaveGetAwayFromAWolfInItsCorner(GameTestHelper helper) {
		keepsAway(helper, new Vec3(14.5, FLOOR_Y + 1, 21.5), new Vec3(16.5, FLOOR_Y + 3, 20.5), SECOND);
	}

	/**
	 * Ten at once: one alone now and then turns round only close by it.
	 *
	 * @param most the ticks of a minute each is near it on average, once they have had time to find out that they are shut in
	 */
	private static void keepsAway(GameTestHelper helper, Vec3 threat, Vec3 from, int most) {
		cave(helper, false);
		wolf(helper, threat);
		List<Bat> bats = Stream.generate(() -> new Bat(helper, CommonPipistrelleFlit.PLAN, from, NIGHT)).limit(10).toList();
		Vec3 wolf = helper.absoluteVec(threat);
		int[] near = {0};
		helper.startSequence()
				.thenIdle(20 * SECOND)
				.thenExecuteFor(60 * SECOND, () -> near[0] += (int) bats.stream()
						.filter(bat -> bat.mob.position().closerThan(wolf, 4)).count())
				.thenExecute(() -> {
					System.out.println("CAVE from a wolf, near it for " + near[0] + " ticks in all, searches "
							+ bats.stream().map(bat -> bat.searches + "/" + bat.reads).toList());
					helper.assertTrue(near[0] <= most * bats.size(), "near it for " + near[0] + " ticks in all: " + bats);
					// The second is due a minute after the first.
					bats.forEach(bat -> helper.assertTrue(bat.reads > 1000 && bat.searches <= 2,
							"did not end its search: " + bat));
				})
				.thenSucceed();
	}

	/** With a wolf in sight and a way out it takes that. */
	@GameTest(structure = PAD, maxTicks = 1600, padding = 48, skyAccess = true)
	public void aBatGetsOutOfACaveFromAWolfUnderItsRoost(GameTestHelper helper) {
		getsOutFrom(helper, new Vec3(18.5, FLOOR_Y + 1, 12.5));
	}

	@GameTest(structure = PAD, maxTicks = 1600, padding = 48, skyAccess = true)
	public void aBatGetsOutOfACaveFromAWolfAtItsEnd(GameTestHelper helper) {
		getsOutFrom(helper, new Vec3(18.5, FLOOR_Y + 1, 20.5));
	}

	private static void getsOutFrom(GameTestHelper helper, Vec3 threat) {
		cave(helper, true);
		wolf(helper, threat);
		Bat bat = new Bat(helper, CommonPipistrelleFlit.PLAN, Vec3.atBottomCenterOf(ROOST), NIGHT);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(bat.outAt > 0, "is not out: " + bat))
				.thenExecute(() -> System.out.println("CAVE out from a wolf: " + bat))
				.thenSucceed();
	}

	/** Shut in and hit: it does not hang again until it has sensed no threat for a while. */
	@GameTest(structure = PAD, maxTicks = 4000, padding = 48, skyAccess = true)
	public void aBatShutInDoesNotHangRightAfterAHit(GameTestHelper helper) {
		cave(helper, false);
		FlitRoutine routine = FlightGameTest.BAT.routine();
		FlitRoutine.Rest rest = routine.rest();
		var recovery = new GroundPlan.Recovery(20, 10 * SECOND);
		Bat bat = new Bat(helper, new FlitDriver.Plan(new FlitRoutine(routine.flit(), routine.hawk(),
				new FlitRoutine.Rest(rest.action(), rest.tiredAbove(), rest.at(), false, recovery), routine.airborne()),
				FlightGameTest.BAT.rest(), FlightGameTest.BAT.fly()), Vec3.atBottomCenterOf(ROOST), NIGHT);
		Mob[] wolf = {null};
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(bat.searches > 0 && bat.hangs(helper) && bat.mob.isHeld(),
						"does not hang shut in: " + bat))
				.thenExecute(() -> {
					wolf[0] = wolf(helper, new Vec3(18.5, FLOOR_Y + 1, 12.5));
					bat.mob.hurtServer(helper.getLevel(), bat.mob.damageSources().mobAttack(wolf[0]), 1.0F);
				})
				.thenWaitUntil(() -> helper.assertFalse(bat.hangs(helper), "slept through the hit: " + bat))
				.thenExecuteFor(20 * SECOND, () -> helper.assertFalse(bat.hangs(helper)
						|| bat.driver.behaviour().startsWith("to its"), "back to rest beside the wolf: " + bat))
				.thenExecute(() -> wolf[0].discard())
				.thenWaitUntil(() -> helper.assertTrue(bat.hangs(helper), "does not hang again: " + bat))
				.thenSucceed();
	}

	/** Shut in with a threat right at its roost: it does not hang there and wake again and again. */
	@GameTest(structure = PAD, maxTicks = 4000, padding = 48, skyAccess = true)
	public void aBatShutInDoesNotHangBesideAThreat(GameTestHelper helper) {
		cave(helper, false);
		Bat bat = new Bat(helper, CommonPipistrelleFlit.PLAN, Vec3.atBottomCenterOf(ROOST), NIGHT);
		int[] hung = {0};
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(bat.searches > 0 && bat.hangs(helper) && bat.mob.isHeld(),
						"does not hang shut in: " + bat))
				.thenExecute(() -> wolf(helper, new Vec3(20.5, FLOOR_Y + 4, 12.5)))
				.thenIdle(3 * SECOND)
				.thenExecuteFor(40 * SECOND, () -> hung[0] += bat.hangs(helper) ? 1 : 0)
				.thenExecute(() -> helper.assertTrue(hung[0] == 0, "hung there for " + hung[0] + " ticks: " + bat))
				.thenSucceed();
	}

	/** Each way out it finds is shut before it is through: it waits longer from one search to the next. */
	@GameTest(structure = PAD, maxTicks = 6500, padding = 48, skyAccess = true)
	public void aBatStuckOnItsWayOutWaitsLongerEachTime(GameTestHelper helper) {
		stuck(helper, Vec3.atBottomCenterOf(ROOST));
	}

	@GameTest(structure = PAD, maxTicks = 6500, padding = 48, skyAccess = true)
	public void aBatStuckOnItsWayOutFromAFarCornerWaitsLongerEachTime(GameTestHelper helper) {
		stuck(helper, new Vec3(22.5, FLOOR_Y + 2, 21.5));
	}

	private static void stuck(GameTestHelper helper, Vec3 from) {
		cave(helper, true);
		Bat bat = new Bat(helper, from, NIGHT);
		BlockPos hole = PASSAGE.getFirst();
		List<Integer> found = new ArrayList<>();
		boolean[] looked = {false};
		helper.onEachTick(() -> {
			boolean looks = bat.driver.looksForWay();
			if (looked[0] && !looks) {
				found.add(bat.mob.tickCount);
			}
			looked[0] = looks;
			helper.setBlock(hole, looks ? Blocks.AIR : Blocks.STONE);
		});
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(found.size() == 3, "has not searched thrice: " + found + bat))
				.thenExecute(() -> {
					System.out.println("CAVE stuck, found at " + found + ": " + bat);
					helper.assertTrue(bat.outAt == 0, "is out: " + bat);
					int first = found.get(1) - found.get(0), second = found.get(2) - found.get(1);
					helper.assertTrue(first >= 60 * SECOND && second >= 120 * SECOND,
							"searched again after " + first + " and " + second + " ticks: " + bat);
				})
				.thenSucceed();
	}

	private static Mob wolf(GameTestHelper helper, Vec3 at) {
		Mob wolf = helper.spawnWithNoFreeWill(EntityTypes.WOLF, at);
		wolf.setNoAi(true);
		wolf.setNoGravity(true);
		return wolf;
	}

	/** Hungry by night in a cave with a way out, each of the bats is out under the open sky within the time. */
	private static void getsOut(GameTestHelper helper, Vec3... starts) {
		cave(helper, true);
		List<Bat> bats = Stream.of(starts).map(at -> new Bat(helper, at, NIGHT)).toList();
		helper.startSequence()
				.thenWaitUntil(() -> bats.forEach(bat -> helper.assertTrue(bat.outAt > 0, "is not out: " + bat)))
				.thenExecute(() -> bats.forEach(bat -> System.out.println("CAVE out of " + bats.size() + ": " + bat)))
				.thenSucceed();
	}

	private static void cave(GameTestHelper helper, boolean open) {
		Walls.open(helper);
		int roof = ROOST.getY() + 1;
		fill(helper, new BlockPos(0, FLOOR_Y, 0), new BlockPos(SIZE - 1, roof + 1, SIZE - 1), Blocks.STONE);
		fill(helper, new BlockPos(13, FLOOR_Y + 1, 1), new BlockPos(SIZE - 2, roof - 1, SIZE - 2), Blocks.AIR);
		for (int i = 1; open && i < PASSAGE.size(); i++) {
			fill(helper, PASSAGE.get(i - 1), PASSAGE.get(i), Blocks.AIR);
		}
	}

	private static void fill(GameTestHelper helper, BlockPos from, BlockPos to, Block block) {
		BlockPos.betweenClosed(from, to).forEach(at -> helper.getLevel().setBlock(helper.absolutePos(at),
				block.defaultBlockState(), Block.UPDATE_CLIENTS));
	}

	/** A bat whose tick the test runs itself, and what that costs. */
	private static final class Bat {
		final Grazer mob;
		final FlitDriver driver;
		final List<String> trace = new ArrayList<>();
		int outAt;
		/** How often it began to look for a way, and the blocks it read for that, in all and in its dearest tick. */
		int reads, mostReads, searches;

		Bat(GameTestHelper helper, Vec3 at, long dayTime) {
			this(helper, FlightGameTest.BAT, at, dayTime);
		}

		Bat(GameTestHelper helper, FlitDriver.Plan plan, Vec3 at, long dayTime) {
			mob = helper.spawnWithNoFreeWill(Species.COMMON_PIPISTRELLE, at);
			mob.manual();
			mob.setNoGravity(helper.getLevel().getBlockState(mob.blockPosition().below()).isAir());
			driver = new FlitDriver(plan, mob, helper.absolutePos(ROOST), 1);
			driver.drives(0.9, 0);
			TickCost cost = TickCost.watch(mob);
			helper.onEachTick(() -> {
				boolean looked = driver.looksForWay();
				TickCost.of(mob, () -> driver.tick(dayTime));
				searches += driver.looksForWay() && !looked ? 1 : 0;
				if (looked) {
					reads += cost.reads + cost.terrainReads;
					mostReads = Math.max(mostReads, cost.reads + cost.terrainReads);
					helper.assertTrue(mostReads <= MOST_READS, "read so many blocks in a tick: " + this);
				}
				helper.assertTrue(helper.getLevel().noCollision(mob, mob.getBoundingBox().deflate(1.0E-3)),
						"inside a block: " + this);
				if (outAt == 0 && mob.getY() >= helper.getLevel().getHeight(Heightmap.Types.MOTION_BLOCKING,
						mob.getBlockX(), mob.getBlockZ())) {
					outAt = mob.tickCount;
				}
				String now = driver.behaviour() + " " + driver.where() + ": " + driver.reason();
				if (trace.isEmpty() || !trace.getLast().endsWith(" " + now)) {
					trace.add(mob.tickCount + " " + now);
				}
			});
		}

		boolean hangs(GameTestHelper helper) {
			return driver.where() == FlitRoutine.Where.ROOST && mob.blockPosition().equals(helper.absolutePos(ROOST));
		}

		@Override
		public String toString() {
			return "out at " + outAt + ", " + searches + " searches, " + reads + " blocks read, " + mostReads
					+ " at most in a tick, at " + mob.position() + " " + trace;
		}
	}
}
