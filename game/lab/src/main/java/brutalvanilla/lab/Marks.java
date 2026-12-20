package brutalvanilla.lab;

import brutalvanilla.kit.GroundRestPlace;
import brutalvanilla.kit.GroundSite;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/**
 * The lab's stand-ins for food and places: a carpet on the grass marks it, as the wolf stands in for a threat. They say
 * nothing about which blocks will be browse, fruit or a ledge in the game. {@code tools/lab.py} knows them as stage
 * pieces; keep the two in step.
 *
 * <p>A burrow or den is only its entrance (the owner's decision on #375): the animal sleeps visibly on the mark, while
 * the observation reports the {@code burrow} zone, as if it were inside. A roost lies on a block, as it is off the
 * ground ({@link Stage}).
 */
final class Marks implements GroundSite {
	static final GroundSite SITE = new Marks();
	/** By source (style/sources.toml) or place (style/places.toml). */
	static final Map<String, Block> BLOCKS = Map.of("browse", Blocks.CARPET.green(), "fruit", Blocks.CARPET.red(),
			"roots", Blocks.CARPET.yellow(), "insects", Blocks.CARPET.black(), "seeds", Blocks.CARPET.orange(),
			"ledge", Blocks.CARPET.gray(), "cover", Blocks.CARPET.blue(), "burrow", Blocks.CARPET.brown(),
			"den", Blocks.CARPET.white(), "roost", Blocks.CARPET.purple());
	/** The zone of each marked place, as style/places.toml gives it. */
	private static final Map<String, String> PLACES = Map.of("ledge", "cliff", "cover", "ground", "burrow", "burrow",
			"den", "burrow", "roost", "perch");

	private Marks() {
	}

	@Override
	public Set<String> food(Level level, BlockPos feet) {
		Set<String> food = new HashSet<>(GroundSite.super.food(level, feet));
		String mark = mark(level, feet);
		if (mark != null && !PLACES.containsKey(mark)) {
			food.add(mark);
		}
		return food;
	}

	@Override
	public GroundRestPlace.@Nullable Observation place(Level level, BlockPos feet) {
		String mark = mark(level, feet);
		return mark != null && PLACES.containsKey(mark) ? new GroundRestPlace.Observation(mark, PLACES.get(mark)) : null;
	}

	private static @Nullable String mark(Level level, BlockPos feet) {
		BlockState state = level.getBlockState(feet);
		return BLOCKS.entrySet().stream().filter(e -> state.is(e.getValue())).map(Map.Entry::getKey).findFirst()
				.orElse(null);
	}
}
