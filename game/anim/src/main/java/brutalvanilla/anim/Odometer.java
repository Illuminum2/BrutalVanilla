package brutalvanilla.anim;

/**
 * Distance an entity has walked and its speed, for the gaits' distance clocks. Stepped once per tick with the
 * distance moved in that tick; read between ticks with the partial tick. Vanilla's walk animation position is no
 * good for this: its speed is capped at 1 (0.25 blocks per tick, 5 blocks per second), so its position stops
 * following the distance above that. The speed is smoothed as vanilla smooths its walk speed. A tick's distance above
 * {@link #CAP} is not walking (a teleport, a mount's jump, a server correction): that tick counts as none, and the
 * speed is kept.
 */
public final class Odometer {
	/** Share of the gap to the tick's speed closed each tick while it rises (vanilla's walk animation uses 0.4)... */
	private static final float RISE = 0.4F;
	/** ...and while it falls: faster, so the gait is down within a quarter second of the mob stopping. */
	private static final float FALL = 0.6F;
	/** Blocks per tick above which a tick's distance is ignored: 20 blocks per second, beyond any gait. */
	public static final float CAP = 1.0F;
	private double distance;
	private double distanceOld;
	private float speed;
	private float speedOld;
	private boolean stepped;

	/** Advances one tick in which the entity moved {@code blocks}. */
	public void step(float blocks) {
		distanceOld = distance;
		speedOld = speed;
		if (blocks <= CAP) {
			distance += blocks;
			// The first tick sets the speed: a viewer that starts tracking a moving mob has no history to smooth.
			speed = stepped ? speed + (blocks - speed) * (blocks > speed ? RISE : FALL) : blocks;
			stepped = true;
		}
	}

	/** Blocks walked, between the last two ticks by {@code partialTick}. */
	public double distance(float partialTick) {
		return distanceOld + (distance - distanceOld) * partialTick;
	}

	/** Smoothed speed in blocks per tick, between the last two ticks by {@code partialTick}. */
	public float speed(float partialTick) {
		return speedOld + (speed - speedOld) * partialTick;
	}
}
