package brutalvanilla.kit;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import org.jspecify.annotations.Nullable;

/**
 * An animal's search for a place near it, nearest first: it looks at a few blocks a tick and ends at the first good one, as
 * a whole group may look for places at the same time. {@link PlaceSearches} carries it on.
 */
final class PlaceSearch {
	/** Blocks across that any search looks: it only caps its cost. */
	static final int REACH = 16;
	/** Blocks looked at in one tick, and how many of those the closer look at a likely one counts for. Provisional. */
	private static final int A_TICK = 300, CLOSER = 20;
	/** Every block of a reach so far down and up as an offset, nearest first. */
	private static final Map<List<Integer>, List<Vec3i>> OFFSETS = new ConcurrentHashMap<>();

	/**
	 * One look over the whole reach.
	 *
	 * @param likely what a look or two tells, asked of every block
	 * @param place  whether a likely one is such a place at all: the nearest is what is left with no good one
	 * @param good   whether such a place is a good one
	 * @param looks  how many blocks {@code likely} reads of the world for each it is asked of, about
	 */
	record Pass(Predicate<BlockPos> likely, Predicate<BlockPos> place, Predicate<BlockPos> good, int looks) {
		Pass(Predicate<BlockPos> likely, Predicate<BlockPos> place, Predicate<BlockPos> good) {
			this(likely, place, good, 1);
		}
	}

	private final BlockPos feet;
	private final double range;
	private final List<Vec3i> offsets;
	/** The later ones only where the first found a place, but no good one. */
	private final List<Pass> passes;
	private final List<BlockPos> good = new ArrayList<>();
	private @Nullable BlockPos any;
	private int pass, next, wanted = 1;
	private boolean exhausted;

	PlaceSearch(BlockPos feet, double range, int down, int up, List<Pass> passes) {
		this.feet = feet.immutable();
		this.range = range;
		this.offsets = offsets(down, up);
		this.passes = passes;
		exhausted = passes.isEmpty();
	}

	/** Every block within {@link #REACH} blocks across, so far down and up, as an offset, nearest first. */
	static List<Vec3i> offsets(int down, int up) {
		return OFFSETS.computeIfAbsent(List.of(down, up), layers -> BlockPos
				.betweenClosedStream(-REACH, -down, -REACH, REACH, up, REACH).map(BlockPos::immutable).map(Vec3i.class::cast)
				.sorted(Comparator.comparingDouble(offset -> offset.distSqr(Vec3i.ZERO))).toList());
	}

	/** One tick's share of the search. */
	void goOn() {
		int left = A_TICK;
		while (!done() && left > 0) {
			if (next == offsets.size() || offsets.get(next).distSqr(Vec3i.ZERO) > range * range) {
				next = 0;
				exhausted = !good.isEmpty() || any == null || ++pass == passes.size();
				continue;
			}
			Pass now = passes.get(pass);
			left -= now.looks;
			BlockPos pos = feet.offset(offsets.get(next++));
			if (now.likely.test(pos)) {
				left -= CLOSER;
				if (now.place.test(pos)) {
					any = any == null ? pos : any;
					if (now.good.test(pos)) {
						good.add(pos);
					}
				}
			}
		}
	}

	boolean done() {
		return exhausted || good.size() >= wanted;
	}

	/** Goes on until it has so many good places or has looked at all of its reach. */
	void wants(int places) {
		wanted = Math.max(wanted, places);
	}

	/** Whether it still looks from about there. */
	boolean isFrom(BlockPos feet, double blocks) {
		return this.feet.closerThan(feet, blocks);
	}

	/** The nearest good place, null with none so far. */
	@Nullable BlockPos good() {
		return good.isEmpty() ? null : good.getFirst();
	}

	/** The nearest good place, else the nearest of any. */
	@Nullable BlockPos best() {
		return good.isEmpty() ? any : good.getFirst();
	}

	/** The good places so far, the nearest first. */
	Stream<BlockPos> all() {
		return good.stream();
	}
}
