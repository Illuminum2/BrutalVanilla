package brutalvanilla.objects;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** The fieldstone: one sunk piece of one to about six blocks, its stones in patches. */
class FieldstoneTest {
	private static final int SEEDS = 2000;

	@Test
	void stonesAreSunkWholeAndOfEverySize() {
		Set<Integer> widths = new HashSet<>();
		Set<Integer> heights = new HashSet<>();
		for (long seed = 0; seed < SEEDS; seed++) {
			GeneratedObject stone = stone(seed);
			assertEquals(stone, stone(seed));
			assertEquals(stone.blocks().size(), BoulderTest.piece(stone.blocks()), "one piece, seed " + seed);
			int top = stone.blocks().stream().mapToInt(Block::y).max().orElseThrow() + 1;
			int width = stone.measures().get("width");
			assertTrue(top >= 1 && top <= 7 && width <= 8, seed + ": " + top + " high, " + width + " wide");
			assertTrue(width < 4 || stone.blocks().stream().anyMatch(block -> block.y() < 0), "sunk, seed " + seed);
			widths.add(width);
			heights.add(top);
		}
		assertTrue(widths.containsAll(Set.of(1, 2, 3, 4, 5, 6)), widths.toString());
		assertTrue(heights.containsAll(Set.of(1, 2, 3, 4)), heights.toString());
	}

	@Test
	void otherStonesLieInPatches() {
		int other = 0, touching = 0, threeStones = 0;
		for (long seed = 0; seed < SEEDS; seed++) {
			List<Block> blocks = stone(seed).blocks();
			threeStones += blocks.stream().map(Block::role).distinct().count() == 3 ? 1 : 0;
			for (Block block : blocks) {
				if (block.role().equals("bed")) {
					continue;
				}
				other++;
				touching += blocks.stream().anyMatch(next -> next.role().equals(block.role())
						&& Math.abs(next.x() - block.x()) + Math.abs(next.y() - block.y())
								+ Math.abs(next.z() - block.z()) == 1) ? 1 : 0;
			}
		}
		assertTrue(touching >= 0.9 * other, touching + " of " + other + " touch their own kind");
		assertTrue(threeStones > SEEDS / 4, threeStones + " with three stones");
	}

	private static GeneratedObject stone(long seed) {
		return Examples.BUNDLED.generate(GenerationRequest.of("aoa:fieldstone", seed, null));
	}
}
