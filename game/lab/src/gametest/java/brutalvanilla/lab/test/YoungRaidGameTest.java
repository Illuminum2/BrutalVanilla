package brutalvanilla.lab.test;

import brutalvanilla.kit.AnimatedMob;
import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.LabAnimal;
import brutalvanilla.lab.LabMod;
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
 * Wolves on their own plan hunt a young one beside its grown ones, which run theirs: those that can defend go for the
 * hunters at once and keep on after the kill; one that only flees does not.
 */
public final class YoungRaidGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int PAD_SIZE = 25;
	private static final int SECOND = 20;
	private static final Vec3 MIDDLE = new Vec3(12.5, 2, 12.5);
	/** From the hunt's start to the first blow at a wolf: its run at the calf takes about two of them. */
	private static final int SOON = 5 * SECOND;

	@GameTest(structure = PAD, maxTicks = 1200, padding = 48)
	public void bisonGoForWolvesAtACalfFromTheEast(GameTestHelper helper) {
		struckSoon(helper, new Scene(helper, LabMod.BISON, 0, 2, 12));
	}

	@GameTest(structure = PAD, maxTicks = 1200, padding = 48)
	public void bisonGoForWolvesAtACalfFromTheSouthWest(GameTestHelper helper) {
		struckSoon(helper, new Scene(helper, LabMod.BISON, 135, 2, 12));
	}

	@GameTest(structure = PAD, maxTicks = 1200, padding = 48)
	public void aMooseGoesForWolvesAtHerCalf(GameTestHelper helper) {
		struckSoon(helper, new Scene(helper, Species.MOOSE, 250, 0, 12));
	}

	@GameTest(structure = PAD, maxTicks = 1200, padding = 48)
	public void muskOxenGoForWolvesAtACalf(GameTestHelper helper) {
		struckSoon(helper, new Scene(helper, Species.MUSK_OX, 60, 2, 12));
	}

	/** It stands to kick, so a wolf at a full run often gets past: it kicks soon, and one of its kicks lands in the end. */
	@GameTest(structure = PAD, maxTicks = 1200, padding = 48)
	public void anOstrichGoesForWolvesAtItsChickThoughThatRuns(GameTestHelper helper) {
		Scene scene = new Scene(helper, Species.COMMON_OSTRICH, 300, 0, 12);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(scene.hunted > 0 && scene.mother.action() != null
						&& scene.mother.action().name().equals("attack"), "no kick" + scene.trace))
				.thenExecute(() -> helper.assertTrue(helper.getTick() - scene.hunted <= SOON,
						"kicked " + (helper.getTick() - scene.hunted) + " ticks after the hunt began" + scene.trace))
				.thenWaitUntil(() -> helper.assertTrue(scene.blows > 0, "no wolf struck" + scene.trace))
				.thenSucceed();
	}

	/** The first bite kills: she goes on until the wolves are off its body, or she falls. */
	@GameTest(structure = PAD, maxTicks = 1200, padding = 48)
	public void aMooseGoesOnAgainstWolvesAtHerDeadCalf(GameTestHelper helper) {
		Scene scene = new Scene(helper, Species.MOOSE, 20, 0, 1);
		int[] before = {0};
		long[] died = {0};
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(!scene.calf.isAlive(), "not killed" + scene.trace))
				.thenExecute(() -> {
					before[0] = scene.blows;
					died[0] = helper.getTick();
				})
				.thenWaitUntil(() -> helper.assertTrue(scene.blows >= before[0] + 2 || !scene.mother.isAlive()
						|| scene.blows > before[0] && scene.wolves.stream().noneMatch(w -> w.isAlive() && w.distanceTo(scene.calf) < 8),
						"leaves them to it" + scene.trace))
				.thenExecute(() -> helper.assertTrue(helper.getTick() - died[0] < 12 * SECOND, "late" + scene.trace))
				.thenSucceed();
	}

	/** Cattle only flee: the cow runs with her calf and charges nobody. */
	@GameTest(structure = PAD, maxTicks = 600, padding = 48)
	public void aCowStillRuns(GameTestHelper helper) {
		Scene scene = new Scene(helper, Species.CATTLE, 90, 0, 40);
		helper.onEachTick(() -> helper.assertTrue(scene.blows == 0, "struck" + scene.trace));
		helper.succeedWhen(() -> helper.assertTrue(scene.hunted > 0 && scene.mother.behaviour().equals("flee"),
				"did not run" + scene.trace));
	}

	private static void struckSoon(GameTestHelper helper, Scene scene) {
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(scene.blows > 0, "no wolf struck" + scene.trace))
				.thenExecute(() -> helper.assertTrue(helper.getTick() - scene.hunted <= SOON,
						"struck " + (helper.getTick() - scene.hunted) + " ticks after the hunt began" + scene.trace))
				.thenSucceed();
	}

	/** A mother with her young one two blocks off, others beside her, and three hungry wolves on one side. */
	private static final class Scene {
		final LabAnimal mother;
		final LabAnimal calf;
		final List<Grazer> wolves = new ArrayList<>();
		final List<String> trace = new ArrayList<>();
		/** When a wolf first ran at the young one. */
		long hunted;
		int blows;
		private String did = "";
		private final float[] health = new float[3];

		Scene(GameTestHelper helper, EntityType<? extends LabAnimal> type, double degrees, int others, float calfHealth) {
			for (int x = 0; x < PAD_SIZE; x++) {
				for (int z = 0; z < PAD_SIZE; z++) {
					helper.setBlock(x, 1, z, Blocks.STONE);
				}
			}
			mother = spawn(helper, type, MIDDLE);
			mother.setForm("female");
			calf = spawn(helper, type, at(degrees, 3, 0));
			calf.setForm(AnimatedMob.YOUNG);
			calf.setBornTo(mother);
			health(calf, calfHealth);
			for (int i = 0; i < others; i++) {
				spawn(helper, type, at(degrees + 180, 1, i == 0 ? 4 : -4)).automatic("morning");
			}
			mother.automatic("morning");
			calf.automatic("morning");
			for (int i = 0; i < health.length; i++) {
				Grazer wolf = helper.spawnWithNoFreeWill(Species.GREY_WOLF, at(degrees, 10.5, 2.5 * (i - 1)));
				CombatStats.apply(wolf);
				wolf.automatic("day");
				health[i] = wolf.getHealth();
				wolves.add(wolf);
			}
			helper.onEachTick(() -> watch(helper));
		}

		private void watch(GameTestHelper helper) {
			if (hunted == 0 && wolves.stream().anyMatch(w -> w.getTarget() == calf)) {
				hunted = helper.getTick();
			}
			for (int i = 0; i < health.length; i++) {
				Grazer wolf = wolves.get(i);
				if (wolf.getHealth() < health[i] && wolf.getLastHurtByMob() instanceof LabAnimal by
						&& by.getType() == mother.getType() && !by.isYoung()) {
					blows++;
				}
				health[i] = wolf.getHealth();
			}
			String now = mother.behaviour() + ": " + mother.reason() + (calf.isAlive() ? "" : ", calf dead")
					+ (mother.isAlive() ? "" : ", mother dead");
			if (!now.equals(did)) {
				trace.add("\n" + helper.getTick() + " " + now);
				did = now;
			}
		}

		private static void health(LabAnimal mob, float health) {
			mob.getAttribute(Attributes.MAX_HEALTH).setBaseValue(health);
			mob.setHealth(health);
		}

		private static LabAnimal spawn(GameTestHelper helper, EntityType<? extends LabAnimal> type, Vec3 at) {
			return helper.spawnWithNoFreeWill(type, at);
		}

		private static Vec3 at(double degrees, double out, double aside) {
			return MIDDLE.add(new Vec3(out, 0, aside).yRot((float) -Math.toRadians(degrees)));
		}
	}
}
