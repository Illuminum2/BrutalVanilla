package brutalvanilla.kit;

import brutalvanilla.terrain.Escape;
import brutalvanilla.terrain.Escape.Kind;
import brutalvanilla.terrain.Escape.Point;
import brutalvanilla.terrain.Escape.Runner;
import brutalvanilla.terrain.Escape.Threat;
import brutalvanilla.terrain.Footway.Gait;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Runs a flight over the terrain by {@link Escape}: it plans where to, runs there, and plans anew where it nears that
 * place, is blocked, or its threat turns, gains on it or cuts it off, at most every {@link #EVERY} ticks, and every
 * {@link #SOON} where its way ends, so that it does not stand after a short one. Straight ways it
 * runs without a path search ({@link RunWay}); only for a shelter it has to go round something to, or where it got stuck,
 * the game searches one. A small fast one jinks with its hunter at its heels, and stays still in its shelter; one that gets
 * up a rock its hunter does not stays there and faces it.
 */
final class EscapeRun {
	private static final int SECOND = 20;
	/** Ticks between two plans at least. */
	private static final int EVERY = SECOND / 2;
	/** The same where its way ends. */
	private static final int SOON = EVERY / 3;
	/** Blocks it plans ahead at most. */
	static final double LEG = 16;
	/** Kilograms up to which an animal hides, and from which it is too heavy to like a climb. Estimates. */
	private static final double SMALL = 10, HEAVY = 300;
	private static final double SURE_FOOTED = 2.5, HEAVY_CLIMB = -1, CLIMB = -0.3;
	/** Blocks from the end of its way at which it plans the next, so that it does not stop between them. */
	private static final double NEXT = 3;
	private static final double THERE = 1;
	/** Blocks from the middle of the block it comes to rest in. */
	private static final double IN = 0.2;
	/** How far a threat turns, as the cosine of 45 degrees, and the share of the gap it makes up, before it plans anew. */
	private static final double TURNED = 0.7, GAINED = 0.6;
	/** Blocks from its hunter, blocks a second it runs at least, and ticks between, for a jink. Estimates. */
	private static final double HEELS = 3.5, FAST = 5;
	private static final int JINKS = 3 * SECOND / 4;
	private static final float TURN = 12;
	/** How near a threat gets that does not see it before it leaves its shelter. */
	private static final double FLUSHED = 2.5;
	/** What flies gets everywhere. */
	private static final Gait FLIES = new Gait(Integer.MAX_VALUE, Integer.MAX_VALUE, 1);
	/** Ticks a shelter it found no way to keeps it from trying another round something. */
	private static final int NO_ROUND = 5 * SECOND;

	private final AnimatedMob mob;
	private final boolean sureFooted;
	private final boolean swims;
	/** Whether what it flees takes prey in the water, which is then no refuge. */
	boolean followed;
	private @Nullable Escape to;
	private int planned = -EVERY;
	private int jinked = -JINKS;
	private int side;
	private int noRoundUntil;
	private boolean jinking;
	private boolean still;
	/** Whether that is on a rock its threats do not get up. */
	private boolean refuge;
	/** Whether it has gone the last bit into its shelter, and how fast. */
	private boolean settled;
	private float speed;
	/** Whether the game searched the way it is on. */
	private boolean searched;
	/** What the threat did when it planned. */
	private Vec3 way = Vec3.ZERO;
	private double gap;

	EscapeRun(AnimatedMob mob, GroundRefuge.@Nullable Plan refuge) {
		this.mob = mob;
		sureFooted = refuge != null && refuge.zone().equals("cliff");
		swims = refuge != null && refuge.zone().equals(GroundRefuge.Plan.WATER);
		side = (mob.getId() & 1) * 2 - 1;
	}

	/** Forgets the way of the flight before. */
	void begin() {
		to = null;
		still = false;
		jinking = false;
		planned = mob.tickCount - EVERY;
	}

	/** Whether it is on its way to a shelter, or in it. */
	boolean sheltering() {
		return still || to != null && stays(to) && (!mob.getNavigation().isDone() || mob.isMoving());
	}

	/** Whether it comes to rest there. */
	private static boolean stays(Escape at) {
		return at.shelter() || at.refuge();
	}

	/** Whether it keeps still in its shelter. */
	boolean still() {
		return still;
	}

	String why() {
		return still ? refuge ? "out of its reach on the rock" : "still in its shelter" : to == null ? "" : to.why();
	}

	/** What an entity is to a flight: where it is and goes. */
	static Threat threat(LivingEntity of) {
		Vec3 way = of instanceof Player ? of.getKnownMovement() : new Vec3(of.getX() - of.xo, 0, of.getZ() - of.zo);
		return new Threat(of.getX(), of.getY(), of.getZ(), way.x * SECOND, way.z * SECOND, of.getBbHeight(),
				of instanceof Mob mob ? mob.isNoGravity() ? FLIES : RunWay.gait(mob) : new Gait(1, 3, 2));
	}

	/** Whether to ask {@link #next} now. The first threat is the one it runs from. */
	boolean due(List<Threat> threats) {
		Threat first = threats.getFirst();
		if (still) {
			if ((mob.tickCount + mob.getId()) % EVERY != 0 && mob.hurtTime == 0) {
				return false;
			}
			double off = off(first);
			boolean out = mob.hurtTime > 0 || (refuge ? !outOfReach(threats) : off < FLUSHED || seen(threats));
			if (out) {
				begin();
			}
			return out;
		}
		boolean done = mob.getNavigation().isDone();
		double left = to == null ? 0 : Math.hypot(to.x() - mob.getX(), to.z() - mob.getZ());
		if (done && to != null && stays(to) && left < THERE) {
			if (mob.isMoving()) {
				return false;
			}
			if (left > IN && !settled) {
				settled = true;
				mob.move(new Vec3(to.x(), to.y(), to.z()), speed);
				return false;
			}
			still = true;
			refuge = to.refuge();
			mob.getNavigation().stop();
			return false;
		}
		if (done && jinking) {
			return true;
		}
		boolean ends = done || to != null && !stays(to) && left < NEXT;
		if (mob.tickCount - planned < (ends ? SOON : EVERY) || jinking) {
			return false;
		}
		return ends || turned(first);
	}

	/** Whether the threat goes another way than when it planned, has gained on it or gets to its goal before it. */
	private boolean turned(Threat threat) {
		double off = off(threat);
		if (off < GAINED * gap) {
			return true;
		}
		double before = way.horizontalDistance(), now = Math.hypot(threat.wayX(), threat.wayZ());
		boolean turns = before > 1 && now > 1 && off < 2 * LEG
				&& (way.x * threat.wayX() + way.z * threat.wayZ()) / before / now < TURNED;
		if (turns) {
			// Behind it, it only follows: there its turns say nothing.
			Vec3 on = running();
			return on.x * (threat.x() - mob.getX()) + on.z * (threat.z() - mob.getZ()) > -0.5 * off;
		}
		return false;
	}

	private boolean seen(List<Threat> threats) {
		Kind kind = kind(LEG, false);
		return threats.stream().anyMatch(t -> Escape.sees(terrain(), t, kind, mob.getX(), mob.getY(), mob.getZ()));
	}

	private boolean outOfReach(List<Threat> threats) {
		return Escape.outOfReach(terrain(), kind(LEG, false), threats, mob.getX(), mob.getY(), mob.getZ());
	}

	private double off(Threat threat) {
		return Math.hypot(threat.x() - mob.getX(), threat.z() - mob.getZ());
	}

	/** The direction it runs in, 0 while it stands. */
	private Vec3 running() {
		Vec3 on = new Vec3(mob.getX() - mob.xo, 0, mob.getZ() - mob.zo);
		return on.horizontalDistance() * SECOND < 1 ? Vec3.ZERO : on.normalize();
	}

	/** Plans and starts to run, with its group's place ahead if it has one. False where no way was found that leads on. */
	boolean next(List<Threat> threats, @Nullable Point group, double distance, float speed) {
		boolean stuck = to != null && !jinking && mob.getNavigation().isDone()
				&& Math.hypot(to.x() - mob.getX(), to.z() - mob.getZ()) > THERE + mob.getBbWidth();
		jinking = false;
		still = false;
		settled = false;
		this.speed = speed;
		planned = mob.tickCount;
		if (to == null && mob.hurtTime == 0 && outOfReach(threats)) {
			// A flight that starts where its hunter does not get to is over at once.
			still = true;
			refuge = true;
			return true;
		}
		Runner runner = runner();
		Kind kind = kind(distance, group != null);
		Escape found = Escape.plan(terrain(), kind, runner, threats, group, stuck ? null : to, mob.tickCount >= noRoundUntil);
		if (stuck && searched) {
			// Neither its own way nor the game's got it there.
			to = null;
			return false;
		}
		if (found == null) {
			to = null;
		} else if (!run(found, kind, stuck, speed) && !found.straight()) {
			noRoundUntil = mob.tickCount + NO_ROUND;
			found = Escape.plan(terrain(), kind, runner, threats, group, null, false);
			if (found != null) {
				run(found, kind, false, speed);
			}
		}
		Threat first = threats.getFirst();
		way = new Vec3(first.wayX(), 0, first.wayZ());
		gap = off(first);
		return to != null;
	}

	/** Runs to that place, by a search only where the straight way will not do; false where there is none. */
	private boolean run(Escape found, Kind kind, boolean search, float speed) {
		Path path = search || !found.straight() ? null : RunWay.over(terrain(), mob, kind.gait(), found.x(), found.z());
		searched = path == null;
		if (searched) {
			path = mob.getNavigation().createPath(BlockPos.containing(found.x(), found.y(), found.z()), 0);
		}
		boolean runs = path != null && path.canReach() && mob.getNavigation().moveTo(path, mob.speedModifier(speed));
		to = runs ? found : null;
		return runs;
	}

	/** Every tick: turns to its threat on its rock, at most {@link #TURN} degrees. */
	void faces(Threat threat) {
		if (still && refuge && off(threat) > THERE) {
			float to = (float) (Mth.atan2(threat.z() - mob.getZ(), threat.x() - mob.getX()) * Mth.RAD_TO_DEG) - 90;
			float yaw = Mth.approachDegrees(mob.getYRot(), to, TURN);
			mob.setYRot(yaw);
			mob.setYBodyRot(yaw);
			mob.setYHeadRot(yaw);
		}
	}

	/** A sharp turn with the hunter at its heels, for a small fast one. Every tick; it looks at the ground only then. */
	void jinks(Threat threat, float speed) {
		if (jinking || still || speed < FAST || mob.tickCount - jinked < JINKS || off(threat) > HEELS || !small()
				|| to != null && stays(to) && Math.hypot(to.x() - mob.getX(), to.z() - mob.getZ()) < 2 * NEXT) {
			return;
		}
		Runner runner = runner();
		if (runner.wayX() == 0 && runner.wayZ() == 0 || !mob.onGround()) {
			return;
		}
		jinked = mob.tickCount;
		Kind kind = kind(LEG, false);
		Escape found = Escape.jink(terrain(), kind, runner, threat, side);
		side = -side;
		if (found != null && run(found, kind, false, speed)) {
			jinking = true;
		}
	}

	private boolean small() {
		return GroundRoutine.mass(mob) <= SMALL;
	}

	Runner runner() {
		Vec3 on = running();
		return new Runner(mob.getX(), mob.getY(), mob.getZ(), on.x, on.z);
	}

	/** How this animal flees. */
	Kind kind(double distance, boolean grouped) {
		return kind(mob, distance, grouped, sureFooted, swims && !followed);
	}

	/** How any animal flees, of which it is known whether rock or water is its refuge. */
	static Kind kind(Mob mob, double distance, boolean grouped, boolean sureFooted, boolean swims) {
		double mass = GroundRoutine.mass(mob);
		return new Kind(RunWay.gait(mob), mob.getBbWidth(), Math.min(LEG, distance), mass <= SMALL,
				sureFooted ? SURE_FOOTED : mass >= HEAVY ? HEAVY_CLIMB : CLIMB, grouped && mass > SMALL, swims);
	}

	private WorldTerrain terrain() {
		return WorldTerrain.of((ServerLevel) mob.level());
	}
}
