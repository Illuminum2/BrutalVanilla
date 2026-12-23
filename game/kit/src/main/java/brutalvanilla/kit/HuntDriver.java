package brutalvanilla.kit;

import brutalvanilla.anim.Clip;
import brutalvanilla.kit.HuntRoutine.Carry;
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
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Server-side, one ground hunter (#450): senses prey for its {@link HuntRoutine}, carries out the hunt and eats the kill
 * through {@link PredatorFeedDriver}. A pounce that lands in reach hits once, and its finish at its {@code hit} mark,
 * both as the game's own melee hit, so
 * the animal needs an {@code ATTACK_DAMAGE} attribute, and its owner must pass the marks of its clips to {@link #mark}.
 *
 * <p>It owns the animal only while {@link #active()}. The caller ticks it every tick in which nothing more urgent runs,
 * and calls {@link #stop} when a threat takes over, or {@link #quit} when another drive does. A hit ends a hunt or a meal by itself.
 *
 * <p>A kill leaves no entity: {@link #kill()} is the carcass, where the prey fell. Its hunter at it owns the animal
 * until it has eaten or left it. A plan's {@code carry} ({@link KillCarry}) first takes the carcass to its place: the
 * carcass is then the hunter's own position, set down on arrival. A plan's {@code returns} keeps a finished meal's
 * carcass as {@link #kill()} while the hunter is away and not {@link #active()}, and it comes back to it, within its
 * hunt's reach, when hungry again, until it has eaten that many more times.
 * The kill and the count outlast a reload as {@link #saved()}; a hunt under way does not.
 * While it carries, clients draw the prey in its mouth ({@link AnimatedMob#carry}).
 */
public final class HuntDriver {
	/** Blocks a chase is heard (style/signals.toml, noise). */
	private static final double NOISE_RANGE = 8;
	/** Ticks after which a stalk ends, holding still included: prey that never feeds never lowers its head. Provisional. */
	private static final int MAX_STALK = 180 * 20;
	/** Ticks after the crouch between which every {@code pounce} clip has the body in the air. */
	private static final int LEAP_FROM = 4, LEAP_TO = 14;
	private static final int THINK = 10;
	private static final int SECOND = 20;
	/**
	 * Ticks it leaves prey alone after giving it up, and ticks it does nothing after a hit.
	 * shortcut: provisional, as no plan gives them; the first is what {@link SwimDriver} leaves food it cannot get to.
	 */
	private static final int AVOID = 30 * SECOND, SHAKEN = 3 * SECOND;
	/** Thinks in a row without a path before prey counts as out of reach: one may fail while it jumps. */
	private static final int NO_PATH = 2;
	static final String AIR = "air";
	/** Blocks across within which it runs straight at its prey, as {@link GroundRoutine} does at a carcass. */
	private static final double STEP_TO = 3;
	/** Straight walks to its kill before it leaves it, such as one that fell off a cliff. */
	private static final int KILL_TRIES = 3;
	/** Blocks its last blow may fling the body, which it walks to even when it starts on nearer prey only. */
	private static final double FLUNG = 8;
	private static final String HIT = "hit";
	/** Blocks around it a place for its kill is looked for, as {@link GroundRoutine} looks for a rest place, and layers. */
	private static final int PLACE_SEARCH = 16, LAYERS = 2;
	/** Walks to its place before it sets the kill down where it is, and blocks from the place's centre that count as there. */
	private static final int CARRY_TRIES = 4;
	private static final double PLACED = 0.5;

	private final HuntRoutine routine;
	private final AnimatedMob mob;
	private final Function<LivingEntity, @Nullable Profile> profiles;
	private final Random random;
	private final PredatorFeedDriver meal;
	private final GroundSite site;
	/** The hunt under way; null without one. */
	private @Nullable Phase phase;
	/** Whether its stalk holds still, as its prey has its head up. */
	private boolean frozen;
	private @Nullable LivingEntity prey;
	private boolean killed;
	private boolean playing;
	private double chased;
	private Vec3 last = Vec3.ZERO;
	private int began;
	private int limit;
	/** Ticks of its stalk that it held still for its prey, which its hunt's time does not count. */
	private int held;
	private int pathless;
	/** Its kill, and the prey's body while the game still shows it. */
	private @Nullable Seen kill;
	private @Nullable LivingEntity body;
	private int killTries;
	/** Whether it chose where to eat this kill, the place it carries it to, and the walks it made there. */
	private boolean decided;
	private @Nullable BlockPos destination;
	private int carryTries;
	/** Ticks since its pounce left the crouch, and how far it leaps in each. */
	private int leapTicks;
	private Vec3 leap = Vec3.ZERO;
	/** Meals it ate from this kill, and the kill it left and may come back to. */
	private int meals;
	private @Nullable Seen left;
	/** The age until which it leaves each prey it gave up. */
	private final Map<Integer, Integer> avoid = new HashMap<>();
	private int nextLook;
	private String reason = "settling";

	/** @param profiles what a diet asks of an animal; null for one that is nobody's prey */
	public HuntDriver(HuntRoutine routine, AnimatedMob mob, Function<LivingEntity, @Nullable Profile> profiles,
			long seed) {
		this(routine, mob, profiles, seed, GroundSite.GRASS);
	}

	/**
	 * @param site the marked places: prey at one is in its zone, so a burrow or a ledge is out of most hunters' reach, and
	 *             a kill is carried to one; the default knows none
	 */
	public HuntDriver(HuntRoutine routine, AnimatedMob mob, Function<LivingEntity, @Nullable Profile> profiles,
			long seed, GroundSite site) {
		this.site = site;
		this.routine = routine;
		this.mob = mob;
		this.profiles = profiles;
		random = new Random(seed);
		meal = new PredatorFeedDriver(new PredatorFeed(null, routine.eatKill().name()),
				behaviour -> routine.eatKill().hold().sample(random));
		mob.showHunt(other -> (phase == Phase.STALK || phase == Phase.POUNCE && !leaps()) && takes(other),
				other -> (phase == Phase.POUNCE && leaps() || phase == Phase.CHASE || phase == Phase.FINISH) && takes(other),
				other -> !active() && takes(other), this::takes);
		// The crouch before its leap holds still too.
		mob.showFreeze(other -> phase == Phase.STALK && (frozen || other == prey) || phase == Phase.POUNCE && !leaps() && !rushes());
	}

	/** Whether it hunts, or is at its kill: then it owns the animal's moves and actions. False while away from a kill it may return to. */
	public boolean active() {
		return phase != null || kill != null;
	}

	boolean hunts(LivingEntity other) {
		return active() && prey == other;
	}

	/** Whether the strike it plays has no crouch to leap from (the polar bear's): it runs the last blocks and hits by its mark. */
	private boolean rushes() {
		Clip clip = mob.action();
		return clip != null && !clip.hasLoop() && clip.name().equals(routine.hunt().stalk().strike());
	}

	/** Whether its pounce has left the ground. Until then it is still part of the stalk, as is a rush: it is that short. */
	private boolean leaps() {
		Clip clip = mob.action();
		return clip != null && !rushes() && (!clip.hasLoop() || leapTicks > takeOff(clip));
	}

	/** The tick of its pounce in which it leaves the ground, shortly after the crouch, the clip's loop. */
	private static int takeOff(Clip clip) {
		return Math.round(clip.loopEnd() * SECOND) + LEAP_FROM;
	}

	/** Whether its diet allows this animal as prey where it is ({@code i_can_take_it}, style/signals.toml). */
	boolean takes(LivingEntity other) {
		Prey seen = sense(other);
		return seen != null && routine.refuses(seen) == null;
	}

	/** Its hunt's phase, null without a hunt under way. */
	public @Nullable Phase phase() {
		return phase;
	}

	/** Its kill as others sense it (its hunter at it, not their own); the one it left and may return to has its hunter away. */
	public @Nullable Seen kill() {
		if (kill == null && left != null) {
			return new Seen(left.id(), left.x(), left.y(), left.z(), left.zone(), left.own(), false);
		}
		return kill;
	}

	/** Its kill to save with the animal, null without one. */
	public Needs.@Nullable Kill saved() {
		Seen at = kill == null ? left : kill;
		return at == null ? null : new Needs.Kill(at.x(), at.y(), at.z(), at.zone(), meals, kill != null);
	}

	/**
	 * Takes up a saved kill, unless it hunts or is at one. One it was at it goes on eating where that lies, also when it
	 * was carrying it. The prey's body is gone, so the kill goes by its hunter's own id.
	 */
	public void restore(Needs.Kill saved) {
		if (active()) {
			return;
		}
		newKill(true);
		meals = saved.meals();
		var at = new Seen(mob.getId(), saved.x(), saved.y(), saved.z(), saved.zone(), true, saved.atIt());
		if (saved.atIt()) {
			kill = at;
		} else {
			left = at;
		}
	}

	public String behaviour() {
		return phase != null ? routine.hunt().behaviour() : carrying() ? routine.carry().behaviour()
				: kill != null ? routine.eatKill().name() : "idle";
	}

	public String reason() {
		return reason;
	}

	/** The gait it moves in, {@code stand} when it does not. */
	public String gait() {
		if (!mob.isMoving() && mob.getNavigation().isDone() || !active()) {
			return "stand";
		}
		if (carrying()) {
			return routine.carry().gait().name();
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
		if (carrying()) {
			// A threat during the carry: it drops the kill where it stands, still its own.
			setDown("dropped its kill: " + why);
		}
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

	/** Breaks off as {@link #stop} does and leaves its kill for good, so it is not {@link #active()}. */
	public void quit(String why) {
		stop(why);
		if (kill != null) {
			leaveKill(why);
		}
	}

	/** As {@link #quit}, for a drive to rest: a meal cut short is one of its plan's returns, as a finished one is. */
	void rest(String why) {
		stop(why);
		Seen remains = kill;
		quit(why);
		if (remains != null && ++meals <= routine.returns()) {
			left = remains;
		}
	}

	/** Leaves its kill, or the one it might have come back to, to a heavier animal, and does not hunt for a moment. */
	void giveWay(String why) {
		left = null;
		if (kill != null) {
			quit(why);
			nextLook = mob.tickCount + SHAKEN;
		}
	}

	/**
	 * Another warns it, and it would give way: it gives up a stalk and leaves that animal alone for a while. False when it
	 * goes on: it is past its stalk, at its kill, or in sight of the group it hunts with (the owner on #385).
	 */
	boolean warnedOff(AnimatedMob by) {
		if (kill != null || phase != null && phase != Phase.STALK || !mates().isEmpty()) {
			return false;
		}
		if (prey != null) {
			avoid.put(prey.getId(), mob.tickCount + AVOID);
		}
		stop("warned off");
		avoid.put(by.getId(), mob.tickCount + AVOID);
		nextLook = mob.tickCount + SHAKEN;
		return true;
	}

	/** A mark of the animal's clip: its finish's {@code hit} lands on prey still within reach. */
	public void mark(String mark) {
		if (mark.equals(HIT) && prey != null && (phase == Phase.FINISH || phase == Phase.POUNCE && rushes())) {
			hit(prey);
		}
	}

	private void hit(LivingEntity target) {
		if (target.isAlive() && mob.distanceTo(target) <= reach(target) + 1 && mob.hasLineOfSight(target)) {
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
		// It looks on the animal's think, so before anything else that starts on one, such as fishing.
		boolean due = mob.tickCount >= nextLook - (mob.thinks() ? THINK - 1 : 0);
		if (!due && phase == null && meal.phase() == PredatorFeedDriver.Phase.IDLE) {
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
		if (mob.action() != null || mob.hasWaiting() || !mob.onGround()
				|| mob.isInWater() && !(routine.waits() && zone(mob).equals("shallows"))) {
			return;
		}
		avoid.values().removeIf(until -> until <= mob.tickCount);
		Hunt hunt = routine.hunt();
		List<Prey> sensed = new ArrayList<>();
		// Looking costs a pass over the animals near: not while it is not hungry.
		if (hunger > hunt.hungerAbove()) {
			for (LivingEntity other : near(LivingEntity.class, hunt.within())) {
				Prey seen = avoid.containsKey(other.getId()) || !mob.canAttack(other) || wouldEnd(other) ? null : sense(other);
				if (seen != null && mob.hasLineOfSight(other)) {
					sensed.add(seen);
				}
			}
		}
		var decision = GroupHunt.choose(routine.of(mob), new Now(hunger, member(), sensed), mates());
		reason = decision.reason();
		if (decision.prey() == null) {
			returnToKill(hunger);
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
		held = 0;
		limit = hunt.time().sample(random);
		pathless = 0;
		halt();
	}

	/** Whether the other has spotted it, which would end its stalk at once: it waits until that one is calm again. */
	private boolean wouldEnd(LivingEntity other) {
		HuntRoutine.Stalk stalk = routine.hunt().stalk();
		return stalk != null && stalk.endsSpotted() && other instanceof AnimatedMob animal && animal.hasSpotted(mob);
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
		double distance = mob.distanceTo(target);
		if (distance <= Math.max(reach(target), hunt.stalk() == null ? 0 : hunt.stalk().strikeWithin())
				&& !StraightWay.safe(mob, target.position())) {
			// Near, but over a ledge or lava: too far to strike, so it goes on by its path.
			distance = Double.POSITIVE_INFINITY;
		}
		boolean inReach = distance <= reach(target) && mob.hasLineOfSight(target);
		int since = mob.tickCount - began;
		Next next = routine.next(new Progress(phase, seen != null && !target.isRemoved(), killed, pathless >= NO_PATH,
				// It runs on under prey that takes off, which may land in reach; with no path it gives up.
				phase == Phase.STALK && since >= MAX_STALK ? "stalked for " + MAX_STALK / 20 + " s"
						: seen == null || seen.zone().equals(AIR) ? null : routine.refuses(seen), distance, inReach,
				playing, chased,
				since - held, limit,
				target instanceof AnimatedMob other && other.hasSpotted(mob) ? name(target) : null));
		if (next.reason() != null) {
			reason = next.reason() + (next.phase() == Phase.GIVEN_UP ? ": gave up the " + name(target) : "");
		}
		phase = next.phase();
		frozen = phase == Phase.STALK && target instanceof AnimatedMob other && other.headUp();
		switch (phase) {
			case STALK -> {
				if (frozen) {
					held++;
					halt();
				} else {
					follow(target, hunt.stalk().approach().speed());
				}
			}
			case CHASE -> {
				follow(target, hunt.chase().gait().speed());
				if (routine.noisy() && mob.thinks()) {
					near(AnimatedMob.class, NOISE_RANGE).forEach(o -> o.hear(GroundRoutine.NOISE, mob));
				}
			}
			case POUNCE -> {
				if (!playing) {
					strike(target, hunt.stalk().strike());
					leapTicks = 0;
				} else if (rushes()) {
					if (!inReach) {
						follow(target, hunt.chase().gait().speed());
					}
				} else {
					leap(target);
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
				newKill(false);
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
					// Only the one that made the kill carries it.
					newKill(true);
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

	/**
	 * The clip leaps on the spot after its crouch, the loop; the game carries it on to its prey meanwhile. It aims once,
	 * as it takes off. A strike without a crouch has no leap ({@link #rushes}).
	 */
	private void leap(LivingEntity target) {
		Clip clip = mob.action();
		if (clip == null || !clip.hasLoop() || !clip.name().equals(routine.hunt().stalk().strike())) {
			return;
		}
		// Played once, a clip runs straight on through its loop.
		int from = takeOff(clip);
		int to = from + LEAP_TO - LEAP_FROM;
		if (leapTicks == from) {
			face(target);
			Vec3 way = target.position().subtract(mob.position()).multiply(1, 0, 1);
			// Just within its strike: the long bodies would else end up in each other.
			double gap = way.length() - reach(target) + 0.25;
			leap = way.normalize().scale(Mth.clamp(gap, 0, routine.hunt().stalk().strikeWithin()) / (to - from));
		}
		if (leapTicks >= from && leapTicks < to) {
			mob.move(MoverType.SELF, leap);
		} else if (leapTicks == to) {
			// Down: one hit if it landed on prey it may still take, then the bite or the chase at once.
			if (takes(target)) {
				hit(target);
			}
			mob.hurry(MobAnimation.DEFAULT_HURRY);
		}
		leapTicks++;
	}

	/**
	 * After its prey: a path to it once a think, or straight on over safe ground once it is near and in sight. A rush keeps to paths: a
	 * straight move would hurry out its strike, which allows no gait.
	 */
	private void follow(LivingEntity target, float speed) {
		if (!mob.thinks() && (mob.isMoving() || !mob.getNavigation().isDone()) || !mob.onGround()) {
			return;
		}
		boolean near = Math.hypot(target.getX() - mob.getX(), target.getZ() - mob.getZ()) <= STEP_TO
				&& Math.abs(target.getY() - mob.getY()) <= mob.maxUpStep();
		if (near && mob.hasLineOfSight(target) && !(phase == Phase.POUNCE && rushes())
				&& StraightWay.safe(mob, target.position())) {
			pathless = 0;
			mob.move(target.position(), speed);
			return;
		}
		if (!mob.thinks()) {
			return;
		}
		mob.stopMove();
		Path path = mob.getNavigation().createPath(target, 1);
		if (path != null && path.canReach()) {
			pathless = 0;
			mob.getNavigation().moveTo(path, mob.speedModifier(speed));
		} else {
			pathless++;
			var world = mob.level();
			org.slf4j.LoggerFactory.getLogger("PATHLESS").info("PATHLESS {} {} {} n {} dist {} dy {} at {} target {} path {} nodes {} end {} range {} size {} on {} below {} beside {}", mob.getId(), phase,
					target.getType().toShortString(), pathless, String.format("%.1f", mob.distanceTo(target)), String.format("%.1f", target.getY() - mob.getY()), mob.blockPosition(), target.blockPosition(),
					path != null, path == null ? 0 : path.getNodeCount(), path == null || path.getEndNode() == null ? null : path.getEndNode().asBlockPos(),
					mob.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.FOLLOW_RANGE), mob.getBbWidth(), mob.onGround(), world.getBlockState(mob.blockPosition().below()),
					BlockPos.betweenClosedStream(target.blockPosition().offset(-2, 1, -2), target.blockPosition().offset(2, 1, 2)).filter(o -> world.getBlockState(o).isSolid()).count());
		}
	}

	/** Whether it sees prey its hunt takes within these blocks, hungry or not. */
	boolean preyWithin(double blocks) {
		return near(LivingEntity.class, blocks).stream().anyMatch(other -> {
			Prey seen = mob.canAttack(other) ? sense(other) : null;
			return seen != null && routine.refuses(seen) == null && mob.hasLineOfSight(other);
		});
	}

	/** An animal as its routine's prey, in the zone it is in; null for one that is nobody's. */
	private @Nullable Prey sense(LivingEntity other) {
		Profile profile = profiles.apply(other);
		return profile == null ? null
				: new Prey(other.getId(), profile, zoneOf(mob, other, profile, site), mob.distanceTo(other));
	}

	/**
	 * The zone a hunter's prey is in: water, else its marked place's, else up a tree, in the air or on the ground. A place
	 * counts only for prey that uses such places: a zebra that walks over a burrow is not in it.
	 */
	static String zoneOf(AnimatedMob hunter, LivingEntity other, Profile profile, GroundSite site) {
		String zone = SwimDriver.zoneAt(hunter.level(), other.position(), hunter.getBbHeight(), site);
		if (!profile.places().contains(zone)) {
			zone = SwimDriver.zoneAt(hunter.level(), other.position(), hunter.getBbHeight(), GroundSite.GRASS);
		}
		if (!zone.equals(GroundSite.GROUND)) {
			return zone;
		}
		return TreeClimb.up(other) ? ClimbRoutine.TREE : GroundRoutine.aerial(other) ? AIR : zone;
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
		if (carrying()) {
			carryOn();
			return hunger;
		}
		if (!eating && !mob.onGround()) {
			// In a hop up to it: stopped now to eat, it would fall back.
			return hunger;
		}
		if (!eating && to.distanceTo(mob.position()) > PredatorFeed.AT_FOOD) {
			if (body != null && !body.onGround() && !body.isInWater()) {
				// Thrown up by the last blow: no path leads to it until it lands.
				return hunger;
			}
			if (!mob.isMoving() && mob.getNavigation().isDone()) {
				if (to.distanceTo(mob.position()) > Math.max(routine.hunt().within(), FLUNG) || ++killTries > KILL_TRIES) {
					leaveKill("left its kill");
					return hunger;
				}
				reason = "going to its kill";
				goTo(to, routine.hunt().chase().gait().speed());
			}
			return hunger;
		}
		if (!eating && !decided) {
			decided = true;
			destination = carryTo();
			if (destination != null) {
				body = null;
				pickUp();
				mob.stopMove();
				carryTries = 0;
				return hunger;
			}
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
			case IDLE -> {
				if (step.behaviour() != null && ++meals <= routine.returns()) {
					// A finished meal: the kill stays where it lies for the next.
					left = at;
				}
				leaveKill(step.reason());
			}
		}
		return step.hunger();
	}

	/** To its kill: a straight step once it is near and nothing stands between, else a path there. */
	private void goTo(Vec3 to, float speed) {
		boolean level = Math.abs(to.y - mob.getY()) <= mob.maxUpStep() && StraightWay.safe(mob, to);
		if (level && Math.hypot(to.x - mob.getX(), to.z - mob.getZ()) <= STEP_TO && !mob.horizontalCollision) {
			mob.move(to, speed);
			return;
		}
		Path path = mob.getNavigation().createPath(BlockPos.containing(to), 0);
		if (level && (path == null || !path.canReach() || path.getNodeCount() <= 1)) {
			// No path leads nearer: straight on is what is left to try.
			mob.move(to, speed);
		} else if (path != null) {
			// Also where it ends short: up or down to it, straight on it would not get there.
			mob.getNavigation().moveTo(path, mob.speedModifier(speed));
		}
	}

	/** A new kill of its own: the meals and the choice of where to eat begin again. */
	private void newKill(boolean eatsHere) {
		killTries = 0;
		decided = eatsHere;
		destination = null;
		meals = 0;
		left = null;
	}

	/** Back to the kill it left, hungry again and within its hunt's reach. */
	private void returnToKill(double hunger) {
		Seen remains = left;
		if (remains != null && KillCarry.returns(meals, routine.returns(), hunger, routine.hunt().hungerAbove(),
				new Vec3(remains.x(), remains.y(), remains.z()).distanceTo(mob.position()), routine.hunt().within())) {
			kill = remains;
			left = null;
			killTries = 0;
			decided = true;
			reason = "hungry again, going back to its kill";
		}
	}

	// --- Carrying it -----------------------------------------------------------------------------------------

	boolean carrying() {
		return destination != null;
	}

	/** The marked place it carries its kill to; null (with the reason) when it eats where it killed. */
	private @Nullable BlockPos carryTo() {
		Carry carry = routine.carry();
		if (carry == null) {
			return null;
		}
		String refused = KillCarry.refuses(carry, site.place(mob.level(), mob.blockPosition()), threat(carry));
		if (refused != null) {
			reason = refused;
			return null;
		}
		BlockPos place = KillCarry.nearest(mob.blockPosition(), (int) Math.min(routine.hunt().within(), PLACE_SEARCH),
				LAYERS, pos -> carry.to().passes(site.place(mob.level(), pos)));
		Path path = place == null ? null : mob.getNavigation().createPath(place, 0);
		if (path == null || !path.canReach()) {
			reason = "no " + carry.to().place() + " in reach, eats where it killed";
			return null;
		}
		reason = "carrying its kill to the " + carry.to().place();
		return place;
	}

	/**
	 * Blocks to the nearest threat within the carry's {@code threat_within}, infinite with none or when the plan has none.
	 * shortcut: a threat is a player who can be hurt or a type in {@link GroundRoutine#THREATS}, as that routine's own
	 * (private) test has it.
	 */
	private double threat(Carry carry) {
		Double within = carry.threatWithin();
		return within == null ? Double.POSITIVE_INFINITY : near(LivingEntity.class, within).stream()
				.filter(o -> o instanceof Player player ? !player.isCreative() && !player.isSpectator()
						: o.typeHolder().is(GroundRoutine.THREATS))
				.mapToDouble(mob::distanceTo).min().orElse(Double.POSITIVE_INFINITY);
	}

	/** One tick of the walk: the carcass is where the hunter is, until it is set down at the place or on a failure. */
	private void carryOn() {
		Vec3 goal = Vec3.atBottomCenterOf(destination);
		pickUp();
		double flat = Math.hypot(goal.x - mob.getX(), goal.z - mob.getZ());
		if (flat <= PLACED && Math.abs(goal.y - mob.getY()) <= mob.maxUpStep() + 1) {
			setDown("set its kill down at the " + routine.carry().to().place());
			return;
		}
		if (mob.isMoving() || !mob.getNavigation().isDone() || !mob.onGround()) {
			return;
		}
		if (++carryTries > CARRY_TRIES) {
			setDown("could not reach its " + routine.carry().to().place() + ", set its kill down");
			return;
		}
		float speed = routine.carry().gait().speed();
		boolean straight = flat <= STEP_TO && StraightWay.safe(mob, goal);
		Path path = straight ? null : mob.getNavigation().createPath(destination, 0);
		if (straight) {
			mob.move(goal, speed);
		} else if (path != null && path.canReach()) {
			mob.getNavigation().moveTo(path, mob.speedModifier(speed));
		} else {
			setDown("no way on to its " + routine.carry().to().place() + ", set its kill down");
		}
	}

	/** Its kill is where it stands. */
	private void pickUp() {
		kill = new Seen(kill.id(), mob.getX(), mob.getY(), mob.getZ(), zone(mob), true, true);
		mob.carry(carrying());
	}

	/** Ends the carry: the kill lies where the hunter stands, and it eats there (or goes on eating after a stop). */
	private void setDown(String why) {
		reason = why;
		destination = null;
		halt();
		pickUp();
	}

	private void leaveKill(String why) {
		destination = null;
		mob.carry(false);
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
