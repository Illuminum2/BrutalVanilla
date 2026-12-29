package brutalvanilla.lab.test;

import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.Species;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/** Hunters of one group that run after the same prey leave each other's bodies room. */
public final class PackChaseGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int SECOND = 20;

	/** They set off close to each other, in a file or abreast. Their lines cross at times. */
	@GameTest(structure = PAD, maxTicks = 600, padding = 224, skyAccess = true)
	public void aClanRunsBesideEachOther(GameTestHelper helper) {
		Walls.open(helper);
		var random = helper.getLevel().getRandom();
		double angle = random.nextDouble() * Math.PI;
		List<Grazer> clan = new ArrayList<>();
		for (int i = -1; i <= 1; i++) {
			clan.add(spawn(helper, Species.SPOTTED_HYENA, 12.5 + 1.5 * i * Math.cos(angle), 12.5 + 1.5 * i * Math.sin(angle)));
		}
		clan.forEach(one -> one.drives(0.95, 0, false));
		spawn(helper, Species.PLAINS_ZEBRA, 26 + 4 * random.nextDouble(), 10.5 + 4 * random.nextDouble());
		int[] seen = {0, 0};
		helper.onEachTick(() -> {
			var running = clan.stream().filter(one -> one.behaviour().equals("hunt") && one.gait().equals("run")).toList();
			for (Grazer one : running) {
				for (Grazer other : running.subList(running.indexOf(one) + 1, running.size())) {
					Vec3 to = other.position().subtract(one.position()), ahead = one.heading();
					double along = Math.abs(to.dot(ahead)), aside = Math.abs(to.x * ahead.z - to.z * ahead.x);
					seen[0]++;
					seen[1] += along < 0.8 * one.bodyLength() && aside < 0.8 * one.getBbWidth() ? 1 : 0;
				}
			}
		});
		helper.runAtTickTime(20 * SECOND, () -> {
			helper.assertTrue(seen[0] > 5 * SECOND, "hardly ran: " + seen[0]);
			helper.assertTrue(seen[1] < 0.25 * seen[0], "in each other in " + seen[1] + " of " + seen[0]);
			helper.succeed();
		});
	}

	private static Grazer spawn(GameTestHelper helper, EntityType<Grazer> type, double x, double z) {
		Grazer mob = helper.spawnWithNoFreeWill(type, new Vec3(12.5, 3, 12.5));
		Vec3 at = helper.absoluteVec(new Vec3(x, 2, z));
		int y = helper.getLevel().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (int) Math.floor(at.x), (int) Math.floor(at.z));
		mob.snapTo(at.x, y, at.z, -90, 0);
		mob.automatic("day");
		return mob;
	}
}
