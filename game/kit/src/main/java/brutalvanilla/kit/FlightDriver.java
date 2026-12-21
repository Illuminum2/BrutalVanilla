package brutalvanilla.kit;

import brutalvanilla.anim.Clip;
import brutalvanilla.kit.FlightRoutine.Choice;
import brutalvanilla.kit.FlightRoutine.Decision;
import brutalvanilla.kit.FlightRoutine.Now;
import brutalvanilla.kit.FlightRoutine.Where;
import brutalvanilla.kit.GroundTime.Gate;
import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Server-side, one flier (#449): tells its {@link FlightRoutine} where it is (in the air, on the ground or at its rest
 * place), its drives, the times of day and the nearest carcass, and carries out the choice, moving in three dimensions.
 * In the air it has no gravity: it climbs straight up to its soar's height and circles there, or flies to its rest
 * place or a carcass and lands. A landing flight climbs to just above the place, crosses at that height and comes
 * straight down, so a ledge's side never stops it. On the ground it walks to food the ground way.
 *
 * <p>Its rest place is given ({@code home}): finding one is deferred, as {@link FlightRoutine} says. A bird that
 * starts there rests there; one elsewhere flies there first. It plays {@code take_off} and {@code land} where its rig
 * has them.
 *
 * <p>Deferred: being saved while aloft (a reload finds it on the ground), the {@code food} signal, hunting, fleeing by
 * air, pastimes, and wing timing (#253).
 */
public final class FlightDriver {
	private static final int THINK = 10;
	private static final int SECOND = 20;
	/** Blocks from a landing point that count as there across, and up and down. */
	private static final double ARRIVED = 0.6, DOWN = 0.3;
	/** Blocks above a landing point it crosses at, at least. */
	private static final double CLEAR = 2;
	/** Blocks from its rest place that count as standing at it. */
	private static final double AT_HOME = 1;
	/** Blocks from its circle's point that count as on the circle. */
	private static final double ON_CIRCLE = 2;
	private static final String TAKE_OFF = "take_off", LAND = "land";

	/** Where a carcass it may eat lies, null with none within {@code within} blocks of {@code from}. */
	@FunctionalInterface
	public interface Carrion {
		Carrion NONE = (level, from, within) -> null;

		@Nullable Vec3 nearest(Level level, Vec3 from, double within);
	}

	/**
	 * The times of day of its choices ({@code time_is} in their {@code starts}), {@link Gate#ANY} with none.
	 *
	 * @param soar  when it soars: the routine's {@code day}
	 * @param rest  when its rest may start untired: the routine's {@code night}
	 * @param flyTo when its {@code fly_to} starts untired, {@code Gate.ANY.not()} with no such start
	 */
	public record Times(Gate soar, Gate rest, Gate flyTo) {}

	/** A gait of its plan's {@code profile.moves.fly} and its speed in blocks per second. */
	public record Gait(String name, float speed) {}

	private final FlightRoutine routine;
	private final Times times;
	private final Gait soar;
	private final Gait fly;
	private final float walk;
	private final AnimatedMob mob;
	private final BlockPos home;
	private final Carrion carrion;
	private final Random random;
	private double hunger;
	private double tired;
	private boolean aloft;
	private @Nullable Choice current;
	private @Nullable String behaviour;
	private GroundPlan.@Nullable Action action;
	private int holdLeft;
	/** Where a landing flight or a walk to food ends; null while it soars or stands. */
	private @Nullable Vec3 landing;
	private double centreX, groundY, centreZ, angle;
	private int soarLeft;
	private int nextChoice;
	private String reason = "settling";

	/**
	 * @param soar the gait it soars in, its soar's {@code move}
	 * @param fly  the gait of its {@code fly_to}, also down to food
	 * @param walk blocks per second on the ground, its feed's {@code move}
	 * @param home its rest place: the block it stands in there
	 */
	public FlightDriver(FlightRoutine routine, Times times, Gait soar, Gait fly, float walk, AnimatedMob mob,
			BlockPos home, Carrion carrion, long seed) {
		this.routine = routine;
		this.times = times;
		this.soar = soar;
		this.fly = fly;
		this.walk = walk;
		this.mob = mob;
		this.home = home;
		this.carrion = carrion;
		random = new Random(seed);
		hunger = random.nextDouble();
		tired = random.nextDouble();
	}

	public Needs needs() {
		return new Needs(hunger, tired);
	}

	/** Takes up saved drives. */
	public void restore(Needs needs) {
		hunger = needs.hunger();
		tired = needs.tired();
	}

	/** Set the drives for a repeatable observation. */
	public void drives(double hunger, double tired) {
		this.hunger = hunger;
		this.tired = tired;
		nextChoice = 0;
	}

	public String behaviour() {
		return behaviour == null ? "idle" : behaviour;
	}

	public String reason() {
		return reason;
	}

	/** Where it is now, as its routine is told. */
	public Where where() {
		if (aloft) {
			return Where.AIR;
		}
		Vec3 at = Vec3.atBottomCenterOf(home);
		return Math.hypot(at.x - mob.getX(), at.z - mob.getZ()) <= AT_HOME && Math.abs(at.y - mob.getY()) <= AT_HOME
				? Where.LEDGE : Where.GROUND;
	}

	/** The gait it moves in, {@code stand} when it does not. */
	public String gait() {
		if (aloft) {
			return current == Choice.SOAR ? soar.name : fly.name;
		}
		if (landing == null) {
			return "stand";
		}
		Clip gait = mob.rig().gaitFor(walk);
		return gait == null ? "stand" : gait.name();
	}

	/** Lets it go: a bird in the air falls. */
	public void stop() {
		landing = null;
		current = null;
		behaviour = null;
		aloft = false;
		mob.setNoGravity(false);
		mob.stopMove();
		mob.getNavigation().stop();
		mob.cut();
	}

	/**
	 * One tick of the routine.
	 *
	 * @param dayTime the time of day in ticks, as the dimension's clock gives it; its {@link GroundTime#phase} opens or
	 *                closes the soar, rest and {@code fly_to} windows
	 */
	public void tick(long dayTime) {
		// The ground routine's provisional lab rates.
		hunger = Math.min(1, hunger + 1.0 / (60 * SECOND));
		tired = Math.min(1, tired + 1.0 / (600 * SECOND));
		if (aloft) {
			flyOn();
		}
		if (current == Choice.FEED || current == Choice.REST) {
			if (mob.action() != null) {
				hold(dayTime);
				return;
			}
			current = null;
			behaviour = null;
			nextChoice = 0;
		}
		if (mob.action() != null || --nextChoice > 0) {
			return;
		}
		nextChoice = THINK;
		Decision decision = choose(dayTime);
		reason = decision.reason();
		Choice choice = decision.choice();
		if (choice == current && choice != null && (choice != Choice.SOAR || soarLeft > 0)) {
			return;
		}
		landing = null;
		mob.stopMove();
		current = choice;
		behaviour = decision.behaviour();
		if (choice == null) {
			return;
		}
		if (decision.takeOff()) {
			takeOff();
		}
		switch (choice) {
			case FEED, REST -> {
				action = decision.action();
				holdLeft = action.hold().sample(random);
				mob.start(action.clip());
			}
			case SOAR -> {
				centreX = mob.getX();
				centreZ = mob.getZ();
				groundY = mob.level().getHeight(Heightmap.Types.MOTION_BLOCKING, Mth.floor(centreX),
						Mth.floor(centreZ));
				angle = Math.atan2(mob.getZ() - centreZ, mob.getX() - centreX);
				soarLeft = routine.soar().time().sample(random);
			}
			case FLY_TO_LEDGE -> landing = Vec3.atBottomCenterOf(home);
			case GO_TO_FOOD -> {
				landing = carcass();
				if (landing == null) {
					current = null;
					behaviour = null;
				} else if (!aloft) {
					mob.move(landing, walk);
				}
			}
		}
	}

	private Decision choose(long dayTime) {
		Vec3 food = carcass();
		double carcass = food == null ? Double.POSITIVE_INFINITY : food.distanceTo(mob.position());
		return routine.choose(new Now(where(), hunger, tired, times.soar.openAt(dayTime), times.rest.openAt(dayTime),
				times.flyTo.openAt(dayTime), carcass));
	}

	private @Nullable Vec3 carcass() {
		return carrion.nearest(mob.level(), mob.position(), routine.feed().carcassWithin());
	}

	/** A bout under way: ended when its routine chooses otherwise, or at the end of its hold. */
	private void hold(long dayTime) {
		if (!mob.isHeld()) {
			return;
		}
		if (mob.tickCount % THINK == 0) {
			Decision decision = choose(dayTime);
			if (decision.choice() != current) {
				reason = (current == Choice.FEED ? "stopped feeding: " : "rest ended: ") + decision.reason();
				mob.release();
				return;
			}
		}
		if (--holdLeft <= 0) {
			if (current == Choice.FEED) {
				hunger = 0;
			} else {
				tired = 0;
			}
			mob.release();
		}
	}

	private void takeOff() {
		aloft = true;
		mob.setNoGravity(true);
		mob.getNavigation().stop();
		play(TAKE_OFF);
	}

	/** In the air, each tick: round its circle, or on to its landing point and down onto it. */
	private void flyOn() {
		mob.resetFallDistance();
		Vec3 velocity;
		if (current == Choice.SOAR) {
			if (--soarLeft <= 0) {
				nextChoice = 0;
			}
			Vec3 point = circle();
			if (mob.getY() < point.y - ON_CIRCLE) {
				// Straight up to its height first, clear of what stands round it.
				velocity = new Vec3(0, Math.min(point.y - mob.getY(), soar.speed / SECOND), 0);
			} else {
				// It goes round only once on its circle, or it would chase a point moving as fast as it flies.
				if (point.distanceTo(mob.position()) < ON_CIRCLE) {
					angle = routine.nextAngle(angle, soar.speed / SECOND);
					point = circle();
				}
				velocity = towards(point, soar.speed / SECOND);
			}
		} else if (landing != null) {
			velocity = landingStep(landing, fly.speed / SECOND);
			if (velocity == null) {
				land();
				return;
			}
		} else {
			velocity = Vec3.ZERO;
		}
		mob.setDeltaMovement(velocity);
		if (velocity.horizontalDistanceSqr() > 1.0E-6) {
			float yaw = (float) (Mth.atan2(velocity.z, velocity.x) * Mth.RAD_TO_DEG) - 90.0F;
			mob.setYRot(yaw);
			mob.setYBodyRot(yaw);
			mob.setYHeadRot(yaw);
		}
	}

	/** Up to just above the point, across at that height, then straight down; null once there. */
	private @Nullable Vec3 landingStep(Vec3 to, double step) {
		double dx = to.x - mob.getX(), dz = to.z - mob.getZ(), dy = to.y - mob.getY();
		double across = Math.hypot(dx, dz);
		if (across <= ARRIVED) {
			return Math.abs(dy) <= DOWN ? null : new Vec3(dx, Mth.clamp(dy, -step, step), dz);
		}
		double cruise = to.y + CLEAR;
		if (mob.getY() < cruise - DOWN) {
			return new Vec3(0, Math.min(cruise - mob.getY(), step), 0);
		}
		double scale = Math.min(across, step) / across;
		return new Vec3(dx * scale, 0, dz * scale);
	}

	private Vec3 circle() {
		double[] point = routine.soarTarget(centreX, groundY, centreZ, angle);
		return new Vec3(point[0], point[1], point[2]);
	}

	private Vec3 towards(Vec3 to, double step) {
		Vec3 d = to.subtract(mob.position());
		double length = d.length();
		return length <= step ? d : d.scale(step / length);
	}

	private void land() {
		aloft = false;
		landing = null;
		mob.setNoGravity(false);
		mob.setDeltaMovement(Vec3.ZERO);
		mob.resetFallDistance();
		reason = current == Choice.FLY_TO_LEDGE ? "landed at its " + routine.flyTo().to() : "landed by the carcass";
		current = null;
		behaviour = null;
		nextChoice = 0;
		play(LAND);
	}

	private void play(String clip) {
		if (mob.rig().clips().stream().anyMatch(c -> c.name().equals(clip))) {
			mob.play(clip);
		}
	}
}
