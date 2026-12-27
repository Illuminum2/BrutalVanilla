package brutalvanilla.kit;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * A ground animal whose plan has {@code cross_water} (#375): while its body is in water it swims at the surface in
 * its swim gait to the goal of the walk it was on, up the far bank, then goes on walking. One that is in water without
 * a walk (pushed in, or its path lost) swims to the nearest land instead of standing still.
 *
 * <p>The navigation plans the way (its {@code canFloat} lets a path lead through water) and walks the animal to the
 * water; here it is stopped while the animal is in water, since the ground move control cannot swim, and the goal is kept
 * to walk on to once it is out. {@link GroundRoutine} calls {@link #tick} first each tick.
 * One without {@code cross_water} plans no way through water, but swims out of what it got into just the same.
 * With ice or rock over it, where it cannot breathe, it first makes for open water ({@link Breath}).
 * shortcut: a goal with no path from the water is dropped for the nearest land; no goal beyond its look, as a walk's.
 */
public final class GroundCrossing {
	/** Ticks between looks for land with none near. */
	private static final int THINK = 10;
	private static final int SECOND = 20;
	/** Blocks across, and down and up from the water's top block, that it looks for land in; shortcut: farther is out of reach. */
	private static final int REACH = 16, DOWN = 1, UP = 2;
	/** With no land that near: blocks it looks over the water along each of its bearings; provisional. */
	private static final int FAR = 64, BEARINGS = 16;
	/** The bearings it tries straight lines to land along, and the blocks between two looks along one. */
	private static final int LINES = 32;
	private static final double LOOK = 0.25;
	/** Degrees it turns where something blocks its way on: not a right angle, or it would swim round a square pool. */
	private static final float TURN = 100;
	/** Longest it keeps going over the edge of a bank once it is above the water: shortcut, a guess of about a second. */
	private static final int LEAVING = 20;
	/**
	 * Ticks it keeps to a way it found, provisional: one found anew in each block can lead back to the last, and it
	 * would swim to and fro between the two.
	 */
	private static final int KEEP = 3 * SECOND;
	/** Blocks from a step of its way at which it goes on to the next. */
	private static final double REACHED = 0.3;
	/** Blocks from a turn of its way round something: any earlier, and its body catches on the corner. */
	private static final double TURNED = 0.05;
	/** Ticks without getting on after which it tries another way to its breath, and those between two looks with none found. */
	private static final int STUCK = 2 * SECOND, LOOK_AGAIN = 5 * SECOND;

	private final GroundPlan.Crossing plan;
	private final AnimatedMob mob;
	private final float landSpeed;
	/** The goal of the walk it was on when it went in; null with none. */
	private @Nullable BlockPos goal;
	/** Where it swims to now, and the tick it looks again. */
	private @Nullable Vec3 to;
	/** Its way to the goal and the step of it that it swims to; null on its way to land. */
	private @Nullable Path way;
	private int step;
	private int nextLook;
	/** What it swims away from; null while it does not flee. */
	private @Nullable Vec3 danger;
	private boolean swimming;
	/** Ticks something has kept it from getting any farther. */
	private int stopped;
	private Vec3 last = Vec3.ZERO;
	/** Ticks it goes on over the edge after it was stopped at the bank on its way to land. */
	private int leaving;
	/** Whether something stood between it and all land when it last looked, and the turns of its way round that. */
	private boolean barred;
	private final ArrayDeque<Vec3> turns = new ArrayDeque<>();
	private final Breath breath;
	/** The open water it makes for to breathe, null for none, and the turns of its way round what stopped it there. */
	private @Nullable Vec3 air;
	private final ArrayDeque<Vec3> round = new ArrayDeque<>();
	/** The tick it looks for open water again after it found none. */
	private int nextAir;
	/** The tick it looks for a way round to land again. */
	private int nextRound;
	/** Where it last got on on its way there, and when. */
	private Vec3 gotTo = Vec3.ZERO;
	private int gotOn;

	/** {@code landSpeed}: blocks per second it walks on at after the water. */
	public GroundCrossing(GroundPlan.Crossing plan, AnimatedMob mob, float landSpeed) {
		this.plan = plan;
		this.mob = mob;
		this.landSpeed = landSpeed;
		breath = new Breath(mob, () -> REACH);
	}

	/** Lets its walks lead through water, for a plan with {@code cross_water}. */
	public GroundCrossing pathing() {
		mob.getNavigation().setCanFloat(true);
		// At the game's 8 a search through water fills its node budget with the land first and ends at the bank.
		// shortcut: water costs a block like land; no plan says how it weighs a swim against a walk, until one does.
		mob.setPathfindingMalus(PathType.WATER, 0);
		mob.setPathfindingMalus(PathType.WATER_BORDER, 0);
		return this;
	}

	public String name() {
		return plan.name();
	}

	public String gait() {
		return plan.gait();
	}

	/** Whether its body is in water now, and so it swims. */
	public boolean swimming() {
		return swimming;
	}

	/** Its animal stands in this water for another drive: it does not swim, and forgets the walk it kept. */
	public void stand() {
		swimming = false;
		leaving = 0;
		nextLook = 0;
		goal = null;
	}

	/**
	 * Each tick before {@link #tick}: whether it makes for open water to breathe in, before anything else it does in the
	 * water. Under ice or rock it goes at once; on a whole way to its goal or in a flight, once its breath lasts just
	 * for the way there. With its eyes out of the water it looks for nothing.
	 */
	public boolean comesUp(boolean flees) {
		if (!mob.isInWater() || !mob.isEyeInFluid(FluidTags.WATER) || mob.canBreatheUnderwater()) {
			air = null;
			return false;
		}
		breath.goOn();
		if (air != null) {
			Vec3 got = mob.position().subtract(gotTo);
			// Its way round something may lead down or up.
			if ((round.isEmpty() ? got.horizontalDistance() : got.length()) > 0.5) {
				gotTo = mob.position();
				gotOn = mob.tickCount;
			} else if (mob.tickCount - gotOn > STUCK) {
				breath.giveUp(air);
				air = null;
			}
			return air != null;
		}
		if (!mob.thinks() || mob.tickCount < nextAir || !breath.covered()
				|| (way != null || flees) && mob.getAirSupply() > breath.way(plan.speed())) {
			return false;
		}
		PlaceSearch search = breath.search();
		if (!search.done()) {
			return false;
		}
		air = breath.found(search);
		breath.forget();
		if (air == null) {
			// With no other left it tries those it gave up again.
			breath.triesAgain();
			nextAir = mob.tickCount + LOOK_AGAIN;
		}
		round.clear();
		gotTo = mob.position();
		gotOn = mob.tickCount;
		return air != null;
	}

	/** Swims to that open water: along under what is over it, and round what stops it there. */
	private void swimsToAir(Vec3 air, double rise) {
		if (round.isEmpty() && mob.horizontalCollision && mob.thinks()) {
			round.addAll(WaterWay.find(mob, air, true, SwimDriver.draught(mob)));
		}
		while (!round.isEmpty() && mob.position().distanceTo(round.peek()) < REACHED) {
			round.poll();
		}
		Vec3 at = round.isEmpty() ? air : round.peek();
		double dx = at.x - mob.getX(), dz = at.z - mob.getZ();
		mob.setDeltaMovement(velocity(dx, dz, round.isEmpty() ? rise : at.y - mob.getY(), false, false, plan.speed()));
		if (Math.hypot(dx, dz) > 1e-6) {
			head(mob, dx, dz);
		}
	}

	/**
	 * Velocity in blocks per tick: straight at {@code (dx, dz)} at {@code speed} blocks per second, without overshooting;
	 * up the shore at the game's own speed for a swimmer when it is stopped there on its way to land ({@code ashore} and
	 * {@code blocked}), else towards {@code rise} above it, the height it floats at.
	 */
	public static Vec3 velocity(double dx, double dz, double rise, boolean ashore, boolean blocked, float speed) {
		double length = Math.hypot(dx, dz);
		double step = length < 1e-6 ? 0 : Math.min(length, speed / SECOND) / length;
		double up = ashore && blocked ? SwimDriver.CLIMB_OUT
				: Math.max(-SwimDriver.CLIMB, Math.min(SwimDriver.CLIMB, rise * 0.2));
		return new Vec3(dx * step, up, dz * step);
	}

	/**
	 * One tick: true while its body is in water and it is swimming; false on land, where it walks on to the goal it kept.
	 *
	 * @param drive whether it steers itself: false while another routine owns its way (a refuge it flees to), when it only
	 *              keeps afloat
	 */
	public boolean tick(boolean drive) {
		return tick(drive, null);
	}

	/** As above; fleeing from {@code danger} it forgets its walk and swims to land that is no nearer to that. */
	public boolean tick(boolean drive, @Nullable Vec3 danger) {
		Level level = mob.level();
		PathNavigation navigation = mob.getNavigation();
		if (!mob.isInWater() && leaving > 0 && !mob.onGround() && to != null) {
			// Up over the edge of the bank it keeps going on, or it would drop back as it leaves the water.
			leaving--;
			Vec3 push = velocity(to.x - mob.getX(), to.z - mob.getZ(), 0, false, false, plan.speed());
			// The game's hop out of the water ends just below the top of a bank one block above it.
			boolean below = mob.horizontalCollision && mob.getY() < to.y;
			mob.setDeltaMovement(push.x, below ? SwimDriver.CLIMB_OUT : mob.getDeltaMovement().y, push.z);
			return true;
		}
		if (!mob.isInWater()) {
			swimming = false;
			leaving = 0;
			nextLook = 0;
			barred &= !mob.onGround();
			BlockPos last = goal;
			goal = null;
			if (last != null && navigation.isDone() && !navigation.moveTo(last.getX() + 0.5, last.getY(),
					last.getZ() + 0.5, mob.speedModifier(landSpeed))) {
				mob.stopMove();
			}
			return false;
		}
		swimming = true;
		Vec3 here = mob.position();
		Vec3 now = mob.getDeltaMovement();
		double rise = SwimDriver.surface(level, here) - SwimDriver.draught(mob) - mob.getY();
		if (!drive && air == null) {
			mob.setDeltaMovement(now.x, velocity(0, 0, rise, false, false, 0).y, now.z);
			return true;
		}
		if ((danger == null) != (this.danger == null)) {
			nextLook = 0;
		}
		this.danger = danger;
		if (danger != null) {
			goal = null;
			navigation.stop();
		} else if (!navigation.isDone()) {
			goal = navigation.getTargetPos();
			navigation.stop();
			nextLook = 0;
		}
		if (air != null) {
			swimsToAir(air, rise);
			return true;
		}
		if (mob.tickCount < nextLook && way != null && to != null && Math.hypot(to.x - here.x, to.z - here.z) < REACHED) {
			if (++step < way.getNodeCount()) {
				to = Vec3.atBottomCenterOf(way.getNodePos(step));
			} else {
				nextLook = 0;
			}
		}
		if (mob.tickCount < nextLook && !turns.isEmpty()
				&& Math.hypot(turns.peek().x - here.x, turns.peek().z - here.z) < TURNED) {
			turns.poll();
			to = turns.peek();
			nextLook = turns.isEmpty() ? 0 : nextLook;
		}
		if (mob.tickCount >= nextLook) {
			to = look(level);
		}
		Vec3 at = to;
		stopped = mob.horizontalCollision && Math.hypot(here.x - last.x, here.z - last.z) < 0.005 ? stopped + 1 : 0;
		last = here;
		// Up a bank on its way to land, and over what stops it in the water: a stream narrower than its body, say.
		boolean ashore = at != null && (stopped > THINK || level.getFluidState(BlockPos.containing(at)).isEmpty());
		if (ashore && mob.horizontalCollision) {
			leaving = LEAVING;
		}
		mob.setDeltaMovement(at == null ? velocity(0, 0, rise, false, false, 0)
				: velocity(at.x - here.x, at.z - here.z, rise, ashore, mob.horizontalCollision, plan.speed()));
		if (at != null && Math.hypot(at.x - here.x, at.z - here.z) > 1e-6) {
			head(mob, at.x - here.x, at.z - here.z);
		}
		return true;
	}

	/** Turns it to swim towards {@code (dx, dz)}. */
	static void head(AnimatedMob mob, double dx, double dz) {
		float yaw = (float) (Math.atan2(dz, dx) * 180 / Math.PI) - 90.0F;
		mob.setYRot(yaw);
		mob.setYBodyRot(yaw);
		mob.setYHeadRot(yaw);
	}

	/** The first step of its way to the goal if it has a whole path, else the nearest land it can swim straight to; and when it looks again. */
	private Vec3 look(Level level) {
		way = null;
		turns.clear();
		nextLook = mob.tickCount + KEEP;
		BlockPos goal = this.goal;
		if (goal != null) {
			Path path = mob.getNavigation().createPath(goal, 0);
			if (path != null && path.canReach() && path.getNodeCount() > 1) {
				way = path;
				step = 1;    // the first is where it is
				return Vec3.atBottomCenterOf(path.getNodePos(step));
			}
			this.goal = null;
		}
		if (mob.isEyeInFluid(FluidTags.WATER) && breath.covered()) {
			// The land over its head is none it gets to: it swims about until it finds open water.
			nextLook = mob.tickCount + THINK;
			return ahead();
		}
		// The feet of a tall one hang blocks below the water's top one.
		BlockPos top = mob.blockPosition().atY(Mth.floor(SwimDriver.surface(level, mob.position())) - 1);
		List<BlockPos> land = new ArrayList<>();
		for (int dx = -REACH; dx <= REACH; dx++) {
			for (int dz = -REACH; dz <= REACH; dz++) {
				for (int dy = -DOWN; dy <= UP; dy++) {
					BlockPos pos = top.offset(dx, dy, dz);
					if (standable(level, pos)) {
						land.add(pos);
						break;
					}
				}
			}
		}
		land.sort(Comparator.comparingDouble(pos -> flat(top, pos)));
		BlockPos nearest = null;
		boolean[] blocked = new boolean[LINES];
		for (BlockPos pos : land) {
			int line = Math.floorMod(Math.round(Math.atan2(pos.getZ() - top.getZ(), pos.getX() - top.getX())
					/ (2 * Math.PI) * LINES), LINES);
			if (blocked[line] || nearsDanger(Vec3.atBottomCenterOf(pos)) || !clear(level, pos)) {
				continue;
			}
			if (open(level, mob.position(), Vec3.atBottomCenterOf(pos))) {
				barred = false;
				return Vec3.atBottomCenterOf(pos);
			}
			// What stops it there stops it from what lies behind as well.
			blocked[line] = true;
			if (nearest == null) {
				nearest = pos;
			}
		}
		if (nearest == null) {
			nextLook = mob.tickCount + THINK;
			return danger == null ? farther(level, top)
					: mob.position().add(mob.position().subtract(danger).horizontal().normalize().scale(REACH));
		}
		if (barred && danger == null && mob.tickCount >= nextRound) {
			nextRound = mob.tickCount + LOOK_AGAIN;
			Map<BlockPos, BlockPos> columns = land.stream().collect(Collectors.toMap(pos -> pos.atY(0), pos -> pos));
			turns.addAll(WaterWay.afloat(mob, water -> landsFrom(level, water, columns), SwimDriver.draught(mob)));
			if (!turns.isEmpty()) {
				double length = 0;
				Vec3 from = mob.position();
				for (Vec3 turn : turns) {
					length += turn.distanceTo(from);
					from = turn;
				}
				nextLook = mob.tickCount + SECOND + (int) (2 * length / plan.speed() * SECOND);
				return turns.peek();
			}
		}
		// It may get over what is there, if it is low; if it still has not when it looks again, it goes round.
		barred = true;
		return Vec3.atBottomCenterOf(nearest);
	}

	/** Whether it gets straight from that block of water onto land beside it, of which {@code land} has one to a column. */
	private boolean landsFrom(Level level, BlockPos water, Map<BlockPos, BlockPos> land) {
		double beside = mob.getBbWidth() / 2 + 1.5;
		int columns = Mth.floor(beside);
		Vec3 from = Vec3.atBottomCenterOf(water);
		return BlockPos.betweenClosedStream(water.offset(-columns, 0, -columns).atY(0), water.offset(columns, 0, columns).atY(0))
				.map(land::get).anyMatch(pos -> pos != null && flat(water, pos) <= beside * beside && clear(level, pos)
						&& open(level, from, Vec3.atBottomCenterOf(pos)));
	}

	/** Whether that is nearer to what it flees from than it is now. */
	private boolean nearsDanger(Vec3 land) {
		return danger != null && Math.hypot(land.x - danger.x, land.z - danger.z)
				< Math.hypot(mob.getX() - danger.x, mob.getZ() - danger.z);
	}

	private static double flat(BlockPos from, BlockPos to) {
		double dx = to.getX() - from.getX(), dz = to.getZ() - from.getZ();
		return dx * dx + dz * dz;
	}

	/** Whether its body, once up at the height of that land, has room all the straight way to it from there. */
	private boolean open(Level level, Vec3 start, Vec3 land) {
		Vec3 from = new Vec3(start.x, land.y, start.z);
		int steps = (int) Math.ceil(from.distanceTo(land) / LOOK);
		for (int i = 1; i <= steps; i++) {
			if (!level.noCollision(mob, mob.getDimensions(mob.getPose()).makeBoundingBox(from.lerp(land, (double) i / steps))
					.deflate(1.0E-3))) {
				return false;
			}
		}
		return true;
	}

	/** The nearest shore straight over the water along its bearings, in loaded chunks; with none, on the way it faces. */
	private Vec3 farther(Level level, BlockPos top) {
		BlockPos best = null;
		int near = FAR + 1;
		for (int i = 0; i < BEARINGS; i++) {
			double angle = 2 * Math.PI * i / BEARINGS;
			for (int away = 1; away < near; away++) {
				BlockPos column = top.offset((int) Math.round(Math.cos(angle) * away), 0,
						(int) Math.round(Math.sin(angle) * away));
				if (!level.isLoaded(column)) {
					break;
				}
				if (level.getFluidState(column).is(FluidTags.WATER)) {
					continue;
				}
				for (int dy = 0; dy <= UP; dy++) {
					if (standable(level, column.above(dy))) {
						best = column.above(dy);
						near = away;
					}
				}
				break;
			}
		}
		if (best != null) {
			return Vec3.atBottomCenterOf(best);
		}
		return ahead();
	}

	/** On the way it faces, and off it once something blocks that. */
	private Vec3 ahead() {
		float yaw = mob.getYRot() + (mob.horizontalCollision ? TURN : 0);
		return mob.position().add(Vec3.directionFromRotation(0, yaw).scale(REACH));
	}

	/** Whether its whole body is out of the water there: a wide one on the bank still has a side in it. */
	private boolean clear(Level level, BlockPos pos) {
		return !level.containsAnyLiquid(mob.getDimensions(mob.getPose()).makeBoundingBox(Vec3.atBottomCenterOf(pos)));
	}

	/** Dry, with room for its feet and a floor of land under them. */
	private static boolean standable(Level level, BlockPos pos) {
		BlockPos floor = pos.below();
		return level.getFluidState(pos).isEmpty() && level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()
				&& level.getFluidState(floor).isEmpty() && level.getBlockState(floor).isFaceSturdy(level, floor, Direction.UP);
	}
}
