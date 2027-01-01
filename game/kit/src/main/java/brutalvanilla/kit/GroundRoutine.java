package brutalvanilla.kit;

import brutalvanilla.anim.Clip;
import brutalvanilla.kit.GroundPlan.Action;
import brutalvanilla.kit.GroundPlan.Response;
import brutalvanilla.kit.GroundPlan.Threats;
import brutalvanilla.kit.GroundProgress.Intent;
import brutalvanilla.kit.GroundProgress.Outcome;
import brutalvanilla.kit.GroundProgress.Owner;
import brutalvanilla.kit.GroundSeason.Season;
import brutalvanilla.kit.GroundTime.Phase;
import brutalvanilla.kit.HerdEscape.Flight;
import brutalvanilla.kit.HerdEscape.Start;
import brutalvanilla.kit.PredatorFeedDriver.Seen;
import brutalvanilla.kit.PredatorFeedDriver.Step;
import brutalvanilla.terrain.HerdRing;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Server-side, one ground animal. The kit owns action timing, poses and synchronization. */
public final class GroundRoutine implements AnimalRoutine {
	/**
	 * What every ground mob takes for a threat: a player who can be hurt, or a type in this tag.
	 * shortcut: one list for every species, until the food web says who can take whom.
	 */
	public static final TagKey<EntityType<?>> THREATS = TagKey.create(Registries.ENTITY_TYPE,
			Identifier.fromNamespaceAndPath("brutalvanilla-kit", "threats"));
	public static final String ALARM = "alarm";
	public static final String DISTRESS = "distress";
	public static final String NOISE = "noise";
	/** A warning display begins (style/signals.toml, threat), and the blocks it reaches. */
	static final String WARNING = "threat";
	static final double WARNING_RANGE = 12;
	/** Provisional: how long a glance lasts, the little fear it gives, and when it gives up coming to a hurt animal. */
	private static final int LOOK_TICKS = 2 * 20;
	private static final double LOOK_FEAR = 0.1;
	static final int COME_TICKS = 15 * 20;
	/** Provisional: blocks from the hurt animal at which it has arrived. */
	static final double COME_TO = 3;
	static final String RUNS_AT_ONCE = ", runs at once";
	private static final int THINK = 10;
	/** Blocks after which it looks for a place near it again. */
	private static final double MOVED_ON = 4;
	private static final int SECOND = 20;
	/** How long it drives off a hunter last seen after a young one; provisional, so that the hunter gets its meal then. */
	private static final int RAID_KEPT = 15 * SECOND;
	/** Blocks within which a group defender minds another's young, and a hunter counts as still by it; provisional. */
	private static final double BY_YOUNG = 8;
	/** Blocks from its parent within which a young one goes to food, short of where it would hurry back; provisional. */
	private static final double FORAGES_WITHIN = 16;
	/** Blocks within which a beaten hunter with no way out fights: it does not charge one farther off; provisional. */
	static final double PRESSED = 4;
	/**
	 * How near a hunter that stoops at it counts, as a share of how far off it is: it comes faster than one on its
	 * feet, for which the plans' distances are meant. An estimate.
	 */
	private static final double STOOPS = 0.65;
	private static final int NEVER = Integer.MAX_VALUE / 2;
	/** The fear a neighbour's alarm gives: it wakes a sleeper whose wake_above is lower. */
	private static final double ALARM_FEAR = 0.75;
	/** Fear fades from 1 to nothing in ten seconds. */
	private static final double FEAR_FADE = 1.0 / (10 * SECOND);
	/**
	 * Seconds an action may take to end when the mob only starts to watch, so a grazer does not snap its head up.
	 * Provisional: no plan has a value for it. Anything more urgent takes {@link MobAnimation#DEFAULT_HURRY}.
	 */
	private static final float ALERT_HURRY = 0.6F;
	/** Degrees a tick the body turns to face a threat, and how near it must face before a display. */
	static final float TURN = 15.0F;
	private static final float FACING = 20.0F;
	/** Blocks past its reach at which a strike under way still lands. */
	static final double HIT_ROOM = 1;
	/** Blocks short of its reach that a bluffed charge stops. Provisional: no plan gives one. */
	private static final double STOP_SHORT = 1.5;
	/** Blocks before its young that a guarding one takes its place, and how near to that place is near enough; estimates. */
	private static final double GUARD_BEFORE = 3;
	private static final double GUARD_NEAR = 1;
	/**
	 * Kilograms per cubic block of a threat's box, from a player (70 kg) and a wolf (40 kg): the estimate for all but a
	 * mob that says its own mass ({@link AnimatedMob#kilograms}).
	 */
	private static final double DENSITY = 115;
	/** Blocks within which it looks for a member of its group while threatened; past every plan's {@code group_beyond}. */
	private static final double GROUP_SEARCH = 32;
	/** How long after a flight its group finds together again, and the blocks within which its members know of each other. */
	private static final int FIND_AGAIN = 60 * SECOND;
	private static final double SCATTERED = 64;
	/**
	 * Blocks past its carrion feed's reach it still keeps track of the carcass it goes to, so a detour on the way does not
	 * lose it. shortcut: no plan gives one.
	 */
	private static final double KEEP_TRACK = 4;
	/** Blocks across within which it steps straight to a carcass instead of finding a path to it. */
	private static final double STEP_TO = 3;
	/** Blocks of food a search looks for a stand at, at most: leaves over ground it cannot reach them from are many. */
	private static final int SERVINGS = 24;
	/** Times as far as another food it goes for the food its plan puts first, and blocks it goes for that anyway. By eye. */
	private static final double FURTHER = 2, ANYWAY = 8;
	/**
	 * Blocks across and up or down from where it stands that it looks for its rest place or food in. Its wander's range of
	 * its home bounds the search too; this only caps the cost of looking (the template's range is 32 blocks).
	 */
	private static final int PLACE_SEARCH = PlaceSearch.REACH;
	private static final int PLACE_LAYERS = 2;
	/** How many strolls up or down a slope it looks for them, past {@link #PLACE_LAYERS} only on ground to stand on. */
	private static final int PLACE_CLIMBS = 2;
	/** Walks to its rest place or food that may end short, as with another animal in the way, before it wanders instead. */
	private static final int PLACE_TRIES = 6;
	/** Strolls in a row that only a drop it could not climb back leads to, before it takes one rather than stay there. */
	private static final int DROP_TRIES = 8;
	/** Places near by a stroll tries on natural ground, and then on whatever else carries it. */
	private static final int STROLL_TRIES = 6;
	/** The share of its stroll's speed at which it goes while it looks for food. Provisional. */
	private static final float SEEKS = 0.6F;
	/** Times it sets out for its rest place, or finds none, before the ground will do where its plan allows that. */
	private static final int REST_TRIES = 3;
	/**
	 * Blocks a path brings it nearer to its group at least, else it gives up, and how long it then sees to its other
	 * needs. Provisional.
	 */
	private static final double NEARER = 1;
	private static final int REGROUP_PAUSE = 30 * SECOND;
	/** Ticks before it searches again for a path to a block it found no way to; up to twice that by its id, so a herd does not search in one tick. */
	private static final int PATH_PAUSE = 5 * SECOND;
	/** Its pauses between looks for a way off from what crowds it: the first, doubled after each miss up to the most. */
	private static final int WAY_OFF_FIRST = 3 * SECOND;
	private static final int WAY_OFF_MOST = 12 * SECOND;
	private GroundPlan plan;
	/** The plan as compiled; {@link #plan} has its nap as its rest while that holds. */
	private final GroundPlan base;
	private final AnimatedMob mob;
	private final GroundSite site;
	/** Until when a search that found nothing is not repeated, by what it looked for ({@link GroundSite#searchPause}). */
	private final Map<Object, Integer> missedUntil = new HashMap<>();
	private final PlaceSearches searches;
	/** Ticks since its last think, fewer where the end of a search brought this one on: what comes up now and then goes by them. */
	private int passed = THINK;
	/** Where it last found no place of a kind near it. */
	private final Map<String, Miss> nearMisses = new HashMap<>();
	/** By the nearest block it looked for: until when a walk onto it that found no way is not searched again. */
	private final Map<BlockPos, Integer> noWayUntil = new HashMap<>();
	/** The nearest place of its last search, once there is no way to it: at its next think it takes another. */
	private @Nullable BlockPos shut;
	private int dropsRefused;
	/** How often it looked for its rest place since rest was due. */
	private int restTries;
	/** Where it started: its home until it finds its plan's home place. */
	private BlockPos spawn;
	/** The wander of the walk it is on: a seasonal one while its season is open ({@link GroundPlan#wanderIn}). */
	private GroundPlan.Wander stroll;
	/** It walks a seasonal wander, which moves its home with it. */
	private boolean roaming;
	/** The home place it found, kept while the place lasts; else it would drift from one to the next. */
	private @Nullable BlockPos homePlace;
	/** The nearest to its home, in blocks, that its walks back have brought it, and how many since brought it no nearer. */
	private double homeward = Double.POSITIVE_INFINITY;
	private int homeTries;
	private final Random random;
	/** The feed it chose last; null before any in a plan whose only feed is carrion. */
	private GroundPlan.@Nullable Feed feed;
	private final FoodReach reach;
	private final @Nullable GroundActions actions;
	/** The food it goes to or eats beside or above it, null for what is under it. */
	private FoodReach.@Nullable Serving serving;
	/** The height it lay down at, and its age then. */
	private double restY;
	private int restTick;
	private double hunger;
	private double tired;
	private final NeedClock clock = new NeedClock();
	private Function<BlockPos, @Nullable Season> seasons = place -> null;
	private int nextChoice;
	private int nextWalk;
	/** Until when it leaves the shallows it waded into, as from water it does not go into; and where and since when it gets no further there. */
	private int leavesUntil;
	private Vec3 wadedTo = Vec3.ZERO;
	private int wadedAt;
	private int walkLeft;
	private @Nullable Action current;
	private int holdLeft;
	/** Its occasional feeds whose {@code now_and_then} came up, until it eats them. */
	private final Set<GroundPlan.Feed> dueFeeds = new HashSet<>();
	/** The time of day of its last tick; null before its first. */
	private @Nullable Phase time;
	/** One per pastime of the plan: its {@code now_and_then} came up, or the lab asked for it, and it has not played yet. */
	private final boolean[] due;
	/** The lab asked for a pastime: an idle one is then taken instead of the walk. */
	private boolean forced;
	/** Ticks of its season in which the urge to fight fills. Provisional: half a day, as the plans give no rate (#384). */
	static final int URGE = 600 * SECOND;
	/** Its leap into a zone and shake after the water, null without either in the plan. */
	private final @Nullable ChangeMode modes;
	/** Its side of a rut fight, null without one in the plan. */
	private final @Nullable RutDriver rut;
	/** 0 to 1, saved with {@link Needs}. */
	private double urge;
	/** It was in a fight at its last tick. */
	private boolean fighting;
	/** The behaviour that ended since the last decision, for {@code after}. */
	private @Nullable String ended;
	/** The pastime it chose and is walking to its place for. */
	private GroundPlan.@Nullable Pastime going;
	/** Walks to its rest place or food since it last rested, fed or gave up. */
	private int placeTries;
	/** It found no way to its rest place this sleep, so until it no longer wants to rest first it eats where it stands. */
	private boolean noBed;
	/** Whether its move is the last step onto its rest place or food. */
	private boolean stepping;
	private String reason = "settling";
	private @Nullable Response response;
	/** What it began to defend against. */
	private @Nullable LivingEntity turnedOn;
	/** Blocks a second at which it goes to its place before its young. */
	private float guardSpeed;
	private final HerdStand stand;
	private @Nullable LivingEntity threat;
	private double distance = Double.POSITIVE_INFINITY;
	private int sinceSensed = NEVER;
	private boolean checkedThreats;
	private final Vigil vigil = new Vigil();
	private double fear;
	/** The signal it heard since its last think that starts its alert, null without one. */
	private @Nullable String heard;
	/** The danger an alarm since its last think makes it run from at once, null without one. */
	private HerdEscape.@Nullable Seen alarmed;
	/** Whom the last alarm it heard is about, as the caller's ears show; -1 without one. */
	private int alarmAbout = -1;
	private boolean warned;
	private int stayed;
	private int warnLeft;
	/** Its warning plays a clip without a hold loop, which warns once it has played out. */
	private boolean warnsOnce;
	private boolean struck;
	/** What it charged of its own accord: being near that one does not frighten it, until it is hit or that one is gone. */
	private @Nullable LivingEntity stoodUpTo;
	/** Something stopped this charge: it goes by paths for the rest of it. */
	private boolean chargesRound;
	/** What hurt a member of its group it heard, and when. */
	private @Nullable LivingEntity foe;
	/** What last hurt its owner: it stands up to that where it would run for its own sake. */
	private @Nullable LivingEntity forOwner;
	private int foeAt;
	/** A young one that went to food its parent is not at: it eats there before it goes back to that one. */
	private boolean foraging;
	/** Its search for food goes on, after the first moment on a slow stroll with its head low. */
	private boolean seeking;
	/** The hunter it drives off a young one of its group, null with none. */
	private @Nullable Raid raid;
	/** It found no way to such a hunter: until then it answers none. */
	private int noRaidUntil;
	/** The hit a strike or a flight already answered, so one hit starts one response. */
	private int answeredHit = -1;
	/** Whether the charge under way will stop short, null before it is decided. */
	private @Nullable Boolean bluffing;
	private @Nullable GroundDefence defence;
	private @Nullable PlayerStrike playerStrike;
	/** A different threat can draw the animal's attention, never inherit this attack. */
	private boolean lostPlayer;
	/** Start of a missed player attempt. The animal still brakes and recovers on the usual schedule. */
	private int missedAt = -1;
	/** Lost the ordinary opportunity against a player. Only the end of the alert permits another. */
	private boolean spentAlert;
	/** Fixed at the change of response, including when a legacy swimmer reaches land. */
	private boolean trialAttempt;
	private int noticedHit = -1;
	/** The flight of its plan it is about to run, or runs. */
	private GroundPlan.@Nullable Flee flight;
	/** Its flight's first action plays, or has just played out. */
	private boolean opened;
	/** Its alert runs. */
	private boolean watching;
	/** Null for one no food in a player's hand draws. */
	private final @Nullable Tempt tempt;
	/** Null for one that cannot be tamed. */
	private final @Nullable Owned owned;
	/** A player rode it at its last tick. */
	private boolean ridden;
	/** Null without a flee in the plan. */
	private final @Nullable GroundFlee flee;
	/** Its short flights; null without one in the plan. */
	private final @Nullable AirEscape air;
	/** The member whose flight it is about to join, once it is out of its action (#381). */
	private HerdEscape.@Nullable Seen joining;
	/** Walking back to its group ({@link GroundPlan.Follow}). */
	private boolean following;
	/** Whether it went after its group in its hurry when it last set out; counts only while {@link #following}. */
	private boolean hurrying;
	/** The one it last went to; counts only while {@link #following}. */
	private @Nullable AnimatedMob goesTo;
	/** How far its group was where its last path ended, and the tick from which it may follow it again. */
	private double pathFrom;
	private int regroupFrom;
	/** The tick until which it looks for its whole group after a flight, not for its next member alone. */
	private int scatteredUntil;
	/** Its calls now and then, the one it is making until it has sounded, and the member whose call it goes to (#385). */
	private final GroundCalls calls;
	private GroundCalls.@Nullable Call calling;
	/** A call heard that it answers with its own at its next free choice, and the tick until which it may. */
	private GroundCalls.@Nullable Call answer;
	private int answerFrom, answerUntil;
	/** Of the present danger: ticks it has stood in its alert, and whether a neighbour's alarm was heard. */
	private int watched;
	private boolean alarmCalled;
	/** The gesture call under way, until it has sounded. */
	private GroundCalls.@Nullable Call gesturing;
	/** The call it plays answers another, so nobody answers it back: a call that is answered does not relay. */
	private boolean answering;
	private @Nullable AnimatedMob caller;
	/** Whom it glances at, for {@code lookTicks} more; and the hurt animal it comes to until {@code comeUntil}. */
	private @Nullable Entity lookAt, comeTo;
	private final LyingPlace lying;
	private final HeadTurns turns;
	private int lookTicks, comeUntil;
	/** Up after a hit woke it ({@link GroundPlan.Recovery}): who hit it, and ticks since a threat was last sensed. */
	private boolean recovering;
	private @Nullable LivingEntity attacker;
	private int sinceThreat = NEVER;
	/** Its carrion feed's choice and its walk to the carcass and meal there; null without one in its plan (#450). */
	private final @Nullable PredatorFeed carrion;
	private final @Nullable PredatorFeedDriver scavenger;
	private final MealPlace mealPlace;
	/** Its fishing; null without it in its plan (#450). */
	private final @Nullable StrikeDriver fisher;
	/** The behaviours its plan writes as its own steps (#385); one runs at a time. */
	private final List<PlanSteps> steps;
	/** Null without a climb in its plan. */
	private final @Nullable GroundClimb climb;
	/** Its swim through water on a walk and out of it; without a cross_water in its plan only out of it, as it walks. */
	private final GroundCrossing crossing;
	/** Whether it swam its crossing since its last decision on land. */
	private boolean swam;
	/** Its wander in water, null without one in its plan. */
	private final @Nullable GroundWaterWander water;
	/** Whether something on land comes before its water. */
	private boolean ashore;
	/** The carcasses it last looked up on its way to one, and the ticks until it looks again. */
	private List<Seen> seen = List.of();
	private int lookLeft;
	/** What a diet asks of an animal, for the mass of two at one kill. */
	private final Function<LivingEntity, HuntRoutine.@Nullable Profile> profiles;
	/** The kill it drove its hunter off, until it has eaten or left it; null without one ({@link FoodSignal}). */
	private @Nullable Seen taken;
	/** The one it left its kill to, or that warned it off, and it has yet to walk away from. */
	private @Nullable AnimatedMob yielded;
	/** Its way off from a threat it has watched long enough, until it takes it; whether it walks it; when it looks for one again. */
	private @Nullable Path wayOff;
	private boolean movingOff;
	private int nextWayOff;
	/** The pause after its next miss, and where the threat stood at its last one; null after a find. */
	private int wayOffPause = WAY_OFF_FIRST;
	private @Nullable Vec3 noWayOffFrom;
	/** Its hunt and its meal at the kill; null without one in its plan (#450). */
	private final @Nullable HuntDriver hunter;
	/** Its digging prey out of a burrow and its meal at the kill; null without one in its plan (#450). */
	private final @Nullable DigOutDriver digger;

	/** One that knows no animal as prey, so a hunter's never starts its hunt. */
	public GroundRoutine(GroundPlan plan, AnimatedMob mob, GroundSite site, long seed) {
		this(plan, mob, site, other -> null, seed);
	}

	/** @param prey what a hunter's diet asks of an animal; null for one that is nobody's prey */
	public GroundRoutine(GroundPlan plan, AnimatedMob mob, GroundSite site,
			Function<LivingEntity, HuntRoutine.@Nullable Profile> prey, long seed) {
		this.plan = plan;
		base = plan;
		var movement = GroundMovement.active(plan);
		actions = movement == null ? null : new GroundActions(mob, movement);
		mob.groundActions = actions;
		feed = plan.feeds().isEmpty() ? null : plan.feed();
		reach = new FoodReach(mob, site);
		this.mob = mob;
		stand = new HerdStand(mob);
		// Animals that come together do not all choose in one tick.
		nextChoice = mob.getId() % THINK;
		due = new boolean[plan.pastimes().size()];
		turns = new HeadTurns(mob, plan.rest().action().clip(), seed);
		lying = new LyingPlace(mob);
		searches = new PlaceSearches(mob);
		mob.showDoing(() -> new GroundPastimes.Doing(behaviour(), feeding()));
		this.site = site;
		profiles = prey;
		mob.showKill(new Kill());
		mob.showWary(this::spotted);
		mob.showHead(this::headDown, turns);
		mob.showMeal(this::eatsWhereItStands);
		spawn = mob.blockPosition();
		stroll = plan.wander();
		random = new Random(seed);
		hunger = random.nextDouble();
		tired = random.nextDouble();
		flee = plan.threats() == null || plan.threats().flee() == null ? null
				: new GroundFlee(plan.threats().flee().run(), plan.threats().flee().refuge(), mob, site, random);
		if (flee != null && plan.crossing() != null) {
			flee.swimsAt(plan.crossing().speed());
		}
		if (flee != null && plan.threats().flee().groupState() != null) {
			flee.with(() -> middle(plan.threats().flee().sight()));
		}
		air = plan.flights().isEmpty() ? null : new AirEscape(plan.flights(), mob, site, random,
				plan.threats() == null ? 0 : plan.threats().senses(), "roost".equals(plan.rest().at().place()));
		if (air != null && air.behaviour() != null) {
			// Loaded in the air: it lives where it lands.
			spawn = BlockPos.containing(air.below());
		}
		if (plan.threats() != null && plan.threats().hide() != null) {
			mob.closesBy(plan.threats().hide().clip());
		}
		calls = new GroundCalls(plan.calls());
		tempt = plan.tempt().isEmpty() ? null : new Tempt(mob, plan.tempt());
		owned = plan.owner() == null ? null : new Owned(mob, plan.owner(), plan.wander().speed(),
				plan.threats() == null || plan.threats().flee() == null ? 0 : plan.threats().flee().run().speed());
		modes = plan.modes() == null ? null : new ChangeMode(mob, plan.modes(), site);
		rut = plan.rut() == null ? null : new RutDriver(plan.rut().fight(), mob, new Rival(plan.rut()),
				place -> this.seasons.apply(place), random);
		mob.rut(rut);
		if (mob.isYoung() && plan.young() != null) {
			mob.getAttribute(Attributes.SCALE).setBaseValue(plan.young().scale());
			if (actions != null) {
				// A load can restore the scale before it resizes the body. The first server tick
				// already checks whether the eyes are inside a wall, including on the bark.
				mob.refreshDimensions();
			}
		}
		GroundPlan.Carrion feed = plan.carrion();
		carrion = feed == null ? null : new PredatorFeed(feed.feed(), null);
		fisher = plan.strike() == null ? null
				: new StrikeDriver(plan.strike(), mob, site, plan.wander().radius(), false, seed);
		mealPlace = new MealPlace(mob);
		scavenger = carrion == null ? null : new PredatorFeedDriver(carrion, behaviour -> feed.action().hold()
				.sample(random));
		steps = plan.steps().stream().map(own -> new PlanSteps(own, mob, seed)).toList();
		climb = plan.climb() == null ? null : new GroundClimb(plan.climb(), mob, random);
		if (climb != null) {
			if (flee != null && plan.climb().stay() != null) {
				flee.to(climb::refuge, plan.climb().stay());
			}
		}
		GroundPlan.Wander walk = plan.wander();
		crossing = plan.crossing() == null
				? new GroundCrossing(new GroundPlan.Crossing(walk.name(), walk.gait(), walk.speed()), mob, walk.speed())
				: new GroundCrossing(plan.crossing(), mob, walk.speed()).pathing();
		water = plan.crossing() == null || plan.crossing().wander() == null ? null
				: new GroundWaterWander(plan.crossing().wander(), mob, random);
		hunter = plan.hunt() == null ? null : new HuntDriver(plan.hunt(), mob, prey, seed, site, climb);
		digger = plan.dig() == null ? null : new DigOutDriver(plan.dig(), mob, prey, site, seed);
	}

	/** Its kill, or the one it took from another, as those round it find it. */
	private final class Kill implements FoodSignal.Holder {
		@Override
		public @Nullable Seen kill() {
			if (taken != null) {
				return new Seen(taken.id(), taken.x(), taken.y(), taken.z(), taken.zone(), false, scavenging());
			}
			Seen kill = hunter == null || hunter.carrying() ? null : hunter.kill();
			kill = kill == null && digger != null ? digger.kill() : kill;
			return kill == null ? null
					: new Seen(kill.id(), kill.x(), kill.y(), kill.z(), kill.zone(), false, kill.hunterAtIt());
		}

