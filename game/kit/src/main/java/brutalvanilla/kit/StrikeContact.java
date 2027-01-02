package brutalvanilla.kit;

import brutalvanilla.kit.GroundPlan.Sweep;
import brutalvanilla.kit.mixin.TeleportAccessor;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Continuous intersection of a moving striking front and the other body's motion over the same server interval. */
final class StrikeContact {
	enum Result { MISS, COVER, CONTACT }

	/** What the animal lined up on. A late crouch or jump changes the target, never the committed aim. */
	record Aim(Vec3 at, double height) {
		double lift(double feet, Sweep sweep, double scale) {
			double bottom = Math.max(sweep.before().bottom(), sweep.hit().bottom()) * scale;
			double dip = Math.clamp(bottom - height, 0, 1);
			return Math.clamp(at.y - feet, -1, 1) - dip;
		}
	}

	/** Server poses at the ends of the interval. */
	record Pose(Vec3 feet, float yaw, Vec3 target, int teleport, Vec3 start) {
		/** A stationary attacker. A moving interval must supply its actual starting feet. */
		Pose(Vec3 feet, float yaw, Vec3 target, int teleport) {
			this(feet, yaw, target, teleport, feet);
		}

		static Pose of(AnimatedMob mob, LivingEntity target) {
			int sequence = target instanceof ServerPlayer player && player.connection instanceof TeleportAccessor connection
					? connection.brutalvanilla$teleportSequence() : 0;
			return new Pose(mob.position(), mob.yBodyRot, target.position(), sequence, mob.oldPosition());
		}
	}

	private StrikeContact() {}

	static Result test(ServerLevel level, Pose before, Pose after, Aim aim, Sweep sweep, double scale, LivingEntity other) {
		// Entity.commonTick records the attacker's starting feet. A server teleport resets that position,
		// whereas movement during the tick (including a push) leaves the start intact.
		double travelSqr = after.feet.distanceToSqr(before.feet);
		if (after.teleport != before.teleport || after.target.distanceToSqr(before.target) > 4
				|| travelSqr > 4 || (travelSqr > 0 && after.start.distanceToSqr(before.feet) > 0)) {
			return Result.MISS;
		}
		var path = StrikeSweep.of(before.yaw, after.yaw, sweep, scale, aim.lift(before.feet.y, sweep, scale));
		Vec3 start = before.target.subtract(before.feet);
		Vec3 end = after.target.subtract(after.feet);
		AABB target = other.getBoundingBox();
		double touch = path.first(start, end, target.getXsize() / 2, target.getYsize(), target.getZsize() / 2);
		if (touch < 0) {
			return Result.MISS;
		}
		// Include the entire approach, even a preceding blocked heading with no target in it.
		StrikeSweep lane = path.lane(touch, start);
		return covered(level, lane, before.feet, before.feet.lerp(after.feet, touch)) ? Result.COVER : Result.CONTACT;
	}

	private static boolean covered(ServerLevel level, StrikeSweep lane, Vec3 from, Vec3 to) {
		// Bound the whole turning lane once. The margin limits the block search only.
		var a = lane.before();
		var b = lane.after();
		double ax = -Math.sin(lane.yaw()), az = Math.cos(lane.yaw());
		double bx = -Math.sin(lane.yaw() + lane.turn()), bz = Math.cos(lane.yaw() + lane.turn());
		double error = lane.cornerError();
		int minX = Mth.floor(Math.nextDown(Math.min(from.x - a.high(-ax, az), to.x - b.high(-bx, bz)) - error));
		int minZ = Mth.floor(Math.nextDown(Math.min(from.z - a.high(-az, ax), to.z - b.high(-bz, bx)) - error));
		int maxX = Mth.floor(Math.max(from.x + a.high(ax, az), to.x + b.high(bx, bz)) + error);
		int maxZ = Mth.floor(Math.max(from.z + a.high(az, ax), to.z + b.high(bz, bx)) + error);
		int minY = Mth.floor(Math.min(from.y + a.bottom(), to.y + b.bottom())) - 1;
		int maxY = Mth.floor(Math.max(from.y + a.top(), to.y + b.top()));
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		for (int x = minX; x <= maxX; x++) {
			for (int z = minZ; z <= maxZ; z++) {
				var chunk = level.getChunkSource().getChunkNow(x >> 4, z >> 4);
				if (chunk == null || !level.isPositionEntityTicking(pos.set(x, minY, z))) {
					return true;
				}
				for (int y = minY; y <= maxY; y++) {
					var state = chunk.getBlockState(pos.set(x, y, z));
					if (state.isAir()) {
						continue;
					}
					for (AABB box : state.getCollisionShape(chunk, pos).toAabbs()) {
						if (y + box.maxY <= Math.min(from.y, to.y)) {
							continue;
						}
						Vec3 base = new Vec3(x + (box.minX + box.maxX) / 2, y + box.minY, z + (box.minZ + box.maxZ) / 2);
						if (lane.blocked(base.subtract(from), base.subtract(to),
								box.getXsize() / 2, box.getYsize(), box.getZsize() / 2)) {
							return true;
						}
					}
				}
			}
		}
		return false;
	}
}
