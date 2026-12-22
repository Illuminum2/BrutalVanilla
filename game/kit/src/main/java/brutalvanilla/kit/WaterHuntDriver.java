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
import java.util.Set;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Server-side, one hunter that takes its prey from the water (#450, #448): the crocodile. Its {@link HuntRoutine} is the
 * ground hunter's; this driver swims. It starts a hunt only from the water, swims at its chase gait at prey its diet
 * takes in its water zones, kills it with its finish's {@code hit} mark as the game's own melee hit, rolls the kill
 * where its {@link Roll} says (the death roll) and eats it through {@link PredatorFeedDriver}. In water it keeps afloat at
 * the surface as {@link SwimDriver} does; out of it the ground move control walks it at its {@code landSpeed}.
 *
 * <p>It owns the animal only while {@link #active()}. The caller ticks it every tick in which nothing more urgent runs,
 * and calls {@link #stop} when a threat or another drive takes over. A hit ends a hunt or a meal by itself. The animal
 * needs an {@code ATTACK_DAMAGE} attribute, and its owner must pass the marks of its clips to {@link #mark}.
 *
 * <p>A kill leaves no entity: {@link #kill()} is the carcass, where the prey fell. Deferred, as {@link HuntDriver}:
 * coming back to it ({@code returns}), carrying it, giving way at it, group hunting and signals. shortcut: it swims
 * straight at its prey without a path, so a hunt that does not close in ends by its time or its {@code chase_max}.
 */
public final class WaterHuntDriver {
	/**
	 * How one species hunts from the water, as {@code tools/water_hunt_plan.py} compiles it.
	 *
	 * @param roll      its roll of the kill before it eats, null for none
	 * @param landSpeed blocks per second it walks on land to its kill, 0 for one that never leaves the water
	 */
	public record Plan(HuntRoutine routine, @Nullable Roll roll, float landSpeed) {}

	/** A one-shot clip it plays over its kill before eating, when it is in one of these zones (the death roll). */
	public record Roll(String behaviour, String clip, Set<String> zones) {}

	private static final int THINK = 10;
	private static final int SECOND = 20;
	/** As {@link HuntDriver}: ticks it leaves prey alone after giving it up, and ticks it does nothing after a hit. */
	private static final int AVOID = 30 * SECOND, SHAKEN = 3 * SECOND;
	/** Straight walks to its kill on land, and ticks it swims for it, before it leaves it as out of reach. */
	private static final int KILL_TRIES = 3, KILL_SWIM = 10 * SECOND;
	/** How deep it floats, and the horizontal blocks to its kill at which it stops: as {@link SwimDriver}'s. */
	private static final double AFLOAT = 0.5, AT_KILL = 0.6;
	/** Longest search for a column's surface, in blocks. */
	private static final int SEARCH = 16;
	private static final String HIT = "hit";

	private final Plan plan;
	private final HuntRoutine routine;
	private final AnimatedMob mob;
	private final Function<LivingEntity, @Nullable Profile> profiles;
	private final Random random;
	private final PredatorFeedDriver meal;
	private @Nullable Phase phase;
	private @Nullable LivingEntity prey;
	private boolean killed;
	private boolean playing;
	private double chased;
	private Vec3 last = Vec3.ZERO;
	private int began;
	private int limit;
	private @Nullable Seen kill;
	private @Nullable LivingEntity body;
	private int killTries;
	/** The tick it began to swim to its kill, -1 while it does not. */
	private int swimFrom = -1;
	/** Whether it has rolled its kill, and whether its roll plays now. */
	private boolean rolled;
	private boolean rolling;
	private final Map<Integer, Integer> avoid = new HashMap<>();
	private int nextLook;
	private String reason = "settling";

	/** @param profiles what a diet asks of an animal; null for one that is nobody's prey */
	public WaterHuntDriver(Plan plan, AnimatedMob mob, Function<LivingEntity, @Nullable Profile> profiles, long seed) {
		this.plan = plan;
		routine = plan.routine();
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

	/** Its kill as others sense it; null with none. */
	public @Nullable Seen kill() {
		return kill;
	}

	public String behaviour() {
		if (phase != null) {
			return routine.hunt().behaviour();
		}
		if (kill == null) {
			return "idle";
		}
		return rolling ? plan.roll().behaviour() : routine.eatKill().name();
	}

	public String reason() {
		return reason;
	}

	/** The gait it moves in, {@code stand} when it does not. */
	public String gait() {
		return phase == Phase.CHASE || phase == Phase.FINISH && routine.hunt().finishOnTheRun()
				? routine.hunt().chase().gait().name() : "stand";
	}

	/** Breaks off its hunt or meal; its kill stays its own while it keeps near it. */
	public void stop(String why) {
		if (!active()) {
			return;
		}
		reason = why;
		boolean acted = playing || rolling || meal.phase() == PredatorFeedDriver.Phase.EATING;
		phase = null;
		prey = null;
		playing = false;
		rolling = false;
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
		if (!active() && mob.tickCount < nextLook) {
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

	/** Its own zone now, as {@link SwimDriver#zoneAt} gives it. */
	public String zone() {
		return SwimDriver.zoneAt(mob.level(), mob.position(), mob.getBbHeight(), GroundSite.GRASS);
	}

	// --- Hunting ---------------------------------------------------------------------------------------------

	/** It starts a hunt only from the water, as it takes prey by a lunge from it. */
	private void look(double hunger) {
		nextLook = mob.tickCount + THINK;
		if (mob.action() != null || mob.hasWaiting()) {
			return;
		}
		if (!mob.isInWater()) {
			reason = "hunts only from the water";
			return;
		}
		avoid.values().removeIf(until -> until <= mob.tickCount);
		Hunt hunt = routine.hunt();
		List<Prey> sensed = new ArrayList<>();
		if (hunger > hunt.hungerAbove()) {
			for (LivingEntity other : near(hunt.within())) {
				Prey seen = avoid.containsKey(other.getId()) || !mob.canAttack(other) ? null : sense(other);
				if (seen != null && mob.hasLineOfSight(other)) {
					sensed.add(seen);
				}
			}
		}
		var decision = routine.choose(new Now(hunger, Double.POSITIVE_INFINITY, sensed));
		reason = decision.reason();
		if (decision.prey() == null) {
			return;
		}
		prey = (LivingEntity) mob.level().getEntity(decision.prey().id());
		phase = routine.first();
		killed = false;
		playing = false;
		chased = 0;
		last = mob.position();
		began = mob.tickCount;
		limit = hunt.time().sample(random);
		halt();
	}

	private void hunt() {
		LivingEntity target = prey;
		Hunt hunt = routine.hunt();
		chased += Math.hypot(mob.getX() - last.x, mob.getZ() - last.z);
		last = mob.position();
		playing &= mob.action() != null || mob.hasWaiting();
		Prey seen = target.isAlive() ? sense(target) : null;
		boolean inReach = mob.distanceTo(target) <= reach(target) && mob.hasLineOfSight(target);
		Next next = routine.next(new Progress(phase, seen != null && !target.isRemoved(), killed, false,
				seen == null ? null : routine.refuses(seen), mob.distanceTo(target), inReach, playing, chased,
				mob.tickCount - began, limit));
		if (next.reason() != null) {
			reason = next.reason() + (next.phase() == Phase.GIVEN_UP ? ": gave up the " + name(target) : "");
		}
		phase = next.phase();
		switch (phase) {
			case STALK, CHASE -> go(target.position(), hunt.chase().gait().speed(), reach(target) - 0.5);
			case POUNCE -> {
				if (!playing) {
					strike(target, hunt.stalk().strike());
				}
				go(null, 0, 0);
			}
			case FINISH -> {
				if (!playing) {
					strike(target, hunt.finish());
				}
				if (hunt.finishOnTheRun() && !inReach) {
					go(target.position(), hunt.chase().gait().speed(), reach(target) - 0.5);
				} else {
					go(null, 0, 0);
				}
			}
			case KILLED -> {
				phase = null;
				prey = null;
				playing = false;
				halt();
				body = target;
				kill = at(target);
				killTries = 0;
				rolled = false;
				rolling = false;
			}
			case GIVEN_UP -> {
				avoid.put(target.getId(), mob.tickCount + AVOID);
				phase = null;
				prey = null;
				halt();
			}
		}
	}

	private void strike(LivingEntity target, String clip) {
		face(target.position());
		mob.play(clip);
		playing = true;
	}

	private @Nullable Prey sense(LivingEntity other) {
		Profile profile = profiles.apply(other);
		return profile == null ? null : new Prey(other.getId(), profile, zoneOf(other), mob.distanceTo(other));
	}

	private String zoneOf(Entity other) {
		return SwimDriver.zoneAt(mob.level(), other.position(), mob.getBbHeight(), GroundSite.GRASS);
	}

	private List<LivingEntity> near(double within) {
		return mob.level().getEntitiesOfClass(LivingEntity.class, mob.getBoundingBox().inflate(within),
				o -> o != mob && o.isAlive() && mob.distanceTo(o) <= within);
	}

	// --- Its kill --------------------------------------------------------------------------------------------

	private double eat(Seen at, double hunger) {
		if (body != null) {
			if (body.isRemoved()) {
				body = null;
			} else {
				at = kill = at(body);
			}
		}
		boolean eating = meal.phase() == PredatorFeedDriver.Phase.EATING;
		rolling &= mob.action() != null || mob.hasWaiting();
		if (!eating && (mob.action() != null || mob.hasWaiting())) {
			// Its finish or its roll plays out first.
			go(null, 0, 0);
			return hunger;
		}
		if (eating && mob.action() == null && !mob.hasWaiting()) {
			leaveKill("its meal was cut short");
			return hunger;
		}
		Vec3 to = new Vec3(at.x(), at.y(), at.z());
		// At it within the feed's reach: a kill on a shelf or a bank may lie where its body cannot float.
		if (!eating && to.distanceTo(mob.position()) > PredatorFeed.AT_FOOD) {
			if (to.distanceTo(mob.position()) > routine.hunt().within()) {
				leaveKill("left its kill");
				return hunger;
			}
			reason = "going to its kill";
			if (mob.isInWater()) {
				swimFrom = swimFrom < 0 ? mob.tickCount : swimFrom;
				if (mob.tickCount - swimFrom > KILL_SWIM) {
					leaveKill("cannot reach its kill");
					return hunger;
				}
				go(to, routine.hunt().chase().gait().speed(), AT_KILL);
			} else if (plan.landSpeed() <= 0 || !mob.isMoving() && ++killTries > KILL_TRIES) {
				leaveKill("left its kill");
			} else if (!mob.isMoving()) {
				mob.move(to, plan.landSpeed());
			}
			return hunger;
		}
		swimFrom = -1;
		go(null, 0, 0);
		Roll roll = plan.roll();
		if (!eating && roll != null && !rolled && roll.zones().contains(zone())) {
			rolled = true;
			rolling = true;
			halt();
			face(to);
			mob.play(roll.clip());
			reason = "rolls its kill";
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
				meal.stop();
				mob.release();
			}
			case IDLE -> leaveKill(step.reason());
		}
		return step.hunger();
	}

	private void leaveKill(String why) {
		reason = why;
		swimFrom = -1;
		kill = null;
		body = null;
		rolling = false;
		meal.stop();
		halt();
		if (mob.action() != null) {
			mob.release();
		}
		nextLook = mob.tickCount + THINK;
	}

	private Seen at(Entity dead) {
		return new Seen(dead.getId(), dead.getX(), dead.getY(), dead.getZ(), zoneOf(dead), true, true);
	}

	// --- Moves -----------------------------------------------------------------------------------------------

	/**
	 * One tick of its body in water: towards a point at this many blocks per second until it is within {@code stopAt}
	 * blocks across, afloat at the surface, with none to stay where it is. Out of water it walks there on its own.
	 */
	private void go(@Nullable Vec3 to, float blocksPerSecond, double stopAt) {
		if (!mob.isInWater()) {
			if (to != null && blocksPerSecond > 0 && mob.tickCount % THINK == 0) {
				mob.move(to, plan.landSpeed() > 0 ? plan.landSpeed() : blocksPerSecond);
			}
			return;
		}
		mob.stopMove();
		mob.getNavigation().stop();
		Vec3 velocity = Vec3.ZERO;
		if (to != null) {
			Vec3 flat = new Vec3(to.x - mob.getX(), 0, to.z - mob.getZ());
			double length = flat.length();
			if (length > stopAt) {
				velocity = flat.scale(Math.min(length - stopAt, blocksPerSecond / SECOND) / length);
				face(to);
			}
		}
		double floatY = surface(mob.position()) - AFLOAT * mob.getBbHeight();
		mob.setDeltaMovement(velocity.x, Mth.clamp((floatY - mob.getY()) * 0.2, -0.1, 0.1), velocity.z);
	}

	private void halt() {
		mob.getNavigation().stop();
		mob.stopMove();
		if (mob.isInWater()) {
			Vec3 now = mob.getDeltaMovement();
			mob.setDeltaMovement(0, now.y, 0);
		}
	}

	/** Centre to centre, where a strike meets the other's side, as {@link HuntDriver}'s. */
	private double reach(Entity target) {
		return (mob.getBbWidth() + target.getBbWidth()) / 2 + 1.0;
	}

	private void face(Vec3 to) {
		float yaw = (float) (Mth.atan2(to.z - mob.getZ(), to.x - mob.getX()) * Mth.RAD_TO_DEG) - 90.0F;
		mob.setYRot(yaw);
		mob.setYBodyRot(yaw);
		mob.setYHeadRot(yaw);
	}

	/** The top of the highest water block above a point in water. */
	private double surface(Vec3 at) {
		BlockPos pos = BlockPos.containing(at);
		int top = pos.getY();
		for (int i = 0; i < SEARCH && mob.level().getFluidState(pos.atY(top + 1)).is(FluidTags.WATER); i++) {
			top++;
		}
		return top + 1;
	}

	private static String name(Entity entity) {
		return EntityType.getKey(entity.getType()).getPath();
	}
}
