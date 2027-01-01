package brutalvanilla.kit;

import brutalvanilla.terrain.Footway;
import brutalvanilla.terrain.Footway.Gait;
import brutalvanilla.terrain.Terrain;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * A short lane over loaded ground. If a body cannot fit, try one two-corner detour per turn in the level's
 * allowance. A new sighting can change the final leg. Never ask the game to find or load a longer path.
 */
final class DefenceWay {
	enum State { DIRECT, DETOUR, WAITING, BLOCKED, UNSAFE }
	private static final int OPTIONS = 6;
	private static final double THERE = 0.30;
	private final AnimatedMob mob;
	private final ServerLevel level;
	private final WorldTerrain terrain;
	private final Gait gait;
	private final double width;
	private @Nullable Vec3 first;
	private @Nullable Vec3 second;
	private Vec3 seen;
	private Vec3 planned;
	private Vec3 detourTarget;
	private int checkAt;
	private int choice;
	private long reserved = -1;
	private State state = State.DIRECT;
	private int issues, checks, reviews;
	private double verified;

	DefenceWay(AnimatedMob mob, Vec3 seen) {
		this.mob = mob;
		level = (ServerLevel) mob.level();
		terrain = WorldTerrain.of(level);
		this.seen = planned = detourTarget = seen;
		width = mob.getBbWidth();
		// A charge can cross a step, never a blind drop. Measure standing room even while it is getting up.
		Gait feet = RunWay.gait(mob);
		gait = new Gait(Math.min(1, feet.up()), Math.min(1, feet.down()),
				Mth.ceil(mob.shape().height() * mob.bodyScale() - 0.05));
	}

	void saw(Vec3 target) {
		seen = target;
	}

	State state() {
		return state;
	}

	Vec3 aim() {
		return first == null ? seen : first;
	}

	boolean turns() {
		return first != null;
	}

	/** A viewable neighbour may have stopped simulating entities. Neither a route nor a strike can borrow it. */
	static boolean simulated(ServerLevel level, Vec3 from, Vec3 to, double margin) {
		int x0 = Mth.floor(Math.min(from.x, to.x) - margin) >> 4;
		int x1 = Mth.floor(Math.max(from.x, to.x) + margin) >> 4;
		int z0 = Mth.floor(Math.min(from.z, to.z) - margin) >> 4;
		int z1 = Mth.floor(Math.max(from.z, to.z) + margin) >> 4;
		for (int x = x0; x <= x1; x++) {
			for (int z = z0; z <= z1; z++) {
				if (!level.isPositionEntityTicking(new BlockPos(x << 4, 0, z << 4))
						|| level.getChunkSource().getChunkNow(x, z) == null) {
					return false;
				}
			}
		}
		return true;
	}

	/** Use the game's eye ray and collision shapes without letting the ordinary level lookup request a chunk. */
	static boolean sees(AnimatedMob mob, LivingEntity other) {
		if (mob.level() != other.level() || other.isInvisible()) {
			return false;
		}
		var ray = new ClipContext(mob.getEyePosition(), other.getEyePosition(),
				ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, mob);
		return visible((ServerLevel) mob.level(), ray);
	}

