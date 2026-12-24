package brutalvanilla.lab.test;

import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.Species;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Animals that eat of one carcass stand round it, not in each other. */
public final class MealPlaceGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int PAD_SIZE = 25, SECOND = 20;

	/** They come from one side, close behind each other, and each ends up at a side of its own. */
	@GameTest(structure = PAD, maxTicks = 1200, padding = 32)
	public void threeHyenasEatFromThreeSidesOfACarcass(GameTestHelper helper) {
		for (int x = 0; x < PAD_SIZE; x++) {
			for (int z = 0; z < PAD_SIZE; z++) {
				helper.setBlock(x, 1, z, Blocks.GRASS_BLOCK);
			}
		}
		helper.setBlock(12, 2, 12, Blocks.CARPET.pink());
		Vec3 carcass = helper.absoluteVec(new Vec3(12.5, 2, 12.5));
		var random = new Random(helper.getLevel().getRandom().nextLong());
		List<Grazer> clan = new ArrayList<>();
		for (int i = 0; i < 3; i++) {
			clan.add(spawn(helper, Species.SPOTTED_HYENA, 5 + random.nextDouble(), 11 + 1.5 * i, "day"));
		}
		clan.forEach(one -> one.drives(0.9, 0, false));
		var ate = new HashSet<Grazer>();
		int[] together = {0};
		helper.runAtTickTime(58 * SECOND, () -> helper.fail("at most " + together[0] + " ate at once, " + ate.size() + " in all: "
				+ clan.stream().map(one -> one.behaviour() + " " + one.position().subtract(carcass)).toList()));
		helper.onEachTick(() -> {
			var eating = clan.stream().filter(one -> one.action() != null && one.action().name().startsWith("eat")).toList();
			ate.addAll(eating);
			for (Grazer one : eating) {
				helper.assertTrue(one.position().distanceTo(carcass) < 1.8, "eats away from it");
				for (Grazer other : eating) {
					helper.assertTrue(one == other || one.distanceTo(other) > one.getBbWidth() + 0.1, "eat on one place: "
							+ eating.stream().map(e -> e.position().subtract(carcass)).toList());
				}
			}
			together[0] = Math.max(together[0], eating.size());
			if (together[0] > 1 && ate.size() == clan.size()) {
				helper.succeed();
			}
		});
	}

	private static Grazer spawn(GameTestHelper helper, EntityType<Grazer> type, double x, double z, String setting) {
		Grazer mob = helper.spawnWithNoFreeWill(type, new Vec3(12.5, 3, 12.5));
		Vec3 at = helper.absoluteVec(new Vec3(x, 2, z));
		mob.snapTo(at.x, at.y, at.z, -90, 0);
		mob.automatic(setting);
		return mob;
	}
}
