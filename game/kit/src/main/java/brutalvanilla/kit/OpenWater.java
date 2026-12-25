package brutalvanilla.kit;

import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * How an animal keeps away in the water it fled to ({@link GroundRefuge}): it swims on until its danger is out of reach
 * and never lies still in plain view, but watches the danger and paddles to and fro. As its stay passes it lets the
 * danger nearer again, and so comes back by degrees. Its {@link GroundCrossing} keeps it afloat.
 *
 * <p>It looks each half second, at most some 330 blocks. shortcut: a few blocks at a time, so it does not find its way
 * out of a bay.
 */
final class OpenWater {
	/** Blocks it keeps from its danger at first, and as its stay ends; provisional. */
	private static final double FAR = 12, NEAR = 6;
	/** Ticks between two looks, and between two short paddles, at least and at most. */
	private static final int THINK = 10, IDLE_LOW = 40, IDLE_HIGH = 120;
	private static final int BEARINGS = 8, STEP = 4;
	/** Blocks of water it wants on every side, and what each is worth in blocks from its danger. */
	private static final int OUT = 3;
	private static final double OUT_WORTH = 3;
	/** Blocks of a paddle, and its share of the swim's speed. */
	private static final double PADDLE = 1.5;
	private static final float SLOW = 0.35F;
	private static final double REACHED = 0.3;
	/** Degrees a tick it turns to its danger. */
	private static final float TURN = 6;
	private static final int SECOND = 20;

	private final AnimatedMob mob;
	private final Random random;
	/** Blocks per second. */
	private final float speed;
	private @Nullable Vec3 to;
	private boolean away;
	private int nextLook, nextPaddle;

	OpenWater(AnimatedMob mob, float speed, Random random) {
		this.mob = mob;
		this.speed = speed;
		this.random = random;
	}

	void begin() {
		to = null;
		nextLook = 0;
		nextPaddle = mob.tickCount + between();
	}

	/** Every tick in the water; {@code left}: the share of its stay that is still to come. */
	void tick(Vec3 danger, double left) {
		if (mob.tickCount >= nextLook) {
			nextLook = mob.tickCount + THINK;
			look(danger, NEAR + (FAR - NEAR) * left);
		}
		Vec3 way = to == null ? Vec3.ZERO : to.subtract(mob.position()).horizontal();
		if (way.length() < REACHED) {
			to = null;
			way = Vec3.ZERO;
		}
		double step = Math.min(way.length(), (away ? speed : speed * SLOW) / SECOND);
		Vec3 push = way.normalize().scale(step);
		mob.setDeltaMovement(push.x, mob.getDeltaMovement().y, push.z);
		Vec3 facing = to != null && away ? way : danger.subtract(mob.position());
		float yaw = Mth.approachDegrees(mob.yBodyRot, (float) Math.toDegrees(Math.atan2(facing.z, facing.x)) - 90, TURN);
		mob.setYRot(yaw);
		mob.setYBodyRot(yaw);
		mob.setYHeadRot(yaw);
	}

	private void look(Vec3 danger, double keep) {
		BlockPos here = surface();
		double most = worth(here, mob.position(), danger, keep);
		Vec3 best = null;
		for (int i = 0; i < BEARINGS; i++) {
			Vec3 ahead = Vec3.directionFromRotation(0, i * 360F / BEARINGS);
			Vec3 at = open(here, ahead, STEP);
			double worth = at == null ? 0 : worth(BlockPos.containing(at), at, danger, keep);
			if (worth > most + 1) {
				most = worth;
				best = at;
			}
		}
		if (best != null) {
			to = best;
			away = true;
		} else if (to == null && mob.tickCount >= nextPaddle) {
			nextPaddle = mob.tickCount + between();
			boolean back = mob.position().subtract(danger).horizontalDistance() > keep + PADDLE;
			float first = back ? (float) Math.toDegrees(Math.atan2(danger.z - mob.getZ(), danger.x - mob.getX())) - 90
					: random.nextFloat() * 360;
			// Straight back may be too near the bank: then along it, or out again.
			for (int turn = 0; turn < 360 && to == null; turn += 90) {
				Vec3 at = open(here, Vec3.directionFromRotation(0, first + turn), PADDLE);
				if (at != null && worth(BlockPos.containing(at), at, danger, keep) >= most - 1) {
					to = at;
					away = false;
				}
			}
		}
	}

	/** Blocks from the danger, as far as it wants to be, and more for water on every side. */
	private double worth(BlockPos pos, Vec3 at, Vec3 danger, double keep) {
		return Math.min(keep, at.subtract(danger).horizontalDistance()) + OUT_WORTH * GroundRefuge.fromBank(mob.level(), pos, OUT);
	}

	/** The place that many blocks on, null where water too shallow to swim in or something else lies on the way. */
	private @Nullable Vec3 open(BlockPos here, Vec3 ahead, double blocks) {
		Vec3 from = Vec3.atBottomCenterOf(here);
		for (int i = 1; i <= Math.ceil(blocks); i++) {
			if (!GroundRefuge.deep(mob, BlockPos.containing(from.add(ahead.scale(Math.min(i, blocks)))))) {
				return null;
			}
		}
		return from.add(ahead.scale(blocks));
	}

	/** The top block of the water it is in. */
	private BlockPos surface() {
		Level level = mob.level();
		BlockPos top = mob.blockPosition();
		while (level.getFluidState(top.above()).is(FluidTags.WATER)) {
			top = top.above();
		}
		return top;
	}

	private int between() {
		return IDLE_LOW + random.nextInt(IDLE_HIGH - IDLE_LOW);
	}
}