		@Override
		public void giveWay(AnimatedMob to) {
			String why = "gave way to the " + EntityType.getKey(to.getType()).getPath();
			Seen kill = kill();
			// One that was away already has nothing to walk off from.
			boolean at = kill != null && kill.hunterAtIt();
			if (taken != null) {
				taken = null;
				if (at) {
					quitCarrion(why);
				}
			} else {
				ended = at ? behaviour() : ended;
				if (hunter != null) {
					hunter.giveWay(why);
				}
				if (digger != null && digger.kill() != null) {
					digger.quit(why);
				}
			}
			if (at) {
				reason = why;
				nextChoice = 0;
				yielded = to;
			}
		}

		@Override
		public boolean comesTo(AnimatedMob holder) {
			Seen kill = holder.kill();
			return kill != null && kill.hunterAtIt() && plan.carrion() != null && plan.carrion().comes() != null
					&& (scavenger.follows(kill.id()) || !scavenging() && hunger > plan.carrion().feed().hungerAbove())
					&& !noWayTo(kill) && answer(holder, kill) == FoodSignal.Answer.COMES;
		}

		@Override
		public boolean goesFor(int carcass) {
			return scavenger != null && scavenger.follows(carcass);
		}
	}

	/** What a rut fight asks of its two animals. */
	private final class Rival implements RutDriver.Inputs {
		private final GroundPlan.Rut plan;

		Rival(GroundPlan.Rut plan) {
			this.plan = plan;
		}

		@Override
		public RutDriver.@Nullable Traits traits() {
			Double mass = plan.mass().get(mob.form());
			return mass == null ? null : new RutDriver.Traits(mob.form(), mass, urge);
		}

		@Override
		public @Nullable RutDriver driver(AnimatedMob other) {
			return other.rut();
		}
	}

	/**
	 * Its seasonal urge rises in the season of its fights or of a call that waits for it, if its form fights or calls so,
	 * and is gone outside it and after a fight it finished.
	 * True while it fights, which then owns the animal.
	 */
	private boolean fights() {
		if (mob.thinks()) {
			Season season = seasons.apply(mob.blockPosition());
			boolean rising = calls.urges(season, mob.form()) || rut != null && season != null
					&& plan.rut().fight().encounter().starts().forms().contains(mob.form())
					&& plan.rut().fight().encounter().starts().seasons().contains(season.name().toLowerCase(Locale.ROOT));
			urge = rising ? Math.min(1, urge + (double) THINK / URGE) : 0;
		}
		if (rut == null) {
			return false;
		}
		if (rut.tick()) {
			// Its rival may have started the fight before its own tick, so it keeps count itself.
			if (!fighting) {
				fighting = true;
				// Its own walk is over; the fight has given its orders already, so nothing here may stop them.
				current = null;
				walkLeft = 0;
				following = false;
				caller = null;
				stepping = false;
				going = null;
				if (scavenger != null) {
					scavenger.stop();
				}
			}
			return true;
		}
		if (fighting) {
			fighting = false;
			if (!rut.lastPlayed() && (rut.lastEnd() == RutEncounter.End.DONE || rut.lastEnd() == RutEncounter.End.TIE)) {
				urge = 0;
			}
			reason = rut.reason();
			nextChoice = 0;
		}
		return false;
	}

	/** What tells it the season at a place; without this no season-gated feed starts ({@link GroundSeason}). */
	public void seasons(Function<BlockPos, @Nullable Season> seasons) {
		this.seasons = seasons;
	}

	@Override
	public void rates(NeedRates rates) {
		clock.rates(rates);
	}

	public Needs needs() {
		return new Needs(hunger, tired, urge, hunter == null ? null : hunter.saved());
	}

	/** Takes up saved drives and its hunter's kill, leaving the choice under way and its timing alone. */
	public void restore(Needs needs) {
		hunger = needs.hunger();
		tired = needs.tired();
		urge = needs.urge();
		if (hunter != null && needs.kill() != null) {
			hunter.restore(needs.kill());
		}
	}

	/**
	 * Set the drives for a repeatable observation. Let the kit play out any action it interrupts. {@code pastimeDue}
	 * makes its calls due too, and its urge full.
	 */
	public void drives(double hunger, double tired, boolean pastimeDue) {
		this.hunger = hunger;
		this.tired = tired;
		forced = pastimeDue;
		Arrays.fill(due, pastimeDue);
		if (!pastimeDue) {
			going = null;
		}
		calls.set(pastimeDue);
		steps.forEach(own -> own.set(pastimeDue));
		if (climb != null && pastimeDue) {
			climb.due();
		}
		urge = pastimeDue ? 1 : 0;
		nextChoice = 0;
	}

	@Override
	public boolean respondsToThreat() {
		return response != null;
	}

	/** Current trial motion and last outcome. Null for a routine using the comparison route. */
	public @Nullable GroundProgress progress() {
		return actions == null ? null : actions.progress(climb == null ? null : climb.landing());
	}

	public String behaviour() {
		if (ridden) {
			return mob.getVehicle() instanceof Player ? "perch" : "ridden";
		}
		if (climb != null && climb.busy()) {
			return climb.name();
		}
		if (air != null && air.behaviour() != null) {
			return air.behaviour();
		}
		Threats threats = plan.threats();
		if (response != null && threats != null) {
			return switch (response) {
				case ALERT -> threats.alert() != null ? threats.alert().name()
						: threats.warn() != null ? threats.warn().action().name()
						: threats.defend() != null ? threats.defend().name() : "watch";
				case WARN -> threats.warn().action().name();
				case DEFEND -> threats.defend().name();
				case HIDE -> threats.hide().name();
				case GUARD -> "guard_young";
				case FLEE -> flee.fleeing() ? flee.plan().name() : flight.run().name();
			};
		}
		if (water != null && (water.swimming() || water.going() && walking())) {
			return water.name();
		}
		if (crossing.swimming() && !(current != null && grazesAfloat())) {
			return crossing.name();
		}
		if (rut != null && rut.fighting()) {
			return rut.name();
		}
		if (modes != null && modes.behaviour() != null) {
			return modes.behaviour();
		}
		// One that has just lost its parent or grown up may have no rule to follow by any more.
		if (following && follow() != null) {
			return follow().name();
		}
		if (scavenging()) {
			return plan.carrion().action().name();
		}
		if (hunting()) {
			return hunter.behaviour();
		}
		if (fishing()) {
			return fisher.behaviour();
		}
		if (digging()) {
			return digger.behaviour();
		}
		if (stepsNow() != null) {
			return stepsNow().behaviour();
		}
		if (owned != null && (owned.down() || owned.following())) {
			return owned.down() ? "sit" : "follow_owner";
		}
		if (owned != null && current == null && owned.greeting()) {
			return "greet";
		}
		if (tempting()) {
			return "tempt";
		}
		if (current != null) {
			return current.name();
		}
		return (walking() || stepping && mob.isMoving()) ? stroll.name() : "idle";
	}

	public String reason() {
		if (ridden) {
			return mob.getVehicle() instanceof Player ? "on its owner's shoulder" : "a player rides it";
		}
		if (waitsForRoom()) {
			return "waiting for room to stand";
		}
		if (air != null && air.reason() != null) {
			return air.reason();
		}
		if (water != null && water.swimming()) {
			return water.reason();
		}
		return flee != null && flee.fleeing() ? flee.reason() : rut != null && rut.fighting() ? rut.reason()
				: modes != null && modes.behaviour() != null ? modes.reason() : fishing() ? fisher.reason()
				: hunting() ? hunter.reason() : digging() ? digger.reason()
				: stepsNow() != null ? stepsNow().reason() : owned != null && owned.down() ? "told to sit"
				: owned != null && owned.following() ? "follows its owner" : tempting() ? "follows a player holding its food" : reason;
	}

	public String gait() {
		if (ridden) {
			var rides = mob.rig().gaitFor((float) (mob.getKnownSpeed().horizontalDistance() * AnimatedMob.TICKS_PER_SECOND));
			return rides == null ? "stand" : rides.name();
		}
		if (climb != null && climb.busy()) {
			return climb.gait();
		}
		if (air != null && air.gait() != null) {
			return air.gait();
		}
		if (water != null && water.swimming()) {
			return water.gait();
		}
		if (crossing.swimming()) {
			return crossing.gait();
		}
		if (flee != null && response == Response.FLEE) {
			return flee.gait();
		}
		if (rut != null && rut.fighting()) {
			return rut.gait();
		}
		if (hunting()) {
			return hunter.gait();
		}
		if (fishing()) {
			return fisher.gait();
		}
		if (digging()) {
			return digger.gait();
		}
		if (stepsNow() != null) {
			return stepsNow().gait();
		}
		if (owned != null && owned.following() && walking()) {
			var gait = mob.rig().gaitFor(owned.speed());
			return gait == null ? "stand" : gait.name();
		}
		if (tempting()) {
			return walking() ? plan.wander().gait() : "stand";
		}
		if (scavenging() && scavenger.phase() == PredatorFeedDriver.Phase.GOING) {
			var gait = walking() || mob.isMoving() ? mob.rig().gaitFor(carrionSpeed()) : null;
			return gait == null ? "stand" : gait.name();
		}
		if (stepping && mob.isMoving()) {
			return plan.wander().gait();
		}
		if (defence != null) {
			return defence.gait();
		}
		boolean charges = response == Response.DEFEND, guards = response == Response.GUARD;
		if ((charges || guards) && (mob.isMoving() || walking()) || mob.isMoving() && feed != null) {
			var gait = mob.rig().gaitFor(charges ? plan.threats().defend().speed() : guards ? guardSpeed
					: feed.stepSpeed());
			return gait == null ? "stand" : gait.name();
		}
		if (!walking()) {
			return "stand";
		}
		GroundPlan.Follow follow = following ? follow() : null;
		return follow == null ? stroll.gait() : hurrying && follow.hurry() != null ? follow.hurry().gait() : follow.gait();
	}

	private boolean walking() {
		return !mob.getNavigation().isDone();
	}

	public void stop() {
		if (actions != null) {
			actions.observations.clear();
			checkedThreats = false;
			actions.finish(Outcome.INTERRUPTED);
			mob.groundActions = null;
			mob.setAlong(false);
			searches.forget();
			current = null;
			threat = null;
		}
		cancelPlayerStrike();
		trialAttempt = false;
		if (defence != null) {
			defence.end(GroundDefence.Outcome.INTERRUPTED);
			defence = null;
			bluffing = null;
		}
		if (rut != null) {
			rut.stop();
		}
		if (flee != null) {
			flee.stop();
		}
		if (climb != null) {
			climb.stop();
		}
		if (air != null) {
			air.stop();
		}
		mob.getNavigation().stop();
		mob.stopMove();
		stepping = false;
		seeking = false;
		serving = null;
		mob.cut();
		mob.earTarget(null);
		response = null;
		joining = null;
		opened = false;
		watching = false;
		following = false;
		comeTo = null;
		lookTicks = 0;
		if (scavenger != null) {
			scavenger.stop();
		}
		if (hunter != null) {
			hunter.quit("stopped");
		}
		taken = null;
		yielded = null;
		if (fisher != null) {
			fisher.stop("stopped");
		}
		if (digger != null) {
			digger.quit("stopped");
		}
		steps.forEach(own -> own.stop("stopped"));
		if (tempt != null) {
			tempt.drop();
		}
		if (owned != null) {
			owned.drop();
		}
	}

	/** Whether a neighbour's signal starts this alert. Nobody is startled by the noise of its own kind, or by an alarm about it. */
	static boolean hears(GroundPlan.Alert alert, String signal, AnimatedMob mob, Entity from) {
		return from != mob && (alert.hearsAlarm() && signal.equals(ALARM) && !aboutItsKind(mob, from)
				&& !(alert.runs() == GroundPlan.AlarmFlight.GROUP_LOOKS && from.getType() == mob.getType())
				|| signal.equals(NOISE) && from.getType() != mob.getType() && switch (alert.noise()) {
					case IGNORED -> false;
					case LOOKS, ALARMS -> true;
					case THREAT_ALARMS -> from.typeHolder().is(THREATS);
				} || alert.hearsAlarm() && signal.equals(DISTRESS) && mindsAttacker(mob, from));
	}

	/** The noise of what it hunts, unless that is a threat: it starts no alert, it only turns its head to it. */
	static boolean ofPrey(String signal, Entity from, boolean takes) {
		return takes && signal.equals(NOISE) && !from.typeHolder().is(THREATS);
	}

	/** Whether the caller warns of this animal or another of its kind, as prey does of the hunter that is after it. */
	private static boolean aboutItsKind(AnimatedMob mob, Entity from) {
		Entity danger = from instanceof AnimatedMob caller ? mob.level().getEntity(caller.earTargetId()) : null;
		return danger != null && danger.getType() == mob.getType();
	}

	/** Whether what hurt {@code from} alarms it too: whatever hurt one of its kind, else only what it takes for a threat. */
	private static boolean mindsAttacker(AnimatedMob mob, Entity from) {
		LivingEntity by = attacker(from);
		return by != null && by.getType() != mob.getType() && (from.getType() == mob.getType() || by.typeHolder().is(THREATS));
	}

	private static @Nullable LivingEntity attacker(Entity of) {
		return of instanceof LivingEntity living ? living.getLastHurtByMob() : null;
	}

	/** What it heard, for the decision log. */
	static String heard(String signal) {
		return switch (signal) {
			case ALARM -> "alarm from a neighbour";
			case DISTRESS -> "a neighbour was hurt";
			default -> "a noise nearby";
		};
	}

	/** The fear a signal that starts its alert gives; one that only makes it look gives none and wakes no sleeper. */
	static double fearOf(GroundPlan.Alert alert, String signal, HerdEscape.@Nullable Seen danger) {
		return danger != null ? 1
				: !signal.equals(NOISE) || alert.noise() != GroundPlan.Noise.LOOKS ? ALARM_FEAR : 0;
	}

	/**
	 * What a signal makes it run from at once: what the caller watches, else the caller's place; null if it only looks.
	 * A hurt member's attacker counts only for one that flees with its group anyway ({@code herd}); the others watch, as
	 * their plans say what they run from themselves.
	 */
	static HerdEscape.@Nullable Seen runsFrom(GroundPlan.Alert alert, String signal, AnimatedMob mob, Entity from,
			boolean herd) {
		if (signal.equals(DISTRESS)) {
			LivingEntity by = herd && from.getType() == mob.getType() ? attacker(from) : null;
			return by == null ? null : HerdEscape.Seen.from(by);
		}
		if (!signal.equals(ALARM) || !switch (alert.runs()) {
			case NOBODY, GROUP_LOOKS -> false;
			case GROUP -> from.getType() == mob.getType();
			case ANYBODY -> true;
		}) {
			return null;
		}
		Entity danger = from instanceof AnimatedMob caller ? mob.level().getEntity(caller.earTargetId()) : null;
		return HerdEscape.Seen.from(danger == null ? from : danger);
	}

	/** {@code spotted} (style/conditions.toml), asked of this animal by the one that stalks it. */
	private boolean spotted(Entity hunter) {
		return response != null && (alarmAbout == hunter.getId() || threat == hunter
				&& (response != Response.ALERT || plan.threats().alert() != null && mob.looksAt(hunter)));
	}

	/** A glance wakes no sleeper and breaks off nothing; only an animal with nothing to do comes to a call. */
	private void notice(GroundPlan.@Nullable Alert alert, String signal, Entity from) {
		if (from == mob || !(from instanceof LivingEntity sender) || response != null || hunting() || digging() || fishing()
				|| current == plan.rest().action() || hibernating()) {
			return;
		}
		String reaction = SignalDelivery.unalerted(signal,
				alert != null && alert.runs() == GroundPlan.AlarmFlight.GROUP_LOOKS, from.getType() == mob.getType(),
				sender.typeHolder().is(THREATS), hunter != null && hunter.takes(sender));
		if (reaction.equals(SignalDelivery.LOOK)) {
			lookAt = from;
			lookTicks = LOOK_TICKS;
			fear = Math.max(fear, LOOK_FEAR);
		} else if (reaction.equals(SignalDelivery.COME) && current == null && !scavenging() && !recovering
				&& hunger > plan.hunt().hunt().hungerAbove() && !hunter.shuns(from.position())) {
			comeTo = from;
			comeUntil = mob.tickCount + COME_TICKS;
		}
	}

	/** Walks to the hurt animal it heard, in its wander's gait; its hunt starts there as it always does. */
	private boolean comes() {
		if (comeTo == null) {
			return false;
		}
		if (comeTo.isAlive() && mob.tickCount < comeUntil && mob.distanceTo(comeTo) > COME_TO
				&& mob.getNavigation().moveTo(comeTo, mob.speedModifier(plan.wander().speed()))) {
			walkLeft = comeUntil - mob.tickCount;
			reason = "comes to a hurt animal";
			return true;
		}
		comeTo = null;
		mob.getNavigation().stop();
		walkLeft = 0;
		return false;
	}

	/**
	 * Another's warning display. Aimed at this animal, it walks off when it is the one to give way and does nothing that
	 * matters more; standing its ground needs no answer here, as its own warning starts by its plan.
	 */
	private void warnedBy(Entity from) {
		if (!(from instanceof AnimatedMob other) || other.earTargetId() != mob.getId() || response != null
				|| current != null || hibernating() || scavenging() || digging() || fishing() || climb != null && climb.inTree()) {
			return;
		}
		HuntRoutine.Profile own = profiles.apply(mob);
		HuntRoutine.Profile its = profiles.apply(other);
		if (own == null || its == null || !own.givesWayTo(its) || hunter != null && !hunter.warnedOff(other)) {
			return;
		}
		reason = "warned off by the " + EntityType.getKey(other.getType()).getPath();
		comeTo = null;
		nextChoice = 0;
		yielded = other;
	}

	/** It walks off as it wanders, and only then chooses again: a slow one is still beside the other after 3 seconds. */
	private boolean walksOff(Path off) {
		float speed = plan.wander().speed();
		if (!mob.getNavigation().moveTo(off, mob.speedModifier(speed))) {
			return false;
		}
		walkLeft = 15 * SECOND;
		nextChoice = Math.clamp((int) (off.getNodeCount() / speed * SECOND), 3 * SECOND, walkLeft);
		return true;
	}

	/**
	 * Whether the threat is too near to go about its day beside, however long it has watched it: one that is awake and
	 * that it has warned off, or could take it or outweighs it, within its warning or as near as it would notice a hunter
	 * that only stands about. A hunter just warned off may take it no more for now, so that alone does not do. It does
	 * get used to a player, and to a hunter that belongs to one while that does not hunt.
	 */
	private boolean crowded(Threats threats) {
		LivingEntity by = threat;
		if (by == null || by instanceof Player || keptQuiet(by) || !mob.onGround() || climb != null && climb.inTree()) {
			return false;
		}
		double near = Math.max(threats.warn() == null ? 0 : threats.warn().within(), HuntRoutine.stalkSeen(threats.senses(), false));
		return distance <= near && !(by instanceof AnimatedMob animal ? animal.eatsOrSleeps() : by.isSleeping())
				&& (warned || hunts(by, mob) || mass(by) > mass(mob));
	}

	private boolean keptQuiet(LivingEntity by) {
		return by instanceof AnimatedMob hunter && hunter.ownerId() != null && !hunter.stalks(mob) && !hunter.charges(mob);
	}

	/**
	 * Whether it goes off from the threat: it is on its way or finds one. It looks ever more seldom while it finds none,
	 * until the threat stands elsewhere.
	 */
	private boolean goesOff() {
		movingOff &= response == null && walking();
		if (wayOff != null || movingOff) {
			return true;
		}
		if (noWayOffFrom != null && threat.position().distanceTo(noWayOffFrom) >= Vigil.NEWS_STEP) {
			noWayOffFrom = null;
			wayOffPause = WAY_OFF_FIRST;
			nextWayOff = Math.min(nextWayOff, mob.tickCount + WAY_OFF_FIRST);
		}
		if (mob.tickCount < nextWayOff) {
			return false;
		}
		Path off = outOfTheWay(threat);
		if (off == null || threat.position().distanceTo(Vec3.atBottomCenterOf(off.getTarget()))
				< mob.distanceTo(threat) + Vigil.NEWS_STEP) {
			nextWayOff = mob.tickCount + wayOffPause;
			wayOffPause = Math.min(2 * wayOffPause, WAY_OFF_MOST);
			noWayOffFrom = threat.position();
			return false;
		}
		noWayOffFrom = null;
		wayOffPause = WAY_OFF_FIRST;
		wayOff = off;
		return true;
	}

	/** A way off from the other one: of a few draws the first that is no mere step aside, else the farthest, if any. */
	private @Nullable Path outOfTheWay(LivingEntity from) {
		Path found = null;
		double farthest = 0;
		// Many draws find no place at all, so fewer would now and then all miss.
		for (int draw = 0; draw < 10; draw++) {
			Vec3 to = DefaultRandomPos.getPosAway(mob, 8, 2, from.position());
			double distance = to == null ? 0 : to.distanceTo(from.position());
			if (distance <= farthest) {
				continue;
			}
			Path path = mob.getNavigation().createPath(BlockPos.containing(to), 0);
			if (path == null || !path.canReach()) {
				continue;
			}
			found = path;
			farthest = distance;
			if (distance >= mob.distanceTo(from) + 4) {
				break;
			}
		}
		return found;
	}

	/** A signal from a neighbour. A mob never answers its own signal. */
	public void hear(String signal, Entity from) {
		if (ridden) {
			return;
		}
		if (signal.equals(WARNING)) {
			warnedBy(from);
			return;
		}
		// Another's alarm about its owner does not make its owner a threat.
		if (owned != null && signal.equals(ALARM) && from instanceof AnimatedMob alarmer
				&& mob.level().getEntity(alarmer.earTargetId()) instanceof Player about && owned.trusts(about)) {
			return;
		}
		if (signal.equals(DISTRESS) && from instanceof AnimatedMob young) {
			bitten(young);
		}
		GroundPlan.Alert alert = plan.threats() == null ? null : plan.threats().alert();
		// A pack that defends its own does so instead, below.
		boolean defends = signal.equals(DISTRESS) && from.getType() == mob.getType() && plan.threats() != null
				&& plan.threats().defend() != null && plan.threats().defend().starts().hearsDistress()
				&& mayStand(mob, plan.young());
		if (alert != null && !defends && hears(alert, signal, mob, from)
				&& !ofPrey(signal, from, from instanceof LivingEntity sender && hunter != null && hunter.takes(sender))) {
			if (ALARM.equals(signal) && from instanceof AnimatedMob alarmer) {
				alarmAbout = alarmer.earTargetId();
			}
			heard = ALARM.equals(heard) ? ALARM : signal;
			HerdEscape.Seen danger = standsFor(from) ? null : runsFrom(alert, signal, mob, from,
					plan.threats().flee() != null && plan.threats().flee().groupState() != null);
			alarmed = danger == null ? alarmed : danger;
			fear = Math.max(fear, fearOf(alert, signal, danger));
		} else if (!defends) {
			notice(alert, signal, from);
		}
		if (defends) {
			LivingEntity by = attacker(from);
			// What it hunts itself may well hit back at one of the pack.
			if (by != null && (hunter == null || !hunter.hunts(by))) {
				foe = by;
				foeAt = mob.tickCount;
			}
		}
		// Busy or asleep it lets the call pass, as a signal counts only in its moment.
		if (from != mob && signal.equals(GroundCalls.CONTACT) && plan.follow() != null && from instanceof AnimatedMob member
				&& current == null && response == null && !scavenging() && !hunting() && !digging()) {
			caller = member;
		}
		// The answer comes after a short pause, and not at all once the moment has passed (provisional: 1 to 3 s, 10 s).
		GroundCalls.Call own = calls.sending(signal, caller());
		if (from != mob && own != null && answer == null && current == null
				&& response == null && !scavenging() && !hunting() && !digging()) {
			answer = own;
			answerFrom = mob.tickCount + SECOND + random.nextInt(2 * SECOND);
			answerUntil = answerFrom + 10 * SECOND;
		}
	}

	/** What its calls ask about it. */
	private GroundCalls.Me caller() {
		return new GroundCalls.Me(seasons.apply(mob.blockPosition()), mob.form(), urge);
	}

	/** Plays a call's clip; its signal goes out at the clip's sound mark, or at once without one. */
	private void play(GroundCalls.Call call) {
		calling = call;
		mob.play(call.clip());
		if (!mob.rig().clip(call.clip()).marks().containsKey(GroundCalls.SOUND)) {
			sound();
		}
	}

