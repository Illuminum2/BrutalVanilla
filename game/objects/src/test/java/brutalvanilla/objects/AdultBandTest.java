package brutalvanilla.objects;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

/** The species whose adult size is settled: every one of many trees is as tall as its kind, most as wide. */
class AdultBandTest {
	private static final List<String> STANDS = List.of("open", "sheltered_stand");
	private static final double[] AGES = {0.65, 0.8, 1.0};
	private static final int SEEDS = 200;

	/**
	 * @param reach the furthest any block stands from the trunk along either axis, what a placement must leave free
	 */
	private record Band(String species, int minHeight, int maxHeight, int minSpread, int maxSpread, int reach) {
	}

	private static final List<Band> BANDS = List.of(
			new Band("aoa:sitka_spruce", 28, 36, 10, 14, 7),
			new Band("aoa:western_hemlock", 20, 28, 8, 12, 6),
			new Band("aoa:douglas_fir", 28, 38, 9, 14, 7),
			new Band("aoa:siberian_larch", 14, 20, 6, 9, 5),
			new Band("aoa:gambel_oak", 3, 6, 4, 8, 4),
			new Band("aoa:japanese_mountain_cherry", 9, 14, 8, 13, 7),
			new Band("aoa:darwin_woollybutt", 15, 22, 9, 14, 7));

	@Test
	void everyAdultIsWithinItsHeightAndReach() {
		for (Band band : BANDS) {
			for (String stand : STANDS) {
				for (double age : AGES) {
					for (long seed = 0; seed < SEEDS; seed++) {
						GeneratedObject tree = tree(band.species, seed, age, stand);
						String which = band.species + " " + stand + " at " + age + ", seed " + seed;
						int height = tree.measures().get("height");
						assertTrue(height >= band.minHeight && height <= band.maxHeight, which + ": " + height + " high");
						int reach = tree.blocks().stream().mapToInt(block -> Math.max(Math.abs(block.x()),
								Math.abs(block.z()))).max().orElseThrow();
						assertTrue(reach <= band.reach, which + ": reaches " + reach);
					}
				}
			}
		}
	}

	@Test
	void nineInTenOldTreesAreWithinTheirSpread() {
		for (Band band : BANDS) {
			for (String stand : STANDS) {
				int[] spreads = IntStream.range(0, SEEDS).map(seed -> spread(tree(band.species, seed, 1.0, stand)))
						.sorted().toArray();
				String which = band.species + " " + stand + ": ";
				assertTrue(spreads[SEEDS / 10] >= band.minSpread, which + "narrow, " + spreads[SEEDS / 10]);
				assertTrue(spreads[SEEDS - 1] <= band.maxSpread, which + "wide, " + spreads[SEEDS - 1]);
			}
		}
	}

	private static int spread(GeneratedObject tree) {
		List<Block> leaves = tree.tree().foliage().stream().map(tree.blocks()::get).toList();
		var x = leaves.stream().mapToInt(Block::x).summaryStatistics();
		var z = leaves.stream().mapToInt(Block::z).summaryStatistics();
		return Math.max(x.getMax() - x.getMin(), z.getMax() - z.getMin()) + 1;
	}

	private static GeneratedObject tree(String species, long seed, double age, String stand) {
		return Examples.BUNDLED.generate(new GenerationRequest(species, seed, age, Map.of("stand", stand),
				Form.STANDING, null));
	}
}
