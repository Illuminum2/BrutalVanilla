package brutalvanilla.lab.test;

import brutalvanilla.kit.FlightDriver;
import brutalvanilla.kit.FlightRoutine;
import brutalvanilla.kit.FlightThreats;
import brutalvanilla.kit.FlitGround;
import brutalvanilla.kit.FlitDriver;
import brutalvanilla.kit.FlitRoutine;
import brutalvanilla.kit.GroundPlan;
import brutalvanilla.kit.GroundTime.Gate;
import brutalvanilla.kit.GroundTime.Phase;
import brutalvanilla.kit.PerchPastime;
import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.Species;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Fliers answer threats by air (#449, FlightThreats). The parrot's body and clips stand in; the wolf has a test mass. */
public final class FlierThreatGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int PAD_SIZE = 25;
	private static final int FLOOR_Y = 1;
	private static final int SECOND = 20;
	private static final long DAY = 6000;
	/** Blocks round the pad kept loaded: farther than the animals fly. */
	private static final int AROUND = 32;
	/** A bird stands on a pillar here; the bat hangs here under a lone stone ceiling. */
	private static final BlockPos PERCH = new BlockPos(14, FLOOR_Y + 4, 12);
	private static final Vec3 WOLF = new Vec3(8.5, FLOOR_Y + 1.0, 12.5);

	/** A heavier threat within its flee's distance: it takes off, gets far away and lands. */
	@GameTest(structure = PAD, maxTicks = 1000, padding = 48, skyAccess = true)
	public void aBirdFliesOffFromAHeavierThreat(GameTestHelper helper) {
		Grazer mob = stage(helper, true);
		FlightDriver driver = bird(helper, mob, 8);
		List<String> trace = trace(helper, mob, () -> driver.tick(DAY),
				() -> driver.behaviour() + " " + driver.where() + ": " + driver.reason());
		Mob wolf = helper.spawnWithNoFreeWill(EntityTypes.WOLF, WOLF);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(mob.distanceTo(wolf) >= 19
						&& driver.where() == FlightRoutine.Where.GROUND && mob.onGround(),
						"not far off and down: " + mob.distanceTo(wolf) + " off, on ground " + mob.onGround() + ": " + trace))
				.thenExecute(() -> helper.assertTrue(trace.stream().anyMatch(t -> t.contains("getting away from wolf")),
						"does not say why: " + trace))
				.thenSucceed();
	}

	/** A wolf stays at its ledge: having flown off it sits elsewhere, and is back soon after it sees the wolf gone. */
	@GameTest(structure = PAD, maxTicks = 2400, padding = 48, skyAccess = true)
	public void aBirdKeepsOffItsLedgeWhileAThreatIsThere(GameTestHelper helper) {
		keepsOff(helper, WOLF);
	}

	@GameTest(structure = PAD, maxTicks = 2400, padding = 48, skyAccess = true)
	public void aBirdKeepsOffItsLedgeWithAThreatBehindIt(GameTestHelper helper) {
		keepsOff(helper, new Vec3(18.5, FLOOR_Y + 1.0, 18.5));
	}

	@GameTest(structure = PAD, maxTicks = 2400, padding = 48, skyAccess = true)
	public void aBirdKeepsOffItsLedgeWithAThreatBeforeIt(GameTestHelper helper) {
		keepsOff(helper, new Vec3(18.5, FLOOR_Y + 1.0, 6.5));
	}

	/** Something else moves it for a moment on its flight, as a pause of its routine does: it still knows what is there. */
	@GameTest(structure = PAD, maxTicks = 2400, padding = 48, skyAccess = true)
	public void aBirdStoppedOnItsFlightKeepsOffItsLedge(GameTestHelper helper) {
		keepsOff(helper, WOLF, true);
	}

	@GameTest(structure = PAD, maxTicks = 2400, padding = 48, skyAccess = true)
	public void aBirdStoppedOnItsFlightKeepsOffItsLedgeWithAThreatBeforeIt(GameTestHelper helper) {
		keepsOff(helper, new Vec3(18.5, FLOOR_Y + 1.0, 6.5), true);
	}

	private static void keepsOff(GameTestHelper helper, Vec3 threat) {
		keepsOff(helper, threat, false);
	}

	/** @param stopped whether its routine is stopped for a second on its flight, out of its flee's distance */
	private static void keepsOff(GameTestHelper helper, Vec3 threat, boolean stopped) {
		Walls.open(helper);
		Grazer mob = stage(helper, true);
		// Down on the plain far below the pad it would neither see its ledge nor be back soon.
		for (BlockPos pos : BlockPos.betweenClosed(helper.absolutePos(new BlockPos(-AROUND, FLOOR_Y, -AROUND)),
				helper.absolutePos(new BlockPos(PAD_SIZE + AROUND, FLOOR_Y, PAD_SIZE + AROUND)))) {
			helper.getLevel().setBlock(pos, Blocks.GRASS_BLOCK.defaultBlockState(), Block.UPDATE_CLIENTS);
		}
		FlightDriver driver = bird(helper, mob, 8, 20, Gate.ANY);
		int[] flights = {0}, pause = {stopped ? SECOND : 0};
		boolean[] fled = {false};
		// Older than it keeps off a place, as if it had flown from nothing for long.
		mob.tickCount = 100 * SECOND;
		List<String> trace = trace(helper, mob, () -> {
			if (pause[0] > 0 && fled[0] && mob.position().distanceTo(helper.absoluteVec(threat)) > 12) {
				if (pause[0]-- == SECOND) {
					driver.stop();
				}
				return;
			}
			// Fed and rested all the time: all it wants is to be at its ledge.
			driver.drives(0, 0);
			driver.tick(DAY);
			boolean flees = "flee".equals(driver.behaviour());
			flights[0] += flees && !fled[0] ? 1 : 0;
			fled[0] = flees;
		}, () -> driver.behaviour() + " " + driver.where() + ": " + driver.reason());
		Mob wolf = helper.spawnWithNoFreeWill(EntityTypes.WOLF, threat);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(flights[0] > 0, "does not flee: " + trace))
				.thenIdle(50 * SECOND)
				.thenExecute(() -> {
					helper.assertTrue(flights[0] == 1, "flew from it " + flights[0] + " times: " + trace);
					helper.assertTrue(driver.where() == FlightRoutine.Where.GROUND, "does not sit: " + trace);
					wolf.discard();
				})
				.thenIdle(25 * SECOND)
				.thenExecute(() -> helper.assertTrue(driver.where() == FlightRoutine.Where.LEDGE, "not back: " + trace))
				.thenSucceed();
	}

	/** Far enough from the threat over water: it does not land in that, but flies on by its routine. */
	@GameTest(structure = PAD, maxTicks = 600, padding = 48, skyAccess = true)
	public void aBirdDoesNotLandInWaterAfterItsFlight(GameTestHelper helper) {
		Grazer mob = stage(helper, true);
		for (int x = 16; x < PAD_SIZE - 1; x++) {
			for (int z = 1; z < PAD_SIZE - 1; z++) {
				helper.setBlock(x, FLOOR_Y - 1, z, Blocks.STONE);
				helper.setBlock(x, FLOOR_Y, z, Blocks.WATER);
			}
		}
		FlightDriver driver = bird(helper, mob, 8, 10);
		List<String> trace = trace(helper, mob, () -> driver.tick(DAY),
				() -> driver.behaviour() + " " + driver.where() + ": " + driver.reason());
		helper.spawnWithNoFreeWill(EntityTypes.WOLF, WOLF);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(driver.behaviour().equals("flee"), "does not flee: " + trace))
				.thenExecuteFor(15 * SECOND, () -> helper.assertFalse(mob.isInWater(), "came down in the water: " + trace))
				.thenExecute(() -> helper.assertTrue(trace.stream().anyMatch(t -> t.contains("fly_to_ledge")),
						"its flight never ended: " + trace))
				.thenSucceed();
	}

	/** The same under a tree's crown, which stops it on its way up: it flies out from under it, away from the threat. */
	@GameTest(structure = PAD, maxTicks = 600, padding = 48, skyAccess = true)
	public void aBirdUnderACrownFliesOffFromAThreat(GameTestHelper helper) {
		Grazer mob = stage(helper, true);
		for (BlockPos pos : BlockPos.betweenClosed(PERCH.offset(-2, 1, -2), PERCH.offset(2, 2, 2))) {
			helper.setBlock(pos, Blocks.OAK_LOG);
		}
		FlightDriver driver = bird(helper, mob, 8);
		List<String> trace = trace(helper, mob, () -> driver.tick(DAY),
				() -> driver.behaviour() + " " + driver.where() + ": " + driver.reason());
		Mob wolf = helper.spawnWithNoFreeWill(EntityTypes.WOLF, WOLF);
		int came = mob.tickCount;
		helper.succeedWhen(() -> {
			helper.assertTrue(mob.distanceTo(wolf) >= 15, "still " + mob.distanceTo(wolf) + " off: " + trace);
			helper.assertTrue(mob.tickCount - came <= 8 * SECOND, "only after " + (mob.tickCount - came) + " ticks: " + trace);
		});
	}

	/** It suns itself on its ledge, wings spread, when a wolf comes: it hurries out of that instead of ending its bask. */
	@GameTest(structure = PAD, maxTicks = 6000, padding = 48, skyAccess = true)
	public void aBaskingVultureHurriesOffFromAWolf(GameTestHelper helper) {
		stage(helper, true).discard();
		Grazer vulture = helper.spawnWithNoFreeWill(Species.GRIFFON_VULTURE, Vec3.atBottomCenterOf(PERCH));
		// Before its day: rested, it would look for a higher perch by day, away from the wolf.
		vulture.automatic("dawn");
		int[] came = {0};
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(vulture.action() != null && vulture.action().name().equals("bask")
						&& vulture.isHeld(), "does not bask: " + vulture.behaviour() + ": " + vulture.reason()))
				.thenExecute(() -> {
					helper.spawnWithNoFreeWill(EntityTypes.WOLF, WOLF);
					came[0] = vulture.tickCount;
				})
				.thenWaitUntil(() -> helper.assertTrue(vulture.isNoGravity(), "still there: " + vulture.reason()))
				.thenExecute(() -> helper.assertTrue(vulture.tickCount - came[0] <= 2 * SECOND,
						"took off only after " + (vulture.tickCount - came[0]) + " ticks"))
				.thenSucceed();
	}

	/** The same threat, lighter than the bird: it stays on its perch, and preens there when it has nothing to do. */
	@GameTest(structure = PAD, maxTicks = 6000, padding = 48, skyAccess = true)
	public void aBirdIgnoresALighterAnimal(GameTestHelper helper) {
		Grazer mob = stage(helper, true);
		FlightDriver driver = bird(helper, mob, 80);
		List<String> trace = trace(helper, mob, () -> driver.tick(DAY),
				() -> driver.behaviour() + " " + driver.where() + ": " + driver.reason());
		// The bird goes by its own weight, not the plan's: a wolf of about half a kilogram.
		Mob wolf = helper.spawnWithNoFreeWill(EntityTypes.WOLF, WOLF);
		wolf.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.SCALE).setBaseValue(0.25);
		wolf.refreshDimensions();
		helper.startSequence()
				.thenExecuteFor(5 * SECOND, () -> helper.assertTrue(driver.where() == FlightRoutine.Where.LEDGE
						&& !driver.behaviour().equals("flee"), "left its perch: " + trace))
				.thenWaitUntil(() -> helper.assertTrue(driver.behaviour().equals("preen") && mob.action() != null,
						"never preened: " + trace))
				.thenSucceed();
	}

	/** Hanging at its roost and bitten: it lets go and flies away. */
	@GameTest(structure = PAD, maxTicks = 800, padding = 48, skyAccess = true)
	public void aBatAtItsRoostLetsGoWhenHitAndFliesAway(GameTestHelper helper) {
		stage(helper, false).discard();
		Grazer mob = helper.spawnWithNoFreeWill(Species.COMMON_PIPISTRELLE, Vec3.atBottomCenterOf(PERCH));
		mob.manual();
		FlitDriver.Plan plan = new FlitDriver.Plan(
				new FlitRoutine(new FlitRoutine.Flit("wander", 8),
						new FlitRoutine.Hawk("hawk_insects", 0.3, new GroundPlan.Duration(160, 160)),
						new FlitRoutine.Rest(action("roost", 400), 0.6, "roost"),
						new FlitRoutine.Airborne("get_airborne", 1, 3, 5)),
				Gate.is(Phase.DAY), new FlightDriver.Gait("fly", 5),
				new FlightThreats.Plan(0.005, 70, new FlightThreats.Flee("flee", 5, 4, false, 100, 18, 20,
						new GroundPlan.Duration(200, 200), false), null), null);
		FlitDriver driver = new FlitDriver(plan, mob, helper.absolutePos(PERCH), 1);
		driver.drives(0, 0);
		List<String> trace = trace(helper, mob, () -> driver.tick(DAY),
				() -> driver.behaviour() + " " + driver.where() + ": " + driver.reason());
		Mob[] wolf = {null};
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(mob.action() != null && mob.isHeld(), "not asleep: " + trace))
				.thenExecute(() -> {
					wolf[0] = helper.spawnWithNoFreeWill(EntityTypes.WOLF, WOLF);
					mob.hurtServer(helper.getLevel(), mob.damageSources().mobAttack(wolf[0]), 1.0F);
				})
				.thenWaitUntil(() -> helper.assertTrue(mob.distanceTo(wolf[0]) >= 17, "still near: " + trace))
				.thenExecute(() -> helper.assertTrue(driver.where() == FlitRoutine.Where.AIR
						&& trace.stream().anyMatch(t -> t.contains("woken: hit by wolf"))
						&& trace.stream().anyMatch(t -> t.contains("flee AIR")), "did not flee by air: " + trace))
				.thenSucceed();
	}

	/** Crawling on the ground it stops at a neighbour's alarm, watches for its alert's time and goes on. */
	@GameTest(structure = PAD, maxTicks = 1200, padding = 48, skyAccess = true)
	public void aBatOnTheGroundWatchesAtAnAlarm(GameTestHelper helper) {
		stage(helper, false).discard();
		Grazer mob = helper.spawnWithNoFreeWill(Species.COMMON_PIPISTRELLE, new Vec3(4.5, FLOOR_Y + 1.0, 4.5));
		mob.manual();
		FlitDriver.Plan plan = new FlitDriver.Plan(
				new FlitRoutine(new FlitRoutine.Flit("wander", 8),
						new FlitRoutine.Hawk("hawk_insects", 0.9, new GroundPlan.Duration(160, 160)),
						new FlitRoutine.Rest(action("roost", 400), 0.95, "roost"),
						// Practically never up by itself, so that it stays on the ground.
						new FlitRoutine.Airborne("get_airborne", 100_000, 3, 5)),
				Gate.ANY.not(), new FlightDriver.Gait("fly", 5),
				new FlightThreats.Plan(0.005, 70, new FlightThreats.Flee("flee", 5, 4, false, 100, 18, 20,
						new GroundPlan.Duration(200, 200), false),
						new GroundPlan.Alert("alert", null, 10, true, false, 3 * SECOND)),
				new FlitGround(new FlitGround.Crawl("crawl", 2, 0.5F), null));
		FlitDriver driver = new FlitDriver(plan, mob, helper.absolutePos(PERCH), 1);
		driver.drives(0, 0);
		List<String> trace = trace(helper, mob, () -> driver.tick(DAY),
				() -> driver.behaviour() + " " + driver.where() + ": " + driver.reason());
		Mob neighbour = helper.spawnWithNoFreeWill(EntityTypes.COW, new Vec3(12.5, FLOOR_Y + 1.0, 4.5));
		int[] heard = {0};
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(driver.behaviour().equals("crawl"), "does not crawl: " + trace))
				.thenExecute(() -> {
					driver.hear("alarm", neighbour);
					heard[0] = mob.tickCount;
				})
				.thenWaitUntil(() -> helper.assertTrue(driver.behaviour().equals("alert")
						&& driver.reason().equals("alarm from a neighbour"), "does not watch: " + trace))
				.thenWaitUntil(() -> helper.assertTrue(driver.behaviour().equals("crawl"), "watches on: " + trace))
				.thenExecute(() -> helper.assertTrue(mob.tickCount - heard[0] >= 3 * SECOND
						&& driver.where() == FlitRoutine.Where.GROUND, "went on too soon, or left: " + trace))
				.thenSucceed();
	}

	/** Idle on the ground it crawls; up in the air, worn out and far from its roost, it comes down again. */
	@GameTest(structure = PAD, maxTicks = 3000, padding = 48, skyAccess = true)
	public void aBatCrawlsAndComesDownWornOut(GameTestHelper helper) {
		stage(helper, false).discard();
		Grazer mob = helper.spawnWithNoFreeWill(Species.COMMON_PIPISTRELLE, new Vec3(4.5, FLOOR_Y + 1.0, 4.5));
		mob.manual();
		FlitDriver.Plan plan = new FlitDriver.Plan(
				new FlitRoutine(new FlitRoutine.Flit("wander", 8),
						new FlitRoutine.Hawk("hawk_insects", 0.9, new GroundPlan.Duration(160, 160)),
						new FlitRoutine.Rest(action("roost", 400), 0.95, "roost"),
						new FlitRoutine.Airborne("get_airborne", 0.2, 3, 5)),
				Gate.ANY.not(), new FlightDriver.Gait("fly", 5), null,
				new FlitGround(new FlitGround.Crawl("crawl", 2, 0.5F),
						new FlitGround.ComeDown("come_down", 0.85, 5, 2, 4)));
		FlitDriver driver = new FlitDriver(plan, mob, helper.absolutePos(PERCH), 1);
		driver.drives(0, 0.9);
		List<String> trace = trace(helper, mob, () -> driver.tick(DAY),
				() -> driver.behaviour() + " " + driver.where() + ": " + driver.reason());
		Vec3 start = mob.position();
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(driver.behaviour().equals("crawl")
						&& mob.position().distanceTo(start) > 0.3, "did not crawl: " + trace))
				.thenWaitUntil(() -> helper.assertTrue(trace.stream().anyMatch(t -> t.contains("come_down AIR"))
						&& driver.where() == FlitRoutine.Where.GROUND && mob.onGround(), "did not come down: " + trace))
				.thenSucceed();
	}

	/** Worn out it comes down on a pool: it is up and out of it again at once, not only when its rare take-off comes. */
	@GameTest(structure = PAD, maxTicks = 400, padding = 48, skyAccess = true)
	public void aBatThatComesDownOnWaterFliesUpAtOnce(GameTestHelper helper) {
		pool(helper);
		Grazer mob = helper.spawnWithNoFreeWill(Species.COMMON_PIPISTRELLE, new Vec3(12.5, FLOOR_Y + 5.0, 6.5));
		mob.setNoGravity(true);
		FlitDriver driver = poolBat(helper, mob);
		driver.drives(0, 0.9);
		List<String> trace = trace(helper, mob, () -> driver.tick(DAY),
				() -> driver.behaviour() + " " + driver.where() + ": " + driver.reason());
		int[] landed = {0};
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(trace.stream().anyMatch(t -> t.contains("come_down AIR"))
						&& mob.isInWater(), "not down on the water: " + trace))
				.thenExecute(() -> landed[0] = mob.tickCount)
				.thenWaitUntil(() -> outOfWater(helper, mob, driver, trace))
				.thenExecute(() -> helper.assertTrue(mob.tickCount - landed[0] <= 5 * SECOND,
						"only after " + (mob.tickCount - landed[0]) + " ticks: " + trace))
				.thenSucceed();
	}

	/** Swept into the water as it watches a wolf, too far off to flee from: it does not drown watching it. */
	@GameTest(structure = PAD, maxTicks = 200, padding = 48, skyAccess = true)
	public void aBatInWaterFliesUpInsteadOfWatching(GameTestHelper helper) {
		pool(helper);
		helper.spawnWithNoFreeWill(EntityTypes.WOLF, new Vec3(0.5, FLOOR_Y + 1.0, 6.5));
		Grazer mob = helper.spawnWithNoFreeWill(Species.COMMON_PIPISTRELLE, new Vec3(8.5, FLOOR_Y + 1.0, 6.5));
		helper.setBlock(8, FLOOR_Y, 6, Blocks.DIRT);
		FlitDriver driver = poolBat(helper, mob);
		driver.drives(0, 0);
		List<String> trace = trace(helper, mob, () -> driver.tick(DAY),
				() -> driver.behaviour() + " " + driver.where() + ": " + driver.reason());
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(driver.behaviour().equals("alert"), "does not watch: " + trace))
				.thenExecute(() -> mob.setPos(helper.absoluteVec(new Vec3(8.5, FLOOR_Y - 1.0, 8.5))))
				.thenWaitUntil(() -> helper.assertTrue(mob.isInWater(), "not in the water: " + trace))
				// Before its alert can run out by itself, 3 s after it last saw the wolf.
				.thenExecuteAfter(2 * SECOND, () -> outOfWater(helper, mob, driver, trace))
				.thenSucceed();
	}

	private static void outOfWater(GameTestHelper helper, Grazer mob, FlitDriver driver, List<String> trace) {
		helper.assertTrue(driver.where() == FlitRoutine.Where.AIR && !mob.isInWater(), "still in the water: " + trace);
	}

	/** The pad's floor under water 3 deep, but for its rim. */
	private static void pool(GameTestHelper helper) {
		stage(helper, false).discard();
		for (int x = 0; x < PAD_SIZE; x++) {
			for (int z = 0; z < PAD_SIZE; z++) {
				boolean rim = x == 0 || x == PAD_SIZE - 1 || z == 0 || z == PAD_SIZE - 1;
				helper.setBlock(x, FLOOR_Y - 3, z, Blocks.DIRT);
				for (int y = FLOOR_Y - 2; y <= FLOOR_Y; y++) {
					helper.setBlock(x, y, z, rim ? Blocks.DIRT : Blocks.WATER);
				}
			}
		}
	}

	/** Comes down worn out more than 5 blocks from its roost, and practically never goes up by itself. */
	private static FlitDriver poolBat(GameTestHelper helper, Grazer mob) {
		mob.manual();
		FlitDriver.Plan plan = new FlitDriver.Plan(
				new FlitRoutine(new FlitRoutine.Flit("wander", 8),
						new FlitRoutine.Hawk("hawk_insects", 0.9, new GroundPlan.Duration(160, 160)),
						new FlitRoutine.Rest(action("roost", 400), 0.95, "roost"),
						new FlitRoutine.Airborne("get_airborne", 100_000, 3, 5)),
				Gate.ANY.not(), new FlightDriver.Gait("fly", 5),
				new FlightThreats.Plan(0.005, 70, new FlightThreats.Flee("flee", 5, 4, false, 100, 18, 20,
						new GroundPlan.Duration(200, 200), false),
						new GroundPlan.Alert("alert", null, 10, true, false, 3 * SECOND)),
				new FlitGround(new FlitGround.Crawl("crawl", 2, 0.5F),
						new FlitGround.ComeDown("come_down", 0.85, 5, 2, 4)));
		return new FlitDriver(plan, mob, helper.absolutePos(PERCH), 1);
	}

	/** A grass floor, a pillar or a ceiling at the perch, and a parrot there the test ticks itself. */
	private static Grazer stage(GameTestHelper helper, boolean pillar) {
		for (int x = 0; x < PAD_SIZE; x++) {
			for (int z = 0; z < PAD_SIZE; z++) {
				helper.setBlock(x, FLOOR_Y, z, Blocks.GRASS_BLOCK);
			}
		}
		if (pillar) {
			for (int y = FLOOR_Y + 1; y < PERCH.getY(); y++) {
				helper.setBlock(PERCH.getX(), y, PERCH.getZ(), Blocks.STONE);
			}
		} else {
			helper.setBlock(PERCH.above(), Blocks.STONE);
		}
		BlockPos low = helper.absolutePos(new BlockPos(-AROUND, 0, -AROUND));
		BlockPos high = helper.absolutePos(new BlockPos(PAD_SIZE + AROUND, 0, PAD_SIZE + AROUND));
		for (int x = Math.min(low.getX(), high.getX()) >> 4; x <= Math.max(low.getX(), high.getX()) >> 4; x++) {
			for (int z = Math.min(low.getZ(), high.getZ()) >> 4; z <= Math.max(low.getZ(), high.getZ()) >> 4; z++) {
				helper.getLevel().setChunkForced(x, z, true);
			}
		}
		Grazer mob = helper.spawnWithNoFreeWill(Species.PARROT, Vec3.atBottomCenterOf(PERCH));
		mob.manual();
		return mob;
	}

	/** A soaring bird of {@code mass} kg that flees heavier threats; a wolf's box makes it about 35 kg. */
	private static FlightDriver bird(GameTestHelper helper, Grazer mob, double mass) {
		return bird(helper, mob, mass, 20);
	}

	/** One that flies {@code least} to two blocks more from its threat. */
	private static FlightDriver bird(GameTestHelper helper, Grazer mob, double mass, double least) {
		return bird(helper, mob, mass, least, Gate.ANY.not());
	}

	/** @param home when it flies to its ledge for no other reason */
	private static FlightDriver bird(GameTestHelper helper, Grazer mob, double mass, double least, Gate home) {
		FlightDriver.Plan plan = new FlightDriver.Plan(
				new FlightRoutine(new FlightRoutine.Soar("soar", 14, new GroundPlan.Duration(600, 600), 0.9),
						new FlightRoutine.Feed(action("eat_held", 60), 0.9, 8),
						new FlightRoutine.FlyTo("fly_to_ledge", "ledge", 0.9),
						new FlightRoutine.Rest(action("sleep", 200), 0.9, false)),
				new FlightDriver.Times(Gate.is(Phase.DAY), Gate.ANY.not(), home),
				new FlightDriver.Gait("fly", 6), new FlightDriver.Gait("fly", 6), 1,
				new FlightThreats.Plan(mass, 70, new FlightThreats.Flee("flee", 6, 10, true, 100, least, least + 2,
						new GroundPlan.Duration(400, 400), true), null),
				new PerchPastime.Plan(action("preen", 60), Gate.ANY));
		FlightDriver driver = new FlightDriver(plan, mob, helper.absolutePos(PERCH), FlightDriver.Carrion.NONE, 1);
		driver.drives(0, 0);
		return driver;
	}

	/** Ticks the driver and keeps each change of what it does and why, for the failure messages. */
	private static List<String> trace(GameTestHelper helper, Grazer mob, Runnable tick,
			java.util.function.Supplier<String> now) {
		List<String> trace = new ArrayList<>();
		helper.onEachTick(() -> {
			tick.run();
			String line = now.get();
			if (trace.isEmpty() || !trace.getLast().endsWith(" " + line)) {
				trace.add(mob.tickCount + " " + line);
			}
		});
		return trace;
	}

	private static GroundPlan.Action action(String clip, int holdTicks) {
		return new GroundPlan.Action(clip, clip, new GroundPlan.Duration(holdTicks, holdTicks));
	}
}
