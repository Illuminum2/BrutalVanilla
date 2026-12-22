package brutalvanilla.lab;

import brutalvanilla.anim.Clip;
import brutalvanilla.kit.ClimbDriver;
import brutalvanilla.kit.ClimbRoutine;
import brutalvanilla.kit.FlightDriver;
import brutalvanilla.kit.FlitDriver;
import brutalvanilla.kit.GroundPlan;
import brutalvanilla.kit.GroundRestPlace;
import brutalvanilla.kit.GroundRoutine;
import brutalvanilla.kit.GroundTime;
import brutalvanilla.kit.HuntRoutine;
import brutalvanilla.kit.Needs;
import brutalvanilla.kit.SwimDriver;
import brutalvanilla.kit.SwimRoutine;
import brutalvanilla.kit.SwimThreats;
import brutalvanilla.kit.WaterHuntDriver;
import brutalvanilla.lab.gen.PreyProfiles;
import java.util.Comparator;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** The kit's drivers as {@link LabRoutine}s, one factory for each kind of plan the generator writes. */
final class LabRoutines {
	/** Blocks across and up or down that a flier's marked rest place is looked for when it starts. */
	private static final int HOME_ACROSS = 16, HOME_UP = 8;

	private LabRoutines() {
	}

	static LabRoutine.Factory ground(GroundPlan plan) {
		return (animal, seed) -> {
			GroundRoutine routine = new GroundRoutine(plan, animal, Marks.SITE, LabRoutines::prey, seed);
			routine.seasons(animal::season);
			return new LabRoutine() {
				@Override
				public void tick(long dayTime) {
					routine.tick(dayTime);
				}

				@Override
				public void drives(double hunger, double tired, boolean pastimeDue) {
					routine.drives(hunger, tired, pastimeDue);
				}

				@Override
				public void restore(Needs needs) {
					routine.restore(needs);
				}

				@Override
				public Needs needs() {
					return routine.needs();
				}

				@Override
				public String behaviour() {
					return routine.behaviour();
				}

				@Override
				public String reason() {
					return routine.reason();
				}

				@Override
				public String gait() {
					return routine.gait();
				}

				@Override
				public void stop() {
					routine.stop();
				}

				@Override
				public void mark(Clip clip, String mark) {
					routine.mark(clip, mark);
				}

				@Override
				public void hear(String signal, Entity from) {
					routine.hear(signal, from);
				}
			};
		};
	}

	static LabRoutine.Factory swim(SwimRoutine swim, GroundTime.Gate window, float speed,
			SwimThreats.@Nullable Plan threats) {
		return swim(swim, window, speed, threats, null);
	}

	/** A swimmer with its hunt from the water (the crocodile's), null for none; its prey are the lab's species. */
	static LabRoutine.Factory swim(SwimRoutine swim, GroundTime.Gate window, float speed,
			SwimThreats.@Nullable Plan threats, WaterHuntDriver.@Nullable Plan hunt) {
		return (animal, seed) -> {
			SwimDriver driver = new SwimDriver(swim, window, speed, threats, hunt, LabRoutines::prey, animal, Marks.SITE,
					seed);
			driver.seasons(animal::season);
			return new LabRoutine() {
				@Override
				public void mark(String mark) {
					driver.mark(mark);
				}

				@Override
				public void hear(String signal, Entity from) {
					driver.hear(signal, from);
				}

				@Override
				public void tick(long dayTime) {
					driver.tick(dayTime);
				}

				@Override
				public void drives(double hunger, double tired, boolean pastimeDue) {
					driver.drives(hunger, tired, pastimeDue);
				}

				@Override
				public void restore(Needs needs) {
					driver.restore(needs);
				}

				@Override
				public Needs needs() {
					return driver.needs();
				}

				@Override
				public String behaviour() {
					return driver.behaviour();
				}

				@Override
				public String reason() {
					return driver.reason();
				}

				@Override
				public String gait() {
					return driver.gait();
				}

				@Override
				public void stop() {
					driver.stop();
				}
			};
		};
	}

