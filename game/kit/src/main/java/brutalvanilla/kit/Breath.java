package brutalvanilla.kit;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.DoubleSupplier;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Where an animal that breathes gets its next breath, whichever driver moves it: the air above it, or with ice, rock or a
 * waterfall there the nearest open water. It looks only once its driver asks, for one with something over it.
 */
final class Breath {
	/** Blocks one look for open water in a column reads, about; provisional. */
	private static final int COLUMN = 5;
	private static final String AIR = "air";
	private static final int SECOND = 20;

	private final AnimatedMob mob;
	private final DoubleSupplier reach;
	private final PlaceSearches searches;
	/** The places it could not get to, each with the tick until which it looks for another. */
	private final Map<BlockPos, Integer> inVain = new HashMap<>();
	/** Ticks across to open water, and the height it breathes at, as last looked. */
	private double across, breathY = Double.NaN;

	/** @param reach blocks across that it looks for open water in */
	Breath(AnimatedMob mob, DoubleSupplier reach) {
		this.mob = mob;
		this.reach = reach;
		searches = new PlaceSearches(mob);
	}

	/** Each tick: carries on the search under way. */
	void goOn() {
		searches.goOn();
	}

	/** The next search begins anew. */
	void forget() {
		searches.forget();
	}

	/** It does not try this place again for a while. */
	void giveUp(Vec3 place) {
		SwimDriver.giveUp(inVain, place, mob.tickCount);
		forget();
	}

	/** It tries those it gave up again. */
	void triesAgain() {
		inVain.clear();
	}

	/**
	 * Whether something solid lies on the water over these feet: an animal that floats or wades there has no room for its
	 * head above the water.
	 */
	static boolean lidded(BlockGetter level, BlockPos feet) {
		BlockPos over = feet;
		while (level.getFluidState(over).is(FluidTags.WATER)) {
			over = over.above();
		}
		return !over.equals(feet) && !level.getBlockState(over).getCollisionShape(level, over).isEmpty();
	}

	/** Whether it cannot breathe at the top of the water it is in: ice, rock or falling water is there. */
	boolean covered() {
		return !at(SwimDriver.atSurface(mob));
	}

	/** Whether it can breathe at a block of water: air above it, no ice or waterfall. */
	boolean at(BlockPos pos) {
		return SwimDriver.water(mob.level(), pos) && mob.level().getBlockState(pos.above()).isAir();
	}

	/** Ticks its way to a breath takes: up, and with something over it also across to open water; a second to spare. */
	double way(double speed) {
		if (mob.thinks()) {
			PlaceSearch search = mob.isInWater() && covered() ? search() : null;
			// While it still looks, what it last knew holds.
			if (search == null || search.done()) {
				Vec3 open = search == null ? null : found(search);
				across = open == null ? 0 : open.subtract(mob.position()).horizontalDistance() / (speed / SECOND);
				breathY = open == null ? fallTop().getY() + 1 : open.y + 1;
			}
		}
		return (breathY - mob.getY()) / SwimDriver.CLIMB + across + SECOND;
	}

	/**
	 * Its search for the nearest open water to come up in, first where its whole body has room. It looks in the water
	 * beside it, at the height of what is over it, and up to the surface there: under a deep ledge that lies far above.
	 */
	PlaceSearch search() {
		BlockPos under = SwimDriver.atSurface(mob);
		Predicate<BlockPos> open = pos -> {
			BlockPos top = topBeside(pos);
			return top != null && at(top) && !SwimDriver.inVain(inVain, top, mob.tickCount);
		};
		return searches.of(AIR, under, () -> new PlaceSearch(under, reach.getAsDouble(), 0, 0,
				List.of(new PlaceSearch.Pass(open, pos -> true, pos -> comesUpAt(pos) != null, COLUMN))));
	}

	/** Where to come up in the open water this search found; null with none. */
	@Nullable Vec3 found(PlaceSearch search) {
		BlockPos beside = search.best();
		BlockPos top = beside == null ? null : topBeside(beside);
		if (top == null) {
			return null;
		}
		Vec3 roomy = comesUpAt(beside);
		return roomy != null ? roomy : Vec3.atBottomCenterOf(top);
	}

	/** The top block of the water over its feet, through any falling water in it. */
	BlockPos fallTop() {
		BlockPos pos = mob.blockPosition();
		while (SwimDriver.water(mob.level(), pos.above())) {
			pos = pos.above();
		}
		return pos;
	}

	/** Where its whole body comes up in the water at this block, clear of the edge of what is over it all the way. */
	private @Nullable Vec3 comesUpAt(BlockPos beside) {
		BlockPos top = topBeside(beside);
		return top == null ? null
				: SwimDriver.room(mob.level(), top, Math.min(beside.getY() + 1, top.getY()), mob.getBbWidth() / 2);
	}

	/** The top block of the water in this column, from up to a block above to two below; null with none there. */
	private @Nullable BlockPos topBeside(BlockPos pos) {
		for (int up = 1; up >= -2; up--) {
			BlockPos at = pos.above(up);
			if (SwimDriver.water(mob.level(), at) && !SwimDriver.falling(mob.level(), at)) {
				return at.atY((int) SwimDriver.surface(mob.level(), Vec3.atBottomCenterOf(at)) - 1);
			}
		}
		return null;
	}
}
