package brutalvanilla.kit;

import brutalvanilla.kit.HuntRoutine.Carry;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import org.jspecify.annotations.Nullable;

/**
 * What a ground hunter does with its kill besides eating it where it fell (#450): whether it carries it to a place first
 * ({@code carry}), and whether it comes back to it ({@code returns} of {@code eat_kill}). Pure decisions: the caller
 * senses the world and {@link HuntDriver} does the walking.
 */
public final class KillCarry {
	/** Blocks up and down it looks for a place to carry its kill to. */
	private static final int LAYERS = 2;

	private KillCarry() {
	}

	/**
	 * Null when it carries its kill, else why it eats where it killed. The plan's conditions only: not already at
	 * its place ({@code not at_place}; the compiler requires it to be its {@code to}), and a threat within {@code threat_within} when it has one (the lion drags a
	 * kill off only when pressed).
	 *
	 * @param at     the marked place it stands at, null at none
	 * @param threat blocks to the nearest threat, infinite with none
	 */
	public static @Nullable String refuses(Carry carry, GroundRestPlace.@Nullable Observation at, double threat) {
		if (carry.to().passes(at)) {
			return "at its " + carry.to().place() + " already";
		}
		if (carry.threatWithin() != null && !(threat <= carry.threatWithin())) {
			return "no threat within " + carry.threatWithin() + " blocks, eats where it killed";
		}
		return null;
	}

	/** The search for the nearest place of its {@code carry} within its hunt's range of where it stands with its kill. */
	static PlaceSearch search(BlockPos from, double within, Predicate<BlockPos> passes) {
		return new PlaceSearch(from, within, LAYERS, LAYERS, List.of(new PlaceSearch.Pass(passes, pos -> true, pos -> true)));
	}

	/**
	 * The nearest block within {@code radius} (and {@code layers} up and down) of {@code from} that passes; null with none.
	 * It looks in one tick, so for a few blocks only.
	 */
	public static @Nullable BlockPos nearest(BlockPos from, int radius, int layers, Predicate<BlockPos> passes) {
		BlockPos best = null;
		double bestDistance = Double.POSITIVE_INFINITY;
		for (int dx = -radius; dx <= radius; dx++) {
			for (int dz = -radius; dz <= radius; dz++) {
				for (int dy = -layers; dy <= layers; dy++) {
					BlockPos pos = from.offset(dx, dy, dz);
					double d = pos.distSqr(from);
					if (d < bestDistance && d <= radius * radius && passes.test(pos)) {
						best = pos;
						bestDistance = d;
					}
				}
			}
		}
		return best;
	}

	/**
	 * Whether a kill it left is eaten from again: one more meal was allowed ({@code returns} of the plan is how many
	 * more than the first), it is hungry enough, and the kill lies within the hunt's reach.
	 *
	 * @param meals    meals eaten from it so far
	 * @param returns  the plan's {@code returns}
	 * @param hungry   the hunger above which it hunts (the plan's: {@code eat_kill} names none, so it is provisional)
	 * @param distance blocks to the kill
	 */
	public static boolean returns(int meals, int returns, double hunger, double hungry, double distance, double reach) {
		return meals <= returns && hunger > hungry && distance <= reach;
	}
}
