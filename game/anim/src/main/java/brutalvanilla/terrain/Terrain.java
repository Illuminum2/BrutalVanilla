package brutalvanilla.terrain;

/**
 * The blocks round an animal, as cheap to read as the game's own data allow: whoever decides something from the terrain
 * reads it here and keeps no copy, so there is nothing that can be out of date.
 *
 * <p>What is not loaded is {@link Stuff#SOLID}, up to the sky.
 */
public interface Terrain {
	/** What a block is to an animal's body. */
	enum Stuff {
		/** It can be in it. */
		OPEN,
		/** It stops a body, and carries one. */
		SOLID,
		WATER,
		/** It hurts: lava, fire, thorns. */
		HARM
	}

	Stuff at(int x, int y, int z);

	/** The height over the highest thing of a column that stops a body: ground, water, a crown, a roof. */
	int top(int x, int z);

	/** The same without leaves: the ground under a crown, but the trunk's top where it stands. */
	int ground(int x, int z);

	default boolean solid(int x, int y, int z) {
		return at(x, y, z) == Stuff.SOLID;
	}

	/** Whether what grows or stands there hides a small animal in it and lets it in: a bush, tall plants. */
	default boolean hides(int x, int y, int z) {
		return false;
	}

	/** Whether a solid block reaches higher than its own space, so that no step up gets onto it: a fence, a wall. */
	default boolean fence(int x, int y, int z) {
		return false;
	}

	/** Whether a solid block fills less than half its height, so that what stands on it counts as in it: a carpet, thin snow. */
	default boolean low(int x, int y, int z) {
		return false;
	}
}
