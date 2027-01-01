package brutalvanilla.kit;

import brutalvanilla.anim.Clip;
import brutalvanilla.kit.GroundPlan.Defend;
import brutalvanilla.kit.GroundPlan.Sweep;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** One front defence. The driver owns the choice and the cooldown. This attempt owns all steering until recovery. */
final class GroundDefence implements DefenceTurns.Contact {
	enum Outcome { BLUFF, IMPACT, REFUSED, MISS, COVER, BLOCKED, UNSAFE, TURN, LOST, INTERRUPTED }
	private enum Phase { RISE, APPROACH, COMMITTED, RECOVERY, DONE }

	private static final int MEMORY = 100;
	private static final int MAX_APPROACH = 180;
	private static final double BITE = 0.25;
	private static final int FOLLOW_THROUGH = 3;

	private final AnimatedMob mob;
	private final LivingEntity target;
	private final Defend plan;
	private final Sweep sweep;
	private final boolean bluff;
	private final DefenceWay way;
	private final Clip gait;
	private final Clip strike;
	private final int hitTicks;
	private final double stop;
	private final double top;
	private final int start;
	private Vec3 seen;
	private int sighting;
	private long lastTick;
	private Phase phase = Phase.RISE;
	private boolean brakingBluff;
	private int stall;
	private float yaw;
	private double pace;
	private int committed;
	private StrikeContact.@Nullable Aim committedAim;
	private boolean mark;
	private int resolved;
	private @Nullable Outcome outcome;
	private StrikeContact.@Nullable Pose previous;

	GroundDefence(AnimatedMob mob, LivingEntity target, Defend plan, Sweep sweep, boolean bluff, double shortOf) {
		this.mob = mob;
		this.target = target;
		this.plan = plan;
		this.sweep = sweep;
		this.bluff = bluff;
		seen = mob.position();
		way = new DefenceWay(mob, seen);
		sighting = -1;
		start = mob.tickCount;
		lastTick = mob.level().getGameTime();
		gait = mob.rig().clip(plan.front().gait());
		strike = mob.rig().clip(plan.strike());
		hitTicks = Mth.ceil(strike.mark("hit") * 20);
		double reach = sweep.hit().far() * mob.bodyScale() + target.getBbWidth() / 2 - BITE;
		stop = bluff ? shortOf : reach;
		top = plan.speed() / 20.0;
		yaw = mob.getYRot();
		mob.getNavigation().stop();
		brake();
		if (mob.action() != null) {
			mob.hurry(MobAnimation.DEFAULT_HURRY);
		}
	}

	boolean done() {
		return phase == Phase.DONE;
	}

	@Nullable Outcome outcome() {
		return outcome;
	}

	String gait() {
		return pace > 0 ? gait.name() : "stand";
	}

	void mark() {
		if (phase == Phase.COMMITTED && mob.action() == strike && outcome == null) {
			mark = true;
		}
	}

	void tick() {
		long before = DefenceTrace.ENABLED ? System.nanoTime() : 0;
		long now = mob.level().getGameTime();
		if (now > lastTick + 1 && phase == Phase.COMMITTED) {
			recover(Outcome.UNSAFE);
		} else if (now > lastTick + 1 && phase != Phase.RECOVERY) {
			end(Outcome.LOST);
		} else if (phase == Phase.COMMITTED || phase == Phase.RECOVERY) {
			advanceStrike();
		} else {
			approach();
		}
		lastTick = now;
		if (DefenceTrace.ENABLED) {
			long elapsed = System.nanoTime() - before;
			mob.traceDefence(target);
			DefenceTrace.log(mob, target, "step", "trial", way.state().name(), pace,
					"intent=DEFEND|start=" + start + "|reason=" + phase + "|outcome=" + outcome + "|bluff=" + bluff
					+ "|gait=" + gait() + "|mark=" + mark + "|seen=" + seen + "|aim=" + way.aim()
					+ "|ready=" + (phase != Phase.RISE) + "|workNs=" + elapsed + "|" + way.work());
		}
	}

