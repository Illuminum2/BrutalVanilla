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
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * Hurt wolves on their own plan hunt a bison calf beside grown ones: the first blow that leaves one a third of its health
 * or less ends its hunting. It runs from them and leaves prey and kill alone.
 */
public final class WoundedHunterGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int PAD_SIZE = 25;
	private static final int SECOND = 20;
	private static final Vec3 MIDDLE = new Vec3(12.5, 2, 12.5);
	/** The herd stands this far off the middle, opposite the wolves: they need the room to run, as the pad ends in a drop. */
	private static final double BACK = 7;
	/** Its health as a share of the whole: one blow of {@link #BLOW} leaves less than a third. */
	private static final float HURT = 0.35F;
	/** One that gives up outlives two more blows, one that fights on many. */
	private static final float WOLF = 20, STRONG_WOLF = 80;
	private static final float BLOW = 2;
	private static final int GONE_AFTER = 8 * SECOND, WATCHED = 25 * SECOND;
	private static final double GONE = 10;

	@GameTest(structure = PAD, maxTicks = 1600, padding = 48)
	public void wolvesFromTheEastGiveUp(GameTestHelper helper) {
		givesUp(helper, new Scene(helper, 0, 12, WOLF));
	}

	@GameTest(structure = PAD, maxTicks = 1600, padding = 48)
	public void wolvesFromTheSouthWestGiveUp(GameTestHelper helper) {
		givesUp(helper, new Scene(helper, 135, 12, WOLF));
	}

	/** The first bite kills the calf: the wolves are at their meal as its herd comes for them. */
	@GameTest(structure = PAD, maxTicks = 1600, padding = 48)
	public void wolvesLeaveTheirKill(GameTestHelper helper) {
		givesUp(helper, new Scene(helper, 250, 1, WOLF));
	}

	/** With no way out it goes on fighting. */
	@GameTest(structure = PAD, maxTicks = 1600, padding = 48)
	public void aCorneredWolfFights(GameTestHelper helper) {
		Scene scene = new Scene(helper, 60, 12, STRONG_WOLF);
		scene.pen(helper);
		fights(helper, scene);
	}

	@GameTest(structure = PAD, maxTicks = 1600, padding = 48)
	public void aWolfWithItsYoungFights(GameTestHelper helper) {
		Scene scene = new Scene(helper, 20, 12, STRONG_WOLF);
		scene.wolves.forEach(wolf -> {
			Grazer pup = helper.spawnWithNoFreeWill(Species.GREY_WOLF, helper.relativeVec(wolf.position()).add(0, 0, 1));
			pup.setForm(AnimatedMob.YOUNG);
			pup.setBornTo(wolf);
			pup.automatic("day");
		});
		fights(helper, scene);
	}

	private static void givesUp(GameTestHelper helper, Scene scene) {
		helper.onEachTick(() -> {
			Grazer wolf = scene.beaten;
			long since = helper.getTick() - scene.at;
			if (wolf == null || since < GONE_AFTER) {
				return;
			}
			helper.assertTrue(wolf.isAlive(), "stayed until it was killed" + scene.trace);
			helper.assertFalse(List.of("hunt", "eat_kill", "defend").contains(wolf.behaviour()), "goes on" + scene.trace);
			helper.assertTrue(scene.nearest(wolf) > GONE,
					"still at " + scene.nearest(wolf) + scene.trace);
		});
		helper.succeedWhen(() -> helper.assertTrue(scene.beaten != null && helper.getTick() - scene.at >= WATCHED,
				"no wolf was hurt, or too short" + scene.trace));
	}

	private static void fights(GameTestHelper helper, Scene scene) {
		helper.succeedWhen(() -> helper.assertTrue(scene.beaten != null && helper.getTick() - scene.at > SECOND
				&& scene.beaten.behaviour().equals("defend"), "does not fight" + scene.trace));
	}

	/** Three grown bison, a calf two blocks off, and three hungry, hurt wolves on that side. */
	private static final class Scene {
		final List<LabAnimal> herd = new ArrayList<>();
		final List<Grazer> wolves = new ArrayList<>();
		final List<String> trace = new ArrayList<>();
		/** The first wolf that a blow left badly hurt, and when. */
		Grazer beaten;
		long at;
		private String did = "";

		Scene(GameTestHelper helper, double degrees, float calfHealth, float wolfHealth) {
			for (int x = 0; x < PAD_SIZE; x++) {
				for (int z = 0; z < PAD_SIZE; z++) {
					helper.setBlock(x, 1, z, Blocks.STONE);
				}
			}
			for (int i = -1; i <= 1; i++) {
				LabAnimal cow = helper.spawnWithNoFreeWill(LabMod.BISON, at(degrees, i == 0 ? 0 : -1, 4 * i));
				cow.setForm("female");
				cow.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(BLOW);
				herd.add(cow);
			}
			LabAnimal calf = helper.spawnWithNoFreeWill(LabMod.BISON, at(degrees, 3, 0));
			calf.setForm(AnimatedMob.YOUNG);
			calf.setBornTo(herd.get(1));
			calf.getAttribute(Attributes.MAX_HEALTH).setBaseValue(calfHealth);
			calf.setHealth(calfHealth);
			calf.automatic("morning");
			herd.forEach(cow -> cow.automatic("morning"));
			for (int i = -1; i <= 1; i++) {
				Grazer wolf = helper.spawnWithNoFreeWill(Species.GREY_WOLF, at(degrees, 9.5, 2.5 * i));
				CombatStats.apply(wolf);
				wolf.getAttribute(Attributes.MAX_HEALTH).setBaseValue(wolfHealth);
				wolf.setHealth(HURT * wolfHealth);
				wolf.automatic("day");
				wolves.add(wolf);
			}
			helper.onEachTick(() -> watch(helper));
		}

		/** Walls round the pad, too high to leave. */
		void pen(GameTestHelper helper) {
			for (int i = 0; i < PAD_SIZE; i++) {
				for (int y = 2; y < 6; y++) {
					for (int[] wall : new int[][] {{i, 0}, {i, PAD_SIZE - 1}, {0, i}, {PAD_SIZE - 1, i}}) {
						helper.setBlock(wall[0], y, wall[1], Blocks.STONE);
					}
				}
			}
		}

		double nearest(Grazer wolf) {
			return herd.stream().filter(LabAnimal::isAlive).mapToDouble(wolf::distanceTo).min().orElse(99);
		}

		private void watch(GameTestHelper helper) {
			if (beaten == null) {
				beaten = wolves.stream().filter(w -> w.isAlive() && w.getHealth() <= w.getMaxHealth() / 3).findFirst().orElse(null);
				at = helper.getTick();
				return;
			}
			String now = beaten.behaviour() + ": " + beaten.reason() + ", health " + beaten.getHealth();
			if (!now.equals(did)) {
				trace.add("\n" + (helper.getTick() - at) + " " + now + String.format(", %.1f off", nearest(beaten)));
				did = now;
			}
		}

		private static Vec3 at(double degrees, double out, double aside) {
			return MIDDLE.add(new Vec3(out - BACK, 0, aside).yRot((float) -Math.toRadians(degrees)));
		}
	}
}