	/** A gesture's marks are only those of its gesture call, as an action may run under it with marks of its own. */
	public void mark(Clip clip, String mark) {
		if (clip.play() != Clip.Play.GESTURE) {
			mark(mark);
		} else if (mark.equals(GroundCalls.SOUND) && gesturing != null && clip.name().equals(gesturing.clip())) {
			gestureSounds();
		}
	}

	/** The strike's {@code hit} mark lands on the threat, or on its hunt's prey, if it is still within reach. */
	public void mark(String mark) {
		// Its kill stays its own while it answers a threat, but the marks are then its answer's.
		if (response == null && hunting()) {
			hunter.mark(mark);
			return;
		}
		if (digging()) {
			digger.mark(mark);
			return;
		}
		LivingEntity target = threat;
		if (mark.equals("hit") && trialAttempt && !(turnedOn instanceof Player)) {
			if (defence != null) {
				defence.mark();
			}
			return;
		}
		if (mark.equals("hit") && response == Response.DEFEND) {
			if (DefenceTrace.ENABLED) {
				DefenceTrace.log(mob, target, "mark", "legacy", "hit", 0, "intent=DEFEND");
			}
			mob.stopMove();	// the end of a charge it struck in
			if (trialAttempt || target instanceof Player && trial(plan.threats().defend())) {
				if (playerStrike != null) {
					playerStrike.mark(target, target != null && target.isAlive() && inReach(plan.threats().defend(), target));
				}
				return;
			}
		}
		if (mark.equals("hit") && response == Response.DEFEND && target != null && target.isAlive()
				&& (actions == null || seesThreat(target) && actions.planted())
				&& inReach(plan.threats().defend(), target)) {
			float health = DefenceTrace.ENABLED ? target.getHealth() : 0;
			Vec3 speed = DefenceTrace.ENABLED ? target.getDeltaMovement() : Vec3.ZERO;
			boolean hit = mob.doHurtTarget((ServerLevel) mob.level(), target);
			if (actions != null) {
				actions.result(Intent.DEFEND, hit ? Outcome.IMPACT : Outcome.REFUSED);
			}
			if (DefenceTrace.ENABLED) {
				DefenceTrace.log(mob, target, "effect", "legacy", "hit", 0,
						"accepted=" + hit + "|damage=" + (health - target.getHealth()) + "|impulse=" + target.getDeltaMovement().subtract(speed));
			}
		} else if (actions != null && mark.equals("hit") && response == Response.DEFEND) {
			actions.result(Intent.DEFEND, Outcome.MISS);
		}
		if (mark.equals(GroundCalls.SOUND)) {
			sound();
		}
	}

	/** Its call sounds: every animal it reaches that does something at it hears it. */
	private void sound() {
		GroundCalls.Call call = calling;
		calling = null;
		if (call == null || (current == null ? response != Response.ALERT : !current.name().equals(call.name()))) {
			return;
		}
		boolean answered = answering;
		answering = false;
		send(call, answered);
	}

	private void send(GroundCalls.Call call, boolean answered) {
		mob.level().getEntitiesOfClass(AnimatedMob.class, mob.getBoundingBox().inflate(call.sends().range()),
				o -> o != mob && o.isAlive()).forEach(o -> {
					var delivery = GroundCalls.reaches(call.sends(), mob, o, mob.distanceTo(o), o.hasLineOfSight(mob),
							o.getType() == mob.getType());
					String reaction = delivery == null ? "" : delivery.reaction();
					if (reaction.equals(GroundCalls.MOVE_NEARER) || reaction.equals(GroundCalls.ALERT)
							|| reaction.equals(GroundCalls.ANSWER) && !answered) {
						o.hear(call.sends().signal(), mob);
					}
				});
	}

	/**
	 * One tick of the routine.
	 *
	 * @param dayTime the time of day in ticks, as the dimension's clock gives it ({@code Level.getDefaultClockTime()});
	 *                its {@link GroundTime#phase} gates each behaviour's start (#447)
	 */
	public void tick(long dayTime) {
		if (actions == null) {
			run(dayTime);
			return;
		}
		if (actions.resume(climb == null ? ThreatMemory.REMEMBER : climb.remember())) {
			stop();
			nextChoice = 0;
		}
		mob.groundActions = actions;
		run(dayTime);
		track();
		// At rest vanilla follows the head, then snaps the body to the path on the first step.
		// Both server and client need to follow the turn before the animal moves.
		mob.setAlong(footed() || actions.strolling());
	}

	/** The same planner chooses the goal. The executor owns a route only for as long as it remains useful. */
	private void track() {
		if (!ridden && actions.falling()) {
			actions.recover();
			return;
		}
		if (!ridden && waitsForRoom()) {
			actions.waitForRoom();
			return;
		}
		boolean onTree = climb != null && climb.busy();
		boolean swimming = crossing.swimming();
		boolean clip = mob.action() != null && mob.action().travel() != null;
		Owner owner = ridden ? Owner.RIDER : swimming ? Owner.WATER : onTree && climb.onTree() ? Owner.TREE
				: defence != null ? Owner.DEFENCE : clip ? Owner.CLIP : mob.isMoving() ? Owner.DIRECT
				: walking() ? Owner.PATH : Owner.STILL;
		var stage = onTree && climb.airborne() ? GroundProgress.Phase.AIRBORNE
				: defence != null && defence.outcome() != null || mob.phase() == MobAnimation.Phase.OUT
						|| mob.phase() == MobAnimation.Phase.HURRIED ? GroundProgress.Phase.RECOVERY
				: mob.phase() == MobAnimation.Phase.HOLD ? GroundProgress.Phase.HOLD
				: mob.action() != null ? GroundProgress.Phase.ACTION
				: owner == Owner.STILL ? GroundProgress.Phase.WAITING : GroundProgress.Phase.APPROACH;
		actions.pursue(intent(onTree, swimming), stage, owner);
	}

	private Intent intent(boolean onTree, boolean swimming) {
		if (ridden) {
			return Intent.RIDER;
		}
		if (onTree) {
			return climb.escaping() ? Intent.FLEE : Intent.CLIMB;
		}
		if (response != null) {
			return switch (response) {
				case ALERT, HIDE -> Intent.ALERT;
				case WARN -> Intent.WARN;
				case GUARD -> Intent.GUARD;
				case FLEE -> Intent.FLEE;
				case DEFEND -> Intent.DEFEND;
			};
		}
		if (swimming) {
			return Intent.SWIM;
		}
		if (following) {
			return Intent.FOLLOW;
		}
		if (current != null) {
			return current == plan.rest().action() ? Intent.REST : feed != null && current == feed.action()
					? Intent.FEED : Intent.PASTIME;
		}
		if (stepsNow() != null || going != null) {
			return Intent.PASTIME;
		}
		if (seeking || serving != null || searches.looking() && hungry(time)) {
			return Intent.FEED;
		}
		return walking() || stepping ? Intent.WANDER : Intent.IDLE;
	}

	/** A low hold is over, but the standing box still intersects a block. */
	private boolean waitsForRoom() {
		return actions != null && mob.action() == null && mob.lowered() && !mob.isInWater();
	}

	private void run(long dayTime) {
		Phase now = GroundTime.phase(dayTime);
		time = now;
		// The look control forgets its target after a tick or two, so a glance is renewed; a threat or a hunt has its own.
		if (lookTicks > 0 && lookTicks-- > 0 && response == null && !hunting() && lookAt.isAlive()) {
			mob.getLookControl().setLookAt(lookAt);
		}
		turns.tick(lookTicks == 0 && response == null && !movingOff && !hunting() && !headDown() && !onWatch());
		if (seeksOnFoot()) {
			turns.lower();
		}
		hunger = clock.hunger(hunger);
		tired = clock.tired(tired, current == plan.rest().action() && mob.isHeld()
				&& mob.phase() == MobAnimation.Phase.HOLD, holdLeft);
		// Under a rider it does nothing of its own; only its drives go on.
		// One it cannot be steered by still has to swim for both.
		boolean perched = owned != null && owned.perched();
		if (perched) {
			// Where its owner takes it is its home.
			settle();
		}
		if (perched || mob.getControllingPassenger() instanceof Player || mob.getFirstPassenger() instanceof Player && !mob.isInWater()) {
			if (!ridden) {
				stop();
				heard = null;
				ridden = true;
			}
			return;
		}
		ridden = false;
		if (current == null) {
			plan = base.napping(hunger, tired, now);
		}
		if (playerAttempt() && mob.isInWater()) {
			losePlayer();
		}
		if (defence != null && mob.isInWater()) {
			defence.end(GroundDefence.Outcome.UNSAFE);
			finishDefence();
		}
		// Its next breath comes before all else it does in the water.
		boolean comesUp = crossing.comesUp(response == Response.FLEE);
		boolean wading = !comesUp && water != null && water.tick(now, ashore,
				current == null && response == null && mob.action() == null);
		if (wading) {
			walkLeft = 0;
		}
		if (water != null && mob.thinks()) {
			ashore = wantsAshore(now);
		}
		// In the water it stays in, the crossing only keeps it afloat, unless it walks somewhere.
		// Fishing in the shallows it stands on the bottom: its crossing would take it ashore or across.
		// One that never crosses water stands in all the shallows it goes into.
		boolean fishes = !comesUp && (fishing() || plan.crossing() == null) && wades();
		if (!fishes || !walking() || !mob.horizontalCollision || wadedTo.distanceToSqr(mob.position()) > 0.25) {
			wadedTo = mob.position();
			wadedAt = mob.tickCount;
		} else if (mob.tickCount - wadedAt > 2 * SECOND) {
			leaveShallows();
			fishes = !comesUp && wades();
		}
		if (fishes) {
			crossing.stand();
		}
		Vec3 swimsFrom = response == Response.FLEE && flee != null ? flee.swimsFrom() : null;
		boolean swimsOut = response == Response.FLEE && flee != null && flee.swimsOut();
		boolean swimming = !wading && !fishes
				&& crossing.tick(swimsFrom != null || swimsOut || response != Response.FLEE && !grazesAfloat()
				&& !(water != null && water.holds() && mob.getNavigation().isDone()), swimsFrom);
		if (flee != null) {
			flee.afloat(swimming);
		}
		swam |= swimming;
		if (swimming && walkLeft > 0) {
			walkLeft = 15 * SECOND;    // the walk goes on past the water
		}
		if (recovering) {
			recover(plan.recovery());
		}
		if (waitsForRoom()) {
			if (response == Response.DEFEND) {
				abortApproach(GroundDefence.Outcome.BLOCKED);
			}
			if (mob.getLastHurtByMob() instanceof Player && mob.getLastHurtByMobTimestamp() > answeredHit) {
				spendAlert();
				answeredHit = mob.getLastHurtByMobTimestamp();
			}
			threat = null;
			mob.earTarget(null);
			mob.getNavigation().stop();
			mob.stopMove();
			mob.getMoveControl().setWait();
			return;
		}
		if (climb != null && climbs(now)) {
			return;
		}
		// Live prey beside it comes before its fishing and the flight to where it fishes.
		if (fisher != null && !fishing() && fishingSeason() && !hunting()
				&& (air == null || air.behaviour() == null) && response == null
				&& current == null && mob.onGround() && mob.action() == null && !mob.hasWaiting() && !restsFirst(now)) {
			// Its hunter looks once a think; on the first tick that a flight could leave, it has looked.
			startsHunt();
		}
		// A flight by air skips the threat responses, so a patrol senses for itself.
		if (air != null && air.patrolling() && plan.threats() != null && mob.thinks()) {
			sense(plan.threats().senses());
		}
		// A flight owns the mob; a sleeper is not calm once woken, by the threat responses' own rule.
		if (air != null && air.tick(threat, response == null && (rut == null || !rut.fighting()),
				restsFirst(now) || hunting() ? 0 : hunger, () -> hungry(now),
				plan.restsFirst(hunger, tired, now), this::makeWay)) {
			return;
		}
		LivingEntity hurtOwner = owned != null && mob.thinks() ? owned.attacker() : null;
		if (hurtOwner != null) {
			foe = hurtOwner;
			foeAt = mob.tickCount;
			forOwner = hurtOwner;
		}
		if (plan.threats() != null && threats(plan.threats())) {
			if (tempt != null) {
				tempt.drop();
			}
			if (owned != null) {
				owned.drop();
			}
			return;
		}
		if (fights()) {
			return;
		}
		if (modes != null && modes.tick()) {
			return;
		}
		if (owned != null && sits(wading)) {
			return;
		}
		if (fishes(now)) {
			return;
		}
		if (scavenging()) {
			scavenge(now);
			return;
		}
		if (hunting()) {
			hunt(now);
			return;
		}
		if (digging()) {
			dig(now);
			return;
		}
		if (owned != null && stepsNow() == null && (followsOwner(wading) || !wading && current == null && response == null
				&& mob.onGround() && mob.action() == null && !mob.hasWaiting() && (owned.greets() || owned.perches()))) {
			return;
		}
		// Steps under way end first; no new ones start while it follows.
		if (tempt != null && stepsNow() == null && tempted(wading)) {
			return;
		}
		if (takesSteps()) {
			return;
		}
		if (current != null) {
			if (mob.action() != null) {
				continueAction(now);
				return;
			}
			ended = current.name();
			current = null;
			nextChoice = 0;
		}
		if (mob.action() != null || wading) {
			return;
		}
		if (walkLeft > 0 && --walkLeft == 0) {
			mob.getNavigation().stop();
		}
		if (serving != null && !walking() && !mob.isMoving() && mob.onGround() && reach.at(serving)
				&& hunger > serving.feed().hungerAbove() && !reach.faces(serving)) {
			reason = "turns to its " + serving.feed().source().name();
			return;
		}
		passed = THINK;
		if (searches.goOn()) {
			passed = Math.clamp(THINK + 1 - nextChoice, 1, THINK);
			nextChoice = 0;
		}
		if (lying.turns() || --nextChoice > 0) {
			return;
		}
		// Once facing the bite, a turn to put its rear on land would undo that aim every tick.
		if (actions != null && serving != null && !walking() && !mob.isMoving() && mob.onGround()
				&& reach.at(serving) && !biteStance(serving.feed())) {
			FoodReach.Serving other = reach.ground(serving.feed()) ? null : serve(serving.feed(), serving.block());
			if (other == null || reach.at(other) || placeTries >= PLACE_TRIES) {
				noWay(serving.block());
				placeTries = 0;
			}
			searches.forget(serving.feed());
			serving = null;
			nextWalk = 0;
		}
		nextChoice = THINK;
		nextWalk -= passed;
		if (!grazesAfloat() && (!mob.onGround() || mob.isInWater() && !wades())) {
			// A hop on its way does not end a walk, so the walk's reason stands.
			if (mob.isInWater()) {
				reason = plan.crossing() != null ? "crossing the water" : "leaving the water";
			} else if (!walking()) {
				reason = "waiting to land";
			}
			if (seeking && !searches.looking()) {
				nextChoice = 1;    // it knows of its food: as soon as it is down
			}
			return;
		}
		boolean sought = seeking;
		seeking = false;
		if (hibernate(seasons.apply(mob.blockPosition()))) {
			return;
		}
		if (wayOff != null) {
			Path off = wayOff;
			wayOff = null;
			// Something else, such as its owner, may have led it elsewhere since.
			movingOff = off.getNodePos(0).closerToCenterThan(mob.position(), 2) && walksOff(off);
			if (movingOff) {
				return;
			}
		}
		// Its next walk leads to something else.
		movingOff = false;
		if (yielded != null) {
			Path off = yielded.isAlive() && mob.distanceTo(yielded) <= WARNING_RANGE ? outOfTheWay(yielded) : null;
			if (off != null && walksOff(off)) {
				yielded = null;
				return;
			}
			// With no way it looks again at its next think, while that one is still near.
			if (!yielded.isAlive() || mob.distanceTo(yielded) > 8) {
				yielded = null;
			}
		}
		if (regroup(now)) {
			return;
		}
		// Before anything its home bounds; the scan is costly, so only when it may walk again or while it goes on.
		if (nextWalk <= 0 && !walking() || searches.has(homeSearch())) {
			findHome();
		}
		for (GroundPlan.Feed f : plan.feeds()) {
			if (f.minutes() > 0 && random.nextDouble() < (double) passed / (f.minutes() * 60 * SECOND)) {
				dueFeeds.add(f);
			}
		}
		Season season = seasons.apply(mob.blockPosition());
		boolean restsFirst = !recovering && !tooAfraid() && plan.restsFirst(hunger, tired, now);
		PredatorFeed.Decision carcass = carcass(now);
		// A kill that another is at comes before its own hunt, else it would hunt the one it only has to drive off.
		boolean drawn = carcass != null && carcass.target() != null && carcass.target().called();
		if (!restsFirst && !drawn && (startsHunt() || startsDig())) {
			return;
		}
		if (restsFirst) {
			comeTo = null;
		} else if (comes()) {
			return;
		}
		if (swam && !mob.isInWater()) {
			swam = false;
			ended = crossing.name();
		}
		// A feed that follows what just ended comes before any it is hungry for.
		GroundPlan.Feed then = plan.chained().stream()
				.filter(t -> t.after().equals(ended) && t.feed().when().open(now) && t.feed().season().open(season)
						&& (food(t.feed(), mob.blockPosition()).eligible() || served(t.feed())))
				.map(GroundPlan.Then::feed).findFirst().orElse(null);
		GroundPlan.Feed meal = then != null ? then
				: plan.feedFor(hunger, now, season, f -> due(f) && localMeal(f, now, season));
		if (!plan.wantsRest(tired, now)) {
			restTries = 0;
		}
		String noRest = noRestHere();
		if (noRest == null && plan.wantsRest(tired, now) && restTries < REST_TRIES
				&& LyingPlace.way(mob, mob.position(), mob.getYRot()) == null) {
			noRest = "too little dry ground for its length";
		}
		calls.roll(passed, now, random);
		boolean restElsewhere = noRest != null && !recovering && !tooAfraid() && plan.wantsRest(tired, now);
		noBed &= restsFirst;
		// Its rest comes first on the way to its place too, else it stops at every bite there.
		if (restElsewhere && restsFirst && !noBed) {
			meal = then;
		}
		// Its hunt and its dig had nothing to start on above: hungry for those alone, it may wait for prey.
		GroundPlan.Pastime pastime = pastime(now,
				restElsewhere || plan.feedFor(hunger, now, season, this::due) != null,
				hunter != null && hunger > plan.hunt().hunt().hungerAbove()
						|| digger != null && hunger > plan.dig().dig().hungerAbove());
		Action choice = plan.choose(hunger, tired, now, meal, carcass != null && carcass.kind() != null,
				noRest == null, pastime);
		if (choice == plan.rest().action() && climb != null && climb.beforeRest(tired, now)) {
			dropForClimb();
			reason = climb.reason();
			return;
		}
		// A sleeper lies, and a grazer stands, for long: with none of its length over the water.
		if (choice != null && !mob.isInWater() && (choice == plan.rest().action()
				|| meal != null && choice == meal.action() && !meal.source().where().contains("water"))
				&& lying.turnsFirst(mob.getYRot())) {
			mob.getNavigation().stop();
			walkLeft = 0;
			nextChoice = 0;
			if (actions != null) {
				serving = null;    // a rest turn also takes precedence over any earlier aim
			}
			reason = "turns off the edge";
			return;
		}
		ended = null;
		if (answer != null && mob.tickCount > answerUntil) {
			answer = null;
		}
		boolean answers = choice == null && answer != null && mob.tickCount >= answerFrom;
		if (plan.follow() != null && nearestMember(plan.follow().beyond()) != null) {
			calls.together(mob.tickCount);
		}
		GroundCalls.Call call = answers ? answer
				: choice == null && !walking() ? calls.take(now, mob.tickCount, caller()) : null;
		if (answers) {
			calls.made(call, mob.tickCount);
			answer = null;
			mob.getNavigation().stop();
			walkLeft = 0;
		}
		if (choice != null || call != null) {
			endStep();
		}
		if (call != null) {
			reason = answers ? "answers a call" : "calls now and then";
			answering = answers;
			current = call.action();
			play(call);
		} else if (choice != null && plan.carrion() != null && choice == plan.carrion().action()) {
			mob.getNavigation().stop();
			walkLeft = 0;
			reason = carcass.reason();
			lookLeft = 0;
			scavenge(now);
		} else if (choice != null && meal != null && choice == meal.action() && !food(meal, mob.blockPosition()).eligible()
				&& !served(meal)) {
			goTo(beside(meal));
		} else if (choice != null) {
			mob.getNavigation().stop();
			walkLeft = 0;
			current = choice;
			holdLeft = choice.hold().sample(random);
			if (meal != null && choice == meal.action()) {
				feed = meal;
				if (food(meal, mob.blockPosition()).eligible()) {
					serving = null;
				}
				dueFeeds.remove(meal);
				placeTries = 0;
				reason = (meal == then ? "goes on to " : "hungry on ") + feed.source().name();
			} else if (choice == plan.rest().action()) {
				restY = mob.getY();
				restTick = mob.tickCount;
				placeTries = 0;
				reason = tired > plan.rest().tiredAbove() ? "tired at rest time" : "rest time";
			} else {
				int index = plan.pastimes().indexOf(pastime);
				reason = GroundPastimes.eventful(pastime.starts()) ? "pastime due while idle"
						: "idle, took " + pastime.action().name() + " over a walk";
				due[index] = false;
				forced = false;
				going = null;
				placeTries = 0;
			}
			if (mob.rig().clip(choice.clip()).hasLoop()) {
				mob.start(choice.clip());
			} else {
				mob.play(choice.clip());	// a pastime with no loop to hold: once (the moose's shake)
			}
		} else if (sought && walking() && searches.looking()) {
			seeking = true;
		} else if (sought || !walking() && nextWalk <= 0) {
			if (climb != null && climb.inTree() && staysInTree(now)) {
				return;
			}
			endStep();
			if (sought) {
				// The navigation would take the path it is on for one to its food.
				mob.getNavigation().stop();
				nextWalk = 0;
			}
			// The order plan.choose has where it stands: its sleep time before any hunger, else the stronger drive.
			boolean restFirst = restElsewhere && restsFirst;
			boolean toRest = restFirst && toRestPlace();
			noBed |= restFirst && !toRest;
			if (toRest && searches.looking()) {
				return;
			}
			// With no rest place to go to, it hunts rather than starve.
			boolean goes = toRest || restFirst && (toRoost() || startsHunt() || startsDig()) || toFood(now, sought)
					|| restElsewhere && !restFirst && toRestPlace() || toGoing() || toWater();
			// While it still looks for food this think comes again, and counts then.
			restTries += restFirst && !searches.looking() ? 1 : 0;
			if (goes) {
				return;
			}
			// Nothing better to do than walk about: it may take off on a patrol instead.
			if (air != null && !restsFirst && air.patrol(hunger, now, this::makeWay)) {
				return;
			}
			wander(now);
			if (water != null && water.goes()) {
				reason += ", no water near to stay in";
			}
			if (noRest != null && plan.wantsRest(tired, now)) {
				reason += (tired > plan.rest().tiredAbove() ? ", tired but " : ", rest time but ") + noRest;
			}
			List<String> lacks = new ArrayList<>();
			if (meal == null) {
				plan.feeds().stream().filter(f -> hunger > f.hungerAbove() && paced(f))
						.map(f -> !f.season().open(season) ? "not its season to " + f.action().name()
								: !f.when().open(now) ? "not its time to " + f.action().name()
								: due(f) ? food(f, mob.blockPosition()).reason()
								: "no " + f.near().place() + " near to " + f.action().name())
						.forEach(lacks::add);
			}
			if (carcass != null && carcass.kind() == null && hunger > plan.carrion().feed().hungerAbove()) {
				lacks.add(carcass.reason());
			}
			if (hunter != null && hunger > plan.hunt().hunt().hungerAbove()) {
				lacks.add(hunter.reason());
			}
			if (fisher != null && hunger > plan.strike().hungerAbove()) {
				lacks.add(fishingSeason() ? fisher.reason() : "not its season to " + plan.strike().behaviour());
			}
			if (digger != null && hunger > plan.dig().dig().hungerAbove()) {
				lacks.add(digger.reason());
			}
			if (!lacks.isEmpty()) {
				reason += ", hungry but " + String.join(" and ", lacks);
			}
		}
	}

