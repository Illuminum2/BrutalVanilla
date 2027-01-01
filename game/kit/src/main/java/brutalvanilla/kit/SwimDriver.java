package brutalvanilla.kit;

import brutalvanilla.anim.Clip;
import brutalvanilla.kit.GroundSeason.Season;
import brutalvanilla.kit.GroundTime.Gate;
import brutalvanilla.kit.SwimRoutine.Choice;
import brutalvanilla.kit.SwimRoutine.Decision;
import brutalvanilla.terrain.Escape.Threat;
import brutalvanilla.terrain.Shore;
import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Random;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.IntStream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Server-side, one swimmer (#448): tells its {@link SwimRoutine} the zone it is in, the food it sees there or at its
 * own level further off, whether water is in reach, where its rest place on land is and whether its rest window is
 * open, and carries out the choice. It swims at its {@code profile.moves.swim} speed and keeps afloat at the surface.
 * One that {@link SwimRoutine#dives} wanders and feeds below it too, and comes up when its breath, the game's own air
 * supply, runs low.
 * To rest at a place on land it swims towards it, climbs out where the shore stops it and walks on ({@link
 * SwimRoutine.Ashore}); rested, it heads back. A plan with a {@link SwimRoutine.HaulOut} plays its clip at the shore
 * while the body goes up and over the edge. A hit wakes it, and it does not rest again until it has recovered ({@link
 * HitRecovery}). A plan with {@link SwimThreats} watches a threat, floating or standing still and facing it, and flees
 * it: on land to the nearest water, in the water away from the threat. Another's warning drives it off as it does a
 * ground animal ({@link HuntRoutine.Profile#givesWayTo}).
 *
 * <p>It goes straight. On land, on its way back to the water or to a place ashore, it walks round what stops it, and in
 * the water it finds its way round ({@link WaterWay}), but not up a shore, in a flight or a charge.
 * shortcut: elsewhere it gives a place up for a while when something is in the way.
 * A swimmer with no water in reach walks to the water it left, or on until it finds some ({@link #seeksWater}); on a lead
 * it waits.
 */
public final class SwimDriver implements AnimalRoutine {
	private static final int THINK = 10;
	private static final int SECOND = 20;
	/**
	 * Blocks below the surface where {@code deep} starts ("far below the surface", style/places.toml). Provisional: no
	 * plan or vocabulary entry gives a number.
	 */
	private static final double DEEP = 8;
	/** How far below the top of its block still water lies. */
	private static final double LIP = 1 / 9.0;
	/** How far below its block's top a fish keeps its back, just under the water. */
	private static final double UNDER = 0.15;
	/** How far the eyes of one that breathes stay above the water it floats in, or it would drown. */
	private static final double EYES_OUT = 1 / 16.0;
	/** Blocks from a target that count as there. */
	private static final double ARRIVED = 0.6;
	/** Provisional: ticks below after which a diver that floats still between its swims goes up for that, breath or not. */
	private static final int BELOW = 40 * SECOND;
	/** So near the middle of the block it lies down on that it goes no nearer. */
	private static final double CLOSE = 0.3;
	private static final String BANK = "bank";
	/** Blocks from where it wants to get into the water that a path there may end. */
	private static final double NEAR_LANDING = 1.5;
	/** Points across a block that a swimmer heads for on its way into the water: the middle, then its sides. */
	private static final double[] WITHIN = {0.5, 0, 1};
	/** The same for food, so that its feet are in the food's own block. */
	private static final double AT_FOOD = 0.3;
	/** The same for a turn of its way round: past it, a body as wide as the gap has to fit. The game drops smaller steps. */
	private static final double AT_TURN = 0.005;
	/** Provisional: seconds until it looks for a way round again after it found none. */
	private static final int NO_WAY = 10;
	/** Ticks a pastime has to last for the animal to doze in it: the seal's bask, not a wallow. */
	private static final int DOZES_FROM = 60 * SECOND;
	/** Provisional: ticks a sleeper with its head down takes to come to itself. */
	private static final int ROUSES = 9;
	/** Blocks a tick it goes up or down at most, and blocks above a dive's block its feet stay, to be inside it. */
	static final double CLIMB = 0.1, IN_BLOCK = 0.25;
	/** Blocks its mouth goes into the bed as it feeds off it: a pixel. */
	private static final double DIG = 1 / 16.0;
	/**
	 * Provisional: ticks without getting half a block on after which it gives its place ashore up, and blocks round the
	 * place that count as the same one.
	 */
	private static final int STUCK = 5 * SECOND, SAME_SHORE = 3;
	/** The same on its way to a place to breathe, where its breath is already low. Provisional. */
	private static final int STUCK_FOR_AIR = 2 * SECOND;
	/** The same for any other swim, after which it leaves off that way, and blocks from there within which it does. Provisional. */
	private static final int HELD_UP = 3 * SECOND, HELD_NEAR = 2;
	/** Upward speed out of the water at a shore that stops it, blocks per tick: the game's own for a swimming mob. */
	static final double CLIMB_OUT = 0.3;
	/** Longest it goes on over the edge of a bank above the water: shortcut, a guess of about a second. */
	private static final int LEAVING = SECOND;
	/**
	 * Shares of a haul-out clip at which the body rises, goes forward and settles; before that it reaches for the edge.
	 * Provisional: the card does not say when the body leaves the water.
	 */
	private static final double RISE_FROM = 0.3, OVER_FROM = 0.6, OVER_TO = 0.95;
	/**
	 * Seconds an action may take to end when it only starts to watch, and degrees a tick it turns to a threat.
	 * Provisional, as the ground routine's.
	 */
	private static final float ALERT_HURRY = 0.6F, TURN = 15;
	/** Ticks until it looks again for a rest place or food it found none of, and for one it did not get to. */
	private static final int LOOK_AGAIN = 5 * SECOND, TRY_AGAIN = 30 * SECOND;
	/** Share of its swim speed at which it goes on at the surface until it has its breath back, and how far at a time. Provisional. */
	private static final float SLOWLY = 0.25F;
	private static final int ON = 6;
	/** Blocks a swim has to take it farther from a threat that is close by to count as a way out. Provisional. */
	private static final double GAINS = 4;
	/** Blocks of the world one look for food reads, about: down to the bed. */
	private static final int FOOD_LOOKS = 8;
	/** Ticks it waits for that search before it wanders on meanwhile. Provisional. */
	private static final int WAITS = 60;
	private static final String LOOKS = "looks for a place on land";
	/** Longest search for water, a rest place and a column's floor, in blocks. */
	private static final int SEARCH = PlaceSearch.REACH;
	/** Provisional: blocks it walks on with no water in reach before it looks again, less than it sees water. */
	private static final int STRETCH = 12;
	/** Provisional: stretches that took it no nearer to the water it left until it looks for other water. */
	private static final int TRIES = 6;
	/** Seconds it keeps in hand to a shore: until its next look at the hunter. */
	private static final double HEAD_START = 0.5;
	private final SwimRoutine routine;
	private final Gate window;
	private final float speed;
	private final AnimatedMob mob;
	private final GroundSite site;
	private final Random random;
	private final SwimCalls calls;
	private final HitRecovery recovery;
	private final Glance glance;
	private final HeadTurns turns;
	/** Null for one no food in a player's hand draws. */
	private final @Nullable Tempt tempt;
	private final @Nullable SwimThreats threats;
	/** Its hunt from the water, null for one that does not hunt (#450). */
	private final @Nullable WaterHuntDriver hunt;
	private final Function<LivingEntity, HuntRoutine.@Nullable Profile> profiles;
	/** The one that warned it off, and it has yet to move away from. */
	private @Nullable AnimatedMob yielded;
	/** Whether it answered a threat at its last tick. */
	private boolean answering;
	/** Its charge has struck, and the strike may still play. */
	private boolean struck;
	private double hunger;
	private double tired;
	private final NeedClock clock = new NeedClock();
	/** 0 to 1, of its {@link SwimRoutine.Urged} or a call that waits for it, saved with {@link Needs}. */
	private double urge;
	/** The season where it is, null while unknown: then no urge rises. */
	private Function<BlockPos, @Nullable Season> seasons = place -> null;
	private @Nullable Choice current;
	private GroundPlan.@Nullable Action action;
	private int holdLeft, holdTotal;
	/** The age at which it slides off its bed into the water, woken with its head down. */
	private int slidesAt;
	/** The height of its feet while it feeds below the surface. */
	private double feedY;
	/** The same while it sleeps in the water: on the floor under it. */
	private double bedY;
	/** Coming up for air until it has its breath back. */
	private boolean surfacing;
	/** Whether it has taken its breath since it came up. */
	private boolean breathed;
	/** With no open water beside it, it comes up through the falling water over it. */
	private boolean upFall;
	/** With no air in reach at all it swims about under what is over it, and looks again from elsewhere. */
	private boolean seeking;
	/** Has blown and swims on at the surface, until it has its breath back. */
	private boolean drifts;
	/** Swimming after its group, until a member is near enough again. */
	private boolean following;
	/** Where it gets into the water, and the tick from which it may look for another path there. */
	private @Nullable Vec3 landing;
	/** Where it last was in its water, which it walks back to from out of reach; null once it has looked there in vain. */
	private @Nullable Vec3 lastWater;
	/** The nearest it got to that on its way back, and how many stretches since then took it no nearer. */
	private double nearest;
	private int noNearer;
	/** Its way on while no water is in reach: which way, where its last stretch began, and how many there were. */
	private @Nullable Vec3 heading;
	private Vec3 stretchFrom = Vec3.ZERO;
	private int stretches;
	/** Whether it flees over land, with no water in reach to flee to. */
	private boolean inland;
	/** When it may look for its next way over land: with none, or a blocked one, it does not ask on every think. */
	private int nextInland;
	/** Where on land it flees to from a hunter that takes nothing there, null without. */
	private @Nullable Vec3 haven;
	/** Until when it counts as cornered: no way out in the water or over a bank. */
	private int corneredUntil;
	private int nextPath;
	private final Edge edge = new Edge();
	private @Nullable Vec3 target;
	private int targetUntil;
	/** Its way round something to {@link #wayTo}, its next turn first, empty while it goes straight; and when it may look for one. */
	private final ArrayDeque<Vec3> way = new ArrayDeque<>();
	private Vec3 wayTo = Vec3.ZERO;
	private int nextWay;
	/** Where it last got on as it swam, and when. */
	private Vec3 swamTo = Vec3.ZERO;
	private int swamOn;
	/** Where something last held it up, which way it was going, and until when it does not go that way from there. */
	private Vec3 heldAt = Vec3.ZERO, heldWay = Vec3.ZERO;
	private int heldUntil;
	/** When it may go after its group again. */
	private int nextFollow;
	/** The rest place on land last found in reach, and the tick it may look for one again. */
	private @Nullable BlockPos shore;
	private int nextShore;
	private final PlaceSearches searches;
	/** Its search for open water to breathe in, apart as it goes on whatever it does and holds up no choice. */
	private final Breath breath;
	/** The pastime it looks for a place for. */
	private GroundPlan.@Nullable Pastime sought;
	/** Where it last got on on its way ashore, and when. */
	private Vec3 gotTo = Vec3.ZERO;
	private int gotOn;
	/** The places ashore and those in the water from land it could not get to, each with the tick until which it looks for another. */
	private final Map<BlockPos, Integer> noShore = new HashMap<>(), noWater = new HashMap<>();
	/** The tick it may look for a place to breathe at again. */
	private int nextAir;
	/** The food last found elsewhere, and the tick it may look for some again. */
	private @Nullable BlockPos meal;
	private int nextMeal;
	/** Its search for that, over the ticks; null while it does not look. */
	private @Nullable PlaceSearch larder;
	private int larderFrom;
	/** Whether this way ashore has played its haul-out, and when that clip began and ends. */
	private boolean hauled;
	private int haulFrom, haulTo;
	/** One per pastime of its plan: its {@code now_and_then} came up, or the lab asked for it, and it has not played yet. */
	private final boolean[] due;
	/** The lab asked for a pastime: an idle one is then taken instead of a wander. */
	private boolean forced;
	/** The behaviour that ended since the last decision, for {@code after}. */
	private @Nullable String ended;
	/** The pastime it comes up or goes ashore for; null once it plays. */
	private GroundPlan.@Nullable Pastime going;
	/** The home of its wander on land while it is there; null in the water. */
	private @Nullable BlockPos bank;
	/** The hurt animal it heard and swims to, and the tick it gives that up. */
	private @Nullable LivingEntity comeTo;
	private int comeUntil;
	private int nextChoice;
	/** Until when it floats still after a wander. */
	private int stillUntil;
	/** When it was last at the surface. */
	private int lastAfloat;
	private String reason = "settling";
	private final LyingPlace lying;
	/** Where it settled for a place to lie, null for none yet. */
	private @Nullable Vec3 settled;
	/** The clip in which it looks up from its sleep on land, one that holds all its sleep holds; null for a plan with none. */
	private final @Nullable String looksUp;

	/**
	 * @param window the times of day of its rest ({@code time_is} in the rest's {@code starts}), {@link Gate#ANY} with
	 *               none
	 * @param speed  blocks per second in water, its {@code profile.moves.swim} gait's
	 * @param site   the food at its feet; the zone it works out itself, from the water around it
	 */
	public SwimDriver(SwimRoutine routine, Gate window, float speed, AnimatedMob mob, GroundSite site, long seed) {
		this(routine, window, speed, null, mob, site, seed);
	}

	/** As above, with its plan's alert and flee, null where they wait. */
	public SwimDriver(SwimRoutine routine, Gate window, float speed, SwimThreats.@Nullable Plan threats,
			AnimatedMob mob, GroundSite site, long seed) {
		this(routine, window, speed, threats, null, other -> null, mob, site, seed);
	}

	/**
	 * As above, with its hunt from the water (the crocodile's, whose routine has no feed), null for none.
	 *
	 * @param profiles what its diet asks of an animal, as for {@link HuntDriver}; null for one that is nobody's prey
	 */
	public SwimDriver(SwimRoutine routine, Gate window, float speed, SwimThreats.@Nullable Plan threats,
			WaterHuntDriver.@Nullable Plan hunt, Function<LivingEntity, HuntRoutine.@Nullable Profile> profiles,
			AnimatedMob mob, GroundSite site, long seed) {
		this.routine = routine;
		this.window = window;
		this.speed = speed;
		this.mob = mob;
		this.site = site;
		this.profiles = profiles;
		due = new boolean[routine.pastimes().size()];
		random = new Random(seed);
		calls = new SwimCalls(routine.calls(), mob, random);
		recovery = new HitRecovery(mob, routine.rest().recovery());
		glance = new Glance(mob);
		turns = new HeadTurns(mob, routine.rest().action().clip(), seed);
		lying = new LyingPlace(mob);
		searches = new PlaceSearches(mob);
		breath = new Breath(mob, () -> Math.min(routine.range(), SEARCH));
		SwimRoutine.Ashore ashore = routine.rest().ashore();
		looksUp = ashore == null || threats == null ? null : routine.pastimes().stream()
				.filter(p -> p.at().equals(ashore.at()) && mob.rig().clip(p.action().clip()).hasLoop()
						&& mob.rig().clip(p.action().clip()).claims()
								.containsAll(mob.rig().clip(routine.rest().action().clip()).claims()))
				.map(p -> p.action().clip()).findFirst().orElse(null);
		tempt = routine.tempt().isEmpty() ? null : new Tempt(mob, routine.tempt());
		recovery.tempt = tempt;
		this.threats = threats == null ? null : new SwimThreats(threats, routine.young(), mob, recovery, random, turns);
		if (this.threats != null) {
			this.threats.leavesWhen(this::leavesFor);
			this.threats.corneredWhen(() -> mob.tickCount < corneredUntil);
			this.threats.onFoundOut(() -> {
				haven = null;
				target = null;
				nextInland = 0;
			});
		}
		this.hunt = hunt == null ? null : new WaterHuntDriver(hunt, mob, profiles, seed, site);
		hunger = random.nextDouble();
		tired = random.nextDouble();
		if (mob.isYoung() && routine.young() != null) {
			mob.getAttribute(Attributes.SCALE).setBaseValue(routine.young().scale());
		}
		if (this.hunt != null) {
			mob.showKill(new Kill());
		}
	}

	/** Its kill as those round it find it: one on land by those that walk, one in the water by swimmers ({@link FoodSignal}). */
	private final class Kill implements FoodSignal.Holder {
		@Override
		public PredatorFeedDriver.@Nullable Seen kill() {
			return lying(false);
		}

		@Override
		public PredatorFeedDriver.@Nullable Seen sunkKill() {
			return lying(true);
		}

		private PredatorFeedDriver.@Nullable Seen lying(boolean inWater) {
			PredatorFeedDriver.Seen kill = hunt.carrying() ? null : hunt.kill();
			return kill == null
					|| water(mob.level(), BlockPos.containing(kill.x(), kill.y(), kill.z())) != inWater ? null
					: new PredatorFeedDriver.Seen(kill.id(), kill.x(), kill.y(), kill.z(), kill.zone(), false,
							kill.hunterAtIt());
		}

		@Override
		public void giveWay(AnimatedMob to) {
			hunt.giveWay("gave way to the " + EntityType.getKey(to.getType()).getPath());
			reason = hunt.reason();
			nextChoice = 0;
		}
	}

	/** Where it gets the season from; without it none is known. */
	public void seasons(Function<BlockPos, @Nullable Season> seasons) {
		this.seasons = seasons;
	}

	@Override
	public void rates(NeedRates rates) {
		clock.rates(rates);
	}

	public Needs needs() {
		return new Needs(hunger, tired, urge, hunt == null ? null : hunt.saved());
	}

	/** Takes up saved drives and its hunt's kill. */
	public void restore(Needs needs) {
		hunger = needs.hunger();
		tired = needs.tired();
		urge = needs.urge();
		if (hunt != null && needs.kill() != null) {
			hunt.restore(needs.kill());
		}
	}

	/** Set the drives for a repeatable observation. */
	public void drives(double hunger, double tired) {
		this.hunger = hunger;
		this.tired = tired;
		nextChoice = 0;
		nextShore = 0;
		noShore.clear();
		searches.forget();
		breath.forget();
		sought = null;
		noWater.clear();
		breath.triesAgain();
		nextAir = 0;
		nextMeal = 0;
		larder = null;
	}

	/** As above; {@code pastimeDue} makes its pastimes due and its urge full. */
	public void drives(double hunger, double tired, boolean pastimeDue) {
		drives(hunger, tired);
		urge = pastimeDue ? 1 : 0;
		forced = pastimeDue;
		calls.set(pastimeDue);
		if (pastimeDue) {
			Arrays.fill(due, true);
		}
	}

	public String behaviour() {
		if (answering) {
			return threats.behaviour();
		}
		if (hunting()) {
			return hunt.behaviour();
		}
		if (surfacing) {
			return "surface";
		}
		if (current == null) {
			return "idle";
		}
		return switch (current) {
			case FEED, REST, CALL -> action.name();
			case PASTIME -> (going != null ? going.action() : action).name();
			case WANDER -> "wander";
			// One that has just lost its parent or grown up may have no rule to follow by any more.
			case FOLLOW -> follow() == null ? "idle" : follow().name();
			case STROLL -> routine.stroll().name();
			case COME -> "come";
			case TEMPT -> "tempt";
			case RETURN, SEEK -> "back to the water";
			case TO_BED -> "down to " + routine.rest().action().name();
			case TO_FOOD -> "to " + routine.feed().source().name();
			case ASHORE -> going != null && !hauling() ? "to " + going.action().name() : hauling() ? routine.rest().ashore().haulOut().name() : routine.rest().ashore().way();
		};
	}

	public String reason() {
		return answering ? threats.reason() : hunting() ? hunt.reason() : reason;
	}

	/** The gait it moves in, {@code stand} when it does not. */
	public String gait() {
		if (hunting()) {
			return hunt.gait();
		}
		if (current == Choice.STROLL && !answering) {
			return routine.stroll().gait();
		}
		if (target == null && !mob.isMoving()) {
			return "stand";
		}
		Clip gait = mob.movingRig().gaitFor(mob.isInWater() ? swimSpeed() : landSpeed());
		return gait == null ? "stand" : gait.name();
	}

	/** The zone it is in now. */
	public String zone() {
		return zoneAt(mob.level(), mob.position(), mob.getBbHeight(), site);
	}

	/**
	 * A mark of its clip. The strike's {@code hit} lands on the threat if it is still within reach, as the ground
	 * routine's; a hunt's finish lands at its own {@code hit}.
	 */
	public void mark(String mark) {
		if (hunt != null) {
			hunt.mark(mark);
		}
		calls.mark(mark);
		LivingEntity threat = charging() ? threats.threat() : null;
		if (mark.equals("hit") && struck && threat != null && threat.isAlive()
				&& mob.distanceTo(threat) <= mob.reach(threat) + 1) {
			mob.doHurtTarget((ServerLevel) mob.level(), threat);
		}
	}

	/**
	 * Another's warning display, answered as {@link GroundRoutine} does: aimed at this one, awake and only moving about or
	 * stalking, it breaks off and moves away when it is the one to give way.
	 */
	private void warnedBy(Entity from) {
		if (!(from instanceof AnimatedMob other) || other.earTargetId() != mob.getId() || answering || surfacing
				|| !(free() || current == Choice.FOLLOW || current == Choice.COME)) {
			return;
		}
		HuntRoutine.Profile own = profiles.apply(mob);
		HuntRoutine.Profile its = profiles.apply(other);
		if (own == null || its == null || !own.givesWayTo(its) || hunt != null && !hunt.warnedOff(other)) {
			return;
		}
		halt();
		reason = warnedOffBy(other);
		comeTo = null;
		nextChoice = 0;
		yielded = other;
	}

	/**
	 * Off from the one it gave way to: in the water as it flees, on land as a ground animal walks off. False with no way,
	 * as for one out of the water that never walks or a draw that found none far enough.
	 */
	private boolean walksOff(AnimatedMob from) {
		Vec3 to = null;
		if (mob.isInWater()) {
			double[] point = routine.fleeTarget(random, mob.getX(), mob.getY(), mob.getZ(), from.getX(), from.getZ(),
					this::zoneOnWay);
			to = point == null ? null : new Vec3(point[0], point[1], point[2]);
		} else if (threats == null || threats.plan().flee().run() > 0) {
			to = DefaultRandomPos.getPosAway(mob, 8, 2, from.position());
			// One step aside is not out of its way, as for a flier.
			if (to == null || to.distanceTo(from.position()) < mob.distanceTo(from) + 4) {
				return false;
			}
			if (!walk(to)) {
				return false;
			}
		}
		if (to == null) {
			return false;
		}
		yielded = null;
		reason = warnedOffBy(from);
		current = Choice.WANDER;
		target = to;
		targetUntil = mob.tickCount + (int) (2 * horizontal(to) / (mob.isInWater() ? speed : landSpeed()) * SECOND) + SECOND;
		return true;
	}

	private static String warnedOffBy(AnimatedMob other) {
		return "warned off by the " + EntityType.getKey(other.getType()).getPath();
	}

	/** A signal from a neighbour. */
	public void hear(String signal, Entity from) {
		boolean prey = from instanceof LivingEntity other && hunt != null && hunt.takes(other);
		if (threats != null && !GroundRoutine.ofPrey(signal, from, prey)) {
			threats.hear(signal, from);
		}
		// Busy or asleep it lets the call pass, as a signal counts only in its moment.
		if (free() && !answering && !hunting()) {
			calls.hear(signal, from);
		}
		if (!answering && !hunting() && current != Choice.REST) {
			glance.hear(signal, from, prey);
		}
		notice(signal, from);
		if (signal.equals(GroundRoutine.WARNING)) {
			warnedBy(from);
		}
	}

	/** Only one with nothing to do in its water comes to a hurt animal's call, by the ground routine's rule. */
	private void notice(String signal, Entity from) {
		if (hunt == null || from == mob || !(from instanceof LivingEntity sender) || !mob.isInWater()
				|| answering || surfacing || hunt.active() || recovery.noRest() != null
				|| current != null && current != Choice.WANDER || mob.action() != null || mob.hasWaiting()) {
			return;
		}
		if (SignalDelivery.unalerted(signal, false, from.getType() == mob.getType(),
				sender.typeHolder().is(GroundRoutine.THREATS), hunt.wants(sender, hunger)).equals(SignalDelivery.COME)) {
			comeTo = sender;
			comeUntil = mob.tickCount + GroundRoutine.COME_TICKS;
			nextChoice = 0;
		}
	}

	/** Swims to the hurt animal it heard, at its wander's speed; its hunt starts on the way as it always does. */
	private boolean comes(String zone) {
		if (comeTo == null) {
			return false;
		}
		if (comeTo.isAlive() && mob.tickCount < comeUntil && routine.stayIn().contains(zone)
				&& mob.distanceTo(comeTo) > GroundRoutine.COME_TO && hunt.wants(comeTo, hunger)) {
			current = Choice.COME;
			target = comeTo.position();
			reason = "comes to a hurt animal";
			return true;
		}
		comeTo = null;
		return false;
	}

	/**
	 * Its hunt from the water, ticked before its own choices: a threat, its breath and a rest under way come first and
	 * break a hunt off. Hungry, it starts one from the water; while one is under way it owns the animal, and the hunger
	 * it eats off its kill is its own. Returns whether it hunts this tick.
	 */
	private boolean hunts(boolean answers, boolean surfaces) {
		if (hunt == null) {
			return false;
		}
		if (answers || surfaces || current == Choice.REST || current == Choice.ASHORE) {
			hunt.stop(answers ? "answers a threat" : surfaces ? "comes up for air" : "rests");
			return false;
		}
		// A fishing bout goes on: no hunt starts in the gap between two of its bites.
		if (!hunt.active() && (mob.action() != null || mob.hasWaiting() || current == Choice.FEED)) {
			return false;
		}
		hunger = hunt.tick(hunger);
		if (!hunt.active()) {
			return false;
		}
		comeTo = null;
		if (current != null) {
			current = null;
			going = null;
			target = null;
		}
		return true;
	}

	/** Whether its hunt from the water owns it now: hunting, or at its kill. */
	private boolean hunting() {
		return hunt != null && hunt.active() && !surfacing;
	}

	public void stop() {
		if (threats != null) {
			threats.stop();
		}
		if (hunt != null) {
			hunt.stop("stopped");
		}
		answering = false;
		surfacing = false;
		calls.stop();
		comeTo = null;
		yielded = null;
		target = null;
		current = null;
		going = null;
		bank = null;
		mob.stopMove();
		mob.getNavigation().stop();
		mob.cut();
	}

	/**
	 * One tick of the routine.
	 *
	 * @param dayTime the time of day in ticks, as the dimension's clock gives it; its {@link GroundTime#phase} opens or
	 *                closes the rest's window
	 */
	public void tick(long dayTime) {
		if (routine.gills()) {
			mob.setAirSupply(mob.getMaxAirSupply());
		}
		hunger = clock.hunger(hunger);
		tired = clock.tired(tired, current == Choice.REST && mob.isHeld(), holdLeft);
		if ((routine.urged() != null || calls.waitsForUrge()) && mob.thinks()) {
			GroundSeason.Season season = seasons.apply(mob.blockPosition());
			SwimRoutine.Urged urged = routine.urged();
			boolean nests = urged != null && urged.season().open(season)
					&& GroundPastimes.openTo(mob.form(), urged.pastime().starts());
			urge = nests || calls.urges(season)
					? Math.min(1, urge + (double) THINK / GroundRoutine.URGE) : 0;
		}
		recovery.tick();
		// Recovering from a hit it is as if it were neither tired nor its time to rest.
		String noRest = recovery.noRest();
		boolean open = noRest == null && window.openAt(dayTime);
		double tired = noRest == null ? this.tired : 0;
		String zone = zone();
		if (zone.equals("deep") && (current == Choice.TO_BED || current == Choice.REST) && !routine.stayIn().contains(zone)) {
			// The floor it sleeps on may lie deeper than it roams.
			zone = "water";
		}
		if (mob.isInWater() && mob.thinks() && routine.stayIn().contains(zone)) {
			lastWater = mob.position();
			heading = null;
		}
		boolean answers = answersThreat();
		boolean surfaces = !answers && comesUp();
		if (answers) {
			comeTo = null;
		}
		if (hunts(answers, surfaces)) {
			glance.stop();
			turns.tick(false);
			return;
		}
		if (answers) {
			glance.stop();
		}
		turns.tick(!answers && !glance.on());
		glance.tick();
		swim();
		if (answers || surfaces) {
			return;
		}
		if (tempt != null && tempted()) {
			return;
		}
		if (searches.goOn() && current == null) {
			nextChoice = 0;
		}
		if (looksForFood() && (current == null
				|| larder.best() != null && current == Choice.WANDER && comeTo == null && !lured())) {
			current = null;
			nextChoice = 0;
		}
		if (current == Choice.CALL) {
			if (calls.play(!mob.isInWater() || routine.gills() || afloat())) {
				return;
			}
			current = null;
			nextChoice = 0;
		}
		if (current == Choice.PASTIME && going != null) {
			if (!mob.isInWater() || mob.tickCount >= targetUntil) {
				reason = "cannot come up to " + going.action().name();
				going = null;
				current = null;
			} else {
				if (afloat() && mob.action() == null) {
					begin(going);
				}
				return;
			}
		}
		if (current == Choice.FEED || current == Choice.REST || current == Choice.PASTIME) {
			if (mob.action() == null && bites()) {
				if (holdLeft > 0 && routine.continues(current, hunger, tired, open, zone, seen(zone), place(tired, open))) {
					mob.play(action.clip());
				} else {
					breakOffMeal();
				}
			}
			// Between its wait and its strike no action plays for a tick.
			if (mob.action() != null || mob.hasWaiting()) {
				hold(tired, open, zone);
				return;
			}
			ended = action.name();
			current = null;
			nextChoice = 0;
		}
		if (mob.action() != null) {
			lying.stop();
			return;
		}
		if (lying.turns() || --nextChoice > 0) {
			return;
		}
		nextChoice = THINK;
		if (yielded != null) {
			// As a flier: with no way it looks again at its next think, while free and that one is still near.
			if (!free() || !yielded.isAlive() || mob.distanceTo(yielded) > 8) {
				yielded = null;
			} else if (walksOff(yielded)) {
				// It moves off first, and only then chooses again.
				return;
			}
		}
		GroundPastimes.roll(routine.pastimes(), due, THINK, SECOND, random);
		calls.roll(THINK, GroundTime.phase(dayTime));
		GroundCalls.Call answer = free() ? calls.takeAnswer() : null;
		if (answer != null) {
			begin(answer, "answers a call");
			return;
		}
		if (current == Choice.STROLL) {
			if (!mob.isInWater() && !mob.getNavigation().isDone() && mob.tickCount < targetUntil) {
				return;
			}
			halt();
			// It stands a while between two walks, as the ground routine's wander.
			nextChoice = random.nextInt(3, 7) * SECOND;
			return;
		}
		if (current == Choice.SEEK) {
			if (!mob.isInWater() && !mob.getNavigation().isDone() && mob.tickCount < targetUntil) {
				return;
			}
			// It looks for water from here at once.
			halt();
		}
		boolean toBed = current == Choice.TO_BED;
		if (target != null) {
			if (current == Choice.WANDER && comeTo == null && !lured() && mob.tickCount < targetUntil && (horizontal(target) > ARRIVED
					|| zone.equals("deep") && !routine.stayIn().contains(zone) && target.y > mob.getY() + IN_BLOCK
							&& !mob.verticalCollision)) {
				return;
			}
			if (current == Choice.RETURN) {
				boolean over = !routine.stayIn().contains(zone) && horizontal(target) <= ARRIVED;
				if (!over && returning(zone, target) && !stuck()) {
					return;
				}
				if (over || stuck()) {
					// It got nowhere, or lies across water too narrow for it: other water may be open.
					giveUp(noWater, target);
				}
			}
			if (current == Choice.TO_BED && mob.getY() > bedY + IN_BLOCK && !mob.verticalCollisionBelow
					&& mob.tickCount < targetUntil) {
				return;
			}
			if (current == Choice.TO_FOOD && !atFood(target) && eatsAt(meal)) {
				if (mob.tickCount < targetUntil) {
					return;
				}
				nextMeal = mob.tickCount + TRY_AGAIN;
			}
			if (current == Choice.ASHORE) {
				boolean there = horizontal(target) <= ARRIVED && atRestPlace(mob.blockPosition())
						&& (horizontal(target) <= CLOSE || liesHere() || stuck());
				if (there) {
					settled = mob.position();
				}
				if (!there && (going != null || routine.seeksPlace(tired, open)) && atRestPlace(BlockPos.containing(target))) {
					if (stuck()) {
						// Another place may be open, so it looks for one at once.
						giveUp(noShore, target);
					} else if (mob.tickCount < targetUntil) {
						return;
					} else {
						nextShore = mob.tickCount + TRY_AGAIN;
					}
				}
			}
			if (current == Choice.WANDER && (!routine.dives() || routine.gills() || afloat())) {
				floatsStill();
			}
			target = null;
			current = null;
			mob.stopMove();
			mob.getNavigation().stop();
		}
		if (going != null) {
			GroundPlan.Pastime pastime = going;
			boolean there = atRestPlace(mob.blockPosition());
			going = null;
			if (there) {
				if (!mob.isInWater() && lying.turnsFirst(LyingPlace.inland(mob, mob.position()))) {
					going = pastime;
					nextChoice = 0;
					return;
				}
				begin(pastime);
				return;
			}
		}
		if (regroups(zone) || comes(zone) || noRest == null && followsUrge(dayTime) || searches.looking()) {
			return;
		}
		boolean tooDeep = mob.isInWater() && zone.equals("deep") && !routine.stayIn().contains(zone);
		LivingEntity lurker = waitsAshore();
		Vec3 water = tooDeep || lurker != null || routine.stayIn().contains(zone) ? null : nearestWater();
		if (searches.looking()) {
			reason = "looks for water";
			return;
		}
		SwimRoutine.Feed feed = routine.feed();
		// Its feed's not prey_within: with prey near it sees no food of its own.
		boolean preyNear = hunt != null && feed != null && feed.preyWithin() > 0 && hunger > feed.hungerAbove()
				&& hunt.preyWithin(feed.preyWithin());
		SwimRoutine.Place place = place(tired, open);
		if (searches.looking()) {
			reason = LOOKS;
			return;
		}
		boolean food = !preyNear && foodElsewhere(zone);
		if (!preyNear && larder != null && mob.tickCount - larderFrom < WAITS) {
			reason = "looks for food";
			return;
		}
		Decision decision = routine.choose(hunger, tired, open, zone, preyNear ? List.of() : seen(zone), water != null,
				place, food);
		if (decision.choice() == Choice.SEEK && (lurker != null || mob.isInWater() || !walksOnLand() || mob.isLeashed())) {
			decision = new Decision(null, null, decision.reason());
		}
		reason = preyNear ? "prey near, does not fish" : decision.reason();
		if (lurker != null && decision.choice() == null) {
			reason = "waits ashore, " + EntityType.getKey(lurker.getType()).getPath() + " in the water";
		}
		reason = noRest == null ? reason : reason + "; " + noRest;
		// Between two dives of one meal it is still hungry, but it has its time at the surface (the platypus chews there).
		// One fed by its hunt alone has no meal here: wandering, its pastimes' own starts say when.
		boolean idle = !routine.seeksPlace(tired, open) && ((feed == null ? decision.choice() == Choice.WANDER
				: feed.action().name().equals(ended)
						|| decision.choice() == Choice.WANDER && hunger <= feed.hungerAbove())
				|| decision.choice() == null && lurker != null
				// Else out of the water it is idle only as it gets up, before it heads back.
				|| decision.choice() == Choice.RETURN && routine.rest().action().name().equals(ended));
		boolean plays = idle && (startsPastime(dayTime) || startsCall(dayTime));
		ended = null;
		if (tooDeep && decision.choice() == null) {
			swimsUp();
			return;
		}
		if (decision.choice() == null || plays) {
			return;
		}
		if (mob.isInWater()) {
			bank = null;
		}
		if (decision.choice() == Choice.RETURN && strolls()) {
			return;
		}
		switch (decision.choice()) {
			case FEED, REST -> {
				if (decision.choice() == Choice.REST) {
					bedY = bedY();
					if (mob.isInWater() && !toBed && mob.getY() > bedY + IN_BLOCK) {
						// Asleep only once it is down there.
						current = Choice.TO_BED;
						target = new Vec3(mob.getX(), bedY, mob.getZ());
						targetUntil = mob.tickCount + (int) (2 * (mob.getY() - bedY) / CLIMB) + SECOND;
						return;
					}
					if (!mob.isInWater() && lying.turnsFirst(LyingPlace.inland(mob, mob.position()))) {
						reason = "turns to lie down";
						nextChoice = 0;
						return;
					}
				}
				current = decision.choice();
				action = decision.action();
				holdLeft = holdTotal = action.hold().sample(random);
				feedY = feedY();
				if (bites()) {
					mob.play(action.clip());
				} else {
					mob.start(action.clip());
				}
				recovery.liesDown();
			}
			case RETURN -> {
				current = Choice.RETURN;
				target = water;
				gotTo = mob.position();
				gotOn = mob.tickCount;
				toWater(target);
			}
			case SEEK -> seeksWater();
			case ASHORE -> goAshore();
			case TO_FOOD -> {
				current = Choice.TO_FOOD;
				target = Vec3.atBottomCenterOf(meal).add(0, routine.dives() ? IN_BLOCK : 0, 0);
				if (routine.gills()) {
					target = new Vec3(target.x, Math.min(target.y, floatY(mob, true)), target.z);
				}
				targetUntil = mob.tickCount + (int) (2 * horizontal(target) / speed * SECOND
						+ 2 * Math.abs(target.y - mob.getY()) / CLIMB) + 5 * SECOND;
			}
			case WANDER -> {
				Vec3 ambush = ambush();
				if (ambush != null) {
					reason = "lies in wait at the bank";
					if (horizontal(ambush) > ARRIVED) {
						reason = "drifts towards prey on the bank";
						current = Choice.WANDER;
						target = afloatAt(ambush);
						targetUntil = mob.tickCount + (int) (2 * horizontal(target) / speed * SECOND) + SECOND;
					}
					return;
				}
				if (mob.tickCount < stillUntil) {
					reason = "floats still";
					return;
				}
				double[] to = routine.wanderTarget(random, mob.getX(), mob.getY(), mob.getZ(),
						this::zoneOnWay);
				if (to == null) {
					reason += ", no water to swim to";
					return;
				}
				current = Choice.WANDER;
				target = new Vec3(to[0], to[1], to[2]);
				if (afloat()) {
					lastAfloat = mob.tickCount;
				} else if (routine.pause() != null && routine.dives() && !routine.gills()
						&& mob.tickCount - lastAfloat > BELOW) {
					target = afloatAt(target);
				}
				targetUntil = mob.tickCount + (int) (2 * horizontal(target) / speed * SECOND) + SECOND;
			}
			case TO_BED, FOLLOW, COME, PASTIME, CALL, STROLL, TEMPT -> throw new IllegalStateException("the driver's own");
		}
	}

	/**
	 * What keeps one out of the water ashore, null with nothing: the hunter in it that it minded, while that is near and
	 * until it is hungry enough to hunt, or with no hunt to feed. One that never walks goes back in.
	 */
	private @Nullable LivingEntity waitsAshore() {
		double waits = hunt != null ? hunt.hungerAbove() : routine.feed() != null ? routine.feed().hungerAbove() : 1;
		return mob.isInWater() || threats == null || threats.plan().flee().run() == 0 || hunger > waits ? null
				: threats.lurker();
	}

	/** Deeper than its plan's zones: on up to where they begin, across to a wander's place there or else straight. */
	private void swimsUp() {
		double y = surface(mob.level(), mob.position()) - DEEP + 2 * IN_BLOCK;
		double[] to = routine.wanderTarget(random, mob.getX(), y, mob.getZ(),
				this::zoneOnWay);
		current = Choice.WANDER;
		reason = "too deep, swims up";
		target = to == null ? new Vec3(mob.getX(), y, mob.getZ()) : new Vec3(to[0], to[1], to[2]);
		targetUntil = mob.tickCount + (int) (2 * Math.max(horizontal(target) / speed * SECOND, (target.y - mob.getY()) / CLIMB))
				+ SECOND;
	}

	/**
	 * Idle, instead of a wander: whether it starts a pastime or sets out for it, by the ground routine's rule
	 * ({@link GroundPastimes}). In the water it comes up first, as every such clip plays at the surface; on land it starts
	 * only one that needs no place, where it is.
	 */
	private boolean startsPastime(long dayTime) {
		var in = new GroundPastimes.Inputs(GroundTime.phase(dayTime), hunger, tired, ended, (place, blocks) -> false,
				sight -> List.of(), !mob.isInWater());
		GroundPlan.Pastime pick = sought != null ? sought : GroundPastimes.pickDue(routine.pastimes(), due, in, random);
		sought = null;
		if (pick == null) {
			pick = GroundPastimes.pickIdle(routine.pastimes(), in, forced, random);
		}
		if (pick == null) {
			return false;
		}
		GroundRestPlace at = pick.at();
		if (!mob.isInWater()) {
			if (at.place() != null) {
				return false;
			}
			reason = "idle on land";
			begin(pick);
			return true;
		}
		if (at.place() == null) {
			current = Choice.PASTIME;
			targetUntil = mob.tickCount + (int) (2 * Math.max(0, surface(mob.level(), mob.position()) - mob.getY()) / CLIMB)
					+ 5 * SECOND;
		} else {
			if (mob.tickCount < nextShore) {
				return false;
			}
			PlaceSearch search = toLie(at);
			if (!search.done()) {
				sought = pick;
				reason = LOOKS;
				return true;
			}
			shore = search.best();
			if (shore == null) {
				nextShore = mob.tickCount + LOOK_AGAIN;
				return false;
			}
			goAshore();
		}
		going = pick;
		reason = "idle, wants to " + pick.action().name();
		return true;
	}

	/**
	 * Idle on land, whether it wanders there instead of going back to the water: its plan starts both when idle and names
	 * no order, so it takes either as often as the other. Hungry it goes back, as its food is in the water. True also while
	 * it looks for the place it strolls about.
	 * shortcut: even odds, until a plan can weigh its wanders.
	 */
	private boolean strolls() {
		GroundPlan.Wander stroll = routine.stroll();
		if (stroll == null || routine.feed() != null && hunger > routine.feed().hungerAbove()) {
			return false;
		}
		if (bank == null) {
			BlockPos place = null;
			if (stroll.home().place() != null) {
				PlaceSearch search = onLand(stroll, List.of(new PlaceSearch.Pass(pos -> atPlace(pos, stroll.home()),
						pos -> true, pos -> true)));
				if (!search.done()) {
					reason = LOOKS;
					return true;
				}
				place = search.best();
			}
			bank = place != null ? place : mob.blockPosition();
		}
		// Only now, so that a search over several ticks does not have it toss twice.
		if (random.nextBoolean()) {
			return false;
		}
		BlockPos feet = mob.blockPosition();
		for (int i = 0; i < 6; i++) {
			BlockPos to = feet.offset(random.nextInt(-5, 6), random.nextInt(-1, 2), random.nextInt(-5, 6));
			if (to.distSqr(feet) < 4 || to.distSqr(bank) > stroll.radius() * stroll.radius() || water(mob.level(), to)
					|| !roomOnLand(to)) {
				continue;
			}
			Path path = mob.getNavigation().createPath(to, 0);
			if (path != null && path.canReach() && mob.getNavigation().moveTo(path, mob.speedModifier(stroll.speed()))) {
				current = Choice.STROLL;
				targetUntil = mob.tickCount + (int) (2 * path.getNodeCount() / stroll.speed() * SECOND) + SECOND;
				reason = "idle on land";
				return true;
			}
		}
		return false;
	}

	/**
	 * Before its rest and food: whether it sets out for the place its urge asks for. The urge is gone once it has played
	 * its hold there, so one driven off comes back, after a hit once it has recovered.
	 */
	private boolean followsUrge(long dayTime) {
		SwimRoutine.Urged urged = routine.urged();
		if (urged == null || urge <= urged.above() || !mob.isInWater() || mob.tickCount < nextShore
				|| !urged.season().open(seasons.apply(mob.blockPosition()))) {
			return false;
		}
		GroundPlan.Pastime pastime = urged.pastime();
		if (!GroundPastimes.holds(pastime.starts(), new GroundPastimes.Inputs(GroundTime.phase(dayTime), hunger, tired, ended,
				(place, blocks) -> false, sight -> List.of(), false, mob.form()), false)) {
			return false;
		}
		PlaceSearch search = onLand(List.of("urge", pastime.at()), List.of(new PlaceSearch.Pass(
				pos -> mayBe(pos, pastime.at()) && !inVain(noShore, pos), pos -> atPlace(pos, pastime.at()), pos -> true)));
		if (!search.done()) {
			reason = LOOKS;
			return true;
		}
		shore = search.best();
		if (shore == null) {
			nextShore = mob.tickCount + LOOK_AGAIN;
			return false;
		}
		goAshore();
		going = pastime;
		ended = null;
		reason = String.format(Locale.ROOT, "urge %.2f to %s", urge, pastime.action().name());
		return true;
	}

	/** Plays its pastime for its hold, or once for a clip with no loop to hold (the orca's breach). */
	private void begin(GroundPlan.Pastime pastime) {
		going = null;
		if (routine.pastimes().contains(pastime)) {
			forced = false;
			due[routine.pastimes().indexOf(pastime)] = false;
		}
		current = Choice.PASTIME;
		action = pastime.action();
		holdLeft = holdTotal = action.hold().sample(random);
		if (mob.rig().clip(action.clip()).hasLoop()) {
			mob.start(action.clip());
		} else {
			mob.play(action.clip());
		}
	}

	/** Whether it has nothing under way but moving about, which a call may break off. */
	private boolean free() {
		return current == null || current == Choice.WANDER || current == Choice.RETURN || current == Choice.STROLL
				|| current == Choice.SEEK;
	}

	/** Idle, whether a call now and then is due, which it then makes. */
	private boolean startsCall(long dayTime) {
		GroundCalls.Call call = calls.take(GroundTime.phase(dayTime), seasons.apply(mob.blockPosition()), urge);
		if (call == null) {
			return false;
		}
		begin(call, "calls now and then");
		return true;
	}

	/** Stops where it is and takes up a call; in the water it comes up first. */
	private void begin(GroundCalls.Call call, String why) {
		halt();
		mob.getNavigation().stop();
		current = Choice.CALL;
		action = call.action();
		reason = why;
		calls.start(call);
	}

	/** Whether it has not got on for a while on its way ashore, in the water, at the edge or on land. */
	private boolean stuck() {
		return stuck(STUCK);
	}

	private boolean stuck(int ticks) {
		if (gotTo.subtract(mob.position()).horizontalDistance() > 0.5) {
			gotTo = mob.position();
			gotOn = mob.tickCount;
		}
		return mob.tickCount - gotOn > ticks;
	}

	private void giveUp(Map<BlockPos, Integer> places, Vec3 place) {
		giveUp(places, place, mob.tickCount);
		// One just ended may still name this place.
		searches.forget();
	}

	/** Notes among these places that it could not get to this one. */
	static void giveUp(Map<BlockPos, Integer> places, Vec3 place, int now) {
		places.values().removeIf(until -> until <= now);
		places.put(BlockPos.containing(place), now + TRY_AGAIN);
	}

	/** Whether it just could not get to one of these places here. */
	private boolean inVain(Map<BlockPos, Integer> places, BlockPos pos) {
		return inVain(places, pos, mob.tickCount);
	}

	static boolean inVain(Map<BlockPos, Integer> places, BlockPos pos, int now) {
		return places.entrySet().stream()
				.anyMatch(e -> now < e.getValue() && e.getKey().closerThan(pos, SAME_SHORE));
	}

	/** Sets out for {@link #shore}. */
	private void goAshore() {
		current = Choice.ASHORE;
		hauled = false;
		target = Vec3.atBottomCenterOf(shore);
		gotTo = mob.position();
		gotOn = mob.tickCount;
		targetUntil = mob.tickCount + (int) (2 * horizontal(target) / Math.min(speed, landSpeed()) * SECOND) + 5 * SECOND;
	}

	/**
	 * Left behind by its group it swims after the nearest member in sight, before any other choice, by the ground
	 * routine's rule ({@link GroundPlan.Follow}); one on land it leaves there. A young one goes after its parent instead
	 * while it sees one there. Out of the water, one that goes ashore (the walrus) walks to the nearest member in sight, in
	 * the water or not.
	 */
	private boolean regroups(String zone) {
		boolean land = !mob.isInWater() && routine.rest().ashore() != null;
		mob.parent(land ? null : parent());
		GroundPlan.Follow follow = follow();
		if (follow == null || !land && (!routine.stayIn().contains(zone) || mob.tickCount < nextFollow)) {
			following = false;
			return false;
		}
		AnimatedMob mate = mob.parent() != null ? mob.parent() : nearestMember(follow.sight(), land);
		double nearest = mate == null ? Double.POSITIVE_INFINITY : mob.distanceTo(mate);
		following = following ? !follow.regrouped(nearest) : follow.leftBehind(nearest);
		if (following) {
			current = Choice.FOLLOW;
			target = mate.position();
			reason = String.format(Locale.ROOT, "%s at %.1f, beyond %s", mob.parent() != null ? "parent" : "group", nearest,
					follow.keepWithin());
			if (land) {
				walk(target);
			}
		}
		return following;
	}

	/** The rule it regroups by: a young one's while it has a parent, else its group's. */
	private GroundPlan.@Nullable Follow follow() {
		return mob.parent() != null ? routine.young().follow() : routine.follow();
	}

	/**
	 * A young one's parent, as the ground routine picks it, but only in the water: its own, else the one it has, else one
	 * it {@link GroundPlan.Young#adopt adopts} there.
	 */
	private @Nullable AnimatedMob parent() {
		if (!mob.isYoung() || routine.young() == null || routine.young().follow() == null) {
			return null;
		}
		double sight = routine.young().follow().sight();
		AnimatedMob own = mob.ownParent(sight);
		if (own != null && own.isInWater()) {
			return own;
		}
		AnimatedMob parent = mob.parent();
		return parent != null && parent.isAlive() && !parent.isYoung() && parent.isInWater() && parent.level() == mob.level()
				&& mob.distanceTo(parent) <= sight ? parent : routine.young().adopt(mob, kind(sight, false));
	}

	/** The others of its species about it in the water, or {@code anywhere}, seen or not. */
	private List<AnimatedMob> kind(double sight, boolean anywhere) {
		return mob.level().getEntitiesOfClass(AnimatedMob.class, mob.getBoundingBox().inflate(sight),
				o -> o != mob && o.isAlive() && o.getType() == mob.getType() && (anywhere || o.isInWater()));
	}

	/** The nearest member of its species it sees in the water, or {@code anywhere}; null with none. */
	private @Nullable AnimatedMob nearestMember(double sight, boolean anywhere) {
		AnimatedMob mate = null;
		double nearest = Double.POSITIVE_INFINITY;
		for (AnimatedMob other : kind(sight, anywhere)) {
			double d = mob.distanceTo(other);
			if (d < nearest && mob.hasLineOfSight(other)) {
				mate = other;
				nearest = d;
			}
		}
		return mate;
	}

	/** Whether it answers a threat this tick, which then owns it; a sleeper and a body half out of the water do not. */
	private boolean answersThreat() {
		if (threats == null || current == Choice.REST && mob.action() != null || hauling()) {
			return false;
		}
		boolean was = answering;
		SwimThreats.Response before = threats.response();
		answering = threats.tick();
		SwimThreats.Plan plan = threats.plan();
		String watch = plan.alert() == null ? null : plan.alert().clip();
		boolean warns = plan.warn() != null && mob.action() != null && mob.action().name().equals(plan.warn().action().clip());
		boolean watches = mob.action() != null && mob.action().name().equals(watch);
		if (!answering) {
			if (was) {
				halt();
				nextChoice = 0;
				if (watches || warns) {
					mob.release();
				}
			}
			return false;
		}
		if (!was || before != threats.response()) {
			halt();
		}
		if (threats.response() == SwimThreats.Response.WARN) {
			warn(plan.warn().action(), warns, plan.flee().run() == 0);
		} else if (charging()) {
			charge(plan.defend());
		} else if (mob.action() != null && (fleeing() || !watches)) {
			mob.hurry(fleeing() ? MobAnimation.DEFAULT_HURRY : ALERT_HURRY);
		} else if (fleeing()) {
			flee();
		} else {
			face(threats.threat());
			// Its watch clip, such as sitting up, is one for land; the orca's spyhop, as it never walks, for the water.
			if (watch != null && mob.action() == null && !mob.hasWaiting()
					&& mob.isInWater() == (plan.flee().run() == 0)) {
				mob.start(watch);
			}
		}
		return true;
	}

	private boolean fleeing() {
		return answering && threats.response() == SwimThreats.Response.FLEE;
	}

	private boolean charging() {
		return answering && threats.response() == SwimThreats.Response.DEFEND;
	}

	/** Faces the threat and shows its display once, for its hold: on land, or in the water if it never walks. */
	private void warn(GroundPlan.Action warn, boolean warns, boolean inWater) {
		face(threats.threat());
		if (warns) {
			if (mob.phase() == MobAnimation.Phase.HOLD && --holdLeft <= 0) {
				mob.release();
				threats.warning();
			}
		} else if (mob.action() != null) {
			mob.hurry(ALERT_HURRY);
		} else if (!threats.warned() && !mob.hasWaiting() && mob.isInWater() == inWater) {
			holdLeft = warn.hold().sample(random);
			mob.start(warn.clip());
			// The one it warns may give way; of the others only its own kind's plans start anything on it (the bull
			// walrus's bellow).
			LivingEntity warned = threats.threat();
			mob.level().getEntitiesOfClass(AnimatedMob.class, mob.getBoundingBox().inflate(GroundRoutine.WARNING_RANGE),
					o -> o != mob && o.isAlive() && (o == warned || o.getType() == mob.getType())
							&& mob.distanceTo(o) <= GroundRoutine.WARNING_RANGE)
					.forEach(o -> o.hear(GroundRoutine.WARNING, mob));
		}
	}

	/**
	 * At the threat and one strike, as the ground routine's; {@link #swim} takes it there in the water. One that never
	 * walks leaves off a threat out of the water, and on land any leaves off one with unsafe ground before it.
	 */
	private void charge(GroundPlan.Defend defend) {
		LivingEntity threat = threats.threat();
		if (mob.action() != null) {
			if (!mob.action().name().equals(defend.strike())) {
				mob.hurry(MobAnimation.DEFAULT_HURRY);
			}
		} else if (struck || threat != null && defend.speed() == 0 && !threat.isInWater()) {
			halt();
			threats.charged();
		} else if (threat != null && mob.distanceTo(threat) <= mob.reach(threat)) {
			target = null;
			mob.stopMove();
			if (face(threat)) {
				mob.play(defend.strike());
				struck = true;
			}
		} else if (threat != null && mob.isInWater()) {
			mob.stopMove();
			target = threat.position();
		} else if (threat != null && (!mob.isMoving() || mob.thinks())) {
			if (!StraightWay.safe(mob, threat.position())) {
				halt();
				threats.charged();
				return;
			}
			target = null;
			mob.move(threat.position(), landSpeed());
		}
	}

	/**
	 * Follows a player with its food in the water, up the bank and on land, out of whatever else moves it about; a meal, a
	 * rest and a way ashore to its place come first. True while that owns it.
	 */
	private boolean tempted() {
		if (current != Choice.TEMPT && !free() && current != Choice.FOLLOW && current != Choice.COME
				&& current != Choice.TO_FOOD || mob.action() != null || mob.hasWaiting()) {
			tempt.drop();
			return false;
		}
		if (!tempt.look(tempt::offers)) {
			if (current == Choice.TEMPT) {
				halt();
				reason = "the food is gone";
				nextChoice = 0;
			}
			return false;
		}
		if (current != Choice.TEMPT) {
			halt();
			comeTo = null;
			current = Choice.TEMPT;
			reason = "follows a player holding its food";
		}
		mob.getLookControl().setLookAt(tempt.player());
		if (tempt.near()) {
			target = null;
			mob.stopMove();
		} else if (mob.thinks()) {
			target = tempt.player().position();
			if (!mob.isInWater()) {
				walk(target);
			}
		}
		return true;
	}

	/** Drops what it was doing and where it was going. */
	private void halt() {
		struck = false;
		calls.stop();
		yielded = null;
		current = null;
		going = null;
		target = null;
		haven = null;
		inland = false;
		mob.stopMove();
		mob.getNavigation().stop();
	}

	/**
	 * On land to the nearest water, and away from the threat over land while it looks for some or finds none, or where
	 * the threat is one of the water; in the water from one point to the next, each farther from the threat. One that
	 * never walks stays out of the water where it is. With the threat close by and no way out in the water it leaves over a
	 * bank and runs on from there; with none it is cornered.
	 * From a hunter that takes nothing on land it gets ashore, where there is a shore in reach, and waits there until
	 * something else gets at it there.
	 */
	private void flee() {
		Vec3 danger = threats.danger();
		if (haven != null && !mob.isInWater() && (fromTheWater() || !mob.onGround())) {
			target = haven;
			return;
		}
		if (!mob.isInWater()) {
			haven = null;
			target = null;
			searches.goOn();
			if ((inland || !walksToWater()) && (mob.thinks() || searches.looking())) {
				Vec3 water = fromTheWater() ? null : nearestWater();
				if (water != null && !guards(water, danger)) {
					if (inland) {
						inland = false;
						mob.getNavigation().stop();
					}
					toWater(water);
				} else if (threats.plan().flee().run() > 0) {
					runInland(danger);
				}
			}
			return;
		}
		inland = false;
		mob.stopMove();
		if (target != null && horizontal(target) > ARRIVED && mob.tickCount < targetUntil) {
			return;
		}
		target = null;
		if (danger == null || !mob.thinks()) {
			return;
		}
		Shore shore = shore(threats.threat());
		haven = shore == null ? null : new Vec3(shore.x(), shore.y(), shore.z());
		if (haven != null) {
			setsOutFor(haven);
			return;
		}
		double[] to = routine.fleeTarget(random, mob.getX(), mob.getY(), mob.getZ(), danger.x, danger.z,
				this::zoneOnWay);
		Vec3 on = to == null ? null : new Vec3(to[0], to[1], to[2]);
		double off = danger.distanceTo(mob.position());
		if (off <= GroundRoutine.PRESSED && mob.tickCount >= corneredUntil
				&& (on == null || danger.distanceTo(on) < off + GAINS)) {
			shore = threats.plan().flee().run() == 0 ? null : bank(new Threat(danger.x, danger.y, danger.z, 0, 0, 1));
			if (shore != null) {
				haven = new Vec3(shore.x(), shore.y(), shore.z());
				setsOutFor(haven);
				return;
			}
			corneredUntil = mob.tickCount + GroundFlee.CORNERED;
		}
		if (on != null) {
			setsOutFor(on);
		}
	}

	/**
	 * Whether that water is no refuge: what it flees is in it and nearer to that place than to the animal, or stands on
	 * land and is nearer to that place than the animal is, as after it climbed out behind it.
	 */
	private boolean guards(Vec3 water, @Nullable Vec3 danger) {
		return danger != null && threats.threat() != null && danger.distanceTo(water)
				< (threats.threat().isInWater() ? danger : water).distanceTo(mob.position());
	}

	/** Whether it runs from a hunter that takes nothing on land. */
	private boolean fromTheWater() {
		return threats.plan().flee().run() > 0 && threats.fromTheWater();
	}

	private void setsOutFor(Vec3 to) {
		target = to;
		targetUntil = mob.tickCount + (int) (2 * horizontal(to) / swimSpeed() * SECOND) + SECOND;
	}

	/** Whether the hunter would be at the bank first if it waited any longer. */
	private boolean leavesFor(AnimatedMob hunter) {
		Shore shore = mob.isInWater() ? shore(hunter) : null;
		return shore != null && shore.ahead() < HEAD_START;
	}

	/** The shore where this hunter does not get at it; null with none in reach, and for one that never walks. */
	private @Nullable Shore shore(@Nullable LivingEntity threat) {
		if (threats.plan().flee().run() == 0 || !(threat instanceof AnimatedMob hunter)
				|| !hunter.staysOffLand()) {
			return null;
		}
		Shore shore = bank(EscapeRun.threat(hunter));
		return shore == null || hunter.mayGetAt(new Vec3(shore.x(), shore.y(), shore.z())) ? null : shore;
	}

	/** The bank it best leaves the water by from this threat, null with none it gets up. */
	private @Nullable Shore bank(Threat threat) {
		Shore shore = Shore.plan(WorldTerrain.of((ServerLevel) mob.level()), mob.getX(),
				(int) surface(mob.level(), mob.position()), mob.getZ(), threats.plan().flee().swim(), threat);
		return shore == null || heldUpTowards(new Vec3(shore.x(), shore.y(), shore.z())) ? null : shore;
	}

	/** Away from the threat over land, as a ground animal finds its way, to one point after the next. */
	private void runInland(@Nullable Vec3 danger) {
		if (danger == null || inland && !mob.getNavigation().isDone() || mob.tickCount < nextInland) {
			return;
		}
		nextInland = mob.tickCount + SECOND;
		Vec3 to = GroundFlee.wayFrom(mob, threats.plan().flee().distance(), danger);
		if (to != null) {
			mob.stopMove();
			inland = mob.getNavigation().moveTo(to.x, to.y, to.z, 1, mob.speedModifier(landSpeed()));
		} else if (!fromTheWater() && danger.distanceTo(mob.position()) <= GroundRoutine.PRESSED) {
			corneredUntil = mob.tickCount + GroundFlee.CORNERED;
		}
	}

	/** Turns to the threat; true once it faces it. */
	private boolean face(@Nullable LivingEntity threat) {
		if (threat == null) {
			return false;
		}
		mob.getLookControl().setLookAt(threat);
		float want = (float) (Mth.atan2(threat.getZ() - mob.getZ(), threat.getX() - mob.getX()) * Mth.RAD_TO_DEG) - 90.0F;
		mob.setYRot(mob.getYRot() + Mth.clamp(Mth.wrapDegrees(want - mob.getYRot()), -TURN, TURN));
		mob.setYBodyRot(mob.getYRot());
		return Math.abs(Mth.wrapDegrees(want - mob.getYRot())) <= TURN;
	}

	/**
	 * Whether it comes up for air this tick: from when its breath is low until it has all of it back. A meal it breaks
	 * off counts ({@link #breakOffMeal}). With no air above it, as under a waterfall, ice or a ledge, it swims to the nearest
	 * place with some, and to another when it does not get on; with none it goes up through falling water, and else it
	 * swims about and looks again: it never waits where it cannot breathe.
	 */
	private boolean comesUp() {
		if (!routine.dives() || routine.gills()) {
			return false;
		}
		breath.goOn();
		double air = mob.getAirSupply() / (double) mob.getMaxAirSupply();
		if (surfacing && air >= 1) {
			surfacing = false;
			nextChoice = 0;
			floatsStill();
		} else if (!surfacing && (air < routine.airBelow()
				// Far down, whatever it does there, it turns up while its breath still lasts the way.
				|| air < 1 && mob.getAirSupply() <= breath.way(swimSpeed()))) {
			if (current == Choice.FEED) {
				breakOffMeal();
				ended = action.name();
			}
			surfacing = true;
			breathed = false;
			upFall = false;
			seeking = false;
			drifts = false;
			reason = "low on breath";
			halt();
		}
		String breathe = routine.breathe();
		if (surfacing && mob.action() != null && !mob.action().name().equals(breathe)) {
			mob.hurry(MobAnimation.DEFAULT_HURRY);
		} else if (surfacing && breathe != null && !breathed && mob.action() == null && mob.isInWater() && afloat()
				&& !noAirAbove()) {
			breathed = true;
			mob.play(breathe);
		}
		if (surfacing && mob.isInWater() && noAirAbove()) {
			drifts = false;
			seeksAir();
		} else if (surfacing && breathed && mob.action() == null && mob.thinks() && afloat()
				&& (target == null || !drifts || horizontal(target) <= ARRIVED || mob.horizontalCollision)) {
			target = onAtSurface();
			drifts = target != null;
		}
		return surfacing;
	}

	/** A few blocks on at the surface, rather ahead than back, with room and air all the way; null with none. */
	private @Nullable Vec3 onAtSurface() {
		BlockPos top = atSurface(mob);
		for (int turn = 0; turn < 8; turn++) {
			// Ahead, then more and more to either side.
			double yaw = Math.toRadians(mob.getYRot() + (turn % 2 == 0 ? 1 : -1) * (22.5 * turn + random.nextInt(23)));
			Vec3 step = new Vec3(-Math.sin(yaw), 0, Math.cos(yaw));
			Vec3 from = new Vec3(mob.getX(), top.getY(), mob.getZ());
			if (IntStream.rangeClosed(1, ON).mapToObj(i -> BlockPos.containing(from.add(step.scale(i))))
					.allMatch(pos -> breath.at(pos) && room(pos, mob.getBbWidth() / 2) != null)) {
				return from.add(step.scale(ON));
			}
		}
		return null;
	}

	/** Where it cannot breathe: on to a place where it can. */
	private void seeksAir() {
		if (seeking && target != null && (horizontal(target) <= ARRIVED || stuckForAir())) {
			target = null;
			nextAir = mob.tickCount;
		} else if (!seeking && target != null && stuckForAir()) {
			breath.giveUp(target);
			target = null;
		}
		if (target != null && !seeking || !mob.thinks() || mob.tickCount < nextAir) {
			return;
		}
		PlaceSearch search = breath.search();
		boolean looking = !search.done();
		if (looking && target != null) {
			return;
		}
		Vec3 open = looking ? null : breath.found(search);
		if (!looking) {
			breath.forget();
			upFall = open == null && !mob.verticalCollision && breath.at(breath.fallTop());
			if (open == null) {
				// With no other left it tries those it gave up again.
				breath.triesAgain();
				nextAir = mob.tickCount + LOOK_AGAIN;
			}
		}
		if (open != null || upFall) {
			seeking = false;
			target = open;
		} else if (!seeking || target == null) {
			seeking = true;
			double[] to = routine.wanderTarget(random, mob.getX(), mob.getY(), mob.getZ(),
					// Only where its body fits, not into a wall.
					(x, y, z) -> room(BlockPos.containing(x, y, z), mob.getBbWidth() / 2) == null ? ""
							: zoneAt(mob.level(), new Vec3(x, y, z), mob.getBbHeight(), site));
			target = to == null ? null : new Vec3(to[0], to[1], to[2]);
			if (target == null) {
				nextAir = mob.tickCount;
			}
		}
		gotTo = mob.position();
		gotOn = mob.tickCount;
	}

	/** Whether it got nowhere for a while on its way to a breath; its way round something may lead down or up. */
	private boolean stuckForAir() {
		if (!way.isEmpty() && gotTo.distanceTo(mob.position()) > 0.5) {
			gotTo = mob.position();
			gotOn = mob.tickCount;
		}
		return stuck(STUCK_FOR_AIR);
	}

	/** Whether it is as far up as it gets and cannot breathe there: under a waterfall, or stopped by ice or a ledge. */
	private boolean noAirAbove() {
		return mob.verticalCollision && !mob.verticalCollisionBelow || afloat() && breath.covered();
	}

	/** That place at the height it floats at. */
	private Vec3 afloatAt(Vec3 at) {
		return new Vec3(at.x, floatY(mob, routine.gills()), at.z);
	}

	/** Whether it is up at the surface. */
	private boolean afloat() {
		return mob.getY() > floatY(mob, routine.gills()) - IN_BLOCK;
	}

	/** The highest it swims: afloat, or a fish just under the surface. */
	static double floatY(AnimatedMob mob, boolean gills) {
		return surface(mob.level(), mob.position()) - draught(mob, gills);
	}

	/** How far below the surface its feet are where it swims highest. */
	static double draught(AnimatedMob mob, boolean gills) {
		return gills ? mob.getBbHeight() + UNDER : draught(mob);
	}

	/** The same of one that breathes: the water comes to its waterline, lower by as much as its box is while it lies. */
	static double draught(AnimatedMob mob) {
		double waterline = mob.shape().waterline(mob.isYoung()) * mob.getBbHeight() / mob.shape().height();
		return LIP + Math.min(waterline, mob.getEyeHeight() - EYES_OUT);
	}

	/** Whether it feeds in bites: its feed's clip has no loop to hold and is played again for each bite. */
	private boolean bites() {
		return current == Choice.FEED && Float.isNaN(mob.rig().clip(action.clip()).loopStart());
	}

	/** A meal that ends before its hold has fed it for its share. */
	private void breakOffMeal() {
		hunger *= Math.max(0, holdLeft) / (double) holdTotal;
	}

	/** Whether prey on the bank draws it elsewhere than it swims: it turns there at once, not after this stretch. */
	private boolean lured() {
		Vec3 ambush = ambush();
		return ambush != null && horizontal(ambush) > ARRIVED
				&& (target == null || ambush.subtract(target).horizontalDistance() > ARRIVED);
	}

	/** Where prey on the bank draws it, null with none or no way there. */
	private @Nullable Vec3 ambush() {
		Vec3 at = hunt == null ? null : hunt.ambush(hunger, routine.stayIn());
		return at == null || heldUpTowards(at) ? null : at;
	}

	/** Whether it dozes off in a long pastime on land that holds its head, or looks up from such a doze. */
	private boolean dozes() {
		return holdTotal >= DOZES_FROM && !mob.isInWater() && mob.isHeld() && !mob.hasWaiting() && !turns.headFree()
				&& turns.turn() == mob.action().name().equals(action.clip());
	}

	/** Whether it has its head up in its sleep on land. */
	private boolean looksUp() {
		return mob.action() != null && mob.action().name().equals(looksUp);
	}

	/** A bout under way: ended when its routine says so, or at the end of its hold. */
	private void hold(double tired, boolean open, String zone) {
		if (current == Choice.PASTIME) {
			if (mob.isHeld() && --holdLeft <= 0) {
				mob.release();
				if (routine.urged() != null && routine.urged().pastime().action() == action) {
					urge = 0;
				}
			} else if (dozes()) {
				mob.start(turns.turn() ? routine.rest().action().clip() : action.clip());
			}
			return;
		}
		SwimRoutine.Rest rest = routine.rest();
		if (slidesAt > mob.tickCount) {
			return;
		}
		if (slidesAt == mob.tickCount) {
			mob.cut();
			return;
		}
		if (current == Choice.REST && (mob.isHeld() || rest.hurry())) {
			String woken = recovery.woken();
			if (woken == null && threats != null && mob.thinks()) {
				woken = threats.wakes(looksUp());
			}
			if (woken != null) {
				reason = woken;
				// Its look may end in this very tick: what woke it keeps its head up.
				turns.tick(false);
				if (!mob.isInWater() && LyingPlace.byWater(mob, mob.position())) {
					// On its belly at the edge it does not get up first: it slides in, once it has come to itself.
					if (looksUp()) {
						mob.cut();
					} else {
						slidesAt = mob.tickCount + ROUSES;
					}
				} else if (rest.hurry()) {
					mob.hurry(MobAnimation.DEFAULT_HURRY);
				} else {
					mob.release();
				}
				return;
			}
		}
		if (current == Choice.REST && looksUp != null && !mob.isInWater() && mob.isHeld() && !mob.hasWaiting()
				&& turns.turn() == looksUp()) {
			mob.start(turns.turn() ? rest.action().clip() : looksUp);
		}
		if (!mob.isHeld() && !bites()) {
			return;
		}
		if (mob.isHeld() && mob.thinks() && !routine.continues(current, hunger, tired, open, zone, seen(zone),
				current == Choice.FEED ? place(tired, open) : SwimRoutine.Place.NONE)) {
			reason = current == Choice.FEED ? "stopped feeding" : "rest ended";
			mob.release();
			return;
		}
		if (--holdLeft <= 0) {
			if (current == Choice.FEED) {
				hunger = 0;
			} else {
				this.tired = 0;
			}
			if (current == Choice.FEED && routine.feed().strike() != null) {
				mob.play(routine.feed().strike());
			} else {
				mob.release();
			}
		}
	}

	/**
	 * In water, each tick: towards a wander's target, its food or its rest place at its swim speed, and afloat at the
	 * surface, or up a shore in its way to that place. Out of it the ground move control walks it there or back.
	 */
	private void swim() {
		if (hauling()) {
			haul();
			return;
		}
		boolean ashore = target != null && (current == Choice.ASHORE || fleeing() && target == haven
				|| current == Choice.TEMPT && !water(mob.level(), BlockPos.containing(target)));
		if (mob.isInWater()) {
			edge.wet(mob);
		} else if (ashore && mob.action() == null && edge.over(mob, target, swimSpeed())) {
			return;
		}
		if (!mob.isInWater()) {
			if (ashore && mob.action() == null && horizontal(target) > ARRIVED) {
				if (!mob.isMoving() && mob.getNavigation().isDone()) {
					walk(target);
				} else {
					walksRound(target);
				}
			}
			return;
		}
		mob.getNavigation().stop();
		if (ashore) {
			mob.stopMove();
			SwimRoutine.HaulOut haulOut = routine.rest().ashore() == null ? null : routine.rest().ashore().haulOut();
			if (haulOut != null && current == Choice.ASHORE && !hauled && mob.action() == null && mob.horizontalCollision) {
				hauled = true;
				mob.play(haulOut.clip());
				haulFrom = mob.tickCount;
				haulTo = haulFrom + (int) (mob.secondsLeftIfReleased() * SECOND);
				gotOn = haulTo;
				return;
			}
		}
		Level level = mob.level();
		Vec3 velocity = Vec3.ZERO;
		Vec3 to = current == Choice.WANDER || current == Choice.TO_FOOD || current == Choice.FOLLOW
				|| current == Choice.COME || current == Choice.TEMPT || ashore
				// Its side is in the water before its middle is.
				|| current == Choice.RETURN
				|| fleeing() || charging() || surfacing ? target : null;
		boolean straight = to == null || ashore || fleeing() || charging() || mob.action() != null;
		if (straight) {
			way.clear();
		} else {
			to = round(to);
		}
		if (to != null && mob.action() == null) {
			Vec3 flat = new Vec3(to.x - mob.getX(), 0, to.z - mob.getZ());
			double length = flat.length();
			if (length > (!way.isEmpty() ? 0 : surfacing ? AT_TURN : current == Choice.TO_FOOD ? AT_FOOD : ARRIVED)) {
				velocity = flat.scale(Math.min(length, swimSpeed() / SECOND) / length);
				float yaw = (float) (Mth.atan2(flat.z, flat.x) * Mth.RAD_TO_DEG) - 90.0F;
				mob.setYRot(yaw);
				mob.setYBodyRot(yaw);
				if (!glance.on()) {
					mob.setYHeadRot(yaw);
				}
			}
		}
		if (heldUp(velocity)) {
			turnsAway(to);
			return;
		}
		double floatY = floatY(mob, routine.gills());
		if (routine.dives() && !surfacing && !answering) {
			if (current == Choice.FEED) {
				floatY = Math.min(floatY, feedY);
			} else if (current == Choice.TO_BED || current == Choice.REST) {
				floatY = Math.min(floatY, bedY);
			} else if (target != null && (current == Choice.WANDER || current == Choice.TO_FOOD
					|| current == Choice.FOLLOW || current == Choice.COME || current == Choice.TEMPT)) {
				floatY = Math.min(floatY, straight ? target.y : to.y);
			} else if (routine.gills() || current == null && (larder != null || searches.looking())) {
				// One that only looks for a place stays at its depth: a diver would else rise and dive again for each look.
				floatY = Math.min(floatY, mob.getY());
			}
		} else if (routine.gills() && !charging()) {
			floatY = Math.min(floatY, mob.getY());
		}
		if (charging() && target != null) {
			floatY = Math.min(floatY, target.y);
		}
		if (surfacing && !way.isEmpty()) {
			floatY = Math.min(floatY, way.peek().y);
		} else if (surfacing && upFall) {
			floatY = breath.fallTop().getY() + 1 - draught(mob);
		}
		// A charge leads it up the far bank too (its cross_water).
		double rise = floatY - mob.getY();
		double up = (ashore || charging()) && mob.horizontalCollision ? CLIMB_OUT
				: Mth.clamp(rise * 0.2, -CLIMB, CLIMB);
		// At a fifth of the distance per tick, the game drops the descent up to 0.015 blocks
		// above the bed. Keep moving at its minimum speed until less than one step remains.
		if (current == Choice.FEED && up < 0 && up > -LivingEntity.MIN_MOVEMENT_DISTANCE) {
			up = Math.max(rise, -LivingEntity.MIN_MOVEMENT_DISTANCE);
		}
		mob.setDeltaMovement(velocity.x, up, velocity.z);
	}

	/**
	 * Whether it wants to get on and has not for a while, whatever stops it. The ways to land, back to the water and to a
	 * breath look to that themselves, and a player it follows leads it on.
	 */
	private boolean heldUp(Vec3 velocity) {
		if (velocity == Vec3.ZERO || surfacing || current == Choice.RETURN || current == Choice.ASHORE
				|| current == Choice.TEMPT || swamTo.distanceTo(mob.position()) > 0.5) {
			swamTo = mob.position();
			swamOn = mob.tickCount;
		}
		return mob.tickCount - swamOn > HELD_UP;
	}

	/** Leaves off what it does not get to and chooses anew, for a while not that way. */
	private void turnsAway(Vec3 to) {
		heldAt = mob.position();
		heldWay = to.subtract(heldAt).horizontal().normalize();
		heldUntil = mob.tickCount + TRY_AGAIN;
		swamOn = mob.tickCount;
		way.clear();
		if (charging()) {
			halt();
			threats.charged();
			return;
		}
		if (current == Choice.TO_FOOD) {
			nextMeal = heldUntil;
		} else if (current == Choice.FOLLOW) {
			nextFollow = heldUntil;
		} else if (current == Choice.COME) {
			comeTo = null;
		}
		haven = null;
		target = null;
		if (!answering) {
			current = null;
			nextChoice = 0;
		}
	}

	/** Whether that is the way on which something just held it up here. */
	private boolean heldUpTowards(Vec3 to) {
		return mob.tickCount < heldUntil && heldAt.distanceTo(mob.position()) < HELD_NEAR
				&& to.subtract(mob.position()).horizontal().normalize().dot(heldWay) > 0.5;
	}

	/** The zone of a point it may swim to; none of its own where no water leads straight there. */
	private String zoneOnWay(double x, double y, double z) {
		Vec3 to = new Vec3(x, y, z);
		String zone = zoneAt(mob.level(), to, mob.getBbHeight(), site);
		return routine.stayIn().contains(zone) && !heldUpTowards(to) && leadsTo(to) ? zone : "";
	}

	/** Whether there is water at each block straight on to a point. */
	private boolean leadsTo(Vec3 to) {
		Vec3 from = mob.position();
		int blocks = Mth.ceil(from.distanceTo(to));
		return IntStream.range(1, blocks)
				.allMatch(i -> water(mob.level(), BlockPos.containing(from.lerp(to, i / (double) blocks))));
	}

	/** Where it swims next on its way there: straight at it, or once something stopped it, the next turn of a way round. */
	private Vec3 round(Vec3 to) {
		if (wayTo.distanceToSqr(to) > 4) {
			way.clear();
		}
		boolean stopped = mob.horizontalCollision || routine.dives() && mob.verticalCollisionBelow && to.y < mob.getY() - 1;
		if (way.isEmpty() && stopped && mob.tickCount >= nextWay) {
			wayTo = to;
			way.addAll(WaterWay.find(mob, to, routine.dives(), draught(mob, routine.gills())));
			nextWay = mob.tickCount + (way.isEmpty() ? NO_WAY : 1) * SECOND;
			double length = 0;
			Vec3 at = mob.position();
			for (Vec3 turn : way) {
				length += turn.distanceTo(at);
				at = turn;
			}
			if (length > 0) {
				targetUntil = Math.max(targetUntil, mob.tickCount + (int) (2 * length / speed * SECOND) + 5 * SECOND);
			}
		}
		while (!way.isEmpty() && horizontal(way.peek()) <= AT_TURN
				&& (!routine.dives() || Math.abs(way.peek().y - mob.getY()) < 2 * IN_BLOCK)) {
			way.poll();
		}
		return way.isEmpty() ? to : way.peek();
	}

	/**
	 * Its way up a bank one block above the water, where the game's hop ends just below the top: once out of the water it
	 * keeps rising along the bank until its feet are over the edge, as {@link GroundCrossing} does for a land animal.
	 */
	static final class Edge {
		private double surface;
		private int wetAt = Integer.MIN_VALUE / 2;

		/** Each tick in the water. */
		void wet(AnimatedMob mob) {
			// Its hop may have its feet above the water already in the tick it still counts as in it.
			if (water(mob.level(), mob.blockPosition())) {
				surface = surface(mob.level(), mob.position());
			}
			wetAt = mob.tickCount;
		}

		/** One tick out of it on its way to a place ashore; false where it stands, or the bank is no higher than the water. */
		boolean over(AnimatedMob mob, Vec3 to, float blocksPerSecond) {
			if (mob.isInWater() || mob.onGround() || mob.tickCount - wetAt > LEAVING || to.y < surface + 0.5) {
				return false;
			}
			Vec3 flat = new Vec3(to.x - mob.getX(), 0, to.z - mob.getZ());
			double length = flat.length();
			Vec3 on = length < 1e-6 ? Vec3.ZERO : flat.scale(Math.min(length, blocksPerSecond / SECOND) / length);
			boolean below = mob.horizontalCollision && mob.getY() < to.y;
			mob.setDeltaMovement(on.x, below ? CLIMB_OUT : mob.getDeltaMovement().y, on.z);
			return true;
		}
	}

	/** Whether its haul-out clip plays: from the shore until its body is over the edge. */
	private boolean hauling() {
		return current == Choice.ASHORE && target != null && hauled && mob.tickCount < haulTo && mob.action() != null
				&& mob.action().name().equals(routine.rest().ashore().haulOut().clip());
	}

	/**
	 * One tick of hauling out: at the edge while it reaches for it, then up to the height of its place, then forward by
	 * its own width but not past its place, so it stands on the shore when the clip ends.
	 */
	private void haul() {
		double length = haulTo - haulFrom;
		double at = (mob.tickCount - haulFrom) / length;
		Vec3 flat = new Vec3(target.x - mob.getX(), 0, target.z - mob.getZ());
		Vec3 velocity = Vec3.ZERO;
		if (at >= RISE_FROM && at < OVER_FROM) {
			double left = Math.max(1, haulFrom + OVER_FROM * length - mob.tickCount);
			velocity = new Vec3(0, Math.max(0, (target.y + 0.1 - mob.getY()) / left), 0);
		} else if (at >= OVER_TO) {
			velocity = new Vec3(0, -0.1, 0);
		} else if (at >= OVER_FROM) {
			double step = (mob.getBbWidth() + 0.5) / ((OVER_TO - OVER_FROM) * length);
			velocity = flat.normalize().scale(Math.min(step, flat.length()));
		}
		mob.setDeltaMovement(velocity);
	}

	/**
	 * Whether a return is still under way: it is out of its zones, its move has not ended (arrived, timed out or
	 * cleared) and its target is still water it may swim in. Otherwise the target is dropped and the next choice looks
	 * for water again.
	 */
	private boolean returning(String zone, Vec3 to) {
		return !routine.stayIn().contains(zone) && walksToWater()
				&& routine.stayIn().contains(zoneAt(mob.level(), to, mob.getBbHeight(), site));
	}

	/** Food seen where it stands, in the zone it is in. */
	private List<GroundFood.Observation> seen(String zone) {
		return seen(mob.blockPosition(), zone);
	}

	private List<GroundFood.Observation> seen(BlockPos pos, String zone) {
		return site.food(mob.level(), pos).stream().map(source -> new GroundFood.Observation(source, zone)).toList();
	}

	/**
	 * Whether food lies elsewhere, at its own level or for one that dives also below it: the nearest, kept in {@link #meal}.
	 * It looks around only while it seeks some, waits for that a moment and then goes on with what it does.
	 */
	private boolean foodElsewhere(String zone) {
		if (mob.tickCount < nextMeal || !routine.seeksFood(hunger, zone, seen(zone))) {
			larder = null;
			return false;
		}
		if (larder == null) {
			boolean dives = routine.dives();
			String source = routine.feed().source().name();
			var food = new PlaceSearch.Pass(pos -> site.food(mob.level(), pos).contains(source), this::eatsAt, pos -> true,
					FOOD_LOOKS);
			larder = new PlaceSearch(mob.blockPosition(), Math.min(routine.range(), SEARCH), dives ? (int) DEEP : 0,
					dives ? 1 : 0, List.of(food));
			larder.goOn();
			larderFrom = mob.tickCount;
		}
		if (!larder.done()) {
			return false;
		}
		meal = larder.best();
		larder = null;
		if (meal == null) {
			nextMeal = mob.tickCount + LOOK_AGAIN;
		}
		return meal != null;
	}

	/** Carries on its search for food; true as that ends. */
	private boolean looksForFood() {
		if (larder == null || larder.done()) {
			return false;
		}
		larder.goOn();
		return larder.done();
	}

	private boolean atFood(Vec3 to) {
		return horizontal(to) <= AT_FOOD && (!routine.dives() || Math.abs(to.y - mob.getY()) < IN_BLOCK);
	}

	/**
	 * The height of its feet for this meal: its mouth in the bed, where there is one with its food within a block of it.
	 * Else it stays where it is, as among fish in open water.
	 */
	private double feedY() {
		Level level = mob.level();
		float mouth = mob.shape().grub();
		if (!routine.dives() || Float.isNaN(mouth)) {
			return mob.getY();
		}
		BlockPos pos = mob.blockPosition();
		for (int down = 0; down <= 1; down++, pos = pos.below()) {
			if (level.getBlockState(pos.below()).getCollisionShape(level, pos.below()).isEmpty()) {
				continue;
			}
			return water(level, pos) && eatsAt(pos) ? pos.getY() + Math.max(0, mouth * mob.bodyScale() - DIG) : mob.getY();
		}
		return mob.getY();
	}

	/**
	 * The height of its feet while it sleeps in the water: one that dives lies on the floor under it, unless that is
	 * deeper than it looks. Without a bed there it sleeps afloat, one with gills at its depth.
	 */
	private double bedY() {
		if (!routine.dives() || routine.rest().ashore() != null) {
			return Double.POSITIVE_INFINITY;
		}
		Level level = mob.level();
		BlockPos pos = mob.blockPosition().below();
		for (int down = 0; down < SEARCH; down++, pos = pos.below()) {
			var floor = level.getBlockState(pos).getCollisionShape(level, pos);
			if (!floor.isEmpty()) {
				return pos.getY() + floor.max(Direction.Axis.Y);
			}
		}
		return routine.gills() ? mob.getY() : Double.POSITIVE_INFINITY;
	}

	private boolean eatsAt(BlockPos pos) {
		if (!site.food(mob.level(), pos).contains(routine.feed().source().name())) {
			return false;
		}
		String zone = zoneAt(mob.level(), Vec3.atBottomCenterOf(pos), mob.getBbHeight(), site);
		return routine.eats(zone, seen(pos, zone));
	}

	/** After a stretch of its wander, or once it has its breath back: never in the middle of a dive. */
	private void floatsStill() {
		if (routine.pause() != null) {
			stillUntil = mob.tickCount + routine.pause().sample(random);
		}
	}

	/** Its speed in the water now. */
	private float swimSpeed() {
		return fleeing() ? threats.plan().flee().swim() : charging() ? threats.plan().charge()
				: surfacing && drifts ? speed * SLOWLY
				: current == Choice.FOLLOW && follow() != null ? follow().speed() : speed;
	}

	/**
	 * Its speed on land: its flee's from a threat, its charge's at one, else its walk with a rest place or a seasonal
	 * urge there, else its swim speed.
	 */
	private float landSpeed() {
		if (fleeing() && threats.plan().flee().run() > 0) {
			return threats.plan().flee().run();
		}
		if (charging() && threats.plan().defend().speed() > 0) {
			return threats.plan().defend().speed();
		}
		SwimRoutine.Ashore ashore = routine.rest().ashore();
		return ashore != null ? ashore.walk() : routine.urged() != null ? routine.urged().walk() : speed;
	}

	/** Where its rest place on land is; looks around only while rest is due, and keeps the one found in {@link #shore}. */
	private SwimRoutine.Place place(double tired, boolean open) {
		if (!routine.seeksPlace(tired, open)) {
			return SwimRoutine.Place.NONE;
		}
		boolean here = atRestPlace(mob.blockPosition());
		if (here && (settled != null && horizontal(settled) <= ARRIVED || mob.tickCount < nextShore || liesHere())) {
			return SwimRoutine.Place.HERE;
		}
		if (mob.tickCount < nextShore) {
			return SwimRoutine.Place.NONE;
		}
		PlaceSearch search = toLie(routine.rest().ashore().at());
		if (!search.done()) {
			return here ? SwimRoutine.Place.HERE : SwimRoutine.Place.NONE;
		}
		shore = here ? search.good() : search.best();
		if (shore == null) {
			nextShore = mob.tickCount + LOOK_AGAIN;
			settled = here ? mob.position() : null;
			return here ? SwimRoutine.Place.HERE : SwimRoutine.Place.NONE;
		}
		return SwimRoutine.Place.IN_REACH;
	}

	/**
	 * Its search for the nearest block of this place on land where it lies well ({@link #liesWell}), else for one behind it
	 * ({@link #liesAtPlace}); with neither, the nearest of any is what it found.
	 */
	private PlaceSearch toLie(GroundRestPlace at) {
		Predicate<BlockPos> well = pos -> liesWell(Vec3.atBottomCenterOf(pos), at, CLOSE);
		var on = new PlaceSearch.Pass(pos -> mayBe(pos, at) && !inVain(noShore, pos), pos -> atPlace(pos, at), well);
		var behind = new PlaceSearch.Pass(pos -> !water(mob.level(), pos) && site.walkable(mob.level(), pos)
				&& !inVain(noShore, pos), pos -> liesAtPlace(pos, at), well);
		return onLand(at, BANK.equals(at.place()) ? List.of(on, behind) : List.of(on));
	}

	/** Its search on land, up to a block above the water. In the water it looks from the surface, where it climbs out, however deep it is. */
	private PlaceSearch onLand(Object what, List<PlaceSearch.Pass> passes) {
		BlockPos feet = atSurface(mob);
		return searches.of(what, feet, () -> new PlaceSearch(feet, Math.min(routine.range(), SEARCH), 2, mob.isInWater() ? 2 : 1,
				passes));
	}

	/** What a look or two tells of {@link #atPlace}. */
	private boolean mayBe(BlockPos pos, GroundRestPlace at) {
		return at.place() != null ? atPlace(pos, at) : !water(mob.level(), pos) && sturdy(pos.below());
	}

	/** The same, where it is. */
	private boolean liesHere() {
		return liesWell(mob.position(), going != null ? going.at() : routine.rest().ashore().at(), 0);
	}

	/** With {@code spare} blocks round it, as it stops up to {@link #CLOSE} from the block it goes to. */
	private boolean liesWell(Vec3 feet, GroundRestPlace at, double spare) {
		boolean slidesIn = threats != null && (at.place() == null || at.place().equals(BANK));
		return (!slidesIn || LyingPlace.byWater(mob, feet))
				&& LyingPlace.way(mob, feet, LyingPlace.inland(mob, feet), spare) != null;
	}

	/** Whether a dry block is its rest's place on land, or the place of the pastime it is on its way to. */
	private boolean atRestPlace(BlockPos pos) {
		return liesAtPlace(pos, going != null ? going.at() : routine.rest().ashore().at());
	}

	/** The same as {@link #atPlace}, but behind a bank's blocks it reaches as far inland as its body does from the water. */
	private boolean liesAtPlace(BlockPos pos, GroundRestPlace at) {
		return atPlace(pos, at) || BANK.equals(at.place()) && !water(mob.level(), pos) && site.walkable(mob.level(), pos)
				&& roomOnLand(pos) && LyingPlace.behind(mob, Vec3.atBottomCenterOf(pos), block -> atPlace(block, at));
	}

	/** Whether a dry block is this place on land: the marked place, or any ground its body has room on. */
	private boolean atPlace(BlockPos pos, GroundRestPlace at) {
		if (water(mob.level(), pos)) {
			return false;
		}
		return at.place() == null ? roomOnLand(pos) : at.passes(site.place(mob.level(), pos));
	}

	/** Whether its body can lie at a block: solid ground under all of it and nothing in its way. */
	private boolean roomOnLand(BlockPos pos) {
		Level level = mob.level();
		int r = (int) Math.ceil((mob.getBbWidth() - 1) / 2);
		for (int dx = -r; dx <= r; dx++) {
			for (int dz = -r; dz <= r; dz++) {
				BlockPos floor = pos.offset(dx, -1, dz);
				if (!sturdy(floor) || water(level, floor.above())) {
					return false;
				}
			}
		}
		return level.noCollision(mob, mob.getDimensions(mob.getPose()).makeBoundingBox(Vec3.atBottomCenterOf(pos)));
	}

	private boolean sturdy(BlockPos floor) {
		return mob.level().getBlockState(floor).isFaceSturdy(mob.level(), floor, Direction.UP);
	}

	/** On land to the water, until something stops it ({@link #walksToWater}); water with no way to it it leaves for a while. */
	private void toWater(Vec3 water) {
		landing = water;
		if (!walk(water)) {
			giveUp(noWater, water);
		}
	}

	/**
	 * On land straight there over safe ground, else by a path round what is not, if one ends near it. False with neither:
	 * it stays where it is.
	 */
	private boolean walk(Vec3 to) {
		if (StraightWay.safe(mob, to)) {
			mob.move(to, landSpeed());
			return true;
		}
		mob.stopMove();
		if (mob.tickCount < nextPath) {
			return !mob.getNavigation().isDone();
		}
		return takesPath(to);
	}

	/** Sets out by a path there, if one ends near it; asked at most once a second. */
	private boolean takesPath(Vec3 to) {
		nextPath = mob.tickCount + SECOND;
		Path path = mob.getNavigation().createPath(BlockPos.containing(to), 0);
		if (path == null || path.getEndNode() == null
				|| Vec3.atBottomCenterOf(path.getEndNode().asBlockPos()).subtract(to).horizontalDistance() >= NEAR_LANDING) {
			return false;
		}
		mob.stopMove();
		return mob.getNavigation().moveTo(path, mob.speedModifier(landSpeed()));
	}

	/** Whether its plan has it on land at all: a fish or a whale there stays where it is. */
	private boolean walksOnLand() {
		return routine.rest().ashore() != null || routine.urged() != null
				|| threats != null && threats.plan().flee().run() > 0;
	}

	/**
	 * On land with no water in reach, one stretch on, from where it looks again: towards the water it left while that gets
	 * it nearer, else in a widening spiral, so that it comes by water on any side. After a stretch that took it nowhere it
	 * goes on another way.
	 */
	private void seeksWater() {
		Vec3 here = mob.position();
		if (lastWater != null && (horizontal(lastWater) <= Math.min(routine.range(), SEARCH) || !getsNearer(lastWater))) {
			lastWater = null;
		}
		if (heading != null && stretchFrom.subtract(here).horizontalDistance() < STRETCH / 4.0) {
			heading = Vec3.directionFromRotation(0, random.nextFloat() * 360);
		} else if (lastWater != null) {
			heading = lastWater.subtract(here).horizontal().normalize();
			stretches = 0;
		} else if (heading == null) {
			heading = Vec3.directionFromRotation(0, mob.getYRot());
			stretches = 0;
		} else {
			// Its turns lie as far apart as it sees water on both sides.
			heading = heading.yRot((float) Math.sqrt(Math.PI * STRETCH / (2 * SEARCH * ++stretches)));
		}
		stretchFrom = here;
		nextPath = mob.tickCount + SECOND;
		Path path = AimNavigation.toAny(mob, IntStream.of(0, 1, -1, 2, -2)
				.mapToObj(side -> footing(here.add(heading.yRot(side * (float) Math.PI / 8).scale(STRETCH))))
				.filter(Objects::nonNull).limit(1));
		if (path == null || !mob.getNavigation().moveTo(path, mob.speedModifier(landSpeed()))) {
			nextChoice = SECOND;
			return;
		}
		current = Choice.SEEK;
		targetUntil = mob.tickCount + (int) (2 * path.getNodeCount() / landSpeed() * SECOND) + SECOND;
	}

	/** Whether it still gets nearer to the water it left, asked before each stretch: what it finds no way round may lie between. */
	private boolean getsNearer(Vec3 water) {
		double left = horizontal(water);
		if (heading == null || left < nearest - STRETCH / 4.0) {
			nearest = left;
			noNearer = 0;
		} else {
			noNearer++;
		}
		return noNearer < TRIES;
	}

	/** The ground it has room on at this point, or a few blocks above or below; null with none, or where nothing is loaded. */
	private @Nullable BlockPos footing(Vec3 at) {
		BlockPos level = BlockPos.containing(at);
		return !mob.level().isLoaded(level) ? null : IntStream.of(0, 1, -1, 2, -2, 3, -3, 4, -4).mapToObj(level::above)
				.filter(this::roomOnLand).findFirst().orElse(null);
	}

	/**
	 * Whether it is on its way to the water, each time it is asked. Where something stops it, it takes a path round that
	 * instead, if one ends near where it wants to get in; the rest it goes straight again.
	 */
	private boolean walksToWater() {
		return walksRound(landing);
	}

	/**
	 * Whether it is on its way on land, each time it is asked. Where something stops it or the ground ahead is unsafe, it
	 * takes a path round that instead, if one ends near where it is going; the rest it goes straight again.
	 */
	private boolean walksRound(@Nullable Vec3 to) {
		if (to != null && mob.isMoving()) {
			if (mob.thinks() && !StraightWay.safe(mob, to)) {
				walk(to);
			} else if (mob.horizontalCollision && mob.tickCount >= nextPath) {
				takesPath(to);
			}
		}
		return mob.isMoving() || !mob.getNavigation().isDone();
	}

	/**
	 * Where to get into the nearest water within its wander's range whose zone it may swim in, null with none. Water with
	 * {@link #room} for all of its body comes first: at the edge block a wide one stays lying on the shore. Null also while
	 * it still looks.
	 */
	private @Nullable Vec3 nearestWater() {
		double half = mob.getBbWidth() / 2 + AnimatedMob.ARRIVED;
		BlockPos feet = mob.blockPosition();
		PlaceSearch search = searches.of("water", feet, () -> new PlaceSearch(feet, Math.min(routine.range(), SEARCH), 2, 1,
				List.of(new PlaceSearch.Pass(pos -> water(mob.level(), pos) && !inVain(noWater, pos),
						pos -> routine.stayIn().contains(zoneAt(mob.level(), Vec3.atBottomCenterOf(pos), mob.getBbHeight(), site)),
						pos -> room(pos, half) != null))));
		BlockPos water = search.done() ? search.best() : null;
		if (water == null) {
			return null;
		}
		Vec3 roomy = room(water, half);
		return roomy != null ? roomy : Vec3.atBottomCenterOf(water);
	}

	/**
	 * The point at a block, its middle first, then its sides and corners, with only water this far round it: half its
	 * body, and as near to the point as its move ends; null with none.
	 */
	private @Nullable Vec3 room(BlockPos pos, double half) {
		return room(mob.level(), pos, pos.getY(), half);
	}

	/** The same with water also below it, down to this height. */
	static @Nullable Vec3 room(Level level, BlockPos pos, int down, double half) {
		for (double dx : WITHIN) {
			for (double dz : WITHIN) {
				Vec3 at = Vec3.atLowerCornerWithOffset(pos, dx, 0, dz);
				if (BlockPos.betweenClosedStream(BlockPos.containing(at.add(-half, 0, -half)).atY(down),
						BlockPos.containing(at.add(half, 0, half))).allMatch(p -> water(level, p))) {
					return at;
				}
			}
		}
		return null;
	}

	/** The top block of the water over its feet, or on land its feet's own. */
	static BlockPos atSurface(AnimatedMob mob) {
		BlockPos feet = mob.blockPosition();
		return water(mob.level(), feet) ? feet.atY((int) surface(mob.level(), mob.position()) - 1) : feet;
	}

	private double horizontal(Vec3 to) {
		return Math.hypot(to.x - mob.getX(), to.z - mob.getZ());
	}

	/**
	 * The zone at a point for an animal of this height (style/places.toml): out of water its marked place's or
	 * {@code ground}; in water {@code deep} far below the surface, {@code shallows} where the water is no deeper than it
	 * is tall, otherwise {@code water}.
	 */
	public static String zoneAt(Level level, Vec3 at, double height, GroundSite site) {
		BlockPos pos = BlockPos.containing(at);
		if (!water(level, pos)) {
			var place = site.place(level, pos);
			return place == null ? GroundSite.GROUND : place.zone();
		}
		double surface = surface(level, at);
		int floor = pos.getY();
		for (int i = 0; i < SEARCH && water(level, pos.atY(floor - 1)); i++) {
			floor--;
		}
		if (surface - at.y > DEEP) {
			return "deep";
		}
		return surface - floor <= height ? "shallows" : "water";
	}

	/** The height of the water's surface above a point in water: the top of its highest block below falling water. */
	static double surface(Level level, Vec3 at) {
		BlockPos pos = BlockPos.containing(at);
		int top = pos.getY();
		while (water(level, pos.atY(top + 1)) && !falling(level, pos.atY(top + 1))) {
			top++;
		}
		return top + 1;
	}

	static boolean falling(Level level, BlockPos pos) {
		return level.getFluidState(pos).getValueOrElse(FlowingFluid.FALLING, false);
	}

	static boolean water(Level level, BlockPos pos) {
		return level.getFluidState(pos).is(FluidTags.WATER);
	}
}
