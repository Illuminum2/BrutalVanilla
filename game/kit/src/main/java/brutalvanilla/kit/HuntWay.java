package brutalvanilla.kit;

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
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * How a hunter uses the ground on its way to its prey: whether something hides it, a straight run wherever the ground
 * allows one, over steps too, and what its leap crosses. The game searches a path for it only where that does not do.
 */
final class HuntWay {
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
		running = false;
		pathsUntil = 0;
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

	/** How far its prey is for a leap. What falls away steeper than a slope it could walk down costs it nothing. */
	double leapTo(LivingEntity target) {
		double across = target.position().subtract(mob.position()).horizontalDistance();
		return mob.getY() - target.getY() > across ? across * Mth.SQRT_OF_TWO : mob.distanceTo(target);
	}

	/** The share of its pace it gets on across in a stalk down to its prey: it goes no faster over the ground than on the flat. */
	float downTo(LivingEntity target) {
		double off = mob.distanceTo(target);
		return mob.getY() <= target.getY() || off == 0 ? 1
				: (float) (target.position().subtract(mob.position()).horizontalDistance() / off);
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
