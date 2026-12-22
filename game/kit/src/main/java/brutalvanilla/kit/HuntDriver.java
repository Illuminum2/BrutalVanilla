package brutalvanilla.kit;

import brutalvanilla.kit.HuntRoutine.Hunt;
import brutalvanilla.kit.HuntRoutine.Next;
import brutalvanilla.kit.HuntRoutine.Now;
import brutalvanilla.kit.HuntRoutine.Phase;
import brutalvanilla.kit.HuntRoutine.Prey;
import brutalvanilla.kit.HuntRoutine.Profile;
import brutalvanilla.kit.HuntRoutine.Progress;
import brutalvanilla.kit.PredatorFeedDriver.Seen;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.function.Function;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Server-side, one ground hunter (#450): senses prey for its {@link HuntRoutine}, carries out the hunt and eats the kill
 * through {@link PredatorFeedDriver}. Its strike lands at its finish's {@code hit} mark as the game's own melee hit, so
 * the animal needs an {@code ATTACK_DAMAGE} attribute, and its owner must pass the marks of its clips to {@link #mark}.
 *
 * <p>It owns the animal only while {@link #active()}. The caller ticks it every tick in which nothing more urgent runs,
 * and calls {@link #stop} when a threat or another drive takes over. A hit ends a hunt or a meal by itself.
 *
 * <p>A kill leaves no entity: {@link #kill()} is the carcass, where the prey fell. It lasts while its hunter is at it:
 * until it has eaten, or has left it, as coming back ({@code returns}) is deferred.
 */
public final class HuntDriver {
	private static final int THINK = 10;
	private static final int SECOND = 20;
	/**
	 * Ticks it leaves prey alone after giving it up, and ticks it does nothing after a hit.
	 * shortcut: provisional, as no plan gives them; the first is what {@link SwimDriver} leaves food it cannot get to.
	 */
	private static final int AVOID = 30 * SECOND, SHAKEN = 3 * SECOND;
	/** Thinks in a row without a path before prey counts as out of reach: one may fail while it jumps. */
	private static final int NO_PATH = 2;
	/** Blocks across within which it runs straight at its prey, as {@link GroundRoutine} does at a carcass. */
	private static final double STEP_TO = 3;
	/** Straight walks to its kill before it leaves it, such as one that fell off a cliff. */
	private static final int KILL_TRIES = 3;
	private static final String HIT = "hit";

	private final HuntRoutine routine;
	private final AnimatedMob mob;
	private final Function<LivingEntity, @Nullable Profile> profiles;
	private final Random random;
	private final PredatorFeedDriver meal;
	/** The hunt under way; null without one. */
	private @Nullable Phase phase;
	private @Nullable LivingEntity prey;
	private boolean killed;
	private boolean playing;
	private double chased;
	private Vec3 last = Vec3.ZERO;
	private int began;
	private int limit;
	private int pathless;
	/** Its kill, and the prey's body while the game still shows it. */
	private @Nullable Seen kill;
	private @Nullable LivingEntity body;
	private int killTries;
	/** The age until which it leaves each prey it gave up. */
	private final Map<Integer, Integer> avoid = new HashMap<>();
	private int nextLook;
	private String reason = "settling";

	/** @param profiles what a diet asks of an animal; null for one that is nobody's prey */
	public HuntDriver(HuntRoutine routine, AnimatedMob mob, Function<LivingEntity, @Nullable Profile> profiles,
			long seed) {
		this.routine = routine;
		this.mob = mob;
		this.profiles = profiles;
		random = new Random(seed);
		meal = new PredatorFeedDriver(new PredatorFeed(null, routine.eatKill().name()),
				behaviour -> routine.eatKill().hold().sample(random));
	}

	/** Whether it hunts, or is at its kill: then it owns the animal's moves and actions. */
	public boolean active() {
		return phase != null || kill != null;
	}

	/** Its hunt's phase, null without a hunt under way. */
	public @Nullable Phase phase() {
		return phase;
	}

	/** Its kill as others sense it (its hunter at it, not their own); null with none. */
	public @Nullable Seen kill() {
		return kill;
	}

	public String behaviour() {
		return phase != null ? routine.hunt().behaviour() : kill != null ? routine.eatKill().name() : "idle";
	}

	public String reason() {
		return reason;
	}

	/** The gait it moves in, {@code stand} when it does not. */
	public String gait() {
		if (!mob.isMoving() && mob.getNavigation().isDone() || !active()) {
			return "stand";
		}
		return phase == Phase.STALK ? routine.hunt().stalk().approach().name() : routine.hunt().chase().gait().name();
	}

	/**
	 * Breaks off its hunt or meal. The hunger it has eaten off stays with the caller. Its kill stays its own while it
	 * keeps near it, so it may go on eating after an interruption.
	 */
	public void stop(String why) {
		if (!active()) {
			return;
		}
		reason = why;
		boolean acted = playing || meal.phase() == PredatorFeedDriver.Phase.EATING;
		phase = null;
		prey = null;
		mob.setTarget(null);
		playing = false;
		meal.stop();
		halt();
		if (acted) {
			mob.hurry(MobAnimation.DEFAULT_HURRY);
		}
	}

	/** A mark of the animal's clip: its finish's {@code hit} lands on prey still within reach. */
	public void mark(String mark) {
		LivingEntity target = prey;
		if (mark.equals(HIT) && phase == Phase.FINISH && target != null && target.isAlive()
				&& mob.distanceTo(target) <= reach(target) + 1 && mob.hasLineOfSight(target)) {
			mob.doHurtTarget((ServerLevel) mob.level(), target);
			killed = !target.isAlive();
		}
	}

	/** One tick at this hunger (0 to 1); returns the hunger to keep, which falls while it eats its kill. */
	public double tick(double hunger) {
		if (active() && mob.getLastHurtByMob() != null && mob.getLastHurtByMobTimestamp() >= mob.tickCount - 1) {
			LivingEntity target = prey;
			if (target != null) {
				avoid.put(target.getId(), mob.tickCount + AVOID);
			}
			stop("hit by " + name(mob.getLastHurtByMob()));
			nextLook = mob.tickCount + SHAKEN;
		}
		if (mob.tickCount < nextLook && phase == null && meal.phase() == PredatorFeedDriver.Phase.IDLE) {
			return hunger;
		}
		if (kill != null) {
			return eat(kill, hunger);
		}
		if (phase == null) {
			look(hunger);
		} else {
			hunt();
		}
		return hunger;
	}

	// --- Hunting ---------------------------------------------------------------------------------------------

	private void look(double hunger) {
		nextLook = mob.tickCount + THINK;
		if (mob.action() != null || mob.hasWaiting() || !mob.onGround() || mob.isInWater()) {
			return;
		}
		avoid.values().removeIf(until -> until <= mob.tickCount);
		Hunt hunt = routine.hunt();
		List<Prey> sensed = new ArrayList<>();
		// Looking costs a pass over the animals near: not while it is not hungry.
		if (hunger > hunt.hungerAbove()) {
			for (LivingEntity other : near(LivingEntity.class, hunt.within())) {
				Prey seen = avoid.containsKey(other.getId()) || !mob.canAttack(other) ? null : sense(other);
				if (seen != null && mob.hasLineOfSight(other)) {
					sensed.add(seen);
				}
			}
		}
		var decision = GroupHunt.choose(routine, new Now(hunger, member(), sensed), mates());
		reason = decision.reason();
		if (decision.prey() == null) {
			return;
		}
		prey = (LivingEntity) mob.level().getEntity(decision.prey().id());
		mob.setTarget(prey);
		phase = routine.first();
		killed = false;
		playing = false;
		chased = 0;
		last = mob.position();
		began = mob.tickCount;
		limit = hunt.time().sample(random);
		pathless = 0;
		halt();
	}

	private void hunt() {
		LivingEntity target = prey;
		Hunt hunt = routine.hunt();
		if (phase == Phase.CHASE || phase == Phase.FINISH) {
			chased += Math.hypot(mob.getX() - last.x, mob.getZ() - last.z);
		}
		last = mob.position();
		playing &= mob.action() != null || mob.hasWaiting();
		Prey seen = target.isAlive() ? sense(target) : null;
		boolean inReach = mob.distanceTo(target) <= reach(target) && mob.hasLineOfSight(target);
		Next next = routine.next(new Progress(phase, seen != null && !target.isRemoved(), killed, pathless >= NO_PATH,
				seen == null ? null : routine.refuses(seen), mob.distanceTo(target), inReach, playing, chased,
				mob.tickCount - began, limit));
		if (next.reason() != null) {
			reason = next.reason() + (next.phase() == Phase.GIVEN_UP ? ": gave up the " + name(target) : "");
		}
		phase = next.phase();
		switch (phase) {
			case STALK -> follow(target, hunt.stalk().approach().speed());
			case CHASE -> follow(target, hunt.chase().gait().speed());
			case POUNCE -> {
				if (!playing) {
					strike(target, hunt.stalk().strike());
				}
			}
			case FINISH -> {
				if (!playing) {
					strike(target, hunt.finish());
				} else if (hunt.finishOnTheRun() && !inReach) {
					follow(target, hunt.chase().gait().speed());
				}
			}
			case KILLED -> {
				phase = null;
				prey = null;
				mob.setTarget(null);
				playing = false;
				halt();
				body = target;
				kill = at(target);
				killTries = 0;
			}
			case GIVEN_UP -> {
				phase = null;
				prey = null;
				mob.setTarget(null);
				halt();
				if (hunt.group() && !target.isAlive() && !target.isRemoved()) {
					// A mate made the kill: one kill, and the group eats from it.
					body = target;
					kill = at(target);
					killTries = 0;
				} else {
					avoid.put(target.getId(), mob.tickCount + AVOID);
				}
			}
		}
	}

	private void strike(LivingEntity target, String clip) {
		halt();
		face(target);
		mob.play(clip);
		playing = true;
	}

	/** After its prey: a path to it once a think, or straight on once it is near and in sight. */
	private void follow(LivingEntity target, float speed) {
		if (mob.tickCount % THINK != 0 && (mob.isMoving() || !mob.getNavigation().isDone()) || !mob.onGround()) {
			return;
		}
		boolean near = Math.hypot(target.getX() - mob.getX(), target.getZ() - mob.getZ()) <= STEP_TO
				&& Math.abs(target.getY() - mob.getY()) <= mob.maxUpStep();
		if (near && mob.hasLineOfSight(target)) {
			pathless = 0;
			mob.move(target.position(), speed);
			return;
		}
		if (mob.tickCount % THINK != 0) {
			return;
		}
		mob.stopMove();
		Path path = mob.getNavigation().createPath(target, 1);
		if (path != null && path.canReach()) {
			pathless = 0;
			mob.getNavigation().moveTo(path, mob.speedModifier(speed));
		} else {
			pathless++;
		}
	}

	/** An animal as its routine's prey, null for one that is nobody's. */
	private @Nullable Prey sense(LivingEntity other) {
		Profile profile = profiles.apply(other);
		return profile == null ? null : new Prey(other.getId(), profile, zone(other), mob.distanceTo(other));
	}

	private String zone(Entity other) {
		return SwimDriver.zoneAt(mob.level(), other.position(), mob.getBbHeight(), GroundSite.GRASS);
	}

	/**
	 * Blocks to the nearest member of its group in sight, infinite with none; asked only when its hunt needs its pack.
	 * shortcut: a member is any other animal of its species, as for {@link GroundPlan.Follow} (#327).
	 */
	private double member() {
		Double within = routine.hunt().packWithin();
		return within == null ? Double.POSITIVE_INFINITY : near(AnimatedMob.class, within).stream()
				.filter(o -> o.getType() == mob.getType() && mob.hasLineOfSight(o)).mapToDouble(mob::distanceTo).min()
				.orElse(Double.POSITIVE_INFINITY);
	}

	/** The members of its group in sight and what each hunts, as it shows by its target; asked only for a group hunt. */
	private List<GroupHunt.Mate> mates() {
		if (!routine.hunt().group()) {
			return List.of();
		}
		return near(AnimatedMob.class, routine.hunt().within()).stream()
				.filter(o -> o.getType() == mob.getType() && mob.hasLineOfSight(o))
				.map(o -> new GroupHunt.Mate(o.getId(), o.getTarget() == null ? null : o.getTarget().getId(),
						mob.distanceTo(o)))
				.toList();
	}

	private <T extends LivingEntity> List<T> near(Class<T> type, double within) {
		return mob.level().getEntitiesOfClass(type, mob.getBoundingBox().inflate(within),
				o -> o != mob && o.isAlive() && mob.distanceTo(o) <= within);
	}

	// --- Its kill --------------------------------------------------------------------------------------------

	private double eat(Seen at, double hunger) {
		if (body != null) {
			// The body still falls or slides for a second.
			if (body.isRemoved()) {
				body = null;
			} else {
				at = kill = at(body);
			}
		}
		// Its finish plays out first.
		boolean eating = meal.phase() == PredatorFeedDriver.Phase.EATING;
		if (!eating && (mob.action() != null || mob.hasWaiting())) {
			return hunger;
		}
		if (eating && mob.action() == null && !mob.hasWaiting()) {
			leaveKill("its meal was cut short");
			return hunger;
		}
		Vec3 to = new Vec3(at.x(), at.y(), at.z());
		if (!eating && to.distanceTo(mob.position()) > PredatorFeed.AT_FOOD) {
			if (!mob.isMoving()) {
				if (to.distanceTo(mob.position()) > routine.hunt().within() || ++killTries > KILL_TRIES) {
					leaveKill("left its kill");
					return hunger;
				}
				reason = "going to its kill";
				mob.move(to, routine.hunt().chase().gait().speed());
			}
			return hunger;
		}
		var step = meal.tick(mob.getX(), mob.getY(), mob.getZ(), hunger, List.of(at));
		reason = step.reason();
		switch (step.phase()) {
			case EATING -> {
				if (!eating) {
					halt();
					killTries = 0;
					mob.start(routine.eatKill().clip());
				}
			}
			case GOING -> {
				// Pushed off it: the clip ends, then it walks back.
				meal.stop();
				mob.release();
			}
			case IDLE -> leaveKill(step.reason());
		}
		return step.hunger();
	}

	private void leaveKill(String why) {
		reason = why;
		kill = null;
		body = null;
		meal.stop();
		halt();
		if (mob.action() != null) {
			mob.release();
		}
		nextLook = mob.tickCount + THINK;
	}

	private Seen at(Entity dead) {
		return new Seen(dead.getId(), dead.getX(), dead.getY(), dead.getZ(), zone(dead), true, true);
	}

	// --- Moves -----------------------------------------------------------------------------------------------

	private void halt() {
		mob.getNavigation().stop();
		mob.stopMove();
	}

	/** Centre to centre, where a strike meets the other's side, as {@link GroundRoutine}'s. */
	private double reach(Entity target) {
		return (mob.getBbWidth() + target.getBbWidth()) / 2 + 1.0;
	}

	private void face(Entity target) {
		float yaw = (float) (Mth.atan2(target.getZ() - mob.getZ(), target.getX() - mob.getX()) * Mth.RAD_TO_DEG) - 90.0F;
		mob.setYRot(yaw);
		mob.setYBodyRot(yaw);
		mob.setYHeadRot(yaw);
	}

	private static String name(Entity entity) {
		return EntityType.getKey(entity.getType()).getPath();
	}
}
