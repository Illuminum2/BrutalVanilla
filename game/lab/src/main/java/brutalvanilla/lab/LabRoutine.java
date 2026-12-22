package brutalvanilla.lab;

import brutalvanilla.kit.AnimalRoutine;

/** The {@link AnimalRoutine} of a {@link LabAnimal}. */
public interface LabRoutine {
	/** Makes the routine of one animal, as it takes over. Only a lab animal's: it asks that for the scene's season. */
	@FunctionalInterface
	interface Factory {
		AnimalRoutine create(LabAnimal animal, long seed);
	}
}