	/** Its rest, with a place in reach or none needed or the ground good enough, or a feed that is due takes it out of its water. */
	private boolean wantsAshore(Phase now) {
		GroundRestPlace at = plan.rest().at();
		return !recovering && !tooAfraid() && plan.restsFirst(hunger, tired, now)
				&& (at.place() == null || at.groundWillDo() || placeWithin(at.place(), plan.wander().radius()))
				// shortcut: due, not found: with none of its food ashore it goes back and forth at the bank.
				|| plan.feedFor(hunger, now, seasons.apply(mob.blockPosition()), this::due) != null
				|| plan.carrion() != null && hunger > plan.carrion().feed().hungerAbove() && plan.carrion().when().open(now);
	}

	/** At its water's hours, on land: walks to the nearest water in reach. */
	private boolean toWater() {
		if (water == null || !water.goes()) {
			return false;
		}
		BlockPos here = mob.blockPosition();
		if (nearest(water, water::surfaceAt, here, water.range()) == null
				|| !water.go(places(water::surfaceAt, here, water.range()), plan.wander().speed())) {
			return false;
		}
		nextWalk = SECOND;
		reason = "going to its water";
		return true;
	}

	/** Whether it wants to rest more than to feed. */
	private boolean restsFirst(Phase now) {
		return !tooAfraid() && plan.wantsRest(tired, now) && (plan.rest().scheduled(now) || tired > hunger);
	}

	/** The one of its own steps that runs now, null with none. */
	private @Nullable PlanSteps stepsNow() {
		for (PlanSteps own : steps) {
			if (own.active()) {
				return own;
			}
		}
		return null;
	}

	/** Its own steps, which start between two actions on the ground. True on a tick that belongs to one. */
	private boolean takesSteps() {
		PlanSteps before = stepsNow();
		if (steps.isEmpty() || before == null && (current != null || !mob.thinks() || mob.isInWater()
				|| climb != null && climb.inTree())) {
			return false;
		}
		Season season = seasons.apply(mob.blockPosition());
		double member = nearestMember();
		for (PlanSteps own : before == null ? steps : List.of(before)) {
			String did = own.behaviour();
			if (actions != null && !actions.planted()) {
				if (before != null) {
					own.stop("lost support");
					actions.finish(Outcome.LOST_SUPPORT);
				}
				return false;
			}
			own.tick(season, hunger, threat, member);
			if (own.active()) {
				if (before == null) {
					// It has ended the walk itself.
					stepping = false;
					walkLeft = 0;
					placeTries = 0;
					going = null;
					following = false;
					caller = null;
				}
				return true;
			}
			if (before != null) {
				reason = own.reason();
				if (actions != null) {
					actions.finish(own.completed() ? Outcome.COMPLETED : Outcome.INTERRUPTED);
				}
				ended = did;
				nextChoice = 0;
				return true;
			}
		}
		return false;
	}

	private boolean fishing() {
		return fisher != null && fisher.active();
	}

	/** Whether its season to fish is open where it is; an unknown season is closed. */
	private boolean fishingSeason() {
		return fisher != null && plan.strike().season().open(seasons.apply(mob.blockPosition()));
	}

	/**
	 * Whether it floats at the food of a feed it eats afloat, eating it or hungry for it: then it holds still there,
	 * unless it is on its way to its group.
	 */
	private boolean grazesAfloat() {
		if (!mob.isInWater() || following) {
			return false;
		}
		if (current != null) {
			return feed != null && feed.afloat() && current == feed.action();
		}
		return plan.feeds().stream().anyMatch(f -> f.afloat() && hunger > f.hungerAbove() && due(f)
				&& food(f, mob.blockPosition()).eligible());
	}

	/**
	 * Whether it stands in water it goes into: water it fishes in, where it rests, wanders and preens as from the ground,
	 * or shallows a feed of its plan lives in, which it does not rest in ({@link #noRestHere}).
	 */
	private boolean wades() {
		if (grazesAfloat()) {
			return true;
		}
		if (fisher == null && plan.feeds().stream().noneMatch(GroundPlan.Feed::wades)) {
			return false;
		}
		if (mob.tickCount < leavesUntil) {
			return false;
		}
		String zone = Wading.zoneAt(mob, mob.position(), site);
		return fishingSeason() && plan.strike().source().where().contains(zone)
				|| plan.feeds().stream().anyMatch(GroundPlan.Feed::wades) && wadingZone(mob.position()).equals("shallows");
	}

	/**
	 * Out of shallows it cannot walk out of: from their floor a bank one block above the water is two blocks up. It swims
	 * to land as from any water; one that fishes there stays.
	 */
	private void leaveShallows() {
		if (fisher == null && mob.isInWater()) {
			leavesUntil = mob.tickCount + 10 * SECOND;
		}
	}

	/** The zone at a point for a feed it wades in for: shallows only where its eyes stay above the water, else it drowns. */
	private String wadingZone(Vec3 at) {
		return SwimDriver.zoneAt(mob.level(), at, mob.getEyeHeight(), site);
	}

	/**
	 * Its fishing (#450), which owns it from the way to its spot until it has eaten. It starts between two actions. A
	 * stronger wish to rest keeps it from starting, and ends it until it strikes. True on a tick that belongs to it.
	 */
	private boolean fishes(Phase now) {
		if (fisher == null || hunting()) {
			return false;
		}
		boolean before = fisher.active();
		if (!before && (current != null || !mob.thinks() || !fishingSeason() || scavenging() || digging()
				|| stepsNow() != null)) {
			return false;
		}
		if ((!before || fisher.empty()) && restsFirst(now)) {
			fisher.stop("time to rest");
			return false;
		}
		hunger = fisher.tick(hunger);
		if (fisher.active()) {
			if (!before) {
				// It has ended the walk itself.
				stepping = false;
				walkLeft = 0;
				placeTries = 0;
				going = null;
				following = false;
				caller = null;
			}
			return true;
		}
		if (before) {
			reason = fisher.reason();
			nextChoice = 0;
		}
		return before;
	}

	/** Told to sit, it does nothing else, but sleeps out a sleep first. True while that owns it. */
	private boolean sits(boolean wading) {
		if (!owned.told()) {
			if (owned.rise()) {
				settle();
			}
			return false;
		}
		if (wading || mob.isInWater() && !wades() || climb != null && climb.inTree()) {
			owned.drop();
			return false;
		}
		// On the tick its sleep has played out the order takes it, before anything new is chosen.
		boolean busy = mob.action() != null || mob.hasWaiting();
		if (busy && (current == plan.rest().action() || hibernating()) || !owned.down() && !mob.onGround()) {
			return false;
		}
		if (!owned.down() || current != null) {
			// Loaded sitting, or in a pastime that sits, it stays down.
			if (!owned.inSit()) {
				makeWay();
			}
			current = null;
			if (tempt != null) {
				tempt.drop();
			}
		}
		owned.sit();
		return true;
	}

	/** After its owner, out of a walk or a pastime; a sleep or a meal under way ends first. True while that owns it. */
	private boolean followsOwner(boolean wading) {
		boolean busy = mob.action() != null || mob.hasWaiting();
		if (wading || busy && (current == plan.rest().action() || feed != null && current == feed.action() || hibernating())
				|| climb != null && climb.inTree() || !owned.following() && !mob.onGround()
				|| mob.isInWater() && !wades()) {
			owned.drop();
			return false;
		}
		boolean was = owned.following();
		if (owned.look() == null) {
			if (was) {
				mob.getNavigation().stop();
				settle();
			}
			return false;
		}
		if (!was || current != null) {
			makeWay();
			if (tempt != null) {
				tempt.drop();
			}
		}
		// Out of its action first, as for food.
		if (mob.action() == null) {
			owned.follow();
			if (!owned.following()) {
				// It gave up.
				settle();
			}
		}
		return true;
	}

	/** Where its owner has brought it is its home now, else it would walk back to the old one. */
	private void settle() {
		spawn = mob.blockPosition();
		homePlace = null;
		nextChoice = 0;
	}

	/** Follows a player with its food, out of a feed or a pastime but not out of its sleep. True while that owns it. */
	private boolean tempted(boolean wading) {
		if (wading || current == plan.rest().action() || hibernating() || climb != null && climb.inTree()
				|| !tempt.on() && !mob.onGround() || mob.isInWater() && !wades()) {
			tempt.drop();
			return false;
		}
		boolean was = tempt.on();
		if (!tempt.look(this::tempts)) {
			if (was) {
				reason = "the food is gone";
				nextChoice = 0;
			}
			return false;
		}
		if (!was || current != null) {
			endStep();
			leave(false, ALERT_HURRY);
			following = false;
			caller = null;
			comeTo = null;
			going = null;
		}
		// Out of its action first: a lying grazer gets up before it walks.
		if (mob.action() == null) {
			tempt.follow(plan.wander().speed());
		}
		return true;
	}

	/** A player offering its food, who is no threat to it meanwhile. One who hurt it or its own is not (#385). */
	private boolean tempts(Player player) {
		return tempt != null && tempt.offers(player) && !(distressed() && player == foe);
	}

	private boolean tempting() {
		return tempt != null && tempt.on() && current == null && response == null;
	}

	private void continueAction(Phase now) {
		boolean feeding = feed != null && current == feed.action();
		boolean sleeping = current == plan.rest().action();
		String disturbed = sleeping || hibernating() ? disturbed() : null;
		if (disturbed != null && (mob.isHeld() || plan.rest().hurry())) {
			reason = disturbed;
			if (!fell()) {
				wokenByHit();
			}
			leave(plan.rest().hurry(), MobAnimation.DEFAULT_HURRY);
			return;
		}
		if (!mob.isHeld()) {
			return;
		}
		if (hibernating()) {
			if (mob.isInWater() || mob.phase() == MobAnimation.Phase.HOLD && !plan.winter().when().open(seasons.apply(mob.blockPosition()))) {
				reason = mob.isInWater() ? "water" : "its season to sleep is over";
				tired = mob.isInWater() ? tired : 0;
				mob.release();
			}
			return;
		}
		String noRest = noRestHere();
		// A meal under way ends early only for the stronger drive: its sleep time decides between bouts, not within one.
		boolean eats = feeding && hunger > feed.hungerAbove();
		boolean rest = noRest == null && plan.wantsRest(tired, now) && (!eats || tired >= hunger);
		boolean wet = mob.isInWater() && !wades();
		if (wet || (sleeping ? !plan.rest().lasts(tired, now) : rest)) {
			reason = wet ? "water" : sleeping ? "rest time ended" : "time to rest";
			mob.stopMove();
			mob.release();
			return;
		}
		if (mob.phase() != MobAnimation.Phase.HOLD) {
			if (sleeping && noRest != null) {
				reason = noRest;
				mob.release();
			}
			return;
		}
		if (actions != null && (sleeping || feeding) && (!actions.planted()
				|| feeding && serving != null && landBite(feed) && !LyingPlace.dryFacing(mob, mob.position(), mob.getYRot()))) {
			reason = "lost support";
			actions.finish(Outcome.LOST_SUPPORT);
			leave(true, MobAnimation.DEFAULT_HURRY);
			return;
		}
		if (feeding && (holdLeft % THINK == 0 || actions != null && holdLeft == 1)
				&& !(serving == null ? food(feed, mob.blockPosition()).eligible()
						: served(feed))) {
			if (actions != null) {
				actions.finish(Outcome.LOST_TARGET);
				serving = null;
			}
			reason = "left " + feed.source().name();
			mob.stopMove();
			mob.release();
			return;
		}
		if (holdLeft % THINK == 0 && plan.pastimes().stream()
				.anyMatch(p -> p.action() == current && p.untilPrey() > 0 && preyWithin(p.untilPrey()))) {
			reason = "prey nearby";
			mob.stopMove();
			mob.release();
			return;
		}
		if (feeding && serving == null && holdLeft == 2 * SECOND && feed.stepSpeed() > 0) {
			var target = mob.position().add(mob.heading());
			if ((actions == null || actions.advance(target))
					&& (reach.ground(feed) ? groundFood(feed, target) : food(feed, BlockPos.containing(target))).eligible()
					&& mob.mayMoveAt(feed.stepSpeed())
					&& StraightWay.safe(mob, target)) {
				mob.move(target, feed.stepSpeed());
			}
		}
		if (--holdLeft <= 0) {
			if (actions != null) {
				actions.finish(Outcome.COMPLETED);
			}
			if (feeding) {
				if (actions != null) {
					serving = null;
					seeking = false;
				}
				hunger = 0;
			} else if (sleeping) {
				tired = 0;
			}
			mob.stopMove();
			mob.release();
		}
	}

	private boolean hibernating() {
		return plan.winter() != null && current == plan.winter().action();
	}

	private boolean wintering(@Nullable Season season) {
		return plan.winter() != null && !recovering && plan.winter().when().open(season);
	}

	/**
	 * In its season it lies down at its place, or goes there; true while that is all it does. With none in reach it lives
	 * on as in any season. Up after a hit it first recovers, as for its rest.
	 */
	private boolean hibernate(@Nullable Season season) {
		GroundPlan.Hibernate winter = plan.winter();
		if (!wintering(season)) {
			return false;
		}
		if (climb != null && climb.inTree()) {
			return climb.down("its season to sleep, down its tree");
		}
		if (winter.at().passes(site.place(mob.level(), mob.blockPosition()))) {
			endStep();
			mob.getNavigation().stop();
			walkLeft = 0;
			placeTries = 0;
			restY = mob.getY();
			restTick = mob.tickCount;
			current = winter.action();
			reason = "asleep for the season";
			mob.start(current.clip());
			return true;
		}
		if (walking() || stepping && mob.isMoving()) {
			return true;
		}
		return toPlace(winter.at(), "its season to sleep");
	}

	// --- Threats ---------------------------------------------------------------------------------------------

	/** True while answering a threat, which then owns the mob. Decides on think ticks, acts each tick. */
	private boolean threats(Threats threats) {
		sinceSensed = Math.min(sinceSensed + 1, NEVER);
		fear = Math.max(0, fear - FEAR_FADE);
		if (warned) {
			stayed++;
		}
		// An attempt owns its target through the recovery. The result is consumed on the following turn.
		boolean finished = defence != null && defence.done();
		if (finished) {
			finishDefence();
		} else if (defence != null) {
			advanceDefence();
			return true;
		}
		boolean hurt = !playerAttempt() && trial(threats.defend()) && mob.getLastHurtByMob() != null
				&& !(mob.getLastHurtByMob() instanceof Player)
				&& mob.getLastHurtByMobTimestamp() > noticedHit;
		if (hurt) {
			noticedHit = mob.getLastHurtByMobTimestamp();
		}
		// One that runs already is awake to whatever comes.
		boolean startled = mob.startled() && (flee == null || !flee.fleeing());
		if (finished || hurt || !startled && (mob.takeRushed() || mob.thinks())) {
			think(threats);
			if (response != null && (actions == null || !mob.lowered())) {
				gesture(threats);
			}
		}
		if (response == null) {
			return false;
		}
		if (actions != null && mob.lowered() && !mob.isInWater()) {
			return true;
		}
		act(threats);
		if (DefenceTrace.ENABLED && threats.defend() != null && defence == null) {
			mob.traceDefence(threat);
			DefenceTrace.log(mob, threat, "routine", "legacy", walking() ? "path" : mob.isMoving() ? "direct" : "rest",
					mob.isMoving() ? threats.defend().speed() / 20.0 : 0,
					"intent=" + response + "|reason=" + reason + "|gait=" + gait() + "|bluff=" + bluffing);
		}
		return true;
	}

	/** Calls with a gesture over whatever answers the threat; not while it still gets up from its sleep. */
	private void gesture(Threats threats) {
		Clip action = mob.action();
		if (action != null && action.name().equals(plan.rest().action().clip())) {
			return;
		}
		GroundCalls.Call call = calls.gestureAt(distance, alarmCalled,
				() -> threats.flee() != null && !fleeingMembers(threats.flee()).isEmpty(), mob.isInWater(),
				mob.tickCount, caller(), random);
		if (call == null) {
			return;
		}
		gesturing = call;
		mob.gesture(call.clip());
		if (!mob.rig().clip(call.clip()).marks().containsKey(GroundCalls.SOUND)) {
			gestureSounds();
		}
	}

	private void gestureSounds() {
		GroundCalls.Call call = gesturing;
		gesturing = null;
		if (call != null) {
			send(call, false);
		}
	}

	private void think(Threats threats) {
		if (mob.flight() != null) {
			scatteredUntil = mob.tickCount + FIND_AGAIN;
		}
		HerdEscape.Seen shown = alarmed;
		alarmed = null;
		if (hunter != null) {
			hunter.noticeHit();
		}
		sense(threats.senses());
		if (flee != null && flee.hiding()) {
			// It stays its time, whatever goes on outside; what hits it there ends it (GroundRefuge).
			heard = null;
			return;
		}
		int sinceHurt = sinceHurt();
		HerdEscape.Decision escape = flee == null ? null : HerdEscape.decide(
				new HerdEscape.Rule(threats.flee().run(), threats.flee().groupState()), flee.flight(), distance,
				threat == null ? NEVER : sinceHurt, fleeingMembers(threats.flee()), flee.answered());
		if (flee != null && flee.fleeing()) {
			ThreatStart.Facts facts = facts(sinceHurt);
			Response now = raid != null ? Response.DEFEND
					: threat == null ? null : unlessBeaten(plan.respond(facts, sinceSensed, false, true));
			if (escape.start() == Start.RUNNING && now != Response.DEFEND && now != Response.GUARD) {
				if (threat != null && flee.flight() == Flight.DIRECT) {
					flee.sensed(threat);
					GroundPlan.Flee pressed = plan.flight(facts);
					if (pressed != null && pressed.run().speed() > flee.plan().speed()) {
						flight = pressed;
						flee.hasten(pressed.run());
					}
				}
				if (now == Response.FLEE) {
					// The flight it is on is its answer to a hit too, so that hit does not turn it later.
					answeredHit = mob.getLastHurtByMobTimestamp();
				}
				// It runs its distance or time; an alarm meanwhile tells it nothing new.
				heard = null;
				return;
			}
			// What it now senses itself comes before what its group showed it, and it turns where its plan has it stand.
			flee.stop();
			response = null;
		}
		if (response == Response.HIDE && sinceSensed < threats.hide().goneTicks()) {
			heard = null;
			return;
		}
		if (response == Response.DEFEND && chargesRound && threat == null && walking()) {
			// On its way round something it may lose sight of the threat: it goes on to where that was.
			heard = null;
			return;
		}
		if (warned && (threats.warn() == null || distance > threats.warn().within())) {
			warned = false;
			stayed = 0;
		}
		String signal = heard;
		boolean alarm = signal != null;
		heard = null;
		if (alarm) {
			sinceSensed = 0;
			alarmCalled |= signal.equals(ALARM);
		}
		if (response == null && (current == plan.rest().action() || hibernating()) && mob.action() != null) {
			if ((hibernating() || !(fear > plan.rest().wakeAbove())) && sinceHurt >= NEVER) {
				return;
			}
			reason = String.format(Locale.ROOT, "woken: fear %.2f above %s", fear, plan.rest().wakeAbove());
			if (sinceHurt < NEVER) {
				wokenByHit();
			}
			leave(plan.rest().hurry(), MobAnimation.DEFAULT_HURRY);
		}
		if (sinceHurt < NEVER || distressed()) {
			stoodUpTo = null;
		}
		ThreatStart.Facts facts = facts(sinceHurt);
		Response next = plan.respond(facts, sinceSensed, alarm, response != null);
		boolean usedTo = vigil.over(distance, alarm, sinceSensed, mob.tickCount, threats.watches());
		Path before = wayOff;
		boolean crowded = usedTo && next == Response.ALERT && crowded(threats);
		if (usedTo && next == Response.ALERT && !(threat instanceof Mob hunter && hunter.getTarget() == mob)
				&& (!crowded || goesOff())) {
			next = null;
		}
		if (escape != null && escape.start() == Start.FLEE) {
			joining = null;
		} else if (escape != null && escape.start() == Start.GROUP) {
			joining = escape.source();
		} else if (shown != null) {
			joining = shown;
		}
		if (plan.stands(facts) > ThreatStart.GROUP_STATE || next == Response.GUARD) {
			// A more specific reason to stand its ground than that its group runs (the owner on #385).
			joining = null;
		}
		if (joining != null) {
			next = Response.FLEE;
		}
		if (response == Response.DEFEND && next == Response.FLEE && threat != null && threat == turnedOn
				&& distance <= threats.defend().beyond()) {
			// Once turned it strikes before it runs again, unless the threat has backed off.
			next = Response.DEFEND;
			joining = null;
		}
		if (raid != null
				|| threat != null && threat == forOwner && distressed() && threats.defend() != null && facts.mayStand()) {
			next = Response.DEFEND;
			joining = null;
		}
		// Once the trial changed an approach, a fresh swing during this same alert can land later
		// than the original. Wait for the plan's ordinary quiet period, including for a second player.
		if (spentAlert) {
			if (threat == null && !alarm && (threats.alert() == null || sinceSensed >= threats.alert().goneTicks())) {
				spentAlert = false;
			} else if (next == Response.DEFEND && threat instanceof Player && missedAt < 0) {
				next = Response.ALERT;
			}
		}
		boolean stands = next == Response.DEFEND;
		next = unlessBeaten(next);
		boolean givesUp = stands && next == Response.FLEE;
		if (next != null && climb != null && climb.inTree()) {
			// Up there it only watches: it can neither run nor charge.
			next = Response.ALERT;
			joining = null;
		}
		if ((next == Response.FLEE || next == Response.GUARD) && !opened) {
			flight = joining != null || givesUp ? threats.flee() : plan.flight(facts);
		}
		if (next == null) {
			alarmAbout = -1;
			// One it is only used to is still the danger it has called about.
			if (threats.alert() == null || sinceSensed >= threats.alert().goneTicks()) {
				calls.calm();
				stoodUpTo = null;
			}
		}
		if (next != null) {
			wayOff = null;
		}
		// With a way off just found it ends what it does, though it is already back to its day.
		if (next == response && (next != null || wayOff == before)) {
			return;
		}
		var refuge = threats.flee() == null ? null : threats.flee().refuge();
		if (next == Response.FLEE && refuge != null && refuge.arrive() != null) {
			flee.quiet(calls.spend(refuge.arrive()));
		}
		if (response == null) {
			if (rut != null) {
				rut.stop();
			}
			if (current != null) {
				leave(true, next == Response.ALERT ? ALERT_HURRY : MobAnimation.DEFAULT_HURRY);
			}
			endStep();
			mob.getNavigation().stop();
			walkLeft = 0;
			following = false;
			caller = null;
			comeTo = null;
			if (scavenger != null) {
				scavenger.stop();
			}
			if (hunter != null) {
				hunter.stop("a threat");
			}
			if (fisher != null) {
				fisher.stop("a threat");
			}
			steps.forEach(own -> own.stop("a threat"));
			if (digger != null) {
				digger.stop("a threat");
			}
		}
		Clip action = mob.action();
		if (response == Response.WARN && action != null && action.name().equals(threats.warn().action().clip())) {
			mob.release();
		}
		if (response == Response.HIDE && action != null && action.name().equals(threats.hide().clip())) {
			mob.release();
		}
		opened = false;
		watching = false;
		warnsOnce = false;
		if (response == Response.DEFEND) {
			cancelPlayerStrike();
			endCharge();
			struck = false;
			bluffing = null;
		}
		if (response == Response.GUARD || stand.going()) {
			endCharge();
		}
		if (next != Response.ALERT && next != Response.WARN) {
			stand.end();
		}
		turnedOn = next == Response.DEFEND ? threat : null;
		if (next == Response.FLEE) {
			// It gave way, so its warning is over: that the threat stays is no reason to turn on it later.
			warned = false;
			stayed = 0;
		}
		if (next == Response.FLEE) {
			stoodUpTo = null;
		} else if (next == Response.DEFEND && sinceHurt >= NEVER && !distressed()) {
			stoodUpTo = threat;
		}
		boolean starting = response == null;
		response = next;
		trialAttempt = next == Response.DEFEND && trial(threats.defend()) && !mob.isInWater();
		if (next == null) {
			watched = 0;
			alarmCalled = false;
			reason = crowded ? "moves off from the " + EntityType.getKey(threat.getType()).getPath()
					: usedTo ? Vigil.USED_TO : threats.alert() == null ? "no threat it answers"
					: "no threat for " + threats.alert().goneTicks() / SECOND + " s";
			mob.earTarget(null);
			if (action != null && threats.alert() != null && action.name().equals(threats.alert().clip())) {
				mob.release();
			}
			nextChoice = 0;
			return;
		}
		mob.earTarget(threat);
		String what = threat == null ? "nothing" : EntityType.getKey(threat.getType()).getPath();
		reason = switch (next) {
			case ALERT -> threats.alert() == null ? "facing the " + what + (warned ? " after its warning" : " still")
					: distance <= threats.senses()
					? String.format(Locale.ROOT, "%s at %.1f, within %s", what, distance, threats.senses())
					: alarm ? heard(signal)
					: threat == null ? "watching, no threat in sight"
					: String.format(Locale.ROOT, "watching where the %s was", what);
			case WARN -> String.format(Locale.ROOT, "%s at %.1f, within %s", what, distance, threats.warn().within());
			case DEFEND -> raid != null ? what + " at a young one of its group" : sinceHurt < threats.defend().hurtTicks() ? "hit by " + what
					: distressed() ? "one of its group was hurt by " + what
					: !warned ? String.format(Locale.ROOT, "%s at %.1f, too near", what, distance)
					: String.format(Locale.ROOT, "%s stayed %d s after the warning", what, stayed / SECOND);
			case HIDE -> String.format(Locale.ROOT, "%s at %.1f, hides where it is", what, distance);
			case GUARD -> String.format(Locale.ROOT, "%s at %.1f, stays by its young", what, distance);
			case FLEE -> joining == null ? "getting away from " + what : joining == shown ? heard(signal) + RUNS_AT_ONCE : escape.reason();
		};
		// A flight its group started is not passed on (#381).
		if ((next == Response.FLEE || next == Response.GUARD) && joining == null && flight.sendsAlarm()
				|| starting && !alarm && threats.alert() != null && distance <= threats.senses()
				&& threats.alert().sendsAlarm()) {
			// The alert's once, when it first senses the threat itself: a passed-on alarm is not passed on again.
			double range = threats.senses();
			mob.level().getEntitiesOfClass(AnimatedMob.class, mob.getBoundingBox().inflate(range), o -> o != mob)
					.forEach(o -> o.hear(ALARM, mob));
		}
	}

