package brutalvanilla.lab;

import brutalvanilla.anim.Clip;
import brutalvanilla.kit.Needs;
import net.minecraft.world.entity.Entity;

/** What a {@link LabAnimal} asks of the routine that runs it, whichever of the kit's drivers that is. */
public interface LabRoutine {
	/** Makes the routine of one animal, as it takes over. */
	@FunctionalInterface
	interface Factory {
		LabRoutine create(LabAnimal animal, long seed);
	}

	void tick(long dayTime);

	void drives(double hunger, double tired, boolean pastimeDue);

	void restore(Needs needs);

	Needs needs();

	String behaviour();

	String reason();

	String gait();

	void stop();

	default void mark(String mark) {
	}

	/** A mark with the clip that passed it: an action, or a gesture over it. */
	default void mark(Clip clip, String mark) {
		mark(mark);
	}

	default void hear(String signal, Entity from) {
	}
}
