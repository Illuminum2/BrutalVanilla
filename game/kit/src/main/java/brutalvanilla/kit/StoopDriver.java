package brutalvanilla.kit;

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
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Server-side, one raptor's hunt from the air (#385, #450): its {@code stoop}. {@link HuntRoutine} chooses the prey, as
 * for every hunter. It then gets above it, circling there while no line down is clear and wide enough for it, and dives
 * with its clip so that it is at the prey, wherever that has run, when the clip's {@code hit} mark lands as the game's
 * own melee hit. A dive that cannot get there is broken off on the way ({@link Plan#breaksOff}). After every dive that did
 * not kill, it climbs straight up again and tries once more, until its time since the last blow is up.
 *
 * <p>{@link FlightDriver} owns it: it starts a hunt ({@link #look}), carries out the way {@link #fly} gives while one is
 * under way, and lands on and eats {@link #kill} as it does a carcass. The animal needs an {@code ATTACK_DAMAGE}
 * attribute, and its owner must pass the marks of its clips to {@link #mark}.
 *
 * <p>shortcut: no way round what is in the way, it climbs over it, or first flies out from under it ({@link OpenAir});
 * one under a wide roof gives up by its time.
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
		/**
		 * The share of the way a dive could go that it starts from: the rest is for prey that runs.
		 * shortcut: provisional lab number, no plan gives a dive's height.
		 */
		private static final double ROOM = 0.7;
		/** Blocks across for each block down, at most, at the start of a dive. shortcut: provisional lab number. */
		private static final double SLOPE = 1.0 / 3;

		/** Blocks it can dive in so many ticks. */
		public double way(int ticks) {
			return dive * ticks / SECOND;
		}

		/** Blocks above its prey it stoops from, with a clip that hits after so many ticks. */
		public double height(int hitTicks) {
			return ROOM * way(hitTicks);
		}

		/** Whether it may dive from {@code above} blocks over its prey and {@code across} beside it. */
		public boolean mayDive(double above, double across, int hitTicks) {
			return above >= height(hitTicks) / 2 && across <= above * SLOPE
					&& Math.hypot(above, across) <= (1 + ROOM) / 2 * way(hitTicks);
		}

		/** Why a dive under way is broken off now, null while it goes on. */
		public @Nullable String breaksOff(Dive now) {
			if (!now.alive) {
				return "prey gone";
			}
			if (now.refused != null) {
				return now.refused;
			}
			if (now.distance <= AT_PREY) {
				return null;
			}
			return now.blocked ? "something in its way" : !now.clear ? "lost sight of its prey"
					: now.distance > way(now.ticksLeft) + AT_PREY ? "its prey got away" : null;
		}
	}

	/**
	 * A dive under way.
	 *
	 * @param refused   why its diet no longer allows the prey where it is, null while it does
	 * @param clear     whether its line to the prey is
	 * @param blocked   whether it ran into something
	 * @param distance  blocks to the prey
	 * @param ticksLeft until its clip hits
	 */
	public record Dive(boolean alive, @Nullable String refused, boolean clear, boolean blocked, double distance,
			int ticksLeft) {}

	public enum Phase { ABOVE, DIVE }

	private static final int SECOND = 20;
	/** As {@link HuntDriver}: ticks it leaves prey alone after giving it up. */
	private static final int AVOID = 30 * SECOND;
	/** Blocks to its prey at which nothing stops a dive any more. */
	private static final double AT_PREY = 1.5;
	/** Blocks under its height at which it first climbs, and how far it climbs over what it runs into. */
	private static final double LOW = 2, RAISE = 3;
	/** Its circle above its prey: radius as a share of its height, and how far ahead on it it aims, in radians. */
	private static final double CIRCLE = 0.2, AHEAD = 0.5;
	private static final String HIT = "hit";

	private final Plan plan;
	private final HuntRoutine routine;
	private final AnimatedMob mob;
	private final OpenAir openAir;
	private final Function<LivingEntity, @Nullable Profile> profiles;
	private final Random random;
	private final GroundSite site;
	private final int hitTicks;
	private @Nullable Phase phase;
	private @Nullable LivingEntity prey;
	private Vec3 from = Vec3.ZERO;
	/** The tick its time began: that of its start, then of its last blow. */
	private int began;
	private int limit;
	/** The tick of its last dive in this hunt, 0 before the first. */
	private int dived;
	private boolean struck, killed;
	private double climbTo;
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
		openAir = new OpenAir(mob);
		this.profiles = profiles;
		this.site = site;
		this.random = random;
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
		prey = (LivingEntity) mob.level().getEntity(decision.prey().id());
		// Its target, as the other hunters': the game may take a strike on it for a bite on prey.
		mob.setTarget(prey);
		phase = Phase.ABOVE;
		from = mob.position();
		began = mob.tickCount;
		limit = hunt.time().sample(random);
		climbTo = Double.NEGATIVE_INFINITY;
		killed = false;
		dived = 0;
		reason = decision.reason();
		return true;
	}

	/**
	 * Another warns it, and it would give way, as in {@link HuntDriver#warnedOff}: it leaves that animal alone for a while
	 * and gives up a hunt it has not yet dived in. False when it goes on: after its first dive, or at its kill.
	 */
	boolean warnedOff(AnimatedMob by) {
		if (kill() != null || hunting() && dived != 0) {
			return false;
		}
		stop("warned off");
		avoid.put(by.getId(), mob.tickCount + AVOID);
		return true;
	}

	/** Each tick of a hunt: how it moves now, null once the hunt is over, with a {@link #kill} or without. */
	@Nullable Vec3 fly() {
		LivingEntity target = prey;
		if (killed) {
			reason = "killed its prey";
			phase = null;
			prey = null;
			mob.setTarget(null);
			body.take(target);
			kill = target.position();
			eatsSince = -1;
			finished = false;
			return null;
		}
		boolean alive = target.isAlive() && !target.isRemoved() && mob.level().hasChunkAt(target.blockPosition());
		Prey seen = alive ? sense(target) : null;
		// Prey that flutters up for a moment is followed, as in a chase on the ground.
		String refused = seen == null || seen.zone().equals(HuntDriver.AIR) ? null : routine.refuses(seen);
		return phase == Phase.DIVE ? dive(target, seen != null, refused) : above(target, seen != null, refused);
	}

	/** Up to its height, then to its circle above its prey, and down once a dive may start. */
	private @Nullable Vec3 above(LivingEntity target, boolean alive, @Nullable String refused) {
		Hunt hunt = routine.hunt();
		String over = !alive ? "prey gone" : refused != null ? refused
				: mob.tickCount - began >= limit ? "hunted for " + limit / SECOND + " s"
				: from.distanceTo(target.position()) > hunt.chase().max() ? "its prey is " + hunt.chase().max()
						+ " blocks away from where it started" : null;
		if (over != null) {
			return giveUp(over);
		}
		double up = mob.getY() - target.getY();
		double east = mob.getX() - target.getX(), south = mob.getZ() - target.getZ();
		if (mob.action() == null && !mob.hasWaiting() && plan.mayDive(up, Math.hypot(east, south), hitTicks)
				&& clear(target) && fits(target)) {
			phase = Phase.DIVE;
			dived = mob.tickCount;
			struck = false;
			reason = "stoops at the " + name(target);
			mob.play(hunt.finish());
			return down(target, hitTicks);
		}
		double step = hunt.chase().gait().speed() / SECOND;
		double height = plan.height(hitTicks);
		if (mob.horizontalCollision) {
			climbTo = mob.getY() + RAISE;
		}
		double low = Math.max(climbTo, target.getY() + height - LOW);
		if (mob.getY() < low) {
			return openAir.step(new Vec3(0, step, 0), step);
		}
		double angle = Math.atan2(south, east) + AHEAD;
		Vec3 way = target.position().add(Math.cos(angle) * CIRCLE * height, height, Math.sin(angle) * CIRCLE * height)
				.subtract(mob.position());
		Vec3 move = way.scale(Math.min(1, step / way.length()));
		return mob.level().hasChunkAt(BlockPos.containing(mob.position().add(move))) ? move
				: giveUp("nothing is loaded ahead");
	}

	/** On down, or up again: after the clip's hit, or when it cannot get there. */
	private Vec3 dive(LivingEntity target, boolean alive, @Nullable String refused) {
		int left = hitTicks - (mob.tickCount - dived);
		String over = left <= 0 ? struck ? "its prey lives" : "missed"
				: plan.breaksOff(new Dive(alive, refused, alive && clear(target),
						mob.horizontalCollision || mob.verticalCollision, aim(target).distanceTo(mob.position()), left));
		if (over == null) {
			return down(target, left);
		}
		if (left > 0) {
			mob.hurry(MobAnimation.DEFAULT_HURRY);
		}
		phase = Phase.ABOVE;
		reason = over + ", climbing out";
		return new Vec3(0, routine.hunt().chase().gait().speed() / SECOND, 0);
	}

	/** Straight at its prey, to be there as its clip hits. */
	private Vec3 down(LivingEntity target, int ticksLeft) {
		Vec3 way = aim(target).subtract(mob.position());
		return way.scale(Math.min(1.0 / ticksLeft, plan.way(1) / Math.max(way.length(), 1.0E-6)));
	}

	/** The middle of its prey: above the ground it stands on. */
	private static Vec3 aim(LivingEntity target) {
		return target.position().add(0, target.getBbHeight() / 2, 0);
	}

	private @Nullable Vec3 giveUp(String why) {
		stop(why + ": gave up the " + name(prey));
		return null;
	}

	/** Breaks off its hunt and leaves that prey a while. */
	void stop(String why) {
		if (phase == null) {
			return;
		}
		if (phase == Phase.DIVE) {
			mob.hurry(MobAnimation.DEFAULT_HURRY);
		}
		avoid.put(prey.getId(), mob.tickCount + AVOID);
		phase = null;
		prey = null;
		mob.setTarget(null);
		killed = false;
		reason = why;
	}

	/** A mark of the animal's clip: its dive's {@code hit} lands on prey within reach. */
	void mark(String mark) {
		LivingEntity target = prey;
		if (mark.equals(HIT) && phase == Phase.DIVE && target.isAlive()
				&& mob.distanceTo(target) <= (mob.getBbWidth() + target.getBbWidth()) / 2 + 1 && mob.hasLineOfSight(target)) {
			mob.doHurtTarget((ServerLevel) mob.level(), target);
			struck = true;
			began = mob.tickCount;
			killed = !target.isAlive();
			if (killed) {
				Carcass.of(target);
			}
		}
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

	/** Whether its whole body has room on the straight way down to it, not only its sight. */
	private boolean fits(LivingEntity target) {
		double way = aim(target).distanceTo(mob.position());
		Vec3 step = down(target, hitTicks);
		// A little less than its box: it may touch what it passes.
		AABB body = mob.getBoundingBox().deflate(1.0E-3);
		for (int i = 0; way - i * step.length() > AT_PREY; i++) {
			// The game moves it down first and then across: a tick takes the room of both.
			if (!mob.level().noCollision(mob, body.move(step.scale(i)).expandTowards(step))) {
				return false;
			}
		}
		return true;
	}

	private static String name(LivingEntity entity) {
		return EntityType.getKey(entity.getType()).getPath();
	}
}