	/**
	 * A hunter beaten in its hunt ({@link HuntDriver#beaten}) runs, or keeps out of a fight farther off, where its plan has
	 * it defend itself; not for its young or its owner, nor cornered, nor with no flight in its plan.
	 */
	private @Nullable Response unlessBeaten(@Nullable Response next) {
		if (next != Response.DEFEND || flee == null || threat == null || raid != null || threat == forOwner
				|| mob.withYoung() || hunter == null || !hunter.beaten()) {
			return next;
		}
		if (flee.runs()) {
			return Response.FLEE;
		}
		GroundFlee.Plan run = plan.threats().flee().run();
		if (!run.starts(distance, sinceHurt())) {
			return null;
		}
		return flee.hasWay(run, threat.position()) ? Response.FLEE : distance <= PRESSED ? next : null;
	}

	/** What its plan's threat responses decide by, of the threat it sensed last. */
	private ThreatStart.Facts facts(int sinceHurt) {
		LivingEntity from = threat;
		if (from == null) {
			return new ThreatStart.Facts(distance, sinceHurt, warned, stayed).withMayStand(mayStand(mob, plan.young()));
		}
		double afraid = from == stoodUpTo ? 0 : fear;
		return facts(mob, from, distance, sinceHurt, warned, stayed, afraid, nearestMember(), watching, distressed(),
				this::nearPlace).withMayStand(mayStand(mob, plan.young()));
	}

	/** Whether it may warn and defend: a grown one always, a young one as its plan says; the swimmers' too. */
	static boolean mayStand(AnimatedMob mob, GroundPlan.@Nullable Young young) {
		if (young == null || !mob.isYoung()) {
			return true;
		}
		return switch (young.stand()) {
			case AS_GROWN -> true;
			case NEVER -> false;
			case WITH_GROUP -> !mob.level().getEntitiesOfClass(AnimatedMob.class,
					mob.getBoundingBox().inflate(GROUP_SEARCH), other -> other.getType() == mob.getType()
							&& other.isAlive() && !other.isYoung() && mob.hasLineOfSight(other)).isEmpty();
		};
	}

	/** Where a search for a place near it found none, how far it looked and until when that holds. */
	private record Miss(BlockPos at, double blocks, int until) {}

	/** {@link GroundRefuge#near}; after a miss it does not look again for a while unless it has moved on. */
	private boolean nearPlace(String place, double blocks) {
		Miss miss = nearMisses.get(place);
		if (miss != null && mob.tickCount < miss.until() && miss.blocks() == blocks
				&& miss.at().closerThan(mob.blockPosition(), MOVED_ON)) {
			return false;
		}
		boolean near = GroundRefuge.near(mob, site, place, blocks);
		if (!near) {
			nearMisses.put(place, new Miss(mob.blockPosition(), blocks, mob.tickCount + site.searchPause()));
		}
		return near;
	}

	/** Blocks to the nearest of its group, infinite with none. */
	private double nearestMember() {
		return members(GROUP_SEARCH).stream().mapToDouble(mob::distanceTo).min().orElse(Double.POSITIVE_INFINITY);
	}

	/** The same of any animal and its threat; the swimmers' too. */
	static ThreatStart.Facts facts(AnimatedMob mob, LivingEntity from, double distance, int sinceHurt, boolean warned,
			int stayed, double fear, double member, boolean alerted, boolean distress,
			GroundPastimes.NearPlace near) {
		return new ThreatStart.Facts(distance, sinceHurt, warned, stayed, fear, mass(from), aerial(from), mob.withYoung(),
				member, alerted, GroundRefuge.deep(mob), distress, near, ownMass(mob, 0));
	}

	/** Whether a threat is in the air ({@code threat_aerial}). */
	static boolean aerial(LivingEntity from) {
		return from.isFallFlying() || !from.onGround() && (from.isNoGravity()
				|| from instanceof Mob other && other.getNavigation() instanceof FlyingPathNavigation);
	}

	/** Kilograms: its plan's where it says so, else estimated from its box; the fliers' too. */
	static double mass(LivingEntity of) {
		if (of instanceof AnimatedMob animal && animal.kilograms() != null) {
			return animal.kilograms();
		}
		return DENSITY * of.getBbWidth() * of.getBbWidth() * of.getBbHeight();
	}

	/** Its own kilograms in the form it has, or its plan's where it does not say. */
	static double ownMass(AnimatedMob mob, double plan) {
		Double own = mob.kilograms();
		return own == null ? plan : own;
	}

	/** One bounded pass: the nearest threat in sight within range, or the mob that hit it. */
	private void sense(double range) {
		boolean down = headDown() || turns.down();
		// Without an alert's memory, what it is answering stays in mind while in sight, whatever that does now. Not a player,
		// who is a threat until trusted or offering food, nor its own kind, which counts only by a hit not answered yet.
		LivingEntity held = response != null && response != Response.FLEE && plan.threats() != null
				&& plan.threats().alert() == null && threat != null && !(threat instanceof Player)
				&& threat.getType() != mob.getType() ? threat : null;
		LivingEntity nearest = null;
		double best = range;
		List<LivingEntity> around = mob.level().getEntitiesOfClass(LivingEntity.class, mob.getBoundingBox().inflate(range));
		boolean flees = flee != null && flee.fleeing(), climbs = climb != null && (climb.busy() || climb.inTree());
		List<LivingEntity> all = new ArrayList<>();
		for (LivingEntity other : around) {
			boolean keeps = other == held && other.isAlive();
			if (!keeps && !stalks(other, mob) && !isThreat(other) && !wary(other, mob, range, down)) {
				continue;
			}
			double d = mob.distanceTo(other);
			// In flight and up a tree all of them count, else only the nearest.
			if (d <= Math.min(seenFrom(other, mob, range, down), flees || climbs ? range : best) && seesThreat(other)) {
				all.add(other);
				if (d <= best) {
					nearest = other;
					best = d;
				}
			}
		}
		if (flees) {
			flee.others(all);
		}
		if (climbs) {
			climb.sees(all);
		}
		raid = raid(around, range, down);
		LivingEntity attacker = mob.getLastHurtByMob();
		if (raid != null) {
			nearest = raid.by();
			fear = 1;
		} else if (sinceHurt() < NEVER && attacker != null && attacker.isAlive()) {
			nearest = attacker;
			fear = 1;
		} else if (distressed()) {
			nearest = foe;
			fear = 1;
		}
		// A wound or a signal can wake an animal without revealing a hidden attacker's location.
		if (needsSight() && nearest != null && !all.contains(nearest) && !seesThreat(nearest)) {
			if (nearest instanceof Player && plan.threats() != null && plan.threats().defend() != null) {
				spendAlert();
			}
			nearest = null;
		}
		if (needsSight() && nearest == null) {
			mob.earTarget(null);
		}
		if (actions != null && (flee != null || climb != null)) {
			for (LivingEntity other : all) {
				if (other != nearest) {
					remember(other);
				}
			}
			if (nearest != null) {
				remember(nearest);
			}
		}
		checkedThreats = true;
		threat = nearest;
		distance = nearest == null ? Double.POSITIVE_INFINITY : countsAt(nearest, mob);
		if (nearest != null) {
			sinceSensed = 0;
			fear = Math.max(fear, 1 - distance / range);
		}
	}

	/** A hunter at a young one: where that was when last seen after it or biting it, and when. */
	private record Raid(LivingEntity by, Vec3 at, int seen) {}

	/**
	 * The hunter to drive off the young it {@link #minds}: the nearest it sees come for one, else the last such for a
	 * while longer, also at its meal, as long as that one stays by.
	 */
	private @Nullable Raid raid(List<LivingEntity> around, double range, boolean down) {
		if (!drivesOff()) {
			return null;
		}
		AnimatedMob by = around.stream().filter(AnimatedMob.class::isInstance).map(AnimatedMob.class::cast)
				.filter(o -> o != mob && o.isAlive() && o.getTarget() instanceof AnimatedMob young && young.isAlive()
						&& minds(young) && !aerial(o) && mob.distanceTo(o) <= seenFrom(o, young, range, down)
						&& seesThreat(o))
				.min(Comparator.comparingDouble(mob::distanceTo)).orElse(null);
		if (by != null) {
			return new Raid(by, by.getTarget().position(), mob.tickCount);
		}
		return raid != null && (!needsSight() || seesThreat(raid.by()))
				&& raid.by().isAlive() && mob.tickCount - raid.seen() < RAID_KEPT
				&& raid.by().position().closerThan(raid.at(), BY_YOUNG) && mob.distanceTo(raid.by()) <= range ? raid : null;
	}

	/** A young one was hurt: what did it is one to drive off, unless its plan has it hunt that itself. */
	private void bitten(AnimatedMob young) {
		LivingEntity by = attacker(young);
		if (drivesOff() && minds(young) && by != null && !aerial(by) && (hunts(by, young) || isThreat(by))
				&& (hunter == null || !hunter.hunts(by))) {
			raid = new Raid(by, young.position(), mob.tickCount);
		}
	}

	private boolean drivesOff() {
		return plan.threats() != null && plan.threats().defend() != null && !mob.isYoung() && mob.tickCount >= noRaidUntil;
	}

	/** Whether it stands up for this one: its own young, and near it any of its kind if it defends as a group. */
	private boolean minds(AnimatedMob young) {
		if (!young.isYoung() || young.getType() != mob.getType()) {
			return false;
		}
		if (mob.isParentOf(young)) {
			return true;
		}
		HuntRoutine.Profile own = profiles.apply(mob);
		return own != null && own.defences().contains("group") && mob.distanceTo(young) <= BY_YOUNG;
	}

	/** Whether that one is its own young and it can defend: then it does not run because that one does. */
	private boolean standsFor(Entity other) {
		return other instanceof AnimatedMob young && drivesOff() && mob.isParentOf(young);
	}

	/** Whether the other is a hunter that stalks and could take this animal: a threat it sees only from near. */
	static boolean stalks(LivingEntity other, AnimatedMob mob) {
		return other != mob && other.isAlive() && other instanceof AnimatedMob hunter && hunter.stalks(mob);
	}

	/** Blocks within which an animal that senses threats at {@code range} sees this one: one that stalks it only from near. */
	static double seenFrom(LivingEntity other, AnimatedMob mob, double range, boolean headDown) {
		if (!stalks(other, mob)) {
			return range;
		}
		return other instanceof AnimatedMob hunter && hunter.unseenBy(mob) ? 0 : HuntRoutine.stalkSeen(range, headDown);
	}

	/**
	 * Whether the other is a hunter with no hunt on, near enough to be wary of: as one that stalks, at a third of the
	 * distance of a threat and not with its head down (the owner on #385). shortcut: ground hunters only, as one that lurks in the water is not to be noticed.
	 */
	static boolean wary(LivingEntity other, AnimatedMob mob, double range, boolean headDown) {
		return other != mob && other.isAlive() && other instanceof AnimatedMob hunter
				&& mob.distanceTo(other) <= HuntRoutine.stalkSeen(range, headDown) && hunter.mayHunt(mob);
	}

	/** Keeping the lookout for its group. */
	private boolean onWatch() {
		return current != null && plan.pastimes().stream().anyMatch(p -> p.watch() && p.action() == current);
	}

	private boolean seeksOnFoot() {
		return seeking && walking() && response == null;
	}

	/** Eating, asleep or its nose to the ground for food: it sees no hunter that stalks. */
	private boolean headDown() {
		return seeksOnFoot() || feeding() || current != null && current == plan.rest().action() || hibernating();
	}

	/**
	 * Whether the other is a hunter that charges and could take this animal: a threat like any other while it does,
	 * whichever prey it runs at.
	 */
	static boolean charges(LivingEntity other, AnimatedMob mob) {
		return other instanceof AnimatedMob hunter && hunter.charges(mob);
	}

	/** Blocks at which a threat counts for the plan's distances: nearer than it is for one that stoops at it. */
	static double countsAt(LivingEntity threat, AnimatedMob mob) {
		return mob.distanceTo(threat) * (charges(threat, mob) && aerial(threat) ? STOOPS : 1);
	}

	/** A hunter that could take this animal counts by what it does ({@link #stalks}, {@link #wary}), not by the tag. */
	private boolean isThreat(LivingEntity other) {
		return other != mob && other.isAlive() && (charges(other, mob) || (other instanceof Player player
				? !player.isCreative() && !player.isSpectator() && !tempts(player)
						&& !(owned != null && owned.trusts(player) && !(distressed() && player == foe))
				: fears(mob, other) && !hunts(other, mob)));
	}

	/** Whether the other is a hunter that could take this animal, so that its kind in the tag says nothing. */
	static boolean hunts(LivingEntity other, AnimatedMob mob) {
		return other instanceof AnimatedMob hunter && hunter.preysOn(mob);
	}

	/**
	 * Whether the other's kind is in the tag. Its own never counts by being near or heavy, only by a hit, nor does one it
	 * meets at a kill ({@link FoodSignal#between}), nor a hunter that cannot get at it ({@link AnimatedMob#mayGetAt}).
	 */
	static boolean fears(AnimatedMob mob, LivingEntity other) {
		return other.getType() != mob.getType() && other.typeHolder().is(THREATS)
				&& !(other instanceof AnimatedMob animal && (FoodSignal.between(mob, animal) || !animal.mayGetAt(mob)));
	}

	/** What hit it, if it may not rest while that one is near: a member of its own kind goes on living beside it. */
	static @Nullable LivingEntity keepsUp(AnimatedMob mob) {
		LivingEntity by = mob.getLastHurtByMob();
		return by == null || by.getType() == mob.getType() ? null : by;
	}

	/** A hit got it up from its rest: it may not rest again until it has recovered, if its plan says how. */
	private void wokenByHit() {
		if (plan.recovery() != null) {
			recovering = true;
			attacker = keepsUp(mob);
			sinceThreat = 0;
		}
	}

	/**
	 * Counts the time since it last sensed a threat within its recovery's distance, in sight: its attacker, unless of its
	 * own kind, or anything it takes for a threat. Once that is its plan's {@code threat_gone}, it may rest again.
	 */
	private void recover(GroundPlan.Recovery recovery) {
		sinceThreat = Math.min(sinceThreat + 1, NEVER);
		if (mob.thinks()) {
			double range = recovery.within();
			LivingEntity hitter = attacker;
			if (hitter != null && hitter.isAlive() && mob.distanceTo(hitter) <= range && mob.hasLineOfSight(hitter)
					|| !mob.level().getEntitiesOfClass(LivingEntity.class, mob.getBoundingBox().inflate(range),
							o -> isThreat(o) && mob.distanceTo(o) <= range && mob.hasLineOfSight(o)).isEmpty()) {
				sinceThreat = 0;
			}
		}
		if (recovery.over(sinceThreat)) {
			recovering = false;
			attacker = null;
		}
	}

	/** A hurt member's attacker counts as long as one's own (the game forgets that after 5 s). */
	private boolean distressed() {
		return foe != null && foe.isAlive() && mob.tickCount - foeAt < 5 * SECOND;
	}

	/** Ticks since a hit no strike has answered yet; NEVER without one, and for one by prey its hunter holds. */
	private int sinceHurt() {
		if (hunter != null && hunter.holds(mob.getLastHurtByMob())) {
			return NEVER;
		}
		int at = mob.getLastHurtByMobTimestamp();
		return mob.getLastHurtByMob() == null || at <= answeredHit ? NEVER : mob.tickCount - at;
	}

	/** Drops what it does on the ground, for a flight. */
	private void makeWay() {
		leave(true, MobAnimation.DEFAULT_HURRY);
		endStep();
		if (flee != null) {
			flee.stop();
		}
		if (hunter != null) {
			hunter.stop("a flight");
		}
		if (fisher != null) {
			fisher.stop("a flight");
		}
		if (digger != null) {
			digger.stop("a flight");
		}
		steps.forEach(own -> own.stop("a flight"));
		joining = null;
		opened = false;
		watching = false;
		going = null;
		calling = null;
		caller = null;
		following = false;
		nextChoice = 0;
	}

	/** Leaves the routine's walk and action: hurried within {@code budget} seconds, or released if it is held. */
	private void leave(boolean hurry, float budget) {
		mob.getNavigation().stop();
		mob.stopMove();
		walkLeft = 0;
		current = null;
		if (scavenger != null) {
			scavenger.stop();
		}
		if (mob.action() != null) {
			if (hurry || !mob.isHeld()) {
				mob.hurry(budget);
			} else {
				mob.release();
			}
		}
	}

	private void act(Threats threats) {
		// All sensing passes, including between-think facing, use the same visibility rule.
		if (needsSight() && threat != null && !seesThreat(threat)) {
			if (threat instanceof Player && threats.defend() != null && sinceHurt() < NEVER) {
				spendAlert();
			}
			threat = null;
			distance = Double.POSITIVE_INFINITY;
			mob.earTarget(null);
		}
		LivingEntity target = threat;
		Clip action = mob.action();
		switch (response) {
			case ALERT -> {
				watching = true;
				if (target == null && threats.alert() != null && threats.alert().gather() > 0) {
					target = alarmedBy();
					if (needsSight() && target != null && !seesThreat(target)) {
						target = null;
					}
				}
				if (gathers(threats.alert(), target, action)) {
					break;
				}
				// In water its way ashore steers its body, so there it waits for no turn.
				boolean faces = target == null || faceInHerd(target) || mob.isInWater();
				watched++;
				String clip = threats.alert() == null ? null : threats.alert().clip();
				if (target != null && !mob.isInWater() && action != null && action.name().equals(clip)
						&& action.with().isEmpty()
						&& (footed() ? !faces : Math.abs(turnTo(lookedAt(target))) > mob.getMaxHeadYRot())) {
					mob.release();	// gone round further than its head turns: out of the pose that holds its body, and round
					break;
				}
				if (faces && action == null && !mob.hasWaiting()) {
					GroundCalls.Call call = calls.atAlert(distance, alarmCalled, mob.isInWater(), watched, mob.tickCount,
							caller(), random);
					if (call != null) {
						reason = "calls at the threat";
						answering = false;
						play(call);
						break;
					}
				}
				if (faces && clip != null && action == null && !mob.hasWaiting()) {
					mob.start(clip);
				}
			}
			case WARN -> {
				if (gathers(threats.alert(), target, action)) {
					break;
				}
				var warn = threats.warn().action();
				if (action != null && action.name().equals(warn.clip())) {
					if (mob.phase() == MobAnimation.Phase.HOLD && --warnLeft <= 0) {
						mob.release();
						warned = true;
						stayed = 0;
					}
				} else if (warnsOnce && action == null && !mob.hasWaiting()) {
					warnsOnce = false;
					warned = true;
					stayed = 0;
				} else if (target != null && face(target) && !mob.hasWaiting()
						&& (action == null || !action.with().isEmpty())) {
					warnLeft = warn.hold().sample(random);
					warnsOnce = !mob.rig().clip(warn.clip()).hasLoop();
					if (warnsOnce) {
						mob.play(warn.clip());
					} else {
						mob.start(warn.clip());
					}
					if (target instanceof AnimatedMob warnedOne && distance <= WARNING_RANGE) {
						warnedOne.hear(WARNING, mob);
					}
				}
			}
			case DEFEND -> {
				GroundPlan.Defend plan = threats.defend();
				if (playerAttempt() || actions != null && !trialAttempt && !mob.isInWater()) {
					if (mob.defenceGuard == null && turnedOn != null) {
						mob.defenceGuard = new DefenceGuard(mob, turnedOn, plan);
					}
					var veto = mob.defenceGuard == null ? GroundDefence.Outcome.LOST : mob.defenceGuard.check(target);
					if (veto != null) {
						abortApproach(veto);
						return;
					}
				}
				if (trialAttempt && !playerAttempt()) {
					if (target == null || target instanceof Player || mob.isInWater()) {
						finishDefence();
						return;
					}
					double shortOf = reach(plan, target) + STOP_SHORT;
					bluffing = bluffs(plan, target, shortOf);
					defence = new GroundDefence(mob, target, plan, plan.front().forms().get(mob.form()), bluffing, shortOf);
					advanceDefence();
				} else if (defend(plan, target, action)) {
					think(threats);
				} else if (playerAttempt()) {
					if (mob.isMoving() || walking()) {
						mob.stride(mob.rig().clip(plan.front().gait()));
					}
					if (playerStrike != null) {
						playerStrike.sample();
					}
				}
			}
			case GUARD -> guard(threats.flee().run().speed(), target, action);
			case HIDE -> {
				if (action == null && !mob.hasWaiting()) {
					mob.start(threats.hide().clip());
				} else if (action != null && !action.name().equals(threats.hide().clip())) {
					mob.hurry(MobAnimation.DEFAULT_HURRY);
				}
			}
			case FLEE -> {
				boolean ran = flee.fleeing();
				if (!flee(flee, target, action)) {
					response = Response.ALERT;
					if (ran && climb != null) {
						climb.fled();
					}
					think(threats);
					if (ran && (response == Response.ALERT || response == null)) {
						reason = flee.reason();
					}
				}
			}
		}
	}

	/** Out of any action first (a lying animal gets up before it runs), then the flight; false once it is over. */
	private boolean flee(GroundFlee flee, @Nullable LivingEntity target, @Nullable Clip action) {
		if (flee.fleeing()) {
			return flee.tick();
		}
		if (action != null) {
			if (!opened) {
				mob.hurry(MobAnimation.DEFAULT_HURRY);
			}
			return true;
		}
		if (flight.first() != null && joining == null && !opened) {
			opened = true;
			mob.play(flight.first());
			return true;
		}
		opened = false;
		if (joining != null) {
			flee.join(joining, reason, flight.run());
			joining = null;
			return true;
		}
		// Also when it finds nothing left to run from, such as a dead attacker: else it would ask again each tick.
		answeredHit = mob.getLastHurtByMobTimestamp();
		return flee.consider(target, flight.run());
	}

