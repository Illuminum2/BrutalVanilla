package brutalvanilla.lab;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import brutalvanilla.kit.GroundCrossing;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

/** How a swimming ground animal steers: at its swim speed, afloat at the surface, up the bank in its way (#375). */
final class GroundCrossingTest {
	@Test
	void swimsStraightAtItsSpeedPerTick() {
		Vec3 v = GroundCrossing.velocity(3, 4, 0, false, false, 1F);
		assertEquals(0.05 * 0.6, v.x, 1e-9);
		assertEquals(0.05 * 0.8, v.z, 1e-9);
		assertEquals(0, v.y, 1e-9);
	}

	@Test
	void doesNotOvershootAndStaysPutAtItsTarget() {
		Vec3 near = GroundCrossing.velocity(0.01, 0, 0, false, false, 2F);
		assertEquals(0.01, near.x, 1e-9);
		assertEquals(Vec3.ZERO, GroundCrossing.velocity(0, 0, 0, false, false, 2F));
	}

	@Test
	void risesAndSinksTowardsTheSurfaceAtMostAtTheSwimmersClimb() {
		assertEquals(0.1, GroundCrossing.velocity(1, 0, 5, false, false, 1F).y, 1e-9);
		assertEquals(-0.1, GroundCrossing.velocity(1, 0, -5, false, false, 1F).y, 1e-9);
		assertTrue(Math.abs(GroundCrossing.velocity(1, 0, 0.1, false, false, 1F).y) < 0.1);
	}

	@Test
	void climbsOutOnlyAtABankInTheWayToLand() {
		assertEquals(0.3, GroundCrossing.velocity(1, 0, 0, true, true, 1F).y, 1e-9);
		assertEquals(0, GroundCrossing.velocity(1, 0, 0, true, false, 1F).y, 1e-9);
		assertEquals(0, GroundCrossing.velocity(1, 0, 0, false, true, 1F).y, 1e-9);
	}
}