	private void approach() {
		int unseen = mob.tickCount - (sighting < 0 ? start : sighting);
		if (!validTarget() || !track() || sighting < 0
				|| sighting != mob.tickCount && unseen > MEMORY) {
			end(Outcome.LOST);
			return;
		}
		if (mob.tickCount - start > MAX_APPROACH) {
			end(stall > 0 ? Outcome.BLOCKED : Outcome.TURN);
			return;
		}
		double actual = Math.hypot(mob.getX() - mob.xo, mob.getZ() - mob.zo);
		stall = pace > 0.04 && actual < DefenceStep.STILL && mob.onGround() ? stall + 1 : 0;
		boolean ready = mob.action() == null && !mob.hasWaiting()
				&& mob.getBbHeight() + 0.01 >= mob.shape().height() * mob.bodyScale();
		var route = way.plan(stop, actual, stall >= 5, ready && phase == Phase.RISE);
		if (!ready) {
			brake();
			return;
		}
		phase = Phase.APPROACH;
		if (route == DefenceWay.State.BLOCKED || route == DefenceWay.State.UNSAFE) {
			end(route == DefenceWay.State.UNSAFE ? Outcome.UNSAFE : Outcome.BLOCKED);
			return;
		}
		if (route == DefenceWay.State.WAITING) {
			brake();
			return;
		}

		Vec3 towards = way.aim().subtract(mob.position());
		boolean running = plan.running() && !bluff && !way.turns() && Math.abs(seen.y - mob.getY()) < 0.5;
		DefenceStep step = DefenceStep.approach(yaw, actual, towards.x, towards.z, way.turns() ? 0 : stop, top,
				hitTicks, running, way.grip(), mob.getDeltaMovement().horizontalDistance());
		face(step.yaw());
		// The last step of a feint need not be a leap. Brake on the near side of a rise.
		if (brakingBluff || bluff && !way.turns() && mob.onGround() && towards.horizontalDistance() - stop < mob.getBbWidth()
				&& way.stepAhead(mob.heading(), step.pace())) {
			brakingBluff = true;
			brake();
			if (actual <= DefenceStep.STILL) {
				end(Outcome.BLUFF);
			}
			return;
		}
		if (step.ready() && !way.turns() && mob.onGround()) {
			if (bluff) {
				end(Outcome.BLUFF);
				return;
			}
			if (sighting != mob.tickCount) {
				way.failed();
				brake();
				return;
			}
			if (!running) {
				brake();
			}
			mob.play(plan.strike());
			committed = mob.tickCount;
			committedAim = new StrikeContact.Aim(seen, target.getBbHeight());
			phase = Phase.COMMITTED;
			advanceStrike();
			return;
		}
		if (!drive(step.pace())) {
			way.failed();
		}
	}

	/** Once committed it can no longer choose another target or replan the approach. */
	private void advanceStrike() {
		if (mob.action() != strike) {
			if (mob.tickCount == committed && mob.hasWaiting()) {
				brake();
				committed++;
				return;
			}
			end(outcome == null ? Outcome.INTERRUPTED : outcome);
			return;
		}
		if (phase == Phase.COMMITTED) {
			if (!validTarget()) {
				recover(Outcome.LOST);
			} else if (!mob.onGround() && mob.fallDistance > 1 || committedAim == null
					|| !DefenceWay.simulated((ServerLevel) mob.level(), mob.position(), committedAim.at(), mob.getBbWidth() / 2)) {
				recover(Outcome.UNSAFE);
			} else {
				DefenceTurns.of((ServerLevel) mob.level()).afterMotion(this);
			}
		}
		if (!plan.running()) {
			face(yaw);
			brake();
			return;
		}
		double speed = top;
		if (phase == Phase.RECOVERY) {
			if (outcome != Outcome.MISS || mob.tickCount - resolved >= FOLLOW_THROUGH) {
				brake();
				return;
			}
			speed = pace;
		} else if (mark) {
			// The matching interval closes later in this tick. Only a miss can carry its stride on.
			face(yaw);
			return;
		} else {
			int remaining = hitTicks - (mob.tickCount - committed);
			if (remaining > 2 && track() && sighting == mob.tickCount) {
				Vec3 direction = seen.subtract(mob.position());
				yaw = DefenceStep.follow(yaw, direction.x, direction.z, remaining);
			}
			face(yaw);
			Vec3 ahead = mob.heading();
			double actual = Math.hypot(mob.getX() - mob.xo, mob.getZ() - mob.zo);
			double left = committedAim.at().subtract(mob.position()).dot(ahead) - stop;
			speed = DefenceStep.strike(actual, mob.getDeltaMovement().dot(ahead), left, Math.max(1, remaining), top, way.grip());
		}
		if (!drive(speed) && outcome == null) {
			recover(way.state() == DefenceWay.State.UNSAFE ? Outcome.UNSAFE : Outcome.BLOCKED);
		}
	}

