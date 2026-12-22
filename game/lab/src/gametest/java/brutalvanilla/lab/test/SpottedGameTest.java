package brutalvanilla.lab.test;

import brutalvanilla.anim.Clip;
import brutalvanilla.kit.GroundPlan;
import brutalvanilla.kit.GroundRoutine;
import brutalvanilla.kit.GroundSite;
import brutalvanilla.kit.MobAnimation;
import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.LabAnimal;
import brutalvanilla.lab.Species;
import brutalvanilla.lab.gen.LionPlan;
import brutalvanilla.lab.gen.PlainsZebraPlan;
import brutalvanilla.lab.gen.PolarBearPlan;
import brutalvanilla.lab.gen.PreyProfiles;
import brutalvanilla.lab.gen.RedDeerPlan;
import brutalvanilla.lab.gen.TigerPlan;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * A hunter that stalks holds still, unseen, while its prey has its head up. The stalk ends once the prey has spotted it
 * ({@code spotted}), as when another animal saw it creep, from a third of its threats' range, and called. Prey without a routine never notices:
 * {@link HunterGameTest}.
 */
public final class SpottedGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int PAD_SIZE = 25;
	private static final int SECOND = 20;
	private static final Vec3 START = new Vec3(6.5, 2.0, 12.5);

	/** With its head up it does not notice the tiger, which stands still; once it grazes, the tiger creeps on. */
	@GameTest(structure = PAD, maxTicks = 1200, padding = 40)
	public void aTigerFreezesWhileADeerHasItsHeadUp(GameTestHelper helper) {
		grass(helper);
		var tiger = new Animal(helper, Species.TIGER, TigerPlan.PLAN, START);
		var deer = new Animal(helper, Species.RED_DEER, RedDeerPlan.PLAN, START.add(7, 0, 0));
		var grazes = new boolean[1];
		tiger.routine.drives(0.8, 0, false);
		helper.onEachTick(() -> {
			deer.routine.drives(grazes[0] ? 1 : 0, 0, false);
			if (!grazes[0]) {
				// It would else walk about.
				deer.mob.getNavigation().stop();
			}
		});
		var from = new Vec3[1];
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(tiger.routine.behaviour().equals("hunt"), "no hunt: " + tiger.trace))
				.thenIdle(SECOND)
				.thenExecute(() -> from[0] = tiger.mob.position())
				.thenIdle(10 * SECOND)
				.thenExecute(() -> {
					helper.assertTrue(tiger.routine.behaviour().equals("hunt"), "gave up: " + tiger.trace);
					helper.assertTrue(tiger.mob.position().distanceTo(from[0]) < 0.1, "crept: " + tiger.trace);
					helper.assertFalse(deer.said("tiger at "), "seen: " + deer.trace);
					grazes[0] = true;
				})
				.thenWaitUntil(() -> helper.assertTrue(tiger.said("close enough to strike"), "no strike: " + tiger.trace))
				.thenSucceed();
	}

	/** It freezes for its prey only: another deer with its head up sees it creep, from a third of its alert's 24 blocks. */
	@GameTest(structure = PAD, maxTicks = 1200, padding = 40)
	public void anotherDeerSeesTheTigerCreep(GameTestHelper helper) {
		grass(helper);
		var tiger = new Animal(helper, Species.TIGER, TigerPlan.PLAN, START);
		var deer = new Animal(helper, Species.RED_DEER, RedDeerPlan.PLAN, START.add(8, 0, 0));
		var sentry = new Animal(helper, Species.RED_DEER, RedDeerPlan.PLAN, START.add(8, 0, 6));
		helper.onEachTick(() -> {
			deer.routine.drives(1, 0, false);
			if (!sentry.said("tiger at ")) {
				sentry.routine.drives(0, 0, false);
				sentry.mob.getNavigation().stop();
				helper.assertTrue(tiger.mob.distanceTo(sentry.mob) > 7.5, "not seen: " + sentry.trace);
			} else if (sentry.seenAt == 0) {
				sentry.seenAt = tiger.mob.distanceTo(sentry.mob);
			}
		});
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(deer.routine.behaviour().equals("graze"), "no meal: " + deer.trace))
				.thenExecute(() -> tiger.routine.drives(0.8, 0, false))
				.thenWaitUntil(() -> helper.assertTrue(sentry.seenAt > 0,
						"not seen: " + sentry.trace + ", tiger " + tiger.trace))
				.thenExecute(() -> helper.assertTrue(sentry.seenAt <= 8.2, "seen from " + sentry.seenAt))
				.thenSucceed();
	}

	/** Its head is down, so the tiger gets to its strike. */
	@GameTest(structure = PAD, maxTicks = 1200, padding = 40)
	public void aGrazingDeerDoesNotSeeTheTiger(GameTestHelper helper) {
		grass(helper);
		var tiger = new Animal(helper, Species.TIGER, TigerPlan.PLAN, START);
		var deer = new Animal(helper, Species.RED_DEER, RedDeerPlan.PLAN, START.add(6, 0, 0));
		helper.onEachTick(() -> deer.routine.drives(1, 0, false));
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(deer.routine.behaviour().equals("graze"), "no meal: " + deer.trace))
				.thenExecute(() -> tiger.routine.drives(0.8, 0, false))
				.thenWaitUntil(() -> helper.assertTrue(tiger.said("close enough to strike"), "no strike: " + tiger.trace))
				.thenExecute(() -> helper.assertFalse(tiger.said("spotted"), "spotted: " + deer.trace))
				.thenSucceed();
	}

	/** A swimmer ashore is stalked by the same rule. It never lowers its head here, so the hunt's time ends the stalk. */
	@GameTest(structure = PAD, maxTicks = 2600, padding = 40)
	public void aPolarBearRunsOutOfTimeOnAWakefulSeal(GameTestHelper helper) {
		grass(helper);
		var bear = new Animal(helper, Species.POLAR_BEAR, PolarBearPlan.PLAN, START);
		var seal = helper.spawnWithNoFreeWill(Species.GREY_SEAL, START.add(8, 0, 0));
		seal.automatic("morning");
		helper.onEachTick(() -> {
			seal.drives(0, 0, false);
			helper.assertFalse(seal.reason().contains("polar_bear at "), "seen: " + bear.trace + ", seal " + seal.reason());
		});
		bear.routine.drives(0.8, 0, false);
		helper.succeedWhen(() -> helper.assertTrue(bear.said("gave up the grey_seal"),
				"not given up: " + bear.trace + ", seal " + seal.behaviour() + ": " + seal.reason()));
	}

	/** The zebra does not see the lion as a threat, but the alarm of one of its herd is about it. */
	@GameTest(structure = PAD, maxTicks = 600, padding = 40)
	public void aLionGivesUpOnAZebraThatHeardAnAlarmAboutIt(GameTestHelper helper) {
		grass(helper);
		var lion = new Animal(helper, Species.LION, LionPlan.PLAN, START);
		var zebra = new Animal(helper, Species.PLAINS_ZEBRA, PlainsZebraPlan.PLAN, START.add(8, 0, 0));
		var sentry = helper.spawnWithNoFreeWill(Species.PLAINS_ZEBRA, START.add(8, 0, 10));
		sentry.manual();
		lion.routine.drives(0.8, 0, false);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(lion.routine.behaviour().equals("hunt"), "no hunt: " + lion.trace))
				.thenExecute(() -> {
					sentry.earTarget(lion.mob);
					zebra.routine.hear(GroundRoutine.ALARM, sentry);
				})
				.thenWaitUntil(() -> helper.assertTrue(lion.said("spotted by the plains_zebra"),
						"not given up: " + lion.trace))
				.thenSucceed();
	}

	private static void grass(GameTestHelper helper) {
		for (int x = 0; x < PAD_SIZE; x++) {
			for (int z = 0; z < PAD_SIZE; z++) {
				helper.setBlock(x, 1, z, Blocks.GRASS_BLOCK);
			}
		}
	}

	/** One whose routine the test ticks itself, at the middle of the day. */
	private static final class Animal {
		final Grazer mob;
		final GroundRoutine routine;
		final List<String> trace = new ArrayList<>();
		/** Blocks to the hunter when it first saw it. */
		double seenAt;

		Animal(GameTestHelper helper, EntityType<Grazer> type, GroundPlan plan, Vec3 at) {
			mob = helper.spawnWithNoFreeWill(type, at);
			mob.manual();
			routine = new GroundRoutine(plan, mob, GroundSite.GRASS,
					other -> other instanceof LabAnimal animal ? PreyProfiles.BY_MOB.get(animal.name()) : null, 1);
			routine.drives(0, 0, false);
			mob.listen(new MobAnimation.ActionListener() {
				@Override
				public void mark(Clip action, String mark) {
					routine.mark(mark);
				}
			});
			helper.onEachTick(() -> {
				routine.tick(LabAnimal.DAY);
				String now = routine.behaviour() + ": " + routine.reason();
				if (trace.isEmpty() || !trace.getLast().endsWith(" " + now)) {
					trace.add(mob.tickCount + " " + now);
				}
			});
		}

		boolean said(String reason) {
			return trace.stream().anyMatch(t -> t.contains(reason));
		}
	}
}
