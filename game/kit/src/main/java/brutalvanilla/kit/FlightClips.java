package brutalvanilla.kit;

/** The clips a flight plays on the ground: to take off, land and skid, each if the animal has it. */
final class FlightClips {
	private static final String TAKE_OFF = "take_off", LAND = "land", SKID = "skid";
	/** The mark of {@code take_off} at which its feet leave the ground, and of {@code land} at which they touch it. */
	private static final String LEAVE = "leave", TOUCH = "touch";
	/** The mark of {@code skid} at which it has come to rest, and the seconds that takes it without that clip. */
	private static final String STOP = "stop";
	private static final float STOPS = 0.6F;

	private final AnimatedMob mob;

	FlightClips(AnimatedMob mob) {
		this.mob = mob;
	}

	/** @param push at most how many seconds it takes to leave the ground */
	void takeOff(float push) {
		if (!has(TAKE_OFF)) {
			return;
		}
		float leaves = mark(TAKE_OFF, LEAVE, 0);
		if (leaves > push) {
			mob.playFrom(TAKE_OFF, leaves - push);
		} else {
			mob.play(TAKE_OFF);
		}
	}

	/** Whether the clip of the take-off still plays. */
	boolean takingOff() {
		return mob.action() != null && mob.action().name().equals(TAKE_OFF);
	}

	/** Whether the take-off that plays is at the mark where its feet leave the ground. */
	boolean leaves() {
		return mob.actionState().playTime(mob.level().getGameTime() * Wings.TICK) >= mark(TAKE_OFF, LEAVE, 0);
	}

	/** Lands, from the moment its feet touch the ground. */
	void land() {
		if (has(LAND)) {
			mob.playFrom(LAND, mark(LAND, TOUCH, 0));
		}
	}

	/** Its feet meet the ground at speed. Says how many seconds it slides from there. */
	float skid() {
		if (!has(SKID)) {
			land();
			return STOPS;
		}
		mob.playFrom(SKID, 0);
		return mark(SKID, STOP, STOPS);
	}

	private boolean has(String clip) {
		return mob.rig().clips().stream().anyMatch(c -> c.name().equals(clip));
	}

	private float mark(String clip, String name, float without) {
		return mob.rig().clip(clip).marks().getOrDefault(name, without);
	}
}