	private boolean trial(GroundPlan.@Nullable Defend plan) {
		return DefenceTrace.MODE == DefenceTrace.Mode.TRIAL && plan != null && plan.front() != null
				&& plan.front().forms().containsKey(mob.form());
	}

	private void remember(LivingEntity other) {
		Vec3 at = other.position();
		boolean climbing = climb != null && actions.corridor(at, at, 1)
				&& (other.onClimbable() || TreeClimb.up(other));
		actions.observations.saw(other, mob.level().getGameTime(), climbing);
	}

	private boolean needsSight() {
		return actions != null || plan.threats() != null && trial(plan.threats().defend());
	}

	private boolean seesThreat(LivingEntity other) {
		if (!needsSight()) {
			return mob.hasLineOfSight(other);
		}
		// Both trials replace the host's line-of-sight method with a loaded-chunk ray.
		if (other instanceof Player player && (player.isCreative() || player.isSpectator() || !mob.mayDefendAgainst(player))) {
			return false;
		}
		return DefenceWay.sees(mob, other);
	}

	private boolean bluffs(GroundPlan.Defend plan, LivingEntity target, double shortOf) {
		return raid == null && plan.bluff() > 0 && mob.distanceTo(target) > shortOf && random.nextDouble() < plan.bluff();
	}

	private boolean playerAttempt() {
		return trialAttempt && turnedOn instanceof Player;
	}

	private void losePlayer() {
		lostPlayer = true;
		if (playerStrike != null) {
			playerStrike.cancel();
		}
	}

	private void cancelPlayerStrike() {
		mob.defenceGuard = null;
		if (playerStrike != null) {
			playerStrike.cancel();
			playerStrike = null;
		}
		lostPlayer = false;
		missedAt = -1;
	}

	private void advanceDefence() {
		defence.tick();
		if (defence.outcome() != null) {
			if (actions != null) {
				actions.defence(defence.outcome());
			}
			reason = switch (defence.outcome()) {
				case BLUFF -> "bluffed: stopped short";
				case IMPACT -> "strike landed";
				case MISS -> "missed its strike";
				case REFUSED -> "contact without damage";
				case BLOCKED, COVER -> "stopped: way blocked";
				case UNSAFE -> "stopped: no safe way to the threat";
				case TURN -> "could not line up";
				case LOST -> "lost its target";
				case INTERRUPTED -> "strike interrupted";
			};
		}
	}

	private void spendAlert() {
		spentAlert = true;
		sinceSensed = 0;
	}

	private void abortApproach(GroundDefence.Outcome cause) {
		if (turnedOn instanceof Player) {
			spendAlert();
		}
		cancelPlayerStrike();
		endCharge();
		mob.getMoveControl().setWait();
		mob.earTarget(null);
		if (actions != null) {
			actions.defence(cause);
		}
		struck = false;
		finishDefence();
		reason = switch (cause) {
			case TURN -> "cannot turn into a strike";
			case LOST -> "lost sight of the threat";
			default -> "stopped short of an obstacle";
		};
		if (DefenceTrace.ENABLED) {
			DefenceTrace.log(mob, turnedOn, "veto", "legacy", "rest", 0, "intent=DEFEND|outcome=" + cause);
		}
	}

	private void finishDefence() {
		if (raid != null && (defence == null || defence.outcome() != GroundDefence.Outcome.IMPACT)) {
			raid = null;
			noRaidUntil = mob.tickCount + 5 * SECOND;
		}
		defence = null;
		trialAttempt = false;
		bluffing = null;
		warned = false;
		stayed = 0;
		answeredHit = mob.getLastHurtByMobTimestamp();
		noticedHit = answeredHit;
		foe = null;
		response = Response.ALERT;
	}

	/**
	 * Out of any other action, run at the threat, then one strike; a new warning before the next. One that strikes on
	 * the run starts it early, so that its hit falls as it arrives, and runs on until then. True once the strike is
	 * over, so the next response is chosen at once (no alert in between).
	 */
	private boolean defend(GroundPlan.Defend defend, @Nullable LivingEntity target, @Nullable Clip action) {
		if (DefenceTrace.MODE == DefenceTrace.Mode.OBSERVE && target != null) {
			DefenceTrace.observe(mob, target, defend);
		}
		// The original response owns player movement, timing and recovery. A changed target cannot inherit it.
		if (playerAttempt() && !lostPlayer && (target != turnedOn || !turnedOn.isAlive()
				|| !mob.mayDefendAgainst((Player) turnedOn))) {
			losePlayer();
		}
		// Keep the ordinary movement through a missed attempt, without playing a backwards strike.
		Clip missed = missedAt < 0 ? null : mob.rig().clip(defend.strike());
		int elapsed = mob.tickCount - missedAt;
		if (action != null && action.name().equals(defend.strike())
				|| missed != null && elapsed < Mth.ceil(missed.length() * AnimatedMob.TICKS_PER_SECOND)) {
			// Stopped by its hit, it does not run on.
			if (defend.running() && mob.isMoving()) {
				if (target == null || mob.distanceTo(target) <= mob.reach(target)
						|| missed != null && elapsed >= Mth.ceil(missed.mark("hit") * AnimatedMob.TICKS_PER_SECOND)) {
					mob.stopMove();
				} else if (mob.thinks()) {
					if (safeCharge(target.position())) {
						mob.move(target.position(), defend.speed());
					} else {
						mob.stopMove();
					}
				}
			}
			return false;
		}
		if (struck) {
			cancelPlayerStrike();
			trialAttempt = false;
			struck = false;
			bluffing = null;
			warned = false;
			stayed = 0;
			answeredHit = mob.getLastHurtByMobTimestamp();
			foe = null;
			response = Response.ALERT;
			return true;
		}
		if (action != null) {
			mob.hurry(MobAnimation.DEFAULT_HURRY);
			return false;
		}
		if (target == null) {
			return false;
		}
		double reach = reach(defend, target);
		double shortOf = reach + STOP_SHORT;
		double strikeAt = strikeAt(mob, defend, reach);
		if (bluffing == null) {
			// With no room to stop short, it strikes.
			bluffing = bluffs(defend, target, shortOf);
		}
		if (bluffing && mob.distanceTo(target) <= shortOf) {
			endCharge();
			reason = "bluffed: stopped short";
			if (actions != null) {
				actions.result(Intent.DEFEND, Outcome.BLUFF);
			}
			struck = true;
		} else if (!bluffing && (mob.distanceTo(target) <= strikeAt || defend.behind() && inReach(defend, target))) {
			endCharge();
			var refused = mob.defenceGuard == null ? null : mob.defenceGuard.ready();
			if (refused != null) {
				// Consume this opportunity on the original timeline. Never wait to land or realign for a later hit.
				missedAt = mob.tickCount;
				if (turnedOn instanceof Player) {
					spendAlert();
				}
				if (actions != null) {
					actions.defence(refused);
				}
				struck = true;
				reason = refused == GroundDefence.Outcome.TURN ? "could not line up" : "no safe footing for a strike";
				if (DefenceTrace.ENABLED) {
					DefenceTrace.log(mob, target, "veto", "legacy", "strike", 0, "intent=DEFEND|outcome=" + refused);
				}
				return false;
			}
			if (defend.behind() && !turnTail(target)) {
				return false;
			}
			if (defend.running() && mob.distanceTo(target) > reach
					&& safeCharge(target.position())) {
				mob.move(target.position(), defend.speed());
			} else if (!defend.behind()) {
				face(target);
			}
			if (lostPlayer) {
				missedAt = mob.tickCount;
				reason = "lost its target";
			} else {
				mob.play(defend.strike());
				if (playerAttempt()) {
					playerStrike = new PlayerStrike(mob, (Player) target, defend);
				}
			}
			struck = true;
		} else if ((!mob.isMoving() && !walking() || mob.thinks()) && !charge(target.position(), defend.speed())) {
			endCharge();
			reason = "stopped: no safe way to the threat";
			if (raid != null) {
				raid = null;
				noRaidUntil = mob.tickCount + 5 * SECOND;
			}
			struck = true;
		}
		return false;
	}

	/** Whom the last alarm it heard is about, though it may not see that one itself. */
	private @Nullable LivingEntity alarmedBy() {
		return mob.level().getEntity(alarmAbout) instanceof LivingEntity about && about.isAlive() ? about : null;
	}

	/** On its way to its place in its herd's ring, out of any other action; false once it stands there or has none. */
	private boolean gathers(GroundPlan.@Nullable Alert alert, @Nullable LivingEntity target, @Nullable Clip action) {
		if (alert == null || alert.gather() == 0 || target == null || mob.isInWater()) {
			return false;
		}
		boolean went = stand.going();
		Vec3 place = stand.way(target);
		if (place == null) {
			if (went) {
				endCharge();
			}
			return false;
		}
		if (action != null) {
			mob.hurry(MobAnimation.DEFAULT_HURRY);
		} else if ((!mob.isMoving() && !walking() || mob.thinks()) && !charge(place, alert.gather() * stand.share())) {
			endCharge();
			stand.noWay();
		}
		return true;
	}

	/** Faces the threat, or outward where it stands at the far side of its herd's ring; true once it does. */
	private boolean faceInHerd(LivingEntity target) {
		if (stand.back() == null) {
			return face(target);
		}
		Vec3 out = lookedAt(target);
		mob.getLookControl().setLookAt(out);
		return turnBody(turnTo(out));
	}

	/** What it faces: the threat, or past its herd's front a point outward. */
	private Vec3 lookedAt(LivingEntity target) {
		HerdRing back = stand.back();
		return back == null ? target.position() : mob.getEyePosition().add(back.outX(), 0, back.outZ());
	}

	/**
	 * Out of any other action, it takes its place between the threat and the one of its young nearest to that, and faces
	 * the threat there. While they run it falls back with them at their pace, and otherwise it hurries.
	 */
	private void guard(float run, @Nullable LivingEntity target, @Nullable Clip action) {
		if (action != null) {
			mob.hurry(MobAnimation.DEFAULT_HURRY);
			return;
		}
		AnimatedMob young = target == null ? null
				: mob.young().stream().min(Comparator.comparingDouble(target::distanceTo)).orElse(null);
		if (young == null) {
			return;	// lost from sight or gone; the next decision deals with it
		}
		Vec3 between = target.position().subtract(young.position());
		Vec3 place = young.position().add(between.normalize().scale(Math.min(GUARD_BEFORE, between.length() / 2)));
		double off = mob.position().distanceTo(place);
		boolean going = mob.isMoving() || walking();
		if (off <= (going ? GUARD_NEAR : GUARD_BEFORE)) {
			endCharge();
			face(target);
		} else if (!going || mob.thinks()) {
			double pace = young.getKnownSpeed().horizontalDistance() * AnimatedMob.TICKS_PER_SECOND;
			guardSpeed = pace < plan.wander().speed() || off > 2 * GUARD_BEFORE ? run : (float) Math.min(pace, run);
			charge(place, guardSpeed);
		}
	}

	/**
	 * To there: straight, and once something has stopped it or the ground ahead is unsafe, by a path round that where
	 * there is one. A path ends a block short, so from there it goes straight again. False where only the unsafe way is
	 * left.
	 */
	private boolean charge(Vec3 target, float speed) {
		if (!simulatedCharge(target)) {
			return false;
		}
		boolean safe = StraightWay.safe(mob, target);
		chargesRound |= mob.horizontalCollision || !safe;
		Path path = chargesRound ? mob.getNavigation().createPath(target.x, target.y, target.z, 1) : null;
		if (path != null && path.canReach() && path.getNodeCount() > 1) {
			mob.stopMove();
			mob.getNavigation().moveTo(path, mob.speedModifier(speed));
			return true;
		}
		if (safe) {
			mob.getNavigation().stop();
			mob.move(target, speed);
		}
		return safe;
	}

	private boolean safeCharge(Vec3 target) {
		return simulatedCharge(target) && StraightWay.safe(mob, target);
	}

	private boolean simulatedCharge(Vec3 target) {
		if (!playerAttempt()) {
			return true;
		}
		double limit = plan.threats().defend().beyond() + 2;
		return mob.position().distanceToSqr(target) <= limit * limit
				&& DefenceWay.simulated((ServerLevel) mob.level(), mob.position(), target, mob.getBbWidth() / 2 + 1);
	}

	private void endCharge() {
		chargesRound = false;
		mob.stopMove();
		mob.getNavigation().stop();
	}

	/** Centre to centre, where this strike meets the other's side. */
	private double reach(GroundPlan.Defend defend, Entity target) {
		return defend.behind() ? mob.reachBehind(target) : mob.reach(target);
	}

	static double strikeAt(AnimatedMob mob, GroundPlan.Defend defend, double reach) {
		return reach + (defend.running() ? defend.speed() * mob.rig().clip(defend.strike()).marks().get("hit") : 0);
	}

	/** Whether this strike lands on the target where the two are now; one behind it only on what is behind its middle. */
	private boolean inReach(GroundPlan.Defend defend, Entity target) {
		return mob.distanceTo(target) <= reach(defend, target) + HIT_ROOM
				&& (!defend.behind() || Math.abs(turnTo(target)) > 90);
	}

	/** Turns the body towards the target, unless a lying action holds it; true once facing it. */
	private boolean face(Entity target) {
		return turn(target, turnTo(target));
	}

	/** Turns its hindquarters towards the target likewise, looking back at it; true once they are. */
	private boolean turnTail(Entity target) {
		return turn(target, Mth.wrapDegrees(turnTo(target) + 180));
	}

	/** Turns the body by up to {@link #TURN} of these degrees, its eyes on the target; true once little is left. */
	private boolean turn(Entity target, float off) {
		mob.getLookControl().setLookAt(target);
		return turnBody(off);
	}

	private boolean turnBody(float off) {
		if (footed()) {
			return climb.faces(off);
		}
		Clip action = mob.action();
		if (action == null || !action.with().isEmpty()) {
			float turn = Mth.clamp(off, -TURN, TURN);
			mob.setYRot(mob.getYRot() + turn);
			mob.setYBodyRot(mob.getYRot());
			off -= turn;
		}
		return Math.abs(off) <= FACING;
	}

	/** Whether it stands along a narrow branch, where its head alone turns to the target. */
	private boolean footed() {
		return climb != null && climb.footed();
	}

	/** Degrees its body is turned away from the target, positive clockwise from above. */
	private float turnTo(Entity target) {
		return turnTo(target.position());
	}

	private float turnTo(Vec3 target) {
		float want = (float) (Mth.atan2(target.z - mob.getZ(), target.x - mob.getX()) * Mth.RAD_TO_DEG)
				- 90.0F;
		return Mth.wrapDegrees(want - mob.getYRot());
	}

	// --- Trees -----------------------------------------------------------------------------------------------

	/** Its way to a trunk and up or down it ({@link GroundClimb}), which then owns the mob; before its threats. */
	private boolean climbs(Phase now) {
		if (actions != null && actions.falling()) {
			reason = "falling after losing a hold";
			return true;
		}
		if (climb.quarry() != null) {
			if (hunter.hunts(climb.quarry())) {
				climb.hunts();
				return false;
			}
			climb.leaves();
		}
		boolean busy = climb.busy();
		if (!busy && (current == plan.rest().action() || hibernating())) {
			return false;
		}
		if (mob.thinks() && (busy || plan.threats() == null)) {
			sense(plan.threats() == null ? plan.climb().threatWithin(mob.isYoung()) : plan.threats().senses());
		}
		boolean calm = response == null && current == null && mob.action() == null && !scavenging() && !hunting()
				&& !fishing() && !digging() && stepsNow() == null && !hungry(now)
				&& !wintering(seasons.apply(mob.blockPosition()));
		boolean owns = climb.tick(threat, tired, calm, now);
		if (owns && !busy) {
			dropForClimb();
		}
		if (owns || busy) {
			reason = climb.reason();
		}
		return owns || actions != null && actions.falling();
	}

	/** Ends what it does, as its climb now owns the mob. */
	private void dropForClimb() {
		if (flee != null) {
			flee.stop();
		}
		if (hunter != null) {
			hunter.stop("a climb");
		}
		if (fisher != null) {
			fisher.stop("a climb");
		}
		if (digger != null) {
			digger.stop("a climb");
		}
		steps.forEach(own -> own.stop("a climb"));
		endStep();
		leave(true, MobAnimation.DEFAULT_HURRY);
		mob.earTarget(null);
		response = null;
		joining = null;
		opened = false;
		watching = false;
		following = false;
	}

	/**
	 * Up in its tree with nothing to do there: it comes down for food or a rest place on the ground, and else stays or
	 * wanders about the crown.
	 * Provisional, as the plan format has no word for coming down. False where it finds no trunk to come down by.
	 */
	private boolean staysInTree(Phase now) {
		// After a load or ticking gap the idle choice can precede the first threat scan.
		// A casual crossing would then own the route even once the danger comes into view.
		if (actions != null && actions.options.leap() != null && !checkedThreats) {
			return true;
		}
		// As between two walks on the ground.
		nextWalk = random.nextInt(3, 7) * SECOND;
		boolean toRest = !recovering && !tooAfraid() && noRestHere() != null && plan.wantsRest(tired, now);
		if ((hungry(now) || toRest) && !climb.besieged()) {
			return climb.down(toRest ? "down to rest" : "hungry, down its tree");
		}
		reason = "idle in its tree";
		climb.about();
		if (climb.searching()) {
			nextWalk = 0;
		}
		return true;
	}

	private boolean hungry(Phase now) {
		Season season = seasons.apply(mob.blockPosition());
		return plan.feeds().stream().anyMatch(f -> hunger > f.hungerAbove() && f.when().open(now)
				&& f.season().open(season) && due(f));
	}

	// --- Carrion (#450) --------------------------------------------------------------------------------------

	private boolean scavenging() {
		return scavenger != null && scavenger.phase() != PredatorFeedDriver.Phase.IDLE;
	}

	/**
	 * Whether its carrion feed may start now: its {@link PredatorFeed}'s decision on the carcasses its site reports in
	 * its reach, or why not. Null without a carrion feed in its plan.
	 */
	private PredatorFeed.@Nullable Decision carcass(Phase now) {
		GroundPlan.Carrion feed = plan.carrion();
		if (feed == null) {
			return null;
		}
		if (hunter != null && hunter.beaten()) {
			return new PredatorFeed.Decision(null, null, null, hunter.reason());
		}
		if (!feed.when().open(now)) {
			return new PredatorFeed.Decision(null, null, null, "not its time to " + feed.action().name());
		}
		// What it took and left, for a threat, is no longer its own once it is fed or far off.
		if (taken != null && (hunger <= feed.feed().hungerAbove()
				|| mob.position().distanceTo(new Vec3(taken.x(), taken.y(), taken.z())) > feed.reach() + KEEP_TRACK)) {
			taken = null;
		}
		var sensed = carcasses(feed.reach()).stream().map(c -> new PredatorFeed.Carcass(
				mob.position().distanceTo(new Vec3(c.x(), c.y(), c.z())), c.zone(), c.own(), c.hunterAtIt(),
				c.called())).toList();
		if (sensed.isEmpty()) {
			return new PredatorFeed.Decision(null, null, null, "no carcass within " + feed.reach() + " blocks");
		}
		return carrion.decide(hunger, sensed);
	}

	/** The carcasses it knows of, without those it just found no way to. */
	private List<Seen> carcasses(double within) {
		List<Seen> found = known(within);
		found.removeIf(this::noWayTo);
		return found;
	}

	private boolean noWayTo(Seen carcass) {
		return mob.tickCount < noWayUntil.getOrDefault(BlockPos.containing(carcass.x(), carcass.y(), carcass.z()), 0);
	}

	/** Those its site reports, the kill it took, and, once hungry, the kills of others that it may go to. */
	private List<Seen> known(double within) {
		List<Seen> found = new ArrayList<>(site.carcasses(mob.level(), mob.position(), within));
		if (taken != null) {
			found.add(taken);
		}
		boolean has = found.stream().anyMatch(s -> scavenger.follows(s.id()));
		FoodSignal.Comes comes = plan.carrion().comes();
		if (has || comes == null || !scavenging() && hunger <= plan.carrion().feed().hungerAbove()) {
			return found;
		}
		// A pack shares one kill: a single heavier one at it keeps this one away.
		Map<Integer, Seen> kills = new HashMap<>();
		Map<Integer, Seen> refused = new HashMap<>();
		for (AnimatedMob other : holders(Math.max(within, comes.signal().range()))) {
			Seen kill = other.kill();
			if (!kill.hunterAtIt()) {
				kills.putIfAbsent(kill.id(), kill);
				continue;
			}
			switch (answer(other, kill)) {
				case UNAWARE -> { }
				case STAYS_AWAY -> refused.put(kill.id(), kill);
				case COMES -> kills.put(kill.id(), new Seen(kill.id(), kill.x(), kill.y(), kill.z(), kill.zone(), false,
						true, true));
			}
		}
		kills.putAll(refused);
		kills.keySet().removeIf(id -> refused.containsKey(id) && scavenger.follows(id));
		found.addAll(kills.values());
		return found;
	}

	/**
	 * What it does about the kill the other is at. One it goes for already it does not lose out of sight; a heavier one that
	 * joins there still keeps it away.
	 */
	private FoodSignal.Answer answer(AnimatedMob holder, Seen kill) {
		boolean follows = scavenger.follows(kill.id());
		return FoodSignal.answer(plan.carrion().comes(), follows ? 0 : mob.distanceTo(holder),
				follows || mob.hasLineOfSight(holder), heavierThan(holder));
	}

	/** The animals within so many blocks that have a kill. */
	private List<AnimatedMob> holders(double within) {
		return mob.level().getEntitiesOfClass(AnimatedMob.class, mob.getBoundingBox().inflate(within),
				o -> o != mob && o.isAlive() && o.kill() != null);
	}

	/** By the masses their plans give their forms; false when one is not known. */
	private boolean heavierThan(AnimatedMob other) {
		HuntRoutine.Profile own = profiles.apply(mob);
		HuntRoutine.Profile its = profiles.apply(other);
		return own != null && its != null && own.mass() > its.mass();
	}

	/**
	 * Near another's kill: whoever is at it leaves it when this one is heavier than all of them, and it is this one's
	 * from then on. Beside a heavier one it eats from the kill as long as that one is at it.
	 */
	private void take(Seen target) {
		if (plan.carrion().comes() == null || taken != null
				|| mob.position().distanceTo(new Vec3(target.x(), target.y(), target.z())) > FoodSignal.GIVES_WAY) {
			return;
		}
		List<AnimatedMob> at = holders(plan.carrion().comes().signal().range()).stream()
				.filter(o -> o.kill().id() == target.id()).toList();
		if (at.isEmpty() || at.stream().anyMatch(o -> o.kill().hunterAtIt() && !heavierThan(o))) {
			return;
		}
		taken = new Seen(target.id(), target.x(), target.y(), target.z(), target.zone(), false, false);
		at.forEach(o -> o.giveWay(mob));
	}

	/** Its feed's own gait to a carcass, or its wander's when the plan gives that feed none and a kill draws it. */
	private float carrionSpeed() {
		return plan.carrion().speed() > 0 ? plan.carrion().speed() : plan.wander().speed();
	}

	/**
	 * Its carrion feed, each tick from the think that chose it: its {@link PredatorFeedDriver} walks it to the carcass,
	 * starts the feed's action only at it, and lowers its hunger while it eats, so a meal cut short keeps the rest.
	 * Water or a stronger drive to rest ends it, as they end a feed.
	 */
	private void scavenge(Phase now) {
		GroundPlan.Carrion feed = plan.carrion();
		boolean eating = scavenger.phase() == PredatorFeedDriver.Phase.EATING;
		if (eating && current != null && mob.action() == null && !mob.hasWaiting()) {
			quitCarrion("its action ended");
			return;
		}
		if (mob.thinks()) {
			boolean eats = hunger > feed.feed().hungerAbove();
			if (mob.isInWater()) {
				quitCarrion("water");
				return;
			}
			if (noRestHere() == null && plan.wantsRest(tired, now) && (!eats || tired >= hunger)) {
				quitCarrion("time to rest");
				return;
			}
		}
		// On its way it looks again once a think, as the lookup scans the world; eating, each tick, so a carcass gone ends
		// the meal at once.
		if (eating || --lookLeft <= 0) {
			seen = carcasses(feed.reach() + KEEP_TRACK);
			lookLeft = THINK;
		}
		Seen carcass = eating ? null : seen.stream().filter(s -> scavenger.follows(s.id())).findFirst().orElse(null);
		if (carcass != null && mealPlace.goesRound(new Vec3(carcass.x(), carcass.y(), carcass.z()), carrionSpeed())) {
			take(carcass);
			reason = "going round the carcass to a free side";
			return;
		}
		Step step = scavenger.tick(mob.getX(), mob.getY(), mob.getZ(), hunger, seen);
		hunger = step.hunger();
		switch (step.phase()) {
			case GOING -> {
				reason = step.reason();
				goTo(step.target(), carrionSpeed());
				take(step.target());
			}
			case EATING -> {
				if (current == null) {
					reason = step.reason();
					take(step.target());
					mob.getNavigation().stop();
					mob.stopMove();
					current = feed.action();
					mob.start(current.clip());
				}
			}
			case IDLE -> quitCarrion(step.reason());
		}
	}

