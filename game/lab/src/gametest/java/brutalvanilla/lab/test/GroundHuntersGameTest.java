package brutalvanilla.lab.test;

import brutalvanilla.kit.MobAnimation;
import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.Species;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * Whole hunts of ground hunters on live prey (#385, #450), from hunger through the kill to the meal, and one that gives
 * up. Hunter and prey each live by their own compiled plan; nobody is held still or weakened. The barriers round the
 * pad keep them on ticking ground.
 */
public final class GroundHuntersGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int PAD_SIZE = 25, SECOND = 20;
	private static final Vec3 HUNTER = new Vec3(4.5, 2.0, 12.5);

	private record Stats(double health, double damage) {}

	/** PROVISIONAL test stand-ins at vanilla's scale, not balance: the lab gives every species 40 health and 6 attack. */
	private static final Map<EntityType<Grazer>, Stats> STATS = Map.of(
			Species.SPOTTED_HYENA, new Stats(22, 6),
			Species.GOBLIN, new Stats(14, 4),
			Species.WILD_BOAR, new Stats(24, 5),
			Species.POLAR_BEAR, new Stats(40, 10),
			Species.OCELOT, new Stats(12, 4),
			Species.DOMESTIC_SHEEP, new Stats(10, 2),
			Species.ALPINE_MARMOT, new Stats(5, 1),
			Species.COMMON_FROG, new Stats(2, 1),
			Species.EUROPEAN_RABBIT, new Stats(3, 1));

	/** A sheep takes two bites. */
	@GameTest(structure = PAD, maxTicks = 2400, padding = 40)
	public void threeHyenasRunDownASheep(GameTestHelper helper) {
		new Hunt(helper, Species.SPOTTED_HYENA, 3, Species.DOMESTIC_SHEEP, 9, "evening", 0).killsAndEats(2);
	}

	/** Its plan hunts only with others of its kind near. A marmot takes two hits. */
	@GameTest(structure = PAD, maxTicks = 2400, padding = 40)
	public void threeGoblinsCatchAMarmot(GameTestHelper helper) {
		new Hunt(helper, Species.GOBLIN, 3, Species.ALPINE_MARMOT, 9, "day", 0).killsAndEats(2);
	}

	@GameTest(structure = PAD, maxTicks = 2400, padding = 40)
	public void aWildBoarSnapsUpAFrog(GameTestHelper helper) {
		new Hunt(helper, Species.WILD_BOAR, 1, Species.COMMON_FROG, 6, "evening", 0).killsAndEats(1);
	}

	/** It creeps up while the sheep grazes. Its strike has no leap, so it has to dash, and the sheep runs from that. */
	@GameTest(structure = PAD, maxTicks = 2400, padding = 40)
	public void aPolarBearStalksAGrazingSheep(GameTestHelper helper) {
		var hunt = new Hunt(helper, Species.POLAR_BEAR, 1, Species.DOMESTIC_SHEEP, 7, "day", 0.8);
		hunt.start()
				.thenWaitUntil(() -> helper.assertTrue(hunt.said("polar_bear hunt: close enough to strike"),
						"no strike: " + hunt.trace))
				.thenExecute(() -> helper.assertFalse(hunt.said("domestic_sheep flee"), "seen coming: " + hunt.trace))
				.thenWaitUntil(() -> helper.assertTrue(hunt.said("domestic_sheep flee: getting away from polar_bear"),
						"does not run: " + hunt.trace))
				.thenSucceed();
	}

	/** Seen by a rabbit that is awake, it gives up unhurt prey, and leaves it alone while that is still near. */
	@GameTest(structure = PAD, maxTicks = 2400, padding = 40)
	public void anOcelotGivesUpARabbitThatSeesIt(GameTestHelper helper) {
		var hunt = new Hunt(helper, Species.OCELOT, 1, Species.EUROPEAN_RABBIT, 9, "evening", 0);
		hunt.start()
				.thenWaitUntil(() -> helper.assertTrue(hunt.said("spotted by the european_rabbit: gave up"),
						"did not give up: " + hunt.trace))
				.thenExecuteFor(20 * SECOND, () -> helper.assertTrue(hunt.prey.isAlive() && hunt.hits == 0
						&& hunt.hunters.stream().noneMatch(h -> h.behaviour().equals("hunt")), "hunts on: " + hunt.trace))
				.thenSucceed();
	}

	private static final class Hunt {
		final GameTestHelper helper;
		final EntityType<Grazer> kind;
		final int count;
		final String setting;
		final Grazer prey;
		final boolean feeds;
		final List<Grazer> hunters = new ArrayList<>();
		final List<String> trace = new ArrayList<>();
		int hits;
		private float health;

		/** The prey {@code away} blocks off, this hungry: with any hunger, the hunt begins once it feeds. */
		Hunt(GameTestHelper helper, EntityType<Grazer> kind, int count, EntityType<Grazer> prey, double away,
				String setting, double hunger) {
			for (int x = 0; x < PAD_SIZE; x++) {
				for (int z = 0; z < PAD_SIZE; z++) {
					helper.setBlock(x, 1, z, Blocks.GRASS_BLOCK);
				}
			}
			this.helper = helper;
			this.kind = kind;
			this.count = count;
			this.setting = setting;
			this.prey = spawn(prey, HUNTER.add(away, 0, 0), hunger);
			feeds = hunger > 0;
			health = this.prey.getHealth();
			helper.onEachTick(() -> {
				hits += this.prey.getHealth() < health ? 1 : 0;
				health = this.prey.getHealth();
				note(this.prey);
				hunters.forEach(this::note);
			});
		}

		/** Its hunters come, hungry. */
		GameTestSequence start() {
			return helper.startSequence()
					.thenWaitUntil(() -> helper.assertTrue(!feeds || prey.action() != null, "does not feed: " + trace))
					.thenExecute(() -> IntStream.range(0, count).forEach(i ->
							hunters.add(spawn(kind, HUNTER.add(0, 0, 2 * (i - count / 2)), 0.9))));
		}

		/** The prey dies by at least so many of their hits, and one of them eats its fill of it. */
		void killsAndEats(int blows) {
			start()
					.thenWaitUntil(() -> helper.assertTrue(!prey.isAlive(), "not killed: " + trace))
					.thenExecute(() -> helper.assertTrue(hits >= blows && hunters.contains(prey.getLastHurtByMob()),
							"killed by something else, or by " + hits + " hits: " + trace))
					.thenWaitUntil(() -> helper.assertTrue(hunters.stream().anyMatch(h -> h.behaviour().equals("eat_kill")
							&& h.action() != null && h.phase() == MobAnimation.Phase.HOLD), "not eating: " + trace))
					.thenWaitUntil(() -> helper.assertTrue(hunters.stream().anyMatch(h -> h.needs().hunger() < 0.05),
							"not fed: " + trace))
					.thenSucceed();
		}

		boolean said(String what) {
			return trace.stream().anyMatch(t -> t.contains(what));
		}

		private Grazer spawn(EntityType<Grazer> type, Vec3 at, double hunger) {
			Grazer mob = helper.spawnWithNoFreeWill(type, at);
			Stats stats = STATS.get(type);
			mob.getAttribute(Attributes.MAX_HEALTH).setBaseValue(stats.health());
			mob.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(stats.damage());
			mob.setHealth(mob.getMaxHealth());
			mob.automatic(setting);
			mob.drives(hunger, 0, false);
			return mob;
		}

		private void note(Grazer mob) {
			String now = mob.name() + " " + mob.behaviour() + ": " + mob.reason().replaceAll("[0-9.]+", "#");
			if (!said(now)) {
				trace.add(mob.tickCount + " " + now);
			}
		}
	}
}
