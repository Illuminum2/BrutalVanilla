package brutalvanilla.kit;

import brutalvanilla.kit.GroundProgress.Intent;
import brutalvanilla.kit.GroundProgress.Outcome;
import brutalvanilla.kit.GroundProgress.Owner;
import brutalvanilla.kit.GroundProgress.Phase;
import brutalvanilla.terrain.Footway;
import brutalvanilla.terrain.Terrain.Stuff;
import java.util.Arrays;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** The transient goal, motion and result of one animal. The plan and the needs still live in its routine. */
final class GroundActions {
	final GroundMovement options;
	final ThreatMemory observations = new ThreatMemory();
	private final AnimatedMob mob;
	private final ServerLevel level;
	private Intent intent = Intent.IDLE;
	private Phase phase = Phase.WAITING;
	private Owner owner = Owner.STILL;
	private Intent previous = Intent.IDLE;
	private Outcome outcome = Outcome.NONE;
	private long started;
	private long resolved = -1;
	private long tick = -1;
	private int checks;
	private long checkedAt = -1;
	private int stalled;
	/** Sixteen chunk slots cover a local search. No block, contact or landing is cached. */
	private final long[] columns = new long[16];
	private final boolean[] ticking = new boolean[16];
	private boolean falling;

	GroundActions(AnimatedMob mob, GroundMovement options) {
		this.mob = mob;
		this.options = options;
		level = (ServerLevel) mob.level();
		started = level.getGameTime();
	}

	GroundProgress progress(@Nullable BlockPos landing) {
		return new GroundProgress(intent, phase, owner, started, previous, outcome, resolved, checks, landing);
	}

	/** A return to ticking cannot resume a stale route or use sightings from before the gap. */
	boolean resume(int remember) {
		long now = level.getGameTime();
		boolean first = tick < 0;
		boolean gap = tick >= 0 && now > tick + 1;
		tick = now;
		beginChecks();
		observations.expire(now, remember);
		if (gap) {
			falling = false;
			observations.clear();
			finish(Outcome.INTERRUPTED);
		}
		// A save carries velocity, but no crossing or threat. Let the body land before
		// choosing another route. A valid grip on bark resumes under the tree's control.
		if ((first || gap) && options.leap() != null && !mob.isNoGravity() && !mob.isInWater()) {
			checks++;
			falling = !DefenceWay.supported(level, mob);
		}
		return gap;
	}

	void pursue(Intent next, Phase stage, Owner movement) {
		if (next != intent) {
			if (intent != Intent.IDLE && resolved < started) {
				finish(Outcome.INTERRUPTED);
			}
			started = tick;
			intent = next;
			stalled = 0;
		}
		phase = stage;
		owner = movement;
	}

	/** After an interrupted jump, hold its intent but give the body wholly to gravity. */
	void letGo() {
		falling = !planted() && !mob.isInWater();
	}

	boolean falling() {
		if (falling && (mob.isInWater() || planted())) {
			falling = false;
		}
		return falling;
	}

	void recover() {
		phase = Phase.RECOVERY;
		owner = Owner.GRAVITY;
	}

	void waitForRoom() {
		if (phase != Phase.RECOVERY || owner != Owner.STILL || outcome != Outcome.BLOCKED) {
			finish(Outcome.BLOCKED);
		}
		phase = Phase.RECOVERY;
		owner = Owner.STILL;
	}

	void finish(Outcome result) {
		result(intent, result);
	}

	void result(Intent goal, Outcome result) {
		previous = goal;
		outcome = result;
		resolved = level.getGameTime();
	}

	void defence(GroundDefence.Outcome result) {
		Outcome next = switch (result) {
			case BLUFF -> Outcome.BLUFF;
			case IMPACT -> Outcome.IMPACT;
			case MISS -> Outcome.MISS;
			case REFUSED -> Outcome.REFUSED;
			case COVER -> Outcome.COVER;
			case BLOCKED -> Outcome.BLOCKED;
			case UNSAFE -> Outcome.UNSAFE;
			case TURN -> Outcome.TURN;
			case LOST -> Outcome.LOST_TARGET;
			case INTERRUPTED -> Outcome.INTERRUPTED;
		};
		if (previous != Intent.DEFEND || resolved < started || outcome != next) {
			result(Intent.DEFEND, next);
		}
	}

