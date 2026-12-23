package brutalvanilla.lab.test;

import brutalvanilla.lab.LabAnimal;
import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.Species;
import java.util.LinkedHashSet;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Prey that hops at the surface has its feet above the water for a moment: a water hunter goes on after it (#385). */
public final class HoppingPreyGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int PAD_SIZE = 25, POOL_FROM = 5, POOL_TO = 19, BOTTOM = 1, TOP = 5;
	/** A hop of 4 ticks each second. */
	private static final int EVERY = 20, HOP = 4;

	@GameTest(structure = PAD, maxTicks = 1200, padding = 32)
	public void anOtterCatchesAFrogThatHops(GameTestHelper helper) {
		catches(helper, Species.EURASIAN_OTTER, Species.COMMON_FROG);
	}

	@GameTest(structure = PAD, maxTicks = 1200, padding = 32)
	public void aGreySealCatchesAPlatypusThatHops(GameTestHelper helper) {
		catches(helper, Species.GREY_SEAL, Species.PLATYPUS);
	}

	private static void catches(GameTestHelper helper, EntityType<Grazer> hunts, EntityType<Grazer> hunted) {
		for (int x = 0; x < PAD_SIZE; x++) {
			for (int z = 0; z < PAD_SIZE; z++) {
				boolean pool = x >= POOL_FROM && x <= POOL_TO && z >= POOL_FROM && z <= POOL_TO;
				helper.setBlock(x, BOTTOM - 1, z, Blocks.DIRT);
				for (int y = BOTTOM; y <= TOP; y++) {
					helper.setBlock(x, y, z, pool ? Blocks.WATER : Blocks.DIRT);
				}
			}
		}
		LabAnimal hunter = helper.spawn(hunts, new Vec3(8.5, TOP, 12.5));
		LabAnimal prey = helper.spawnWithNoFreeWill(hunted, new Vec3(16.5, TOP + 0.4, 12.5));
		prey.setHealth(4);
		Vec3 swims = prey.position();
		hunter.automatic("day");
		var seen = new LinkedHashSet<String>();
		boolean[] hunting = {false};
		helper.onEachTick(() -> {
			if (prey.isAlive()) {
				prey.snapTo(swims.x, swims.y + (helper.getTick() % EVERY < HOP ? 0.8 : 0), swims.z);
			}
			seen.add(hunter.behaviour() + ": " + hunter.reason());
			boolean hunt = hunter.behaviour().equals("hunt");
			helper.assertFalse(hunting[0] && !hunt && prey.isAlive(), "gave it up: " + seen);
			hunting[0] = hunt;
		});
		helper.succeedWhen(() -> helper.assertTrue(!prey.isAlive() && prey.getLastHurtByMob() == hunter,
				"not caught: " + seen));
	}
}
