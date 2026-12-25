package brutalvanilla.lab.test;

import brutalvanilla.kit.AnimatedMob;
import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.LabAnimal;
import brutalvanilla.lab.LabMod;
import brutalvanilla.lab.Species;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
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
	/** The herd stands this far off the middle, opposite the wolves: they need the room to run, as walls close the pad. */
	private static final double BACK = 7;
	/** Its health as a share of the whole: one blow of {@link #BLOW} leaves less than a third. */
	private static final float HURT = 0.35F;
	/** One that gives up outlives six more blows, one that fights on more. */
	private static final float WOLF = 40, STRONG_WOLF = 80;
	private static final float BLOW = 2;
	private static final int GONE_AFTER = 8 * SECOND, WATCHED = 25 * SECOND;
	private static final double GONE = 8;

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

	/** Shut in with a bison during its flight, it turns and fights. */
	@GameTest(structure = PAD, maxTicks = 1600, padding = 48)
	public void aCorneredWolfFights(GameTestHelper helper) {
		Scene scene = new Scene(helper, 0, 12, STRONG_WOLF);
		helper.onEachTick(() -> {
			if (!scene.shut && scene.beaten != null && scene.beaten.behaviour().equals("flee")) {
				scene.shutIn(helper);
			}
		});
		helper.succeedWhen(() -> helper.assertTrue(scene.shut && scene.beaten.behaviour().equals("defend"),
				"does not fight" + scene.trace));
	}

	/** A long wall behind the wolves leaves them few ways to run. */
	@GameTest(structure = PAD, maxTicks = 1600, padding = 48)
	public void aBeatenWolfByAWallDoesNotGoBackAndForth(GameTestHelper helper) {
		keepsToItsAnswer(helper, 0, PAD_SIZE - 1);
	}

	@GameTest(structure = PAD, maxTicks = 1600, padding = 48)
	public void aBeatenWolfInACornerDoesNotGoBackAndForth(GameTestHelper helper) {
		keepsToItsAnswer(helper, 7, PAD_SIZE - 1);
	}

	@GameTest(structure = PAD, maxTicks = 1600, padding = 48)
	public void aBeatenWolfBetweenWallsDoesNotGoBackAndForth(GameTestHelper helper) {
		keepsToItsAnswer(helper, 7, 17);
	}

	/** A wall behind the wolves, and one to each side that starts there: one that turned to fight does not run at once. */
	private static void keepsToItsAnswer(GameTestHelper helper, int from, int to) {
		Scene scene = new Scene(helper, 0, 12, STRONG_WOLF);
		for (int y = 2; y < 6; y++) {
			for (int z = from; z <= to; z++) {
				helper.setBlock(17, y, z, Blocks.STONE);
			}
			for (int x = 10; x < 17; x++) {
				for (int z : new int[] {from, to}) {
					helper.setBlock(x, y, z, Blocks.STONE);
				}
			}
		}
		String[] did = {""};
		long[] turned = {-1};
		helper.onEachTick(() -> {
			String now = scene.beaten == null ? "" : scene.beaten.behaviour();
			if (did[0].equals("defend") && now.equals("flee")) {
				helper.assertTrue(turned[0] < 0 || helper.getTick() - turned[0] >= 3 * SECOND,
						"ran again after only " + (helper.getTick() - turned[0]) + " ticks" + scene.trace);
				turned[0] = helper.getTick();
			}
			did[0] = now;
		});
		helper.succeedWhen(() -> helper.assertTrue(scene.beaten != null && helper.getTick() - scene.at >= WATCHED,
				"no wolf was hurt, or too short" + scene.trace));
	}

	/** Hit while it hunts a chicken, a hungry sand cat leaves the young rabbit in its burrow alone too. */
	@GameTest(structure = PAD, maxTicks = 1600, padding = 48)
	public void aBeatenSandCatDigsNothingOut(GameTestHelper helper) {
		for (int x = 0; x < PAD_SIZE; x++) {
			for (int z = 0; z < PAD_SIZE; z++) {
				helper.setBlock(x, 1, z, Blocks.STONE);
			}
		}
		Vec3 burrow = new Vec3(12.5, 2, 6.5);
		helper.setBlock(BlockPos.containing(burrow), Blocks.CARPET.brown());
		Grazer cat = helper.spawnWithNoFreeWill(Species.SAND_CAT, new Vec3(12.5, 2, 12.5));
		cat.automatic("night");
		cat.drives(0.9, 0, false);
		Grazer chicken = helper.spawnWithNoFreeWill(Species.CHICKEN, new Vec3(12.5, 2, 20.5));
		chicken.manual();
		List<String> trace = new ArrayList<>();
		helper.onEachTick(() -> {
			String now = cat.behaviour() + ": " + cat.reason();
			if (trace.isEmpty() || !trace.getLast().endsWith(now)) {
				trace.add("\n" + helper.getTick() + " " + now);
			}
		});
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(cat.behaviour().equals("hunt"), "no hunt" + trace))
				.thenExecute(() -> {
					cat.setHealth(HURT * cat.getMaxHealth());
					cat.hurtServer(helper.getLevel(), helper.getLevel().damageSources().mobAttack(chicken),
							0.1F * cat.getMaxHealth());
				})
				.thenIdle(SECOND)
				.thenExecute(() -> {
					helper.assertTrue(cat.isAlive() && cat.getHealth() <= cat.getMaxHealth() / 3, "health " + cat.getHealth());
					chicken.discard();
					Grazer rabbit = helper.spawnWithNoFreeWill(Species.EUROPEAN_RABBIT, burrow);
					rabbit.setForm(AnimatedMob.YOUNG);
					rabbit.manual();
				})
				.thenExecuteFor(40 * SECOND, () -> {
					// As hungry at every tick, and never too tired to dig.
					cat.drives(0.9, 0, false);
					helper.assertFalse(List.of("dig_prey", "eat_kill").contains(cat.behaviour()), "digs" + trace);
				})
				.thenSucceed();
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
		double[] farthest = {0};
		helper.onEachTick(() -> {
			Grazer wolf = scene.beaten;
			if (wolf == null) {
				return;
			}
			// On the walled pad it cannot stay as far off as it gets: it must come away once.
			farthest[0] = Math.max(farthest[0], scene.nearest(wolf));
			if (helper.getTick() - scene.at < GONE_AFTER) {
				return;
			}
			helper.assertTrue(wolf.isAlive(), "stayed until it was killed" + scene.trace);
			helper.assertFalse(List.of("hunt", "eat_kill", "defend").contains(wolf.behaviour()), "goes on" + scene.trace);
			helper.assertTrue(farthest[0] > GONE, "came only " + farthest[0] + " away" + scene.trace);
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
		/** Whether {@link #shutIn} has run. */
		boolean shut;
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
			calf.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(BLOW);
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

		/** Walls close round the beaten wolf and a bison at its side, too high to leave. */
		void shutIn(GameTestHelper helper) {
			shut = true;
			BlockPos middle = BlockPos.containing(helper.relativeVec(beaten.position()));
			for (int x = -3; x <= 3; x++) {
				for (int z = -3; z <= 3; z++) {
					for (int y = 0; y < 4 && Math.max(Math.abs(x), Math.abs(z)) == 3; y++) {
						helper.setBlock(middle.offset(x, y, z), Blocks.STONE);
					}
				}
			}
			herd.getFirst().snapTo(beaten.position().add(1.5, 0, 0));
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
