package brutalvanilla.lab;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import brutalvanilla.anim.PlayData;
import brutalvanilla.kit.BodyShape;
import brutalvanilla.lab.gen.BisonPlay;
import java.util.List;
import java.util.Map;
import net.minecraft.world.phys.AABB;
import org.junit.jupiter.api.Test;

/** The hit shape from a card's size, its hit parts and its actions' heights, and where the parts lie. */
class BodyShapeTest {
	private static final float EPSILON = 1e-6F;
	private static final double PLACED = 1e-5;
	private static final BodyShape BISON = BodyShape.of(BisonPlay.SIZE, BisonPlay.HIT, BisonPlay.CLIPS);

	/** The bison's card: 2.6 long, 1.8 high, 1.0 wide, a head and a rump part; sleep and wallow lower it. */
	@Test
	void bisonHasACentreBoxAndTheCardsParts() {
		assertEquals(1.0F, BISON.side(), EPSILON);
		assertEquals(1.8F, BISON.height(), EPSILON);
		assertEquals(3, BISON.boxes());
		assertEquals(BisonPlay.HIT, BISON.parts());
		assertEquals(1.4F, BISON.holdHeight("sleep"), EPSILON);
		assertEquals(1.2F, BISON.holdHeight("wallow"), EPSILON);
		assertTrue(Float.isNaN(BISON.holdHeight("graze")), "graze has no height");
	}

	/** Standing, facing +z: the head part from the chin (0.8) to the horn tips (1.5), ahead of the box to the muzzle. */
	@Test
	void headPartStandsAboveTheGround() {
		AABB head = BISON.place(0.0, 0.0, 0.0, 0.0F, 1.0, 1.8).getFirst();
		assertBox(new AABB(-0.45, 0.8, 0.45, 0.45, 1.5, 1.65), head);
		AABB rump = BISON.place(0.0, 0.0, 0.0, 0.0F, 1.0, 1.8).getLast();
		assertBox(new AABB(-0.45, 0.0, -1.0, 0.45, 1.45, -0.4), rump);
	}

	/** A quarter turn (facing -x) turns the part's length onto x; feet elsewhere move it with them. */
	@Test
	void partsFollowTheYaw() {
		assertBox(new AABB(-1.65, 10.8, 4.55, -0.45, 11.5, 5.45), BISON.place(0.0, 10.0, 5.0, 90.0F, 1.0, 1.8).getFirst());
		assertBox(new AABB(0.4, 0.0, -0.45, 1.0, 1.45, 0.45), BISON.place(0.0, 0.0, 0.0, 90.0F, 1.0, 1.8).getLast());
		assertBox(new AABB(-0.45, 0.0, -1.0, 0.45, 1.45, -0.4),
				BISON.place(0.0, 0.0, 0.0, 360.0F, 1.0, 1.8).getLast());
	}

	/** Between quarter turns the centre follows the facing exactly; the extents keep the nearest quarter's. */
	@Test
	void betweenQuarterTurnsTheCentreIsExact() {
		AABB head = BISON.place(0.0, 0.0, 0.0, 30.0F, 1.0, 1.8).getFirst();
		assertEquals(-Math.sin(Math.toRadians(30.0)) * 1.05, head.getCenter().x, PLACED);
		assertEquals(Math.cos(Math.toRadians(30.0)) * 1.05, head.getCenter().z, PLACED);
		assertEquals(0.9, head.getXsize(), PLACED);
		assertEquals(1.2, head.getZsize(), PLACED);
		AABB rump = BISON.place(0.0, 0.0, 0.0, 60.0F, 1.0, 1.8).getLast();
		assertEquals(0.6, rump.getXsize(), PLACED);
		assertEquals(0.9, rump.getZsize(), PLACED);
	}

	/** Asleep (1.4) the parts come down with the body by 0.4; the rump, already on the ground, stays there. */
	@Test
	void partsComeDownWithTheBody() {
		List<AABB> parts = BISON.place(0.0, 0.0, 0.0, 0.0F, 1.0, 1.4);
		assertBox(new AABB(-0.45, 0.4, 0.45, 0.45, 1.1, 1.65), parts.getFirst());
		assertBox(new AABB(-0.45, 0.0, -1.0, 0.45, 1.05, -0.4), parts.getLast());
	}

	/** While graze holds, the head part lies at the grass as the card's graze has it; the rump stays. */
	@Test
	void grazeLowersTheHeadPart() {
		assertTrue(BISON.movesParts("graze"));
		assertTrue(!BISON.movesParts("sleep"), "sleep lowers the box, it gives no part a place");
		List<AABB> grazing = BISON.place(0.0, 0.0, 0.0, 0.0F, 1.0, 1.8, "graze");
		assertBox(new AABB(-0.45, 0.05, 0.45, 0.45, 1.0, 1.65), grazing.getFirst());
		assertBox(BISON.place(0.0, 0.0, 0.0, 0.0F, 1.0, 1.8).getLast(), grazing.getLast());
		assertBox(new AABB(-0.45, 0.55, 0.45, 0.45, 1.35, 1.65), BISON.place(0.0, 0.0, 0.0, 0.0F, 1.0, 1.8, "warn")
				.getFirst());
		assertBox(BISON.place(0.0, 0.0, 0.0, 0.0F, 1.0, 1.8).getFirst(),
				BISON.place(0.0, 0.0, 0.0, 0.0F, 1.0, 1.8, "sleep").getFirst());
	}

