package brutalvanilla.kit;

import brutalvanilla.anim.Clip;
import brutalvanilla.kit.FlightDriver.Gait;
import brutalvanilla.kit.HuntRoutine.Carry;
import brutalvanilla.kit.HuntRoutine.Hunt;
import brutalvanilla.kit.HuntRoutine.Next;
import brutalvanilla.kit.HuntRoutine.Now;
import brutalvanilla.kit.HuntRoutine.Phase;
import brutalvanilla.kit.HuntRoutine.Prey;
import brutalvanilla.kit.HuntRoutine.Profile;
import brutalvanilla.kit.HuntRoutine.Progress;
import brutalvanilla.kit.PredatorFeedDriver.Seen;
import brutalvanilla.terrain.Grab;
import brutalvanilla.terrain.StalkPace;
import brutalvanilla.terrain.StalkPace.Pace;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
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
 * <p>{@link #kill()} is its kill where that lies, and a {@link Carcass} what is seen of it ({@link Remains}). Its hunter at it owns the animal
 * until it has eaten or left it. A plan's {@code carry} ({@link KillCarry}) first takes the carcass to its place: the
 * carcass is then the hunter's own position, set down on arrival. A plan's {@code returns} keeps a finished meal's
 * carcass as {@link #kill()} while the hunter is away and not {@link #active()}, and it comes back to it, within its
 * hunt's reach, when hungry again, until it has eaten that many more times.
 * The kill and the count outlast a reload as {@link #saved()}; a hunt under way does not.
 * While it carries, it has the carcass in its jaws ({@link Carcass#hold}).
 */
public final class HuntDriver {
	/** Blocks a chase is heard (style/signals.toml, noise). */
	private static final double NOISE_RANGE = 8;
	/** Ticks after which a stalk ends, holding still included: prey that never feeds never lowers its head. Provisional. */
	private static final int MAX_STALK = 180 * 20;
	/** Ticks a stalk goes on without coming a block nearer; shortcut: provisional. */
	private static final int STALLED = 25 * 20;
	/** Degrees to each side of its head within which prey can see it come, and within which one that fights back meets it. */
	static final double SEES = 100;
	private static final double FACES = 60;
	private static final String NO_NEARER = "no nearer for " + STALLED / 20 + " s";
	/** Ticks after the crouch between which every {@code pounce} clip has the body in the air. */
	private static final int LEAP_FROM = 4, LEAP_TO = 14;
	/** Ticks it holds on to prey its leap landed on, of at most so many times its own weight. Provisional. */
	static final int HOLD = 100;
	static final float HOLDS = 3;
	/** What is left of the held prey's speed. */
	static final Vec3 DRAG = new Vec3(0.1, 1, 0.1);
	private static final int THINK = 10;
	/** Blocks to the side within which a place is under it, and no way to face. */
	private static final double UNDER_IT = 0.1;
	private static final int SECOND = 20;
	/**
	 * Ticks it leaves prey alone after giving it up, and ticks it does nothing after a hit.
	 * shortcut: provisional, as no plan gives them; the first is what {@link SwimDriver} leaves food it cannot get to.
	 */
	private static final int AVOID = 30 * SECOND, SHAKEN = 3 * SECOND;
	/** The share of its health at or below which a hunter hit in its hunt gives up ({@link #beaten}). Provisional. */
	private static final float BADLY_HURT = 1 / 3F;
	/**
	 * Ticks a beaten hunter then leaves prey and kills alone, from the last hit on. Provisional; a time and not its
	 * health, which nothing gives back to an animal: it would starve.
	 */
	private static final int RECOVERS = 180 * SECOND;
	/** Blocks around the place of its last wound that it keeps out of while beaten: a flight's usual length. Provisional. */
	private static final double SHUNS = 32;
	private static final String BEATEN = "badly hurt, leaves prey alone";
	private static final int LONG_AGO = Integer.MIN_VALUE / 2;
	/** Thinks in a row without a path before prey counts as out of reach: one may fail while it jumps. */
	private static final int NO_PATH = 2;
	/** Blocks its leap up or down a slope rises over the line to its prey, and the most it goes up or down in a tick. */
	private static final double LEAP_BOW = 0.8, LEAP_CLIMB = 0.8;
	/** Blocks nearer than its reach that its leap comes down. */
	private static final double WELL_WITHIN = 0.25;
	/** Blocks its prey may be above or below it for a leap out of its run. */
	private static final double LEVEL = 1;
	static final String AIR = "air";
	/** Blocks across within which it runs straight at its prey, as {@link GroundRoutine} does at a carcass. */
	private static final double STEP_TO = 3;
	/** Straight walks to its kill before it leaves it, such as one that fell off a cliff. */
	private static final int KILL_TRIES = 3;
	/** Blocks its last blow may fling the body, which it walks to even when it starts on nearer prey only. */
	private static final double FLUNG = 8;
	private static final String HIT = "hit";
	/** Walks to its place before it sets the kill down where it is, and blocks from the place's centre that count as there. */
	private static final int CARRY_TRIES = 4;
	private static final double PLACED = 0.5;
	/** Ticks it goes after prey that went up a tree, before it gives up. Estimate. */
	private static final int UP_ITS_TREE = 15 * 20;

	private final HuntRoutine routine;
	private final AnimatedMob mob;
	private final Function<LivingEntity, @Nullable Profile> profiles;
	private final Random random;
	/** Its wait for prey that got into the water. */
	private final EdgeWait edge;
	private final PredatorFeedDriver meal;
	private final GroundSite site;
	/** The hunt under way; null without one. */
	private @Nullable Phase phase;
	/** How fast its stalk goes, whether something hides it from its prey, and whether it waits for that to look away. */
	private final StalkPace pace = new StalkPace();
	/** Ticks it takes to answer its prey the next time: to hold still once that could see it, to act on being spotted. */
	private int reacts;
	/** Ticks since its prey spotted it. */
	private int spotted;
	private boolean hidden;
	private boolean waits;
	private @Nullable LivingEntity prey;
	private boolean killed;
	private boolean playing;
	private double chased;
	private Vec3 last = Vec3.ZERO;
	private int began;
	private int limit;
	/** Ticks it stalked, which its hunt's time does not count: a stalk ends by {@link #STALLED} and {@link #MAX_STALK}. */
	private int stalked;
	/** The farthest off its prey was since its stalk last came a block nearer, and the age it was at then. */
	private double farthest;
	private int nearerAt;
	private int pathless;
	private final ShutOut shutOut = new ShutOut();
	/** Its kill, and what lies there. */
	private @Nullable Seen kill;
	private final Remains body;
	private final MealPlace place;
	private final KillStand stand;
	private final HuntWay way;
	/** Up a tree after its prey; null for one that does not climb. */
	private final @Nullable GroundClimb climb;
	/** Ticks its prey has been up a tree in this hunt. */
	private int treed;
	private int killTries;
	/** Whether it chose where to eat this kill, the place it carries it to, and the walks it made there. */
	private boolean decided;
	private @Nullable BlockPos destination;
	/** Its search for that place, spread over ticks: it stands by its kill meanwhile. */
	private @Nullable PlaceSearch carries;
	private int carryTries;
	/** Ticks since its pounce left the crouch. */
	private int leapTicks;
	/** Whether it leaps out of its run, with no crouch. */
	private boolean leapsOnTheRun;
	/** Whether it has leapt in this hunt, from a crouch or out of its run: after that it only runs. */
	private boolean leapt;
	/** The age at which the finish under way lands. */
	private int landsAt;
	/** The height it leapt from, and whether it leaps up or down to its prey and not only along. */
	private double leapY;
	private boolean leapsUpOrDown;
	/** The age until which it holds on to the prey its leap landed on. */
	private int heldUntil;
	/** Meals it ate from this kill, and the kill it left and may come back to. */
	private int meals;
	private @Nullable Seen left;
	/** The age until which it leaves each prey it gave up. */
	private final Map<Integer, Integer> avoid = new HashMap<>();
	private int nextLook;
	/** The age at which it last hunted, was at its kill or was hit for that, and that of the last such hit. */
	private int engaged = LONG_AGO;
	private int woundedAt = LONG_AGO;
	private Vec3 woundedWhere = Vec3.ZERO;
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
		this(routine, mob, profiles, seed, site, null);
	}

	/** @param climb what takes it up a tree after its prey, null for one that does not climb */
	HuntDriver(HuntRoutine routine, AnimatedMob mob, Function<LivingEntity, @Nullable Profile> profiles,
			long seed, GroundSite site, @Nullable GroundClimb climb) {
		this.climb = climb;
		this.site = site;
		this.routine = routine;
		this.mob = mob;
		this.profiles = profiles;
		random = new Random(seed);
		edge = new EdgeWait(mob, random);
		body = new Remains(mob);
		place = new MealPlace(mob);
		stand = new KillStand(mob);
		way = new HuntWay(mob);
		meal = new PredatorFeedDriver(new PredatorFeed(null, routine.eatKill().name()),
				behaviour -> routine.eatKill().hold().sample(random));
		mob.showHunt(other -> (phase == Phase.STALK || phase == Phase.POUNCE && !leaps()) && takes(other),
				other -> (phase == Phase.POUNCE && leaps() || phase == Phase.CHASE || phase == Phase.FINISH) && takes(other),
				other -> !active() && takes(other), this::takes,
				routine.takesIn());
		// The crouch before its leap holds still too.
		mob.showFreeze(other -> phase == Phase.STALK && (holdsStill() || !faces(other, SEES))
				|| phase == Phase.POUNCE && !leaps() && !rushes());
	}

	/** Whether it hunts, or is at its kill: then it owns the animal's moves and actions. False while away from a kill it may return to. */
	public boolean active() {
		return phase != null || kill != null || edge.on();
	}

	boolean hunts(LivingEntity other) {
		return active() && prey == other;
	}

	private boolean holdsStill() {
		return waits || pace.pace() == Pace.STILL;
	}

	/** Whether the strike it plays {@link #strikesOnTheRun}: it runs the last blocks and hits by its mark. */
	private boolean rushes() {
		Clip clip = mob.action();
		return clip != null && clip.name().equals(routine.hunt().stalk().strike()) && strikesOnTheRun();
	}

	/** Whether its stalk's strike has no crouch to leap from (the polar bear's). */
	private boolean strikesOnTheRun() {
		return !mob.rig().clip(routine.hunt().stalk().strike()).hasLoop();
	}

	/** Whether its pounce has left the ground. Until then it is still part of the stalk, as is a rush: it is that short. */
	private boolean leaps() {
		Clip clip = mob.action();
		return clip != null && !rushes() && (!clip.hasLoop() || leapsOnTheRun || leapTicks > takeOff(clip));
	}

	/** The tick of its pounce in which it leaves the ground, shortly after the crouch, the clip's loop. */
	private static int takeOff(Clip clip) {
		return Math.round(clip.loopEnd() * SECOND) + LEAP_FROM;
	}

	/** Its hunt in the form it has now, which a young one grows out of. */
	private HuntRoutine own() {
		return routine.of(mob);
	}

	/** Whether its diet allows this animal as prey where it is ({@code i_can_take_it}, style/signals.toml). */
	boolean takes(LivingEntity other) {
		Prey seen = sense(other);
		return seen != null && refuses(other, seen) == null;
	}

	/** Why its diet does not allow it, null if it does. One that climbs keeps to its prey as that goes up a tree. */
	private @Nullable String refuses(LivingEntity other, Prey seen) {
		return own().refuses(other == prey && follows(seen)
				? new Prey(seen.id(), seen.profile(), GroundSite.GROUND, seen.distance()) : seen);
	}

	private boolean follows(Prey seen) {
		return climb != null && seen.zone().equals(ClimbRoutine.TREE);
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
	 * was carrying it. The kill goes by its hunter's own id until it finds its carcass there.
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
		return phase != null || edge.on() ? routine.hunt().behaviour() : carrying() ? routine.carry().behaviour()
				: kill != null ? routine.eatKill().name() : "idle";
	}

	public String reason() {
		return reason;
	}

	private Gait stalkGait() {
		return pace.pace() == Pace.WALK ? routine.hunt().stalk().unseen() : routine.hunt().stalk().approach();
	}

	/** The gait it moves in, {@code stand} when it does not. */
	public String gait() {
		if (!mob.isMoving() && mob.getNavigation().isDone() || !active()) {
			return "stand";
		}
		if (carrying()) {
			return routine.carry().gait().name();
		}
		return phase == Phase.STALK ? stalkGait().name() : routine.hunt().chase().gait().name();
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
		edge.stop();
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

	/**
	 * Whether its prey, or those that defend it, hurt it so badly that it has given up: it was hit in its hunt or shortly
	 * after it, has little health left, and has not had its rest since.
	 */
	boolean beaten() {
		noticeHit();
		return mob.getHealth() <= BADLY_HURT * mob.getMaxHealth() && mob.tickCount - woundedAt < RECOVERS;
	}

	/** Remembers a hit of its hunt for {@link #beaten}; asked at every think, as the game soon forgets who hit it. */
	void noticeHit() {
		if (active()) {
			engaged = mob.tickCount;
		}
		int hit = mob.getLastHurtByMob() == null ? LONG_AGO : mob.getLastHurtByMobTimestamp();
		if (hit > woundedAt && hit - engaged <= AVOID) {
			// A fight over its prey may go on for longer than that.
			engaged = Math.max(engaged, hit);
			woundedAt = hit;
			woundedWhere = mob.position();
		}
	}

	/** Whether that is too near to where it was {@link #beaten}, so it follows no mate there. */
	boolean shuns(Vec3 at) {
		return beaten() && at.closerThan(woundedWhere, SHUNS);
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
		if (kill != null || phase != null && phase != Phase.STALK || seesItsGroup()) {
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

	/** Whether it is as near as a strike under way still lands, and as it holds on to prey. */
	private boolean beside(LivingEntity target) {
		return mob.distanceTo(target) <= mob.reach(target) + 1;
	}

	/** Whether that is its prey and it has it in its grip: it does not let go for a blow by it, unless badly hurt. */
	boolean holds(@Nullable LivingEntity other) {
		return other != null && other == prey && mob.tickCount < heldUntil && beside(prey) && !beaten();
	}

	/** Whether the other holds its head up, within so many degrees of it. */
	private boolean faces(LivingEntity other, double within) {
		if (other instanceof AnimatedMob animal && !animal.headUp()) {
			return false;
		}
		Vec3 way = mob.position().subtract(other.position());
		double to = Mth.atan2(way.z, way.x) * Mth.RAD_TO_DEG - 90;
		return Math.abs(Mth.wrapDegrees(to - other.getYHeadRot())) <= within;
	}

	/** Whether it struck and hurt it. */
	private boolean hit(LivingEntity target) {
		boolean hurt = false;
		if (target.isAlive() && beside(target) && mob.hasLineOfSight(target)) {
			shutOut.strikes(target);
			hurt = mob.doHurtTarget((ServerLevel) mob.level(), target);
			killed = !target.isAlive();
			if (killed) {
				Carcass.of(target);
			}
		}
		return hurt;
	}

	/** One tick at this hunger (0 to 1); returns the hunger to keep, which falls while it eats its kill. */
	public double tick(double hunger) {
		// Before the hit ends its hunt, or one on the hunt's first tick would not count.
		noticeHit();
		if (active() && mob.getLastHurtByMob() != null && mob.getLastHurtByMobTimestamp() >= mob.tickCount - 1
				&& !holds(mob.getLastHurtByMob())) {
			LivingEntity target = prey;
			if (target != null) {
				avoid.put(target.getId(), mob.tickCount + AVOID);
			}
			stop("hit by " + name(mob.getLastHurtByMob()));
			nextLook = mob.tickCount + SHAKEN;
		}
		if (left != null) {
			left = body.lying(left, false, this::zone);
		}
		if (beaten()) {
			rest(BEATEN);
			reason = BEATEN;
			return hunger;
		}
		if (edge.on()) {
			LivingEntity back = edge.tick(routine.hunt().stalk().approach().name(), routine.hunt().stalk().approach().speed());
			if (back != null) {
				avoid.remove(back.getId());
				nextLook = mob.tickCount;
			}
			return hunger;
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
		HuntRoutine own = own();
		Hunt hunt = own.hunt();
		if (mob.isYoung() && hunger > hunt.hungerAbove() && comeToKill()) {
			return;
		}
		List<Prey> sensed = new ArrayList<>();
		// Looking costs a pass over the animals near: not while it is not hungry.
		if (hunger > hunt.hungerAbove()) {
			List<LivingEntity> around = near(LivingEntity.class, hunt.within());
			around.sort(Comparator.comparingDouble(mob::distanceTo));
			for (LivingEntity other : around) {
				Prey seen = avoid.containsKey(other.getId()) || !mob.canAttack(other) || wouldEnd(other) ? null : sense(other);
				// Its line of sight last, as it reads every block on its way: of those it refuses only the nearest is named,
				// and none of its own species.
				if (seen != null && (own.refuses(seen) == null || sensed.isEmpty() && other.getType() != mob.getType())
						&& mob.hasLineOfSight(other)) {
					sensed.add(seen);
				}
			}
		}
		var decision = GroupHunt.choose(own, new Now(hunger, member(), sensed), mates());
		reason = decision.reason();
		if (decision.prey() == null) {
			returnToKill(hunger);
			return;
		}
		prey = (LivingEntity) mob.level().getEntity(decision.prey().id());
		mob.setTarget(prey);
		phase = routine.first();
		heldUntil = 0;
		killed = false;
		playing = false;
		chased = 0;
		last = mob.position();
		began = mob.tickCount;
		stalked = 0;
		pace.reset();
		reacts = Reaction.ticks(GroundRoutine.mass(mob), true, random.nextDouble());
		spotted = 0;
		treed = 0;
		hidden = false;
		waits = false;
		leapsOnTheRun = false;
		leapt = false;
		farthest = Double.POSITIVE_INFINITY;
		limit = hunt.time().sample(random);
		pathless = 0;
		shutOut.reset();
		way.reset();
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
		Phase was = phase;
		// On a trunk it has no weight; how long it goes on up there has its own limit (treed).
		if ((phase == Phase.CHASE || phase == Phase.FINISH) && !mob.isNoGravity()) {
			chased += mob.position().distanceTo(last);
		}
		last = mob.position();
		playing &= mob.action() != null || mob.hasWaiting();
		Prey seen = target.isAlive() ? sense(target) : null;
		double distance = mob.distanceTo(target);
		if (phase == Phase.STALK) {
			distance = way.leapTo(target);
		}
		boolean up = seen != null && follows(seen);
		treed += up ? 1 : 0;
		if (up && phase == Phase.STALK && distance <= hunt.chase().max()) {
			phase = Phase.CHASE;
			reason = "after the " + name(target) + " up its tree";
		}
		boolean upThere = climb != null && climb.huntsUpThere();
		if (!upThere && distance <= Math.max(mob.reach(target), hunt.stalk() == null ? 0 : hunt.stalk().strikeWithin())
				&& (!StraightWay.safe(mob, target.position()) || phase == Phase.STALK && !way.mayLeapAt(target))) {
			// Near, but over a ledge or lava: too far to strike, so it goes on by its path.
			distance = Double.POSITIVE_INFINITY;
		}
		boolean inReach = distance <= mob.reach(target) && mob.hasLineOfSight(target);
		boolean fights = seen != null && seen.profile().fightsBack(hunt.mass());
		boolean faced = fights && faces(target, FACES);
		waits = phase == Phase.STALK && faced && !inReach && distance <= hunt.stalk().strikeWithin();
		if (waits) {
			distance = Double.POSITIVE_INFINITY;
		} else if (phase == Phase.POUNCE && playing && faced && !rushes() && !leaps()) {
			phase = Phase.STALK;
			reason = "the " + name(target) + " turned to it";
			waits = true;
			playing = false;
			distance = Double.POSITIVE_INFINITY;
			mob.hurry(MobAnimation.DEFAULT_HURRY);
		}
		if (!beside(target)) {
			// Knocked or carried off, it is out of its grip for good.
			heldUntil = 0;
		}
		if (mob.tickCount < heldUntil && target.isAlive()) {
			target.makeStuckInBlock(Blocks.COBWEB.defaultBlockState(), DRAG);
		}
		int since = mob.tickCount - began;
		boolean stalled = phase == Phase.STALK && stalls(target);
		if (stalled && distance <= hunt.chase().max()) {
			// Prey that walks on is faster than any stalk: from where it is it runs at it.
			phase = Phase.CHASE;
			reason = NO_NEARER + ": rushes the " + name(target);
			stalled = false;
		}
		spotted = target instanceof AnimatedMob other && other.hasSpotted(mob) ? spotted + 1 : 0;
		String spotter = spotted > reacts ? name(target) : null;
		Next next = routine.next(new Progress(phase, seen != null && !target.isRemoved(), killed, pathless >= NO_PATH,
				// It runs on under prey that takes off, which may land in reach; with no path it gives up.
				phase == Phase.STALK && since >= MAX_STALK ? "stalked for " + MAX_STALK / 20 + " s"
						: stalled ? NO_NEARER
						: phase == Phase.STALK && fights && spotter != null ? "spotted by the " + spotter + ", which fights back"
						: shutOut.refuses() != null ? shutOut.refuses()
						: treed > UP_ITS_TREE ? "after it up its tree for " + UP_ITS_TREE / 20 + " s"
						: seen == null || seen.zone().equals(AIR) ? null : refuses(target, seen), distance, inReach,
				playing, chased,
				since - stalked, limit,
				spotter));
		if (next.reason() != null) {
			reason = next.reason() + (next.phase() == Phase.GIVEN_UP ? ": gave up the " + name(target) : "");
		}
		phase = next.phase();
		if (phase == Phase.CHASE && (was == Phase.STALK || was == Phase.POUNCE)) {
			burstsOutAt(target);
		}
		switch (phase) {
			case STALK -> {
				stalked++;
				if (mob.thinks()) {
					hidden = way.hiddenFrom(target);
				}
				Pace before = pace.pace();
				boolean walks = pace.next(mob.distanceTo(target), hidden || !faces(target, SEES), reacts) == Pace.WALK;
				float speed = stalkGait().speed() * way.downTo(target);
				if (pace.pace() != before) {
					reacts = Reaction.ticks(GroundRoutine.mass(mob), true, random.nextDouble());
					way.pace(speed);
				}
				if (!walks || waits) {
					// Holding still, it stays in its crouch.
					mob.holdGait(mob.rig().clip(hunt.stalk().approach().name()));
				}
				if (holdsStill()) {
					halt();
				} else {
					follow(target, speed);
				}
			}
			case CHASE -> {
				if (grabs(target)) {
					leapOnTheRun(target);
					break;
				}
				follow(target, hunt.chase().gait().speed());
				if (routine.noisy() && mob.thinks()) {
					near(AnimatedMob.class, NOISE_RANGE).forEach(o -> o.hear(GroundRoutine.NOISE, mob));
				}
			}
			case POUNCE -> {
				if (!playing) {
					strike(target, hunt.stalk().strike());
					leapTicks = 0;
					leapsOnTheRun = false;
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
					landsAt = mob.tickCount + AnimatedMob.ticks(mob.rig().clip(hunt.finish()).marks().get(HIT));
				} else if (!hunt.finishOnTheRun()) {
					carryOn(target, landsAt - mob.tickCount);
				} else if (!inReach) {
					follow(target, hunt.chase().gait().speed());
				}
			}
			case KILLED -> {
				phase = null;
				prey = null;
				mob.setTarget(null);
				playing = false;
				halt();
				Entity lies = body.take(target);
				kill = at(lies == null ? target : lies);
				newKill(false);
			}
			case GIVEN_UP -> {
				phase = null;
				prey = null;
				mob.setTarget(null);
				halt();
				Entity lies = hunt.group() && !target.isAlive() ? body.take(target) : null;
				if (lies != null) {
					// A mate made the kill: one kill, and the group eats from it.
					kill = at(lies);
					// Only the one that made the kill carries it.
					newKill(true);
				} else {
					avoid.put(target.getId(), mob.tickCount + AVOID);
					if (routine.ambushes() && routine.hunt().stalk() != null && edge.starts(target)) {
						reason = "waits at the edge for the " + name(target);
					}
				}
			}
		}
	}

	/** Whether its stalk has come no block nearer for too long, as with prey that walks on. */
	private boolean stalls(LivingEntity target) {
		double off = mob.distanceTo(target);
		if (off <= farthest - 1) {
			farthest = off;
			nearerAt = mob.tickCount;
		}
		farthest = Math.max(farthest, off);
		return mob.tickCount - nearerAt >= STALLED;
	}

	private void strike(LivingEntity target, String clip) {
		halt();
		face(target.position());
		mob.play(clip);
		playing = true;
	}

	/**
	 * Whether a leap out of its run would land on its prey, for a hunter whose stalk ends in a leap and that has not leapt
	 * yet. With no crouch it has no push up or down a slope, and it does not leap at prey out on thin branches.
	 */
	private boolean grabs(LivingEntity target) {
		HuntRoutine.Stalk stalk = routine.hunt().stalk();
		return stalk != null && !leapt && !strikesOnTheRun() && mob.onGround()
				&& mob.distanceTo(target) <= stalk.strikeWithin() && Math.abs(target.getY() - mob.getY()) <= LEVEL
				&& grab(target).lands(LEAP_TO, runs(), mob.reach(target))
				&& !target.getBlockStateOn().is(BlockTags.LEAVES) && mob.hasLineOfSight(target) && way.mayLeapAt(target);
	}

	/** Its pounce without the crouch: it runs on until it leaves the ground. */
	private void leapOnTheRun(LivingEntity target) {
		Clip clip = mob.rig().clip(routine.hunt().stalk().strike());
		halt();
		face(target.position());
		mob.playFrom(clip.name(), clip.loopEnd());
		phase = Phase.POUNCE;
		reason = "leaps at the " + name(target) + " on the run";
		playing = true;
		leapsOnTheRun = true;
		leapTicks = takeOff(clip) - LEAP_FROM;
	}

	/** Its prey as it runs, seen from it. */
	private Grab grab(LivingEntity target) {
		return new Grab(target.getX() - mob.getX(), target.getZ() - mob.getZ(), target.getX() - target.xo,
				target.getZ() - target.zo);
	}

	/** Blocks it gets on in a tick of its chase. */
	private double runs() {
		return routine.hunt().chase().gait().speed() / SECOND;
	}

	/** The way its run still carries it in a strike that lands in so many ticks, after prey that runs off under it. */
	private void carryOn(LivingEntity target, int ticks) {
		if (ticks > 0 && mob.onGround()) {
			face(target.position());
			Grab.Step on = grab(target).step(ticks, runs(), mob.reach(target));
			Vec3 step = new Vec3(on.x(), 0, on.z());
			if (way.landsAfter(step, mob.getY()) && mob.restsAfter(step)) {
				mob.move(MoverType.SELF, step);
			}
		}
	}

	/**
	 * The clip leaps on the spot after its crouch, the loop; the game carries it on to its prey meanwhile, which
	 * may run off under it: it steers to where that will be when it lands, as fast as its leap goes. A strike without a crouch
	 * has no leap ({@link #rushes}). Out of a chase it leaps with no crouch, as fast as it ran.
	 */
	private void leap(LivingEntity target) {
		Clip clip = mob.action();
		if (clip == null || !clip.hasLoop() || !clip.name().equals(routine.hunt().stalk().strike())) {
			return;
		}
		// Played once, a clip runs straight on through its loop.
		int from = takeOff(clip);
		int to = from + LEAP_TO - LEAP_FROM;
		if (leapsOnTheRun && leapTicks < from) {
			carryOn(target, to - leapTicks);
		} else if (leapTicks >= from && leapTicks < to) {
			face(target.position());
			double most = Math.max(routine.hunt().stalk().strikeWithin() / (to - from), leapsOnTheRun ? runs() : 0);
			Grab.Step on = grab(target).step(to - leapTicks, most, mob.reach(target) - WELL_WITHIN);
			Vec3 step = new Vec3(on.x(), 0, on.z());
			if (leapTicks == from) {
				leapt = true;
				leapY = mob.getY();
				leapsUpOrDown = Math.abs(target.getY() - leapY) > mob.maxUpStep();
			}
			step = way.landsAfter(step, leapY) && (leapsUpOrDown || mob.restsAfter(step)) ? step : Vec3.ZERO;
			mob.move(MoverType.SELF, leapsUpOrDown ? bowed(target, step, (leapTicks + 1.0 - from) / (to - from)) : step);
		} else if (leapTicks == to) {
			// Down: one hit if it landed on prey it may still take, then the bite or the chase at once.
			if (takes(target) && hit(target) && sense(target).profile().mass() <= HOLDS * routine.hunt().mass()) {
				heldUntil = mob.tickCount + HOLD;
			}
			mob.hurry(MobAnimation.DEFAULT_HURRY);
		}
		leapTicks++;
		if (leapTicks == from + 1) {
			burstsOutAt(target);
		}
	}

	/** Its prey takes it in from now on, once this no longer counts as stalking. */
	private void burstsOutAt(LivingEntity target) {
		if (target instanceof AnimatedMob animal) {
			animal.rushedBy(mob);
		}
	}

	/**
	 * This step of a leap to prey higher or lower than it, in a bow over the steps between and without a fall.
	 *
	 * @param part how much of the leap is over after it
	 */
	private Vec3 bowed(LivingEntity target, Vec3 step, double part) {
		mob.setDeltaMovement(mob.getDeltaMovement().horizontal());
		mob.resetFallDistance();
		double y = Mth.lerp(part, leapY, target.getY()) + 4 * LEAP_BOW * part * (1 - part);
		return new Vec3(step.x, Mth.clamp(y - mob.getY(), -LEAP_CLIMB, LEAP_CLIMB), step.z);
	}

	/**
	 * After its prey: straight at it wherever the ground carries it there, else by a path once a think. A rush keeps to
	 * paths: a straight move would hurry out its strike, which allows no gait.
	 */
	private void follow(LivingEntity target, float speed) {
		if (climb != null && (climb.huntsUpThere() || TreeClimb.up(target))) {
			boolean on = climb.after(target) && TreeClimb.up(target);
			if (mob.thinks()) {
				pathless = on ? 0 : pathless + 1;
			}
			return;
		}
		if (climb != null && climb.quarry() != null) {
			climb.leaves();
		}
		way.steps();
		if (!mob.thinks() && (mob.isMoving() || !mob.getNavigation().isDone()) || !mob.onGround()) {
			return;
		}
		boolean near = Math.hypot(target.getX() - mob.getX(), target.getZ() - mob.getZ()) <= STEP_TO
				&& Math.abs(target.getY() - mob.getY()) <= mob.maxUpStep();
		Vec3 place = near || mob.thinks() ? place(target) : null;
		boolean rushes = phase == Phase.POUNCE && rushes();
		if (near && mob.hasLineOfSight(target) && !rushes) {
			Vec3 to = place != null && StraightWay.safe(mob, place) ? place : target.position();
			if (StraightWay.safe(mob, to)) {
				pathless = 0;
				mob.move(to, speed);
				return;
			}
		}
		if (!mob.thinks()) {
			return;
		}
		if (!rushes && way.runsAt(target, place == null ? target.position() : place, speed)) {
			pathless = 0;
			return;
		}
		mob.stopMove();
		Path path = place == null ? null : mob.getNavigation().createPath(BlockPos.containing(place), 0);
		if (path == null || !path.canReach()) {
			path = mob.getNavigation().createPath(target, 1);
		}
		if (path != null && path.canReach() && path.getNodeCount() == 1) {
			// Beside its prey already and yet out of reach, as below one that hangs over the edge of a step: right up to it.
			path = mob.getNavigation().createPath(target, 0);
		}
		if (path != null && path.canReach()) {
			pathless = 0;
			mob.getNavigation().moveTo(path, mob.speedModifier(speed));
		} else {
			pathless++;
		}
	}

	/** Its own place at the prey its group runs after, see {@link HuntWay#inPack}; null with no mate after it. */
	private @Nullable Vec3 place(LivingEntity target) {
		if (!routine.hunt().group()) {
			return null;
		}
		List<AnimatedMob> pack = new ArrayList<>(near(AnimatedMob.class, routine.hunt().within()));
		pack.removeIf(o -> o.getType() != mob.getType() || o.getTarget() != target);
		if (pack.isEmpty()) {
			return null;
		}
		pack.add(mob);
		pack.sort(Comparator.comparingInt(Entity::getId));
		return way.inPack(pack, target);
	}

	/** Whether it sees prey its hunt takes within these blocks, hungry or not. */
	boolean preyWithin(double blocks) {
		return near(LivingEntity.class, blocks).stream().anyMatch(other -> {
			Prey seen = mob.canAttack(other) ? sense(other) : null;
			return seen != null && own().refuses(seen) == null && mob.hasLineOfSight(other);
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
		String zone = Wading.zoneAt(hunter, other.position(), site);
		if (!profile.places().contains(zone)) {
			zone = Wading.zoneAt(hunter, other.position(), GroundSite.GRASS);
		}
		if (!zone.equals(GroundSite.GROUND)) {
			return zone;
		}
		return TreeClimb.up(other) ? ClimbRoutine.TREE : GroundRoutine.aerial(other) ? AIR : zone;
	}

	private String zone(Entity other) {
		return Wading.zoneAt(mob, other.position(), GroundSite.GRASS);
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

	/** Whether it hunts in a group and has any member of it in sight, whatever that one does. */
	private boolean seesItsGroup() {
		return routine.hunt().group() && near(AnimatedMob.class, routine.hunt().within()).stream()
				.anyMatch(o -> o.getType() == mob.getType() && mob.hasLineOfSight(o));
	}

	/** The members of its group in sight that hunt, and what, as each shows by its target; asked only for a group hunt. */
	private List<GroupHunt.Mate> mates() {
		if (!routine.hunt().group()) {
			return List.of();
		}
		return near(AnimatedMob.class, routine.hunt().within()).stream()
				.filter(o -> o.getType() == mob.getType() && o.getTarget() != null && mob.hasLineOfSight(o))
				.map(o -> new GroupHunt.Mate(o.getId(), o.getTarget().getId(), mob.distanceTo(o)))
				.toList();
	}

	private <T extends LivingEntity> List<T> near(Class<T> type, double within) {
		return mob.level().getEntitiesOfClass(type, mob.getBoundingBox().inflate(within),
				o -> o != mob && o.isAlive() && mob.distanceTo(o) <= within);
	}

	// --- Its kill --------------------------------------------------------------------------------------------

	private double eat(Seen at, double hunger) {
		boolean eating = meal.phase() == PredatorFeedDriver.Phase.EATING;
		at = kill = body.lying(at, eating, this::zone);
		// Its finish plays out first.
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
		Entity lies = body.lying(to);
		String clip = routine.eatKill().clip();
		if (!eating && place.goesRound(to, stand.off(lies, to, clip), routine.hunt().chase().gait().speed())) {
			reason = "going round its kill to a free side";
			return hunger;
		}
		double atFood = stand.within(lies, to, clip, eating, killTries >= KILL_TRIES);
		if (!eating && to.distanceTo(mob.position()) > atFood) {
			if (body.inAir()) {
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
			if (carries == null || !carries.isFrom(mob.blockPosition(), PlaceSearches.MOVED)) {
				carries = placeSearch();
			}
			if (carries != null) {
				carries.goOn();
				if (!carries.done()) {
					mob.stopMove();
					reason = "looks for its " + routine.carry().to().place() + " with its kill";
					return hunger;
				}
			}
			decided = true;
			destination = carries == null ? null : carryTo(carries.best());
			carries = null;
			if (destination != null) {
				pickUp();
				mob.stopMove();
				carryTries = 0;
				return hunger;
			}
		}
		if (!eating && stand.stepsBack(lies, to, clip)) {
			reason = "stepping back from its kill";
			return hunger;
		}
		var step = meal.tick(mob.getX(), mob.getY(), mob.getZ(), hunger, List.of(at), atFood);
		reason = step.reason();
		switch (step.phase()) {
			case EATING -> {
				if (!eating) {
					halt();
					killTries = 0;
					face(to);
					mob.start(clip);
				}
				body.eat(meals, routine.returns(), meal.ticksLeft());
			}
			case GOING -> {
				// Pushed off it: the clip ends, then it walks back.
				meal.stop();
				mob.release();
			}
			case IDLE -> {
				boolean finished = step.behaviour() != null;
				if (finished && ++meals <= routine.returns()) {
					// The kill stays where it lies for the next meal.
					left = at;
				} else if (finished) {
					body.eatenUp();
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
		carries = null;
		stand.reset();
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

	/** A young one to what another of its kind has killed, to eat with it; false with no such kill in sight. */
	private boolean comeToKill() {
		Entity lies = body.shares(routine.hunt().within(), c -> !avoid.containsKey(c.getId()) && mob.hasLineOfSight(c));
		if (lies == null) {
			return false;
		}
		avoid.put(lies.getId(), mob.tickCount + AVOID);
		kill = at(lies);
		newKill(true);
		reason = "comes to eat with its kind";
		return true;
	}

	// --- Carrying it -----------------------------------------------------------------------------------------

	boolean carrying() {
		return destination != null;
	}

	/** Its search for the marked place it carries its kill to; null (with the reason) when it eats where it killed. */
	private @Nullable PlaceSearch placeSearch() {
		Carry carry = routine.carry();
		if (carry == null) {
			return null;
		}
		String refused = KillCarry.refuses(carry, site.place(mob.level(), mob.blockPosition()), threat(carry));
		if (refused != null) {
			reason = refused;
			return null;
		}
		return KillCarry.search(mob.blockPosition(), routine.hunt().within(),
				pos -> carry.to().passes(site.place(mob.level(), pos)));
	}

	/** That place, null (with the reason) with none or no way there. */
	private @Nullable BlockPos carryTo(@Nullable BlockPos place) {
		String to = routine.carry().to().place();
		Path path = place == null ? null : mob.getNavigation().createPath(place, 0);
		if (path == null || !path.canReach()) {
			reason = "no " + to + " in reach, eats where it killed";
			return null;
		}
		reason = "carrying its kill to the " + to;
		return place;
	}

	/**
	 * Blocks to the nearest threat within the carry's {@code threat_within}, infinite with none or when the plan has none.
	 * shortcut: a threat is a player who can be hurt or what {@link GroundRoutine#fears} says.
	 */
	private double threat(Carry carry) {
		Double within = carry.threatWithin();
		return within == null ? Double.POSITIVE_INFINITY : near(LivingEntity.class, within).stream()
				.filter(o -> o instanceof Player player ? !player.isCreative() && !player.isSpectator()
						: GroundRoutine.fears(mob, o))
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
		body.hold();
	}

	/** Ends the carry: the kill lies where the hunter stands, and it eats there (or goes on eating after a stop). */
	private void setDown(String why) {
		reason = why;
		destination = null;
		halt();
		pickUp();
		body.letGo();
	}

	private void leaveKill(String why) {
		destination = null;
		reason = why;
		kill = null;
		if (left == null) {
			body.forget();
		} else {
			body.letGo();
		}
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

	private void face(Vec3 target) {
		if (target.subtract(mob.position()).horizontalDistance() < UNDER_IT) {
			return;
		}
		float yaw = (float) (Mth.atan2(target.z - mob.getZ(), target.x - mob.getX()) * Mth.RAD_TO_DEG) - 90.0F;
		mob.setYRot(yaw);
		mob.setYBodyRot(yaw);
		mob.setYHeadRot(yaw);
	}

	private static String name(Entity entity) {
		return EntityType.getKey(entity.getType()).getPath();
	}
}