	static LabRoutine.Factory flight(FlightDriver.Plan plan) {
		return (animal, seed) -> {
			FlightDriver driver = new FlightDriver(plan, animal, home(animal, plan.home()), LabRoutines::carcass,
					LabRoutines::prey, Marks.SITE, seed);
			return new LabRoutine() {
				@Override
				public void mark(String mark) {
					driver.mark(mark);
				}

				@Override
				public void hear(String signal, Entity from) {
					driver.hear(signal, from);
				}

				@Override
				public void tick(long dayTime) {
					driver.tick(dayTime);
				}

				@Override
				public void drives(double hunger, double tired, boolean pastimeDue) {
					driver.drives(hunger, tired);
				}

				@Override
				public void restore(Needs needs) {
					driver.restore(needs);
				}

				@Override
				public Needs needs() {
					return driver.needs();
				}

				@Override
				public String behaviour() {
					return driver.behaviour();
				}

				@Override
				public String reason() {
					return driver.reason();
				}

				@Override
				public String gait() {
					return driver.gait();
				}

				@Override
				public void stop() {
					driver.stop();
				}
			};
		};
	}

	static LabRoutine.Factory flit(FlitDriver.Plan plan) {
		return (animal, seed) -> {
			FlitDriver driver = new FlitDriver(plan, animal, home(animal, plan.routine().rest().at()), seed);
			return new LabRoutine() {
				@Override
				public void hear(String signal, Entity from) {
					driver.hear(signal, from);
				}

				@Override
				public void tick(long dayTime) {
					driver.tick(dayTime);
				}

				@Override
				public void drives(double hunger, double tired, boolean pastimeDue) {
					driver.drives(hunger, tired);
				}

				@Override
				public void restore(Needs needs) {
					driver.restore(needs);
				}

				@Override
				public Needs needs() {
					return driver.needs();
				}

				@Override
				public String behaviour() {
					return driver.behaviour();
				}

				@Override
				public String reason() {
					return driver.reason();
				}

				@Override
				public String gait() {
					return driver.gait();
				}

				@Override
				public void stop() {
					driver.stop();
				}
			};
		};
	}

	/** What a hunter's diet asks of one of the lab's own animals; null for any other, such as a stand-in wolf or sheep. */
	private static HuntRoutine.@Nullable Profile prey(LivingEntity other) {
		return other instanceof LabAnimal animal ? PreyProfiles.of(animal.name(), animal.form()) : null;
	}

	static LabRoutine.Factory climb(ClimbRoutine routine) {
		return (animal, seed) -> {
			ClimbDriver driver = new ClimbDriver(routine, animal, Marks.SITE, seed);
			return new LabRoutine() {
				@Override
				public void mark(String mark) {
					driver.mark(mark);
				}

				@Override
				public void tick(long dayTime) {
					driver.tick(dayTime);
				}

				@Override
				public void drives(double hunger, double tired, boolean pastimeDue) {
					driver.drives(hunger, tired, pastimeDue);
				}

				@Override
				public void restore(Needs needs) {
					driver.restore(needs);
				}

				@Override
				public Needs needs() {
					return driver.needs();
				}

				@Override
				public String behaviour() {
					return driver.behaviour();
				}

				@Override
				public String reason() {
					return driver.reason();
				}

				@Override
				public String gait() {
					return driver.gait();
				}

				@Override
				public void stop() {
					driver.stop();
				}
			};
		};
	}

	/** The nearest mark of its rest place, or where it stands with none round it. */
	private static BlockPos home(LabAnimal animal, String place) {
		// Loaded in the air, it looks from the ground under it.
		BlockPos feet = animal.isNoGravity() && !place.equals("roost") ? animal.level().getHeightmapPos(
				Heightmap.Types.MOTION_BLOCKING, animal.blockPosition()) : animal.blockPosition();
		return BlockPos.betweenClosedStream(feet.offset(-HOME_ACROSS, -HOME_UP, -HOME_ACROSS),
				feet.offset(HOME_ACROSS, HOME_UP, HOME_ACROSS)).filter(pos -> {
			GroundRestPlace.Observation seen = Marks.SITE.place(animal.level(), pos);
			return seen != null && seen.place().equals(place);
		}).map(BlockPos::immutable).min(Comparator.comparingDouble(pos -> pos.distSqr(feet))).orElse(feet);
	}

	/**
	 * The nearest of the lab's carcasses, seen from the ground under {@code from} so a soaring bird finds it. shortcut:
	 * one far below the ground under it, as beside a cliff, is not seen.
	 */
	private static @Nullable Vec3 carcass(Level level, Vec3 from, double within) {
		BlockPos under = BlockPos.containing(from);
		Vec3 ground = new Vec3(from.x, level.getHeight(Heightmap.Types.MOTION_BLOCKING, under.getX(), under.getZ()),
				from.z);
		return Marks.SITE.carcasses(level, ground, within).stream().map(seen -> new Vec3(seen.x(), seen.y(), seen.z()))
				.min(Comparator.comparingDouble(from::distanceToSqr)).orElse(null);
	}
}
