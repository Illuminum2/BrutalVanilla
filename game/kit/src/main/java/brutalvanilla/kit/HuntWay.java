package brutalvanilla.kit;

import brutalvanilla.kit.HuntRoutine.Profile;
import brutalvanilla.terrain.Approach;
import brutalvanilla.terrain.Approach.Point;
import brutalvanilla.terrain.Escape;
import brutalvanilla.terrain.Footway;
import brutalvanilla.terrain.Footway.Gait;
import brutalvanilla.terrain.PackChase;
import brutalvanilla.terrain.Sight;
import brutalvanilla.terrain.Terrain;
import brutalvanilla.terrain.Terrain.Stuff;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * How a hunter uses the ground on its way to its prey: the side its stalk comes from ({@link Approach}), a straight run
 * wherever the ground allows one, over steps too, and what its leap crosses. The game searches a path for it only where
 * that does not do.
 */
final class HuntWay {
	/** Ticks between two looks for the best side, at the least and at the most, and blocks its prey may move meanwhile. */
	private static final int AGAIN = 40, STALE = 200;
	private static final double MOVED = 3;
	/** The cosine of the turn of prey that fights back after which it looks again. */
	private static final double TURNED = 0.5;
	/** Ticks one hunt goes round for in all, as grazing prey turns and walks on: then it goes at it from where it is. */
	private static final int ROUND = 800;
	/** The longest path to a point of its way, by the straight line to it: no side is worth more. */
	private static final double LONGEST = 2;
	/** Blocks off its prey up to which it looks for one. */
	private static final double FARTHEST = 24;
	/** Blocks around a point of its way that count as there. */
	private static final double THERE = 1.2;
	/** {@link Approach.Hunter#toll} of one that lies in ambush, and of one that runs its prey down. */
	private static final double AMBUSHER = 0.015, PURSUER = 0.06;
	/** The deepest drop it takes on a straight run or in its leap: no fall hurts. */
	private static final int DROP = 3;
	/** Blocks it jumps up on a straight run; up more, as one of the cliffs hops, only a path takes it. */
	private static final int JUMP = 1;
	/** Blocks its prey may stand higher or lower than the ground its run ends on: it may be in a hop. */
	private static final double LEVEL = 1.5;
	/** The longest it aims ahead of running prey, in ticks and as a share of the way to it. */
	private static final double AHEAD = 20, AHEAD_SHARE = 0.5;
	/** Blocks in a tick from which on its prey runs, and widths of its body between two of a pack at it. */
	private static final double RUNS = 0.08, APART = 1.5;
	/** Blocks in front of it at which it jumps up a step. */
	private static final double STEP_AHEAD = 0.4;
	/** The least it gets on between two thinks on a straight run, and the ticks it keeps to paths after less. */
	private static final double GETS_ON = 0.3;
	private static final int KEEPS_TO_PATHS = 60;

	private final AnimatedMob mob;
	private @Nullable Approach approach;
	/** The point of its way it goes to next. */
	private int next;
	private int lookedAt;
	private int round;
	private Vec3 preyAt = Vec3.ZERO;
	private Vec3 preyLooked = Vec3.ZERO;
	/** Whether a straight run is under way, where to, where it was at its last think, and the age until which it takes none. */
	private boolean running;
	private Vec3 goal = Vec3.ZERO;
	private Vec3 last = Vec3.ZERO;
	private int pathsUntil;

	HuntWay(AnimatedMob mob) {
		this.mob = mob;
	}

	/** A new hunt. */
	void reset() {
		approach = null;
		lookedAt = mob.tickCount - AGAIN;
		round = 0;
		preyAt = Vec3.ZERO;
		running = false;
		pathsUntil = 0;
	}

	/** Why it comes from the side it does, null while it goes straight at its prey. */
	@Nullable String side() {
		return approach == null ? null : approach.reason();
	}

	/** Whether something solid stands between the prey's eyes and the hunter's middle. */
	boolean hiddenFrom(LivingEntity target) {
		return !Sight.clear(terrain(), target.getX(), target.getEyeY(), target.getZ(), mob.getX(),
				mob.getY() + mob.getBbHeight() / 2, mob.getZ());
	}

	/** The speed it goes on at from here, on a path under way at once and on a straight run from its next think. */
	void pace(float speed) {
		mob.getNavigation().setSpeedModifier(mob.speedModifier(speed));
	}