	@Override
	public void afterMotion(ServerLevel level) {
		if (phase != Phase.COMMITTED) {
			return;
		}
		if (!mob.isAlive() || mob.level() != level || level.getEntity(mob.getId()) != mob
				|| !validTarget() || level.getEntity(target.getId()) != target) {
			recover(Outcome.LOST);
			return;
		}
		if (!DefenceWay.sees(mob, target)) {
			previous = null;
			if (mark) {
				recover(Outcome.LOST);
			}
			return;
		}
		var now = StrikeContact.Pose.of(mob, target);
		if (!mark) {
			previous = now;
			return;
		}
		mark = false;
		if (previous == null || committedAim == null || !DefenceWay.planted(level, mob)
				|| !level.isPositionEntityTicking(target.blockPosition())) {
			recover(Outcome.UNSAFE);
			return;
		}
		long before = DefenceTrace.ENABLED ? System.nanoTime() : 0;
		var result = StrikeContact.test(level, previous, now, committedAim, sweep, mob.bodyScale(), target);
		float health = DefenceTrace.ENABLED ? target.getHealth() : 0;
		Vec3 speed = DefenceTrace.ENABLED ? target.getDeltaMovement() : Vec3.ZERO;
		switch (result) {
			case CONTACT -> recover(mob.doHurtTarget(level, target) ? Outcome.IMPACT : Outcome.REFUSED);
			case MISS -> recover(Outcome.MISS);
			case COVER -> recover(Outcome.COVER);
		}
		if (DefenceTrace.ENABLED) {
			long elapsed = System.nanoTime() - before;
			DefenceTrace.log(mob, target, "contact", "trial", way.state().name(), pace,
					"start=" + start + "|mark=hit|outcome=" + outcome + "|damage=" + (health - target.getHealth())
					+ "|contactNs=" + elapsed + "|impulse=" + target.getDeltaMovement().subtract(speed)
					+ "|committed=" + committedAim + "|before=" + previous + "|after=" + now);
		}
	}

	private void recover(Outcome result) {
		if (result != Outcome.MISS || !plan.running() || !way.clear(mob.heading(), pace)) {
			brake();
		}
		outcome = result;
		resolved = mob.tickCount;
		phase = Phase.RECOVERY;
	}

	private boolean validTarget() {
		return target.level() == mob.level() && target.isAlive() && !target.isRemoved();
	}

	/** A disappeared target leaves only its last sighting. No line test traverses an unloaded chunk. */
	private boolean track() {
		double distance = target.position().distanceToSqr(mob.position());
		double limit = plan.beyond() + 2;
		if (distance > limit * limit) {
			return true;
		}
		if (DefenceWay.sees(mob, target)) {
			if (distance > plan.beyond() * plan.beyond()) {
				return false;
			}
			seen = target.position();
			sighting = mob.tickCount;
			way.saw(seen);
		}
		return true;
	}

	private void face(float facing) {
		yaw = facing;
		mob.setYRot(yaw);
		mob.setYBodyRot(yaw);
		mob.setYHeadRot(yaw);
	}

	private boolean drive(double speed) {
		if (speed < DefenceStep.STILL) {
			brake();
			return true;
		}
		Vec3 heading = mob.heading();
		if (!way.clear(heading, speed)) {
			brake();
			return false;
		}
		// The control steers towards a point on our chosen bearing. The visible target never writes its yaw.
		Vec3 point = mob.position().add(heading.scale(2));
		if (mob.onGround() && way.stepAhead(heading, speed)) {
			mob.getJumpControl().jump();
		}
		mob.move(point, (float) (speed * 20));
		mob.stride(gait);
		pace = speed;
		return true;
	}

	private void brake() {
		if (pace > 0) {
			mob.stride(null);
		}
		mob.stopMove();
		mob.getMoveControl().setWait();
		pace = 0;
	}

	void end(Outcome result) {
		brake();
		outcome = result;
		phase = Phase.DONE;
	}
}