	/**
	 * On its way to the carcass: a path to it, or a straight step once it is near and the ground between is safe. One it finds
	 * no way to it leaves alone for a while.
	 */
	private void goTo(Seen target, float speed) {
		if (walking() || mob.isMoving()) {
			return;
		}
		Vec3 to = new Vec3(target.x(), target.y(), target.z());
		if (Math.hypot(to.x - mob.getX(), to.z - mob.getZ()) <= STEP_TO && !mob.horizontalCollision
				&& Math.abs(to.y - mob.getY()) <= mob.maxUpStep() && StraightWay.safe(mob, to)) {
			mob.move(to, speed);
			return;
		}
		BlockPos at = BlockPos.containing(to);
		// To beside it: one that goes right onto it bumps into those that eat there.
		Path path = mob.getNavigation().createPath(at, 1);
		if (path == null) {
			// It could not search, in a hop say: it asks again after a pause, as it would for a blocked walk.
			quitCarrion("no path to the carcass");
			nextChoice = 3 * SECOND;
		} else if (!path.canReach() || path.getNodeCount() <= 1) {
			noWay(at);
			quitCarrion("no way to the carcass");
		} else {
			mob.getNavigation().moveTo(path, mob.speedModifier(speed));
		}
	}

	/** Remembers that it found no way there, for a pause. */
	private void noWay(BlockPos to) {
		noWayUntil.values().removeIf(until -> until <= mob.tickCount);
		noWayUntil.put(to, mob.tickCount + PATH_PAUSE + mob.getId() % PATH_PAUSE);
	}

	/** Ends its carrion feed, on the way or eating, and keeps the hunger it has: the driver has lowered it already. */
	private void quitCarrion(String why) {
		reason = why;
		taken = null;
		scavenger.stop();
		mob.getNavigation().stop();
		mob.stopMove();
		if (current != null) {
			current = null;
			if (mob.action() != null) {
				mob.release();
			}
		}
		nextChoice = 0;
	}

	// --- Hunting (#450) --------------------------------------------------------------------------------------

	private boolean hunting() {
		return hunter != null && hunter.active();
	}

	/** On a think with nothing more urgent: true once it goes after prey, which then owns it until {@link #hunt} ends. */
	private boolean startsHunt() {
		// Not from up a tree: hungry, it comes down first.
		if (hunter == null || climb != null && climb.inTree()) {
			return false;
		}
		hunger = hunter.tick(hunger);
		if (!hunter.active()) {
			return false;
		}
		// The driver has ended the walk itself.
		stepping = false;
		walkLeft = 0;
		placeTries = 0;
		return true;
	}

	/**
	 * Its hunt and its meal at the kill, each tick: the {@link HuntDriver} moves it, strikes, and lowers its hunger while
	 * it eats. Deep water or a stronger drive to rest ends it, as they end a feed; it may follow prey into the shallows.
	 */
	private void hunt(Phase now) {
		String did = hunter.behaviour();
		if (mob.thinks()) {
			boolean eats = hunger > plan.hunt().hunt().hungerAbove();
			// Its feet above the water, as in a hop up the bank, is no depth.
			if (mob.isInWater() && Set.of("water", "deep")
					.contains(Wading.zoneAt(mob, mob.position(), site))) {
				hunter.quit("water");
			} else if (noRestHere() == null && plan.wantsRest(tired, now) && (!eats || tired >= hunger)) {
				hunter.rest("time to rest");
			}
		}
		if (hunter.active()) {
			hunger = hunter.tick(hunger);
		}
		if (!hunter.active()) {
			reason = hunter.reason();
			ended = did;
			nextChoice = 0;
		}
	}

	// --- Digging prey out (#450) -----------------------------------------------------------------------------

	private boolean digging() {
		return digger != null && digger.active();
	}

	/**
	 * As {@link #startsHunt}, after it: true once it goes to a burrow with prey in it, which then owns it until
	 * {@link #dig} ends. A sand cat that also hunts digs only while its hunt has not started, and not while
	 * {@linkplain HuntDriver#beaten beaten}.
	 */
	private boolean startsDig() {
		if (digger == null || hunting() || hunter != null && hunter.beaten()) {
			return false;
		}
		hunger = digger.tick(hunger);
		if (!digger.active()) {
			return false;
		}
		stepping = false;
		walkLeft = 0;
		placeTries = 0;
		return true;
	}

	/** Its dig and its meal at the kill, each tick, ended by deep water or a stronger drive to rest, as {@link #hunt}. */
	private void dig(Phase now) {
		String did = digger.behaviour();
		if (mob.thinks()) {
			boolean eats = hunger > plan.dig().dig().hungerAbove();
			if (mob.isInWater() && !Wading.zoneAt(mob, mob.position(), site)
					.equals("shallows")) {
				digger.quit("water");
			} else if (noRestHere() == null && plan.wantsRest(tired, now) && (!eats || tired >= hunger)) {
				digger.quit("time to rest");
			}
		}
		if (digger.active()) {
			hunger = digger.tick(hunger);
		}
		if (!digger.active()) {
			reason = digger.reason();
			ended = did;
			nextChoice = 0;
		}
	}

	// --- Group -----------------------------------------------------------------------------------------------

	/**
	 * Once idle, before a new feed, rest or wander: walks back to its group when left behind, until a member is
	 * within keep_within; a young one that is {@link #foraging} eats first. True while it does, and on the think it stops, so the routine chooses nothing else. One that
	 * gets no nearer, as across a cliff or a river, gives up and sees to its other needs for a while. On its way it goes
	 * on to the last one it saw when a dip or a tree hides them all, as a young one does to its parent.
	 */
	private boolean regroup(Phase now) {
		mob.parent(parent());
		GroundPlan.Follow follow = follow();
		if (follow == null) {
			if (following) {
				following = false;
				mob.getNavigation().stop();
			}
			return false;
		}
		// Two that fled together would be content with each other, so the scattered go to the midst of all.
		if (caller == null && !following && mob.parent() == null && mob.tickCount < scatteredUntil) {
			AnimatedMob midst = midst();
			caller = midst != null && mob.distanceTo(midst) > follow.beyond() ? midst : null;
		}
		// A young one keeps to its parent, which answers the call itself.
		if (caller != null && (mob.parent() != null || !caller.isAlive()
				|| mob.distanceTo(caller) <= follow.keepWithin())) {
			caller = null;
		}
		// A call reaches further than its sight, so it goes to the caller, seen or not.
		AnimatedMob mate = caller != null ? caller
				: mob.parent() != null ? mob.parent() : nearestMember(follow.sight());
		if (mate == null && following && goesTo != null && goesTo.isAlive() && goesTo.level() == mob.level()
				&& mob.distanceTo(goesTo) <= follow.sight()) {
			mate = goesTo;
		}
		if (mate != null && mob.parent() == null && hunter != null && hunter.shuns(mate.position())) {
			caller = null;
			mate = null;
		}
		goesTo = mate;
		String who = mob.parent() != null ? "parent" : "group";
		double nearest = mate == null ? Double.POSITIVE_INFINITY : mob.distanceTo(mate);
		if (following && caller == null && follow.regrouped(nearest)) {
			following = false;
			mob.getNavigation().stop();
			reason = mate == null ? "lost sight of its group"
					: String.format(Locale.ROOT, "%s at %.1f, within %s", who, nearest, follow.keepWithin());
			// Stands for one think, so the decision log shows why it stopped before the routine chooses again.
			return true;
		}
		foraging &= !following && mob.parent() != null && nearest <= GroundPlan.Follow.HURRY_BEYOND && wantsFood(now);
		if (foraging && caller == null) {
			return false;
		}
		if (!following && (mob.tickCount < regroupFrom || caller == null && !follow.leftBehind(nearest))) {
			caller = null;
			return false;
		}
		if (climb != null && climb.inTree()) {
			return climb.down("down its tree to its " + who);
		}
		// Re-path every two seconds, as the one it follows may move.
		if (following && !mob.getNavigation().isDone() && mob.tickCount % (2 * SECOND) >= THINK) {
			return true;
		}
		// Its path may end short of the one it follows, as at a cliff or a river, or it may be stuck on its way.
		boolean stopped = following && mob.getNavigation().isDone();
		hurrying = follow.hurries(nearest, following && hurrying);
		if (stopped && nearest > pathFrom - NEARER
				|| !mob.getNavigation().moveTo(mate, mob.speedModifier(hurrying ? follow.hurry().speed() : follow.speed()))) {
			following = false;
			caller = null;
			regroupFrom = mob.tickCount + REGROUP_PAUSE;
			reason = "gets no nearer to its " + who;
			return false;
		}
		if (stopped || !following) {
			pathFrom = nearest;
		}
		if (!following) {
			following = true;
			walkLeft = 0;
			reason = caller != null ? String.format(Locale.ROOT, "called by its group at %.1f", nearest)
					: String.format(Locale.ROOT, "%s at %.1f, beyond %s", who, nearest, follow.beyond());
		}
		return true;
	}

	/**
	 * The members of its group within these blocks, in sight or not.
	 * shortcut: a member is any other animal of its species, as the format does not yet say how a group forms (#327).
	 */
	private List<AnimatedMob> members(double sight) {
		return mob.level().getEntitiesOfClass(AnimatedMob.class, mob.getBoundingBox().inflate(sight),
				o -> o != mob && o.isAlive() && o.getType() == mob.getType() && mob.distanceTo(o) <= sight);
	}

	/**
	 * The flights its group shows it, for {@link HerdEscape#decide}: of those in sight, and of those it hears run close
	 * by. One from a danger it is already as far from as its own flight would take it is left out, as that flight would
	 * end where it starts.
	 */
	private List<HerdEscape.Seen> fleeingMembers(GroundPlan.Flee rule) {
		if (rule.groupState() == null) {
			return List.of();
		}
		return members(rule.sight()).stream()
				.filter(o -> o.flight() != null && !standsFor(o) && (mob.distanceTo(o) <= AnimatedMob.NOISE_RANGE || mob.hasLineOfSight(o)))
				.map(AnimatedMob::flight)
				.filter(seen -> mob.position().distanceTo(seen.danger()) < rule.run().distance()).toList();
	}

	/** The middle of the members within these blocks, itself with them; null without another. */
	private @Nullable Vec3 middle(double sight) {
		List<AnimatedMob> others = members(sight);
		return others.isEmpty() ? null : others.stream().map(AnimatedMob::position).reduce(mob.position(), Vec3::add)
				.scale(1.0 / (others.size() + 1));
	}

	/** The member nearest to the middle of its scattered group, itself with them; null where it is that one. */
	private @Nullable AnimatedMob midst() {
		Vec3 middle = middle(SCATTERED);
		return middle == null ? null : members(SCATTERED).stream()
				.min(Comparator.comparingDouble(o -> o.position().distanceToSqr(middle)))
				.filter(o -> o.position().distanceToSqr(middle) < mob.position().distanceToSqr(middle)).orElse(null);
	}

	/** What the members of its group in sight do, without those no ground routine moves. */
	private List<GroundPastimes.Doing> groupDoes(double sight) {
		return members(sight).stream().filter(mob::hasLineOfSight).map(AnimatedMob::doing).filter(Objects::nonNull)
				.toList();
	}

	private boolean feeding() {
		return response == null && !following
				&& (scavenging() || hunting() && hunter.phase() == null || digging() && digger.phase() == null
				|| current != null && (plan.feeds().stream().anyMatch(f -> f.action() == current)
						|| plan.chained().stream().anyMatch(t -> t.feed().action() == current)));
	}

	/** Whether it eats, or is about to, what it chose this place for, so that thorns there do not drive it out ({@link Harm}). */
	private boolean eatsWhereItStands() {
		if (response != null) {
			return false;
		}
		if (time == null) {
			return true;    // it has not looked for a meal yet
		}
		if (serving != null && (current != null ? feeding() : stepping || hunger > serving.feed().hungerAbove())) {
			return stepping || reach.at(serving);
		}
		return current == null && plan.feedFor(hunger, time, seasons.apply(mob.blockPosition()), f -> {
			FoodReach.Serving beside = due(f) ? beside(f) : null;
			return beside != null && reach.at(beside);
		}) != null;
	}

	/** The rule it regroups by: a young one's while it has a parent, else its group's. */
	private GroundPlan.@Nullable Follow follow() {
		return mob.parent() != null ? plan.young().follow() : plan.follow();
	}

	/**
	 * A young one's parent: its own, else the one it has while that is alive and in range, else one it
	 * {@link GroundPlan.Young#adopt adopts}.
	 */
	private @Nullable AnimatedMob parent() {
		if (!mob.isYoung() || plan.young() == null || plan.young().follow() == null) {
			return null;
		}
		double sight = plan.young().follow().sight();
		AnimatedMob own = mob.ownParent(sight);
		if (own != null) {
			return own;
		}
		AnimatedMob parent = mob.parent();
		return parent != null && parent.isAlive() && !parent.isYoung() && parent.level() == mob.level()
				&& mob.distanceTo(parent) <= sight ? parent : plan.young().adopt(mob, members(sight));
	}

	/** The nearest member of its group in sight, null with none. */
	private @Nullable AnimatedMob nearestMember(double sight) {
		// The nearest first: a line of sight reads every block on its way.
		return members(sight).stream().sorted(Comparator.comparingDouble(mob::distanceTo)).filter(mob::hasLineOfSight)
				.findFirst().orElse(null);
	}

	/** Whether it may take this feed now as far as its {@code now_and_then} and the place it needs near go. */
	private boolean due(GroundPlan.Feed feed) {
		return paced(feed) && (feed.near() == null || placeWithin(feed.near().place(), feed.near().blocks()));
	}

	private boolean paced(GroundPlan.Feed feed) {
		return feed.minutes() == 0 || dueFeeds.contains(feed);
	}

	/**
	 * What this feed finds at these feet. One it eats afloat is taken where it floats, in the top block of the water, from
	 * there or the block below; plants deeper down are out of its reach. That reach is provisional.
	 */
	private Set<String> sources(GroundPlan.Feed feed, BlockPos feet) {
		if (reach.ground(feed)) {
			return Set.of();    // only the measured mouth can take this source
		}
		Set<String> here = reach.knows(feed) && (climb == null || !climb.inTree(feet)) ? site.underfoot(mob.level(), feet)
				: site.food(mob.level(), feet);
		if (!feed.afloat() || !water(feet)) {
			return here;
		}
		if (water(feet.above())) {
			return Set.of();
		}
		if (!water(feet.below())) {
			return here;
		}
		Set<String> reached = new HashSet<>(here);
		reached.addAll(site.food(mob.level(), feet.below()));
		return reached;
	}

	/** Whether the water at these feet is one block deep, so what floats there reaches the bottom with its head. */
	private boolean blockDeep(BlockPos feet) {
		return water(feet) && !water(feet.above()) && !water(feet.below());
	}

	private boolean water(BlockPos pos) {
		return mob.level().getFluidState(pos).is(FluidTags.WATER);
	}

	/** Whether this feed's source may be eaten at these feet. */
	private GroundFood.Decision food(GroundPlan.Feed feed, BlockPos feet) {
		if (actions != null && !actions.available(feet)) {
			return new GroundFood.Decision(false, "food outside simulation");
		}
		if (reach.ground(feed)) {
			return groundFood(feed, mob.position());
		}
		return food(feed, feet, sources(feed, feet));
	}

	private GroundFood.Decision groundFood(GroundPlan.Feed feed, Vec3 stand) {
		return reach.touchesGround(feed, stand)
				? food(feed, BlockPos.containing(stand), Set.of(feed.source().name()))
				: new GroundFood.Decision(false, "no " + feed.source().name() + " at its mouth");
	}

	private GroundFood.Decision food(GroundPlan.Feed feed, BlockPos feet, Set<String> sources) {
		GroundRestPlace.Observation at = site.place(mob.level(), feet);
		String zone = feed.afloat() && blockDeep(feet) && feed.diet().zones(feed.source()).contains("shallows")
				? "shallows"
				: mob.level().getFluidState(feet).is(FluidTags.WATER)
				? feed.wades() ? wadingZone(Vec3.atBottomCenterOf(feet))
				: Wading.zoneAt(mob, Vec3.atBottomCenterOf(feet), site)
				: at != null ? at.zone() : climb != null && climb.inTree(feet) ? ClimbRoutine.TREE : GroundSite.GROUND;
		List<GroundFood.Observation> seen = sources.stream()
				.map(source -> new GroundFood.Observation(source, zone)).toList();
		GroundFood.Decision decision = feed.diet().decide(feed.source(), zone, seen);
		if (decision.eligible() && feed.range() > 0 && feet.distSqr(home()) > feed.range() * feed.range()) {
			return new GroundFood.Decision(false, feed.source().name() + " too far from home");
		}
		if (decision.eligible() && Breath.lidded(mob.level(), feet)) {
			return new GroundFood.Decision(false, feed.source().name() + " under a cover");
		}
		return decision;
	}

	/** A dry-land bite needs support in the direction the mouth actually faces. */
	private boolean biteStance(GroundPlan.Feed feed) {
		return !landBite(feed) || actions.planted() && LyingPlace.dryFacing(mob, mob.position(), mob.getYRot());
	}

	private boolean landBite(GroundPlan.Feed feed) {
		return !mob.isInWater() && !feed.source().where().contains("water");
	}

	/** Whether it has food of this feed at its mouth, beside or above it; another clip has its mouth elsewhere. */
	private boolean served(GroundPlan.Feed feed) {
		return serving != null && !reach.ground(feed) && serving.feed().source().equals(feed.source())
				&& serving.feed().action().clip().equals(feed.action().clip()) && reach.at(serving) && serves(feed, serving)
				&& (actions == null || reach.contact(serving) && biteStance(feed));
	}

	/** Whether that block is still food it may eat from there. */
	private boolean serves(GroundPlan.Feed feed, FoodReach.Serving serving) {
		return reach.isFood(feed, serving.block())
				&& (actions == null || actions.available(BlockPos.containing(serving.stand())))
				&& food(feed, BlockPos.containing(serving.stand()), Set.of(feed.source().name())).eligible();
	}

	/** A bite here can start at once. A possible step to another feed must respect the last steps of a walk to food. */
	private boolean localMeal(GroundPlan.Feed feed, Phase now, @Nullable Season season) {
		if (food(feed, mob.blockPosition()).eligible() || served(feed)) {
			return true;
		}
		return beside(feed) != null && (serving == null || serving.feed() == feed
				|| nearMeal(now, season, s -> due(s.feed()) && open(s) && reach.stillApproachable(s)) == null);
	}

	private GroundPlan.@Nullable Feed nearMeal(Phase now, @Nullable Season season, Predicate<FoodReach.Serving> available) {
		FoodReach.Serving to = serving;
		return to == null || to.stand().distanceTo(mob.position()) > STEP_TO ? null
				: plan.feedFor(hunger, now, season, f -> f == to.feed() && available.test(to));
	}

	/** Food of this feed a turn or a step or two away, null with none or while it walks. */
	private FoodReach.@Nullable Serving beside(GroundPlan.Feed feed) {
		FoodReach.Serving beside = walking() || mob.isMoving() ? null : reach.beside(feed, STEP_TO);
		return beside != null && open(beside) ? beside : null;
	}

	/** Whether it may eat there and has not found out that it does not get there. */
	private boolean open(FoodReach.Serving serving) {
		return serves(serving.feed(), serving) && mob.tickCount >= noWayUntil.getOrDefault(serving.block(), 0);
	}

	/** Where it stands to eat that block, null where it cannot or knows no way. */
	private FoodReach.@Nullable Serving serve(GroundPlan.Feed feed, BlockPos block) {
		if (!reach.offers(feed, block)) {
			return null;
		}
		FoodReach.Serving serving = reach.serve(feed, block);
		return serving != null && open(serving) ? serving : null;
	}

	/**
	 * Goes to where its mouth is at that food: a straight step once it is near, else a path to the block it stands on there
	 * first. Its next thought turns it to the food. False when it finds no way.
	 */
	private boolean goTo(FoodReach.Serving to) {
		Vec3 stand = to.stand();
		GroundPlan.Wander walk = plan.wander();
		boolean near = stand.subtract(mob.position()).horizontalDistance() <= STEP_TO
				&& Math.abs(stand.y - mob.getY()) <= mob.maxUpStep() && StraightWay.safe(mob, stand);
		Path path = near ? null : mob.getNavigation().createPath(BlockPos.containing(stand), 0);
		if (++placeTries > PLACE_TRIES || !near && (path == null || !path.canReach())) {
			placeTries = 0;
			noWay(to.block());
			return false;
		}
		stroll = walk;
		serving = to;
		if (reach.at(to)) {
			nextChoice = 0;
		} else if (near) {
			mob.move(reach.aim(to, walk.speed()), walk.speed());
			stepping = true;
		} else {
			mob.getNavigation().moveTo(path, mob.speedModifier(walk.speed()));
			walkLeft = Math.max(15 * SECOND, (int) (2 * path.getNodeCount() / walk.speed() * SECOND));
		}
		nextWalk = SECOND;
		reason = "hungry, going to its " + to.feed().source().name();
		return true;
	}

	private BlockPos home() {
		return roaming ? mob.blockPosition() : homePlace != null ? homePlace : spawn;
	}

	/**
	 * Its home is the nearest of its plan's home places it has found, searched within its wander's range of where it
	 * started; with none, or once that place is gone, it is where it started.
	 */
	private void findHome() {
		GroundRestPlace at = plan.wander().home();
		if (at.place() == null || homePlace != null && at.passes(site.place(mob.level(), homePlace))) {
			return;
		}
		homePlace = null;
		homePlace = search(homeSearch(), new PlaceSearch.Pass(pos -> at.passes(site.place(mob.level(), pos)),
				pos -> true, pos -> true), spawn, plan.wander().radius(), 0).good();
	}

	/** Its own key: a rest at the same kind of place is searched round its home, not round where it started. */
	private Object homeSearch() {
		return List.of("home", plan.wander().home());
	}

	/**
	 * Whether it is further below where it lay down than it could step: it fell or was pushed off. A knock that ends
	 * where it lay is no fall, and neither is a place that goes while the ground under it stays (#385).
	 */
	private boolean fell() {
		return mob.getY() < restY - mob.maxUpStep();
	}

	/**
	 * What gets it up from its rest by its plan's {@code wake}, null for nothing: a fall, or a hit since it lay down
	 * while its plan's threat responses are deferred (#385). With them {@link #think} wakes it, as it then answers.
	 */
	private @Nullable String disturbed() {
		if (fell()) {
			return "fell from its rest";
		}
		LivingEntity attacker = mob.getLastHurtByMob();
		return plan.threats() == null && attacker != null && mob.getLastHurtByMobTimestamp() >= restTick
				? "woken: hit by " + EntityType.getKey(attacker.getType()).getPath() : null;
	}

	/** Its threat responses would wake it at once. Without them nothing fades its fear, and only a hit wakes it. */
	private boolean tooAfraid() {
		return plan.threats() != null && plan.rest().tooAfraid(fear, THINK * FEAR_FADE);
	}

