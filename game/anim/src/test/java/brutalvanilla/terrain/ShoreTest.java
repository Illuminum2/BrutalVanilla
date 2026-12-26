package brutalvanilla.terrain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import brutalvanilla.terrain.Escape.Threat;
import brutalvanilla.terrain.Terrain.Stuff;
import java.util.function.IntBinaryOperator;
import org.junit.jupiter.api.Test;

/** An animal afloat at (0, 0) in water whose surface is at 5. */
class ShoreTest {
	private static final int SURFACE = 5;

	/** Ground of that height, with water up to the surface where it is lower. */
	private static Land pool(IntBinaryOperator ground) {
		var land = new Land(ground);
		for (int x = -40; x <= 40; x++) {
			for (int z = -40; z <= 40; z++) {
				for (int y = ground.applyAsInt(x, z); y < SURFACE; y++) {
					land.set(x, y, z, Stuff.WATER);
				}
			}
		}
		return land;
	}

	/** From a hunter that comes at 7 blocks a second. */
	private static Shore plan(Land land, double threatX, double threatZ) {
		double away = Math.hypot(threatX, threatZ);
		return Shore.plan(land, 0.5, SURFACE, 0.5, 4,
				new Threat(threatX, SURFACE, threatZ, -7 * threatX / away, -7 * threatZ / away, 1));
	}

	@Test
	void itGetsUpTheBankBesideIt() {
		Shore shore = plan(pool((x, z) -> z >= 10 ? SURFACE : 0), 15, 0);
		assertNotNull(shore);
		assertTrue(shore.z() >= 13, "out of reach from the water, not at " + shore);
		assertEquals(SURFACE, shore.y());
		// 10 blocks at 4 a second, against some 18 at 7.
		assertEquals(0.1, shore.ahead(), 0.15);
	}

	@Test
	void itLeavesAShoreTheHunterIsAtFirst() {
		Shore shore = plan(pool((x, z) -> z >= 8 || z <= -12 ? SURFACE : 0), 0, 12);
		assertNotNull(shore);
		assertTrue(shore.z() < 0, "away from the hunter, not " + shore);
	}

	@Test
	void aBankTooHighIsNoShore() {
		assertNull(plan(pool((x, z) -> z >= 10 ? SURFACE + 2 : 0), 15, 0));
	}

	@Test
	void aSandbankTheHunterReachesOverIsNoShore() {
		assertNull(plan(pool((x, z) -> z >= 10 && z < 12 ? SURFACE : 0), 15, 0));
	}

	@Test
	void openWaterHasNone() {
		assertNull(plan(pool((x, z) -> 0), 15, 0));
	}
}
