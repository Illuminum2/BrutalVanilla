package brutalvanilla.lab;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import brutalvanilla.kit.FlightDriver.Gait;
import brutalvanilla.kit.GroundRestPlace;
import brutalvanilla.kit.GroundRestPlace.Observation;
import brutalvanilla.kit.HuntRoutine.Carry;
import brutalvanilla.kit.KillCarry;
import java.util.Set;
import net.minecraft.core.BlockPos;
import org.junit.jupiter.api.Test;

/** What a hunter does with its kill: carries it, and comes back to it (#450). No world. */
class KillCarryTest {
	static final GroundRestPlace COVER = new GroundRestPlace("cover", "ground");
	// As tools/hunt_plan.py writes the lynx's and the lion's carry.
	static final Carry LYNX = new Carry("carry", new Gait("walk", 0.5F), COVER, null);
	static final Carry LION = new Carry("carry", new Gait("walk", 0.6F), COVER, 16.0);

	@Test
	void itCarriesUnlessItIsAtItsPlaceAlready() {
		assertNull(KillCarry.refuses(LYNX, null, Double.POSITIVE_INFINITY));
		assertNull(KillCarry.refuses(LYNX, new Observation("burrow", "burrow"), Double.POSITIVE_INFINITY));
		assertEquals("at its cover already",
				KillCarry.refuses(LYNX, new Observation("cover", "ground"), Double.POSITIVE_INFINITY));
	}

	@Test
	void aLionCarriesOnlyWithAThreatWithin16Blocks() {
		assertNull(KillCarry.refuses(LION, null, 16));
		assertEquals("no threat within 16.0 blocks, eats where it killed", KillCarry.refuses(LION, null, 16.1));
		assertEquals("no threat within 16.0 blocks, eats where it killed",
				KillCarry.refuses(LION, null, Double.POSITIVE_INFINITY));
	}

	@Test
	void theNearestPlaceInReachIsFound() {
		Set<BlockPos> places = Set.of(new BlockPos(5, 0, 0), new BlockPos(-3, 0, 2), new BlockPos(20, 0, 0));
		assertEquals(new BlockPos(-3, 0, 2), KillCarry.nearest(BlockPos.ZERO, 16, 2, places::contains));
		assertNull(KillCarry.nearest(BlockPos.ZERO, 16, 2, new BlockPos(20, 0, 0)::equals));
		assertNull(KillCarry.nearest(BlockPos.ZERO, 16, 2, new BlockPos(0, 3, 0)::equals));
	}

	@Test
	void itComesBackOnlyHungryWithinReachAndNotMoreOftenThanItsPlanSays() {
		// returns = 2: after meal 1 and meal 2 it may come back, not after meal 3.
		assertTrue(KillCarry.returns(1, 2, 0.7, 0.6, 20, 24));
		assertTrue(KillCarry.returns(2, 2, 0.7, 0.6, 20, 24));
		assertFalse(KillCarry.returns(3, 2, 0.7, 0.6, 20, 24));
		assertFalse(KillCarry.returns(1, 2, 0.6, 0.6, 20, 24), "not hungry enough");
		assertFalse(KillCarry.returns(1, 2, 0.7, 0.6, 24.1, 24), "out of its hunt's reach");
		assertFalse(KillCarry.returns(1, 0, 0.9, 0.6, 1, 24), "a plan with no returns");
	}
}
