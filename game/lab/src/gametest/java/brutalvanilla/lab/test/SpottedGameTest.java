package brutalvanilla.lab.test;

import brutalvanilla.anim.Clip;
import brutalvanilla.kit.AnimatedMob;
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
import brutalvanilla.lab.gen.SabreToothedTigerPlan;
import brutalvanilla.lab.gen.SpottedHyenaPlan;
import brutalvanilla.lab.gen.TigerPlan;
import brutalvanilla.lab.gen.WildBoarPlan;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * A hunter that stalks holds still for moments, unseen, while its prey could see it. Creeping it is seen from a third of its
 * prey's range for threats. Spotted near it runs at its prey, from farther it gives up ({@code spotted}), as when another
 * animal saw it and called. Prey without a routine never notices: {@link HunterGameTest}.
 */
public final class SpottedGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int PAD_SIZE = 25;
	private static final int SECOND = 20;
	/** Ticks before which no prey answers a hunter that bursts out at it, and after which all do, with one to see it in. */
	private static final int NOT_YET = 4, BY_NOW = 12;
	private static final Vec3 START = new Vec3(6.5, 2.0, 12.5);

	/** Prey that lives as it does anywhere, walking, feeding and looking about, is crept up on, from whatever side. */
	@GameTest(structure = PAD, maxTicks = 3600, padding = 40)
	public void aTigerCreepsUpOnALiveDeer(GameTestHelper helper) {
		creepsUp(helper, Species.TIGER, TigerPlan.PLAN, Species.RED_DEER, RedDeerPlan.PLAN, 0);
	}

	@GameTest(structure = PAD, maxTicks = 3600, padding = 40)
	public void aTigerCreepsUpOnALiveDeerFromBehind(GameTestHelper helper) {
		creepsUp(helper, Species.TIGER, TigerPlan.PLAN, Species.RED_DEER, RedDeerPlan.PLAN, 180);
	}

	@GameTest(structure = PAD, maxTicks = 3600, padding = 40)
	public void aTigerCreepsUpOnALiveBoar(GameTestHelper helper) {
		creepsUp(helper, Species.TIGER, TigerPlan.PLAN, Species.WILD_BOAR, WildBoarPlan.PLAN, 90);
	}

	@GameTest(structure = PAD, maxTicks = 3600, padding = 40)
	public void aSabreToothCreepsUpOnALiveDeer(GameTestHelper helper) {
		creepsUp(helper, Species.SABRE_TOOTHED_TIGER, SabreToothedTigerPlan.PLAN, Species.RED_DEER, RedDeerPlan.PLAN, 270);
	}

	/** It stands for no longer than a freeze lasts, and its stalk ends in a leap or a run at the prey, or once a boar has seen it. */
	private static void creepsUp(GameTestHelper helper, EntityType<Grazer> type, GroundPlan plan, EntityType<Grazer> preyType,
			GroundPlan preyPlan, int angle) {
		grass(helper);
		Vec3 middle = new Vec3(12.5, 2, 12.5);
		var prey = new Animal(helper, preyType, preyPlan, middle);
		var hunter = new Animal(helper, type, plan, middle.add(new Vec3(10, 0, 0).yRot((float) Math.toRadians(angle))));
		prey.routine.drives(0.95, 0, false);
		hunter.routine.drives(0.97, 0, false);
		int[] stood = {0};
		Vec3[] last = {hunter.mob.position()};
		helper.onEachTick(() -> {
			boolean stalks = hunter.routine.behaviour().equals("hunt") && !hunter.said("close enough to strike") && !hunter.said("rushes");
			// Its first path takes it a think.
			stood[0] = stalks && hunter.mob.position().distanceTo(last[0]) < 0.001 ? stood[0] + 1 : 0;
			last[0] = hunter.mob.position();
			helper.assertTrue(stood[0] <= 10 * SECOND, "stands %d ticks, %.1f off: %s, prey %s"
					.formatted(stood[0], hunter.mob.distanceTo(prey.mob), hunter.trace, prey.trace));
			helper.assertFalse(hunter.said("no nearer for 25 s: gave up"), "gave up: " + hunter.trace);
		});
		helper.succeedWhen(() -> helper.assertTrue(
				hunter.said("close enough to strike") || hunter.said("rushes") || hunter.said("which fights back"),
				"%.1f off: %s, prey %s".formatted(hunter.mob.distanceTo(prey.mob), hunter.trace, prey.trace)));
	}

	/**
	 * It creeps up on a deer that looks away or lowers its head, and holds still unseen for one that looks its way, but not
	 * for longer than a head stays up.
	 */
	@GameTest(structure = PAD, maxTicks = 3600, padding = 40)
	public void aTigerFreezesWhileAnIdleDeerLooksItsWay(GameTestHelper helper) {
		grass(helper);
		var tiger = new Animal(helper, Species.TIGER, TigerPlan.PLAN, START);
		var deer = new Animal(helper, Species.RED_DEER, RedDeerPlan.PLAN, START.add(10, 0, 0));
		int[] watched = {0};
		int[] frozen = {0};
		Vec3[] last = {null};
		helper.onEachTick(() -> {
			tiger.routine.drives(0.8, 0, false);
			deer.routine.drives(0, 0, false);
			// It would else walk about.
			deer.mob.getNavigation().stop();
			deer.mob.setYRot(90);
			deer.mob.setYBodyRot(90);
			// Else the tiger may come all the way while its head is down.
			if (frozen[0] == 0) {
				keepHeadUp(deer.mob, "clash");
			}
			boolean stalks = tiger.routine.behaviour().equals("hunt") && !tiger.said("close enough to strike") && !tiger.said("rushes");
			watched[0] = stalks && deer.mob.watches(tiger.mob) ? watched[0] + 1 : 0;
			if (watched[0] > SECOND && watched[0] < 7 * SECOND) {
				frozen[0]++;
				helper.assertTrue(tiger.mob.position().distanceTo(last[0]) < 0.01, "crept: " + tiger.trace);
				helper.assertTrue(tiger.mob.heldGait() != null, "stands up from its crouch: " + tiger.trace);
				helper.assertFalse(deer.said("tiger at "), "seen: " + deer.trace);
			}
			last[0] = tiger.mob.position();
		});
		helper.succeedWhen(() -> {
			helper.assertTrue(tiger.said("close enough to strike") || tiger.said("rushes"),
					"no strike at " + tiger.mob.distanceTo(deer.mob) + ": " + tiger.trace);
			helper.assertTrue(frozen[0] > 0, "never froze: " + tiger.trace);
		});
	}

	/** It freezes for its prey only: another deer that faces its way sees it creep, from a third of its alert's 24 blocks. */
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
				sentry.mob.setYRot(90);
				sentry.mob.setYBodyRot(90);
				sentry.mob.setYHeadRot(90);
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

	/**
	 * Told that a lion leaps, the whole herd knows of it half a second later, once each has taken it in; of a stalk they are
	 * not told, and none knows of the lion before it leaps.
	 */
	@GameTest(structure = PAD, maxTicks = 600, padding = 40)
	public void aHerdToldOfALeapKnowsOfItSoon(GameTestHelper helper) {
		grass(helper);
		var lion = new Animal(helper, Species.LION, LionPlan.PLAN, START);
		helper.spawnWithNoFreeWill(Species.PLAINS_ZEBRA, START.add(4, 0, 0)).manual();
		List<Animal> herd = new ArrayList<>();
		for (int i = 0; i < 10; i++) {
			herd.add(new Animal(helper, Species.PLAINS_ZEBRA, PlainsZebraPlan.PLAN, START.add(15, 0, 2 * i - 9)));
		}
		lion.routine.drives(0.8, 0, false);
		Vec3[] crouched = {null};
		int[] since = {-1};
		helper.onEachTick(() -> {
			if (since[0] >= 0) {
				if (++since[0] == BY_NOW) {
					var missed = herd.stream().filter(zebra -> !zebra.said("lion at ")).map(zebra -> zebra.trace).toList();
					helper.assertTrue(missed.isEmpty(), "not seen yet: " + missed);
				}
				return;
			}
			Clip clip = lion.mob.action();
			if (clip != null && clip.name().equals("pounce")) {
				crouched[0] = crouched[0] == null ? lion.mob.position() : crouched[0];
				since[0] = lion.mob.position().distanceTo(crouched[0]) > 0.1 ? 0 : -1;
			}
			herd.forEach(zebra -> {
				zebra.routine.drives(0, 0, false);
				zebra.mob.getNavigation().stop();
				zebra.mob.rushedBy(lion.mob);
				// A zebra whose turn came after the lion's in the tick of the leap has seen it by now.
				helper.assertTrue(since[0] == 0 || !zebra.mob.hasSpotted(lion.mob), "seen before it leapt: " + zebra.trace);
			});
		});
		helper.succeedWhen(() -> helper.assertTrue(since[0] > BY_NOW, "no leap: " + lion.trace));
	}

	/** A lion that leaps tells its prey itself, which begins to run before it lands and is hit all the same. */
	@GameTest(structure = PAD, maxTicks = 1200, padding = 40)
	public void aZebraStartsUnderTheLeapAtItAndIsHit(GameTestHelper helper) {
		grass(helper);
		var lion = new Animal(helper, Species.LION, LionPlan.PLAN, START);
		var zebra = new Animal(helper, Species.PLAINS_ZEBRA, PlainsZebraPlan.PLAN, START.add(9, 0, 0));
		lion.routine.drives(0.8, 0, false);
		Vec3[] crouched = {null}, stood = {null};
		int[] since = {-1};
		helper.onEachTick(() -> {
			if (since[0] >= 0) {
				if (++since[0] <= NOT_YET) {
					helper.assertFalse(zebra.said("lion at "), "seen after " + since[0] + " ticks: " + zebra.trace);
				} else if (since[0] == BY_NOW) {
					helper.assertTrue(zebra.said("lion at ") || zebra.said("hit by"), "not seen yet: " + zebra.trace);
					helper.assertTrue(zebra.mob.getHealth() < zebra.mob.getMaxHealth(), "missed, %.1f off, it ran %.1f: %s"
							.formatted(lion.mob.distanceTo(zebra.mob), zebra.mob.position().distanceTo(stood[0]), lion.trace));
				}
				return;
			}
			staysTurnedAway(zebra);
			stood[0] = zebra.mob.position();
			Clip clip = lion.mob.action();
			if (clip != null && clip.name().equals("pounce")) {
				crouched[0] = crouched[0] == null ? lion.mob.position() : crouched[0];
				since[0] = lion.mob.position().distanceTo(crouched[0]) > 0.1 ? 0 : -1;
			}
		});
		helper.succeedWhen(() -> helper.assertTrue(since[0] > BY_NOW, "no leap: " + lion.trace));
	}

	/** Behind a deer that never looks round, a tiger walks up, creeps only the last blocks, and keeps to its pace. */
	@GameTest(structure = PAD, maxTicks = 700, padding = 40)
	public void aTigerWalksUpWhileUnseen(GameTestHelper helper) {
		grass(helper);
		var tiger = new Animal(helper, Species.TIGER, TigerPlan.PLAN, START.add(-4, 0, 0));
		var deer = new Animal(helper, Species.RED_DEER, RedDeerPlan.PLAN, START.add(10, 0, 0));
		tiger.routine.drives(0.8, 0, false);
		int[] paces = {0, 0};
		String[] last = {""};
		helper.onEachTick(() -> {
			staysTurnedAway(deer);
			if (tiger.routine.behaviour().equals("hunt") && !tiger.said("close enough to strike")) {
				String now = tiger.routine.gait();
				paces[0] += now.equals(last[0]) ? 0 : 1;
				paces[1] += now.equals("walk") || tiger.mob.distanceTo(deer.mob) < 8.5 ? 0 : 1;
				last[0] = now;
			}
		});
		helper.succeedWhen(() -> {
			helper.assertTrue(tiger.said("close enough to strike"), "not there yet: " + tiger.trace);
			helper.assertTrue(paces[0] <= 6 && paces[1] <= 3 * SECOND,
					paces[0] + " changes of pace, " + paces[1] + " ticks not at a walk from afar: " + tiger.trace);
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

	/** Its clip holds this deer's head up and towards the tiger, which creeps on after a freeze, is seen near it and runs. */
	@GameTest(structure = PAD, maxTicks = 1800, padding = 40)
	public void aTigerCreepsOnAtADeerThatWatchesOnAndOn(GameTestHelper helper) {
		grass(helper);
		var tiger = new Animal(helper, Species.TIGER, TigerPlan.PLAN, START);
		var deer = new Animal(helper, Species.RED_DEER, RedDeerPlan.PLAN, START.add(10, 0, 0));
		tiger.routine.drives(0.8, 0, false);
		helper.onEachTick(() -> {
			deer.routine.drives(0, 0, false);
			deer.mob.getNavigation().stop();
			deer.mob.setYRot(90);
			deer.mob.setYBodyRot(90);
			deer.mob.setYHeadRot(90);
			if (!tiger.said("close enough to strike")) {
				keepHeadUp(deer.mob, "clash");
			}
		});
		helper.succeedWhen(() -> helper.assertTrue(tiger.said("spotted by the red_deer: rushes it"), "no rush at "
				+ tiger.mob.distanceTo(deer.mob) + ": " + tiger.trace));
	}

	/** Prey that walks on, its back to the hunter, is faster than a stalk: the tiger runs at it from where it is. */
	@GameTest(structure = PAD, maxTicks = 1400, padding = 40)
	public void aTigerRushesADeerThatWalksOn(GameTestHelper helper) {
		grass(helper);
		// At a walk the tiger gets on by half the pad meanwhile.
		var tiger = new Animal(helper, Species.TIGER, TigerPlan.PLAN, START.add(-5, 0, 0));
		var deer = new Animal(helper, Species.RED_DEER, RedDeerPlan.PLAN, START.add(3, 0, 0));
		tiger.routine.drives(0.8, 0, false);
		int[] since = {0};
		helper.onEachTick(() -> {
			if (!tiger.said("rushes")) {
				staysTurnedAway(deer);
				keepsAhead(tiger.mob, deer.mob, 8);
			} else if (++since[0] == BY_NOW) {
				helper.assertTrue(deer.mob.hasSpotted(tiger.mob), "does not know of the rush yet: " + deer.trace);
			}
		});
		helper.succeedWhen(() -> {
			helper.assertTrue(tiger.said("no nearer for 25 s: rushes the red_deer"), "no rush: " + tiger.trace);
			helper.assertTrue(since[0] > BY_NOW, "just begun");
		});
	}

	/** A strike that is a run takes the bear there from where it stands. */
	@GameTest(structure = PAD, maxTicks = 1400, padding = 40)
	public void aPolarBearRushesASealThatGetsNoNearer(GameTestHelper helper) {
		grass(helper);
		var bear = new Animal(helper, Species.POLAR_BEAR, PolarBearPlan.PLAN, START.add(-4, 0, 0));
		var seal = helper.spawnWithNoFreeWill(Species.GREY_SEAL, START.add(6, 0, 0));
		seal.automatic("morning");
		helper.onEachTick(() -> {
			seal.drives(0, 0, false);
			if (!bear.said("rushes")) {
				keepHeadUp(seal, "bask");
				keepsAhead(bear.mob, seal, 10);
			}
			bear.routine.drives(0.8, 0, false);
		});
		helper.succeedWhen(() -> {
			helper.assertTrue(bear.said("no nearer for 25 s: rushes the grey_seal"), "no rush: " + bear.trace);
			helper.assertTrue(seal.getHealth() < seal.getMaxHealth(), "not reached: " + bear.trace + ", seal " + seal.reason());
		});
	}

	/** Along x, where its hunter comes from behind. */
	private static void staysTurnedAway(Animal prey) {
		prey.routine.drives(0, 0, false);
		prey.mob.getNavigation().stop();
		prey.mob.setYRot(-90);
		prey.mob.setYHeadRot(-90);
		prey.mob.setYBodyRot(-90);
	}

	private static void keepsAhead(Grazer hunter, Grazer prey, double blocks) {
		prey.setPos(hunter.getX() + blocks, prey.getY(), prey.getZ());
	}

	/** By a clip that claims the head, which its routine did not start and leaves alone. */
	static void keepHeadUp(AnimatedMob mob, String clip) {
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
