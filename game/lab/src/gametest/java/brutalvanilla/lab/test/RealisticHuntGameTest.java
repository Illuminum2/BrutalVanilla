package brutalvanilla.lab.test;

import brutalvanilla.kit.MobAnimation;
import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.Species;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * Whole hunts with real prey (#450): hunter and prey both run their own compiled plan, nobody is held still, and both
 * have the provisional {@link CombatStats}. The barriers around the pad keep them on ticking ground.
 *
 * <p>Prey senses a stalking lion or lynx from near, and the stalk then ends as spotted. It does not sense the lab's
 * wolves or crocodile as a threat before they hit.
 */
public final class RealisticHuntGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int PAD_SIZE = 25;
	private static final int SECOND = 20;
	private static final Vec3 HUNTER = new Vec3(5.5, 2.0, 12.5);
	private static final Vec3 PREY = new Vec3(16.5, 2.0, 12.5);

	/** Stalk, pounce, run in, one blow of the lion's on a sheep's health, then the meal. */
	@GameTest(structure = PAD, maxTicks = 3600, padding = 40)
	public void aLionStalksAndKillsASheepAndEatsIt(GameTestHelper helper) {
		grass(helper);
		var lion = new Animal(helper, Species.LION, HUNTER, "day");
		var sheep = new Animal(helper, Species.DOMESTIC_SHEEP, PREY, "morning");
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(!sheep.mob.isAlive(), "not killed: " + lion.trace + sheep.trace))
				.thenExecute(() -> {
					helper.assertTrue(sheep.mob.getLastHurtByMob() == lion.mob, "killed by something else");
					helper.assertTrue(sheep.hits == 1, "hits: " + sheep.hits);
					helper.assertTrue(lion.said("close enough to strike") && lion.said("prey in reach"),
							"no pounce: " + lion.trace);
				})
				.thenWaitUntil(() -> helper.assertTrue(lion.eating(), "not eating: " + lion.trace))
				.thenWaitUntil(() -> helper.assertTrue(lion.mob.needs().hunger() < 0.05, "not fed: " + lion.trace))
				.thenSucceed();
	}

	/** A deer outlasts one wolf's blow: the pack takes several, and more than one wolf eats. */
	@GameTest(structure = PAD, maxTicks = 3600, padding = 40)
	public void aWolfPackKillsARedDeerAndSharesIt(GameTestHelper helper) {
		grass(helper);
		List<Animal> wolves = new ArrayList<>();
		for (int i = -1; i <= 1; i++) {
			wolves.add(new Animal(helper, Species.GREY_WOLF, HUNTER.add(0, 0, 3 * i), "day"));
		}
		var deer = new Animal(helper, Species.RED_DEER, PREY, "morning");
		boolean[] ate = new boolean[wolves.size()];
		helper.onEachTick(() -> {
			for (int i = 0; i < ate.length; i++) {
				ate[i] |= wolves.get(i).eating();
			}
		});
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(!deer.mob.isAlive(), "not killed: " + deer.trace))
				.thenExecute(() -> {
					helper.assertTrue(wolves.stream().anyMatch(w -> w.mob == deer.mob.getLastHurtByMob()),
							"killed by something else");
					helper.assertTrue(deer.hits >= 4, "hits: " + deer.hits);
				})
				.thenWaitUntil(() -> helper.assertTrue(count(ate) >= 2 && wolves.stream()
						.filter(w -> w.mob.needs().hunger() < 0.05).count() >= 2,
						"not two fed: " + wolves.stream().map(w -> w.trace).toList()))
				.thenSucceed();
	}

	/**
	 * The crocodile's plan unchanged: its ambush of 3 to 8 s is just long enough for the three bites a zebra takes. The
	 * zebra stands on the shelf between the pool and the wall, where it has no way to run.
	 */
	@GameTest(structure = PAD, maxTicks = 3600, padding = 32)
	public void aCrocodileAmbushesAZebraAndEatsIt(GameTestHelper helper) {
		CrocodileGameTest.pool(helper);
		var crocodile = new Animal(helper, Species.CROCODILE, new Vec3(11.5, 5.0, 12.5), "day");
		var zebra = new Animal(helper, Species.PLAINS_ZEBRA, new Vec3(19.5, 5.5, 12.5), "morning");
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(!zebra.mob.isAlive(),
						"not killed: " + crocodile.trace + zebra.trace))
				.thenExecute(() -> {
					helper.assertTrue(zebra.mob.getLastHurtByMob() == crocodile.mob, "killed by something else");
					helper.assertTrue(zebra.hits == 3, "hits: " + zebra.hits);
				})
				.thenWaitUntil(() -> helper.assertTrue(crocodile.said("death_roll:"), "no roll: " + crocodile.trace))
				.thenWaitUntil(() -> helper.assertTrue(crocodile.eating(), "not eating: " + crocodile.trace))
				.thenWaitUntil(() -> helper.assertTrue(crocodile.mob.needs().hunger() < 0.05,
						"not fed: " + crocodile.trace))
				.thenSucceed();
	}

	/** A zebra is faster than a lion: hit once it runs, and the lion gives up at its chase's length. */
	@GameTest(structure = PAD, maxTicks = 2400, padding = 40)
	public void aLionGivesUpAZebraThatOutrunsIt(GameTestHelper helper) {
		grass(helper);
		var lion = new Animal(helper, Species.LION, HUNTER, "day");
		var zebra = new Animal(helper, Species.PLAINS_ZEBRA, PREY, "morning");
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(lion.said("chased 30.0 blocks: gave up the plains_zebra"),
						"did not give up: " + lion.trace + zebra.trace))
				.thenExecute(() -> helper.assertTrue(zebra.mob.isAlive() && zebra.hits > 0, "hits: " + zebra.hits))
				// Under the 30 s it leaves that animal alone, though it is as hungry as before and near.
				.thenExecuteFor(20 * SECOND, () -> helper.assertTrue(
						zebra.mob.isAlive() && !lion.mob.behaviour().equals("hunt"), "hunts again: " + lion.trace))
				.thenSucceed();
	}

	/** Hit, it flees, gets away with its life, and grazes or wanders again. */
	@GameTest(structure = PAD, maxTicks = 2400, padding = 40)
	public void aHitSaigaEscapesALynxAndGoesBackToItsRoutine(GameTestHelper helper) {
		grass(helper);
		var lynx = new Animal(helper, Species.EURASIAN_LYNX, HUNTER, "day");
		var saiga = new Animal(helper, Species.SAIGA_ANTELOPE, PREY, "morning");
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(saiga.hits > 0 && saiga.mob.behaviour().equals("flee"),
						"no flight: " + lynx.trace + saiga.trace))
				.thenWaitUntil(() -> helper.assertTrue(lynx.said("gave up the saiga_antelope"), "still hunts: " + lynx.trace))
				.thenWaitUntil(() -> helper.assertTrue(saiga.mob.isAlive()
						&& (saiga.mob.behaviour().equals("graze") || saiga.mob.behaviour().equals("wander")),
						"not back: " + saiga.trace))
				.thenSucceed();
	}

	private static int count(boolean[] flags) {
		int n = 0;
		for (boolean flag : flags) {
			n += flag ? 1 : 0;
		}
		return n;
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

		boolean said(String what) {
			return trace.stream().anyMatch(t -> t.contains(what));
		}

		boolean eating() {
			return mob.behaviour().equals("eat_kill") && mob.action() != null && mob.phase() == MobAnimation.Phase.HOLD;
		}
	}
}
