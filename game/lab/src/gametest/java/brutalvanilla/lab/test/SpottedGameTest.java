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
import brutalvanilla.lab.gen.SpottedHyenaPlan;
import brutalvanilla.lab.gen.TigerPlan;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.function.BiConsumer;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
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

	/**
	 * It never moves while the deer has its head up, beyond the 8 blocks from which that minds a calm one, and gets nearer in
	 * steps while a deer that only stands about lowers it.
	 */
	@GameTest(structure = PAD, maxTicks = 3600, padding = 40)
	public void aTigerCreepsOnlyWhileAnIdleDeerHasItsHeadDown(GameTestHelper helper) {
		grass(helper);
		var tiger = new Animal(helper, Species.TIGER, TigerPlan.PLAN, START);
		var deer = new Animal(helper, Species.RED_DEER, RedDeerPlan.PLAN, START.add(10, 0, 0));
		int[] up = {0};
		Vec3[] last = {null};
		helper.onEachTick(() -> {
			tiger.routine.drives(0.8, 0, false);
			deer.routine.drives(0, 0, false);
			// It would else walk about.
			deer.mob.getNavigation().stop();
			boolean stalks = tiger.routine.behaviour().equals("hunt") && !tiger.said("close enough to strike");
			up[0] = stalks && deer.mob.headUp() ? up[0] + 1 : 0;
			if (up[0] > SECOND) {
				helper.assertTrue(tiger.mob.position().distanceTo(last[0]) < 0.01, "crept: " + tiger.trace);
				helper.assertFalse(deer.said("tiger at "), "seen: " + deer.trace);
			}
			last[0] = tiger.mob.position();
		});
		helper.succeedWhen(() -> helper.assertTrue(tiger.said("close enough to strike"), "no strike at "
				+ tiger.mob.distanceTo(deer.mob) + ": " + tiger.trace));
	}

	/** It freezes for its prey only: another deer with its head up sees it creep, from a third of its alert's 24 blocks. */
	@GameTest(structure = PAD, maxTicks = 1200, padding = 40)
	public void anotherDeerSeesTheTigerCreep(GameTestHelper helper) {
		grass(helper);
		var deer = new Animal(helper, Species.RED_DEER, RedDeerPlan.PLAN, START.add(8, 0, 0));
		var sentry = new Animal(helper, Species.RED_DEER, RedDeerPlan.PLAN, START.add(8, 0, 6));
		// It comes only once the deer eats: before its meal the deer would mind it, calm as it is.
		Animal[] tiger = {null};
		helper.onEachTick(() -> {
			deer.routine.drives(1, 0, false);
			if (!sentry.said("tiger at ")) {
				sentry.routine.drives(0, 0, false);
				sentry.mob.getNavigation().stop();
				keepHeadUp(sentry.mob, "clash");
				helper.assertTrue(tiger[0] == null || tiger[0].mob.distanceTo(sentry.mob) > 7.5, "not seen: " + sentry.trace);
			} else if (sentry.seenAt == 0) {
				sentry.seenAt = tiger[0].mob.distanceTo(sentry.mob);
			}
		});
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(deer.routine.behaviour().equals("graze"), "no meal: " + deer.trace))
				.thenExecute(() -> {
					tiger[0] = new Animal(helper, Species.TIGER, TigerPlan.PLAN, START);
					tiger[0].routine.drives(0.8, 0, false);
				})
				.thenWaitUntil(() -> helper.assertTrue(sentry.seenAt > 0,
						"not seen: " + sentry.trace + ", tiger " + tiger[0].trace))
				.thenExecute(() -> helper.assertTrue(sentry.seenAt <= 8.2, "seen from " + sentry.seenAt))
				.thenSucceed();
	}

	/** Its head is down, so the tiger gets to its strike. */
	@GameTest(structure = PAD, maxTicks = 1200, padding = 40)
	public void aGrazingDeerDoesNotSeeTheTiger(GameTestHelper helper) {
		grass(helper);
		var deer = new Animal(helper, Species.RED_DEER, RedDeerPlan.PLAN, START.add(6, 0, 0));
		helper.onEachTick(() -> deer.routine.drives(1, 0, false));
		// It comes only now: before its meal the deer would mind it, calm as it is.
		Animal[] tiger = {null};
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(deer.routine.behaviour().equals("graze"), "no meal: " + deer.trace))
				.thenExecute(() -> {
					tiger[0] = new Animal(helper, Species.TIGER, TigerPlan.PLAN, START);
					tiger[0].routine.drives(0.8, 0, false);
				})
				.thenWaitUntil(() -> helper.assertTrue(tiger[0].said("close enough to strike"), "no strike: " + tiger[0].trace))
				.thenExecute(() -> helper.assertFalse(tiger[0].said("spotted"), "spotted: " + deer.trace))
				.thenSucceed();
	}

	/**
	 * A herd with its heads up notices the lion once it is in the air, not while it still crouches and pushes off. Ten
	 * zebras, as each looks in another of the ten ticks of a think. They stand well beyond the 10 blocks from which a zebra
	 * runs: were one to run, those that look after it would run with it, and say so instead of the lion.
	 */
	@GameTest(structure = PAD, maxTicks = 600, padding = 40)
	public void aHerdSeesALionOnlyOnceItLeaps(GameTestHelper helper) {
		grass(helper);
		var lion = new Animal(helper, Species.LION, LionPlan.PLAN, START);
		helper.spawnWithNoFreeWill(Species.PLAINS_ZEBRA, START.add(4, 0, 0)).manual();
		List<Animal> herd = new ArrayList<>();
		for (int i = 0; i < 10; i++) {
			herd.add(new Animal(helper, Species.PLAINS_ZEBRA, PlainsZebraPlan.PLAN, START.add(15, 0, 2 * i - 9)));
		}
		lion.routine.drives(0.8, 0, false);
		Vec3[] crouched = {null};
		boolean[] leapt = {false};
		helper.onEachTick(() -> {
			if (!leapt[0]) {
				herd.forEach(zebra -> {
					zebra.routine.drives(0, 0, false);
					// It would else walk about.
					zebra.mob.getNavigation().stop();
				});
			}
			Clip clip = lion.mob.action();
			if (leapt[0] || clip == null || !clip.name().equals("pounce")) {
				return;
			}
			crouched[0] = crouched[0] == null ? lion.mob.position() : crouched[0];
			leapt[0] = lion.mob.position().distanceTo(crouched[0]) > 0.1;
			herd.forEach(zebra -> helper.assertTrue(leapt[0] || !zebra.mob.hasSpotted(lion.mob),
					"seen before it leapt: " + zebra.trace));
		});
		helper.succeedWhen(() -> {
			helper.assertTrue(leapt[0], "no leap: " + lion.trace);
			var missed = herd.stream().filter(zebra -> !zebra.said("lion at ")).map(zebra -> zebra.trace).toList();
			helper.assertTrue(missed.isEmpty(), "not seen in its leap: " + lion.trace + ", by zebras " + missed);
		});
	}

	/** A swimmer ashore is stalked by the same rule: basking, it dozes off and looks round in turns. */
	@GameTest(structure = PAD, maxTicks = 3600, padding = 40)
	public void aPolarBearGetsAtABaskingSeal(GameTestHelper helper) {
		grass(helper);
		for (int z = 8; z <= 16; z++) {
			helper.setBlock(20, 1, z, Blocks.WATER);
			helper.setBlock(21, 1, z, Blocks.WATER);
		}
		for (int z = 11; z <= 13; z++) {
			helper.setBlock(18, 2, z, Blocks.CARPET.cyan());
			helper.setBlock(19, 2, z, Blocks.CARPET.cyan());
		}
		var seal = helper.spawnWithNoFreeWill(Species.GREY_SEAL, new Vec3(18.5, 2.1, 12.5));
		seal.automatic("idle");
		seal.drives(0, 0, true);
		Animal[] bear = {null};
		helper.onEachTick(() -> {
			if (bear[0] != null) {
				seal.drives(0, 0, false);
				bear[0].routine.drives(0.8, 0, false);
			}
		});
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(seal.behaviour().equals("bask") && seal.isHeld(),
						"does not bask: " + seal.behaviour() + ": " + seal.reason()))
				.thenExecute(() -> {
					var random = new Random(helper.getLevel().getRandom().nextLong());
					bear[0] = new Animal(helper, Species.POLAR_BEAR, PolarBearPlan.PLAN,
							new Vec3(2 + 6 * random.nextDouble(), 2, 5 + 15 * random.nextDouble()));
				})
				.thenWaitUntil(() -> helper.assertTrue(seal.getHealth() < seal.getMaxHealth(), "not reached, %.1f off: %s, seal %s: %s"
						.formatted(bear[0].mob.distanceTo(seal), bear[0].trace, seal.behaviour(), seal.reason())))
				.thenExecute(() -> helper.assertFalse(bear[0].said("no nearer"), "did not creep up: " + bear[0].trace))
				.thenSucceed();
	}

	/** Its clip holds this deer's head up, so the tiger gets no nearer: it lets it be, and does not begin again at once. */
	@GameTest(structure = PAD, maxTicks = 1400, padding = 40)
	public void aTigerGivesUpOnADeerThatKeepsItsHeadUp(GameTestHelper helper) {
		watched(helper, Species.TIGER, TigerPlan.PLAN, (tiger, deer) -> givesUp(helper, tiger, deer,
				"no nearer for 25 s: gave up the red_deer", () -> {}));
	}

	/** A strike that is a run takes the bear there from where it stands. */
	@GameTest(structure = PAD, maxTicks = 1400, padding = 40)
	public void aPolarBearRushesASealThatKeepsItsHeadUp(GameTestHelper helper) {
		grass(helper);
		var bear = new Animal(helper, Species.POLAR_BEAR, PolarBearPlan.PLAN, START);
		var seal = helper.spawnWithNoFreeWill(Species.GREY_SEAL, START.add(10, 0, 0));
		seal.automatic("morning");
		helper.onEachTick(() -> {
			seal.drives(0, 0, false);
			if (!bear.said("rushes")) {
				keepHeadUp(seal, "bask");
			}
			bear.routine.drives(0.8, 0, false);
		});
		helper.succeedWhen(() -> {
			helper.assertTrue(bear.said("no nearer for 25 s: rushes the grey_seal"), "no rush: " + bear.trace);
			helper.assertTrue(seal.getHealth() < seal.getMaxHealth(), "not reached: " + bear.trace + ", seal " + seal.reason());
		});
	}

	private static void watched(GameTestHelper helper, EntityType<Grazer> type, GroundPlan plan,
			BiConsumer<Animal, Animal> then) {
		grass(helper);
		var hunter = new Animal(helper, type, plan, START);
		var deer = new Animal(helper, Species.RED_DEER, RedDeerPlan.PLAN, START.add(11, 0, 0));
		hunter.routine.drives(0.8, 0, false);
		helper.onEachTick(() -> {
			deer.routine.drives(0, 0, false);
			deer.mob.getNavigation().stop();
			keepHeadUp(deer.mob, "clash");
		});
		then.accept(hunter, deer);
	}

	/** By a clip that claims the head, which its routine did not start and leaves alone. */
	private static void keepHeadUp(Grazer mob, String clip) {
		if (mob.action() == null) {
			mob.start(clip);
		}
	}

	/** From 12 blocks the zebra does not see the lion creep, but the alarm of one of its herd is about it. */
	@GameTest(structure = PAD, maxTicks = 600, padding = 40)
	public void aLionGivesUpOnAZebraThatHeardAnAlarmAboutIt(GameTestHelper helper) {
		grass(helper);
		var lion = new Animal(helper, Species.LION, LionPlan.PLAN, START);
		var zebra = new Animal(helper, Species.PLAINS_ZEBRA, PlainsZebraPlan.PLAN, START.add(12, 0, 0));
		var sentry = helper.spawnWithNoFreeWill(Species.PLAINS_ZEBRA, START.add(12, 0, 10));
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

	/** It starts no stalk on a zebra that knows of it, which would end at once, but does once the zebra is calm again. */
	@GameTest(structure = PAD, maxTicks = 1200, padding = 40)
	public void aLionWaitsUntilAZebraIsCalmAgain(GameTestHelper helper) {
		grass(helper);
		var lion = new Animal(helper, Species.LION, LionPlan.PLAN, START);
		var zebra = new Animal(helper, Species.PLAINS_ZEBRA, PlainsZebraPlan.PLAN, START.add(12, 0, 0));
		var sentry = helper.spawnWithNoFreeWill(Species.PLAINS_ZEBRA, START.add(12, 0, 10));
		sentry.manual();
		sentry.earTarget(lion.mob);
		lion.routine.drives(0, 0, false);
		helper.startSequence()
				.thenExecute(() -> zebra.routine.hear(GroundRoutine.ALARM, sentry))
				.thenWaitUntil(() -> helper.assertTrue(zebra.mob.hasSpotted(lion.mob), "heard nothing: " + zebra.trace))
				.thenExecute(() -> {
					// The lion would take the sentry, which knows of nothing.
					sentry.discard();
					lion.routine.drives(0.8, 0, false);
				})
				.thenWaitUntil(() -> helper.assertTrue(lion.routine.behaviour().equals("hunt"), "no hunt: " + lion.trace))
				.thenExecute(() -> helper.assertFalse(zebra.mob.hasSpotted(lion.mob),
						"began on one that knew: " + lion.trace + ", zebra " + zebra.trace))
				.thenSucceed();
	}

	/** Fed and up, a hyena 5 blocks away counts; the deer minds it although it hunts nothing. */
	@GameTest(structure = PAD, maxTicks = 200, padding = 40)
	public void aDeerIsWaryOfACalmHyenaNearIt(GameTestHelper helper) {
		grass(helper);
		var hyena = new Animal(helper, Species.SPOTTED_HYENA, SpottedHyenaPlan.PLAN, START);
		var deer = new Animal(helper, Species.RED_DEER, RedDeerPlan.PLAN, START.add(5, 0, 0));
		helper.onEachTick(() -> helper.assertFalse(hyena.routine.behaviour().equals("hunt"), "hunts: " + hyena.trace));
		helper.succeedWhen(() -> helper.assertTrue(deer.said("hyena"), "does not mind it: " + deer.trace));
	}

	/** Asleep, the same hyena counts for nothing. */
	@GameTest(structure = PAD, maxTicks = 1200, padding = 40)
	public void aDeerDoesNotMindASleepingHyena(GameTestHelper helper) {
		grass(helper);
		var hyena = new Animal(helper, Species.SPOTTED_HYENA, SpottedHyenaPlan.PLAN, START);
		hyena.routine.drives(0, 1, false);
		Animal[] deer = {null};
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(hyena.mob.isHeld() && !hyena.mob.headUp(), "not asleep: " + hyena.trace))
				.thenExecute(() -> deer[0] = new Animal(helper, Species.RED_DEER, RedDeerPlan.PLAN, START.add(5, 0, 0)))
				.thenExecuteFor(5 * SECOND, () -> helper.assertFalse(!hyena.mob.headUp() && deer[0].said("hyena"),
						"minds it: " + deer[0].trace))
				.thenSucceed();
	}

	/** Nothing tags a hyena as a threat, but one that runs at it is one: the deer is off before the first bite. */
	@GameTest(structure = PAD, maxTicks = 600, padding = 40)
	public void aDeerRunsFromAHyenaThatChargesIt(GameTestHelper helper) {
		grass(helper);
		var hyena = new Animal(helper, Species.SPOTTED_HYENA, SpottedHyenaPlan.PLAN, START.add(-3, 0, 0));
		var deer = new Animal(helper, Species.RED_DEER, RedDeerPlan.PLAN, START.add(8, 0, 0));
		helper.startSequence()
				.thenIdle(2 * SECOND)
				.thenExecute(() -> {
					helper.assertFalse(deer.said("hyena"), "minds a hyena that does not hunt: " + deer.trace);
					hyena.routine.drives(0.9, 0, false);
				})
				.thenWaitUntil(() -> helper.assertTrue(deer.trace.getLast().contains("flee: "), "does not run: " + deer.trace
						+ ", hyena " + hyena.trace))
				.thenExecute(() -> helper.assertTrue(deer.mob.getHealth() == deer.mob.getMaxHealth(),
						"ran only once it was bitten: " + deer.trace))
				.thenSucceed();
	}

	/** Its flight ends after 10 to 20 seconds. With the hyena still after it, it is off again at once, bitten or not. */
	@GameTest(structure = PAD, maxTicks = 1200, padding = 40)
	public void aDeerRunsOnWhileAHyenaChasesIt(GameTestHelper helper) {
		grass(helper);
		var hyena = new Animal(helper, Species.SPOTTED_HYENA, SpottedHyenaPlan.PLAN, START.add(-3, 0, 0));
		var deer = new Animal(helper, Species.RED_DEER, RedDeerPlan.PLAN, START.add(8, 0, 0));
		deer.mob.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000);
		deer.mob.setHealth(1000);
		hyena.routine.drives(0.9, 0, false);
		int[] flights = {0};
		int[] stood = {0};
		// Before the deer's own tick: two flights are a single tick apart.
		deer.before = () -> {
			// The hits are not what it runs from here.
			deer.mob.setLastHurtByMob(null);
			boolean chased = hyena.routine.behaviour().equals("hunt") && hyena.mob.distanceTo(deer.mob) < 12;
			if (deer.mob.flight() != null) {
				flights[0] += flights[0] == 0 || stood[0] > 0 ? 1 : 0;
				stood[0] = 0;
			} else if (flights[0] > 0 && chased) {
				helper.assertTrue(++stood[0] <= SECOND, "stands while it is chased: " + deer.trace);
			}
		};
		helper.succeedWhen(() -> helper.assertTrue(flights[0] >= 2, flights[0] + " flights: " + deer.trace
				+ ", hyena " + hyena.trace));
	}

	/** It gives up once, unhurt prey, and does not start the same stalk again. */
	private static void givesUp(GameTestHelper helper, Animal hunter, Animal prey, String why, Runnable then) {
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(hunter.said(why), "not given up: " + hunter.trace))
				.thenIdle(5 * SECOND)
				.thenExecute(() -> {
					then.run();
					helper.assertTrue(prey.mob.getHealth() == prey.mob.getMaxHealth(), "hurt: " + hunter.trace);
					helper.assertFalse(hunter.routine.behaviour().equals("hunt"), "stalks on: " + hunter.trace);
					helper.assertTrue(hunter.trace.stream().filter(t -> t.contains(" hunt: hungry")).count() == 1,
							"tried again: " + hunter.trace);
				})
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
		/** Runs before each of its ticks; the game calls what tests register for a tick in no fixed order. */
		Runnable before = () -> {};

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
				before.run();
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
