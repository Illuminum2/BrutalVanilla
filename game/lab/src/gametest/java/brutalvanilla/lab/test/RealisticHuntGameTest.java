package brutalvanilla.lab.test;

import brutalvanilla.kit.MobAnimation;
import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.Species;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * Whole hunts with real prey (#450): hunter and prey both run their own compiled plan, nobody is held still, and both
 * have the provisional {@link CombatStats}. The barriers around the pad keep them on ticking ground.
 *
 * <p>Prey senses a stalking hunter from near only, and the stalk then ends as spotted.
 */
public final class RealisticHuntGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int PAD_SIZE = 25;
	private static final int SECOND = 20;
	private static final Vec3 MIDDLE = new Vec3(12.5, 2.0, 12.5);
	private static final Vec3 HUNTER = new Vec3(5.5, 2.0, 12.5);
	private static final Vec3 PREY = new Vec3(16.5, 2.0, 12.5);

	/** Stalk, pounce, one blow of the lion's on a sheep's health, in the leap or after it, then the meal. The sheep grazes, turned away. */
	@GameTest(structure = PAD, maxTicks = 9600, padding = 40)
	public void aLionStalksAndKillsASheepAndEatsIt(GameTestHelper helper) {
		grass(helper);
		var lion = new Animal(helper, Species.LION, HUNTER, "day");
		var sheep = new Animal(helper, Species.DOMESTIC_SHEEP, PREY, "morning");
		helper.onEachTick(() -> {
			if (sheep.mob.isAlive() && !lion.said("close enough to strike")) {
				sheep.stands("graze", -90);
			}
		});
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(!sheep.mob.isAlive(), "not killed: " + lion.trace + sheep.trace))
				.thenExecute(() -> {
					helper.assertTrue(sheep.mob.getLastHurtByMob() == lion.mob, "killed by something else");
					helper.assertTrue(sheep.hits == 1, "hits: " + sheep.hits);
					helper.assertTrue(lion.said("close enough to strike"), "no pounce: " + lion.trace);
				})
				.thenWaitUntil(() -> helper.assertTrue(lion.eating(), "not eating: " + lion.trace))
				// Not until it is full: after a second hunt its rest time may come first.
				.thenWaitUntil(() -> helper.assertTrue(lion.mob.needs().hunger() < 0.8, "not fed: " + lion.trace))
				.thenSucceed();
	}

	/** A deer outlasts one wolf's blow: the pack takes several, and every wolf eats its fill. */
	@GameTest(structure = PAD, maxTicks = 3600, padding = 40)
	public void aWolfPackKillsARedDeerAndSharesIt(GameTestHelper helper) {
		grass(helper);
		List<Animal> wolves = new ArrayList<>();
		for (int i = -1; i <= 1; i++) {
			wolves.add(new Animal(helper, Species.GREY_WOLF, HUNTER.add(0, 0, 3 * i), "day"));
		}
		var deer = new Animal(helper, Species.RED_DEER, PREY, "morning");
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(!deer.mob.isAlive(), "not killed: " + deer.trace))
				.thenExecute(() -> {
					helper.assertTrue(wolves.stream().anyMatch(w -> w.mob == deer.mob.getLastHurtByMob()),
							"killed by something else");
					helper.assertTrue(deer.hits >= 4, "hits: " + deer.hits);
				})
				.thenWaitUntil(() -> helper.assertTrue(wolves.stream().allMatch(w -> w.said("finished eating")),
						"not all fed: " + wolves.stream().map(w -> w.trace).toList()))
				.thenSucceed();
	}

	/** Seen close by, the lion rushes the zebra, which is faster: it gives the chase up and leaves it alone for a while. */
	@GameTest(structure = PAD, maxTicks = 4800, padding = 40)
	public void aLionGivesUpAZebraThatOutrunsIt(GameTestHelper helper) {
		grass(helper);
		var lion = new Animal(helper, Species.LION, PREY.add(-7, 0, 0), "day");
		var zebra = new Animal(helper, Species.PLAINS_ZEBRA, PREY, "morning");
		zebra.outlasts();
		helper.onEachTick(() -> {
			if (!lion.said("rushes it")) {
				zebra.stands("alert", 90);
			}
		});
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(lion.said("gave up the plains_zebra"),
						"did not give up: " + lion.trace + zebra.trace))
				.thenExecute(() -> helper.assertTrue(lion.said("chased "), "no chase: " + lion.trace))
				// Under the 30 s it leaves that animal alone, though it is as hungry as before and near.
				.thenExecuteFor(20 * SECOND, () -> helper.assertTrue(
						!lion.mob.behaviour().equals("hunt"), "hunts again: " + lion.trace))
				.thenSucceed();
	}

	/** It wakes and would run, from wherever the lion came. */
	@GameTest(structure = PAD, maxTicks = 4800, padding = 40)
	public void aLionHoldsOnToADeerItLeapsOn(GameTestHelper helper) {
		grass(helper);
		double angle = helper.getLevel().getRandom().nextDouble() * 2 * Math.PI;
		var lion = new Animal(helper, Species.LION, MIDDLE.add(10 * Math.cos(angle), 0, 10 * Math.sin(angle)), "day");
		var deer = new Animal(helper, Species.RED_DEER, MIDDLE, "morning");
		deer.outlasts();
		deer.mob.drives(0, 1, false);
		Vec3[] hit = {null};
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(deer.hits > 0, "not hit: " + lion.trace + deer.trace))
				.thenExecute(() -> {
					helper.assertTrue(lion.said("close enough to strike"), "no pounce: " + lion.trace);
					hit[0] = deer.mob.position();
				})
				.thenExecuteFor(4 * SECOND, () -> helper.assertTrue(deer.mob.position().distanceTo(hit[0]) < 2,
						"ran off: " + lion.trace + deer.trace))
				.thenSucceed();
	}

	/** Leapt at as it grazes, turned away, it flees until the lynx gives up, and grazes or wanders again. */
	@GameTest(structure = PAD, maxTicks = 9600, padding = 40)
	public void aSaigaEscapesALynxAndGoesBackToItsRoutine(GameTestHelper helper) {
		grass(helper);
		var lynx = new Animal(helper, Species.EURASIAN_LYNX, HUNTER, "day");
		var saiga = new Animal(helper, Species.SAIGA_ANTELOPE, PREY, "morning");
		saiga.outlasts();
		helper.onEachTick(() -> {
			if (!lynx.said("close enough to strike")) {
				saiga.stands("graze", -90);
			}
		});
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(
						lynx.said("close enough to strike") && saiga.mob.behaviour().equals("flee"),
						"no flight: " + lynx.trace + saiga.trace))
				.thenWaitUntil(() -> helper.assertTrue(lynx.said("gave up the saiga_antelope"), "still hunts: " + lynx.trace))
				.thenWaitUntil(() -> helper.assertTrue(
						saiga.mob.behaviour().equals("graze") || saiga.mob.behaviour().equals("wander"),
						"not back: " + saiga.trace))
				.thenSucceed();
	}

	private static void grass(GameTestHelper helper) {
		for (int x = 0; x < PAD_SIZE; x++) {
			for (int z = 0; z < PAD_SIZE; z++) {
				helper.setBlock(x, 1, z, Blocks.GRASS_BLOCK);
			}
		}
	}

	/** An animal on its own plan, with its trace and the blows it took. */
	private static final class Animal {
		final Grazer mob;
		final List<String> trace = new ArrayList<>();
		int hits;
		private float health;

		Animal(GameTestHelper helper, EntityType<Grazer> type, Vec3 at, String setting) {
			mob = helper.spawnWithNoFreeWill(type, at);
			CombatStats.apply(mob);
			mob.automatic(setting);
			health = mob.getHealth();
			helper.onEachTick(() -> {
				if (mob.getHealth() < health) {
					hits++;
				}
				health = mob.getHealth();
				String now = mob.behaviour() + ": " + mob.reason();
				if (trace.isEmpty() || !trace.getLast().endsWith(" " + now)) {
					trace.add(mob.tickCount + " " + now);
				}
			});
		}

		/** The pad's walls may corner it, as open ground would not: with this health the blows do not end the hunt. */
		void outlasts() {
			mob.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000);
			mob.setHealth(health = 1000);
		}

		/** Stands there in this clip, whatever its routine would do, and faces that way. */
		void stands(String clip, float yaw) {
			mob.getNavigation().stop();
			mob.setYRot(yaw);
			mob.setYBodyRot(yaw);
			mob.setYHeadRot(yaw);
			if (mob.action() == null) {
				mob.start(clip);
			}
		}

		boolean said(String what) {
			return trace.stream().anyMatch(t -> t.contains(what));
		}

		boolean eating() {
			return mob.behaviour().equals("eat_kill") && mob.action() != null && mob.phase() == MobAnimation.Phase.HOLD;
		}
	}
}
