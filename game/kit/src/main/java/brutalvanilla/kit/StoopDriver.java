package brutalvanilla.kit;

import brutalvanilla.flight.RunIn;
import brutalvanilla.kit.HuntRoutine.Hunt;
import brutalvanilla.kit.HuntRoutine.Now;
import brutalvanilla.kit.HuntRoutine.Prey;
import brutalvanilla.kit.HuntRoutine.Profile;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Server-side, one raptor's hunt from the air (#385, #450): its {@code stoop}. {@link HuntRoutine} chooses the prey, as
 * for every hunter. It then climbs on a wide circle round it, turns in from there and dives at where the prey
 * will be, and strikes with the game's own melee hit once it is near enough; its clip starts early enough for its feet to
 * come forward by then. It turns in where its way down is free ({@link RunIn}), and leaves prey alone that it can get
 * at from no side. A dive that cannot get there is broken off on the way ({@link Plan#breaksOff}). After
 * every dive that did not kill, it climbs out and tries once more. It gives up after {@link #TRIES} misses in a row,
 * once its time since the last blow is up, or when its prey has got away too far from where it was at the start.
 *
 * <p>{@link FlightDriver} owns it: it starts a hunt ({@link #look}), ticks it ({@link #fly}) while one is under way,
 * and lands on and eats {@link #kill} as it does a carcass. The animal needs an {@code ATTACK_DAMAGE} attribute.
 *
 * <p>shortcut: it does not look for a way under a roof; one under a wide roof gives up by its time.
 */
public final class StoopDriver {
	/**
	 * How one species stoops, as {@code tools/stoop_plan.py} compiles it.
	 *
	 * @param routine its hunt: the chase's gait takes it above its prey, the finish is the dive's clip
	 * @param dive    blocks per second it dives at, at most
	 * @param over    the clip it plays over its kill before it eats, null for none
	 */
	public record Plan(HuntRoutine routine, float dive, @Nullable String over) {
		/** Seconds its fastest dive takes down from the height it stoops from. shortcut: provisional lab number. */
		private static final double FROM = 0.9;
		/** Share of that height it goes in to dive from. */
		private static final double HIGH = 0.8;
		/**
		 * Blocks across for each block down at the start of a dive, and how far off its heading its prey may lie. From
		 * nearer it would have to pitch over faster than its wings can turn it: measured on the flight model.
		 */
		private static final double LEAST = 1.3, MOST = 1.7, AHEAD = Math.toRadians(15);
		/** The most it still leans over when it tips over. */
		private static final double LEVEL = Math.toRadians(10);

		/** Blocks above its prey it stoops from. */
		public double height() {
			return FROM * dive;
		}

		/**
		 * Whether it may dive from {@code above} blocks over its prey, {@code across} from it and {@code off} its heading,
		 * with its wings leant over by {@code bank}: it tips over from level wings.
		 */
		public boolean mayDive(double above, double across, double off, double bank) {
			return above >= HIGH * height() && across >= LEAST * above && across <= MOST * above && Math.abs(off) <= AHEAD
					&& Math.abs(bank) <= LEVEL;
		}

		/**
		 * Seconds until a dive at {@code speed} blocks a second meets prey that lies {@code to} from it and runs on at
		 * {@code runs} blocks a second: longer for prey that runs away from it than for prey that stands. At most as long
		 * as it looks ahead.
		 */
		public static double meetsIn(Vec3 to, Vec3 runs, double speed) {
			double faster = speed * speed - runs.lengthSqr(), away = to.dot(runs);
			return faster <= 0 ? LEADS
					: Math.min(LEADS, (away + Math.sqrt(away * away + faster * to.lengthSqr())) / faster);
		}

		/** Why a dive under way is broken off now, null while it goes on. */
		public @Nullable String breaksOff(Dive now) {
			if (!now.alive) {
				return "prey gone";
			}
			if (now.refused != null) {
				return now.refused;
			}
			if (now.held > HELD) {
				return "held up at its prey";
			}
			if (now.distance > now.nearest + PASSED) {
				return "missed";
			}
			if (now.distance <= AT_PREY) {
				return null;
			}
			return now.blocked ? "something in its way" : !now.clear ? "lost sight of its prey" : null;
		}
	}

	/**
	 * A dive under way.
	 *
	 * @param refused  why its diet no longer allows the prey where it is, null while it does
	 * @param clear    whether its line to the prey is
	 * @param blocked  whether it ran into something
	 * @param held     ticks it has been at its prey with something in between or in its way
	 * @param distance blocks to the prey
	 * @param nearest  the least it was in this dive
	 */
	public record Dive(boolean alive, @Nullable String refused, boolean clear, boolean blocked, int held,
			double distance, double nearest) {}

	public enum Phase { ABOVE, DIVE }

	private static final int SECOND = 20;
	/** As {@link HuntDriver}: ticks it leaves prey alone after giving it up. */
	private static final int AVOID = 30 * SECOND;
	/** Misses in a row after which it gives a prey up. */
	private static final int TRIES = 2;
	/** Blocks to its prey at which nothing stops a dive any more. */
	private static final double AT_PREY = 1.5;
	/** Ticks at its prey after which something in its way ends a dive after all, and ticks a dive lasts at most. */
	private static final int HELD = 10, LASTS = 5 * SECOND;
	/** Blocks to its prey within which it skims on over the ground, after prey that runs from under its dive. An estimate. */
	private static final double SKIMS = 4;
	/** The most blocks its prey climbs before the dive meets it. */
	private static final int STEPS = 3;
	/** Blocks further from its prey than it was at which a dive has gone past it. */
	private static final double PASSED = 1;
	/** The most seconds it looks ahead to where its prey runs: as long as a dive takes, or it falls behind the prey. */
	private static final double LEADS = 2.5;
	/**
	 * Radius of its circle round its prey, and how far off it is to face its prey when it turns in to dive, as shares of
	 * its height: so far that its wings are level again before it is too near for a dive ({@link Plan#mayDive}).
	 */
	private static final double CIRCLE = 4, FACES = 2.5;
	/**
	 * How many times its height above its prey it is too high to turn in, and the narrower circle in which it comes down
	 * from there: on the wide one it would swing far out over its prey first.
	 */
	private static final double TOO_HIGH = 1.5, NARROW = 2;
	/** Ticks from one look at a side to the next, and from a dive with something in its way to the next try. */
	private static final int LOOKS = 4;
	/** Ticks more it has for each block its prey is above it when it starts. */
	private static final int CLIMBS = 10;
	/** Ticks it leaves prey alone that it can come down on from no side now. */
	private static final int WAITS = 5 * SECOND;
	/** The steepest it leans over on the way there: with its prey below, it has the time for a wide turn. */
	private static final double LEANS = Math.toRadians(35);
	/** Blocks per second from which a strike is that of a full stoop. */
	private static final double FULL = 12;
	/** Prey up to so many times its own weight dies of it: an estimate, as golden eagles do kill marmots in a stoop. */
	private static final double FELLS = 1.5;
	/**
	 * Blocks at which prey notices a dive that sees it come, dark against the sky and so from its start on, and that hears
	 * only the rush of the wings. Estimates.
	 */
	private static final double SEEN = 32, HEARD = 4;
	/** How far prey that keeps no lookout may lower its head, in degrees, to still see what comes from above. */
	private static final float HEAD_UP = 25;
	/** Seconds before it strikes from which on it no longer follows its prey: its feet are out and its wings wide. */
	private static final double COMMITS = 0.35;
	/** Blocks its feet reach out of its body into its prey's: how often prey that jinks gets away hangs on it. */
	private static final double REACH = 0.45;
	/** Seconds ahead on its way that must be loaded. */
	private static final double LOADED = 1;
	private static final String HIT = "hit";

	private final Plan plan;
	private final HuntRoutine routine;
	private final AnimatedMob mob;
	private final Function<LivingEntity, @Nullable Profile> profiles;
	private final Random random;
	private final GroundSite site;
	private final int hitTicks;
	private final RunIn runIn;
	private @Nullable Phase phase;
	private @Nullable LivingEntity prey;
	/** Where its prey was when it started. */
	private Vec3 from = Vec3.ZERO;
	/** The tick its time began: that of its start, then of its last blow. */
	private int began;
	private int limit;
	/** Whether it dived in this hunt. */
	private boolean dived;
	/** High enough and on its way in to where a dive starts. */
	private boolean turnsIn;
	/** Times since its last blow that it came down on its prey and had to go round again. */
	private int misses;
	/** The tick from which on it looks again whether a dive's way is free. */
	private int nextDive;
	private double nearest;
	/** The tick its dive began, and the ticks it has been held up at its prey. */
	private int dives, held;
	/** Where it comes down, once it no longer follows its prey; null before. */
	private @Nullable Vec3 commits;
	private boolean struck, killed;
	private @Nullable Vec3 kill;
	/** What lies there. */
	private final Remains body;
	/** The tick it began to eat its kill, -1 before. */
	private int eatsSince = -1;
	private boolean finished;
	private final Map<Integer, Integer> avoid = new HashMap<>();
	private String reason = "settling";

	/**
	 * @param profiles what a diet asks of an animal; null for one that is nobody's prey
	 * @param site     tells the marked places where prey is safe, such as its burrow
	 */
	StoopDriver(Plan plan, AnimatedMob mob, Function<LivingEntity, @Nullable Profile> profiles, GroundSite site,
			Random random) {
		this.plan = plan;
		routine = plan.routine();
		this.mob = mob;
		body = new Remains(mob);
		this.profiles = profiles;
		this.site = site;
		this.random = random;
		// Up on its circle it is no more than any bird up there; diving it is a threat to all it could take.
		mob.showHunt(other -> false, other -> phase == Phase.DIVE && !killed && notices(other) && takes(other), other -> false,
				other -> false, null);
		runIn = new RunIn(plan.height(), (Plan.LEAST + Plan.MOST) / 2, FACES);
		hitTicks = AnimatedMob.ticks(mob.rig().clip(routine.hunt().finish()).marks().get(HIT));
	}

	HuntRoutine routine() {
		return routine;
	}

	/** Whether a hunt is under way, up to its kill. */
	boolean hunting() {
		return phase != null;
	}

	String behaviour() {
		return routine.hunt().behaviour();
	}

	String reason() {
		return reason;
	}

	/** Where its kill lies, null with none. One that ended up in water is lost to it. */
	@Nullable Vec3 kill() {
		Entity lies = kill == null ? null : body.lying(kill);
		if (lies != null) {
			kill = lies.position();
			eat();
		}
		if (kill != null && mob.level().getFluidState(BlockPos.containing(kill)).is(FluidTags.WATER)) {
			leaveKill();
		}
		return kill;
	}

	/** Its carcass goes down while it plays its eating clip over it, by the shortest meal its plan gives. */
	private void eat() {
		if (mob.action() == null || !mob.action().name().equals(routine.eatKill().clip())) {
			return;
		}
		eatsSince = eatsSince < 0 ? mob.tickCount : eatsSince;
		body.eat(0, 0, mealLeft());
	}

	private int mealLeft() {
		return eatsSince + routine.eatKill().hold().minTicks() - mob.tickCount;
	}

	/** The zone its kill lies in. */
	String killZone() {
		return SwimDriver.zoneAt(mob.level(), kill, mob.getBbHeight(), GroundSite.GRASS);
	}

	/** Its kill to save with the animal, null without one. */
	Needs.@Nullable Kill saved() {
		Vec3 at = kill();
		return at == null ? null : new Needs.Kill(at.x, at.y, at.z, killZone(), 0, true);
	}

	/** Takes up a saved kill, unless it hunts: it eats on where that lies, without its {@link #finish} again. */
	void restore(Needs.Kill saved) {
		if (!hunting()) {
			kill = new Vec3(saved.x(), saved.y(), saved.z());
			eatsSince = -1;
			finished = true;
		}
	}

	void leaveKill() {
		kill = null;
		if (eatsSince >= 0 && mealLeft() <= 0) {
			body.eatenUp();
		} else {
			body.forget();
		}
		eatsSince = -1;
	}

	/** Once at each kill: the clip it plays over it before it eats; null after that, or with none. */
	@Nullable String finish() {
		String clip = finished ? null : plan.over();
		finished = true;
		return clip;
	}

	/** On a think with nothing more urgent: true when it starts on prey now. */
	boolean look(double hunger) {
		Hunt hunt = routine.hunt();
		if (!(hunger > hunt.hungerAbove())) {
			return false;
		}
		avoid.values().removeIf(until -> until <= mob.tickCount);
		List<Prey> sensed = new ArrayList<>();
		for (LivingEntity other : mob.level().getEntitiesOfClass(LivingEntity.class,
				mob.getBoundingBox().inflate(hunt.within()), o -> o != mob && o.isAlive())) {
			Prey seen = avoid.containsKey(other.getId()) || !mob.canAttack(other) ? null : sense(other);
			if (seen != null && seen.distance() <= hunt.within() && clear(other)) {
				sensed.add(seen);
			}
		}
		var decision = routine.of(mob).choose(new Now(hunger, Double.POSITIVE_INFINITY, sensed));
		if (decision.prey() == null) {
			return false;
		}
		LivingEntity found = (LivingEntity) mob.level().getEntity(decision.prey().id());
		if (!runIn.anew(mob.wings().roomBy(aim(found)))) {
			// Between trees or under a cliff: it waits for some it can get at.
			avoid.put(found.getId(), mob.tickCount + WAITS);
			return false;
		}
		prey = found;
		// Its target, as the other hunters': the game may take a strike on it for a bite on prey.
		mob.setTarget(prey);
		phase = Phase.ABOVE;
		from = prey.position();
		began = mob.tickCount;
		limit = hunt.time().sample(random) + CLIMBS * (int) Math.max(0, prey.getY() - mob.getY());
		killed = false;
		dived = false;
		turnsIn = false;
		misses = 0;
		reason = decision.reason();
		return true;
	}

	/**
	 * Another warns it, and it would give way, as in {@link HuntDriver#warnedOff}: it leaves that animal alone for a while
	 * and gives up a hunt it has not yet dived in. False when it goes on: after its first dive, or at its kill.
	 */
	boolean warnedOff(AnimatedMob by) {
		if (kill() != null || hunting() && dived) {
			return false;
		}
		stop("warned off");
		avoid.put(by.getId(), mob.tickCount + AVOID);
		return true;
	}

	/** Each tick of a hunt: flies it; false once it is over, with a {@link #kill} or without. */
	boolean fly() {
		LivingEntity target = prey;
		if (killed) {
			boolean skids = mob.wings().skid();
			body.drag();
			if (!skids) {
				toKill();
			}
			return skids;
		}
		boolean alive = target.isAlive() && !target.isRemoved() && mob.level().hasChunkAt(target.blockPosition());
		Prey seen = alive ? sense(target) : null;
		// Prey that flutters up for a moment is followed, as in a chase on the ground.
		String refused = seen == null || seen.zone().equals(HuntDriver.AIR) ? null : routine.of(mob).refuses(seen);
		return phase == Phase.DIVE ? dive(target, seen != null, refused) : above(target, seen != null, refused);
	}

	/** The hunt is over, and what is left of it is its kill. */
	private void toKill() {
		reason = "killed its prey";
		Entity lies = body.lying(prey.position());
		kill = lies == null ? prey.position() : lies.position();
		phase = null;
		prey = null;
		killed = false;
		mob.setTarget(null);
		eatsSince = -1;
		finished = false;
	}

	/** Up to its height on a circle round its prey, then in towards it, and down once a dive may start. */
	private boolean above(LivingEntity target, boolean alive, @Nullable String refused) {
		Hunt hunt = routine.hunt();
		String over = !alive ? "prey gone" : refused != null ? refused
				: misses >= TRIES ? "missed it " + TRIES + " times"
				: mob.tickCount - began >= limit ? "hunted for " + limit / SECOND + " s"
				: from.distanceTo(target.position()) > hunt.chase().max() ? "its prey is " + hunt.chase().max()
						+ " blocks away from where it started"
				: runIn.hopeless() ? "no way down to it is free" : null;
		if (over != null) {
			return giveUp(over);
		}
		Wings wings = mob.wings();
		if (!mob.level().hasChunkAt(BlockPos.containing(mob.position().add(mob.getDeltaMovement().scale(LOADED * SECOND))))) {
			return giveUp("nothing is loaded ahead");
		}
		double up = mob.getY() - target.getY();
		Vec3 meets = meets(target);
		double across = Math.hypot(mob.getX() - meets.x, mob.getZ() - meets.z);
		if (mob.action() == null && !mob.hasWaiting() && plan.mayDive(up, across, wings.off(meets), wings.bank())
				&& divesFree(target, meets)) {
			phase = Phase.DIVE;
			dived = true;
			struck = false;
			nearest = Double.POSITIVE_INFINITY;
			dives = mob.tickCount;
			held = 0;
			commits = null;
			reason = "stoops at the " + name(target);
			return dive(target, true, null);
		}
		if (mob.tickCount % LOOKS == 0) {
			runIn.look(wings.roomBy(aim(target)));
		}
		double height = plan.height();
		float speed = hunt.chase().gait().speed();
		turnsIn = turnsIn ? across > up
				: runIn.freeFrom(mob.getX() - meets.x, mob.getZ() - meets.z) && up > Plan.HIGH * height
						&& wings.facesFrom(meets, LEANS) > FACES * up;
		// Just before a dive may start it only levels its wings: prey that runs would have it turn after it all the way.
		boolean levels = turnsIn && across <= FACES * up && Math.abs(wings.off(meets)) <= Plan.AHEAD;
		wings.leanAtMost(levels ? Plan.LEVEL / 2 : LEANS);
		if (turnsIn) {
			// Where a dive would go, so that it faces that when it may start.
			wings.toward(meets.add(0, height, 0), speed, Wings.HARD);
		} else {
			wings.circle(target.position().add(0, height, 0), (up > TOO_HIGH * height ? NARROW : CIRCLE) * height, speed,
					Wings.HARD);
		}
		return true;
	}

	/** Whether nothing is in the way of a dive now. It flies the dive in thought, so after a no it waits a few ticks. */
	private boolean divesFree(LivingEntity target, Vec3 meets) {
		if (mob.tickCount < nextDive) {
			return false;
		}
		boolean free = clear(target) && mob.wings().divesFree(meets, plan.dive, AT_PREY);
		nextDive = free ? 0 : mob.tickCount + LOOKS;
		return free;
	}

	/** On down, or up again: after its strike, or when it cannot get there. */
	private boolean dive(LivingEntity target, boolean alive, @Nullable String refused) {
		double distance = aim(target).distanceTo(mob.position());
		if (alive && distance <= (mob.getBbWidth() + target.getBbWidth()) / 2 + REACH && mob.hasLineOfSight(target)) {
			strike(target);
			if (killed) {
				reason = "skids on with its kill";
				return fly();
			}
		}
		nearest = Math.min(nearest, distance);
		boolean clear = alive && clear(target);
		boolean blocked = mob.horizontalCollision || mob.verticalCollision && distance > SKIMS;
		held = distance <= AT_PREY && (blocked || !clear) ? held + 1 : 0;
		String over = struck ? "its prey lives" : mob.tickCount - dives >= LASTS ? "did not get to its prey"
				: plan.breaksOff(new Dive(alive, refused, clear, blocked, held, distance, nearest));
		if (over == null) {
			// Its feet come forward as it gets there.
			if (mob.action() == null && !mob.hasWaiting() && distance <= mob.wings().speed() * hitTicks / SECOND) {
				mob.play(routine.hunt().finish());
			}
			if (target instanceof AnimatedMob animal && commits == null && notices(target)) {
				animal.rushedBy(mob);
			}
			if (commits == null && meetsIn(target) <= COMMITS) {
				commits = meets(target);
			}
			mob.wings().dive(commits == null ? meets(target) : commits, plan.dive);
			return true;
		}
		if (mob.action() != null) {
			mob.hurry(MobAnimation.DEFAULT_HURRY);
		}
		if (!struck) {
			misses++;
		}
		phase = Phase.ABOVE;
		turnsIn = false;
		reason = over + ", climbing out";
		mob.wings().coast();
		return true;
	}

	/** Whether that animal could notice its dive now: it has its head up and not turned away from it, or hears it. */
	private boolean notices(LivingEntity other) {
		return other.distanceTo(mob) <= (sees(other) ? SEEN : HEARD);
	}

	private boolean sees(LivingEntity other) {
		if (other instanceof AnimatedMob animal && animal.keepsLookout()) {
			return animal.headTowards(mob, HuntDriver.SEES);
		}
		return other.getXRot() < HEAD_UP && !other.isSleeping()
				&& !(other instanceof AnimatedMob animal && animal.action() != null && animal.action().claims().contains("head"));
	}

	private boolean takes(LivingEntity other) {
		Prey seen = other == prey ? null : sense(other);
		return other == prey || seen != null && routine.of(mob).refuses(seen) == null;
	}

	private void strike(LivingEntity target) {
		mob.strikesDown = mob.wings().speed() >= FULL && !(target instanceof Player)
				&& profiles.apply(target).mass() <= FELLS * GroundRoutine.ownMass(mob, 0);
		mob.doHurtTarget((ServerLevel) mob.level(), target);
		mob.strikesDown = false;
		struck = true;
		misses = ShutOut.shuts(target) ? misses + 1 : 0;
		began = mob.tickCount;
		killed = !target.isAlive();
		if (killed) {
			Carcass.of(target);
			body.take(target);
			mob.wings().struck();
		}
	}

	/** The middle of its prey: above the ground it stands on. */
	private static Vec3 aim(LivingEntity target) {
		return target.position().add(0, target.getBbHeight() / 2, 0);
	}

	/** Where a dive meets it, if it runs on as it does now: up on the step it climbs, not inside it. */
	private Vec3 meets(LivingEntity target) {
		Vec3 meets = aim(target).add(runs(target).scale(meetsIn(target)));
		for (int step = 0; step < STEPS; step++) {
			BlockPos at = BlockPos.containing(meets);
			if (mob.level().getBlockState(at).getCollisionShape(mob.level(), at).isEmpty()) {
				break;
			}
			meets = meets.add(0, 1, 0);
		}
		return meets;
	}

	private double meetsIn(LivingEntity target) {
		return Plan.meetsIn(aim(target).subtract(mob.position()), runs(target), (plan.dive + mob.wings().speed()) / 2);
	}

	/** How it runs, in blocks a second. */
	private static Vec3 runs(LivingEntity target) {
		return new Vec3(target.getX() - target.xo, 0, target.getZ() - target.zo).scale(SECOND);
	}

	private boolean giveUp(String why) {
		stop(why + ": gave up the " + name(prey));
		return false;
	}

	/** Breaks off its hunt and leaves that prey a while. */
	void stop(String why) {
		if (phase == null) {
			return;
		}
		if (killed) {
			toKill();
			return;
		}
		if (phase == Phase.DIVE) {
			mob.hurry(MobAnimation.DEFAULT_HURRY);
		}
		avoid.put(prey.getId(), mob.tickCount + AVOID);
		phase = null;
		prey = null;
		mob.setTarget(null);
		reason = why;
	}

	private @Nullable Prey sense(LivingEntity other) {
		Profile profile = profiles.apply(other);
		return profile == null ? null
				: new Prey(other.getId(), profile, HuntDriver.zoneOf(mob, other, profile, site), mob.distanceTo(other));
	}

	/** A straight line to it, all of it loaded: to look along one that is not would load it. */
	private boolean clear(LivingEntity other) {
		BlockPos at = mob.blockPosition(), to = other.blockPosition();
		return mob.level().hasChunksAt(Math.min(at.getX(), to.getX()), Math.min(at.getZ(), to.getZ()),
				Math.max(at.getX(), to.getX()), Math.max(at.getZ(), to.getZ())) && mob.hasLineOfSight(other);
	}

	private static String name(LivingEntity entity) {
		return EntityType.getKey(entity.getType()).getPath();
	}
}
