package brutalvanilla.kit;

import brutalvanilla.anim.Clip;
import brutalvanilla.kit.ClimbRoutine.Choice;
import brutalvanilla.kit.ClimbRoutine.Decision;
import brutalvanilla.kit.ClimbRoutine.Now;
import brutalvanilla.kit.GroundPlan.Action;
import brutalvanilla.kit.GroundPlan.Defend;
import brutalvanilla.kit.TreeClimb.Place;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.util.LandRandomPos;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Server-side, one animal that lives in the crowns of trees: tells its {@link ClimbRoutine} where it is, its drives and
 * what is in reach, and carries out the choice by {@link TreeClimb}. Real leaves in reach count as its {@code browse}.
 * It wanders from place to place of the crown it can climb to, and never comes down by itself. For its {@code hang} it
 * climbs along the tree to a place with a branch right overhead, the last blocks back down along its underside, and
 * back up afterwards. On the ground it
 * crawls to the nearest trunk within its crawl's range and climbs it; with none there it crawls about. In water it swims on to
 * where it crawls, or to the nearest land ({@link GroundCrossing}). A hit wakes it ({@link HitRecovery}); after one, and
 * awake with a threat near, its alert keeps it from resting until no threat is near for a while. With a
 * {@code defend} it turns on who hit it for one strike: in a tree only from where it is. A tree felled under it lets it
 * fall. After a reload one that hung or was on a trunk holds on again and climbs back up. Its young with
 * {@code care = "carried"} climb to a free parent in the crown and ride on it ({@link CarriedYoung}); one that loses its
 * parent holds on to the tree where it is, and lives by its own routine.
 */
public final class ClimbDriver implements AnimalRoutine {
	private static final int THINK = 10;
	private static final int SECOND = 20;
	private static final String BROWSE = "browse";
	/** Crawls to one place that may end short before it gives it up, as {@link GroundClimb}. Provisional. */
	private static final int TRIES = 6;
	/** How far up or down a place to crawl to may lie, in blocks. */
	private static final int LAYERS = 7;
	/** Ticks before it looks again for a branch to hang under after it found none. Provisional. */
	private static final int NO_BRANCH = 60 * SECOND;
	/** Blocks one may have moved off beyond its reach and still take its strike's hit. Provisional. */
	private static final double HIT_ROOM = 1;
	private final ClimbRoutine routine;
	private final AnimatedMob mob;
	private final GroundSite site;
	private final TreeClimb climb;
	private final HitRecovery recovery;
	private final @Nullable GroundCrossing crossing;
	/** For a young one that is carried, null for any other. */
	private final @Nullable CarriedYoung carried;
	private final Random random;
	/** Where it last got into a crown: its wander's range goes from there. Null on the ground. */
	private @Nullable BlockPos home;
	private double hunger;
	private double tired;
	private final NeedClock clock = new NeedClock();
	private boolean wanderDue;
	/** Where it crawls to, null when it does not, and whether it just gave up a trunk it could not get to. */
	private @Nullable BlockPos crawlTo;
	private int tries;
	private boolean noWay;
	/** Whether it is still on its way to hang, and when it may look for a branch again. */
	private boolean toHang;
	private int nextHang;
	private boolean ticked;
	/** Who it turns on for a hit, null when it does not, and whether it has struck. */
	private @Nullable LivingEntity foe;
	private boolean struck;
	/** The time of the last hit it struck for. */
	private int answered = -1;
	private @Nullable Choice current;
	private @Nullable String behaviour;
	private int holdLeft;
	private int nextChoice;
	private String reason = "settling";

	public ClimbDriver(ClimbRoutine routine, AnimatedMob mob, GroundSite site, long seed) {
		this.routine = routine;
		this.mob = mob;
		this.site = site;
		mob.sizeYoung(routine.young() == null ? 1 : routine.young().scale());
		climb = new TreeClimb(mob, routine.wander().speed());
		recovery = new HitRecovery(mob, routine.recovery());
		crossing = routine.swim() == null ? null : new GroundCrossing(routine.swim(), mob,
				(routine.crawl() == null ? routine.wander() : routine.crawl()).speed());
		carried = routine.carrier() == null || !mob.isYoung() ? null : new CarriedYoung(mob, routine.carrier(),
				Set.of(routine.feed().action().clip(), routine.rest().action().clip()));
		random = new Random(seed);
		hunger = random.nextDouble();
		tired = random.nextDouble();
	}

	@Override
	public void rates(NeedRates rates) {
		clock.rates(rates);
	}

	public Needs needs() {
		return new Needs(hunger, tired);
	}