	/** Navigation and direct moves run before the routine. Count both in the same server tick. */
	private void beginChecks() {
		long now = level.getGameTime();
		if (checkedAt != now) {
			checks = 0;
			Arrays.fill(columns, Long.MIN_VALUE);
			checkedAt = now;
		}
	}

	/** Cheap per-column gate before consulting a host's block or place adapter. */
	boolean available(BlockPos pos) {
		beginChecks();
		int x = pos.getX() >> 4, z = pos.getZ() >> 4;
		int slot = (x & 3) * 4 + (z & 3);
		long key = (long) x << 32 | z & 0xFFFFFFFFL;
		if (columns[slot] != key) {
			checks++;
			columns[slot] = key;
			ticking[slot] = level.isPositionEntityTicking(pos) && level.getChunkSource().getChunkNow(x, z) != null;
		}
		return ticking[slot];
	}

	boolean corridor(Vec3 from, Vec3 to, double margin) {
		beginChecks();
		checks++;
		return DefenceWay.simulated(level, from, to, margin);
	}

	boolean planted() {
		beginChecks();
		checks++;
		return DefenceWay.planted(level, mob);
	}

	/** Only the current leg commits movement. Future legs are checked again on approach. */
	boolean advance(Vec3 target) {
		Vec3 from = mob.position();
		if (tick >= 0 && level.getGameTime() > tick + 1 || !corridor(from, target, mob.getBbWidth() / 2)) {
			finish(Outcome.UNSAFE);
			return false;
		}
		if (!mob.onGround() || mob.isInWater() || mob.defenceGuard != null || owner == Owner.DEFENCE) {
			return true;
		}
		// Cheap local recheck of the floor a path was built on. Leave water entry to the crossing routine.
		Vec3 direction = target.subtract(from).horizontal();
		double length = direction.length();
		if (length > 1E-4) {
			double ahead = mob.getBbWidth() / 2 + Math.max(1, 2 * mob.getDeltaMovement().horizontalDistance());
			Vec3 to = length <= ahead ? target : from.add(direction.scale(ahead / length));
			var step = Footway.follow(WorldTerrain.of(level), from.x, from.y, from.z, to.x, to.z, RunWay.gait(mob));
			if (step.stop() == Stuff.OPEN || step.stop() == Stuff.HARM) {
				finish(Outcome.UNSAFE);
				return false;
			}
		}
		return true;
	}

	/** On a calm path the body follows the chosen heading, even when the feet wait for the turn. */
	boolean strolling() {
		return intent == Intent.WANDER && owner == Owner.PATH && mob.onGround();
	}

	/** A stroll may start behind the animal. Face the next node before walking. */
	boolean turningToStroll() {
		var move = mob.getMoveControl();
		if (!strolling() || !move.hasWanted()) {
			return false;
		}
		double dx = move.getWantedX() - mob.getX();
		double dz = move.getWantedZ() - mob.getZ();
		if (dx * dx + dz * dz < 1E-6) {
			return false;
		}
		float yaw = (float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90;
		float off = Mth.wrapDegrees(yaw - mob.yBodyRot);
		if (Math.abs(off) <= GroundRoutine.TURN) {
			mob.setYRot(yaw);
			return false;
		}
		mob.setYRot(mob.yBodyRot + Math.copySign(GroundRoutine.TURN, off));
		mob.setYBodyRot(mob.getYRot());
		move.setWait();
		return true;
	}

	/** Abort an invalidated next step without waiting for a full search or the game's stuck timeout. */
	boolean follow(Path path) {
		Vec3 next = path.getNextEntityPos(mob);
		if (!advance(next)) {
			return false;
		}
		if (!mob.onGround() || mob.isInWater()) {
			return true;
		}
		boolean stuck = mob.horizontalCollision && Math.hypot(mob.getX() - mob.xo, mob.getZ() - mob.zo) < 0.01;
		stalled = stuck ? stalled + 1 : 0;
		// Give the existing step and jump controls two ordinary reviews to get clear.
		if (stalled >= 20) {
			finish(Outcome.BLOCKED);
			stalled = 0;
			return false;
		}
		if (next.y < mob.getY() - RunWay.gait(mob).down() - 0.5) {
			finish(Outcome.UNSAFE);
			return false;
		}
		return true;
	}
}
