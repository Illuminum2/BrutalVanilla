package brutalvanilla.lab;

import brutalvanilla.kit.AnimatedMob;
import brutalvanilla.kit.GroundPlan;
import brutalvanilla.kit.GroundRoutine;
import brutalvanilla.kit.GroundTime.Gate;
import brutalvanilla.kit.Needs;
import brutalvanilla.kit.SwimDriver;
import brutalvanilla.kit.SwimRoutine;
import net.minecraft.world.entity.Entity;

/** What a {@link LabAnimal} runs: a ground animal's routine or a swimmer's (#448), each as its plan compiles to. */
public interface LabRoutine {
	/** Makes an animal's routine when it first runs by itself; the same seed gives the same choices. */
	interface Factory {
		LabRoutine create(AnimatedMob mob, long seed);
	}

	void tick(long dayTime);

	void stop();

	Needs needs();

	void restore(Needs needs);

	/** Sets the drives; {@code pastimeDue} counts only for a routine with a pastime. */
	void drives(double hunger, double tired, boolean pastimeDue);

	String behaviour();

	String reason();

	String gait();

	/** A mark of the action under way. */
	default void mark(String mark) {
	}

	/** A signal of another animal. */
	default void hear(String signal, Entity from) {
	}

	static Factory ground(GroundPlan plan) {
		return (mob, seed) -> {
			var routine = new GroundRoutine(plan, mob, Marks.SITE, seed);
			return new LabRoutine() {
				@Override
				public void tick(long dayTime) {
					routine.tick(dayTime);
				}

				@Override
				public void stop() {
					routine.stop();
				}

				@Override
				public Needs needs() {
					return routine.needs();
				}

				@Override
				public void restore(Needs needs) {
					routine.restore(needs);
				}

				@Override
				public void drives(double hunger, double tired, boolean pastimeDue) {
					routine.drives(hunger, tired, pastimeDue);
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
				public void mark(String mark) {
					routine.mark(mark);
				}

				@Override
				public void hear(String signal, Entity from) {
					routine.hear(signal, from);
				}
			};
		};
	}

	/** A swimmer has no pastime and answers no signal yet ({@link SwimDriver}'s deferred list). */
	static Factory swimmer(SwimRoutine plan, Gate window, float speed) {
		return (mob, seed) -> {
			var driver = new SwimDriver(plan, window, speed, mob, Marks.SITE, seed);
			return new LabRoutine() {
				@Override
				public void tick(long dayTime) {
					driver.tick(dayTime);
				}

				@Override
				public void stop() {
					driver.stop();
				}

				@Override
				public Needs needs() {
					return driver.needs();
				}

				@Override
				public void restore(Needs needs) {
					driver.restore(needs);
				}

				@Override
				public void drives(double hunger, double tired, boolean pastimeDue) {
					driver.drives(hunger, tired);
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
			};
		};
	}
}
