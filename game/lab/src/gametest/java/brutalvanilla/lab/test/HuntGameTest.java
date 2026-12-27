package brutalvanilla.lab.test;

import brutalvanilla.anim.Clip;
import brutalvanilla.kit.FlightDriver.Gait;
import brutalvanilla.kit.GroundPlan;
import brutalvanilla.kit.HuntDriver;
import brutalvanilla.kit.HuntRoutine;
import brutalvanilla.kit.MobAnimation;
import brutalvanilla.kit.PredatorFeed;
import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.Marks;
import brutalvanilla.lab.Species;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * A lone ground hunter that eats its own kill (#450), run by a {@link HuntDriver} of its own: no species of the lab
 * hunts yet, so it has the bear's body and clips with a stalker's or a pursuer's plan, and vanilla animals for prey.
 */
public final class HuntGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int PAD_SIZE = 25;
	private static final int SECOND = 20;
	private static final int HOLD = 100;
	private static final Vec3 START = new Vec3(6.5, 2.0, 12.5);
	/** Where its prey stands, 8 blocks from it. */
	private static final Vec3 NEAR = new Vec3(14.5, 2.0, 12.5);
	private static final HuntRoutine STALKER = hunter(null, new HuntRoutine.Stalk(new Gait("walk", 1.5F), "pounce", 4),
			HuntRoutine.How.AMBUSH);

	/** Hungry, a stalker creeps up, pounces, kills with the game's own hits, and eats the kill where it fell. */
	@GameTest(structure = PAD, maxTicks = 1200, padding = 32)
	public void aHungryStalkerKillsAndEats(GameTestHelper helper) {
		var hunter = new Hunter(helper, STALKER, 0.8);
		var pig = helper.spawnWithNoFreeWill(EntityTypes.PIG, NEAR);
		hunter.killsAndEats(pig, Set.of(HuntRoutine.Phase.STALK, HuntRoutine.Phase.POUNCE, HuntRoutine.Phase.FINISH));
	}

	/** A pursuer runs at it from the start. */
	@GameTest(structure = PAD, maxTicks = 1200, padding = 32)
	public void aHungryPursuerKillsAndEats(GameTestHelper helper) {
		var hunter = new Hunter(helper, pursuer(null), 0.8);
		var pig = helper.spawnWithNoFreeWill(EntityTypes.PIG, NEAR);
		hunter.killsAndEats(pig, Set.of(HuntRoutine.Phase.CHASE, HuntRoutine.Phase.FINISH));
	}

	@GameTest(structure = PAD, maxTicks = 400, padding = 32)
	public void aFedHunterLeavesPrey(GameTestHelper helper) {
		var hunter = new Hunter(helper, pursuer(null), 0.3);
		var pig = helper.spawnWithNoFreeWill(EntityTypes.PIG, NEAR);
		hunter.leaves("not hungry enough to hunt", pig);
	}

	/** A cow is too heavy for its diet, and it never takes a wolf. */
	@GameTest(structure = PAD, maxTicks = 400, padding = 32)
	public void preyItsDietDoesNotAllowIsLeft(GameTestHelper helper) {
		var hunter = new Hunter(helper, pursuer(null), 0.8);
		var cow = helper.spawnWithNoFreeWill(EntityTypes.COW, NEAR);
		var wolf = helper.spawnWithNoFreeWill(EntityTypes.WOLF, NEAR.add(0, 0, 4));
		hunter.leaves("leaves the cow", cow, wolf);
	}

	/** Prey of low appeal is left until it is hungrier than its hunt asks (0.6, so 0.73), then hunted to the kill. */
	@GameTest(structure = PAD, maxTicks = 1200, padding = 32)
	public void wellDefendedPreyWaitsForMoreHunger(GameTestHelper helper) {
		var hunter = new Hunter(helper, pursuer(null), 0.7);
		var sheep = helper.spawnWithNoFreeWill(EntityTypes.SHEEP, NEAR);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(hunter.said("not hungry enough for the sheep (appeal low)"),
						"no reason: " + hunter.trace))
				.thenIdle(5 * SECOND)
				.thenExecute(() -> {
					helper.assertTrue(sheep.getHealth() == sheep.getMaxHealth() && !hunter.driver.active(),
							"hunted: " + hunter.trace);
					hunter.hunger = 0.8;
				})
				.thenWaitUntil(() -> helper.assertTrue(!sheep.isAlive(), "not killed: " + hunter.trace))
				.thenSucceed();
	}

	/** Only a digger reaches into a burrow: prey at its mouth is left, and hunted once it is out. */
	@GameTest(structure = PAD, maxTicks = 1200, padding = 32)
	public void preyInItsBurrowIsLeftUntilItComesOut(GameTestHelper helper) {
		var hunter = new Hunter(helper, pursuer(null), 0.8);
		helper.setBlock(14, 2, 12, Blocks.CARPET.brown());
		var pig = helper.spawnWithNoFreeWill(EntityTypes.PIG, NEAR);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(hunter.said("leaves the pig in burrow"), "no reason: " + hunter.trace))
				.thenExecuteFor(5 * SECOND, () -> helper.assertTrue(!hunter.driver.active()
						&& pig.getHealth() == pig.getMaxHealth(), "hunted: " + hunter.trace))
				.thenExecute(() -> pig.snapTo(pig.getX(), pig.getY(), pig.getZ() + 3))
				.thenWaitUntil(() -> helper.assertTrue(!pig.isAlive(), "not killed: " + hunter.trace))
				.thenSucceed();
	}

	/** An animal that lives in no burrow is not safe on the mouth of one. */
	@GameTest(structure = PAD, maxTicks = 1200, padding = 32)
	public void aSheepOnABurrowIsHunted(GameTestHelper helper) {
		var hunter = new Hunter(helper, pursuer(null), 0.8);
		helper.setBlock(14, 2, 12, Blocks.CARPET.brown());
		var sheep = helper.spawnWithNoFreeWill(EntityTypes.SHEEP, NEAR);
		helper.succeedWhen(() -> helper.assertTrue(!sheep.isAlive(), "not killed: " + hunter.trace));
	}

	/** Prey that gets to its burrow in time has escaped. */
	@GameTest(structure = PAD, maxTicks = 500, padding = 32)
	public void aChaseEndsAtTheBurrow(GameTestHelper helper) {
		var hunter = new Hunter(helper, pursuer(null), 0.8);
		helper.setBlock(18, 2, 12, Blocks.CARPET.brown());
		var pig = helper.spawnWithNoFreeWill(EntityTypes.PIG, NEAR);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(hunter.driver.phase() == HuntRoutine.Phase.CHASE, "no chase"))
				.thenExecute(() -> pig.snapTo(pig.getX() + 4, pig.getY(), pig.getZ()))
				.thenWaitUntil(() -> helper.assertTrue(hunter.said("pig in burrow: gave up the pig"),
						"not given up: " + hunter.trace))
				.thenIdle(5 * SECOND)
				.thenExecute(() -> helper.assertTrue(!hunter.driver.active() && pig.getHealth() == pig.getMaxHealth(),
						"went on: " + hunter.trace))
				.thenSucceed();
	}

	/** Prey in a low crown or in the air is not hunted, and nothing keeps it from being hunted once it is down. */
	@GameTest(structure = PAD, maxTicks = 1200, padding = 32)
	public void preyInATreeIsLeftUntilItComesDown(GameTestHelper helper) {
		var hunter = new Hunter(helper, pursuer(null), 0.8);
		helper.setBlock(14, 2, 12, Blocks.OAK_LOG);
		helper.setBlock(14, 3, 12, Blocks.OAK_LOG);
		var pig = helper.spawnWithNoFreeWill(EntityTypes.PIG, NEAR.add(0, 2, 0));
		hunter.leavesUntilDown(pig, "leaves the pig in tree");
	}

	@GameTest(structure = PAD, maxTicks = 1200, padding = 32)
	public void preyInTheAirIsLeftUntilItComesDown(GameTestHelper helper) {
		var hunter = new Hunter(helper, pursuer(null), 0.8);
		var pig = helper.spawnWithNoFreeWill(EntityTypes.PIG, NEAR.add(0, 3, 0));
		pig.setNoGravity(true);
		hunter.leavesUntilDown(pig, "leaves the pig in air");
	}

	/** A fallen log is no tree: prey that stands on one is hunted. */
	@GameTest(structure = PAD, maxTicks = 1200, padding = 32)
	public void preyOnAFallenLogIsHunted(GameTestHelper helper) {
		var hunter = new Hunter(helper, pursuer(null), 0.8);
		helper.setBlock(14, 2, 12, Blocks.OAK_LOG);
		var pig = helper.spawnWithNoFreeWill(EntityTypes.PIG, NEAR.add(0, 1, 0));
		helper.succeedWhen(() -> helper.assertTrue(!pig.isAlive(), "not killed: " + hunter.trace));
	}

	/** Nor are the roots of a mangrove a tree: prey on them, two high, is hunted over them. */
	@GameTest(structure = PAD, maxTicks = 1200, padding = 32)
	public void preyOnRootsIsHunted(GameTestHelper helper) {
		var hunter = new Hunter(helper, pursuer(null), 0.8);
		for (int x = 12; x <= 16; x++) {
			for (int z = 10; z <= 14; z++) {
				helper.setBlock(x, 2, z, Blocks.MANGROVE_ROOTS);
			}
		}
		helper.setBlock(14, 3, 12, Blocks.MANGROVE_ROOTS);
		var pig = helper.spawnWithNoFreeWill(EntityTypes.PIG, NEAR.add(0, 2, 0));
		helper.succeedWhen(() -> helper.assertTrue(!pig.isAlive(), "not killed: " + hunter.trace));
	}

	/** Prey that takes off for a moment in a chase is followed and caught where it lands. */
	@GameTest(structure = PAD, maxTicks = 500, padding = 32)
	public void aChaseGoesOnUnderPreyThatFlutters(GameTestHelper helper) {
		var hunter = new Hunter(helper, pursuer(null), 0.8);
		var pig = helper.spawnWithNoFreeWill(EntityTypes.PIG, NEAR);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(hunter.driver.phase() == HuntRoutine.Phase.CHASE, "no chase"))
				.thenExecute(() -> {
					pig.setNoGravity(true);
					pig.snapTo(pig.getX() + 5, pig.getY() + 1.5, pig.getZ());
				})
				.thenExecuteAfter(8, () -> {
					helper.assertTrue(hunter.driver.phase() == HuntRoutine.Phase.CHASE, "gave up: " + hunter.trace);
					pig.setNoGravity(false);
				})
				.thenWaitUntil(() -> helper.assertTrue(!pig.isAlive(), "not killed: " + hunter.trace))
				.thenSucceed();
	}

	/** On a pillar in plain sight: it gives up once, and leaves that prey alone for a while. */
	@GameTest(structure = PAD, maxTicks = 500, padding = 32)
	public void preyItCannotReachIsGivenUp(GameTestHelper helper) {
		for (int y = 2; y < 6; y++) {
			helper.setBlock(14, y, 12, Blocks.STONE);
		}
		var hunter = new Hunter(helper, pursuer(null), 0.8);
		var pig = helper.spawnWithNoFreeWill(EntityTypes.PIG, NEAR.add(0, 4, 0));
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(hunter.said("no path to its prey: gave up the pig"),
						"not given up: " + hunter.trace))
				.thenIdle(10 * SECOND)
				.thenExecute(() -> {
					helper.assertTrue(pig.isAlive() && !hunter.driver.active(), "went on: " + hunter.trace);
					helper.assertTrue(hunter.trace.stream().filter(t -> t.contains("gave up")).count() == 1,
							"tried again at once: " + hunter.trace);
				})
				.thenSucceed();
	}

	/** {@code not group_beyond}: alone it does not hunt; with one of its kind near it does. */
	@GameTest(structure = PAD, maxTicks = 1200, padding = 32)
	public void aHunterThatNeedsItsPackWaitsForIt(GameTestHelper helper) {
		var hunter = new Hunter(helper, pursuer(10.0), 0.8);
		var pig = helper.spawnWithNoFreeWill(EntityTypes.PIG, NEAR);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(hunter.said("its pack is not within 10.0 blocks"),
						"no reason: " + hunter.trace))
				.thenIdle(5 * SECOND)
				.thenExecute(() -> {
					helper.assertTrue(pig.isAlive() && !hunter.driver.active(), "hunted alone: " + hunter.trace);
					helper.spawnWithNoFreeWill(Species.BEAR, START.add(0, 0, -5)).manual();
				})
				.thenWaitUntil(() -> helper.assertTrue(!pig.isAlive(), "not killed: " + hunter.trace))
				.thenSucceed();
	}

	/** Hit while it eats: it breaks off, keeping the hunger it has left, and then goes on at its kill. */
	@GameTest(structure = PAD, maxTicks = 1200, padding = 32)
	public void aHitInterruptsItsMeal(GameTestHelper helper) {
		var hunter = new Hunter(helper, pursuer(null), 0.8);
		helper.spawnWithNoFreeWill(EntityTypes.PIG, NEAR);
		var wolf = helper.spawnWithNoFreeWill(EntityTypes.WOLF, new Vec3(2.5, 2, 2.5));
		double[] cut = {0};
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(hunter.eating() && hunter.hunger < 0.6, "not eating: " + hunter.trace))
				.thenExecute(() -> {
					cut[0] = hunter.hunger;
					hunter.mob.hurtServer(helper.getLevel(), helper.getLevel().damageSources().mobAttack(wolf), 1);
				})
				.thenWaitUntil(() -> helper.assertTrue(hunter.said("hit by wolf") && !hunter.eating(),
						"not broken off: " + hunter.trace))
				.thenExecute(() -> helper.assertTrue(hunter.hunger > cut[0] - 0.05, "hunger " + hunter.hunger))
				.thenWaitUntil(() -> helper.assertTrue(hunter.hunger < 0.01 && !hunter.driver.active(),
						"did not finish its meal: " + hunter.trace))
				.thenSucceed();
	}

	private static HuntRoutine pursuer(@Nullable Double packWithin) {
		return hunter(packWithin, null, HuntRoutine.How.PURSUIT);
	}

	private static HuntRoutine hunter(@Nullable Double packWithin, HuntRoutine.@Nullable Stalk stalk, HuntRoutine.How how) {
		var diet = new HuntRoutine.Diet(1, 500, Map.of("ground", 7.9F), how,
				List.of(new HuntRoutine.Selector("kind", "carnivore")), List.of(), false);
		return new HuntRoutine(new HuntRoutine.Hunt("hunt", 0.6, 16, packWithin, "bear", Set.of("ground"), List.of(diet),
				stalk, new HuntRoutine.Chase(new Gait("run", 7.9F), 40), "attack", false, new GroundPlan.Duration(900, 900)),
				new GroundPlan.Action("eat_kill", "eat_ground", new GroundPlan.Duration(HOLD, HOLD)));
	}

	/** A bear on the pad whose hunt the test ticks itself, at a hunger that only its meals change. */
	private static final class Hunter {
		final GameTestHelper helper;
		final Grazer mob;
		final HuntDriver driver;
		final Set<HuntRoutine.Phase> phases = EnumSet.noneOf(HuntRoutine.Phase.class);
		final List<String> trace = new ArrayList<>();
		double hunger;

		Hunter(GameTestHelper helper, HuntRoutine routine, double hunger) {
			this.helper = helper;
			this.hunger = hunger;
			for (int x = 0; x < PAD_SIZE; x++) {
				for (int z = 0; z < PAD_SIZE; z++) {
					helper.setBlock(x, 1, z, Blocks.GRASS_BLOCK);
				}
			}
			mob = helper.spawnWithNoFreeWill(Species.BEAR, START);
			mob.manual();
			driver = new HuntDriver(routine, mob, Hunter::profile, 1, Marks.SITE);
			mob.listen(new MobAnimation.ActionListener() {
				@Override
				public void mark(Clip action, String mark) {
					driver.mark(mark);
				}
			});
			helper.onEachTick(() -> {
				this.hunger = driver.tick(this.hunger);
				if (driver.phase() != null) {
					phases.add(driver.phase());
				}
				String now = driver.behaviour() + " " + driver.phase() + ": " + driver.reason();
				if (trace.isEmpty() || !trace.getLast().endsWith(" " + now)) {
					trace.add(mob.tickCount + " " + now);
				}
			});
		}

		/** The masses are the test's own; the kit knows no vanilla animal's. */
		static HuntRoutine.@Nullable Profile profile(LivingEntity other) {
			String name = EntityType.getKey(other.getType()).getPath();
			return switch (name) {
				case "pig" -> new HuntRoutine.Profile(name, null, 80, Set.of("mammal"), Set.of(), 4, Set.of("burrow"));
				case "sheep" -> new HuntRoutine.Profile(name, null, 45, Set.of("mammal"), Set.of("horns"), 4, Set.of(), 0.3,
						Set.of());
				case "cow" -> new HuntRoutine.Profile(name, null, 600, Set.of("mammal"), Set.of(), 4, Set.of());
				case "wolf" -> new HuntRoutine.Profile(name, null, 40, Set.of("carnivore"), Set.of(), 4, Set.of());
				default -> null;
			};
		}

		boolean said(String reason) {
			return trace.stream().anyMatch(t -> t.contains(reason));
		}

		boolean eating() {
			return driver.behaviour().equals("eat_kill") && mob.action() != null && mob.action().name().equals("eat_ground");
		}

		void killsAndEats(LivingEntity prey, Set<HuntRoutine.Phase> through) {
			Vec3[] fell = {null};
			helper.onEachTick(() -> {
				if (eating() && driver.kill() != null) {
					fell[0] = new Vec3(driver.kill().x(), driver.kill().y(), driver.kill().z());
					double off = mob.position().distanceTo(fell[0]);
					helper.assertTrue(off <= PredatorFeed.AT_FOOD + 0.1, "eats " + off + " blocks from its kill: " + trace);
				}
			});
			helper.startSequence()
					.thenWaitUntil(() -> helper.assertTrue(!prey.isAlive(), "not killed: " + trace))
					.thenExecute(() -> {
						helper.assertTrue(phases.containsAll(through), "went through " + phases + ": " + trace);
						helper.assertTrue(prey.getLastHurtByMob() == mob, "killed by something else");
						helper.assertTrue(hunger > 0.7, "fed before it ate");
					})
					.thenWaitUntil(() -> helper.assertTrue(eating() && hunger < 0.4, "not eating: " + trace))
					.thenWaitUntil(() -> helper.assertTrue(hunger < 0.01 && !driver.active() && mob.action() == null,
							"not fed: " + trace))
					.thenExecute(() -> helper.assertTrue(fell[0] != null, "no carcass"))
					.thenSucceed();
		}

		/** Left where it is for 5 seconds, then hunted at once when it stands on the ground: it was never given up. */
		void leavesUntilDown(LivingEntity prey, String why) {
			helper.startSequence()
					.thenWaitUntil(() -> helper.assertTrue(said(why), "no reason: " + trace))
					.thenExecuteFor(5 * SECOND, () -> helper.assertTrue(!driver.active()
							&& prey.getHealth() == prey.getMaxHealth(), "hunted: " + trace))
					.thenExecute(() -> {
						Vec3 down = helper.absoluteVec(NEAR.add(0, 0, 3));
						prey.setNoGravity(false);
						prey.snapTo(down.x, down.y, down.z);
					})
					.thenExecuteAfter(2 * SECOND, () -> helper.assertTrue(driver.active() || !prey.isAlive(),
							"still left alone: " + trace))
					.thenWaitUntil(() -> helper.assertTrue(!prey.isAlive(), "not killed: " + trace))
					.thenSucceed();
		}

		void leaves(String why, LivingEntity... prey) {
			helper.onEachTick(() -> helper.assertTrue(!driver.active() && mob.action() == null, "hunted: " + trace));
			helper.startSequence()
					.thenWaitUntil(() -> helper.assertTrue(said(why), "no reason: " + trace))
					.thenIdle(5 * SECOND)
					.thenExecute(() -> {
						for (LivingEntity one : prey) {
							helper.assertTrue(one.isAlive() && one.getHealth() == one.getMaxHealth(), "hurt");
						}
					})
					.thenSucceed();
		}
	}
}