	/** Why it may not rest where it stands, null where it may: recovering from a hit, afraid, or not its place. */
	private @Nullable String noRestHere() {
		if (recovering) {
			return "a hit woke it, until no threat for " + plan.recovery().goneTicks() / SECOND + " s";
		}
		// A fisher with no other feed rests in its water; one that also feeds ashore does not (#385).
		if ((fisher == null || !plan.feeds().isEmpty()) && mob.isInWater()) {
			return "it stands in water";
		}
		if (tooAfraid()) {
			return "too afraid to lie down";
		}
		GroundRestPlace at = plan.rest().at();
		return at.groundWillDo() && restTries >= REST_TRIES ? null
				: at.refuses(site.place(mob.level(), mob.blockPosition()));
	}

	/**
	 * Rest is due but not here: it walks to the nearest of its plan's rest places, in its wander's gait, and rests on
	 * arrival, as {@link GroundPlan#choose} then finds the place under it. False when it has none in reach, no whole path
	 * leads to any or it tried often enough, so it wanders as before.
	 */
	private boolean toRestPlace() {
		return toPlace(plan.rest().at(), tired > plan.rest().tiredAbove() ? "tired" : "rest time");
	}

	/**
	 * With no roost it can walk to, a bird that flies goes up to one, near its home and none that would leave it behind
	 * its group. Only with its rest first, as only then does it stay up there.
	 */
	private boolean toRoost() {
		if (air == null) {
			return false;
		}
		GroundPlan.Follow follow = follow();
		AnimatedMob mate = follow == null ? null
				: mob.parent() != null ? mob.parent() : nearestMember(follow.sight());
		double radius = plan.wander().radius();
		return air.toRoost(pos -> pos.distSqr(home()) <= radius * radius && !taken(pos)
				&& (mate == null || !follow.leftBehind(Math.sqrt(mate.distanceToSqr(Vec3.atBottomCenterOf(pos))))),
				tired > plan.rest().tiredAbove() ? "tired" : "rest time", this::makeWay);
	}

	private boolean preyWithin(double blocks) {
		return hunter != null && hunter.preyWithin(blocks);
	}

	/** The walk of {@link #toRestPlace} to the nearest of any place, for a pastime and the winter too. */
	private boolean toPlace(GroundRestPlace at, String why) {
		if (at.place() == null) {
			return false;
		}
		PlaceSearch search = search(at, new PlaceSearch.Pass(pos -> at.passes(site.place(mob.level(), pos)),
				pos -> LyingPlace.way(mob, Vec3.atBottomCenterOf(pos), mob.getYRot()) != null, pos -> true), home(),
				plan.wander().radius(), 0);
		BlockPos place = search.good();
		if (!search.done()) {
			reason = "looks for its " + at.place();
			return true;
		}
		return place != null && walkOnto(place, () -> {
			search.wants(AimNavigation.PLACES);
			return search.done() ? search.all() : null;
		}, why + ", going to its " + at.place());
	}

	/**
	 * Its search for the nearest such places within {@code radius} of {@code home}, {@code up} blocks up whatever is there:
	 * leaves hang over no ground. One that just missed waits as {@link #nearest}.
	 */
	private PlaceSearch search(Object what, PlaceSearch.Pass pass, BlockPos home, double radius, int up) {
		if (mob.tickCount < missedUntil.getOrDefault(what, 0)) {
			return new PlaceSearch(mob.blockPosition(), 0, 0, 0, List.of());
		}
		int layers = placeLayers(up);
		PlaceSearch search = searches.kept(what, () -> new PlaceSearch(mob.blockPosition(),
				Double.POSITIVE_INFINITY, layers, layers, List.of(new PlaceSearch.Pass(
						inReach(mob.blockPosition(), home, radius, up).and(pass.likely()), pass.place(), pass.good(),
						pass.looks()))));
		if (search.done() && search.best() == null && site.searchPause() > 0) {
			missedUntil.put(what, mob.tickCount + site.searchPause());
			// Kept, it would answer for the next one and begin another pause.
			searches.forget(what);
		}
		return search;
	}

	/** On its way to the place of the pastime it chose; it gives the pastime up when that walk cannot go on. */
	private boolean toGoing() {
		if (going != null && toPlace(going.at(), "idle, wants to " + going.action().name())) {
			return true;
		}
		going = null;
		return false;
	}

	/**
	 * The pastime to start now, null for none ({@link GroundPastimes}): one with its own pacing that is due, else, once
	 * it would walk, one of those without, evenly with the walk. A need comes first: {@code needy}, to feed or rest,
	 * keeps those from the choice, {@code searching} for prey leaves it those that {@link GroundPastimes#awaitsPrey
	 * await prey}, and {@link GroundPlan#choose} lets feeding and rest go before any. One that plays at a place and
	 * stands elsewhere is walked to first ({@link #going}) and is null until it stands there.
	 */
	private GroundPlan.@Nullable Pastime pastime(Phase now, boolean needy, boolean searching) {
		List<GroundPlan.Pastime> all = plan.pastimes();
		if (all.isEmpty()) {
			return null;
		}
		GroundPastimes.Inputs in = new GroundPastimes.Inputs(now, hunger, tired, ended, this::placeWithin, this::groupDoes,
				false, mob.form(), this::preyWithin);
		GroundPastimes.roll(all, due, passed, SECOND, random);
		if (walking()) {
			return null;
		}
		GroundPlan.Pastime pick = going;
		if (pick == null) {
			pick = GroundPastimes.pickDue(all, due, in, random);
			if (pick == null && !needy && (nextWalk <= 0 || forced)) {
				pick = GroundPastimes.pickIdle(searching ? all.stream().filter(GroundPastimes::awaitsPrey).toList() : all,
						in, forced, random);
			}
		}
		going = null;
		if (pick == null) {
			return null;
		}
		if (!pick.at().passes(site.place(mob.level(), mob.blockPosition()))) {
			going = pick;
			return null;
		}
		return pick;
	}

	/**
	 * A place of this kind within these blocks of it.
	 * shortcut: it looks only as far as {@link #nearest} does, within its wander's range of its home and at most
	 * {@value #PLACE_SEARCH} blocks; upgrade with a level index of places.
	 */
	private boolean placeWithin(String place, double blocks) {
		BlockPos feet = mob.blockPosition();
		var key = List.of(place, blocks);
		Predicate<BlockPos> matches = pos -> {
			if (pos.distSqr(feet) > blocks * blocks) {
				return false;
			}
			var seen = site.place(mob.level(), pos);
			return seen != null && seen.place().equals(place);
		};
		if (actions == null) {
			return nearest(key, matches, home(), plan.wander().radius()) != null;
		}
		if (mob.tickCount < missedUntil.getOrDefault(key, 0)) {
			return false;
		}
		// Several parts of one choice can ask the same question. Use the same sliced search as a
		// feeding stand. Its remembered result is only a candidate, never authority to start a feed.
		var within = inReach(feet, home(), plan.wander().radius(), 0).and(matches);
		PlaceSearch search = searches.of(key, feet, () -> {
			int layers = placeLayers(0);
			return new PlaceSearch(feet, blocks, layers, layers,
					List.of(new PlaceSearch.Pass(within, pos -> true, pos -> true, 2)));
		});
		BlockPos found = search.good();
		if (found != null) {
			if (within.test(found)) {
				return true;
			}
			searches.forget(key);
		} else if (search.done() && site.searchPause() > 0) {
			missedUntil.put(key, mob.tickCount + site.searchPause());
			searches.forget(key);
		}
		return false;
	}

	/**
	 * Hungry with none of its food under it: it walks to the nearest that a feed whose hunger and time of day passed may
	 * eat, of several such feeds the one {@link #worthTheWay} takes, and eats on arrival. With no way to any food of
	 * that feed it goes for the next feed's. False as for its rest place. {@link #carcass} looks for carrion (#450).
	 * A feed with a range looks that far from its home, one without as far as its wander does. The search is spread over
	 * ticks: one that {@code sought} at its last think strolls slowly, its head low, until those of the feeds it asks for
	 * are done; a short search ends before it would set out.
	 */
	private boolean toFood(Phase now, boolean sought) {
		foraging = false;
		Season season = seasons.apply(mob.blockPosition());
		int feeds = Math.max(1, (int) plan.feeds().stream().filter(f -> hunger > f.hungerAbove() && f.when().open(now)
				&& f.season().open(season) && paced(f)).count());
		Set<GroundPlan.Feed> looks = new HashSet<>();
		Set<GroundPlan.Feed> tried = new HashSet<>();
		while (true) {
			GroundPlan.Feed meal = worthTheWay(now, f -> {
				if (tried.contains(f) || !due(f)) {
					return Optional.empty();
				}
				PlaceSearch search = foodSearch(f, feeds);
				if (!search.done()) {
					looks.add(f);
					return Optional.empty();
				}
				return Optional.ofNullable(search.best());
			});
			if (!looks.isEmpty()) {
				seek(now, sought, looks.stream().map(f -> f.source().name()).distinct().sorted()
						.collect(Collectors.joining(" and ")));
				return true;
			}
			if (meal == null) {
				return false;
			}
			PlaceSearch search = foodSearch(meal, feeds);
			BlockPos place = search.best();
			boolean on = grows(meal, place);
			FoodReach.Serving beside = on ? null : serve(meal, place);
			if (!on && beside == null) {
				tried.add(meal);    // gone since it looked
				continue;
			}
			if (beside != null ? goTo(beside) : walkOnto(place, () -> {
				search.wants(AimNavigation.PLACES);
				return search.done() ? search.all().filter(pos -> grows(meal, pos)) : null;
			}, "hungry, going to its " + meal.source().name())) {
				foraging = mob.parent() != null;
				if (!search.done()) {
					seek(now, sought, meal.source().name());
				}
				return true;
			}
			tried.add(meal);
		}
	}

	/** Looks for that food, on a slow stroll once it {@code sought} it before. */
	private void seek(Phase now, boolean sought, String food) {
		foraging = mob.parent() != null;
		seeking = true;
		if (sought) {
			wander(now);
		}
		reason = "hungry, looks for " + food;
	}

	/** Whether a young one with a parent may go there to eat: near enough to that one. */
	private boolean nearParent(BlockPos food) {
		return mob.parent() == null || food.closerToCenterThan(mob.parent().position(), FORAGES_WITHIN);
	}

	/** Whether it is hungry for a feed it may have now and that comes before its rest. */
	private boolean wantsFood(Phase now) {
		return !plan.restsFirst(hunger, tired, now)
				&& plan.feedFor(hunger, now, seasons.apply(mob.blockPosition()), this::due) != null;
	}

	/**
	 * Of the feeds with a place for it the one {@link GroundPlan#feedFor} takes, unless another's is less than half as far
	 * and that one's is no short walk; null with none. A step or two from the food it went to it stays with that: the
	 * step back from it may bring the other within the short walk.
	 */
	private GroundPlan.@Nullable Feed worthTheWay(Phase now, Function<GroundPlan.Feed, Optional<BlockPos>> places) {
		Season season = seasons.apply(mob.blockPosition());
		GroundPlan.Feed meal = nearMeal(now, season, s -> places.apply(s.feed()).isPresent());
		if (meal != null) {
			return meal;
		}
		double limit = Double.POSITIVE_INFINITY;
		while (true) {
			double below = limit;
			GroundPlan.Feed next = plan.feedFor(hunger, now, season,
					f -> places.apply(f).filter(place -> away(place) < below).isPresent());
			if (next == null) {
				return meal;
			}
			meal = next;
			double away = away(places.apply(next).orElseThrow());
			if (away <= ANYWAY) {
				return meal;
			}
			limit = away / FURTHER;
		}
	}

	private double away(BlockPos place) {
		return Math.sqrt(place.distSqr(mob.blockPosition()));
	}

	/**
	 * Its search for the nearest block it stands on to eat or that it eats from beside or below, with no other animal at
	 * it, else the nearest: two at one spot push each other off it. It looks for a stand at a limited number of blocks.
	 * With {@code feeds} looked for at once each gets its share of a tick.
	 */
	private PlaceSearch foodSearch(GroundPlan.Feed feed, int feeds) {
		int[] left = {SERVINGS};
		boolean ashore = !feed.afloat() && !feed.wades();
		Predicate<BlockPos> beside = pos -> left[0] > 0 && reach.offers(feed, pos);
		boolean ground = reach.ground(feed);
		Predicate<BlockPos> under = pos -> !ground && (!ashore || onGround(pos))
				&& sources(feed, pos).contains(feed.source().name());
		return search(feed, new PlaceSearch.Pass(pos -> nearParent(pos) && (beside.test(pos) || under.test(pos)), pos -> {
			if (grows(feed, pos)) {
				return true;
			}
			if (!beside.test(pos)) {
				return false;
			}
			left[0]--;
			return serve(feed, pos) != null;
		}, pos -> !taken(standFor(feed, pos)), feeds), home(), range(feed), reach.top(feed));
	}

	/** Where it stands to eat that food, which is one it can eat. */
	private BlockPos standFor(GroundPlan.Feed feed, BlockPos food) {
		return grows(feed, food) ? food : BlockPos.containing(serve(feed, food).stand());
	}

	/** Whether another animal stands where this one's body would be on that block. */
	private boolean taken(BlockPos pos) {
		var body = mob.getBoundingBox().move(Vec3.atBottomCenterOf(pos).subtract(mob.position()));
		return !mob.level().getEntitiesOfClass(AnimatedMob.class, body,
				o -> o != mob && o.isAlive() && !o.isMoving() && o.getNavigation().isDone()).isEmpty();
	}

	private boolean grows(GroundPlan.Feed feed, BlockPos pos) {
		return sources(feed, pos).contains(feed.source().name()) && food(feed, pos).eligible();
	}

	private double range(GroundPlan.Feed feed) {
		return feed.range() > 0 ? feed.range() : plan.wander().radius();
	}

	/**
	 * Walks in its wander's gait onto this block, the nearest that passes, or with no whole path there onto the one of the
	 * {@code others} that it gets to; false when it gets to none or tried often enough. With {@code others} null it still
	 * looks for them. It has the game search one path a think: one that ends nowhere is the dearest.
	 */
	private boolean walkOnto(BlockPos nearest, Supplier<@Nullable Stream<BlockPos>> others, String why) {
		if (mob.tickCount < noWayUntil.getOrDefault(nearest, 0)) {
			return false;
		}
		Path path;
		if (nearest.equals(shut)) {
			Stream<BlockPos> places = others.get();
			if (places == null) {
				return true;
			}
			shut = null;
			path = AimNavigation.toAny(mob, places);
		} else {
			path = mob.getNavigation().createPath(nearest, 0);
			if (path != null && !path.canReach()) {
				shut = nearest;
				others.get();
				return true;
			}
		}
		if (path == null || !path.canReach()) {
			// With no path at all it could not search, in the air say: that is no answer.
			if (path != null) {
				noWay(nearest);
			}
			return false;
		}
		BlockPos place = path.getTarget();
		if (++placeTries > PLACE_TRIES) {
			placeTries = 0;
			return false;
		}
		GroundPlan.Wander walk = plan.wander();
		stroll = walk;
		// A walk ends a little short of its last block, so from the block before it steps straight on.
		if (path.getNodeCount() <= 2) {
			mob.move(Vec3.atBottomCenterOf(place), walk.speed());
			stepping = true;
		} else {
			mob.getNavigation().moveTo(path, mob.speedModifier(walk.speed()));
			walkLeft = Math.max(15 * SECOND, (int) (2 * path.getNodeCount() / walk.speed() * SECOND));
		}
		// It counts down while it walks, so the step follows the walk without a pause.
		nextWalk = SECOND;
		reason = why;
		return true;
	}

	/** Breaks off the last step onto its rest place or food, if it is on it. */
	private void endStep() {
		if (stepping) {
			mob.stopMove();
			stepping = false;
		}
	}

	/**
	 * The nearest block in reach that passes, within {@code radius} of {@code centre}; null with none. A search for
	 * {@code what} that found nothing looked at the whole reach, so the next waits as long as the site says.
	 */
	private @Nullable BlockPos nearest(Object what, Predicate<BlockPos> passes, BlockPos centre, double radius) {
		if (mob.tickCount < missedUntil.getOrDefault(what, 0)) {
			return null;
		}
		BlockPos found = places(passes, centre, radius).findFirst().orElse(null);
		if (found == null && site.searchPause() > 0) {
			missedUntil.put(what, mob.tickCount + site.searchPause());
		}
		return found;
	}

	/** Every place {@link #nearest} chooses from, the nearest first; it looks no further than it is asked for. */
	private Stream<BlockPos> places(Predicate<BlockPos> passes, BlockPos centre, double radius) {
		BlockPos feet = mob.blockPosition();
		int layers = placeLayers(0);
		return PlaceSearch.offsets(layers, layers).stream().map(feet::offset)
				.filter(inReach(feet, centre, radius, 0).and(passes));
	}

	/** How many layers up and down it looks. */
	private int placeLayers(int up) {
		return Math.max(Math.max(PLACE_LAYERS, up), Math.min(PLACE_CLIMBS * site.strollHeight(), PLACE_SEARCH));
	}

	/** Whether a block is within this range of its centre and one to look at from these feet. */
	private Predicate<BlockPos> inReach(BlockPos feet, BlockPos centre, double radius, int up) {
		int r = (int) Math.min(Math.ceil(radius), PLACE_SEARCH);
		return pos -> Math.abs(pos.getX() - feet.getX()) <= r && Math.abs(pos.getZ() - feet.getZ()) <= r
				&& (actions == null || actions.available(pos))
				&& pos.distSqr(centre) <= radius * radius && (pos.getY() - feet.getY() >= -PLACE_LAYERS
						&& pos.getY() - feet.getY() <= Math.max(PLACE_LAYERS, up) || onGround(pos));
	}

	/** Whether an animal could stand here: nearly every block above or inside a hill is out, at a look or two each. */
	private boolean onGround(BlockPos feet) {
		Level level = mob.level();
		return !level.getBlockState(feet).isCollisionShapeFullBlock(level, feet)
				&& !level.getBlockState(feet.below()).getCollisionShape(level, feet.below()).isEmpty();
	}

	/**
	 * One path request per walk, a second where the first ends short within its range, as behind a wall. Give up blocked walks and pause between them. It walks to any ground the site
	 * lets it stroll on near its home, whatever it eats: it is not looking for food. Where the site keeps strolls level,
	 * it may only leave ground it would not stroll on, as a roost, for some one block lower: a way down alone would lead
	 * it downhill for good (#385). Where the site lets them climb, they lead up as readily as down ({@link #slopeAt}).
	 * Outside its wander's time of day it stays where it is (#447), unless it is {@link #seeking}.
	 */
	private void wander(Phase now) {
		nextWalk = random.nextInt(3, 7) * SECOND;
		GroundPlan.Wander walk = plan.wanderIn(seasons.apply(mob.blockPosition()));
		stroll = walk;
		if (walk == plan.wander() && roaming) {
			// The season of its walk is over: where it got to is home now.
			spawn = mob.blockPosition();
		}
		roaming = walk != plan.wander();
		if (walk == plan.wander() && !seeking && !plan.wanders(now)) {
			reason = "not its time to " + walk.name();
			return;
		}
		// The bank is a block above the bottom it wades on.
		BlockPos feet = mob.isInWater() ? mob.blockPosition().above() : mob.blockPosition();
		// A seasonal walk keeps its range of where it set out; its food and places are searched from where it is.
		BlockPos home = roaming ? spawn : home();
		if (walk.home().place() != null
				&& (feet.distSqr(home) > walk.radius() * walk.radius() || hungryBeyondItsFeed(now, feet))) {
			goHome(home, walk);
			return;
		}
		double away = Math.sqrt(feet.distSqr(home));
		if (away <= walk.radius()) {
			homeTries = 0;
			homeward = Double.POSITIVE_INFINITY;
		} else if (cutOff(home, "where it started")) {
			return;
		}
		// Driven off beyond its range, any stroll that brings it nearer its home will do.
		double reach = Math.max(walk.radius(), away);
		int height = site.strollHeight();
		boolean mayStepDown = height == 0 && !site.walkable(mob.level(), feet);
		boolean endedShort = false;
		for (int i = 0; i < 2 * STROLL_TRIES; i++) {
			// Natural ground first; with none, whatever carries it.
			Predicate<BlockPos> ground = i < STROLL_TRIES ? at -> site.walkable(mob.level(), at)
					: at -> site.carries(mob.level(), feet, at);
			BlockPos target = feet.offset(random.nextInt(-5, 6), 0, random.nextInt(-5, 6));
			if (actions != null && !actions.available(target)) {
				continue;
			}
			BlockPos lower = target.below();
			if (height > 0) {
				target = slopeAt(target, height, ground);
			} else if (mayStepDown && !ground.test(target)
					&& !mob.level().getBlockState(lower).isCollisionShapeFullBlock(mob.level(), lower)) {
				target = lower;
			}
			if (target == null || target.distSqr(feet) < 4 || target.distSqr(home) > reach * reach
					|| !ground.test(target)) {
				continue;
			}
			Path path = mob.getNavigation().createPath(target.getX() + 0.5, target.getY(), target.getZ() + 0.5, 1);
			if (!endedShort && away <= walk.radius() && path != null && !path.canReach()) {
				endedShort = true;
				continue;
			}
			if (height > 0 && drops(path) && ++dropsRefused <= DROP_TRIES) {
				// No walk yet, so none that brought it no nearer its home.
				homeTries = Math.max(0, homeTries - 1);
				reason = "only a drop leads on";
				return;
			}
			dropsRefused = 0;
			if (mob.getNavigation().moveTo(path, mob.speedModifier(walk.speed() * (seeking ? SEEKS : 1)))) {
				walkLeft = 15 * SECOND;
				reason = "wandering";
			} else {
				reason = "no path to wander there";
			}
			return;
		}
		reason = "no ground near to wander to";
		leaveShallows();
	}

	/**
	 * The feet in this column that a stroll may lead to, nearest its own height; null with none. Whether it looks above
	 * or below first is even, so an overhang or a cave draws it neither way.
	 */
	private @Nullable BlockPos slopeAt(BlockPos column, int height, Predicate<BlockPos> ground) {
		int first = random.nextBoolean() ? 1 : -1;
		for (int i = 0; i <= 2 * height; i++) {
			BlockPos feet = column.above((i + 1) / 2 * (i % 2 == 0 ? -first : first));
			if (ground.test(feet)
					&& !mob.level().getBlockState(feet).isCollisionShapeFullBlock(mob.level(), feet)) {
				return feet;
			}
		}
		return null;
	}

	/** Whether this path has a step down of more than the one block it could jump back up. */
	private static boolean drops(@Nullable Path path) {
		for (int i = 1; path != null && i < path.getNodeCount(); i++) {
			if (path.getNode(i - 1).y - path.getNode(i).y > 1) {
				return true;
			}
		}
		return false;
	}

	/**
	 * Asked before each walk back: once {@link #PLACE_TRIES} of them brought it no nearer, its home is where it stands.
	 * Its food and places are searched from its home, so one cut off from it would find neither again.
	 */
	private boolean cutOff(BlockPos home, String to) {
		double left = Math.sqrt(mob.blockPosition().distSqr(home));
		if (left < homeward - 1) {
			homeward = left;
			homeTries = 0;
			return false;
		}
		if (++homeTries <= PLACE_TRIES) {
			return false;
		}
		homeTries = 0;
		homeward = Double.POSITIVE_INFINITY;
		homePlace = null;
		spawn = mob.blockPosition();
		reason = "cannot get back to " + to + ", settles here";
		return true;
	}

	/** Whether it is hungry for a feed it may not take this far from home, though it is within its wander's range. */
	private boolean hungryBeyondItsFeed(Phase now, BlockPos feet) {
		return plan.feedFor(hunger, now, seasons.apply(feet), f -> due(f) && f.range() > 0
				&& feet.distSqr(home()) > f.range() * f.range()) != null;
	}

	/** Beyond its wander's range, or its feed's when hungry, it heads back. A path that ends short still brings it nearer. */
	private void goHome(BlockPos home, GroundPlan.Wander walk) {
		String to = homePlace != null ? "its " + walk.home().place() : "where it started";
		if (cutOff(home, to)) {
			return;
		}
		if (mob.getNavigation().moveTo(home.getX() + 0.5, home.getY(), home.getZ() + 0.5,
				mob.speedModifier(walk.speed()))) {
			walkLeft = 15 * SECOND;
			reason = "going back to " + to;
		} else {
			reason = "no path back to " + to;
		}
	}
}
