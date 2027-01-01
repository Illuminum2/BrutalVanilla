package brutalvanilla.kit;

import brutalvanilla.anim.Clip;
import brutalvanilla.kit.GroundDefence.Outcome;
import brutalvanilla.kit.GroundPlan.Defend;
import brutalvanilla.kit.GroundPlan.Sweep;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** A veto on the ordinary player strike. Only the original mark can arm it, only for that tick. */
final class PlayerStrike implements DefenceTurns.Contact {
	/** LivingEntity.hurtServer compares damage with the last blow above this remaining cooldown. */
	private static final int PROTECTED_TICKS = 10;

	private final AnimatedMob mob;
	private final Player player;
	private final Clip clip;
	private final Sweep sweep;
	private final StrikeContact.Aim aim;
	private final int start;
	private StrikeContact.@Nullable Pose previous;
	private long sampled;
	private boolean armed;
	private boolean protectedAtMark;
	private boolean spent;

	PlayerStrike(AnimatedMob mob, Player player, Defend plan) {
		this.mob = mob;
		this.player = player;
		clip = mob.rig().clip(plan.strike());
		sweep = plan.front().forms().get(mob.form());
		aim = new StrikeContact.Aim(player.position(), player.getBbHeight());
		start = mob.tickCount;
	}

	void cancel() {
		spent = true;
	}

	/** Both poses are taken at level end, whichever participant ticks first. */
	void sample() {
		if (!spent && mob.action() == clip) {
			DefenceTurns.of((ServerLevel) mob.level()).afterMotion(this);
		}
	}

	void mark(@Nullable LivingEntity target, boolean inReach) {
		if (spent || armed) {
			return;
		}
		if (target != player || !inReach || mob.action() != clip || !eligible((ServerLevel) mob.level())
				|| !DefenceWay.sees(mob, player)) {
			cancel();
			return;
		}
		protectedAtMark = player.damageCooldownTime > PROTECTED_TICKS;
		armed = true;
	}

	private boolean eligible(ServerLevel level) {
		return mob.level() == level && mob.isAlive() && level.getEntity(mob.getId()) == mob && !mob.isInWater()
				&& player.level() == level && player.isAlive() && level.getEntity(player.getId()) == player
				&& !player.isCreative() && !player.isSpectator() && level.getDifficulty() != Difficulty.PEACEFUL
				&& mob.mayDefendAgainst(player) && level.isPositionEntityTicking(player.blockPosition());
	}

	@Override
	public void afterMotion(ServerLevel level) {
		if (spent || mob.action() != clip || !eligible(level)) {
			cancel();
			return;
		}
		long tick = level.getGameTime();
		var now = StrikeContact.Pose.of(mob, player);
		if (!armed) {
			previous = now;
			sampled = tick;
			return;
		}
		spent = true;
		long before = DefenceTrace.ENABLED ? System.nanoTime() : 0;
		float health = DefenceTrace.ENABLED ? player.getHealth() : 0;
		Vec3 speed = DefenceTrace.ENABLED ? player.getDeltaMovement() : Vec3.ZERO;
		Outcome result = resolve(level, tick, now);
		if (mob.groundActions != null) {
			mob.groundActions.defence(result);
		}
		if (DefenceTrace.ENABLED) {
			long elapsed = System.nanoTime() - before;
			DefenceTrace.log(mob, player, "contact", "trial", "mark", 0,
					"start=" + start + "|mark=hit|outcome=" + result + "|damage=" + (health - player.getHealth())
					+ "|contactNs=" + elapsed + "|impulse=" + player.getDeltaMovement().subtract(speed)
					+ "|committed=" + aim + "|before=" + previous + "|after=" + now);
		}
	}

	private Outcome resolve(ServerLevel level, long tick, StrikeContact.Pose now) {
		if (previous == null || tick != sampled + 1 || !DefenceWay.planted(level, mob)) {
			return Outcome.UNSAFE;
		}
		// In the defender-first order the player can tick out of protection before this callback.
		// The ordinary attack would now deal full damage even when the mark allowed less or none.
		if (protectedAtMark && player.damageCooldownTime <= PROTECTED_TICKS) {
			return Outcome.REFUSED;
		}
		if (mob.distanceTo(player) > mob.reach(player) + GroundRoutine.HIT_ROOM || !DefenceWay.sees(mob, player)) {
			return Outcome.LOST;
		}
		return switch (StrikeContact.test(level, previous, now, aim, sweep, mob.bodyScale(), player)) {
			case CONTACT -> mob.doHurtTarget(level, player) ? Outcome.IMPACT : Outcome.REFUSED;
			case COVER -> Outcome.COVER;
			case MISS -> Outcome.MISS;
		};
	}
}
