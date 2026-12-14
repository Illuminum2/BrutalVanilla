package brutalvanilla.lab;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import brutalvanilla.anim.PlayData;
import brutalvanilla.kit.BodyShape;
import brutalvanilla.lab.gen.BisonPlay;
import java.util.List;
import org.junit.jupiter.api.Test;

/** The hit shape derived from a card's size and its actions' heights. */
class BodyShapeTest {
	private static final float EPSILON = 1e-6F;

	/** The bison's card: 2.6 long, 1.8 high, 1.0 wide; sleep and wallow lower it while they hold. */
	@Test
	void bisonHasACentreBoxAndAPartAtEachEnd() {
		BodyShape shape = BodyShape.of(BisonPlay.SIZE, BisonPlay.CLIPS);
		assertEquals(1.0F, shape.side(), EPSILON);
		assertEquals(1.8F, shape.height(), EPSILON);
		assertEquals(3, shape.boxes());
		assertEquals(0.8F, shape.partOffset(), EPSILON);
		assertEquals(1.4F, shape.holdHeight("sleep"), EPSILON);
		assertEquals(1.2F, shape.holdHeight("wallow"), EPSILON);
		assertTrue(Float.isNaN(shape.holdHeight("graze")), "graze has no height");
	}

	/** A standing eagle (0.9 long, 0.8 high, 0.5 wide) overhangs its box too little for parts: one box. */
	@Test
	void shortBodyHasOneBox() {
		BodyShape shape = BodyShape.of(new PlayData.Size(0.9F, 0.8F, 0.5F), List.of());
		assertEquals(1, shape.boxes());
		assertEquals(0.0F, shape.partOffset());
	}

	/** A bat-sized mob gets the least box, not an exact one. */
	@Test
	void smallMobGetsTheLeastBox() {
		BodyShape shape = BodyShape.of(new PlayData.Size(0.3F, 0.3F, 0.3F), List.of());
		assertEquals(BodyShape.MIN_SIDE, shape.side());
		assertEquals(BodyShape.MIN_HEIGHT, shape.height());
	}

	/** A long thin fish gets parts on boxes of the least side: never more than three boxes. */
	@Test
	void longThinBodyHasPartsOfTheLeastSide() {
		BodyShape shape = BodyShape.of(new PlayData.Size(1.75F, 0.3F, 0.25F), List.of());
		assertEquals(BodyShape.MIN_SIDE, shape.side());
		assertEquals(3, shape.boxes());
		assertEquals((1.75F - BodyShape.MIN_SIDE) / 2.0F, shape.partOffset(), EPSILON);
		BodyShape whale = BodyShape.of(new PlayData.Size(20.0F, 4.0F, 3.0F), List.of());
		assertEquals(3, whale.boxes());
	}
}
