package brutalvanilla.lab.test;

import brutalvanilla.kit.AnimatedMob;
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
 * Prey that stays at one depth of a pool 8 blocks deep: a hunter that pursues it goes down to it and breathes in time,
 * one that ambushes it stays at the surface.
 */
public final class DeepPreyGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int PAD_SIZE = 25, TOP = 8;
	private static final double AT_FLOOR = 1.2, CLOSE_UNDER = TOP - 0.9;

	@GameTest(structure = PAD, maxTicks = 3000, padding = 40)
	public void theSealCatchesAPikeAtTheFloor(GameTestHelper helper) {
		var hunt = new Scene(helper, Species.GREY_SEAL, Species.NORTHERN_PIKE, AnimatedMob.MAIN, AT_FLOOR);
		helper.succeedWhen(hunt::ate);
	}

	/** A grown pike is too heavy for it. */
	@GameTest(structure = PAD, maxTicks = 3000, padding = 40)
	public void theOtterCatchesAYoungPikeAtTheFloor(GameTestHelper helper) {
		var hunt = new Scene(helper, Species.EURASIAN_OTTER, Species.NORTHERN_PIKE, AnimatedMob.YOUNG, AT_FLOOR);
		helper.succeedWhen(hunt::ate);
	}

	@GameTest(structure = PAD, maxTicks = 3000, padding = 40)
	public void theSealEatsAKillCloseUnderTheSurfaceAfloat(GameTestHelper helper) {
		var hunt = new Scene(helper, Species.GREY_SEAL, Species.NORTHERN_PIKE, AnimatedMob.MAIN, CLOSE_UNDER);
		helper.succeedWhen(() -> {
			hunt.ate();
			helper.assertFalse(hunt.said("surface: "), "broke off to breathe: " + hunt.trace);
		});
	}

	@GameTest(structure = PAD, maxTicks = 1200, padding = 40)
	public void theCrocodileHuntsAtTheSurface(GameTestHelper helper) {
		var hunt = new Scene(helper, Species.CROCODILE, Species.PLATYPUS, AnimatedMob.MAIN, AT_FLOOR);
		// So near that it is in reach though deep below.
		hunt.hunter.setPos(hunt.hunter.position().add(3, 0, 0));
		helper.onEachTick(() -> helper.assertTrue(hunt.lowest > TOP - 2, "went down to " + hunt.lowest + ": " + hunt.trace));
		helper.succeedWhen(() -> {
			helper.assertTrue(hunt.said("hunt: ") && !hunt.hunter.behaviour().equals("hunt"), "no whole hunt: " + hunt.trace);
			helper.assertTrue(hunt.prey.getHealth() == 4, "struck from the surface: " + hunt.trace);
		});
	}

	/** A hungry hunter at the surface and weakened prey 6 blocks off, held at its depth, dead too. */
	private static final class Scene {
		final Grazer hunter, prey;
		final List<String> trace = new ArrayList<>();
		/** The lowest it was while it hunted. */
		double lowest = TOP;
		private int leastAir = Integer.MAX_VALUE;
		private final GameTestHelper helper;

		Scene(GameTestHelper helper, EntityType<Grazer> hunts, EntityType<Grazer> hunted, String form, double depth) {
			this.helper = helper;
			for (int x = 0; x < PAD_SIZE; x++) {
				for (int z = 0; z < PAD_SIZE; z++) {
					boolean water = x > 0 && x < PAD_SIZE - 1 && z > 0 && z < PAD_SIZE - 1;
					for (int y = 0; y <= TOP; y++) {
						helper.setBlock(x, y, z, water && y > 0 ? Blocks.WATER : Blocks.STONE);
					}
				}
			}
			hunter = helper.spawnWithNoFreeWill(hunts, new Vec3(8.5, TOP, 12.5));
			prey = helper.spawnWithNoFreeWill(hunted, new Vec3(14.5, depth, 12.5));
			prey.setForm(form);
			prey.setHealth(4);
			Vec3 put = prey.position();
			hunter.automatic("day");
			helper.onEachTick(() -> {
				if (!Carcasses.layAt(prey, put)) {
					prey.snapTo(put.x, put.y, put.z);
				}
				if (hunter.behaviour().equals("hunt")) {
					lowest = Math.min(lowest, helper.relativeVec(hunter.position()).y);
				}
				leastAir = Math.min(leastAir, hunter.getAirSupply());
				helper.assertTrue(hunter.getHealth() == hunter.getMaxHealth(), "was hurt: " + trace);
				String now = hunter.behaviour() + ": " + hunter.reason();
				if (trace.isEmpty() || !trace.getLast().endsWith(" " + now)) {
					trace.add(hunter.tickCount + " " + now);
				}
			});
		}

		void ate() {
			helper.assertTrue(!prey.isAlive() && prey.getLastHurtByMob() == hunter, "not killed: " + trace);
			helper.assertTrue(leastAir > 0, "out of breath: " + trace);
			helper.assertTrue(said("eat_kill: ") && hunter.needs().hunger() < 0.05, "not fed: " + trace);
		}

		boolean said(String what) {
			return trace.stream().anyMatch(t -> t.contains(what));
		}
	}
}
