package brutalvanilla.lab.test;

import brutalvanilla.kit.FlightRoutine;
import brutalvanilla.kit.Needs;
import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.Species;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.grower.TreeGrower;
import net.minecraft.world.phys.Vec3;

/**
 * The golden eagle hunts from the air by its own plan (#385, {@code StoopDriver}): hungry by day it gets above a marmot,
 * stoops, lands on its kill, mantles over it and eats; a dive that cannot get there is broken off above the ground.
 */
public final class StoopGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int PAD_SIZE = 25;
	private static final int FLOOR_Y = 1;
	private static final int SECOND = 20;
	private static final Vec3 START = new Vec3(4.5, FLOOR_Y + 1.0, 12.5);
	private static final BlockPos PREY = new BlockPos(14, FLOOR_Y + 1, 12);
	/** Blocks round the pad kept loaded: more than a flight from a threat needs to leave the kill. */
	private static final int AROUND = 48;
	/** Blocks from a running prey a dive that follows it comes within, feet to feet (estimate). */
	private static final double FOLLOWS = 2;

	@GameTest(structure = PAD, maxTicks = 3000, padding = 64, skyAccess = true)
	public void aGoldenEagleStoopsMantlesAndEats(GameTestHelper helper) {
		Hunt hunt = new Hunt(helper);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(hunt.stoops(), "no stoop: " + hunt.trace))
				// Its target, so that the game takes its strike for a bite on prey.
				.thenExecute(() -> helper.assertTrue(hunt.eagle.getTarget() == hunt.prey, "stoops at no target"))
				.thenWaitUntil(() -> helper.assertTrue(!hunt.prey.isAlive(), "not killed: " + hunt.trace))
				.thenWaitUntil(() -> helper.assertTrue(hunt.eagle.getTarget() == null, "keeps its target after the kill"))
				.thenExecute(() -> {
					helper.assertTrue(hunt.prey.getLastHurtByMob() == hunt.eagle, "killed by something else");
					helper.assertTrue(hunt.highest > 11, "stooped from " + hunt.highest + ": " + hunt.trace);
				})
				.thenWaitUntil(() -> helper.assertTrue(hunt.plays("mantle"), "does not mantle: " + hunt.trace))
				.thenWaitUntil(() -> helper.assertTrue(hunt.eats(), "does not eat: " + hunt.trace))
				.thenExecute(() -> helper.assertTrue(hunt.eagle.onGround()
						&& hunt.eagle.position().distanceTo(hunt.fell) <= FlightRoutine.AT_FOOD + 0.1, "eats away from its kill at " + hunt.fell
						+ ": " + hunt.eagle.position() + " " + hunt.trace))
				.thenWaitUntil(() -> helper.assertTrue(hunt.eagle.needs().hunger() < 0.1, "not fed: " + hunt.trace))
				.thenSucceed();
	}

	/** It carries its speed through the prey and comes to rest over some blocks, with its kill under its feet. */
	@GameTest(structure = PAD, maxTicks = 1200, padding = 64, skyAccess = true)
	public void itSkidsOnWithItsKill(GameTestHelper helper) {
		Hunt hunt = new Hunt(helper);
		Skid skid = new Skid(helper, hunt);
		helper.succeedWhen(() -> {
			helper.assertTrue(skid.ended, "no end: " + hunt.trace);
			helper.assertTrue(skid.ticks >= 8 && skid.sharpest < 0.3 && skid.length > 2 && skid.length < 8,
					"stops short or slides far: " + skid);
			helper.assertTrue(hunt.eagle.onGround() && hunt.eagle.position().distanceTo(hunt.fell) < 0.25,
					"left its kill: " + hunt.eagle.position() + " " + hunt.fell);
		});
	}

	/** Prey that runs as it is struck lies under its feet in the end just the same. */
	@GameTest(structure = PAD, maxTicks = 1200, padding = 64, skyAccess = true)
	public void itSkidsOnWithRunningPrey(GameTestHelper helper) {
		Hunt hunt = new Hunt(helper);
		Skid skid = new Skid(helper, hunt);
		helper.onEachTick(() -> {
			// Towards the pad's far edge, or it runs off it before the strike.
			if (hunt.prey.isAlive() && hunt.stoops()) {
				hunt.prey.setDeltaMovement(-0.2, hunt.prey.getDeltaMovement().y, 0);
			}
		});
		helper.succeedWhen(() -> {
			helper.assertTrue(skid.ended, "no end: " + hunt.trace);
			helper.assertTrue(hunt.eagle.position().distanceTo(hunt.fell) < 0.25,
					"left its kill: " + hunt.eagle.position() + " " + hunt.fell + ": " + skid);
		});
	}

	/** A low wall round the prey: it stops before it. */
	@GameTest(structure = PAD, maxTicks = 1200, padding = 64, skyAccess = true)
	public void itSkidsNoFurtherThanAWall(GameTestHelper helper) {
		Hunt hunt = new Hunt(helper);
		for (int x = -3; x <= 3; x++) {
			for (int z = -3; z <= 3; z++) {
				if (Math.max(Math.abs(x), Math.abs(z)) == 3) {
					helper.setBlock(PREY.offset(x, 0, z), Blocks.COBBLESTONE_WALL);
				}
			}
		}
		Skid skid = new Skid(helper, hunt);
		helper.succeedWhen(() -> {
			helper.assertTrue(skid.ended, "no end: " + hunt.trace);
			Vec3 off = hunt.eagle.position().subtract(helper.absoluteVec(Vec3.atBottomCenterOf(PREY)));
			helper.assertTrue(Math.max(Math.abs(off.x), Math.abs(off.z)) < 2.8 && Math.abs(off.y) < 0.1,
					"through the wall, to " + off + ": " + skid);
		});
	}

	/** Its way over the ground from the strike to its rest. */
	private static final class Skid {
		int ticks;
		/** Blocks per tick it loses in one tick at most. */
		double sharpest;
		double length;
		boolean ended;
		private final List<String> speeds = new ArrayList<>();
		private Vec3 at;
		private double before;

		Skid(GameTestHelper helper, Hunt hunt) {
			at = hunt.eagle.position();
			helper.onEachTick(() -> {
				double now = hunt.eagle.position().subtract(at).horizontalDistance();
				at = hunt.eagle.position();
				if (!hunt.prey.isAlive() && !ended) {
					ticks++;
					sharpest = Math.max(sharpest, before - now);
					length += now;
					speeds.add(String.format(java.util.Locale.ROOT, "%.2f/%.2f", now, hunt.above()));
					ended = !hunt.eagle.isNoGravity();
				}
				before = now;
			});
		}

		@Override
		public String toString() {
			return ticks + " ticks, " + length + " blocks, sharpest " + sharpest + ", speeds/heights " + speeds;
		}
	}

	/** Under a tree's crown, as after a dive that missed: it flies out from under it instead of pushing against it. */
	@GameTest(structure = PAD, maxTicks = 400, padding = 64, skyAccess = true)
	public void aHuntGetsOutFromUnderACrown(GameTestHelper helper) {
		BlockPos start = BlockPos.containing(START);
		for (BlockPos pos : BlockPos.betweenClosed(start.offset(-2, 3, -2), start.offset(2, 4, 2))) {
			helper.setBlock(pos, Blocks.OAK_LOG);
		}
		Hunt hunt = new Hunt(helper);
		helper.succeedWhen(() -> {
			helper.assertTrue(hunt.stoops(), "no stoop: " + hunt.trace);
			helper.assertFalse(hunt.said("gave up"), "gave up first: " + hunt.trace);
		});
	}

	/**
	 * A lattice over the marmot on the side the eagle comes from: it sees its prey through the gaps but does not fit
	 * through them, so it dives from the open side, and runs into nothing.
	 */
	@GameTest(structure = PAD, maxTicks = 1200, padding = 64, skyAccess = true)
	public void aStoopStartsOnlyWhereItsBodyFits(GameTestHelper helper) {
		for (int x = -7; x <= 0; x++) {
			for (int z = -7; z <= 7; z++) {
				if (Math.floorMod(x + z, 2) == 0) {
					helper.setBlock(PREY.offset(x, 12, z), Blocks.STONE);
				}
			}
		}
		Hunt hunt = new Hunt(helper);
		helper.succeedWhen(() -> {
			helper.assertTrue(!hunt.prey.isAlive(), "not killed: " + hunt.trace);
			helper.assertFalse(hunt.said("something in its way"), "ran into it: " + hunt.trace);
		});
	}

	/** Trees on the side the eagle comes from: it waits for a line that is free of them, and brushes none in its dive. */
	@GameTest(structure = PAD, maxTicks = 1200, padding = 64, skyAccess = true)
	public void aStoopLeavesTheTreesAside(GameTestHelper helper) {
		Hunt hunt = new Hunt(helper);
		RandomSource random = RandomSource.create(3);
		for (int z = -8; z <= 8; z += 4) {
			BlockPos at = PREY.offset(-4, 0, z);
			helper.setBlock(at, Blocks.OAK_SAPLING);
			BlockPos root = helper.absolutePos(at);
			ServerLevel level = helper.getLevel();
			TreeGrower.OAK.growTree(level, level.getChunkSource().getGenerator(), root, level.getBlockState(root), random);
		}
		helper.onEachTick(() -> helper.assertFalse(hunt.stoops() && hunt.above() > 1 && hunt.eagle.horizontalCollision,
				"dived into a tree at " + helper.relativeVec(hunt.eagle.position()) + ": " + hunt.trace));
		helper.succeedWhen(() -> helper.assertTrue(!hunt.prey.isAlive(), "not killed: " + hunt.trace));
	}

	/** The marmot below a steep mountain on the side the eagle comes from: it comes down from another. */
	@GameTest(structure = PAD, maxTicks = 1200, padding = 64, skyAccess = true)
	public void aStoopComesFromWhereTheMountainIsNot(GameTestHelper helper) {
		for (int x = -10; x <= -3; x++) {
			for (int z = -10; z <= 10; z++) {
				for (int y = 0; y < Math.min(12, -2 * x - 4); y++) {
					helper.setBlock(PREY.offset(x, y, z), Blocks.STONE);
				}
			}
		}
		Hunt hunt = new Hunt(helper);
		hunt.eagle.snapTo(helper.absoluteVec(new Vec3(6.5, FLOOR_Y + 13.0, 12.5)));
		helper.onEachTick(() -> helper.assertFalse(hunt.stoops() && hunt.above() > 1 && hunt.eagle.horizontalCollision,
				"dived into the mountain: " + hunt.trace));
		helper.succeedWhen(() -> helper.assertTrue(!hunt.prey.isAlive(), "not killed: " + hunt.trace));
	}

	/** Beams all round over the marmot let the eagle see but not pass: it hunts that one only once they are gone. */
	@GameTest(structure = PAD, maxTicks = 1600, padding = 64, skyAccess = true)
	public void itLeavesPreyAloneThatItCannotGetAt(GameTestHelper helper) {
		List<BlockPos> beams = new ArrayList<>();
		for (int x = -10; x <= 10; x++) {
			for (int z = -10; z <= 10; z++) {
				if (Math.floorMod(x + z, 2) == 0) {
					beams.add(PREY.offset(x, 5, z));
				}
			}
		}
		beams.forEach(at -> helper.setBlock(at, Blocks.STONE));
		Hunt hunt = new Hunt(helper);
		helper.startSequence()
				.thenExecuteFor(400, () -> helper.assertFalse(hunt.stoops(), "stoops through the beams: " + hunt.trace))
				.thenExecute(() -> beams.forEach(at -> helper.setBlock(at, Blocks.AIR)))
				.thenWaitUntil(() -> helper.assertTrue(!hunt.prey.isAlive(), "not killed: " + hunt.trace))
				.thenSucceed();
	}

	/** The marmot runs up and down the pad: the dive follows it and gets it. The next two may just miss. */
	@GameTest(structure = PAD, maxTicks = 2400, padding = 64, skyAccess = true)
	public void aStoopFollowsPreyThatRuns(GameTestHelper helper) {
		followsPreyThatRuns(helper, 0, true);
	}

	/** The same with prey that sets off later, as each start gives another hunt and a repeat only the same one. */
	@GameTest(structure = PAD, maxTicks = 2400, padding = 64, skyAccess = true)
	public void aStoopFollowsPreyThatRunsALittleLater(GameTestHelper helper) {
		followsPreyThatRuns(helper, 30, false);
	}

	/** And later still. */
	@GameTest(structure = PAD, maxTicks = 2400, padding = 64, skyAccess = true)
	public void aStoopFollowsPreyThatRunsLater(GameTestHelper helper) {
		followsPreyThatRuns(helper, 60, false);
	}

	/**
	 * @param setsOff the tick on which the prey sets off
	 * @param kills   whether it must get its prey, not just near it
	 */
	private static void followsPreyThatRuns(GameTestHelper helper, int setsOff, boolean kills) {
		Hunt hunt = new Hunt(helper);
		Vec3 one = helper.absoluteVec(new Vec3(14.5, FLOOR_Y + 1.0, 2.5));
		Vec3 other = helper.absoluteVec(new Vec3(14.5, FLOOR_Y + 1.0, 22.5));
		Vec3[] to = {one};
		double[] nearest = {Double.POSITIVE_INFINITY};
		helper.onEachTick(() -> {
			if (hunt.prey.position().distanceTo(to[0]) < 2) {
				to[0] = to[0] == one ? other : one;
			}
			if (hunt.prey.isAlive() && helper.getTick() >= setsOff) {
				hunt.prey.move(to[0], hunt.prey.gaitSpeed("run"));
			}
			if (hunt.stoops()) {
				nearest[0] = Math.min(nearest[0], hunt.eagle.position().distanceTo(hunt.prey.position()));
			}
		});
		helper.succeedWhen(() -> helper.assertTrue(!hunt.prey.isAlive() || !kills && nearest[0] < FOLLOWS,
				"alive, no nearer than " + nearest[0] + ": " + hunt.trace));
	}

	/** A roof over the marmot in mid-dive: it breaks off well above it, and stoops again once the roof is gone. */
	@GameTest(structure = PAD, maxTicks = 2400, padding = 64, skyAccess = true)
	public void aStoopIsBrokenOffWhenItsPreyIsUnderCover(GameTestHelper helper) {
		Hunt hunt = new Hunt(helper);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(hunt.stoops() && hunt.above() < 15, "no stoop: " + hunt.trace))
				.thenExecute(() -> roof(helper, Blocks.STONE))
				.thenWaitUntil(() -> helper.assertTrue(hunt.said("lost sight of its prey, climbing out"),
						"goes on: " + hunt.trace))
				.thenExecute(() -> helper.assertTrue(hunt.above() > 5, "too low to pull out: " + hunt.above()))
				.thenWaitUntil(() -> helper.assertTrue(hunt.above() > 12, "does not climb out: " + hunt.trace))
				.thenExecute(() -> {
					helper.assertTrue(hunt.prey.getHealth() == Hunt.HEALTH, "hurt through the roof");
					helper.assertFalse(hunt.landed, "came down: " + hunt.trace);
					roof(helper, Blocks.AIR);
				})
				.thenWaitUntil(() -> helper.assertTrue(!hunt.prey.isAlive(), "does not try again: " + hunt.trace))
				.thenSucceed();
	}

	/** From as high as it soars it sees its prey, comes down to where it stoops from, and takes it. */
	@GameTest(structure = PAD, maxTicks = 1600, padding = 64, skyAccess = true)
	public void itHuntsFromTheHeightItSoarsAt(GameTestHelper helper) {
		Hunt hunt = new Hunt(helper);
		hunt.eagle.setPos(hunt.eagle.position().add(0, 50, 0));
		hunt.eagle.setNoGravity(true);
		hunt.eagle.setDeltaMovement(0.45, 0, 0);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(hunt.stoops(), "no stoop: " + hunt.trace))
				.thenWaitUntil(() -> helper.assertTrue(!hunt.prey.isAlive(), "not killed: " + hunt.trace))
				.thenSucceed();
	}

	/** The marmot gets into water in mid-dive, where its diet does not take it: it gives it up and stays in the air. */
	@GameTest(structure = PAD, maxTicks = 1600, padding = 64, skyAccess = true)
	public void aStoopIsBrokenOffWhenItsPreyIsInWater(GameTestHelper helper) {
		Hunt hunt = new Hunt(helper);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(hunt.stoops() && hunt.above() < 15, "no stoop: " + hunt.trace))
				.thenExecute(() -> {
					for (int x = -2; x <= 2; x++) {
						for (int z = -2; z <= 2; z++) {
							helper.setBlock(PREY.offset(x, 0, z), Math.max(Math.abs(x), Math.abs(z)) == 2
									? Blocks.STONE : Blocks.WATER);
						}
					}
				})
				.thenWaitUntil(() -> helper.assertTrue(hunt.said("gave up the alpine_marmot"), "goes on: " + hunt.trace))
				.thenIdle(5 * SECOND)
				.thenExecute(() -> {
					helper.assertTrue(hunt.prey.getHealth() == Hunt.HEALTH, "hurt in the water: " + hunt.trace);
					helper.assertTrue(hunt.eagle.getTarget() == null, "keeps the prey it gave up as its target");
					helper.assertFalse(hunt.landed, "came down: " + hunt.trace);
				})
				.thenSucceed();
	}

	/** A marmot in its burrow or up a tree is left alone, and hunted once it is out on the ground. */
	@GameTest(structure = PAD, maxTicks = 2400, padding = 64, skyAccess = true)
	public void aMarmotInItsBurrowIsLeftUntilItComesOut(GameTestHelper helper) {
		helper.setBlock(PREY, Blocks.CARPET.brown());
		leavesUntilOut(helper, new Hunt(helper));
	}

	@GameTest(structure = PAD, maxTicks = 2400, padding = 64, skyAccess = true)
	public void aMarmotInATreeIsLeftUntilItComesDown(GameTestHelper helper) {
		Hunt hunt = new Hunt(helper);
		helper.setBlock(PREY, Blocks.OAK_LOG);
		helper.setBlock(PREY.above(), Blocks.OAK_LOG);
		hunt.prey.snapTo(hunt.prey.getX(), hunt.prey.getY() + 2, hunt.prey.getZ());
		leavesUntilOut(helper, hunt);
	}

	private static void leavesUntilOut(GameTestHelper helper, Hunt hunt) {
		helper.startSequence()
				.thenExecuteFor(20 * SECOND, () -> helper.assertTrue(!hunt.eagle.behaviour().equals("hunt")
						&& hunt.prey.getHealth() == Hunt.HEALTH, "hunted: " + hunt.trace))
				.thenExecute(() -> {
					Vec3 out = helper.absoluteVec(Vec3.atBottomCenterOf(PREY.south(4)));
					hunt.prey.snapTo(out.x, out.y, out.z);
				})
				.thenWaitUntil(() -> helper.assertTrue(!hunt.prey.isAlive(), "not killed: " + hunt.trace))
				.thenSucceed();
	}

	/** A marmot that gets to its burrow in mid-dive has escaped. */
	@GameTest(structure = PAD, maxTicks = 1600, padding = 64, skyAccess = true)
	public void aStoopEndsAtTheBurrow(GameTestHelper helper) {
		Hunt hunt = new Hunt(helper);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(hunt.stoops() && hunt.above() < 15, "no stoop: " + hunt.trace))
				.thenExecute(() -> helper.setBlock(PREY, Blocks.CARPET.brown()))
				.thenWaitUntil(() -> helper.assertTrue(hunt.said("in burrow") && hunt.said("gave up the alpine_marmot"),
						"goes on: " + hunt.trace))
				.thenIdle(5 * SECOND)
				.thenExecute(() -> helper.assertTrue(hunt.prey.getHealth() == Hunt.HEALTH && !hunt.landed,
						"went on: " + hunt.trace))
				.thenSucceed();
	}

	/** Its kill is food for others too: a hungry hyena, far heavier, drives it off and eats. */
	@GameTest(structure = PAD, maxTicks = 3000, padding = 64, skyAccess = true)
	public void itLeavesItsKillToAHyena(GameTestHelper helper) {
		Hunt hunt = new Hunt(helper);
		// It comes at the meal: the eagle would not stoop beside a hyena, a threat to it.
		Grazer[] hyena = {null};
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(hunt.eats() && hunt.eagle.isHeld(), "does not eat: " + hunt.trace))
				.thenExecute(() -> {
					hyena[0] = helper.spawn(Species.SPOTTED_HYENA, new Vec3(22.5, FLOOR_Y + 1.0, 12.5));
					hyena[0].automatic("evening");
					// Hungry enough for a carcass, not for a hunt of its own.
					hyena[0].drives(0.45, 0, false);
				})
				.thenWaitUntil(() -> helper.assertTrue(hunt.said("gave way to the spotted_hyena"),
						"does not give way: " + hunt.trace + " hyena " + hyena[0].behaviour() + ": " + hyena[0].reason()))
				.thenWaitUntil(() -> helper.assertTrue(hyena[0].action() != null && hyena[0].behaviour().equals("scavenge"),
						"the hyena does not eat: " + hyena[0].behaviour() + ": " + hyena[0].reason()))
				.thenExecute(() -> helper.assertFalse(hunt.eats(), "eats on: " + hunt.trace))
				.thenSucceed();
	}

	/** Loaded in the middle of its meal it eats on where its kill lies, without mantling again, and leaves it when fed. */
	@GameTest(structure = PAD, maxTicks = 3600, padding = 64, skyAccess = true)
	public void itsKillOutlastsAReload(GameTestHelper helper) {
		Hunt hunt = new Hunt(helper);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(hunt.eats() && hunt.eagle.isHeld(),
						"not in its meal: " + hunt.trace))
				.thenExecute(() -> {
					hunt.prey.discard();
					Needs.Kill kill = hunt.eagle.needs().kill();
					helper.assertTrue(kill != null && kill.atIt()
							&& hunt.fell.distanceTo(new Vec3(kill.x(), kill.y(), kill.z())) < 0.1, "saves " + kill);
					hunt.eagle = KillReloadGameTest.reload(helper, hunt.eagle);
					// Loaded it goes by the world's clock, where it may be night.
					hunt.eagle.automatic("day");
				})
				.thenWaitUntil(() -> {
					helper.assertFalse(hunt.plays("mantle") || hunt.eagle.isNoGravity(), "not on with its meal: " + hunt.trace);
					helper.assertTrue(hunt.eats(), "does not eat on: " + hunt.trace);
				})
				.thenWaitUntil(() -> helper.assertTrue(hunt.eagle.needs().hunger() < 0.1, "not fed: " + hunt.trace))
				.thenExecute(() -> helper.assertTrue(hunt.eagle.needs().kill() == null, "keeps it: " + hunt.trace))
				.thenSucceed();
	}

	/** A threat no heavier than the eagle near its kill: it mantles over it, watches, and eats on once it is gone. */
	@GameTest(structure = PAD, maxTicks = 3600, padding = 64, skyAccess = true)
	public void itMantlesOverItsKillAtALighterThreat(GameTestHelper helper) {
		Hunt hunt = new Hunt(helper);
		Mob[] wolf = {null};
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(hunt.eats() && hunt.eagle.isHeld(), "does not eat: " + hunt.trace))
				.thenExecute(() -> wolf[0] = wolf(helper, hunt, 0.4))
				.thenWaitUntil(() -> helper.assertTrue(hunt.eagle.behaviour().equals("guard_kill") && hunt.plays("mantle")
						&& hunt.eagle.isHeld(), "does not guard: " + hunt.trace))
				.thenWaitUntil(() -> helper.assertTrue(hunt.eagle.behaviour().equals("alert"), "no end: " + hunt.trace))
				.thenExecute(() -> {
					helper.assertFalse(hunt.eagle.isNoGravity(), "left its kill: " + hunt.trace);
					wolf[0].discard();
				})
				.thenWaitUntil(() -> helper.assertTrue(hunt.eats(), "does not eat on: " + hunt.trace))
				.thenWaitUntil(() -> helper.assertTrue(hunt.eagle.needs().hunger() < 0.1, "not fed: " + hunt.trace))
				.thenSucceed();
	}

	/** A heavier one: its flee is as specific as its guard, so it flies off (the owner's rule) and leaves the kill. */
	@GameTest(structure = PAD, maxTicks = 2400, padding = 64, skyAccess = true)
	public void itLeavesItsKillToAHeavierThreat(GameTestHelper helper) {
		Hunt hunt = new Hunt(helper);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(hunt.eats() && hunt.eagle.isHeld(), "does not eat: " + hunt.trace))
				.thenExecute(() -> wolf(helper, hunt, 1))
				.thenWaitUntil(() -> helper.assertTrue(hunt.eagle.behaviour().equals("flee") && hunt.eagle.isNoGravity(),
						"does not flee: " + hunt.trace))
				.thenIdle(3 * SECOND)
				.thenExecute(() -> helper.assertFalse(hunt.trace.stream().anyMatch(t -> t.contains("guard_kill")),
						"guarded: " + hunt.trace))
				.thenSucceed();
	}

	/** 6 blocks from the eagle, on the side of the pad with more room; at full size about 35 kg. */
	private static Mob wolf(GameTestHelper helper, Hunt hunt, double scale) {
		Mob wolf = helper.spawnWithNoFreeWill(EntityTypes.WOLF, new Vec3(12.5, FLOOR_Y + 1.0, 12.5));
		wolf.getAttribute(Attributes.SCALE).setBaseValue(scale);
		wolf.refreshDimensions(); // else its box, which its weight goes by, follows only at its next tick
		Vec3 at = hunt.eagle.position().add(hunt.eagle.getX() > helper.absoluteVec(new Vec3(12.5, 0, 12.5)).x ? -6 : 6, 0, 0);
		wolf.teleportTo(at.x, at.y, at.z);
		return wolf;
	}

	private static void roof(GameTestHelper helper, Block block) {
		for (int x = -2; x <= 2; x++) {
			for (int z = -2; z <= 2; z++) {
				helper.setBlock(PREY.offset(x, 2, z), block);
			}
		}
	}

	/** A hungry eagle on the pad by day, on its lab routine, and a marmot that one hit kills. */
	private static final class Hunt {
		/** Every lab animal has the health of a bison; a stoop deals 6. */
		static final float HEALTH = 4;
		Grazer eagle;
		final Grazer prey;
		final List<String> trace = new ArrayList<>();
		/** Blocks above the floor: its highest so far. */
		double highest;
		/** It touched the ground after it took off, before it killed. */
		boolean landed;
		private boolean flew;
		Vec3 fell = Vec3.ZERO;
		private final double floor;

		Hunt(GameTestHelper helper) {
			Walls.open(helper);
			for (int x = 0; x < PAD_SIZE; x++) {
				for (int z = 0; z < PAD_SIZE; z++) {
					helper.setBlock(x, FLOOR_Y, z, Blocks.GRASS_BLOCK);
				}
			}
			BlockPos low = helper.absolutePos(new BlockPos(-AROUND, 0, -AROUND));
			BlockPos high = helper.absolutePos(new BlockPos(PAD_SIZE + AROUND, 0, PAD_SIZE + AROUND));
			for (int x = Math.min(low.getX(), high.getX()) >> 4; x <= Math.max(low.getX(), high.getX()) >> 4; x++) {
				for (int z = Math.min(low.getZ(), high.getZ()) >> 4; z <= Math.max(low.getZ(), high.getZ()) >> 4; z++) {
					helper.getLevel().setChunkForced(x, z, true);
				}
			}
			floor = helper.absoluteVec(START).y;
			prey = helper.spawnWithNoFreeWill(Species.ALPINE_MARMOT, Vec3.atBottomCenterOf(PREY));
			prey.manual();
			prey.setHealth(HEALTH);
			eagle = helper.spawnWithNoFreeWill(Species.GOLDEN_EAGLE, START);
			eagle.automatic("day");
			helper.onEachTick(() -> {
				highest = Math.max(highest, above());
				flew |= above() > 3;
				landed |= flew && prey.isAlive() && eagle.onGround();
				Entity lies = prey.isRemoved() ? Carcasses.of(prey) : prey;
				if (lies != null) {
					fell = lies.position();
				}
				String now = eagle.behaviour() + ": " + eagle.reason();
				if (trace.isEmpty() || !trace.getLast().endsWith(" " + now)) {
					trace.add(eagle.tickCount + " " + now);
				}
			});
		}

		double above() {
			return eagle.getY() - floor;
		}

		boolean plays(String clip) {
			return eagle.action() != null && eagle.action().name().equals(clip);
		}

		/** It is in its dive; the clip {@code stoop} comes only just before the hit. */
		boolean stoops() {
			return eagle.reason().startsWith("stoops at the");
		}

		boolean eats() {
			return eagle.behaviour().equals("eat_kill") && plays("eat_ground");
		}

		boolean said(String why) {
			return trace.stream().anyMatch(t -> t.contains(why));
		}
	}
}
