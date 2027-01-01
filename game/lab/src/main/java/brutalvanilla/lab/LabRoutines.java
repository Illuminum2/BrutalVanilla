package brutalvanilla.lab;

import brutalvanilla.kit.AnimalRoutine;
import brutalvanilla.kit.AnimalRoutines;
import brutalvanilla.kit.ClimbRoutine;
import brutalvanilla.kit.FlightDriver;
import brutalvanilla.kit.FlitDriver;
import brutalvanilla.kit.GroundPlan;
import brutalvanilla.kit.GroundTime;
import brutalvanilla.kit.HuntRoutine;
import brutalvanilla.kit.SwimRoutine;
import brutalvanilla.kit.SwimThreats;
import brutalvanilla.kit.WaterHuntDriver;
import brutalvanilla.lab.gen.PreyProfiles;
import net.minecraft.world.entity.LivingEntity;
import org.jspecify.annotations.Nullable;

/** The kit's {@link AnimalRoutines} in the lab's world: its {@link Marks}, its own animals as prey, its seasons. */
final class LabRoutines {
	private static final AnimalRoutines.World WORLD = world(Marks.SITE), GAME = world(Marks.HILLS);

	private LabRoutines() {
	}

	private static AnimalRoutines.World world(Marks site) {
		return new AnimalRoutines.World(site, LabRoutines::prey, (animal, place) -> ((LabAnimal) animal).season(place));
	}

	static LabRoutine.Factory ground(GroundPlan plan) {
		return new Ground(AnimalRoutines.ground(WORLD, plan), AnimalRoutines.ground(GAME, plan));
	}

	record Ground(AnimalRoutine.Factory lab, AnimalRoutine.Factory game) implements LabRoutine.Factory {
		@Override
		public AnimalRoutine create(LabAnimal animal, long seed) {
			return (animal.isInGame() ? game : lab).create(animal, seed);
		}
	}

	static LabRoutine.Factory swim(SwimRoutine swim, GroundTime.Gate window, float speed,
			SwimThreats.@Nullable Plan threats) {
		return swim(swim, window, speed, threats, null);
	}

	/** A swimmer with its hunt from the water (the crocodile's), null for none; its prey are the lab's species. */
	static LabRoutine.Factory swim(SwimRoutine swim, GroundTime.Gate window, float speed,
			SwimThreats.@Nullable Plan threats, WaterHuntDriver.@Nullable Plan hunt) {
		return AnimalRoutines.swim(WORLD, swim, window, speed, threats, hunt)::create;
	}

	static LabRoutine.Factory flight(FlightDriver.Plan plan) {
		return AnimalRoutines.flight(WORLD, plan)::create;
	}

	static LabRoutine.Factory flit(FlitDriver.Plan plan) {
		return AnimalRoutines.flit(WORLD, plan)::create;
	}

	/** What a hunter's diet asks of one of the lab's own animals; null for any other, such as a stand-in wolf or sheep. */
	private static HuntRoutine.@Nullable Profile prey(LivingEntity other) {
		return other instanceof LabAnimal animal ? PreyProfiles.of(animal.name(), animal.form()) : null;
	}

	static LabRoutine.Factory climb(ClimbRoutine routine) {
		return AnimalRoutines.climb(WORLD, routine)::create;
	}
}