	/** An action that lowers the box and places a part: the placed part lies as written, the others come down. */
	@Test
	void placedPartIsNotLoweredWithTheBox() {
		PlayData.HitPart head = BisonPlay.HIT.getFirst();
		PlayData.HitPart onTheGround = new PlayData.HitPart(head.name(), head.along(), 0.0F, 0.6F, head.width(),
				head.length());
		BodyShape shape = BodyShape.of(BisonPlay.SIZE, BisonPlay.HIT, List.of(clip("wallow", 1.2F, onTheGround)));
		List<AABB> parts = shape.place(0.0, 0.0, 0.0, 0.0F, 1.0, 1.2, "wallow");
		assertBox(new AABB(-0.45, 0.0, 0.45, 0.45, 0.6, 1.65), parts.getFirst());
		assertBox(new AABB(-0.45, 0.0, -1.0, 0.45, 0.85, -0.4), parts.getLast());
	}

	/** A part lowered into the ground stops there and keeps the least height. */
	@Test
	void loweredPartStopsAtTheGround() {
		BodyShape shape = BodyShape.of(BisonPlay.SIZE, List.of(new PlayData.HitPart("tail", -1.0F, 0.2F, 0.8F,
				0.5F, 0.5F)), List.of());
		AABB tail = shape.place(0.0, 0.0, 0.0, 0.0F, 1.0, 0.6).getFirst();
		assertEquals(0.0, tail.minY, PLACED);
		assertEquals(BodyShape.MIN_HEIGHT, tail.maxY, PLACED);
	}

	/** A smaller mob of the same card (scale 0.5) has its parts at half the distances and heights. */
	@Test
	void partsScaleWithTheMob() {
		assertBox(new AABB(-0.225, 0.4, 0.225, 0.225, 0.75, 0.825), BISON.place(0.0, 0.0, 0.0, 0.0F, 0.5, 0.9).getFirst());
	}

	/** A standing eagle (0.9 long, 0.8 high, 0.5 wide) overhangs its box too little for parts: one box. */
	@Test
	void shortBodyHasOneBox() {
		BodyShape shape = BodyShape.of(new PlayData.Size(0.9F, 0.8F, 0.5F), List.of(), List.of());
		assertEquals(1, shape.boxes());
		assertTrue(shape.place(0.0, 0.0, 0.0, 0.0F, 1.0, 0.8).isEmpty());
	}

	/** A bat-sized mob gets the least box, not an exact one. */
	@Test
	void smallMobGetsTheLeastBox() {
		BodyShape shape = BodyShape.of(new PlayData.Size(0.3F, 0.3F, 0.3F), List.of(), List.of());
		assertEquals(BodyShape.MIN_SIDE, shape.side());
		assertEquals(BodyShape.MIN_HEIGHT, shape.height());
	}

	/**
	 * Without [hit], a long body gets a part at each end, from the end back to the box and as high as the box; a copy
	 * of the box, the overhang away, where the overhang is shorter than the box's side.
	 */
	@Test
	void longBodyWithoutCardPartsGetsPartsToItsEnds() {
		BodyShape fish = BodyShape.of(new PlayData.Size(1.75F, 0.3F, 0.25F), List.of(), List.of());
		assertEquals(BodyShape.MIN_SIDE, fish.side());
		assertEquals(3, fish.boxes());
		assertBox(new AABB(-0.25, 0.0, 0.25, 0.25, 0.5, 0.875), fish.place(0.0, 0.0, 0.0, 0.0F, 1.0, 0.5).getFirst());
		BodyShape orca = BodyShape.of(new PlayData.Size(6.5F, 1.4F, 1.25F), List.of(), List.of());
		assertBox(new AABB(-0.625, 0.0, 0.625, 0.625, 1.4, 3.25), orca.place(0.0, 0.0, 0.0, 0.0F, 1.0, 1.4).getFirst());
		assertBox(new AABB(-0.625, 0.0, -3.25, 0.625, 1.4, -0.625), orca.place(0.0, 0.0, 0.0, 0.0F, 1.0, 1.4).getLast());
		assertTrue(3.25 - 0.625 <= BodyShape.REACH, "the orca's ends are past the reach");
		BodyShape cow = BodyShape.of(new PlayData.Size(2.0F, 1.4F, 0.7F), List.of(),
				List.of(clip("sleep", 0.9F)));
		AABB lying = cow.place(0.0, 0.0, 0.0, 0.0F, 1.0, 0.9).getLast();
		assertBox(new AABB(-0.35, 0.0, -1.0, 0.35, 0.9, -0.3), lying);
		BodyShape whale = BodyShape.of(new PlayData.Size(20.0F, 4.0F, 3.0F), List.of(), List.of());
		assertEquals(3, whale.boxes());
	}

	private static PlayData.Clip clip(String name, float height, PlayData.HitPart... hit) {
		return new PlayData.Clip(name, "action", 4.0F, false, List.of(), List.of(), null, Float.NaN, Float.NaN,
				Float.NaN, List.of(), Map.of(), null, Float.NaN, Float.NaN, null, null, height, List.of(hit));
	}

	private static void assertBox(AABB expected, AABB actual) {
		double[] e = {expected.minX, expected.minY, expected.minZ, expected.maxX, expected.maxY, expected.maxZ};
		double[] a = {actual.minX, actual.minY, actual.minZ, actual.maxX, actual.maxY, actual.maxZ};
		for (int i = 0; i < e.length; i++) {
			assertEquals(e[i], a[i], PLACED, "expected " + expected + ", is " + actual);
		}
	}
}
