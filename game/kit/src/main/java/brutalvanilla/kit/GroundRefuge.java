package brutalvanilla.kit;

import brutalvanilla.anim.Clip;
import brutalvanilla.kit.GroundPlan.Duration;
import java.util.Locale;
import java.util.Random;
import java.util.Set;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * The refuge a ground animal flees to and hides in ({@code flee.to}, {@code into}, {@code stay} and {@code leave},
 * #385): a burrow, a den, cover or steep rock. {@link GroundFlee} owns it and asks it first; while it has none in reach
 * the animal runs away as without one. It takes the nearest it can reach that is nearer to it than to the danger.
 *
 * <p>Water ({@code into = "water"}, the hippo, the frog) the game shows itself, so no {@link GroundSite} marks it: the
 * refuge is any water deeper than the animal stands, and only a plan with {@code cross_water} has it, which swims there.
 * It goes in at the nearest, then swims out from the bank, and there it keeps away as {@link OpenWater} says.
 */
public final class GroundRefuge {
	/** Blocks across and up or down from where it stands that it looks for a refuge in, as for a rest place. */
	private static final int SEARCH = 16;
	private static final int LAYERS = 2;
	private static final int SECOND = 20;
	/** Ways to a refuge that may end short of it before the flight goes on without one. */
	private static final int TRIES = 3;
	/** Blocks within which it steps straight on, as a path ends a little short of its last block. */
	private static final double STEP = 2;
	/** How high water stands in one block of it: an animal lower than that swims in it. */
	private static final double ONE_DEEP = 8 / 9.0;

	/** Blocks of water it wants on every side where it hides; in smaller water it takes the middle. */
	private static final int OUT = 4;

	/** Blocks from there at which it has arrived, and the longest it swims for it. */
	private static final double OUT_REACHED = 1;
	private static final int OUT_TIME = 20 * SECOND;

	/** The marks of a leap over the ground: its feet leave it, and touch it again. */
	private static final String LEAVE = "leave", TOUCH = "touch";
	/** Seconds of a leap's crouch it shows before its feet leave the ground. */
	private static final float PUSH = 0.15F;

	private enum State { NONE, LEAVING, GOING, SWIMMING_OUT, HIDING }

	/**
	 * The plan's row.
	 *
	 * @param place {@code to}, null when any place of the zone will do ({@code into})
	 * @param zone  {@code into}, or the zone style/places.toml gives the place
	 * @param leave the action that starts the escape, null without one: a leap with marks for {@code leave} and
	 *              {@code touch} carries it along its way, any other plays where it stands
	 * @param arrive the action it plays as it gets there (the beaver's tail slap), null without one
	 */
	public record Plan(@Nullable String place, String zone, Duration stay, @Nullable String leave,
			@Nullable String arrive) {
		public Plan(@Nullable String place, String zone, Duration stay, @Nullable String leave) {
			this(place, zone, stay, leave, null);
		}

		/** The zone a plan names that is water, not a marked place. */
		public static final String WATER = "water";

		public boolean passes(GroundRestPlace.@Nullable Observation seen) {
			return seen != null && seen.zone().equals(zone) && (place == null || seen.place().equals(place));
		}

		private String name() {
			return place == null ? zone : place;
		}
	}

	private final Plan plan;
	private final AnimatedMob mob;
	private final GroundSite site;
	private final Random random;
	private final float speed;
	/** How it keeps away in water; null until it knows how fast it swims. */
	private @Nullable OpenWater open;
	private State state = State.NONE;
	/** Whether this flight leaves its arrival out, as the animal has made that call for this danger already. */
	boolean quiet;
	private @Nullable BlockPos goal;
	private int tries;
	/** Whether this flight has looked for water farther out: once is enough. */
	private boolean soughtOut;
	private int arriveBy;
	/** Whether it is yet to leap off, once it has a way. */
	private boolean leaps;
	private int nextLook;
	private int stayLeft;
	private int stay;
	private int hidSince;
	/** It was hit in its refuge: the next flight runs away instead of hiding there again. */
	private boolean flushed;
	private boolean avoid;

	GroundRefuge(Plan plan, AnimatedMob mob, GroundSite site, float speed, Random random) {
		this.plan = plan;
		this.mob = mob;
		this.site = site;
		this.speed = speed;
		this.random = random;
	}

	/** Blocks per second it swims at in a refuge of water. */
	void swimsAt(float swim) {
		open = inWater() ? new OpenWater(mob, swim, random) : null;
	}

	/** Whether this flight goes to it or hides in it, not away over open ground. */
	boolean used() {
		return state != State.NONE;
	}

	boolean hiding() {
		return state == State.HIDING;
	}

	/** Why it goes or hides, for the decision log. */
	String reason() {
		return hiding() ? "hiding in its " + plan.name() : "going to its " + plan.name();
	}

	/**
	 * A flight starts: with its {@code leave} action first, unless it is in its refuge already.
	 *
	 * @param followed whether what it flees takes prey in the water, which is then no refuge
	 */
	void begin(boolean followed) {
		avoid = flushed || followed && inWater();
		flushed = false;
		tries = 0;
		soughtOut = false;
		nextLook = 0;
		state = State.NONE;
		leaps = false;
		if (plan.leave() != null && !here()) {
			leaps = bounds();
			if (!leaps) {
				mob.play(plan.leave());
			}
			state = State.LEAVING;
		}
	}

	private boolean bounds() {
		return mob.rig().clip(plan.leave()).marks().keySet().containsAll(Set.of(LEAVE, TOUCH));
	}

	/**
	 * The leap that starts a flight, over the first blocks of its way: its navigation moves it at its running speed while
	 * the clip shows it in the air, and from the touch-down on it runs.
	 */
	private void leap() {
		Clip action = mob.action();
		if (leaps && action == null && state != State.HIDING && !mob.getNavigation().isDone()) {
			leaps = false;
			mob.playFrom(plan.leave(), Math.max(0, mark(LEAVE) - PUSH));
		} else if (action != null && action.name().equals(plan.leave()) && bounds()
				&& mob.actionState().playTime(mob.level().getGameTime() / (double) SECOND) >= mark(TOUCH)) {
			mob.cut();
		}
	}

	private float mark(String name) {
		return mob.rig().clip(plan.leave()).marks().get(name);
	}

	/** Every tick of a flight. True while it goes to its refuge or hides there; false leaves the flight to run away. */
	boolean tick(Vec3 danger) {
		if (plan.leave() != null) {
			leap();
		}
		switch (state) {
			case LEAVING -> {
				if (mob.action() != null || mob.hasWaiting()) {
					return true;
				}
				state = State.NONE;
			}
			case HIDING -> {
				if (here()) {
					stayLeft--;
					if (open != null && mob.isInWater() && mob.action() == null) {
						open.tick(danger, Math.max(0, stayLeft) / (double) Math.max(1, stay));
					}
					return true;
				}
				state = State.NONE;
			}
			case SWIMMING_OUT -> {
				if (here() && mob.tickCount < arriveBy && !arrivedOut()) {
					return true;
				}
			}
			default -> {
			}
		}
		if (avoid) {
			return false;
		}
		if (here()) {
			if (inWater() && !soughtOut && !mob.isInWater()) {
				return true;    // the game counts it as in water a tick late, and till then plans its way from the bottom
			}
			if (inWater() && !soughtOut && setsOut(danger)) {
				state = State.SWIMMING_OUT;
			} else {
				hide();
			}
			return true;
		}
		if (state == State.GOING && (mob.isMoving() || !mob.getNavigation().isDone())) {
			return true;
		}
		// Looking is the costly part, so not every tick while there is none.
		if (tries >= TRIES || --nextLook > 0) {
			state = State.NONE;
			return false;
		}
		state = go(danger) ? State.GOING : State.NONE;
		return state == State.GOING;
	}

	/** What it flees now takes prey in the water: from a refuge there it runs on, and goes to none in this flight. */
	void followed() {
		if (inWater() && !avoid) {
			avoid = true;
			state = State.NONE;
		}
	}

	/** Why its hiding is over, null while it is not: its {@code stay} has passed, or something hit it there. */
	@Nullable String over() {
		if (!hiding()) {
			return null;
		}
		if (mob.getLastHurtByMob() != null && mob.getLastHurtByMobTimestamp() > hidSince) {
			flushed = true;
			return "hit in its " + plan.name();
		}
		return stayLeft > 0 ? null
				: String.format(Locale.ROOT, "hid %.1f s in its %s", stay / (double) SECOND, plan.name());
	}

	void stop() {
		state = State.NONE;
	}

	/** Whether it swims out from the bank, which its {@link GroundCrossing} steers to where its navigation leads. */
	boolean swimsOut() {
		return state == State.SWIMMING_OUT;
	}

	private boolean arrivedOut() {
		return Vec3.atBottomCenterOf(goal).subtract(mob.position()).horizontalDistance() < OUT_REACHED;
	}

	private boolean here() {
		return inWater() ? deep(mob) : refuge(mob.blockPosition());
	}

	private boolean refuge(BlockPos pos) {
		return (mob.groundActions == null || mob.groundActions.available(pos))
				&& (inWater() ? deep(mob, pos) : plan.passes(site.place(mob.level(), pos)));
	}

	private boolean inWater() {
		return plan.place() == null && plan.zone().equals(Plan.WATER);
	}

	/** Whether it is in water deeper than it stands. Afloat, the feet of a tall one hang below the water's top block. */
	static boolean deep(AnimatedMob mob) {
		BlockPos feet = mob.blockPosition();
		Level level = mob.level();
		return deep(mob, feet) || level.getFluidState(feet).is(FluidTags.WATER)
				&& level.getFluidState(feet.above()).is(FluidTags.WATER);
	}

	/** Water at these feet deeper than this animal stands, so it swims: for all but a low one with more water under it. */
	static boolean deep(AnimatedMob mob, BlockPos feet) {
		Level level = mob.level();
		return level.getFluidState(feet).is(FluidTags.WATER)
				&& (mob.getBbHeight() < ONE_DEEP || level.getFluidState(feet.below()).is(FluidTags.WATER));
	}

	/**
	 * Whether a place of this kind is within these blocks of where the animal is.
	 * shortcut: it looks no farther than for a refuge; upgrade with a level index of places.
	 */
	static boolean near(AnimatedMob mob, GroundSite site, String place, double blocks) {
		BlockPos feet = mob.blockPosition();
		int reach = (int) Math.min(blocks, SEARCH);
		for (BlockPos pos : BlockPos.withinBoxByManhattanDistance(feet, reach, LAYERS, reach)) {
			if (mob.groundActions != null && !mob.groundActions.available(pos)) {
				continue;
			}
			GroundRestPlace.Observation seen = site.place(mob.level(), pos);
			if (seen != null && place.equals(seen.place()) && pos.distSqr(feet) <= blocks * blocks) {
				return true;
			}
		}
		return false;
	}

	private void hide() {
		mob.getNavigation().stop();
		mob.stopMove();
		stay = plan.stay().sample(random);
		stayLeft = stay;
		hidSince = mob.tickCount;
		state = State.HIDING;
		if (open != null) {
			open.begin();
		}
		if (plan.arrive() != null && !quiet) {
			mob.play(plan.arrive());
		}
	}

	/** The way to the refuge it goes to, or to one near; false with none, or none a whole path leads to. */
	private boolean go(Vec3 danger) {
		if (state != State.GOING) {
			nextLook = SECOND;
			Path path = AimNavigation.toAny(mob, near(danger));
			goal = path == null ? null : path.getTarget();
			return follows(path);
		}
		tries++;
		Vec3 onto = Vec3.atBottomCenterOf(goal);
		if (onto.closerThan(mob.position(), STEP)) {
			mob.move(onto, speed);
			return true;
		}
		return follows(mob.getNavigation().createPath(goal, 0));
	}

	private boolean follows(@Nullable Path path) {
		return path != null && path.canReach() && mob.getNavigation().moveTo(path, mob.speedModifier(speed));
	}

	/** The refuges it is closer to than the danger is, the nearest first. */
	private Stream<BlockPos> near(Vec3 danger) {
		var around = BlockPos.withinBoxByManhattanDistance(mob.blockPosition(), SEARCH, LAYERS, SEARCH);
		return StreamSupport.stream(around.spliterator(), false)
				.filter(pos -> pos.distToCenterSqr(mob.position()) < pos.distToCenterSqr(danger) && refuge(pos));
	}

	/** Whether it sets out for water farther from the bank than where it swims, and nearer to it than to the danger. */
	private boolean setsOut(Vec3 danger) {
		soughtOut = true;
		BlockPos surface = mob.blockPosition();
		while (water(surface.above())) {
			surface = surface.above();
		}
		int most = fromBank(surface);
		BlockPos farthest = null;
		for (BlockPos pos : BlockPos.withinBoxByManhattanDistance(surface, SEARCH, 0, SEARCH)) {
			if (most >= OUT) {
				break;
			}
			Vec3 centre = Vec3.atCenterOf(pos);
			if ((mob.groundActions == null || mob.groundActions.corridor(centre, centre, OUT))
					&& deep(mob, pos) && pos.distToCenterSqr(mob.position()) < pos.distToCenterSqr(danger)) {
				int blocks = fromBank(pos);
				if (blocks > most) {
					most = blocks;
					farthest = pos.immutable();
				}
			}
		}
		if (farthest == null || !follows(mob.getNavigation().createPath(farthest, 0))) {
			return false;
		}
		goal = farthest;
		arriveBy = mob.tickCount + OUT_TIME;
		return true;
	}

	/** Blocks of water on every side of this one, at most {@link #OUT}. */
	private int fromBank(BlockPos pos) {
		return fromBank(mob.level(), pos, OUT);
	}

	/** The same, at most {@code most}. */
	static int fromBank(Level level, BlockPos pos, int most) {
		for (int blocks = 1; blocks <= most; blocks++) {
			for (int x = -1; x <= 1; x++) {
				for (int z = -1; z <= 1; z++) {
					if (!level.getFluidState(pos.offset(x * blocks, 0, z * blocks)).is(FluidTags.WATER)) {
						return blocks - 1;
					}
				}
			}
		}
		return most;
	}

	private boolean water(BlockPos pos) {
		return mob.level().getFluidState(pos).is(FluidTags.WATER);
	}
}
