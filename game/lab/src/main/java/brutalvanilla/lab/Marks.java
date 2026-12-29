package brutalvanilla.lab;

import brutalvanilla.kit.Carcass;
import brutalvanilla.kit.GroundRestPlace;
import brutalvanilla.kit.GroundSite;
import brutalvanilla.kit.PredatorFeedDriver;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * The lab's stand-ins for food and places: a carpet on the grass marks it, as the wolf stands in for a threat. They say
 * nothing about which blocks will be browse, fruit or a ledge in the game. {@code tools/lab.py} knows them as stage
 * pieces; keep the two in step.
 *
 * <p>A burrow or den is only its entrance (the owner's decision on #375): the animal sleeps visibly on the mark, while
 * the observation reports the {@code burrow} zone, as if it were inside. A roost lies on a block, as it is off the
 * ground ({@link Stage}).
 *
 * <p>Carrion is neither food at the feet nor a place: each of its carpets is one carcass, seen from a distance through
 * {@link #carcasses}, as the agreement on #450 has it.
 */
public final class Marks implements GroundSite {
	/** The lab's pad and plateaus. */
	public static final Marks SITE = new Marks(0, 0);
	/** The same marks on ground with slopes, strolled on and searched as AOA has its animals do. */
	static final Marks HILLS = new Marks(3, 200);
	/** By source (style/sources.toml) or place (style/places.toml). */
	static final Map<String, Block> BLOCKS = Map.ofEntries(Map.entry("browse", Blocks.CARPET.green()),
			Map.entry("fruit", Blocks.CARPET.red()),
			Map.entry("roots", Blocks.CARPET.yellow()),
			Map.entry("insects", Blocks.CARPET.black()),
			Map.entry("seeds", Blocks.CARPET.orange()),
			Map.entry("ledge", Blocks.CARPET.gray()),
			Map.entry("cover", Blocks.CARPET.blue()),
			Map.entry("burrow", Blocks.CARPET.brown()),
			Map.entry("den", Blocks.CARPET.white()),
			Map.entry("roost", Blocks.CARPET.purple()),
			Map.entry("bank", Blocks.CARPET.cyan()),
			Map.entry("tree", Blocks.CARPET.lightGray()),
			Map.entry("carrion", Blocks.CARPET.pink()));
	/**
	 * Food in water: it would wash a carpet away, so wool on the floor marks it (#448). Fish swim, so {@link #CATCH} is
	 * in the whole column above it; the rest lies on the floor.
	 */
	static final Map<String, Block> FLOORS = Map.of("seagrass", Blocks.WOOL.lime(), "water_catch",
			Blocks.WOOL.lightBlue(), "shellfish", Blocks.WOOL.magenta(), "insects", Blocks.WOOL.black(),
			"water_plants", Blocks.WOOL.green());
	private static final String CARRION = "carrion", CATCH = "water_catch";
	/** Blocks above and below the feet a carcass is looked for: a roost's height, the highest a mark lies. */
	private static final int LAYERS = 2;
	/** The zone of each marked place, as style/places.toml gives it. */
	private static final Map<String, String> PLACES = Map.of("ledge", "cliff", "cover", "ground", "burrow", "burrow",
			"den", "burrow", "roost", "perch", "bank", "ground", "tree", "ground");

	private final int strollHeight, searchPause;

	private Marks(int strollHeight, int searchPause) {
		this.strollHeight = strollHeight;
		this.searchPause = searchPause;
	}

	@Override
	public int strollHeight() {
		return strollHeight;
	}

	@Override
	public int searchPause() {
		return searchPause;
	}

	@Override
	public Set<String> food(Level level, BlockPos feet) {
		Set<String> food = new HashSet<>(GroundSite.super.food(level, feet));
		String mark = mark(level, feet);
		if (mark != null && !PLACES.containsKey(mark) && !mark.equals(CARRION)) {
			food.add(mark);
		}
		BlockPos floor = feet;
		while (level.getFluidState(floor).is(FluidTags.WATER)) {
			floor = floor.below();
		}
		if (!floor.equals(feet)) {
			String sunk = named(FLOORS, level.getBlockState(floor));
			if (sunk != null && (sunk.equals(CATCH) || floor.equals(feet.below()))) {
				food.add(sunk);
			}
		}
		return food;
	}

	/** Leaves and trunks are what they are in the game; all other food is a mark at the feet. */
	@Override
	public Set<String> foodAt(Level level, BlockPos block) {
		BlockState state = level.getBlockState(block);
		return state.is(BlockTags.LEAVES) ? Set.of("browse") : state.is(BlockTags.LOGS) ? Set.of("wood") : Set.of();
	}

	@Override
	public GroundRestPlace.@Nullable Observation place(Level level, BlockPos feet) {
		String mark = mark(level, feet);
		return mark != null && PLACES.containsKey(mark) ? new GroundRestPlace.Observation(mark, PLACES.get(mark)) : null;
	}

	/**
	 * The carcasses within {@code within} blocks of {@code from}: one per carrion carpet, its id from where it lies, and
	 * the bodies of kills that no hunter keeps, all in the ground zone, nobody's kill and with no hunter at it (#450).
	 */
	public List<PredatorFeedDriver.Seen> carcasses(Level level, Vec3 from, double within) {
		List<PredatorFeedDriver.Seen> seen = new ArrayList<>(Carcass.free(level, from, within, at -> GROUND));
		// shortcut: the lab pad is flat, so only its width and the layers a mark can lie on are searched, not a cube of
		// the reach (99 ms a tick at 32 blocks); a carcass off the pad needs an entity or a level index instead.
		int reach = Math.min((int) Math.ceil(within), 2 * Stage.HALF);
		BlockPos centre = BlockPos.containing(from);
		for (BlockPos pos : BlockPos.betweenClosed(centre.offset(-reach, -LAYERS, -reach), centre.offset(reach, LAYERS,
				reach))) {
			Vec3 at = Vec3.atBottomCenterOf(pos);
			// One block asked, not every mark: a search looks at thousands.
			if (level.getBlockState(pos).is(BLOCKS.get(CARRION)) && at.distanceTo(from) <= within) {
				seen.add(new PredatorFeedDriver.Seen(Long.hashCode(pos.asLong()), at.x, at.y, at.z, GROUND, false,
						false));
			}
		}
		return seen;
	}

	private static @Nullable String mark(Level level, BlockPos feet) {
		return named(BLOCKS, level.getBlockState(feet));
	}

	private static @Nullable String named(Map<String, Block> blocks, BlockState state) {
		return blocks.entrySet().stream().filter(e -> state.is(e.getValue())).map(Map.Entry::getKey).findFirst()
				.orElse(null);
	}
}