	static boolean visible(ServerLevel level, ClipContext sight) {
		Vec3 from = sight.getFrom(), to = sight.getTo();
		return BlockGetter.traverseBlocks(from, to, sight, (ray, pos) -> {
			var chunk = level.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4);
			if (chunk == null || !level.isPositionEntityTicking(pos)) {
				return false;
			}
			var shape = ray.getBlockShape(chunk.getBlockState(pos), chunk, pos);
			return shape.clip(from, to, pos) == null ? null : Boolean.FALSE;
		}, ray -> true);
	}

	/** Repeat the game's support test on the current footprint. Blocks can change after the physics step. */
	static boolean planted(ServerLevel level, AnimatedMob mob) {
		return mob.onGround() && !mob.isInWater() && supported(level, mob);
	}

	/** On the first tick of a fresh spawn, the game has not set onGround yet. */
	static boolean supported(ServerLevel level, AnimatedMob mob) {
		var body = mob.getBoundingBox();
		var sole = new AABB(body.minX, body.minY - 1E-6, body.minZ, body.maxX, body.minY, body.maxZ);
		return simulated(level, mob.position(), mob.position(), mob.getBbWidth() / 2)
				&& level.findSupportingBlock(mob, sole).isPresent();
	}

	DefenceStep.Grip grip() {
		if (!mob.onGround()) {
			return DefenceStep.Grip.NORMAL;
		}
		BlockPos at = mob.getBlockPosBelowThatAffectsMyMovement();
		var chunk = level.getChunkSource().getChunkNow(at.getX() >> 4, at.getZ() >> 4);
		return chunk == null ? DefenceStep.Grip.NORMAL
				: DefenceStep.Grip.on(chunk.getBlockState(at).getBlock().getFriction()).onSlope(mob.slopeFactor());
	}

	String work() {
		return "reviews=" + reviews + "|lines=" + checks + "|failures=" + issues
				+ "|remaining=" + verified + "|due=" + checkAt + "|alternative=" + choice;
	}

	State plan(double stop, double speed, boolean stalled, boolean risen) {
		if (risen && (state == State.BLOCKED || state == State.UNSAFE || state == State.WAITING)) {
			checkAt = choice = 0;
			state = State.DIRECT;
		}
		Vec3 from = mob.position();
		boolean reachedCorner = first != null && first.subtract(from).horizontalDistance() <= THERE;
		if (reachedCorner) {
			first = second;
			second = null;
			checkAt = 0;
		}
		if (stalled && state != State.WAITING) {
			failed();
		}
		if (state == State.WAITING) {
			return nextCorner(from);
		}
		// A lane review can record a new sighting while the wall still blocks a shortcut. At the turn,
		// compare against the sighting that set the corners, not the last review of the current leg.
		boolean moved = (reachedCorner ? detourTarget : planned).distanceToSqr(seen) > 1;
		if (moved && first != null) {
			if (open(from, seen)) {
				first = second = null;
				state = State.DIRECT;
			} else {
				state = State.DETOUR;
			}
		}
		Vec3 towards = aim().subtract(from).horizontal();
		double distance = towards.horizontalDistance();
		double left = Math.max(0, distance - (turns() ? 0 : stop));
		if (mob.tickCount >= checkAt || moved || speed > 0 && verified < speed * 2) {
			reviews++;
			planned = seen;
			// Check where the leading edge will end, while there is still room to turn. A wall just beyond
			// the intended centre can prevent the final stride and leave no space to begin a detour.
			Vec3 direction = towards.normalize();
			double span = left > 0 ? Math.min(distance, left + edge(direction)) : 0;
			Vec3 to = from.add(direction.scale(span));
			if (!open(from, to)) {
				failed();
				return state;
			}
			verified = left;
			checkAt = mob.tickCount + DefenceStep.review(left, speed);
		}
		verified = Math.max(0, verified - speed);
		return state;
	}

	void failed() {
		issues++;
		first = second = null;
		if (state != State.UNSAFE) {
			state = choice >= OPTIONS ? State.BLOCKED : State.WAITING;
		}
	}

	private State nextCorner(Vec3 from) {
		if (!mob.onGround()) {
			return State.WAITING;
		}
		long now = mob.level().getGameTime();
		// If the animal missed its turn, reserve another. Late searches cannot pile up on landing.
		if (reserved < now) {
			reserved = DefenceTurns.of(level).detourAt(now);
		}
		if (now < reserved) {
			return State.WAITING;
		}
		reserved = -1;
		Vec3 delta = seen.subtract(from).horizontal();
		Vec3 side = new Vec3(-delta.z, 0, delta.x).normalize();
		int direction = ((mob.getId() + choice) & 1) == 0 ? 1 : -1;
		double aside = direction * (width + 0.75 + 1.6 * (choice / 2));
		choice++;
		Vec3 near = from.add(delta.scale(0.13)).add(side.scale(aside));
		// Give the shoulders room to clear the obstacle before turning back onto the final leg.
		Vec3 far = from.add(delta.scale(0.88)).add(side.scale(aside));
		if (open(from, near) && open(near, far) && open(far, seen)) {
			detourTarget = seen;
			first = near;
			second = far;
			state = State.DETOUR;
			checkAt = 0;
		} else {
			state = choice >= OPTIONS ? State.BLOCKED : State.WAITING;
		}
		return state;
	}

	/** Recheck the next leading edge every tick, including the distance needed to coast to a stop. */
	boolean clear(Vec3 heading, double step) {
		Vec3 from = mob.position();
		double coast = grip().coast(mob.getDeltaMovement().horizontalDistance(), step);
		return open(from, from.add(heading.scale(edge(heading) + Math.max(0.12, coast))));
	}

	private double edge(Vec3 heading) {
		return width / 2 * (Math.abs(heading.x) + Math.abs(heading.z));
	}

	/** The next step, from the loaded block itself. Do not jump at a tall obstruction or unknown ground. */
	boolean stepAhead(Vec3 heading, double speed) {
		BlockPos at = BlockPos.containing(mob.position().add(heading.scale(width / 2 + 0.4 + speed * 3)));
		var chunk = level.getChunkSource().getChunkNow(at.getX() >> 4, at.getZ() >> 4);
		if (chunk == null || !level.isPositionEntityTicking(at)
				|| !chunk.getBlockState(at.above()).getCollisionShape(chunk, at.above()).isEmpty()) {
			return false;
		}
		var shape = chunk.getBlockState(at).getCollisionShape(chunk, at);
		return !shape.isEmpty() && at.getY() + shape.max(Direction.Axis.Y) - mob.getY() > mob.maxUpStep();
	}

	private boolean open(Vec3 from, Vec3 to) {
		double dx = to.x - from.x, dz = to.z - from.z;
		double span = Math.hypot(dx, dz);
		if (span < 1E-4) {
			return true;
		}
		double x = dx / span, z = dz / span;
		double side = width / 2 * (Math.abs(x) + Math.abs(z));
		if (!simulated(level, from, to, side)) {
			state = State.UNSAFE;
			return false;
		}
		for (double line : Footway.lines(width, x, z)) {
			double ox = -z * line, oz = x * line;
			checks++;
			Footway way = Footway.follow(terrain, from.x + ox, from.y, from.z + oz,
					to.x + ox, to.z + oz, gait);
			if (!way.arrives()) {
				if (way.stop() == Terrain.Stuff.HARM || way.stop() == Terrain.Stuff.OPEN || way.stop() == Terrain.Stuff.WATER) {
					state = State.UNSAFE;
				}
				return false;
			}
		}
		return true;
	}
}
