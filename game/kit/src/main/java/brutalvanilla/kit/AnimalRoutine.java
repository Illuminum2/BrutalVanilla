package brutalvanilla.kit;

import brutalvanilla.anim.Clip;
import net.minecraft.world.entity.Entity;

/** What a game asks of the routine that runs one animal, whichever of the kit's drivers that is. */
public interface AnimalRoutine {
	/** Makes the routine of one animal, as it takes over. */
	@FunctionalInterface
	interface Factory {
		AnimalRoutine create(AnimatedMob animal, long seed);
	}

	void tick(long dayTime);

	/** {@code pastimeDue}: also what it does for its own sake; a driver without such a clock ignores it. */
	void drives(double hunger, double tired, boolean pastimeDue);

	/** How fast it gets hungry and tired; {@link NeedRates#LAB} until told. */
	void rates(NeedRates rates);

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