	/** Takes up saved drives. */
	public void restore(Needs needs) {
		hunger = needs.hunger();
		tired = needs.tired();
	}

	/** Set the drives for a repeatable observation; {@code wanderDue}: its {@code now_and_then} comes up. */
	public void drives(double hunger, double tired, boolean wanderDue) {
		this.hunger = hunger;
		this.tired = tired;
		this.wanderDue = wanderDue;
		nextChoice = 0;
	}

	public String behaviour() {
		return swimming() ? crossing.name() : foe != null ? routine.defend().name() : behaviour == null ? "idle" : behaviour;
	}

	public String reason() {
		return reason;
	}

	/** The gait it moves in, {@code stand} when it does not. */
	public String gait() {
		if (foe != null && !swimming()) {
			var gait = mob.isMoving() ? mob.rig().gaitFor(routine.defend().speed()) : null;
			return gait == null ? "stand" : gait.name();
		}
		return swimming() ? crossing.gait() : climb.moving() ? climb.gait(routine.wander().gait()) : crawlTo != null && walking() ? routine.crawl().gait() : "stand";
	}

	/** Whether it is in the {@code tree} zone. */
	public boolean inTree() {
		return climb.inTree();
	}

	/** Lets it go: on a trunk it falls. */
	public void stop() {
		climb.stop();
		endCrawl();
		foe = null;
		struck = false;
		choose(null, null);
		mob.cut();
	}

	/**
	 * One tick of the routine.
	 *
	 * @param dayTime the time of day in ticks, as the dimension's clock gives it
	 */
	public void tick(long dayTime) {
		hunger = clock.hunger(hunger);
		tired = clock.tired(tired, current == Choice.REST && mob.isHeld()
				&& mob.phase() == MobAnimation.Phase.HOLD, holdLeft);
		recovery.tick();
		if (current != Choice.REST && mob.thinks()) {
			recovery.watch();
		}
		if (!ticked) {
			ticked = true;
			climb.resume();
		}
		if (carried != null && carried()) {
			return;
		}
		if (!climb.tick(foe == null)) {
			reason = "lost its hold";
			choose(null, null);
		}
		if (crossing != null && !climb.inTree() && crossing.tick(true)) {
			reason = "swimming to land";
			if (mob.action() != null) {
				mob.hurry(MobAnimation.DEFAULT_HURRY);
			}
			return;
		}
		if (defends()) {
			return;
		}
		if (climb.moving() || crawlTo != null && crawls()) {
			return;
		}
		if (mob.action() != null || mob.hasWaiting()) {
			hold(dayTime);
			return;
		}
		if (toHang) {
			toHang = false;
			if (climb.underBranch(mob.blockPosition())) {
				start(routine.hang());
				return;
			}
			reason = "its branch is gone";
		}
		if (current != null) {
			choose(null, null);
		}
		if (--nextChoice > 0 || !climb.inTree() && !mob.onGround()) {
			return;
		}
		nextChoice = THINK;
		decide(dayTime);
	}

	/** One tick of a carried young one: true while it rides, eating and sleeping as its parent does. */
	private boolean carried() {
		if (!carried.rides()) {
			if (carried.lost()) {
				// From a trunk or a branch it would fall: it holds on, if there is still a tree.
				stop();
				mob.setNoGravity(true);
				climb.resume();
				reason = "off its parent";
			}
			AnimatedMob parent = mob.isPassenger() || !mob.thinks() ? null : carried.nearest(CarriedYoung.REACH);
			if (parent == null || !mob.hasLineOfSight(parent) && !(climb.inTree() && TreeClimb.up(parent))) {
				return false;
			}
			stop();
			if (crossing != null) {
				crossing.stand();
			}
			if (!carried.board(parent) || !carried.rides()) {
				return false;
			}
		}
		Clip own = mob.phase() == MobAnimation.Phase.HOLD ? mob.action() : null;
		boolean feeds = own != null && own.name().equals(routine.feed().action().clip());
		boolean rests = own != null && own.name().equals(routine.rest().action().clip());
		// Its parent's meal and sleep are its own. Provisional: no plan says how a carried one is fed.
		hunger = feeds ? 0 : hunger;
		tired = rests ? 0 : tired;
		choose(null, CarriedYoung.NAME);
		reason = feeds ? "feeds with its parent" : rests ? "sleeps with its parent" : "rides on its parent";
		return true;
	}

	/** The way over the crown to a parent up there that carries no young yet, null with none to go to. */
	private @Nullable List<Place> toParent() {
		AnimatedMob parent = carried == null ? null : carried.nearest(routine.wander().radius());
		return parent == null ? null : climb.crown(home, routine.wander().radius()).get(parent.blockPosition());
	}

