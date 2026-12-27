package brutalvanilla.flight;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import brutalvanilla.flight.Perches.Perch;
import brutalvanilla.terrain.Land;
import brutalvanilla.terrain.Terrain;
import brutalvanilla.terrain.Terrain.Stuff;
import org.junit.jupiter.api.Test;

class PerchesTest {
	/** An eagle's wings. */
	private static final double SPAN = 2.04;
	private static final int WITHIN = 64;

	private static Perch find(Terrain land, int x, int z) {
		return new Perches(land, SPAN).find(x, z, WITHIN, false, p -> true);
	}

	@Test
	void findsNoneOnFlatLandOrOnASlope() {
		assertNull(find(new Land((x, z) -> 64), 0, 0));
		assertNull(find(new Land((x, z) -> 64 + Math.floorDiv(x, 2)), 0, 0));
	}

	@Test
	void sitsOnTheTopOfACragAndOfALoneTree() {
		Perch crag = find(new Land((x, z) -> 64 + Math.max(0, 14 - 2 * (int) Math.hypot(x - 30, z - 9))), 0, 0);
		assertEquals(78, crag.top());
		assertEquals(30, crag.x());
		assertEquals(9, crag.z());

		Perch tree = find(new Land((x, z) -> 64).tree(-21, 14, 9, 3), 0, 0);
		assertTrue(Math.hypot(tree.x() + 21, tree.z() - 14) <= 1, tree.toString());
		assertTrue(tree.top() >= 78, tree.toString());
	}

	@Test
	void sitsAtTheEdgeOfACliffAndNotUnderAWall() {
		Perch edge = find(new Land((x, z) -> x > 17 ? 84 : 64), 0, 0);
		assertEquals(84, edge.top());
		assertTrue(edge.x() <= 20, edge.toString());
		// A ledge halfway up a wall that goes on behind it: open to one half, so it can leave.
		assertNotNull(find(new Land((x, z) -> x > 40 ? 120 : x > 17 ? 84 : 64), 0, 0));
		// The bottom of a pit, and a shaft's rim under a roof all round, are none.
		assertNull(find(new Land((x, z) -> 64 + Math.min(20, (int) Math.hypot(x, z) / 3)), 0, 0));
	}

	/** In a wood it takes a tree over the others, and none on a closed roof of leaves. */
	@Test
	void takesATreeOverTheOthers() {
		Land wood = new Land((x, z) -> 64);
		for (int x = -90; x <= 90; x += 4) {
			for (int z = -90; z <= 90; z += 4) {
				wood.tree(x, z, 5, 3);
			}
		}
		assertNull(find(wood, 0, 0));
		wood.tree(25, -30, 14, 3);
		Perch over = find(wood, 0, 0);
		assertTrue(Math.hypot(over.x() - 25, over.z() + 30) <= 1, over.toString());
	}

	@Test
	void takesTheNearerOfTwoAlikeAndStaysOnItsOwn() {
		Land two = new Land((x, z) -> 64).tree(-20, 0, 9, 3).tree(44, 0, 9, 3);
		assertEquals(-20, find(two, 0, 0).x(), 1);
		assertEquals(44, new Perches(two, SPAN).find(44, 0, WITHIN, true, p -> true).x(), 1);
		// One clearly better draws it off.
		two.tree(4, 0, 22, 3);
		assertEquals(4, new Perches(two, SPAN).find(44, 0, WITHIN, true, p -> true).x(), 1);
	}

	@Test
	void sitsNeitherOnWaterNorWhereNothingIsLoaded() {
		Land falls = new Land((x, z) -> 64);
		for (int x = 10; x < 14; x++) {
			for (int z = 10; z < 14; z++) {
				falls.set(x, 80, z, Stuff.WATER);
			}
		}
		assertNull(find(falls, 0, 0));
		// What a terrain says of a column that is not loaded.
		assertNull(find(new Land((x, z) -> x > 0 ? Integer.MAX_VALUE : 64), 0, 0));
	}
}
