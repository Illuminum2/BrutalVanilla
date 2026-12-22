package brutalvanilla.kit;

import brutalvanilla.kit.ClimbRoutine.Choice;
import brutalvanilla.kit.ClimbRoutine.Decision;
import brutalvanilla.kit.ClimbRoutine.Now;
import brutalvanilla.kit.GroundPlan.Action;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.minecraft.core.BlockPos;
import org.jspecify.annotations.Nullable;

/**
 * Server-side, one animal that lives in the crowns of trees: tells its {@link ClimbRoutine} where it is, its drives and
 * what is in reach, and carries out the choice by {@link TreeClimb}. Real leaves in reach count as its {@code browse}.
 * It wanders from place to place of the crown it can climb to, and never comes down by itself. On the ground it climbs
 * a trunk beside it; one further off it does not get to yet. A hit wakes it ({@link HitRecovery}). A tree felled under
 * it lets it fall. A reload finds an animal that was on a trunk falling.
 */
public final class ClimbDriver {
	private static final int THINK = 10;
	private static final int SECOND = 20;
	private static final String BROWSE = "browse";
	private final ClimbRoutine routine;
	private final AnimatedMob mob;
	private final GroundSite site;
	private final TreeClimb climb;
	private final HitRecovery recovery;
	private final Random random;
	/** Where it last got into a crown: its wander's range goes from there. Null on the ground. */
	private @Nullable BlockPos home;
	private double hunger;
	private double tired;
	private boolean wanderDue;
	private @Nullable Choice current;
	private @Nullable String behaviour;
	private int holdLeft;
	private int nextChoice;
	private String reason = "settling";

	public ClimbDriver(ClimbRoutine routine, AnimatedMob mob, GroundSite site, long seed) {
		this.routine = routine;
		this.mob = mob;
		this.site = site;
		climb = new TreeClimb(mob, routine.wander().speed());
		recovery = new HitRecovery(mob, routine.recovery());
		random = new Random(seed);
		hunger = random.nextDouble();
		tired = random.nextDouble();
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
		return behaviour == null ? "idle" : behaviour;
	}

	public String reason() {
		return reason;
	}

	/** The gait it moves in, {@code stand} when it does not. */
	public String gait() {
		return climb.moving() ? routine.wander().gait() : "stand";
	}

	/** Whether it is in the {@code tree} zone. */
	public boolean inTree() {
		return climb.inTree();
	}

	/** Lets it go: on a trunk it falls. */
	public void stop() {
		climb.stop();
		choose(null, null);
		mob.cut();
	}

	/**
	 * One tick of the routine.
	 *
	 * @param dayTime the time of day in ticks, as the dimension's clock gives it
	 */
	public void tick(long dayTime) {
		// The ground routine's provisional lab rates.
		hunger = Math.min(1, hunger + 1.0 / (60 * SECOND));
		tired = Math.min(1, tired + 1.0 / (600 * SECOND));
		recovery.tick();
		if (!climb.tick()) {
			reason = "lost its hold";
			choose(null, null);
		}
		if (climb.moving()) {
			return;
		}
		if (mob.action() != null || mob.hasWaiting()) {
			hold(dayTime);
			return;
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

	private void decide(long dayTime) {
		boolean inTree = climb.inTree();
		if (!inTree) {
			home = null;
		} else if (home == null) {
			home = mob.blockPosition();
		}
		wanderDue |= inTree && random.nextDouble() < THINK / (routine.minutes() * 60 * SECOND);
		List<BlockPos> up = inTree ? null : climb.up(mob.blockPosition());
		String noRest = recovery.noRest();
		Decision decision = routine.choose(new Now(inTree, up != null, hunger, tired, GroundTime.phase(dayTime), food(),
				noRest == null && climb.floor(mob.blockPosition()), wanderDue));
		reason = noRest == null ? decision.reason() : decision.reason() + "; " + noRest;
		if (decision.choice() == null) {
			return;
		}
		choose(decision.choice(), decision.behaviour());
		switch (decision.choice()) {
			case CLIMB -> climb.go(up);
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
		}
	}

	private void choose(@Nullable Choice choice, @Nullable String name) {
		current = choice;
		behaviour = name;
	}

	private void start(Action action) {
		holdLeft = action.hold().sample(random);
		mob.start(action.clip());
	}

	/** Feeding or asleep: until its hold is over, its food or its tree is gone, or a hit wakes it. */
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
		} else if (--holdLeft <= 0) {
			if (current == Choice.FEED) {
				hunger = 0;
			} else {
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