	/** A mark of its clip: the strike's {@code hit} lands on who it turned on if that one is still in reach. */
	public void mark(String mark) {
		if (mark.equals("hit") && struck && foe != null && foe.isAlive() && mob.distanceTo(foe) <= mob.reach(foe) + HIT_ROOM) {
			mob.doHurtTarget((ServerLevel) mob.level(), foe);
		}
	}

	/**
	 * One tick of its answer to a hit: out of any other action, at who hit it and one strike, as the ground routine's.
	 * False with nothing to answer, once it has struck, and while that one is too far off or the hit too long ago.
	 */
	private boolean defends() {
		Defend defend = routine.defend();
		LivingEntity by = mob.getLastHurtByMob();
		int at = mob.getLastHurtByMobTimestamp();
		if (defend == null || foe == null && (by == null || at <= answered
				|| !GroundRoutine.mayStand(mob, routine.young()))) {
			return false;
		}
		boolean busy = mob.action() != null || mob.hasWaiting();
		if (struck ? !busy : by == null || !by.isAlive() || mob.distanceTo(by) > defend.beyond()
				|| defend.starts().strength(new ThreatStart.Facts(mob.distanceTo(by), mob.tickCount - at, false, 0)) == 0) {
			if (foe != null) {
				answered = struck ? at : answered;
				foe = null;
				struck = false;
				mob.stopMove();
			}
			return false;
		}
		if (struck) {
			return true;
		}
		if (foe == null) {
			endCrawl();
			if (current == Choice.REST) {
				recovery.woken();
			}
			reason = "hit by " + EntityType.getKey(by.getType()).getPath();
		}
		foe = by;
		if (busy) {
			mob.hurry(MobAnimation.DEFAULT_HURRY);
		} else if (mob.distanceTo(foe) <= mob.reach(foe) + (climb.inTree() ? HIT_ROOM : 0)) {
			// In its tree it goes no nearer, so it strikes at all its hit would land on.
			mob.stopMove();
			climb.face(foe.position().subtract(mob.position()));
			mob.play(defend.strike());
			struck = true;
		} else if (!climb.inTree() && (!mob.isMoving() || mob.thinks()) && StraightWay.safe(mob, foe.position())) {
			mob.move(foe.position(), defend.speed());
		}
		return true;
	}

	private void decide(long dayTime) {
		boolean inTree = climb.inTree();
		if (!inTree) {
			home = null;
		} else if (home == null) {
			home = climb.feet();
		}
		if (inTree && !climb.feet().equals(mob.blockPosition())) {
			reason = "back from the rim of its crown";
			choose(Choice.CLIMB, routine.climb());
			climb.go(List.of(Place.at(climb.feet())));
			return;
		}
		// Under its crown or on a trunk it can neither sleep nor wander.
		List<Place> top = climb.holding() ? climb.toFloor() : null;
		if (climb.holding() && climb.searching()) {
			reason = "looks for a way up to its crown";
			choose(null, null);
			return;
		}
		if (top != null) {
			reason = "back up to its crown";
			choose(Choice.CLIMB, routine.climb());
			climb.go(top);
			return;
		}
		List<Place> toParent = inTree ? toParent() : null;
		if (toParent != null) {
			reason = "to its parent";
			choose(Choice.WANDER, "follow_parent");
			climb.go(toParent);
			return;
		}
		wanderDue |= inTree && random.nextDouble() < THINK / (routine.minutes() * 60 * SECOND);
		List<Place> up = inTree ? null : climb.up(mob.blockPosition());
		// Else it could lie down before its first look.
		recovery.watch();
		String noRest = recovery.noRest();
		Decision decision = routine.choose(new Now(inTree, up != null, hunger, tired, GroundTime.phase(dayTime), food(),
				noRest == null && climb.floor(mob.blockPosition()), wanderDue, mob.tickCount >= nextHang));
		reason = noRest == null ? decision.reason() : decision.reason() + "; " + noRest;
		if (decision.choice() == null) {
			return;
		}
		choose(decision.choice(), decision.behaviour());
		switch (decision.choice()) {
			case CLIMB -> climb.go(up);
			case CRAWL -> startCrawl();
			case FEED -> start(routine.feed().action());
			case REST -> {
				start(routine.rest().action());
				recovery.liesDown();
			}
			case WANDER -> {
				wanderDue = false;
				var ways = new ArrayList<>(climb.crown(home, routine.wander().radius()).values());
				if (ways.isEmpty()) {
					reason += ", nowhere to climb to";
					choose(null, null);
				} else {
					climb.go(ways.get(random.nextInt(ways.size())));
				}
			}
			case HANG -> goHang();
		}
	}

