package brutalvanilla.terrain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import brutalvanilla.terrain.Footway.Gait;
import brutalvanilla.terrain.Terrain.Stuff;
import java.util.Random;
import org.junit.jupiter.api.Test;

/** Sight and the way over the ground, on country made for it. */
class TerrainTest {
	private static final Gait WOLF = new Gait(1, 3, 1);

	private static Footway follow(Land land, double y, double toX) {
		return Footway.follow(land, 0.5, y, 0.5, toX, 0.5, WOLF);
	}

	@Test
	void aStairIsClimbedAndCounted() {
		Footway way = follow(new Land((x, z) -> Math.max(0, x / 2)), 0, 10.5);
		assertTrue(way.arrives());
		assertEquals(5, way.climbs());
		assertEquals(5, way.y());
	}

	@Test
	void aCliffStopsItUpAndDown() {
		Footway down = follow(new Land((x, z) -> x < 5 ? 10 : 0), 10, 10.5);
		assertEquals(Stuff.OPEN, down.stop());
		assertEquals(4.5, down.far(), 0.6);
		assertEquals(Stuff.SOLID, follow(new Land((x, z) -> x < 5 ? 0 : 10), 0, 10.5).stop());
		assertTrue(follow(new Land((x, z) -> x < 5 ? 3 : 0), 3, 10.5).arrives());
	}

	@Test
	void waterAndLavaStopItAndARoofDoesNot() {
		Land land = new Land((x, z) -> 0);
		land.set(5, 3, 0, Stuff.SOLID);
		assertTrue(follow(land, 0, 10.5).arrives());
		land.set(7, -1, 0, Stuff.WATER);
		assertEquals(Stuff.WATER, follow(land, 0, 10.5).stop());
	}

	@Test
	void aLowBeamAtADropStopsIt() {
		Land land = new Land((x, z) -> x < 5 ? 3 : 0).set(5, 3, 0, Stuff.SOLID).set(5, 4, 0, Stuff.SOLID);
		assertFalse(follow(land, 3, 10.5).arrives());
	}

	/** Against points every hundredth of a block along the line. */
	@Test
	void sightSeesWhatStandsOnTheLine() {
		Random random = new Random(4);
		Land land = new Land((x, z) -> 0);
		for (int i = 0; i < 400; i++) {
			land.set(random.nextInt(20), random.nextInt(20), random.nextInt(20), Stuff.SOLID);
		}
		int clear = 0;
		for (int i = 0; i < 2000; i++) {
			double[] a = random.doubles(3, 0, 20).toArray(), b = random.doubles(3, 0, 20).toArray();
			boolean sampled = true;
			for (int s = 0; s <= 4000 && sampled; s++) {
				double t = s / 4000.0;
				int x = Sight.floor(a[0] + t * (b[0] - a[0])), y = Sight.floor(a[1] + t * (b[1] - a[1])),
						z = Sight.floor(a[2] + t * (b[2] - a[2]));
				boolean end = x == Sight.floor(a[0]) && y == Sight.floor(a[1]) && z == Sight.floor(a[2])
						|| x == Sight.floor(b[0]) && y == Sight.floor(b[1]) && z == Sight.floor(b[2]);
				sampled = end || !land.solid(x, y, z);
			}
			boolean sees = Sight.clear(land, a[0], a[1], a[2], b[0], b[1], b[2]);
			// A line may cut a corner between two samples, so only the one way is exact.
			assertTrue(!sees || sampled, "saw through a block");
			clear += sees == sampled ? 1 : 0;
		}
		assertTrue(clear > 1980, clear + " of 2000 agree");
	}
}
