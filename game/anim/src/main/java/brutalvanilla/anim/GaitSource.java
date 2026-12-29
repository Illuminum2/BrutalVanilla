package brutalvanilla.anim;

/**
 * What gives an animal's gaits their weights and the time each plays at: the {@link AnimPlayer} asks it every frame and
 * does the rest (claims, blocks, crossfades). On land and in water the speed decides ({@link SpeedGaits}); a way of
 * moving that knows better, such as flight from its model, brings a source of its own ({@link AnimPlayer#moveBy(GaitSource)}).
 *
 * <p>Clips are given by their index in the player's {@link AnimRig}.
 */
public interface GaitSource {
	/**
	 * Moves on to a frame, before the weights and times are asked for.
	 *
	 * @param now current time in seconds
	 * @param dt seconds since the last frame, infinite on the first
	 * @param distance blocks the entity has walked (any origin)
	 * @param speed its speed in blocks per second
	 */
	void advance(double now, float dt, double distance, float speed);

	/**
	 * Weight of a gait or a trim in this frame, 0 to 1. The gaits' weights sum to at most 1, the rest being the stand;
	 * trims come on top.
	 */
	float weight(int clip);

	/** Clip time in seconds a gait or trim plays at in this frame. */
	float time(int clip);
}
