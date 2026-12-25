package brutalvanilla.kit;

import brutalvanilla.kit.DigOut.Phase;
import brutalvanilla.kit.HuntRoutine.Prey;
import brutalvanilla.kit.HuntRoutine.Profile;
import brutalvanilla.kit.PredatorFeedDriver.Seen;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Server-side, one animal that digs prey out of its burrow (#450): senses prey for its {@link DigOut}, walks to the
 * burrow, digs, finishes the prey and eats it through {@link PredatorFeedDriver}. Its finish lands at the clip's
 * {@code hit} mark as the game's own melee hit, so the animal needs an {@code ATTACK_DAMAGE} attribute, and its owner
 * must pass the marks of its clips to {@link #mark}.
 *
 * <p>It owns the animal only while {@link #active()}. The caller ticks it every tick in which nothing more urgent runs,
 * and calls {@link #stop} when a threat or another drive takes over. A hit ends a dig or a meal by itself. Its
 * {@link #kill()} is as {@link HuntDriver}'s.
 */
public final class DigOutDriver {
	/** Blocks its digging is heard, as {@link HuntDriver}'s chase. */
	private static final double NOISE_RANGE = 8;
	private static final int THINK = 10;
	private static final int SECOND = 20;
	/**
	 * Ticks it leaves prey alone after giving it up, ticks it does nothing after a hit, and ticks it may take to get to a
	 * burrow besides the dig's longest hold.
	 * shortcut: provisional, as no plan gives them; the first two are {@link HuntDriver}'s.
	 */
	private static final int AVOID = 30 * SECOND, SHAKEN = 3 * SECOND, TO_BURROW = 30 * SECOND;
	/** Thinks in a row without a path before the burrow counts as out of reach: one may fail while it jumps. */
	private static final int NO_PATH = 2;
	/** Blocks across within which it walks straight at the burrow. */
	private static final double STEP_TO = 3;
	/** Straight walks to its kill before it leaves it. */
	private static final int KILL_TRIES = 3;
	private static final String HIT = "hit";

	private final DigOut plan;
	private final AnimatedMob mob;
	private final Function<LivingEntity, @Nullable Profile> profiles;
	private final GroundSite site;
	private final Random random;
	private final PredatorFeedDriver meal;
	private @Nullable Phase phase;
	private @Nullable LivingEntity prey;
	private boolean killed;
	private boolean playing;
	private boolean digging;
	private int dug;
	private int hold;
	private int began;
	private int limit;
	private final ShutOut shutOut = new ShutOut();
	private int pathless;
	private @Nullable Seen kill;
	private final Remains body;
	private final KillStand stand;
	private int killTries;
	private final Map<Integer, Integer> avoid = new HashMap<>();
	private int nextLook;
	private String reason = "settling";

	/**
	 * @param profiles what a diet asks of an animal; null for one that is nobody's prey
	 * @param site     where the burrows are: an animal that uses them counts as in one where its site reports the
	 *                 {@code burrow} zone
	 */
	public DigOutDriver(DigOut plan, AnimatedMob mob, Function<LivingEntity, @Nullable Profile> profiles, GroundSite site,
			long seed) {
		this.plan = plan;
		this.mob = mob;
		body = new Remains(mob);
		stand = new KillStand(mob);
		this.profiles = profiles;
		this.site = site;
		random = new Random(seed);
		meal = new PredatorFeedDriver(new PredatorFeed(null, plan.eatKill().name()),
				behaviour -> plan.eatKill().hold().sample(random));
	}

	/** Whether it digs or is at its kill: then it owns the animal's moves and actions. */
	public boolean active() {
		return phase != null || kill != null;
	}

	/** Its dig's phase, null without a dig under way. */
	public @Nullable Phase phase() {
		return phase;
	}

	/** Where its kill lies, null without one. */
	public @Nullable Seen kill() {
		return kill;
	}

	public String behaviour() {
		return phase != null ? plan.dig().behaviour() : kill != null ? plan.eatKill().name() : "idle";
	}

	public String reason() {
		return reason;
	}

	/** The gait it moves in, {@code stand} when it does not. */
	public String gait() {
		return active() && (mob.isMoving() || !mob.getNavigation().isDone()) ? plan.dig().go().name() : "stand";
	}

	/** Ends its dig or meal for good, as {@link HuntDriver#quit}: a kill it leaves is not kept. */
	public void quit(String why) {
		stop(why);
	}

	/** Breaks off its dig or meal. The hunger it has eaten off stays with the caller. */
	public void stop(String why) {
		if (!active()) {
			return;
		}
		reason = why;
		boolean acted = digging || playing || meal.phase() == PredatorFeedDriver.Phase.EATING;
		phase = null;
		prey = null;
		mob.setTarget(null);
		digging = false;
		playing = false;
		kill = null;
		body.forget();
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
				&& mob.distanceTo(target) <= mob.reach(target) + 1) {
			shutOut.strikes(target);
			mob.doHurtTarget((ServerLevel) mob.level(), target);
			killed = !target.isAlive();
			if (killed) {
				Carcass.of(target);
			}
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
		if (kill != null) {
			return eat(kill, hunger);
		}
		if (phase != null) {
			dig();
		} else if (mob.tickCount >= nextLook) {
			look(hunger);
		}
		return hunger;
	}

	// --- Digging ---------------------------------------------------------------------------------------------

	private void look(double hunger) {
		nextLook = mob.tickCount + THINK;
		if (mob.action() != null || mob.hasWaiting() || !mob.onGround() || mob.isInWater()) {
			return;
		}
		avoid.values().removeIf(until -> until <= mob.tickCount);
		List<Prey> sensed = new ArrayList<>();
		// Looking costs a pass over the animals near: not while it is not hungry.
		if (hunger > plan.dig().hungerAbove()) {
			double within = plan.dig().within();
			for (LivingEntity other : mob.level().getEntitiesOfClass(LivingEntity.class,
					mob.getBoundingBox().inflate(within), o -> o != mob && o.isAlive() && mob.distanceTo(o) <= within)) {
				Prey seen = avoid.containsKey(other.getId()) ? null : sense(other);
				if (seen != null) {
					sensed.add(seen);
				}
			}
		}
		var decision = plan.choose(hunger, sensed);
		reason = decision.reason();
		if (decision.prey() == null) {
			return;
		}
		prey = (LivingEntity) mob.level().getEntity(decision.prey().id());
		mob.setTarget(prey);
		phase = plan.first();
		killed = false;
		playing = false;
		digging = false;
		dug = 0;
		hold = plan.dig().dig().hold().sample(random);
		began = mob.tickCount;
		limit = plan.dig().dig().hold().maxTicks() + TO_BURROW;
		shutOut.reset();
		pathless = 0;
		halt();
	}

	private void dig() {
		LivingEntity target = prey;
		playing &= mob.action() != null || mob.hasWaiting();
		if (digging && mob.action() != null && mob.action().name().equals(plan.dig().dig().clip())) {
			dug++;
		}
		Prey seen = target.isAlive() ? sense(target) : null;
		boolean atIt = Math.hypot(target.getX() - mob.getX(), target.getZ() - mob.getZ()) <= mob.reach(target)
				&& Math.abs(target.getY() - mob.getY()) <= mob.maxUpStep() + 1;
		var next = plan.next(new DigOut.Progress(phase, seen != null && !target.isRemoved(), killed,
				shutOut.refuses() != null ? shutOut.refuses()
						: seen == null ? null : phase == Phase.FINISH ? plan.refusesDugOut(seen) : plan.refuses(seen),
				pathless >= NO_PATH, atIt, playing, dug, hold,
				mob.tickCount - began, limit));
		if (next.reason() != null) {
			reason = next.reason() + (next.phase() == Phase.GIVEN_UP ? ": gave up the " + name(target) : "");
		}
		Phase was = phase;
		phase = next.phase();
		if (was == Phase.DIG && phase != Phase.DIG && digging) {
			digging = false;
			mob.release();
		}
		switch (phase) {
			case GO -> follow(target);
			case DIG -> {
				if (!digging) {
					halt();
					face(target);
					mob.start(plan.dig().dig().clip());
					digging = true;
				}
				if (plan.noisy() && mob.thinks()) {
					mob.level().getEntitiesOfClass(AnimatedMob.class, mob.getBoundingBox().inflate(NOISE_RANGE),
							o -> o != mob && o.isAlive() && mob.distanceTo(o) <= NOISE_RANGE)
							.forEach(o -> o.hear(GroundRoutine.NOISE, mob));
				}
			}
			case FINISH -> {
				if (!playing && atIt) {
					halt();
					face(target);
					mob.play(plan.dig().finish());
					playing = true;
				} else if (!playing) {
					follow(target);
				}
			}
			case KILLED -> {
				end();
				Entity lies = body.take(target);
				kill = at(lies == null ? target : lies);
				killTries = 0;
				stand.reset();
			}
			case GIVEN_UP -> {
				end();
				avoid.put(target.getId(), mob.tickCount + AVOID);
			}
		}
	}

	private void end() {
		phase = null;
		prey = null;
		mob.setTarget(null);
		playing = false;
		halt();
	}

	/** To the burrow its prey is at: a path to it once a think, or straight on once it is near and the ground is safe. */
	private void follow(LivingEntity target) {
		if (!mob.thinks() || mob.isMoving() || !mob.getNavigation().isDone() || !mob.onGround()) {
			return;
		}
		float speed = plan.dig().go().speed();
		if (Math.hypot(target.getX() - mob.getX(), target.getZ() - mob.getZ()) <= STEP_TO
				&& StraightWay.safe(mob, target.position())) {
			pathless = 0;
			mob.move(target.position(), speed);
			return;
		}
		Path path = mob.getNavigation().createPath(target.blockPosition(), 1);
		if (path != null && path.canReach()) {
			pathless = 0;
			mob.getNavigation().moveTo(path, mob.speedModifier(speed));
		} else {
			pathless++;
		}
	}

	/** An animal as its prey, in the zone {@link HuntDriver} takes it to be in: a burrow only for one that uses burrows. */
	private @Nullable Prey sense(LivingEntity other) {
		Profile profile = profiles.apply(other);
		if (profile == null) {
			return null;
		}
		return new Prey(other.getId(), profile, HuntDriver.zoneOf(mob, other, profile, site), mob.distanceTo(other));
	}

	// --- Its kill --------------------------------------------------------------------------------------------

	private double eat(Seen at, double hunger) {
		boolean eating = meal.phase() == PredatorFeedDriver.Phase.EATING;
		at = kill = body.lying(at, eating, lies -> GroundSite.GROUND);
		if (!eating && (mob.action() != null || mob.hasWaiting())) {
			// Its finish plays out first.
			return hunger;
		}
		if (eating && mob.action() == null && !mob.hasWaiting()) {
			leaveKill("its meal was cut short");
			return hunger;
		}
		Vec3 to = new Vec3(at.x(), at.y(), at.z());
		Entity lies = body.lying(to);
		String clip = plan.eatKill().clip();
		double atFood = stand.within(lies, to, clip, eating, killTries >= KILL_TRIES);
		if (!eating && to.distanceTo(mob.position()) > atFood) {
			if (!mob.isMoving() && mob.getNavigation().isDone()) {
				boolean safe = StraightWay.safe(mob, to);
				Path round = safe ? null : mob.getNavigation().createPath(BlockPos.containing(to), 1);
				if (++killTries > KILL_TRIES || !safe && (round == null || !round.canReach())) {
					leaveKill("left its kill");
					return hunger;
				}
				reason = "going to its kill";
				if (safe) {
					mob.move(to, plan.dig().go().speed());
				} else {
					mob.getNavigation().moveTo(round, mob.speedModifier(plan.dig().go().speed()));
				}
			}
			return hunger;
		}
		if (!eating && stand.stepsBack(lies, to, clip)) {
			return hunger;
		}
		var step = meal.tick(mob.getX(), mob.getY(), mob.getZ(), hunger, List.of(at), atFood);
		reason = step.reason();
		switch (step.phase()) {
			case EATING -> {
				if (!eating) {
					halt();
					killTries = 0;
					mob.start(clip);
				}
				body.eat(0, 0, meal.ticksLeft());
			}
			case GOING -> {
				meal.stop();
				mob.release();
			}
			case IDLE -> {
				if (step.behaviour() != null) {
					body.eatenUp();
				}
				leaveKill(step.reason());
			}
		}
		return step.hunger();
	}

	private void leaveKill(String why) {
		reason = why;
		kill = null;
		body.forget();
		meal.stop();
		halt();
		if (mob.action() != null) {
			mob.release();
		}
		nextLook = mob.tickCount + THINK;
	}

	private Seen at(Entity dead) {
		return new Seen(dead.getId(), dead.getX(), dead.getY(), dead.getZ(), GroundSite.GROUND, true, true);
	}

	// --- Moves -----------------------------------------------------------------------------------------------

	private void halt() {
		mob.getNavigation().stop();
		mob.stopMove();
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
