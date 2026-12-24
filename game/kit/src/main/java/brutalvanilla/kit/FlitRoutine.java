package brutalvanilla.kit;

import brutalvanilla.kit.GroundPlan.Action;
import brutalvanilla.kit.GroundPlan.Duration;
import java.util.Random;
import org.jspecify.annotations.Nullable;

/**
 * The basic choices of an animal that lives on the wing (#449), such as the common pipistrelle: flitting about in the
 * air, feeding there without a clip of its own ({@code hawk_insects}: plain {@code steps} in its flying gait, which the
 * owner counts as its feeding on #375), hanging at its roost, and getting back into the air from the ground. It never
 * looks at the world: where the animal is, its drives, the time of day and whether its roost can be reached are inputs.
 *
 * <p>Rest comes first while its time of day asks for it; otherwise the stronger drive wins, as in
 * {@link GroundPlan#choose}. Rested, it lets go of its roost into flight.
 *
 * <p>Not here: flying itself ({@link FlitDriver}), catching live prey, fleeing ({@link FlightThreats}), crawling about on
 * the ground and coming down when worn out ({@link FlitGround}), and wing timing (#253). A soaring bird has
 * {@link FlightRoutine} instead.
 */
public record FlitRoutine(Flit flit, Hawk hawk, Rest rest, Airborne airborne) {
	/**
	 * Blocks above the ground it flits at. shortcut: no plan or template gives a height; these are provisional lab
	 * numbers.
	 */
	public static final double LOW = 2, HIGH = 6;

	/** A {@code wander} in the air, within {@code range} blocks of its roost. */
	public record Flit(String name, double range) {
		public Flit {
			if (!(range > 0)) {
				throw new IllegalArgumentException(name + ".range: expected blocks > 0, got " + range);
			}
		}
	}

	/** Feeding on the wing: its {@code hunger_above} and how long one bout lasts, in ticks. */
	public record Hawk(String name, double hungerAbove, Duration time) {}

	/**
	 * A rest at its place {@code at}, tired enough or at its time of day ({@code any}).
	 *
	 * @param hurry    how a hit gets it up, its {@code wake}: hurried out of its clip, or let go of it
	 * @param recovery how long a hit then keeps it from resting again, null where nothing does
	 */
	public record Rest(Action action, double tiredAbove, String at, boolean hurry,
			GroundPlan.@Nullable Recovery recovery) {
		public Rest(Action action, double tiredAbove, String at) {
			this(action, tiredAbove, at, false, null);
		}
	}

	/** Leaving the ground now and then, on average once in {@code minutes}, for a point {@code low} to {@code high} away. */
	public record Airborne(String name, double minutes, double low, double high) {
		public Airborne {
			if (!(minutes > 0 && minutes < Double.POSITIVE_INFINITY)) {
				throw new IllegalArgumentException(name + ".starts.now_and_then: expected minutes > 0, got " + minutes);
			}
			if (!(low > 0 && low <= high && high < Double.POSITIVE_INFINITY)) {
				throw new IllegalArgumentException(name + ".distance: expected blocks > 0, got " + low + " to " + high);
			}
		}
	}

	public enum Where { AIR, GROUND, ROOST }

	/**
	 * What it knows this think.
	 *
	 * @param restTime    its rest's time of day holds
	 * @param roostInReach it may try to fly to its roost
	 * @param airborneDue its {@code now_and_then} came up on the ground
	 */
	public record Now(Where where, double hunger, double tired, boolean restTime, boolean roostInReach,
			boolean airborneDue) {}

	/** {@code COME_DOWN} and {@code CRAWL} are {@link FlitGround}'s. */
	public enum Choice { FLIT, HAWK, TO_ROOST, REST, TAKE_OFF, COME_DOWN, CRAWL }

	/** The choice, null to stay as it is; what it does, a plan behaviour by name, and {@code reason} for the review. */
	public record Decision(@Nullable Choice choice, @Nullable String behaviour, String reason) {}

	public Decision choose(Now now) {
		if (now.where == Where.GROUND) {
			return now.airborneDue ? new Decision(Choice.TAKE_OFF, airborne.name, "on the ground: up again")
					: new Decision(null, null, "on the ground");
		}
		boolean hungry = now.hunger > hawk.hungerAbove;
		boolean restDue = now.restTime || now.tired > rest.tiredAbove;
		if (restDue && (now.restTime || !hungry || now.tired >= now.hunger)) {
			String why = now.restTime ? "rest time" : "tired";
			if (now.where == Where.ROOST) {
				return new Decision(Choice.REST, rest.action.name(), why + ", at its " + rest.at);
			}
			if (now.roostInReach) {
				return new Decision(Choice.TO_ROOST, "to its " + rest.at, why);
			}
		}
		if (hungry) {
			return new Decision(Choice.HAWK, hawk.name, "hungry on the wing");
		}
		return new Decision(Choice.FLIT, flit.name, restDue ? "rest due, its " + rest.at + " is out of reach" : "idle");
	}

	/** A point within the wander's range round its roost: x, blocks above the ground there, z. */
	public double[] flitTarget(Random random, double roostX, double roostZ) {
		return point(random, roostX, roostZ, flit.range * Math.sqrt(random.nextDouble()));
	}

	/** Where it goes from the ground, as {@link #flitTarget} gives it: its {@code distance} away from where it stands. */
	public double[] airborneTarget(Random random, double x, double z) {
		return point(random, x, z, airborne.low + random.nextDouble() * (airborne.high - airborne.low));
	}

	/** As {@link #airborneTarget}, tired: towards its roost, or worn out far from it, it would only come down again. */
	public double[] homewardTarget(Random random, double x, double z, double roostX, double roostZ) {
		return point(random, x, z, airborne.low + random.nextDouble() * (airborne.high - airborne.low),
				Math.atan2(roostZ - z, roostX - x));
	}

	private static double[] point(Random random, double x, double z, double distance) {
		return point(random, x, z, distance, random.nextDouble() * 2 * Math.PI);
	}

	private static double[] point(Random random, double x, double z, double distance, double angle) {
		return new double[] {x + Math.cos(angle) * distance, LOW + random.nextDouble() * (HIGH - LOW),
				z + Math.sin(angle) * distance};
	}
}
