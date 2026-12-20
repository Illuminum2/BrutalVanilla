package brutalvanilla.kit;

import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import org.jspecify.annotations.Nullable;

/**
 * What the world offers a ground animal where it stands: the observations {@link GroundFood} and
 * {@link GroundRestPlace} decide from. The kit knows grass only, as which blocks are other food or make a place is not
 * settled (docs/behaviour/design.md, section 6). A mod that marks them passes its own to {@link GroundRoutine}.
 */
public interface GroundSite {
	/** The zone of an animal at no marked place. The routine waits out water, so it never asks there. */
	String GROUND = "ground";
	GroundSite GRASS = new GroundSite() {};

	/** The sources (style/sources.toml) at these feet. */
	default Set<String> food(Level level, BlockPos feet) {
		return level.getBlockState(feet.below()).is(Blocks.GRASS_BLOCK) ? Set.of("grass") : Set.of();
	}

	/** The marked place (style/places.toml) at these feet with the zone an animal at it is in, null with none. */
	default GroundRestPlace.@Nullable Observation place(Level level, BlockPos feet) {
		return null;
	}
}
