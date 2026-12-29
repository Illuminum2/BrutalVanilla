package brutalvanilla.kit;

import brutalvanilla.kit.HuntRoutine.Carry;
import brutalvanilla.kit.HuntRoutine.Hunt;
import brutalvanilla.kit.HuntRoutine.Next;
import brutalvanilla.kit.HuntRoutine.Now;
import brutalvanilla.kit.HuntRoutine.Phase;
import brutalvanilla.kit.HuntRoutine.Prey;
import brutalvanilla.kit.HuntRoutine.Profile;
import brutalvanilla.kit.HuntRoutine.Progress;
import brutalvanilla.kit.HuntRoutine.Stalk;
import brutalvanilla.kit.PredatorFeedDriver.Seen;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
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
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Server-side, one hunter that takes its prey from the water (#450, #448): the crocodile, the orca and the great white
 * shark. Its {@link HuntRoutine} is the ground hunter's; this driver swims. It starts a hunt only from the water, swims at its chase gait at prey its diet
 * takes in its water zones, kills it with its finish's {@code hit} mark as the game's own melee hit, rolls the kill
 * where its {@link Roll} says (the death roll) and eats it through {@link PredatorFeedDriver}, in bites where the clip
 * has no loop to hold. A hunt whose prey it takes by {@link HuntRoutine.How#STRIKE} (the pike's) lurks instead: it
 * glides to within its {@code strike_within}, holds the stalk's clip still and strikes once its way in is over and the
 * prey is that near, swallowing what it kills. A miss or the hold's end gives the hunt up. In water it keeps afloat at the surface as {@link SwimDriver} does, and one whose zones take in
 * {@code deep} goes down to prey and kill below it, one that takes prey by {@link HuntRoutine.How#PURSUIT} (the seal, the
 * otter) to its prey; out of it the ground move control walks it at its {@code landSpeed}.
 *
 * <p>It owns the animal only while {@link #active()}. The caller ticks it every tick in which nothing more urgent runs,
 * and calls {@link #stop} when a threat or another drive takes over. A hit ends a hunt or a meal by itself. The animal
 * needs an {@code ATTACK_DAMAGE} attribute, and its owner must pass the marks of its clips to {@link #mark}.
 *
 * <p>{@link #kill()} is its kill where that lies, and a {@link Carcass} what is seen of it ({@link Remains}), in its jaws while it
 * rolls, carries or swallows it. The kill is saved with the animal ({@link #saved}). A
 * hunt its plan hunts together (the orca's) is a {@link GroupHunt}: a member joins the prey a mate in sight hunts, and
 * eats from the kill that mate makes. Deferred, as {@link HuntDriver}: signals but its chase's noise. shortcut: it swims
 * straight at its prey without a path (to its kill, and with it to a place, it finds its way round), and up or down at {@link SwimDriver}'s 2 blocks per second whatever its gait, so
 * a hunt that does not close in, as on prey far below, ends by its time or its {@code chase_max}.
 */
public final class WaterHuntDriver {
	/**
	 * How one species hunts from the water, as {@code tools/water_hunt_plan.py} compiles it.
	 *
	 * @param roll      its roll of the kill before it eats, null for none
	 * @param landSpeed blocks per second it walks on land to its kill, 0 for one that never leaves the water
	 * @param gills     it loses no breath under water while it hunts (a fish)
	 * @param comes     how it comes to another's kill in the water, null for one that eats no carrion
	 */
	public record Plan(HuntRoutine routine, @Nullable Roll roll, float landSpeed, boolean gills,
			FoodSignal.@Nullable Comes comes) {
		public Plan(HuntRoutine routine, @Nullable Roll roll, float landSpeed, boolean gills) {
			this(routine, roll, landSpeed, gills, null);
		}

		public Plan(HuntRoutine routine, @Nullable Roll roll, float landSpeed) {
			this(routine, roll, landSpeed, false);
		}

		public Plan with(FoodSignal.Comes comes) {
			return new Plan(routine, roll, landSpeed, gills, comes);
		}
	}

	/** A one-shot clip it plays over its kill before eating, when it is in one of these zones (the death roll). */
	public record Roll(String behaviour, String clip, Set<String> zones) {}

	private static final int THINK = 10;
	private static final int SECOND = 20;
	/** As {@link HuntDriver}: ticks it leaves prey alone after giving it up, and ticks it does nothing after a hit. */
	private static final int AVOID = 30 * SECOND, SHAKEN = 3 * SECOND;
	/** Straight walks to its kill on land, and ticks it swims for it, before it leaves it as out of reach. */
	private static final int KILL_TRIES = 3, KILL_SWIM = 10 * SECOND;
	/** Ticks of its way to the place for its kill: as {@link HuntDriver}. */
	private static final int CARRY_TIME = 30 * SECOND;
	/** Provisional: ticks it gets no further with its kill before it takes another place, none this near to the one it left. */
	private static final int STUCK = 5 * SECOND, SAME_PLACE = 3;
	/** Blocks from the place's centre that count as there. */
	private static final double PLACED = 0.5;
	/** The horizontal blocks to its kill at which a short one stops, as {@link SwimDriver}'s; a long one see {@link #ahead}. */
	private static final double AT_KILL = 0.6;
	/** Provisional: blocks per second a long one drifts back from a kill it floats over. */
	private static final double BACKWARDS = 2;
	/** Provisional: blocks its last blow throws its prey on, from as far as it strikes. */
	private static final double THROWN = 0.75;
	/** How near a block must be before its body to stop it. */
	private static final double TOUCH = 0.05;
	/**
	 * Blocks above its sunk kill to which a hunter that does not go {@code deep} goes down: no deeper than it must, which
	 * at {@link #AT_KILL} is just within {@link PredatorFeed#AT_FOOD}.
	 */
	private static final double OVER_KILL = 1.3;
	/** Blocks to a turn of its way round at which it takes the next, ticks between two looks for one, and after a vain one. */
	private static final double AT_TURN = 0.3;
	private static final int LOOK_ROUND = SECOND, NO_WAY = 10 * SECOND;
	/** Blocks round a place ashore in which it looks for the water nearest to it. */
	private static final int SHORE = 6;
	/** Blocks a chase is heard (style/signals.toml, noise). */
	private static final double NOISE_RANGE = 8;
	private static final String HIT = "hit", SHALLOWS = "shallows";

	private final Plan plan;
	private final HuntRoutine routine;
	private final AnimatedMob mob;
	private final Function<LivingEntity, @Nullable Profile> profiles;
	private final Random random;
	private final PredatorFeedDriver meal;
	private final GroundSite site;
	private @Nullable Phase phase;
	private @Nullable LivingEntity prey;
	private boolean killed;
	private boolean playing;
	private double chased;
	private Vec3 last = Vec3.ZERO;
	private int began;
	/** Its way up a bank above the water, with its kill or to one. */
	private final SwimDriver.Edge edge = new SwimDriver.Edge();
	private int limit;
	private final ShutOut shutOut = new ShutOut();
	/** The tick it began to lurk beside its prey. */
	private int lurkFrom;
	private @Nullable Seen kill;
	private final Remains body;
	private int killTries;
	/** How far from its middle it still eats this kill where a shore or shelf keeps it from it: as far as its last blow throws it. */
	private double shoreReach = PredatorFeed.AT_FOOD;
	/** Meals it ate from this kill, and the kill it left and may come back to: as {@link HuntDriver}. */
	private int meals;
	private @Nullable Seen left;
	/** Ticks its meal at this kill still takes: a meal broken off, as to breathe, goes on with the rest. */
	private int eatLeft;
	/** The tick it began to swim to its kill, -1 while it does not. */
	private int swimFrom = -1;
	/** The turns of its way round what stopped it, to its kill or with it, where that leads, and the tick it may look again. */
	private final ArrayDeque<Vec3> way = new ArrayDeque<>();
	private Vec3 wayTo = Vec3.ZERO;
	private int nextWay;
	/** When it may next look for a way on land: apart from {@link #nextWay}, which a bump at the shore puts off for long. */
	private int nextPath;
	/** Whether it chose where to eat this kill, the place it carries it to, and the tick it sets it down at the latest. */
	private boolean decided;
	private @Nullable BlockPos destination;
	/** Its search for that place, spread over ticks. */
	private @Nullable PlaceSearch carries;
	private int carryUntil;
	/** Where it last got on with its kill, the ticks it has carried it since, and the places it could not get to with it. */
	private Vec3 gotTo = Vec3.ZERO;
	private int gotNowhere;
	private final List<BlockPos> inVain = new ArrayList<>();
	/** Whether it has rolled its kill, and whether its roll plays now. */
	private boolean rolled;
	private boolean rolling;
	/** Whether its kill is another's that drew it ({@link FoodSignal}), and not its own until it drove that one off. */
	private boolean drawn;
	private final Map<Integer, Integer> avoid = new HashMap<>();
	private int nextLook;
	/** Whether it takes what stands on the bank ({@link WaterEdge}), and the tick it was last in the water. */
	private final boolean takesAtEdge;
	private int wetAt = Integer.MIN_VALUE / 2;
	/** Where it lies in wait for what stands on land, looked for again from this tick, and where it drags its kill to. */
	private @Nullable Vec3 ambush;
	/** Whom it lies in wait for: low in the water it need not see it over the bank all the time. */
	private @Nullable LivingEntity lurksFor;
	private int nextAmbush;
	/** The age until which its jaws hold what it bit on the bank, and the water it pulls that to. */
	private int heldUntil;
	private @Nullable Vec3 pullTo;
	private @Nullable Vec3 haulTo;
	/** Whether it has set out with this kill once: what then drifts off again it eats where it is. */
	private boolean hauled;
	private String reason = "settling";

	/** @param profiles what a diet asks of an animal; null for one that is nobody's prey */
	public WaterHuntDriver(Plan plan, AnimatedMob mob, Function<LivingEntity, @Nullable Profile> profiles, long seed) {
		this(plan, mob, profiles, seed, GroundSite.GRASS);
	}

	/** @param site the marked places a kill is carried to; the default knows none, so it eats where it killed */
	public WaterHuntDriver(Plan plan, AnimatedMob mob, Function<LivingEntity, @Nullable Profile> profiles, long seed,
			GroundSite site) {
		this.site = site;
		this.plan = plan;
		routine = plan.routine();
		this.mob = mob;
		takesAtEdge = plan.landSpeed() > 0 && routine.hunt().diet().stream()
				.anyMatch(diet -> diet.how() == HuntRoutine.How.AMBUSH && diet.where().containsKey(SHALLOWS));
		body = new Remains(mob);
		this.profiles = profiles;
		random = new Random(seed);
		meal = new PredatorFeedDriver(new PredatorFeed(null, swallows() ? "" : routine.eatKill().name()),
				behaviour -> eatLeft);
		// Calm, it is not wary of at all: one that lies in wait is not to be noticed. Nor is a lurker's strike a charge,
		// or it would lose its surprise; nor is a burst, until it breaks out of the water, to what does not look its way.
		mob.showHunt(other -> phase == Phase.STALK && takes(other), other -> !routine.waits()
				&& !(bursts() && mob.isInWater() && !sees(other, mob)) && (phase == Phase.POUNCE || phase == Phase.CHASE || phase == Phase.FINISH) && takes(other),
				other -> false, other -> takes(other) || mob.isInWater() && takesOnceAtEdge(other),
				routine.takesIn());
	}

	/** Whether it hunts, or is at its kill: then it owns the animal's moves and actions. */
	public boolean active() {
		return phase != null || kill != null;
	}

	boolean carrying() {
		return destination != null;
	}

	/** Its hunt's phase, null without a hunt under way. */
	public @Nullable Phase phase() {
		return phase;
	}

	/** Its kill as others sense it, its hunter away from the one it left and may return to; null with none. */
	public @Nullable Seen kill() {
		if (drawn && meal.phase() == PredatorFeedDriver.Phase.EATING) {
			return kill;
		}
		if ((kill == null || drawn) && left != null) {
			return new Seen(left.id(), left.x(), left.y(), left.z(), left.zone(), left.own(), false);
		}
		return drawn ? null : kill;
	}

	/** Its kill to save with the animal, null without one. */
	public Needs.@Nullable Kill saved() {
		boolean atIt = kill != null && !drawn;
		Seen at = atIt ? kill : left;
		return at == null ? null : new Needs.Kill(at.x(), at.y(), at.z(), at.zone(), meals, atIt);
	}

	/** Takes up a saved kill as {@link HuntDriver#restore} does; it does not roll it again. */
	public void restore(Needs.Kill saved) {
		if (active()) {
			return;
		}
		var at = new Seen(mob.getId(), saved.x(), saved.y(), saved.z(), saved.zone(), true, saved.atIt());
		kill = saved.atIt() ? at : null;
		left = saved.atIt() ? null : at;
		killTries = 0;
		shoreReach = PredatorFeed.AT_FOOD;
		eatLeft = routine.eatKill() == null ? 0 : routine.eatKill().hold().sample(random);
		rolled = true;
		decided = true;
		meals = saved.meals();
	}

	public String behaviour() {
		if (phase != null) {
			return routine.hunt().behaviour();
		}
		if (kill == null) {
			return "idle";
		}
		return rolling ? plan.roll().behaviour() : carrying() ? routine.carry().behaviour() : routine.eatKill().name();
	}

	public String reason() {
		return reason;
	}

	/** The gait it moves in, {@code stand} when it does not. */
	public String gait() {
		if (carrying() && mob.isInWater()) {
			return routine.carry().gait().name();
		}
		return phase == Phase.STALK || phase == Phase.CHASE || phase == Phase.FINISH && routine.hunt().finishOnTheRun()
				? routine.hunt().chase().gait().name() : "stand";
	}

	/** Breaks off its hunt or meal; its kill stays its own while it keeps near it. */
	public void stop(String why) {
		if (!active()) {
			return;
		}
		reason = why;
		swimFrom = -1;
		way.clear();
		if (phase == null && destination == null && !playing && !rolling
				&& meal.phase() == PredatorFeedDriver.Phase.IDLE) {
			// Only its kill is left: whoever stopped it moves it now, and may stop it again each tick.
			return;
		}
		// Broken off, as for breath, it leaves that prey a while: else its hunt's time and chase would start anew on it.
		if (prey != null && prey.isAlive()) {
			avoid.put(prey.getId(), mob.tickCount + AVOID);
		}
		if (destination != null) {
			// Broken off on the way, its kill lies where it dropped it, still its own.
			setDown("dropped its kill: " + why);
		}
		if (haulTo != null) {
			haulTo = null;
			body.letGo();
		}
		if (rolling) {
			body.letGo();
		}
		boolean acted = playing || rolling || meal.phase() == PredatorFeedDriver.Phase.EATING;
		phase = null;
		prey = null;
		mob.setTarget(null);
		playing = false;
		rolling = false;
		meal.stop();
		halt();
		if (acted) {
			mob.hurry(MobAnimation.DEFAULT_HURRY);
		}
	}

	/** Leaves its kill, or the one it might have come back to, to a heavier animal, and does not hunt for a moment. */
	void giveWay(String why) {
		left = null;
		if (kill != null) {
			stop(why);
			leaveKill(why);
			nextLook = mob.tickCount + SHAKEN;
		}
	}

	/**
	 * Another warns it, and it would give way: as {@link HuntDriver#warnedOff}, it gives up a stalk or a lurk and leaves
	 * that animal alone for a while. False when it goes on: it is past those, at its kill, or in sight of the group it
	 * hunts with (the owner on #385).
	 */
	boolean warnedOff(AnimatedMob by) {
		boolean lurks = phase == Phase.POUNCE && routine.waits();
		if (kill != null || phase != null && phase != Phase.STALK && !lurks || !mates().isEmpty()) {
			return false;
		}
		stop("warned off");
		avoid.put(by.getId(), mob.tickCount + AVOID);
		nextLook = mob.tickCount + SHAKEN;
		return true;
	}

	/** A mark of the animal's clip: its finish's {@code hit} lands on prey still within reach. */
	public void mark(String mark) {
		LivingEntity target = prey;
		if (mark.equals(HIT) && phase == Phase.FINISH && target != null && target.isAlive()
				&& mob.distanceTo(target) <= mob.reach(target) + 1 && mob.hasLineOfSight(target)) {
			shutOut.strikes(target);
			boolean hurt = mob.doHurtTarget((ServerLevel) mob.level(), target);
			killed = !target.isAlive();
			if (killed) {
				Carcass.of(target);
			} else if (hurt) {
				seize(target);
			}
		}
	}

	/**
	 * Its jaws close on prey on the bank that is not too heavy to hold; each bite after that holds it anew. A player it
	 * only bites: the server cannot pull one.
	 */
	private void seize(LivingEntity target) {
		if (heldUntil == 0) {
			Prey seen = bursts() && !(target instanceof Player) ? sense(target) : null;
			if (seen == null || seen.profile().mass() > HuntDriver.HOLDS * routine.hunt().mass()) {
				return;
			}
			pullTo = WaterEdge.nearest(mob, target.blockPosition(), routine.takesIn());
		}
		heldUntil = mob.tickCount + HuntDriver.HOLD;
	}

	/** Whether it still has it in its jaws: knocked or carried off, it is out of them for good. */
	private boolean holds(LivingEntity target) {
		if (mob.tickCount >= heldUntil || mob.distanceTo(target) > mob.reach(target) + 1) {
			heldUntil = 0;
		}
		return heldUntil > 0 && target.isAlive();
	}

	/** One tick backwards into the water with the prey in its jaws. */
	private void pull(LivingEntity target) {
		mob.stopMove();
		Vec3 flat = pullTo == null ? Vec3.ZERO : pullTo.subtract(mob.position()).multiply(1, 0, 1);
		Vec3 step = flat.normalize().scale(Math.min(flat.length(), WaterEdge.DRAGS / SECOND));
		mob.setDeltaMovement(step.x, mob.getDeltaMovement().y, step.z);
		target.move(MoverType.SELF, step);
		target.makeStuckInBlock(Blocks.COBWEB.defaultBlockState(), HuntDriver.DRAG);
	}

	/** One tick at this hunger (0 to 1); returns the hunger to keep, which falls while it eats its kill. */
	public double tick(double hunger) {
		if (active() && mob.getLastHurtByMob() != null && mob.getLastHurtByMobTimestamp() >= mob.tickCount - 1) {
			stop("hit by " + name(mob.getLastHurtByMob()));
			nextLook = mob.tickCount + SHAKEN;
		}
		if (left != null) {
			left = body.lying(left, false, this::zoneOf);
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
			// shortcut: one swallowed catch ends all its hunger, as StrikeFeed's does.
			if (swallows() && phase == null && killed) {
				return 0;
			}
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
		List<Prey> sensed = hunger > hunt.hungerAbove()
				? sensed(hunt.within()).stream().filter(p -> !avoid.containsKey(p.id())).toList() : List.of();
		var decision = GroupHunt.choose(routine.of(mob), new Now(hunger, Double.POSITIVE_INFINITY, sensed), mates());
		reason = decision.reason();
		if (decision.prey() == null) {
			returnToKill(hunger);
			if (kill == null) {
				comeToKill(hunger);
			}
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
		shutOut.reset();
		halt();
	}

	/** Back to the kill it left, hungry again and within its hunt's reach. */
	private void returnToKill(double hunger) {
		Seen remains = left;
		if (remains != null && KillCarry.returns(meals, routine.returns(), hunger, routine.hunt().hungerAbove(),
				new Vec3(remains.x(), remains.y(), remains.z()).distanceTo(mob.position()), routine.hunt().within())) {
			kill = remains;
			left = null;
			killTries = 0;
			eatLeft = routine.eatKill().hold().sample(random);
			reason = "hungry again, going back to its kill";
		}
	}

	/** To the nearest kill of another in the water that it may eat from, when it finds no prey and has none of its own near. */
	private void comeToKill(double hunger) {
		if (plan.comes() == null || hunger <= routine.hunt().hungerAbove()) {
			return;
		}
		double range = plan.comes().signal().range();
		holders().stream().map(AnimatedMob::sunkKill)
				.filter(k -> distance(k) <= range && routine.hunt().zones().contains(k.zone())
						&& !avoid.containsKey(k.id()) && open(k.id(), false))
				.min(Comparator.comparingDouble(this::distance)).ifPresent(k -> {
					kill = new Seen(k.id(), k.x(), k.y(), k.z(), k.zone(), true, true);
					drawn = true;
					body.drawnTo(k.id());
					killTries = 0;
					shoreReach = PredatorFeed.AT_FOOD;
					eatLeft = routine.eatKill().hold().sample(random);
					// It rolls and carries only what it killed itself.
					rolled = true;
					decided = true;
					reason = "drawn to another's kill";
				});
	}

	/** The animals round it that have a kill in the water, within the signal's range of it or of the kill it goes to. */
	private List<AnimatedMob> holders() {
		return mob.level().getEntitiesOfClass(AnimatedMob.class,
				mob.getBoundingBox().inflate(2 * plan.comes().signal().range()),
				o -> o != mob && o.isAlive() && o.sunkKill() != null);
	}

	/**
	 * Whether this kill is there and nobody at it keeps this one away. One it goes for already it does not lose out of
	 * sight, as on land.
	 */
	private boolean open(int id, boolean follows) {
		boolean open = false;
		for (AnimatedMob other : holders()) {
			Seen its = other.sunkKill();
			if (its.id() != id) {
				continue;
			}
			if (its.hunterAtIt()) {
				switch (FoodSignal.answer(plan.comes(), follows ? 0 : mob.distanceTo(other),
						follows || mob.hasLineOfSight(other), heavierThan(other))) {
					case UNAWARE -> {
						continue;
					}
					case STAYS_AWAY -> {
						return false;
					}
					case COMES -> { }
				}
			}
			open = true;
		}
		return open;
	}

	/** Near the kill that drew it: whoever is at it leaves it when this one is heavier than all of them, and it is its own. */
	private void take(Seen at) {
		if (distance(at) > FoodSignal.GIVES_WAY) {
			return;
		}
		List<AnimatedMob> there = holders().stream().filter(o -> o.sunkKill().id() == at.id()).toList();
		if (there.isEmpty() || there.stream().anyMatch(o -> o.sunkKill().hunterAtIt() && !heavierThan(o))) {
			return;
		}
		drawn = false;
		meals = 0;
		left = null;
		there.forEach(o -> o.giveWay(mob));
	}

	/** By the masses their plans give their forms; false when one is not known. */
	private boolean heavierThan(AnimatedMob other) {
		Profile own = profiles.apply(mob);
		Profile its = profiles.apply(other);
		return own != null && its != null && own.mass() > its.mass();
	}

	private double distance(Seen at) {
		return new Vec3(at.x(), at.y(), at.z()).distanceTo(mob.position());
	}

	/** Whether it is hungry enough to hunt and its diet takes this animal where it is, unless it just gave it up. */
	boolean wants(LivingEntity other, double hunger) {
		Prey seen = hunger > routine.hunt().hungerAbove() && mob.canAttack(other) ? sense(other) : null;
		return seen != null && routine.of(mob).refuses(seen) == null && avoid.getOrDefault(other.getId(), 0) <= mob.tickCount;
	}

	/** Whether prey its diet takes is this near, as a feed's {@code not prey_within} asks. */
	public boolean preyWithin(double blocks) {
		return sensed(blocks).stream().anyMatch(p -> routine.of(mob).refuses(p) == null);
	}

	/** Whether its diet allows this animal as prey where it is, as {@link HuntDriver#takes}. */
	boolean takes(LivingEntity other) {
		Prey seen = sense(other);
		return seen != null && routine.of(mob).refuses(seen) == null;
	}

	private List<Prey> sensed(double within) {
		List<Prey> sensed = new ArrayList<>();
		for (LivingEntity other : near(within)) {
			Prey seen = mob.canAttack(other) ? sense(other) : null;
			if (seen != null && mob.hasLineOfSight(other)) {
				sensed.add(seen);
			}
		}
		return sensed;
	}

	private void hunt() {
		LivingEntity target = prey;
		Hunt hunt = routine.hunt();
		chased += Math.hypot(mob.getX() - last.x, mob.getZ() - last.z);
		last = mob.position();
		playing &= mob.action() != null || mob.hasWaiting();
		Prey seen = target.isAlive() ? sense(target) : null;
		if (phase == Phase.POUNCE && routine.waits()) {
			lurk(target, seen);
			return;
		}
		boolean holds = holds(target);
		if (holds) {
			// What it has in its jaws it does not let go because its hunt has taken long.
			began++;
		}
		// A lurker strikes from its strike_within, which is further than its side.
		// The burst at prey on the bank is its strike: the jaws shut as it arrives, not some time after it.
		double strikes = routine.waits() ? hunt.stalk().strikeWithin() : bursts() ? WaterEdge.LUNGE : mob.reach(target);
		boolean inReach = mob.distanceTo(target) <= strikes && mob.hasLineOfSight(target);
		Next next = routine.next(new Progress(phase, seen != null && !target.isRemoved(), killed, false,
				shutOut.refuses() != null ? shutOut.refuses() : seen == null ? null : routine.of(mob).refuses(seen),
				mob.distanceTo(target), inReach, playing, chased,
				mob.tickCount - began, limit));
		// It does not swim after what its strike missed.
		if (routine.waits() && next.phase() == Phase.CHASE) {
			next = new Next(Phase.GIVEN_UP, "missed its strike");
		}
		if (next.reason() != null) {
			reason = next.reason() + (next.phase() == Phase.GIVEN_UP ? ": gave up the " + name(target) : "");
		}
		phase = next.phase();
		switch (phase) {
			case STALK, CHASE -> {
				go(target.position(), hunt.chase().gait().speed(), mob.reach(target) - 0.5);
				if (routine.noisy() && mob.thinks()) {
					near(NOISE_RANGE).forEach(o -> {
						if (o instanceof AnimatedMob other) {
							other.hear(GroundRoutine.NOISE, mob);
						}
					});
				}
			}
			case POUNCE -> {
				if (routine.waits()) {
					halt();
					face(target.position());
					mob.start(hunt.stalk().strike());
					playing = true;
					lurkFrom = mob.tickCount;
				} else if (!playing) {
					strike(target, hunt.stalk().strike());
				}
				go(target.position(), 0, 0);
			}
			case FINISH -> {
				if (!playing) {
					strike(target, hunt.finish());
				}
				if (hunt.finishOnTheRun() && !inReach || bursts() && mob.distanceTo(target) > mob.reach(target)) {
					go(target.position(), hunt.chase().gait().speed(), mob.reach(target) - 0.5);
				} else {
					go(target.position(), 0, 0);
				}
			}
			case KILLED -> {
				endHunt();
				Entity lies = body.take(target);
				if (swallows()) {
					body.hold();
					body.eatenUp();
				} else {
					newKill(lies == null ? target : lies, false);
				}
			}
			case GIVEN_UP -> {
				Entity lies = hunt.group() && !target.isAlive() ? body.take(target) : null;
				if (lies != null) {
					// A mate made the kill: one kill, and the group eats from it. Only that mate rolls or carries it.
					endHunt();
					newKill(lies, true);
				} else {
					giveUp(target);
				}
			}
		}
		if (holds && (phase == Phase.CHASE || phase == Phase.FINISH)) {
			pull(target);
		}
	}

	/** A kill just made; one of a mate's it eats where it lies. */
	private void newKill(Entity dead, boolean mates) {
		kill = at(dead);
		haulTo = null;
		hauled = false;
		killTries = 0;
		shoreReach = Math.max(PredatorFeed.AT_FOOD, mob.reach(dead) + THROWN);
		eatLeft = routine.eatKill().hold().sample(random);
		rolled = mates;
		rolling = false;
		decided = mates;
		carries = null;
		meals = 0;
		left = null;
	}

	private void giveUp(LivingEntity target) {
		avoid.put(target.getId(), mob.tickCount + AVOID);
		endHunt();
	}

	private void endHunt() {
		phase = null;
		heldUntil = 0;
		prey = null;
		mob.setTarget(null);
		playing = false;
		halt();
	}

	/** Dead still beside its prey: it strikes once its wait's way in is over and the prey is near enough. */
	private void lurk(LivingEntity target, @Nullable Prey seen) {
		Stalk stalk = routine.hunt().stalk();
		String over = seen == null ? "prey gone" : routine.of(mob).refuses(seen) != null ? routine.of(mob).refuses(seen)
				: mob.tickCount - began >= limit ? "lurked for " + limit / SECOND + " s"
				: !playing ? "its wait was cut short" : null;
		if (over != null) {
			reason = over + ": gave up the " + name(target);
			mob.cut();
			giveUp(target);
			return;
		}
		go(null, 0, 0);
		float wayIn = mob.rig().clip(stalk.strike()).loopStart();
		if (mob.tickCount - lurkFrom >= wayIn * SECOND && mob.distanceTo(target) <= stalk.strikeWithin()
				&& mob.hasLineOfSight(target)) {
			reason = "strikes";
			mob.cut();
			strike(target, routine.hunt().finish());
			phase = Phase.FINISH;
		} else {
			reason = "lurks";
		}
	}

	/** Whether what it hunts stands on the bank, to be taken by a burst over the edge. */
	private boolean bursts() {
		return takesAtEdge && prey != null && !prey.isInWater();
	}

	/** Whether that one has its head up and this one in its field of view: it sees the burst in the water already. */
	private static boolean sees(LivingEntity other, AnimatedMob mob) {
		return other instanceof AnimatedMob animal && animal.headTowards(mob, HuntDriver.SEES);
	}

	private boolean swallows() {
		return routine.eatKill() == null;
	}

	private void strike(LivingEntity target, String clip) {
		if (bursts() && mob.isInWater() && target instanceof AnimatedMob animal) {
			animal.rushedFromWater(mob);
		}
		face(target.position());
		mob.play(clip);
		playing = true;
	}

	private @Nullable Prey sense(LivingEntity other) {
		Profile profile = profiles.apply(other);
		if (profile == null) {
			return null;
		}
		String zone = zoneOf(other);
		double distance = mob.distanceTo(other);
		if (takesAtEdge && zone.equals(GroundSite.GROUND) && (phase != null || distance <= WaterEdge.LUNGE) && WaterEdge.at(other)) {
			zone = SHALLOWS;
		}
		return new Prey(other.getId(), profile, zone, distance);
	}

	/** How hungry it is before it hunts. */
	double hungerAbove() {
		return routine.hunt().hungerAbove();
	}

	/**
	 * Where it lies in wait while it is hungry: the water nearest to the nearest animal in sight on land that it would take
	 * at the edge; null with none.
	 */
	@Nullable Vec3 ambush(double hunger, Set<String> zones) {
		if (!takesAtEdge || active() || hunger <= routine.hunt().hungerAbove()) {
			return null;
		}
		if (mob.tickCount >= nextAmbush) {
			nextAmbush = mob.tickCount + 3 * SECOND;
			lurksFor = near(WaterEdge.NOTICES).stream().filter(this::wouldTakeAtEdge)
					.min(Comparator.comparingDouble(mob::distanceTo)).orElse(null);
			ambush = lurksFor == null ? null : WaterEdge.nearest(mob, lurksFor.blockPosition(), zones);
		}
		return ambush;
	}

	private boolean wouldTakeAtEdge(LivingEntity other) {
		return mob.canAttack(other) && !avoid.containsKey(other.getId()) && takesOnceAtEdge(other)
				&& (other == lurksFor || mob.hasLineOfSight(other));
	}

	/** Whether this animal on land is prey to it as soon as it comes to the edge. */
	private boolean takesOnceAtEdge(LivingEntity other) {
		Profile profile = takesAtEdge ? profiles.apply(other) : null;
		return profile != null && zoneOf(other).equals(GroundSite.GROUND) && !GroundRoutine.aerial(other)
				&& routine.of(mob).refuses(new Prey(other.getId(), profile, SHALLOWS, mob.distanceTo(other))) == null;
	}

	/**
	 * The zone an animal is in. In a hop with water right under it, as at the surface or below a bank, it is still in that
	 * water; one that flies there is not.
	 */
	private String zoneOf(Entity other) {
		String zone = SwimDriver.zoneAt(mob.level(), other.position(), mob.getBbHeight(), GroundSite.GRASS);
		boolean hops = zone.equals(GroundSite.GROUND) && !other.onGround()
				&& !(other instanceof LivingEntity living && GroundRoutine.aerial(living));
		return hops ? SwimDriver.zoneAt(mob.level(), other.position().subtract(0, 1, 0), mob.getBbHeight(), GroundSite.GRASS)
				: zone;
	}

	/** The members of its group in sight and what each hunts, as {@link HuntDriver}'s; asked only for a group hunt. */
	private List<GroupHunt.Mate> mates() {
		if (!routine.hunt().group()) {
			return List.of();
		}
		return near(routine.hunt().within()).stream()
				.filter(o -> o.getType() == mob.getType() && o instanceof AnimatedMob && mob.hasLineOfSight(o))
				.map(o -> (AnimatedMob) o)
				.map(o -> new GroupHunt.Mate(o.getId(), o.getTarget() == null ? null : o.getTarget().getId(),
						mob.distanceTo(o)))
				.toList();
	}

	private List<LivingEntity> near(double within) {
		return mob.level().getEntitiesOfClass(LivingEntity.class, mob.getBoundingBox().inflate(within),
				o -> o != mob && o.isAlive() && mob.distanceTo(o) <= within);
	}

	// --- Its kill --------------------------------------------------------------------------------------------

	/** Whether it has its kill at its mouth: a long animal in water stops before it, not over it. */
	private boolean atKill(Vec3 kill) {
		return mob.position().distanceTo(kill) <= PredatorFeed.AT_FOOD || mob.isInWater()
				&& kill.subtract(mob.position()).horizontalDistance() <= ahead() && Math.abs(kill.y - mob.getY()) <= PredatorFeed.AT_FOOD;
	}

	/** Whether it floats so far over its kill, as after a bite that travels, that its mouth is past it, with room behind it. */
	private boolean overKill(Vec3 kill) {
		return mob.isInWater() && kill.subtract(mob.position()).horizontalDistance() < ahead() - PLACED
				&& mob.level().noCollision(mob, mob.getBoundingBox()
						.move(Vec3.directionFromRotation(0, mob.getYRot()).scale(-BACKWARDS / SECOND)));
	}

	/** Blocks from its middle to its mouth. */
	private double ahead() {
		return mob.bodyLength() / 2;
	}

	private double eat(Seen at, double hunger) {
		// Also just before its first bite, which may come between two thinks: else it eats beside the one it drives off.
		if (drawn && (mob.thinks()
				|| meal.phase() != PredatorFeedDriver.Phase.EATING && atKill(new Vec3(at.x(), at.y(), at.z())))) {
			if (!open(at.id(), true)) {
				leaveKill("the kill that drew it is gone or a heavier one's");
				return hunger;
			}
			take(at);
		}
		boolean eating = meal.phase() == PredatorFeedDriver.Phase.EATING;
		boolean bites = Float.isNaN(mob.rig().clip(routine.eatKill().clip()).loopStart());
		boolean free = mob.action() == null && !mob.hasWaiting();
		if (rolling && free) {
			rolling = false;
			body.letGo();
		}
		at = kill = body.lying(at, eating, this::zoneOf);
		Vec3 to = new Vec3(at.x(), at.y(), at.z());
		// Down and up again at SwimDriver's speed would take all its breath: it would swim for this kill forever.
		double depth = SwimDriver.surface(mob.level(), to) - to.y;
		if (!plan.gills() && 2 * depth / SwimDriver.CLIMB + SECOND >= mob.getMaxAirSupply()) {
			leaveKill("its kill lies too deep");
			return hunger;
		}
		if (!eating && !free) {
			// Its finish or its roll plays out first.
			go(to, 0, 0);
			return hunger;
		}
		if (eating && !bites && free) {
			leaveKill("its meal was cut short");
			return hunger;
		}
		if (destination != null) {
			carryOn();
			return hunger;
		}
		if (haulTo != null) {
			haul(haulTo);
			return hunger;
		}
		// At it within the feed's reach: a kill on a shelf or a bank may lie where its body cannot float.
		// A bite's travel may carry it past its kill: it swims back between two bites, the meal under way.
		// Its last blow may throw its prey ashore or into the shallows: one that never walks eats it from where it is stopped.
		boolean stopped = plan.landSpeed() <= 0 && mob.isInWater() && mob.horizontalCollision && blocked(to);
		if ((!eating || bites && free) && (stopped ? to.distanceTo(mob.position()) > shoreReach : !atKill(to))) {
			if (to.distanceTo(mob.position()) > (drawn ? 2 * plan.comes().signal().range() : routine.hunt().within())) {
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
				float speed = routine.hunt().chase().gait().speed();
				Vec3 next = round(to, speed);
				go(next, speed, way.isEmpty() ? Math.max(AT_KILL, ahead() - PLACED) : 0);
			} else if (plan.landSpeed() > 0 && edge.over(mob, to, routine.hunt().chase().gait().speed())) {
				return hunger;
			} else if (plan.landSpeed() > 0 && !mob.onGround()) {
				// Its hop ashore: in the air it finds no path, and its swim would carry it on over what lies behind the shore.
				if (!FlightDriver.overWater(mob) && !StraightWay.safe(mob, to)) {
					mob.stopMove();
					mob.setDeltaMovement(0, mob.getDeltaMovement().y, 0);
				}
			} else if (plan.landSpeed() <= 0 || !mob.isMoving() && mob.getNavigation().isDone()
					&& (++killTries > KILL_TRIES || !setsOut(to))) {
				leaveKill("left its kill");
			}
			return hunger;
		}
		if ((!eating || bites && free) && overKill(to)) {
			reason = "backs off its kill";
			face(to);
			Vec3 back = Vec3.directionFromRotation(0, mob.getYRot()).scale(-BACKWARDS / SECOND);
			mob.setDeltaMovement(back.x, mob.getDeltaMovement().y, back.z);
			return hunger;
		}
		swimFrom = -1;
		go(to, 0, 0);
		Roll roll = plan.roll();
		if (!eating && roll != null && !rolled && roll.zones().contains(zone())) {
			rolled = true;
			rolling = true;
			halt();
			face(to);
			mob.play(roll.clip());
			body.hold();
			reason = "rolls its kill";
			return hunger;
		}
		if (!eating && roll != null && !rolled && plan.landSpeed() > 0) {
			// It rolls its kill only in the water, so it takes it there first.
			haulTo = hauled ? null : WaterEdge.nearest(mob, mob.blockPosition(), roll.zones());
			hauled = true;
			rolled = haulTo == null;
			gotNowhere = 0;
			return hunger;
		}
		if (!eating && !decided) {
			if (carries == null || !carries.isFrom(mob.blockPosition(), PlaceSearches.MOVED)) {
				inVain.clear();
				carries = placeSearch();
			}
			if (carries != null) {
				carries.goOn();
				if (!carries.done()) {
					reason = "looks for its " + routine.carry().to().place() + " with its kill";
					return hunger;
				}
			}
			decided = true;
			gotNowhere = 0;
			destination = carries == null ? null : carries.best();
			carries = null;
			if (destination != null) {
				pickUp();
				carryUntil = mob.tickCount + CARRY_TIME;
				return hunger;
			}
		}
		// In bites it is at its kill until the next one.
		Vec3 from = bites && eating || stopped || atKill(to) ? to : mob.position();
		var step = meal.tick(from.x, from.y, from.z, hunger, List.of(at));
		reason = step.reason();
		switch (step.phase()) {
			case EATING -> {
				eatLeft = Math.max(1, eatLeft - 1);
				body.eat(meals, routine.returns(), eatLeft);
				if (!eating) {
					halt();
					killTries = 0;
				}
				if (bites ? free : !eating) {
					face(to);
					if (bites) {
						mob.play(routine.eatKill().clip());
					} else {
						mob.start(routine.eatKill().clip());
					}
				}
			}
			case GOING -> {
				meal.stop();
				mob.release();
			}
			case IDLE -> {
				boolean finished = !drawn && step.behaviour() != null;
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

	/** Its search for the marked place it carries its kill to; null when it eats where it killed. */
	private @Nullable PlaceSearch placeSearch() {
		Carry carry = routine.carry();
		if (carry == null || KillCarry.refuses(carry, site.place(mob.level(), mob.blockPosition()), Double.POSITIVE_INFINITY) != null) {
			return null;
		}
		return KillCarry.search(mob.blockPosition(), routine.hunt().within(), pos -> carry.to().passes(site.place(mob.level(), pos))
						&& inVain.stream().noneMatch(place -> place.closerThan(pos, SAME_PLACE)));
	}

	/**
	 * One tick of the way: straight through the water in the carry's gait, up the shore and on at its walk. The carcass is
	 * where the hunter is, until it is set down at the place. Where it gets no further, as below a step it cannot climb, it
	 * takes another place; with none, or when its time runs out, it sets it down where it is.
	 */
	private void carryOn() {
		gotNowhere++;
		if (gotTo.subtract(mob.position()).horizontalDistance() > 0.5) {
			gotTo = mob.position();
			gotNowhere = 0;
		}
		if (gotNowhere > STUCK && carries == null) {
			inVain.add(destination);
			carries = placeSearch();
		}
		if (carries != null) {
			// It keeps on as it was until it knows of another.
			carries.goOn();
		}
		if (carries == null ? gotNowhere > STUCK : carries.done()) {
			gotNowhere = 0;
			destination = carries == null ? null : carries.best();
			carries = null;
			if (destination == null) {
				setDown("could not reach its " + routine.carry().to().place() + ", set its kill down");
				return;
			}
			halt();
		}
		Vec3 goal = Vec3.atBottomCenterOf(destination);
		pickUp();
		String to = routine.carry().to().place();
		if (!mob.isInWater() && mob.onGround() && Math.hypot(goal.x - mob.getX(), goal.z - mob.getZ()) <= PLACED) {
			setDown("set its kill down at the " + to);
		} else if (mob.tickCount >= carryUntil) {
			setDown("could not reach its " + to + ", set its kill down");
		} else {
			reason = "carrying its kill to the " + to;
			float speed = routine.carry().gait().speed();
			if (mob.isInWater()) {
				go(round(goal, speed), speed, 0);
			} else if (!edge.over(mob, goal, speed)) {
				walk(goal, plan.landSpeed() > 0 ? plan.landSpeed() : speed);
			}
		}
	}

	/** One tick backwards with its kill to the water it rolls it in; stuck on the way it eats it where it is. */
	private void haul(Vec3 to) {
		gotNowhere++;
		if (gotTo.subtract(mob.position()).horizontalDistance() > 0.5) {
			gotTo = mob.position();
			gotNowhere = 0;
		}
		mob.stopMove();
		pickUp();
		Vec3 flat = new Vec3(to.x - mob.getX(), 0, to.z - mob.getZ());
		double length = flat.length();
		boolean in = length <= PLACED && plan.roll().zones().contains(zone());
		if (in || gotNowhere > STUCK) {
			reason = in ? "has its kill in the water" : "could not drag its kill into the water";
			rolled = !in;
			haulTo = null;
			body.letGo();
			halt();
			return;
		}
		reason = "drags its kill into the water";
		Vec3 step = flat.normalize().scale(Math.min(length, WaterEdge.DRAGS / SECOND));
		mob.setDeltaMovement(step.x, mob.isInWater()
				? Mth.clamp((SwimDriver.floatY(mob, plan.gills()) - mob.getY()) * 0.2, -0.1, 0.1) : mob.getDeltaMovement().y, step.z);
	}

	/** On land to its kill: straight over safe ground, else by a path round; false with neither. */
	private boolean setsOut(Vec3 to) {
		if (StraightWay.safe(mob, to)) {
			mob.move(to, plan.landSpeed());
			return true;
		}
		var path = mob.getNavigation().createPath(to.x, to.y, to.z, 1);
		return path != null && path.canReach() && mob.getNavigation().moveTo(path, mob.speedModifier(plan.landSpeed()));
	}

	/** On land with its kill: straight over safe ground, else or once something stops it on a path round, with none it waits. */
	private void walk(Vec3 to, float speed) {
		if (!mob.thinks() || !mob.getNavigation().isDone()) {
			return;
		}
		boolean safe = StraightWay.safe(mob, to);
		if ((!safe || mob.horizontalCollision) && mob.tickCount >= nextPath) {
			nextPath = mob.tickCount + LOOK_ROUND;
			var path = mob.getNavigation().createPath(to.x, to.y, to.z, 0);
			if (path != null && path.canReach()) {
				mob.stopMove();
				mob.getNavigation().moveTo(path, mob.speedModifier(speed));
				return;
			}
		}
		if (safe) {
			mob.move(to, speed);
		} else {
			mob.stopMove();
		}
	}

	/** Its kill is where it is. */
	private void pickUp() {
		kill = new Seen(kill.id(), mob.getX(), mob.getY(), mob.getZ(), zone(), true, true);
		body.hold();
	}

	private void setDown(String why) {
		reason = why;
		destination = null;
		carries = null;
		halt();
		pickUp();
		body.letGo();
	}

	private void leaveKill(String why) {
		if (drawn) {
			drawn = false;
			avoid.put(kill.id(), mob.tickCount + AVOID);
		}
		destination = null;
		haulTo = null;
		reason = why;
		swimFrom = -1;
		kill = null;
		if (left == null) {
			body.forget();
		} else {
			body.letGo();
		}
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
	 * Where it swims next on its way to its kill or with it, as {@link SwimDriver}'s: straight at it, or once something
	 * stopped it the next turn of a way round. To a place ashore that way leads to the water nearest to it.
	 */
	private Vec3 round(Vec3 to, float speed) {
		if (wayTo.distanceToSqr(to) > 1) {
			way.clear();
			wayTo = to;
			nextWay = 0;
		}
		if (way.isEmpty() && mob.horizontalCollision && mob.tickCount >= nextWay) {
			boolean dives = dives();
			BlockPos goal = BlockPos.containing(to);
			if (!water(goal)) {
				goal = KillCarry.nearest(BlockPos.containing(to.x, mob.getY(), to.z), SHORE, 0, this::water);
			}
			if (goal != null) {
				way.addAll(WaterWay.find(mob, goal.equals(BlockPos.containing(to)) ? to : Vec3.atBottomCenterOf(goal), dives,
						SwimDriver.draught(mob, plan.gills())));
			}
			nextWay = mob.tickCount + (way.isEmpty() ? NO_WAY : LOOK_ROUND);
			double length = 0;
			Vec3 at = mob.position();
			for (Vec3 turn : way) {
				length += turn.distanceTo(at);
				at = turn;
			}
			// Its time to get to its kill starts at the end of the way round, but not without end.
			if (length > 0 && swimFrom >= 0 && ++killTries <= KILL_TRIES) {
				swimFrom = mob.tickCount + (int) (length / speed * SECOND);
			}
		}
		while (!way.isEmpty() && way.peek().subtract(mob.position()).horizontalDistance() <= AT_TURN) {
			way.poll();
		}
		return way.isEmpty() ? to : way.peek();
	}

	/** Whether what it touches stands in its way to {@code to}, not beside it like a wall it swims along. */
	private boolean blocked(Vec3 to) {
		double x = to.x - mob.getX(), z = to.z - mob.getZ();
		boolean alongX = Math.abs(x) > Math.abs(z);
		return !mob.level().noCollision(mob, mob.getBoundingBox().move(
				alongX ? Math.copySign(TOUCH, x) : 0, 0, alongX ? 0 : Math.copySign(TOUCH, z)));
	}

	private boolean water(BlockPos pos) {
		return mob.level().getFluidState(pos).is(FluidTags.WATER);
	}

	/**
	 * Whether it goes all the way down to what it is after: a fish and one of the {@code deep} always, one that pursues its
	 * prey while it hunts. One that ambushes it stays at the surface.
	 */
	private boolean dives() {
		return plan.gills() || routine.hunt().zones().contains("deep")
				|| phase != null && routine.hunt().diet().stream().anyMatch(diet -> diet.how() == HuntRoutine.How.PURSUIT);
	}

	/**
	 * One tick of its body in water: towards a point at this many blocks per second until it is within {@code stopAt}
	 * blocks across, afloat at the surface or down at a point below that where it goes {@code deep}, has gills or pursues its
	 * prey, with none to stay where it is. Out of water it walks there on its own.
	 */
	private void go(@Nullable Vec3 to, float blocksPerSecond, double stopAt) {
		boolean lunges = bursts() && (phase == Phase.CHASE || phase == Phase.FINISH);
		if (lunges && to != null && !mob.isInWater() && mob.tickCount - wetAt <= WaterEdge.CARRIES) {
			// Its burst carries it over the edge.
			mob.stopMove();
			face(to);
			if (blocksPerSecond <= 0 || !edge.over(mob, to, blocksPerSecond)) {
				Vec3 flat = new Vec3(to.x - mob.getX(), 0, to.z - mob.getZ());
				double length = flat.length();
				Vec3 on = length <= stopAt ? Vec3.ZERO : flat.scale(Math.min(length - stopAt, blocksPerSecond / SECOND) / length);
				mob.setDeltaMovement(on.x, mob.getDeltaMovement().y, on.z);
			}
			return;
		}
		if (!mob.isInWater()) {
			if (to != null && blocksPerSecond > 0 && mob.thinks() && StraightWay.safe(mob, to)) {
				mob.move(to, plan.landSpeed() > 0 ? plan.landSpeed() : blocksPerSecond);
			}
			return;
		}
		edge.wet(mob);
		wetAt = mob.tickCount;
		mob.stopMove();
		mob.getNavigation().stop();
		Vec3 velocity = Vec3.ZERO;
		if (to != null) {
			Vec3 flat = new Vec3(to.x - mob.getX(), 0, to.z - mob.getZ());
			double length = flat.length();
			// Holding over a point it does not turn: a bite's travel may carry it past its kill.
			if (blocksPerSecond > 0 && length > stopAt) {
				velocity = flat.scale(Math.min(length - stopAt, blocksPerSecond / SECOND) / length);
				face(to);
			}
		}
		boolean toKill = kill != null && phase == null && !carrying();
		double floatY = SwimDriver.floatY(mob, plan.gills());
		if (to != null && dives()) {
			floatY = Math.min(floatY, to.y);
		} else if (to != null && toKill) {
			floatY = Math.min(floatY, to.y + OVER_KILL);
		} else if (plan.gills()) {
			floatY = Math.min(floatY, mob.getY());
		}
		// Up the shore with its kill, or to one that lies there.
		boolean ashore = carrying() || toKill && plan.landSpeed() > 0 && !water(BlockPos.containing(kill.x(), kill.y(), kill.z()));
		double up = (ashore || lunges) && way.isEmpty() && mob.horizontalCollision ? SwimDriver.CLIMB_OUT
				: Mth.clamp((floatY - mob.getY()) * 0.2, -0.1, 0.1);
		mob.setDeltaMovement(velocity.x, up, velocity.z);
	}

	private void halt() {
		way.clear();
		mob.getNavigation().stop();
		mob.stopMove();
		if (mob.isInWater()) {
			Vec3 now = mob.getDeltaMovement();
			mob.setDeltaMovement(0, now.y, 0);
		}
	}

	private void face(Vec3 to) {
		float yaw = (float) (Mth.atan2(to.z - mob.getZ(), to.x - mob.getX()) * Mth.RAD_TO_DEG) - 90.0F;
		mob.setYRot(yaw);
		mob.setYBodyRot(yaw);
		mob.setYHeadRot(yaw);
	}

	private static String name(Entity entity) {
		return EntityType.getKey(entity.getType()).getPath();
	}
}
