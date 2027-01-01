package brutalvanilla.kit;

import java.util.Comparator;
import java.util.function.BiFunction;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** The kit's drivers as {@link AnimalRoutine}s, one factory for each kind of plan the generator writes. */
public final class AnimalRoutines {
	/** Blocks across and up or down that a flier's marked rest place is looked for when it starts. */
	private static final int HOME_ACROSS = 16, HOME_UP = 8;

	private AnimalRoutines() {
	}

	/**
	 * What a mod tells its animals of its world.
	 *
	 * @param prey what a hunter's diet asks of an entity (#450), null for one no diet names
	 * @param season the season an animal is told at a place, null where it is unknown
	 * @param rates how fast its animals get hungry and tired
	 */
	public record World(GroundSite site, Function<LivingEntity, HuntRoutine.@Nullable Profile> prey,
			BiFunction<AnimatedMob, BlockPos, GroundSeason.@Nullable Season> season, NeedRates rates) {
		/** A world with the lab's rates. */
		public World(GroundSite site, Function<LivingEntity, HuntRoutine.@Nullable Profile> prey,
				BiFunction<AnimatedMob, BlockPos, GroundSeason.@Nullable Season> season) {
			this(site, prey, season, NeedRates.LAB);
		}

		private AnimalRoutine.Factory rated(AnimalRoutine.Factory routines) {
			return (animal, seed) -> {
				AnimalRoutine routine = routines.create(animal, seed);
				routine.rates(rates);
				return routine;
			};
		}
	}

	public static AnimalRoutine.Factory ground(World world, GroundPlan plan) {
		AnimalRoutine.Factory grown = (animal, seed) -> {
			GroundRoutine routine = new GroundRoutine(plan, animal, world.site(), world.prey()::apply, seed);
			routine.seasons(place -> world.season().apply(animal, place));
			return routine;
		};
		boolean waterYoung = plan.young() != null && !plan.young().stayIn().isEmpty();
		var rated = world.rated((animal, seed) -> waterYoung && animal.isYoung()
				? new WaterYoung(plan, animal, world.site(), seed, () -> grown.create(animal, seed))
				: grown.create(animal, seed));
		return GroundMovement.active(plan) == null ? rated : new GroundFactory(rated, plan, waterYoung);
	}

	/** Retain the active plan for checking a saved posture without starting a routine or touching its world. */
	private record GroundFactory(AnimalRoutine.Factory rated, GroundPlan plan, boolean waterYoung) implements AnimalRoutine.Factory {
		@Override
		public AnimalRoutine create(AnimatedMob animal, long seed) {
			return rated.create(animal, seed);
		}
	}

	static @Nullable String restClip(AnimatedMob animal, AnimalRoutine.@Nullable Factory factory) {
		return factory instanceof GroundFactory ground && !(ground.waterYoung && animal.isYoung())
				? ground.plan.rest().action().clip() : null;
	}

	public static AnimalRoutine.Factory swim(World world, SwimRoutine swim, GroundTime.Gate window, float speed,
			SwimThreats.@Nullable Plan threats) {
		return swim(world, swim, window, speed, threats, null);
	}

	/** A swimmer with its hunt from the water (the crocodile's), null for none. */
	public static AnimalRoutine.Factory swim(World world, SwimRoutine swim, GroundTime.Gate window, float speed,
			SwimThreats.@Nullable Plan threats, WaterHuntDriver.@Nullable Plan hunt) {
		return world.rated((animal, seed) -> {
			SwimDriver driver = new SwimDriver(swim, window, speed, threats, hunt, world.prey()::apply, animal,
					world.site(), seed);
			driver.seasons(place -> world.season().apply(animal, place));
			return driver;
		});
	}

	public static AnimalRoutine.Factory flight(World world, FlightDriver.Plan plan) {
		return world.rated((animal, seed) -> new FlightDriver(plan, animal, home(world.site(), animal, plan.home()),
				(level, from, within) -> carcass(world.site(), level, from, within), world.prey()::apply, world.site(),
				seed));
	}

	public static AnimalRoutine.Factory flit(World world, FlitDriver.Plan plan) {
		String place = plan.routine().rest().at();
		return world.rated((animal, seed) -> new FlitDriver(plan, animal, home(world.site(), animal, place),
				pos -> marked(world.site(), animal, pos, place), seed));
	}

	public static AnimalRoutine.Factory climb(World world, ClimbRoutine routine) {
		return world.rated((animal, seed) -> new ClimbDriver(routine, animal, world.site(), seed));
	}

	/** The nearest mark of its rest place, or where it stands with none round it. */
	private static BlockPos home(GroundSite site, AnimatedMob animal, String place) {
		// Loaded in the air, it looks from the ground under it.
		BlockPos feet = animal.isNoGravity() && !place.equals("roost") ? animal.level().getHeightmapPos(
				Heightmap.Types.MOTION_BLOCKING, animal.blockPosition()) : animal.blockPosition();
		return BlockPos.betweenClosedStream(feet.offset(-HOME_ACROSS, -HOME_UP, -HOME_ACROSS),
				feet.offset(HOME_ACROSS, HOME_UP, HOME_ACROSS)).filter(pos -> marked(site, animal, pos, place))
				.map(BlockPos::immutable).min(Comparator.comparingDouble(pos -> pos.distSqr(feet))).orElse(feet);
	}

	private static boolean marked(GroundSite site, AnimatedMob animal, BlockPos pos, String place) {
		GroundRestPlace.Observation seen = site.place(animal.level(), pos);
		return seen != null && seen.place().equals(place);
	}

	/**
	 * The nearest of the site's carcasses, seen from the ground under {@code from} so a soaring bird finds it. shortcut:
	 * one far below the ground under it, as beside a cliff, is not seen.
	 */
	private static @Nullable Vec3 carcass(GroundSite site, Level level, Vec3 from, double within) {
		BlockPos under = BlockPos.containing(from);
		int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING, under.getX(), under.getZ());
		// Below a crown or a roof, from where it is.
		Vec3 ground = new Vec3(from.x, Math.min(top, from.y), from.z);
		return site.carcasses(level, ground, within).stream().map(seen -> new Vec3(seen.x(), seen.y(), seen.z()))
				.min(Comparator.comparingDouble(from::distanceToSqr)).orElse(null);
	}
}
