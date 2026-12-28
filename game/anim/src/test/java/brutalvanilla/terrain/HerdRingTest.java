package brutalvanilla.terrain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import brutalvanilla.terrain.HerdRing.Member;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

/** Where a herd stands against a threat 16 blocks east of it. */
class HerdRingTest {
	private static final double WIDTH = 1.4;

	/** The places of a herd of so many grown and young, once those that began in rows have walked to them. */
	private static List<HerdRing> formed(int grown, int young, List<Member> herd) {
		for (int i = 0; i < grown + young; i++) {
			herd.add(new Member(4.0 * (i % 3), 3.5 * (i / 3), i < grown ? WIDTH : 0.7, i >= grown));
		}
		List<HerdRing> places = List.of();
		for (int walk = 0; walk < 5; walk++) {
			places = IntStream.range(0, herd.size()).mapToObj(i -> HerdRing.place(herd, i, 20, 4)).toList();
			for (int i = 0; i < herd.size(); i++) {
				herd.set(i, new Member(places.get(i).x(), places.get(i).z(), herd.get(i).width(), herd.get(i).young()));
			}
		}
		return places;
	}

	@Test
	void eightCloseARingRoundTheirYoungHeadsOutward() {
		List<Member> herd = new ArrayList<>();
		List<HerdRing> places = formed(8, 2, herd);
		double x = places.stream().limit(8).mapToDouble(HerdRing::x).average().orElseThrow();
		double z = places.stream().limit(8).mapToDouble(HerdRing::z).average().orElseThrow();
		double radius = Math.hypot(places.getFirst().x() - x, places.getFirst().z() - z);
		assertTrue(radius < 5, "ring of " + radius);
		for (int i = 0; i < 8; i++) {
			HerdRing place = places.get(i);
			assertEquals(radius, Math.hypot(place.x() - x, place.z() - z), 0.01, "on the ring");
			assertEquals(radius, (place.x() - x) * place.outX() + (place.z() - z) * place.outZ(), 0.01, "head outward");
			for (int j = 0; j < i; j++) {
				assertTrue(Math.hypot(place.x() - places.get(j).x(), place.z() - places.get(j).z()) > WIDTH, "room");
			}
		}
		assertEquals(5, places.stream().filter(HerdRing::away).count(), "three at the front face the threat");
		places.stream().skip(8).forEach(calf -> assertTrue(Math.hypot(calf.x() - x, calf.z() - z) < 1, "calf inside"));
	}

	@Test
	void aFormedRingAndArcStand() {
		for (int grown : new int[] {1, 2, 3, 4, 5, 9}) {
			List<Member> herd = new ArrayList<>();
			formed(grown, 1, herd);
			for (int i = 0; i < herd.size(); i++) {
				HerdRing again = HerdRing.place(herd, i, 20, 4);
				assertEquals(0, Math.hypot(again.x() - herd.get(i).x(), again.z() - herd.get(i).z()), 0.3, grown + " grown");
			}
		}
	}

	@Test
	void threeStandBetweenTheirYoungAndTheThreat() {
		List<HerdRing> places = formed(3, 1, new ArrayList<>());
		HerdRing calf = places.getLast();
		places.stream().limit(3).forEach(cow -> assertTrue(
				Math.hypot(20 - cow.x(), 4 - cow.z()) < Math.hypot(20 - calf.x(), 4 - calf.z()) - 1 && !cow.away(),
				cow + " " + calf));
	}

	@Test
	void oneAloneHasNoRing() {
		assertNull(HerdRing.place(List.of(new Member(0, 0, WIDTH, false)), 0, 20, 4));
	}
}
