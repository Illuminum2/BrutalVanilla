package brutalvanilla.kit;

import brutalvanilla.kit.GroundPlan.Duration;
import java.util.Locale;
import java.util.Random;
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

	private enum State { NONE, LEAVING, GOING, HIDING }

	/**
	 * The plan's row.
	 *
	 * @param place {@code to}, null when any place of the zone will do ({@code into})
	 * @param zone  {@code into}, or the zone style/places.toml gives the place
	 * @param leave the action that starts the escape, null without one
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
	private State state = State.NONE;
	/** Whether this flight leaves its arrival out, as the animal has made that call for this danger already. */
	boolean quiet;
	private @Nullable BlockPos goal;
	private int tries;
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

	/** A flight starts: with its {@code leave} action first, unless it is in its refuge already. */
	void begin() {
		avoid = flushed;
		flushed = false;
		tries = 0;
		nextLook = 0;
		state = State.NONE;
		if (plan.leave() != null && !here()) {
			mob.play(plan.leave());
			state = State.LEAVING;
		}
	}

	/** Every tick of a flight. True while it goes to its refuge or hides there; false leaves the flight to run away. */
	boolean tick(Vec3 danger) {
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
					return true;
				}
				state = State.NONE;
			}
			default -> {
			}
		}
		if (avoid) {
			return false;
		}
		if (here()) {
			hide();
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

	private boolean here() {
		return inWater() ? deep(mob) : refuge(mob.blockPosition());
	}

	private boolean refuge(BlockPos pos) {
		return inWater() ? deep(mob, pos) : plan.passes(site.place(mob.level(), pos));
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
	private static boolean deep(AnimatedMob mob, BlockPos feet) {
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
		if (plan.arrive() != null && !quiet) {
			mob.play(plan.arrive());
		}
	}

	/** The way to the refuge it goes to, or to the nearest; false with none, or none a whole path leads to. */
	private boolean go(Vec3 danger) {
		if (state != State.GOING) {
			goal = nearest(danger);
			nextLook = SECOND;
		}
		if (goal == null) {
			return false;
		}
		if (state == State.GOING) {
			tries++;
			Vec3 onto = Vec3.atBottomCenterOf(goal);
			if (onto.closerThan(mob.position(), STEP)) {
				mob.move(onto, speed);
				return true;
			}
		}
		Path path = mob.getNavigation().createPath(goal, 0);
		return path != null && path.canReach() && mob.getNavigation().moveTo(path, mob.speedModifier(speed));
	}

	/** The nearest refuge it is closer to than the danger is, null with none. */
	private @Nullable BlockPos nearest(Vec3 danger) {
		for (BlockPos pos : BlockPos.withinBoxByManhattanDistance(mob.blockPosition(), SEARCH, LAYERS, SEARCH)) {
			if (pos.distToCenterSqr(mob.position()) < pos.distToCenterSqr(danger)
					&& refuge(pos)) {
				return pos.immutable();
			}
		}
		return null;
	}
}