	/**
	 * One tick of a stalk that comes from a better side than the straight one; false where there is none, or once it is
	 * there.
	 *
	 * @param prey   what the target is as prey
	 * @param fights whether it is not to be met face to face
	 */
	boolean goesRound(LivingEntity target, Profile prey, boolean fights, double strike, boolean ambushes, float speed) {
		double off = target.position().subtract(mob.position()).horizontalDistance();
		if (off <= strike || off > FARTHEST || round >= ROUND) {
			approach = null;
			return false;
		}
		if (mob.thinks()) {
			look(target, prey, fights, strike, ambushes);
		}
		if (approach == null) {
			return false;
		}
		round++;
		Point to = approach.way().get(next);
		if (Math.hypot(to.x() - mob.getX(), to.z() - mob.getZ()) <= THERE) {
			if (++next == approach.way().size()) {
				approach = null;
				// From here it goes at it, whatever another look would say.
				lookedAt = mob.tickCount + STALE;
				return false;
			}
			to = approach.way().get(next);
			mob.getNavigation().stop();
			mob.stopMove();
		}
		steps();
		if (!mob.onGround() || !mob.thinks() && (mob.isMoving() || !mob.getNavigation().isDone())) {
			return true;
		}
		Vec3 point = new Vec3(to.x(), to.y(), to.z());
		if (!runs(point, point.y, speed) && mob.getNavigation().isDone()) {
			mob.stopMove();
			Path path = mob.getNavigation().createPath(BlockPos.containing(point), 1);
			if (path == null || !path.canReach() || path.getNodeCount() > LONGEST * point.distanceTo(mob.position())) {
				approach = null;
				lookedAt = mob.tickCount + STALE;
				return false;
			}
			mob.getNavigation().moveTo(path, mob.speedModifier(speed));
		}
		return true;
	}

	private void look(LivingEntity target, Profile prey, boolean fights, double strike, boolean ambushes) {
		int since = mob.tickCount - lookedAt;
		Vec3 looks = Vec3.directionFromRotation(0, target.getYHeadRot());
		if (since < AGAIN || since < STALE && target.position().closerThan(preyAt, MOVED)
				&& !(fights && looks.dot(preyLooked) < TURNED)) {
			return;
		}
		lookedAt = mob.tickCount;
		preyAt = target.position();
		preyLooked = looks;
		Approach better = Approach.plan(terrain(),
				new Approach.Hunter(mob.getX(), mob.getY(), mob.getZ(), gait(), strike, mob.getBbHeight() / 2,
						ambushes ? AMBUSHER : PURSUER),
				new Approach.Prey(target.getX(), target.getY(), target.getZ(), target.getEyeHeight(), looks.x, looks.z, fights,
						flees(target, prey), SlopePace.slows(target)), approach);
		if (better == null && approach == null) {
			// It goes straight at its prey as before, without a halt.
			return;
		}
		if (better == null || approach == null || !better.from().equals(approach.from())) {
			approach = better;
			next = 0;
			mob.getNavigation().stop();
			mob.stopMove();
		}
	}

	private static Escape.Kind flees(LivingEntity target, Profile prey) {
		return target instanceof Mob mob
				? EscapeRun.kind(mob, EscapeRun.LEG, false, prey.refuges().contains("cliff"), prey.refuges().contains("water"))
				: new Escape.Kind(new Gait(1, DROP, 2), target.getBbWidth(), EscapeRun.LEG, false, 0, false, false);
	}

	/** Runs at its prey, at where it will be if the ground is free there; false where only a path may lead to it. */
	boolean runsAt(LivingEntity target, Vec3 to, float speed) {
		Vec3 pace = new Vec3(target.getX() - target.xo, 0, target.getZ() - target.zo);
		double off = to.subtract(mob.position()).horizontalDistance();
		double ticks = Math.min(AHEAD, off / speed * AnimatedMob.TICKS_PER_SECOND);
		Vec3 ahead = pace.scale(ticks);
		double far = ahead.length();
		if (far > AHEAD_SHARE * off) {
			ahead = ahead.scale(AHEAD_SHARE * off / far);
		}
		return far > 1 && runs(to.add(ahead), Double.NaN, speed) || runs(to, to.y, speed);
	}

