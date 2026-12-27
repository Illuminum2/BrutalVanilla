package brutalvanilla.kit;

import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * What the world offers a ground animal where it stands: the observations {@link GroundFood} and
 * {@link GroundRestPlace} decide from. The kit knows grass only, as which blocks are other food or make a place is not
 * settled (docs/behaviour/design.md, section 6). A mod that marks them passes its own to {@link GroundRoutine}. Nor does
 * it know a carcass, as no entity is one yet (#450): which are is the mod's to say through {@link #carcasses}.
 */
public interface GroundSite {
	/** The zone of an animal at no marked place. The routine waits out water, so it never asks there. */
	String GROUND = "ground";
	GroundSite GRASS = new GroundSite() {};

	/** The sources (style/sources.toml) at these feet. */
	default Set<String> food(Level level, BlockPos feet) {
		return level.getBlockState(feet.below()).is(Blocks.GRASS_BLOCK) ? Set.of("grass") : Set.of();
	}

	/**
	 * What it eats of the ground it stands on, for an animal that is known to take what is beside or above it with its mouth
	 * ({@link #foodAt}). A site that does not tell the two apart gives all it has at these feet.
	 */
	default Set<String> underfoot(Level level, BlockPos feet) {
		return food(level, feet);
	}

	/** The sources this block itself is: a plant, a trunk, leaves overhead. None by default. */
	default Set<String> foodAt(Level level, BlockPos block) {
		return Set.of();
	}

	/** Whether a stroll may lead to these feet. Whether it fits there and gets there is the navigation's to say. */
	default boolean walkable(Level level, BlockPos feet) {
		return level.getBlockState(feet.below()).is(Blocks.GRASS_BLOCK);
	}

	/** Whether a stroll that finds no {@link #walkable} ground may lead on from one place to these feet. */
	default boolean carries(Level level, BlockPos from, BlockPos feet) {
		return walkable(level, feet);
	}

	/**
	 * Blocks up or down from its own height that a stroll may lead. 0 keeps an animal on its plateau; a world with
	 * slopes needs more, or one that stands on a hillside has nowhere to go (#385). Its food and places are looked for
	 * twice as far up and down, and always two blocks.
	 */
	default int strollHeight() {
		return 0;
	}

	/**
	 * Ticks before an animal looks again for a food or place that a whole search did not find, as each looks at some 5000
	 * blocks, more with a {@link #strollHeight}. 0 looks again before every walk, so one set down beside it is found at once.
	 */
	default int searchPause() {
		return 0;
	}

	/** The marked place (style/places.toml) at these feet with the zone an animal at it is in, null with none. */
	default GroundRestPlace.@Nullable Observation place(Level level, BlockPos feet) {
		return null;
	}

	/**
	 * The carcasses within {@code within} blocks of {@code from}, each with an id that stays the same while it lies there,
	 * the zone it lies in and whose kill it is (#450); none by default. Those a site reports are
	 * nobody's kill with no hunter at them; a kill a hunter keeps is found through that hunter ({@link FoodSignal}).
	 */
	default List<PredatorFeedDriver.Seen> carcasses(Level level, Vec3 from, double within) {
		return List.of();
	}
}
