package brutalvanilla.lab.test;

import brutalvanilla.kit.AnimatedMob;
import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.Species;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * Whole hunts of the swimmers with real prey (#385, #450): both run their own compiled plan, nobody is held still, and
 * both have provisional {@link #STATS}. A pool 8 blocks deep fills the pad but for its rim, on which a frog can get out.
 */
public final class RealisticWaterHuntGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int PAD_SIZE = 25, TOP = 8;
	private static final int SECOND = 20;
	private static final Vec3 HUNTER = new Vec3(5.5, 7.0, 12.5);

	private record Stats(double health, double damage) {}

	/**
	 * PROVISIONAL test stand-ins, not balance, as the lab gives every species 40 health and 6 attack: a seal takes three
	 * bites of an orca or a shark, a platypus or a frog one or two of its hunter.
	 */
	private static final Map<EntityType<Grazer>, Stats> STATS = Map.of(
			Species.ORCA, new Stats(60, 14),
			Species.GREAT_WHITE_SHARK, new Stats(50, 14),
			Species.GREY_SEAL, new Stats(30, 6),
			Species.EURASIAN_OTTER, new Stats(12, 3),
			Species.PLATYPUS, new Stats(8, 2),
			Species.NORTHERN_PIKE, new Stats(8, 4),
			Species.COMMON_FROG, new Stats(4, 1));
	/** A young pike, one strike; a platypus that several strikes do not kill. */
	private static final Stats FRY = new Stats(2, 1), TOUGH = new Stats(40, 2);

	@GameTest(structure = PAD, maxTicks = 4800, padding = 40)
	public void anOrcaHuntsASealAndEatsIt(GameTestHelper helper) {
		huntsAndEats(helper, Species.ORCA, Species.GREY_SEAL, 3);
	}

	@GameTest(structure = PAD, maxTicks = 4800, padding = 40)
	public void aGreatWhiteSharkHuntsASealAndEatsIt(GameTestHelper helper) {
		huntsAndEats(helper, Species.GREAT_WHITE_SHARK, Species.GREY_SEAL, 3);
	}

	@GameTest(structure = PAD, maxTicks = 7200, padding = 40)
	public void aGreySealHuntsAPlatypusAndEatsIt(GameTestHelper helper) {
		huntsAndEats(helper, Species.GREY_SEAL, Species.PLATYPUS, 2);
	}

	@GameTest(structure = PAD, maxTicks = 4800, padding = 40)
	public void anOtterHuntsAFrogAndEatsIt(GameTestHelper helper) {
		huntsAndEats(helper, Species.EURASIAN_OTTER, Species.COMMON_FROG, 2);
	}

	/** A pike takes smaller pike: it glides up, lurks, strikes and is fed at once, as it swallows its catch whole. */
	@GameTest(structure = PAD, maxTicks = 4800, padding = 40)
	public void aPikeSwallowsAYoungPike(GameTestHelper helper) {
		pool(helper);
		var pike = new Animal(helper, Species.NORTHERN_PIKE, HUNTER, "day", AnimatedMob.MAIN, STATS.get(Species.NORTHERN_PIKE));
		var fry = new Animal(helper, Species.NORTHERN_PIKE, HUNTER.add(6, 0, 0), "morning", AnimatedMob.YOUNG, FRY);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(!fry.mob.isAlive(), "not killed: " + pike.trace + fry.trace))
				.thenExecute(() -> {
					helper.assertTrue(fry.mob.getLastHurtByMob() == pike.mob, "killed by something else");
					helper.assertTrue(pike.said("lurks") && pike.said("strikes"), "no ambush: " + pike.trace);
				})
				.thenWaitUntil(() -> helper.assertTrue(pike.mob.needs().hunger() < 0.05, "not fed: " + pike.trace))
				.thenSucceed();
	}

	/** It strikes at a platypus only while that is in reach, does not go after it, and leaves it for 30 s. */
	@GameTest(structure = PAD, maxTicks = 4800, padding = 40)
	public void aPikeGivesUpAPlatypusThatGetsAway(GameTestHelper helper) {
		pool(helper);
		var pike = new Animal(helper, Species.NORTHERN_PIKE, HUNTER, "day", AnimatedMob.MAIN,
				STATS.get(Species.NORTHERN_PIKE));
		var platypus = new Animal(helper, Species.PLATYPUS, HUNTER.add(6, 0, 0), "morning", AnimatedMob.MAIN, TOUGH);
		int[] hits = {0};
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(pike.said("strikes") && !pike.mob.behaviour().equals("hunt"),
						"still hunts: " + pike.trace + platypus.trace))
				.thenExecute(() -> hits[0] = platypus.hits)
				.thenExecuteFor(20 * SECOND, () -> {
					helper.assertTrue(platypus.mob.isAlive() && platypus.hits == hits[0], "goes on: " + pike.trace + platypus.trace);
					helper.assertFalse(pike.mob.behaviour().equals("hunt"), "hunts again: " + pike.trace);
				})
				.thenSucceed();
	}

	/** From hunger through {@code hits} bites to a full stomach, however often the prey gets away first. */
	private static void huntsAndEats(GameTestHelper helper, EntityType<Grazer> hunts, EntityType<Grazer> hunted, int hits) {
		pool(helper);
		var hunter = new Animal(helper, hunts, HUNTER, "day", AnimatedMob.MAIN, STATS.get(hunts));
		var prey = new Animal(helper, hunted, HUNTER.add(8, -2, 0), "morning", AnimatedMob.MAIN, STATS.get(hunted));
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(!prey.mob.isAlive(), "not killed: " + hunter.trace + prey.trace))
				.thenExecute(() -> {
					helper.assertTrue(prey.mob.getLastHurtByMob() == hunter.mob, "killed by something else");
					helper.assertTrue(prey.hits == hits, "hits: " + prey.hits);
				})
				.thenWaitUntil(() -> helper.assertTrue(hunter.said("eat_kill: ") && hunter.mob.needs().hunger() < 0.05,
						"not fed: " + hunter.trace))
				.thenExecute(() -> helper.assertTrue(hunter.hits == 0, "was hurt: " + hunter.trace))
				.thenSucceed();
	}

	private static void pool(GameTestHelper helper) {
		for (int x = 0; x < PAD_SIZE; x++) {
			for (int z = 0; z < PAD_SIZE; z++) {
				boolean water = x > 0 && x < PAD_SIZE - 1 && z > 0 && z < PAD_SIZE - 1;
				for (int y = 0; y <= TOP; y++) {
					helper.setBlock(x, y, z, water && y > 0 ? Blocks.WATER : Blocks.STONE);
				}
			}
		}
	}

	/** An animal on its own plan, with its trace and the bites it took. */
	private static final class Animal {
		final Grazer mob;
		final List<String> trace = new ArrayList<>();
		int hits;
		private float health;

		Animal(GameTestHelper helper, EntityType<Grazer> type, Vec3 at, String setting, String form, Stats stats) {
			mob = helper.spawnWithNoFreeWill(type, at);
			mob.setForm(form);
			mob.getAttribute(Attributes.MAX_HEALTH).setBaseValue(stats.health());
			mob.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(stats.damage());
			mob.setHealth(mob.getMaxHealth());
			mob.automatic(setting);
			health = mob.getHealth();
			helper.onEachTick(() -> {
				hits += mob.getHealth() < health ? 1 : 0;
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
	}
}