	/** Where it runs as one of a pack after this prey, itself among them. */
	Vec3 inPack(List<AnimatedMob> pack, LivingEntity target) {
		Vec3 pace = new Vec3(target.getX() - target.xo, 0, target.getZ() - target.zo);
		Vec3 heads = pace.length() < RUNS ? Vec3.ZERO : pace.normalize();
		PackChase.Point to = PackChase.place(terrain(), gait(), pack.stream().map(HuntWay::point).toList(), pack.indexOf(mob),
				new PackChase.Prey(point(target), heads.x, heads.z), APART * mob.getBbWidth());
		return new Vec3(to.x(), to.y(), to.z());
	}

	private static PackChase.Point point(LivingEntity of) {
		return new PackChase.Point(of.getX(), of.getY(), of.getZ());
	}

	/** @param y the height it must come out at, NaN for any */
	private boolean runs(Vec3 to, double y, float speed) {
		if (running && mob.isMoving() && mob.horizontalCollision && mob.position().closerThan(last, GETS_ON)) {
			// Something the look at the ground does not know, such as a fence.
			pathsUntil = mob.tickCount + KEEPS_TO_PATHS;
		}
		last = mob.position();
		running = mob.tickCount >= pathsUntil && open(to, y);
		if (running) {
			mob.move(to, speed);
			goal = to;
		}
		return running;
	}

	/** Whether the ground carries both its sides all the way. */
	private boolean open(Vec3 to, double y) {
		Vec3 way = to.subtract(mob.position()).horizontal().normalize();
		Vec3 side = new Vec3(-way.z, 0, way.x).scale(mob.getBbWidth() / 2);
		return carries(side, to, y) && carries(side.scale(-1), to, y) && (mob.getBbWidth() <= 1 || carries(Vec3.ZERO, to, y));
	}

	private boolean carries(Vec3 side, Vec3 to, double y) {
		Footway run = follow(side, to);
		return run.arrives() && run.highest() <= JUMP && !(Math.abs(run.y() - y) > LEVEL);
	}

	private Footway follow(Vec3 side, Vec3 to) {
		return Footway.follow(terrain(), mob.getX() + side.x, mob.getY(), mob.getZ() + side.z, to.x + side.x, to.z + side.z, gait());
	}

	/** Each tick of a straight run: jumps up the step in front of it, before it runs into it. */
	void steps() {
		if (!running || !mob.isMoving() || !mob.onGround()) {
			return;
		}
		Vec3 way = goal.subtract(mob.position()).horizontal();
		if (way.horizontalDistance() < STEP_AHEAD) {
			return;
		}
		Vec3 front = mob.position().add(way.normalize().scale(mob.getBbWidth() / 2 + STEP_AHEAD));
		if (mob.horizontalCollision || steps(BlockPos.containing(front))) {
			mob.getJumpControl().jump();
		}
	}

	private boolean steps(BlockPos at) {
		VoxelShape shape = mob.level().getBlockState(at).getCollisionShape(mob.level(), at);
		return !shape.isEmpty() && at.getY() + shape.max(Direction.Axis.Y) - mob.getY() > mob.maxUpStep();
	}

	// --- Its leap --------------------------------------------------------------------------------------------

	/** Whether a leap at its prey crosses nothing it would fall into; what stands in the way only ends the leap. */
	boolean mayLeapAt(LivingEntity target) {
		Footway leap = follow(Vec3.ZERO, target.position());
		return leap.arrives() || leap.stop() == Stuff.SOLID;
	}

	/** How far its prey is for a leap: a drop to it costs nothing, so from above it leaps farther. */
	double leapTo(LivingEntity target) {
		return mob.getY() - target.getY() > 1 ? target.position().subtract(mob.position()).horizontalDistance()
				: mob.distanceTo(target);
	}

	/** Whether there is ground close enough under it one step of its leap on, from a height it could have left from. */
	boolean landsAfter(Vec3 step, double from) {
		Vec3 to = mob.position().add(step);
		return Footway.standing(terrain(), Mth.floor(to.x), Mth.floor(Math.min(from, mob.getY()) + 0.01), Mth.floor(to.z),
				new Gait(2, DROP, 1)) != Footway.NOWHERE;
	}

	private Terrain terrain() {
		return WorldTerrain.of((ServerLevel) mob.level());
	}

	private Gait gait() {
		return RunWay.gait(mob);
	}
}