	/** To a place under a branch, where {@link #tick} starts its clip once it is there. */
	private void goHang() {
		List<List<Place>> ways = climb.toBranches(home, routine.wander().radius());
		if (ways.isEmpty()) {
			reason += climb.searching() ? ", looks for a branch to hang under" : ", no branch to hang under";
			nextHang = climb.searching() ? mob.tickCount : mob.tickCount + NO_BRANCH;
			choose(null, null);
			return;
		}
		toHang = true;
		climb.go(ways.get(random.nextInt(ways.size())));
	}

	/** To the nearest trunk, or anywhere on the ground with none in range or no way to it. */
	private void startCrawl() {
		double range = routine.crawl().radius();
		BlockPos trunk = noWay ? null : climb.foot(range, null);
		Vec3 about = trunk == null ? LandRandomPos.getPos(mob, (int) range, LAYERS) : null;
		noWay = false;
		tries = 0;
		crawlTo = trunk != null ? trunk : about == null ? null : BlockPos.containing(about);
		reason += trunk != null ? ", to a trunk" : crawlTo != null ? ", no trunk in reach" : ", nowhere to crawl to";
		if (crawlTo == null) {
			choose(null, null);
		}
	}

	/** One tick of its crawl; false once it is there or has given it up. */
	private boolean crawls() {
		BlockPos to = crawlTo;
		if (!mob.blockPosition().equals(to) && !mob.isInWater()) {
			if (walking()) {
				return true;
			}
			float speed = routine.crawl().speed();
			Path path = mob.getNavigation().createPath(to, 0);
			if (path != null && path.canReach() && tries++ < TRIES) {
				// A walk ends a little short of its last block, so from the block before it steps straight on.
				if (path.getNodeCount() <= 2) {
					mob.move(Vec3.atBottomCenterOf(to), speed);
				} else {
					mob.getNavigation().moveTo(path, mob.speedModifier(speed));
				}
				return true;
			}
			noWay = true;
			reason = "gave up its crawl";
		}
		endCrawl();
		return false;
	}

	private void endCrawl() {
		if (crawlTo != null) {
			crawlTo = null;
			mob.getNavigation().stop();
			mob.stopMove();
		}
	}

	private boolean swimming() {
		return crossing != null && crossing.swimming();
	}

	private boolean walking() {
		return mob.isMoving() || !mob.getNavigation().isDone();
	}

	private void choose(@Nullable Choice choice, @Nullable String name) {
		current = choice;
		toHang = false;
		behaviour = name;
	}

	private void start(Action action) {
		holdLeft = action.hold().sample(random);
		mob.start(action.clip());
	}

	/** Feeding, asleep or hanging: until its hold is over, its food, branch or tree is gone, or a hit wakes it. */
	private void hold(long dayTime) {
		if (!climb.inTree()) {
			reason = "fell from its tree";
			mob.hurry(MobAnimation.DEFAULT_HURRY);
			return;
		}
		boolean hurry = routine.rest().hurry();
		String woken = current == Choice.REST && (mob.isHeld() || hurry) ? recovery.woken() : null;
		if (woken != null) {
			reason = woken;
			if (hurry) {
				mob.hurry(MobAnimation.DEFAULT_HURRY);
			} else {
				mob.release();
			}
			return;
		}
		if (!mob.isHeld() || mob.phase() != MobAnimation.Phase.HOLD) {
			return;
		}
		if (current == Choice.FEED && !food()) {
			reason = "left " + routine.feed().source().name();
			mob.release();
		} else if (current == Choice.REST && !routine.rest().lasts(tired, GroundTime.phase(dayTime))) {
			reason = "rest time ended";
			mob.release();
		} else if (current == Choice.HANG && !climb.underBranch(mob.blockPosition())) {
			reason = "its branch is gone";
			mob.hurry(MobAnimation.DEFAULT_HURRY);
		} else if (--holdLeft <= 0) {
			if (current == Choice.FEED) {
				hunger = 0;
			} else if (current == Choice.REST) {
				tired = 0;
			}
			mob.release();
		}
	}

	/** Whether its feed's source is in reach up here: what its site knows at its feet, and leaves as browse. */
	private boolean food() {
		var seen = new ArrayList<GroundFood.Observation>();
		site.food(mob.level(), mob.blockPosition()).forEach(s -> seen.add(new GroundFood.Observation(s, ClimbRoutine.TREE)));
		if (climb.leavesInReach()) {
			seen.add(new GroundFood.Observation(BROWSE, ClimbRoutine.TREE));
		}
		return routine.feed().diet().decide(routine.feed().source(), ClimbRoutine.TREE, seen).eligible();
	}
}
