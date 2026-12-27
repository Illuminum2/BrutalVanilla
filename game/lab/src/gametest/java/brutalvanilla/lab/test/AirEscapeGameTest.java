package brutalvanilla.lab.test;

import brutalvanilla.kit.AirEscape;
import brutalvanilla.kit.GroundPlan;
import brutalvanilla.kit.GroundRoutine;
import brutalvanilla.kit.GroundTime.Gate;
import brutalvanilla.kit.MobAnimation;
import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.Marks;
import brutalvanilla.lab.Species;
import brutalvanilla.lab.gen.ChickenPlan;
import brutalvanilla.lab.gen.EuropeanHerringGullPlan;
import brutalvanilla.lab.gen.HeronPlan;
import brutalvanilla.lab.gen.ParrotPlan;
import brutalvanilla.lab.gen.WesternCapercailliePlan;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.SweetBerryBushBlock;
import net.minecraft.world.phys.Vec3;

/**
 * Ground birds that escape by air, on the server: the test runs their routine itself, on a grass pad, beside a wolf
 * that stands still. The parrot's flee is shortened to fit the pad (its plan flies 30 to 100 blocks).
 */
public final class AirEscapeGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int FLOOR = 41;
	private static final int FLOOR_Y = 1;
	/** Blocks past the pad that a flight of its plan's 30 blocks from the middle may end. */
	private static final int PAST = 16;
	private static final Vec3 CENTRE = new Vec3(20.5, 2.0, 20.5);
	private static final long NOON = 6000, NIGHT = 16000, MORNING = 1000;
	private static final GroundPlan PARROT = ParrotPlan.PLAN.flying(List.of(
			new AirEscape.Flight("flee", "fly", 8.7F, 8, 12, true, 6, 100, 0, false, false)));
	/** It flies from crown to crown now and then, sooner and less far than its plan's. */
	private static final GroundPlan PARROT_IN_CROWNS = ParrotPlan.PLAN.flying(List.of(
			new AirEscape.Flight("fly_about", "fly", 8.7F, 6, 24, true, 0, 0, 0.02, false, false)));
	/** The gull's patrol, lower and shorter, and its flee, shortened to fit the pad. */
	private static final GroundPlan GULL = EuropeanHerringGullPlan.PLAN.flying(List.of(
			new AirEscape.Flight("patrol_shore", "glide", 6.5F, 1, 16, false, 0, 0, 0, false, false)
					.patrolling(8, 160, 160, 0.3, Gate.of(List.of("day"))),
			new AirEscape.Flight("flee", "fly", 7.6F, 8, 12, false, 6, 100, 0, false, false)));

	/** Without the patrol, which would take it off its rock too. */
	private static final GroundPlan GULL_FLEE = EuropeanHerringGullPlan.PLAN.flying(List.of(
			new AirEscape.Flight("flee", "fly", 7.6F, 8, 12, false, 6, 100, 0, false, false)));

	/** Their flees too, shortened to fit the pad; the heron's plan flies into no tree, the capercaillie's does. */
	private static final GroundPlan HERON = HeronPlan.PLAN.flying(List.of(
			new AirEscape.Flight("flee", "fly", 7.6F, 8, 14, false, 6, 100, 0, false, false)));
	private static final GroundPlan CAPERCAILLIE = WesternCapercailliePlan.PLAN.flying(List.of(
			new AirEscape.Flight("flee", "fly", 7.6F, 8, 14, true, 6, 100, 0, false, false)));

	@GameTest(structure = PAD, maxTicks = 300, padding = 48, skyAccess = true)
	public void aParrotFliesFromAWolfAndLandsFurtherOff(GameTestHelper helper) {
		Grazer parrot = bird(helper, Species.PARROT);
		Mob wolf = wolf(helper, 4);
		boolean[] flew = run(helper, parrot, PARROT);
		helper.succeedWhen(() -> {
			helper.assertTrue(flew[0], "never flew");
			helper.assertTrue(!parrot.isNoGravity() && parrot.onGround(), "not down");
			helper.assertTrue(parrot.distanceTo(wolf) > 10, "only " + parrot.distanceTo(wolf) + " off");
		});
	}

	/** It lands in the tree away from the wolf, and comes down once the wolf has been gone for its alert's time. */
	@GameTest(structure = PAD, maxTicks = 900, padding = 48, skyAccess = true)
	public void aParrotFliesIntoATreeAndComesDownWhenCalm(GameTestHelper helper) {
		Grazer parrot = bird(helper, Species.PARROT);
		for (int y = FLOOR_Y + 1; y <= FLOOR_Y + 2; y++) {
			helper.setBlock(10, y, 20, Blocks.OAK_LOG);
		}
		for (int x = 9; x <= 11; x++) {
			for (int z = 19; z <= 21; z++) {
				helper.setBlock(x, FLOOR_Y + 3, z, Blocks.OAK_LEAVES);
			}
		}
		Mob wolf = wolf(helper, 4);
		double grass = parrot.getY();
		var seen = new ArrayList<String>();
		run(helper, parrot, PARROT, seen);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(parrot.onGround() && !parrot.isNoGravity()
						&& parrot.getY() > grass + 2, "not up the tree, at " + parrot.position() + ": " + seen))
				.thenExecute(wolf::discard)
				.thenWaitUntil(() -> helper.assertTrue(parrot.onGround() && !parrot.isNoGravity()
						&& parrot.getY() < grass + 0.5, "not down, at " + parrot.position()))
				.thenSucceed();
	}

	/**
	 * Calm, it flies from tree to tree and lands in them, on top as well as on a bough below, and it comes down when it
	 * hungers.
	 */
	@GameTest(structure = PAD, maxTicks = 6000, padding = 48, skyAccess = true)
	public void aParrotLivesInTheCrowns(GameTestHelper helper) {
		Walls.open(helper);
		Grazer parrot = bird(helper, Species.PARROT);
		parrot.getRandom().setSeed(helper.getLevel().getRandom().nextLong());
		double grass = parrot.getY();
		int bough = 6, top = 11;
		for (int x : new int[] {10, 30}) {
			for (BlockPos pos : BlockPos.betweenClosed(x - 2, FLOOR_Y + bough, 18, x + 2, FLOOR_Y + top, 22)) {
				if (pos.getY() == FLOOR_Y + bough || pos.getY() == FLOOR_Y + top) {
					helper.setBlock(pos, Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true));
				}
			}
			for (int y = FLOOR_Y + 1; y < FLOOR_Y + top; y++) {
				helper.setBlock(x, y, 20, Blocks.OAK_LOG);
			}
		}
		parrot.snapTo(helper.absoluteVec(new Vec3(10.5, FLOOR_Y + top + 1, 20.5)));
		GroundRoutine routine = new GroundRoutine(PARROT_IN_CROWNS, parrot, Marks.SITE,
				helper.getLevel().getRandom().nextLong());
		routine.drives(0, 0, false);
		boolean[] aloft = {false}, on = {false, false}, hungry = {false};
		int[] landings = {0};
		var seen = new ArrayList<String>();
		helper.onEachTick(() -> {
			routine.drives(hungry[0] ? 0.9 : 0, 0, false);
			routine.tick(NOON);
			if (aloft[0] && !parrot.isNoGravity()) {
				double up = parrot.getY() - grass;
				landings[0]++;
				helper.assertTrue(hungry[0] || up > bough - 1.5, "landed " + up + " up, not in a tree: " + seen);
				on[up > bough + 1.5 ? 0 : 1] = true;
			}
			aloft[0] = parrot.isNoGravity();
			String does = routine.behaviour() + ": " + routine.reason();
			if (seen.isEmpty() || !seen.getLast().startsWith(does)) {
				seen.add(does + " at " + helper.relativeVec(parrot.position()));
			}
		});
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(on[0] && on[1] && landings[0] >= 3,
						"top " + on[0] + ", bough " + on[1] + " after " + landings[0] + ": " + seen))
				.thenExecute(() -> hungry[0] = true)
				.thenWaitUntil(() -> helper.assertTrue(!parrot.isNoGravity() && parrot.getY() < grass + 0.5,
						"not down, at " + parrot.position() + ": " + routine.reason()))
				.thenSucceed();
	}

	/** On a rock too steep to walk down: calm, it glides down near by, also the ones that never fly into a tree. */
	@GameTest(structure = PAD, maxTicks = 400, padding = 48, skyAccess = true)
	public void aCalmChickenFliesDownFromARock(GameTestHelper helper) {
		fliesDown(helper, Species.CHICKEN, ChickenPlan.PLAN);
	}

	@GameTest(structure = PAD, maxTicks = 400, padding = 48, skyAccess = true)
	public void aCalmGullFliesDownFromARock(GameTestHelper helper) {
		fliesDown(helper, Species.EUROPEAN_HERRING_GULL, GULL_FLEE);
	}

	private static void fliesDown(GameTestHelper helper, EntityType<Grazer> type, GroundPlan plan) {
		Walls.open(helper);
		Grazer bird = bird(helper, type);
		double grass = bird.getY();
		rock(helper);
		bird.snapTo(helper.absoluteVec(CENTRE.add(0, 6, 0)));
		var seen = new ArrayList<String>();
		boolean[] flew = run(helper, bird, plan, seen);
		double[] way = {0};
		Vec3[] last = {bird.position()};
		helper.onEachTick(() -> {
			way[0] += bird.position().distanceTo(last[0]);
			last[0] = bird.position();
		});
		helper.succeedWhen(() -> {
			helper.assertTrue(bird.onGround() && !bird.isNoGravity() && bird.getY() < grass + 0.5,
					"not down, at " + bird.position() + ": " + seen);
			helper.assertTrue(flew[0], "did not fly: " + seen);
			helper.assertTrue(way[0] < 40, "a way of " + way[0] + " blocks down six");
		});
	}

	/** With nothing under it that it flies from, it beats its wings against the fall. */
	@GameTest(structure = PAD, maxTicks = 200, padding = 48, skyAccess = true)
	public void aFallingChickenFluttersDownUnhurt(GameTestHelper helper) {
		fluttersDown(helper, Species.CHICKEN, ChickenPlan.PLAN);
	}

	@GameTest(structure = PAD, maxTicks = 200, padding = 48, skyAccess = true)
	public void aFallingGullFluttersDownUnhurt(GameTestHelper helper) {
		fluttersDown(helper, Species.EUROPEAN_HERRING_GULL, GULL_FLEE);
	}

	private static void fluttersDown(GameTestHelper helper, EntityType<Grazer> type, GroundPlan plan) {
		Grazer bird = bird(helper, type);
		double grass = bird.getY();
		bird.snapTo(helper.absoluteVec(CENTRE.add(0, 10, 0)));
		run(helper, bird, plan);
		double[] fastest = {0};
		helper.onEachTick(() -> {
			if (bird.getY() < grass + 5) {
				fastest[0] = Math.min(fastest[0], bird.getY() - bird.yo);
			}
		});
		helper.succeedWhen(() -> {
			helper.assertTrue(bird.onGround(), "still falling");
			helper.assertTrue(bird.getHealth() == bird.getMaxHealth(), "hurt, " + bird.getHealth() + " left");
			helper.assertTrue(fastest[0] > -0.15, "fell " + -fastest[0] + " blocks a tick");
		});
	}

	/** A wolf on a rock beside its fall: it takes wing before it is down. */
	@GameTest(structure = PAD, maxTicks = 800, padding = 48, skyAccess = true)
	public void aFallingChickenTakesWingFromAWolf(GameTestHelper helper) {
		Grazer chicken = bird(helper, Species.CHICKEN);
		rock(helper);
		chicken.snapTo(helper.absoluteVec(CENTRE.add(2, 10, 0)));
		helper.spawnWithNoFreeWill(EntityTypes.WOLF, CENTRE.add(0, 6, 0));
		boolean[] down = {false};
		var seen = new ArrayList<String>();
		boolean[] flew = run(helper, chicken, ChickenPlan.PLAN, seen);
		helper.onEachTick(() -> down[0] |= chicken.onGround() && !flew[0]);
		helper.succeedWhen(() -> {
			helper.assertFalse(down[0], "fell to the ground: " + seen);
			helper.assertTrue(flew[0], "never flew: " + seen);
			helper.assertTrue(chicken.onGround() && !chicken.isNoGravity(),
					"not down, at " + helper.relativeVec(chicken.position()) + ": " + seen);
		});
	}

	/** On its ledge it stays, however steep the rock. */
	@GameTest(structure = PAD, maxTicks = 400, padding = 48, skyAccess = true)
	public void aCalmGullStaysOnItsLedge(GameTestHelper helper) {
		staysUp(helper, () -> {
			rock(helper);
			helper.setBlock(20, FLOOR_Y + 7, 20, Blocks.CARPET.gray());
		}, Species.EUROPEAN_HERRING_GULL, GULL_FLEE, 6);
	}

	/** In a small pen it stays too: the grass outside is no lower. */
	@GameTest(structure = PAD, maxTicks = 400, padding = 48, skyAccess = true)
	public void aCalmChickenStaysInASmallPen(GameTestHelper helper) {
		staysUp(helper, () -> {
			for (BlockPos pos : BlockPos.betweenClosed(18, FLOOR_Y + 1, 18, 22, FLOOR_Y + 1, 22)) {
				if (Math.max(Math.abs(pos.getX() - 20), Math.abs(pos.getZ() - 20)) == 2) {
					helper.setBlock(pos, Blocks.STONE);
					helper.setBlock(pos.above(), Blocks.STONE);
				}
			}
		}, Species.CHICKEN, ChickenPlan.PLAN, 0);
	}

	private static void staysUp(GameTestHelper helper, Runnable build, EntityType<Grazer> type, GroundPlan plan,
			int up) {
		Grazer bird = bird(helper, type);
		build.run();
		bird.snapTo(helper.absoluteVec(CENTRE.add(0, up, 0)));
		double height = bird.getY();
		var seen = new ArrayList<String>();
		boolean[] flew = run(helper, bird, plan, seen);
		helper.runAfterDelay(380, () -> {
			helper.assertFalse(flew[0] || bird.getY() < height - 0.5, "left, at " + bird.position() + ": " + seen);
			helper.succeed();
		});
	}

	/** A block of stone three wide and six high in the middle of the pad. */
	private static void rock(GameTestHelper helper) {
		for (BlockPos pos : BlockPos.betweenClosed(19, FLOOR_Y + 1, 19, 21, FLOOR_Y + 6, 21)) {
			helper.setBlock(pos, Blocks.STONE);
		}
	}

	@GameTest(structure = PAD, maxTicks = 200, padding = 48, skyAccess = true)
	public void aChickenFluttersFromANearWolf(GameTestHelper helper) {
		Grazer chicken = bird(helper, Species.CHICKEN);
		Mob wolf = wolf(helper, 2);
		boolean[] flew = run(helper, chicken, ChickenPlan.PLAN);
		helper.succeedWhen(() -> {
			helper.assertTrue(flew[0], "never flew");
			helper.assertTrue(!chicken.isNoGravity() && chicken.distanceTo(wolf) > 4, "not away");
		});
	}

	@GameTest(structure = PAD, maxTicks = 200, padding = 48, skyAccess = true)
	public void aChickenRunsFromAFartherWolf(GameTestHelper helper) {
		Grazer chicken = bird(helper, Species.CHICKEN);
		// The wolf stands inside the pad's 25 blocks: the walls round them block its sight.
		chicken.snapTo(helper.absoluteVec(CENTRE.add(-8, 0, 0)));
		Mob wolf = wolf(helper, 0);
		var seen = new ArrayList<String>();
		boolean[] flew = run(helper, chicken, ChickenPlan.PLAN, seen);
		helper.succeedWhen(() -> {
			helper.assertFalse(flew[0], "flew from 8 blocks");
			helper.assertTrue(chicken.distanceTo(wolf) > 11, "only " + chicken.distanceTo(wolf) + " off: " + seen);
			helper.assertTrue(seen.stream().anyMatch(s -> s.startsWith("flee: ")), "never fled: " + seen);
		});
	}

	/** Its flutter_up starts only at a threat on the ground ({@code not threat_aerial}): from one in the air it runs. */
	@GameTest(structure = PAD, maxTicks = 200, padding = 48, skyAccess = true)
	public void aChickenRunsFromANearThreatInTheAir(GameTestHelper helper) {
		Grazer chicken = bird(helper, Species.CHICKEN);
		Mob wolf = helper.spawnWithNoFreeWill(EntityTypes.WOLF, CENTRE.add(2, 1, 0));
		wolf.setNoGravity(true);
		var seen = new ArrayList<String>();
		boolean[] flew = run(helper, chicken, ChickenPlan.PLAN, seen);
		helper.succeedWhen(() -> {
			helper.assertFalse(flew[0], "flew from a threat in the air");
			helper.assertTrue(chicken.distanceTo(wolf) > 11, "only " + chicken.distanceTo(wolf) + " off: " + seen);
			helper.assertTrue(seen.stream().anyMatch(s -> s.startsWith("flee: ")), "never fled: " + seen);
		});
	}

	/** Below a closed canopy, with its plan's own flight of 30 blocks and more: it flies as far as it can under the leaves. */
	@GameTest(structure = PAD, maxTicks = 300, padding = 48, skyAccess = true)
	public void aParrotFleesBelowAClosedCanopy(GameTestHelper helper) {
		Grazer parrot = bird(helper, Species.PARROT);
		for (int x = 0; x < FLOOR; x++) {
			for (int z = 0; z < FLOOR; z++) {
				helper.setBlock(x, FLOOR_Y + 7, z, Blocks.OAK_LEAVES.defaultBlockState()
						.setValue(LeavesBlock.PERSISTENT, true));
			}
		}
		getsAway(helper, parrot, ParrotPlan.PLAN, 4, true);
	}

	/** On a small island its plan's 30 blocks end past the shore: it flies as far as there is ground, or the pad's wall. */
	@GameTest(structure = PAD, maxTicks = 300, padding = 48, skyAccess = true)
	public void aGullOnASmallIslandFleesToItsFarEnd(GameTestHelper helper) {
		getsAway(helper, bird(helper, Species.EUROPEAN_HERRING_GULL), EuropeanHerringGullPlan.PLAN, -4, false);
	}

	private static void getsAway(GameTestHelper helper, Grazer bird, GroundPlan plan, double wolfAt,
			boolean below) {
		Mob wolf = wolf(helper, wolfAt);
		var seen = new ArrayList<String>();
		boolean[] flew = run(helper, bird, plan, seen);
		helper.succeedWhen(() -> {
			helper.assertTrue(flew[0], "never flew: " + seen);
			helper.assertTrue(!bird.isNoGravity() && bird.onGround(),
					"not down, at " + helper.relativeVec(bird.position()) + ": " + seen);
			helper.assertTrue(bird.distanceTo(wolf) > 14, "only " + bird.distanceTo(wolf) + " off: " + seen);
			double y = helper.relativeVec(bird.position()).y;
			helper.assertTrue(y < FLOOR_Y + 1.5 || !below, "not on the grass, at " + y);
		});
	}

	/** Under a low roof there is no way up: it stays on the ground and says why. */
	@GameTest(structure = PAD, maxTicks = 200, padding = 48, skyAccess = true)
	public void aParrotWithNoWayOutStaysDown(GameTestHelper helper) {
		Grazer parrot = bird(helper, Species.PARROT);
		for (int x = 0; x < FLOOR; x++) {
			for (int z = 0; z < FLOOR; z++) {
				helper.setBlock(x, FLOOR_Y + 3, z, Blocks.STONE);
			}
		}
		wolf(helper, 4);
		GroundRoutine routine = new GroundRoutine(PARROT, parrot, Marks.SITE, 1);
		routine.drives(0, 0, false);
		boolean[] said = {false};
		helper.onEachTick(() -> {
			routine.tick(NOON);
			said[0] |= routine.reason().contains("no landing point");
			helper.assertFalse(parrot.isNoGravity(), "took off: " + routine.reason());
		});
		helper.runAfterDelay(100, () -> {
			helper.assertTrue(said[0], "never said why: " + routine.reason());
			helper.succeed();
		});
	}

	@GameTest(structure = PAD, maxTicks = 2400, padding = 48, skyAccess = true)
	public void aHungryGullPatrolsAndLandsAndStaysDown(GameTestHelper helper) {
		Grazer gull = bird(helper, Species.EUROPEAN_HERRING_GULL);
		double grass = gull.getY();
		GroundRoutine routine = new GroundRoutine(GULL, gull, Marks.SITE, 1);
		routine.drives(0.5, 0, false);
		double[] top = {grass};
		int[] takeOffs = {0};
		boolean[] up = {false};
		helper.onEachTick(() -> {
			routine.tick(NOON);
			if (gull.isNoGravity() && !up[0]) {
				takeOffs[0]++;
			}
			up[0] = gull.isNoGravity();
			top[0] = Math.max(top[0], gull.getY());
		});
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(takeOffs[0] > 0 && !up[0] && gull.onGround(),
						"not down again: " + routine.reason()))
				.thenExecute(() -> {
					helper.assertTrue(top[0] > grass + 5, "only " + (top[0] - grass) + " up");
					routine.drives(0.5, 0, false);
				})
				.thenIdle(200)
				.thenExecute(() -> helper.assertTrue(takeOffs[0] == 1, "took off again: " + routine.reason()))
				.thenSucceed();
	}

	@GameTest(structure = PAD, maxTicks = 500, padding = 48, skyAccess = true)
	public void aHitGullBreaksOffItsPatrolAndFlees(GameTestHelper helper) {
		Grazer gull = bird(helper, Species.EUROPEAN_HERRING_GULL);
		GroundRoutine routine = new GroundRoutine(GULL, gull, Marks.SITE, 1);
		routine.drives(0.5, 0, false);
		helper.onEachTick(() -> routine.tick(NOON));
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue("patrol_shore".equals(routine.behaviour()), "no patrol"))
				.thenExecute(() -> gull.hurtServer(helper.getLevel(),
						helper.getLevel().damageSources().mobAttack(wolf(helper, 4)), 1))
				.thenWaitUntil(() -> helper.assertTrue("flee".equals(routine.behaviour()), routine.reason()))
				.thenSucceed();
	}

	/** It rests at any hour, so its sleep ends by itself (up to five minutes), still by night. */
	@GameTest(structure = PAD, maxTicks = 7000, padding = 48, skyAccess = true)
	public void aTiredHeronSleepsInATreeAndComesDownHungry(GameTestHelper helper) {
		sleepsUpAndComesDown(helper, new Roosting(helper, Species.HERON, HERON, 7, 5), NIGHT, 0.9);
	}

	@GameTest(structure = PAD, maxTicks = 1600, padding = 48, skyAccess = true)
	public void aCapercaillieSleepsInATreeAndComesDownInTheMorning(GameTestHelper helper) {
		sleepsUpAndComesDown(helper, new Roosting(helper, Species.WESTERN_CAPERCAILLIE, CAPERCAILLIE, 7, 5), MORNING, 0);
	}

	@GameTest(structure = PAD, maxTicks = 1600, padding = 48, skyAccess = true)
	public void aCapercaillieWalksToALowRoostAndDownAgain(GameTestHelper helper) {
		Roosting hen = new Roosting(helper, Species.WESTERN_CAPERCAILLIE, CAPERCAILLIE, 7, 1);
		helper.startSequence()
				.thenWaitUntil(hen::assertAsleepUp)
				.thenExecute(() -> {
					hen.time = MORNING;
					hen.routine.drives(0, 0, false);
				})
				.thenWaitUntil(() -> helper.assertTrue(hen.onGrass(), "not down: " + hen.seen))
				.thenExecute(() -> helper.assertTrue(hen.flights == 0, "flew: " + hen.seen))
				.thenSucceed();
	}

	@GameTest(structure = PAD, maxTicks = 900, padding = 48, skyAccess = true)
	public void aChickenWithNoRoostSleepsOnTheGround(GameTestHelper helper) {
		sleepsOnTheGround(helper, Species.CHICKEN, ChickenPlan.PLAN, NIGHT);
	}

	@GameTest(structure = PAD, maxTicks = 900, padding = 48, skyAccess = true)
	public void aCapercaillieWithNoRoostSleepsOnTheGround(GameTestHelper helper) {
		sleepsOnTheGround(helper, Species.WESTERN_CAPERCAILLIE, CAPERCAILLIE, NIGHT);
	}

	@GameTest(structure = PAD, maxTicks = 900, padding = 48, skyAccess = true)
	public void aTiredCapercaillieWithNoRoostSleepsOnTheGroundByDay(GameTestHelper helper) {
		sleepsOnTheGround(helper, Species.WESTERN_CAPERCAILLIE, CAPERCAILLIE, NOON);
	}

	/** Its plan makes do with the ground: on a flat field it sleeps where it is. */
	private static void sleepsOnTheGround(GameTestHelper helper, EntityType<Grazer> type, GroundPlan plan, long from) {
		Grazer bird = bird(helper, type);
		var routine = new GroundRoutine(plan, bird, Marks.SITE, 1);
		routine.drives(0, 1, false);
		long[] time = {from};
		helper.onEachTick(() -> routine.tick(time[0]));
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue("sleep".equals(routine.behaviour())
						&& bird.phase() == MobAnimation.Phase.HOLD, "not asleep: " + routine.reason()))
				.thenIdle(100)
				.thenExecute(() -> {
					helper.assertTrue("sleep".equals(routine.behaviour()), "got up: " + routine.reason());
					routine.drives(0, 0, false);
					time[0] = MORNING;
				})
				.thenWaitUntil(() -> helper.assertTrue(bird.action() == null, "still asleep in the morning"))
				.thenSucceed();
	}

	/** Its plan's own flutter takes it no further than five blocks. */
	@GameTest(structure = PAD, maxTicks = 1600, padding = 48, skyAccess = true)
	public void aChickenFluttersUpToARoostBesideIt(GameTestHelper helper) {
		sleepsUpAndComesDown(helper, new Roosting(helper, Species.CHICKEN, ChickenPlan.PLAN, 3, 3), MORNING, 0);
	}

	@GameTest(structure = PAD, maxTicks = 500, padding = 48, skyAccess = true)
	public void aChickenLeavesARoostBeyondItsFlutterAlone(GameTestHelper helper) {
		Roosting chicken = new Roosting(helper, Species.CHICKEN, ChickenPlan.PLAN, 14, 8);
		helper.runAfterDelay(480, () -> {
			helper.assertTrue(chicken.flights == 0, "flew: " + chicken.seen);
			helper.succeed();
		});
	}

	@GameTest(structure = PAD, maxTicks = 1200, padding = 48, skyAccess = true)
	public void aHeronAsleepInATreeFliesFromAHit(GameTestHelper helper) {
		Roosting heron = new Roosting(helper, Species.HERON, HERON, 7, 5);
		leavesItsRoost(helper, heron, () -> heron.bird.hurtServer(helper.getLevel(), helper.getLevel().damageSources()
				.mobAttack(helper.spawnWithNoFreeWill(EntityTypes.WOLF, CENTRE.add(8, 0, 0))), 1));
	}

	/** No roosting bird's plan has a {@code wake_above}, so only a hit wakes it, as on the ground. */
	@GameTest(structure = PAD, maxTicks = 1200, padding = 48, skyAccess = true)
	public void aHeronAsleepInATreeSleepsOnBesideAWolf(GameTestHelper helper) {
		Roosting heron = new Roosting(helper, Species.HERON, HERON, 7, 5);
		helper.startSequence()
				.thenWaitUntil(heron::assertAsleepUp)
				.thenExecute(() -> helper.spawnWithNoFreeWill(EntityTypes.WOLF,
						helper.relativeVec(heron.bird.position()).add(-1, 0, 0)))
				.thenExecuteFor(200, heron::assertAsleepUp)
				.thenSucceed();
	}

	/** Both choose in the same tick from the same place, and neither pushes the other out of the tree. */
	@GameTest(structure = PAD, maxTicks = 1600, padding = 48, skyAccess = true)
	public void twoCapercailliesSleepInOneTree(GameTestHelper helper) {
		Roosting one = new Roosting(helper, Species.WESTERN_CAPERCAILLIE, CAPERCAILLIE, 7, 5);
		Roosting other = new Roosting(helper, Species.WESTERN_CAPERCAILLIE, CAPERCAILLIE, 7, 5);
		helper.startSequence()
				.thenWaitUntil(() -> {
					one.assertAsleepUp();
					other.assertAsleepUp();
				})
				.thenExecuteFor(300, () -> {
					one.assertAsleepUp();
					other.assertAsleepUp();
				})
				.thenExecute(() -> helper.assertTrue(one.flights == 1 && other.flights == 1,
						"hopped: " + one.seen + other.seen))
				.thenSucceed();
	}

	private static void leavesItsRoost(GameTestHelper helper, Roosting bird, Runnable danger) {
		helper.startSequence()
				.thenWaitUntil(bird::assertAsleepUp)
				.thenExecute(danger)
				.thenWaitUntil(() -> helper.assertTrue(bird.flights == 2 && bird.onGrass(), "stayed: " + bird.seen))
				.thenSucceed();
	}

	@GameTest(structure = PAD, maxTicks = 400, padding = 48, skyAccess = true)
	public void aCapercaillieFliesUnhurtOutOfBerryBushes(GameTestHelper helper) {
		fliesUnhurtOutOfBushes(helper, 4);
	}

	@GameTest(structure = PAD, maxTicks = 400, padding = 48, skyAccess = true)
	public void aCapercaillieFliesUnhurtOutOfBerryBushesTheOtherWay(GameTestHelper helper) {
		fliesUnhurtOutOfBushes(helper, -4);
	}

	/** It bursts up from between ripe berry bushes: one flight takes it off, and nothing hurts it before it lands. */
	private static void fliesUnhurtOutOfBushes(GameTestHelper helper, double wolfAt) {
		Grazer hen = bird(helper, Species.WESTERN_CAPERCAILLIE);
		BlockPos middle = BlockPos.containing(CENTRE);
		for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-4, 0, -4), middle.offset(4, 0, 4))) {
			if (!pos.equals(middle)) {
				helper.setBlock(pos, Blocks.SWEET_BERRY_BUSH.defaultBlockState().setValue(SweetBerryBushBlock.AGE, 3));
			}
		}
		List<String> hurts = new ArrayList<>();
		float[] health = {hen.getHealth()};
		List<String> seen = new ArrayList<>();
		boolean[] flew = run(helper, hen, CAPERCAILLIE, seen);
		helper.onEachTick(() -> {
			if (hen.getHealth() < health[0] && hen.isNoGravity()) {
				hurts.add(hen.getLastDamageSource() + " at " + helper.relativeVec(hen.position()));
			}
			health[0] = hen.getHealth();
		});
		wolf(helper, wolfAt);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(flew[0] && !hen.isNoGravity(), "has not flown and landed: " + seen))
				.thenExecute(() -> {
					helper.assertTrue(hurts.isEmpty(), "hurt in flight: " + hurts);
					double off = hen.position().distanceTo(helper.absoluteVec(CENTRE));
					helper.assertTrue(off > 5, "came down " + off + " blocks off, among the bushes");
				})
				.thenSucceed();
	}

	/** One flight up and one down, with a wait after each that would show it hopping between tree and ground. */
	private static void sleepsUpAndComesDown(GameTestHelper helper, Roosting bird, long wakes, double hunger) {
		helper.startSequence()
				.thenWaitUntil(bird::assertAsleepUp)
				.thenExecuteFor(300, bird::assertAsleepUp)
				.thenExecute(() -> {
					helper.assertTrue(bird.flights == 1, "flew more than once: " + bird.seen);
					bird.time = wakes;
					bird.routine.drives(hunger, 0, false);
				})
				.thenWaitUntil(() -> helper.assertTrue(bird.onGrass(), "not down: " + bird.seen))
				.thenIdle(300)
				.thenExecute(() -> helper.assertTrue(bird.flights == 2, "did not stay down: " + bird.seen))
				.thenSucceed();
	}

	/** A tired bird at night on the pad, some blocks from a small tree whose crown is a roost it cannot walk up to. */
	private static final class Roosting {
		private final GameTestHelper helper;
		private final Grazer bird;
		private final GroundRoutine routine;
		private final double grass;
		private final int up;
		private final List<String> seen = new ArrayList<>();
		private long time = NIGHT;
		private int flights;

		Roosting(GameTestHelper helper, EntityType<Grazer> type, GroundPlan plan, int away, int up) {
			Walls.open(helper);
			this.helper = helper;
			this.up = up;
			bird = bird(helper, type);
			grass = bird.getY();
			int x = (int) CENTRE.x - away, z = (int) CENTRE.z;
			for (int y = FLOOR_Y + 1; y < FLOOR_Y + up; y++) {
				helper.setBlock(x, y, z, Blocks.OAK_LOG);
			}
			for (BlockPos crown : BlockPos.betweenClosed(x - 1, FLOOR_Y + up, z - 1, x + 1, FLOOR_Y + up, z + 1)) {
				helper.setBlock(crown, Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true));
				helper.setBlock(crown.above(), Blocks.CARPET.purple());
			}
			routine = new GroundRoutine(plan, bird, Marks.SITE, 1);
			routine.drives(0, 1, false);
			helper.onEachTick(this::tick);
		}

		private void tick() {
			boolean flew = bird.isNoGravity();
			routine.tick(time);
			flights += !flew && bird.isNoGravity() ? 1 : 0;
			String does = routine.behaviour() + ": " + routine.reason();
			if (seen.isEmpty() || !seen.getLast().startsWith(does)) {
				seen.add(does + " at " + helper.relativeVec(bird.position()));
			}
		}

		private void assertAsleepUp() {
			helper.assertTrue("sleep".equals(routine.behaviour()) && bird.onGround() && !bird.isNoGravity()
					&& bird.getY() > grass + up - 0.5, "not asleep in the tree: " + seen);
		}

		private boolean onGrass() {
			return bird.onGround() && !bird.isNoGravity() && bird.getY() < grass + 0.5;
		}
	}

	/** Runs the bird's routine each tick; whether it has been in the air. */
	private static boolean[] run(GameTestHelper helper, Grazer bird, GroundPlan plan) {
		return run(helper, bird, plan, new ArrayList<>());
	}

	/** {@code seen} gets each new behaviour and reason with the bird's place, for a failure's message. */
	private static boolean[] run(GameTestHelper helper, Grazer bird, GroundPlan plan, List<String> seen) {
		GroundRoutine routine = new GroundRoutine(plan, bird, Marks.SITE, 1);
		routine.drives(0, 0, false);
		boolean[] flew = {false};
		helper.onEachTick(() -> {
			routine.tick(NOON);
			flew[0] |= bird.isNoGravity() && routine.gait().equals("fly");
			String does = routine.behaviour() + ": " + routine.reason();
			if (seen.isEmpty() || !seen.getLast().startsWith(does)) {
				seen.add(does + " at " + helper.relativeVec(bird.position()));
			}
		});
		return flew;
	}

	private static Grazer bird(GameTestHelper helper, EntityType<Grazer> type) {
		for (int x = 0; x < FLOOR; x++) {
			for (int z = 0; z < FLOOR; z++) {
				helper.setBlock(x, FLOOR_Y, z, Blocks.GRASS_BLOCK);
			}
		}
		// One that lands past the pad may be over a chunk that does not tick, where it would hang in the air.
		BlockPos low = helper.absolutePos(new BlockPos(-PAST, 0, -PAST));
		BlockPos high = helper.absolutePos(new BlockPos(FLOOR + PAST, 0, FLOOR + PAST));
		for (int x = Math.min(low.getX(), high.getX()) >> 4; x <= Math.max(low.getX(), high.getX()) >> 4; x++) {
			for (int z = Math.min(low.getZ(), high.getZ()) >> 4; z <= Math.max(low.getZ(), high.getZ()) >> 4; z++) {
				helper.getLevel().setChunkForced(x, z, true);
			}
		}
		Grazer bird = helper.spawnWithNoFreeWill(type, CENTRE);
		bird.manual();
		bird.getRandom().setSeed(1);
		return bird;
	}

	private static Mob wolf(GameTestHelper helper, double blocks) {
		return helper.spawnWithNoFreeWill(EntityTypes.WOLF, CENTRE.add(blocks, 0, 0));
	}
}
