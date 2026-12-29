package brutalvanilla.kit;

import org.jspecify.annotations.Nullable;

/**
 * The place a rest behaviour requires ({@code behaviours.<rest>.at}, #378): whether what the mob observes now meets
 * it. It only judges an observation and never moves the mob. It is separate from tiredness and time
 * ({@link GroundPlan#choose}): rest may start only when both pass. {@link GroundRoutine} asks when it scores rest and
 * until the sleep starts. When rest is due elsewhere, the routine also asks it of the blocks around to find the nearest
 * such place in its wander's range and walk there. Losing the place after that does not wake the mob: no plan says it
 * should.
 *
 * @param place the plan's {@code at}, null when it may rest anywhere
 * @param zone  the zone {@code style/places.toml} gives that place, null with no place
 * @param groundWillDo whether it rests on the ground where it is once it got to no such place ({@code or_ground})
 */
public record GroundRestPlace(@Nullable String place, @Nullable String zone, boolean groundWillDo) {
	public static final GroundRestPlace ANYWHERE = new GroundRestPlace(null, null);

	public GroundRestPlace(@Nullable String place, @Nullable String zone) {
		this(place, zone, false);
	}

	public GroundRestPlace {
		if ((place == null) != (zone == null)) {
			throw new IllegalArgumentException("a rest place needs its zone, and only a place has one: " + place);
		}
	}

	/** The same place, for one that also rests on the ground when it gets to none. */
	public GroundRestPlace orGround() {
		return new GroundRestPlace(place, zone, true);
	}

	/**
	 * What the mob observes now: the kind of marked lab place it stands at and the zone it is in.
	 * shortcut: in the lab a place is a marked block (style/places.toml); the marking is the integration's input.
	 */
	public record Observation(String place, String zone) {}

	/** Null when the requirement passes, else why not, for the decision log. {@code seen} is null with no place. */
	public @Nullable String refuses(@Nullable Observation seen) {
		if (place == null) {
			return null;
		}
		if (seen == null) {
			return "no " + place + " seen";
		}
		if (!seen.place().equals(place)) {
			return "at " + seen.place() + ", needs " + place;
		}
		return seen.zone().equals(zone) ? null : "in " + seen.zone() + ", " + place + " needs " + zone;
	}

	public boolean passes(@Nullable Observation seen) {
		return refuses(seen) == null;
	}
}
