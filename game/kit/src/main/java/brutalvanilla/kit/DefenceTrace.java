package brutalvanilla.kit;

import brutalvanilla.kit.GroundPlan.Defend;
import com.mojang.logging.LogUtils;
import java.util.Locale;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;

/** Server trial settings. Read once before the first attempt so a live strike cannot change owner. */
final class DefenceTrace {
	enum Mode { LEGACY, OBSERVE, TRIAL }
	static final Mode MODE = Mode.valueOf(setting("brutalvanilla.defence", "BV_DEFENCE", "legacy").toUpperCase(Locale.ROOT));
	static final boolean ENABLED = Boolean.parseBoolean(setting("brutalvanilla.defence.trace", "BV_DEFENCE_TRACE", "false"));
	private static final Logger LOG = LogUtils.getLogger();

	private DefenceTrace() {}

	private static String setting(String name, String variable, String fallback) {
		String value = System.getProperty(name);
		if (value == null) {
			value = System.getenv(variable);
		}
		return value == null ? fallback : value;
	}

	/** The comparison calculation is entirely read-only. No sensing, world search, choices or extra random draws. */
	static void observe(AnimatedMob mob, LivingEntity target, Defend plan) {
		if (plan.front() == null) {
			return;
		}
		var sweep = plan.front().forms().get(mob.form());
		if (sweep == null) {
			return;
		}
		double stop = sweep.hit().far() * mob.bodyScale() + target.getBbWidth() / 2 - 0.25;
		double actual = Math.hypot(mob.getX() - mob.xo, mob.getZ() - mob.zo);
		int mark = (int) Math.ceil(mob.rig().clip(plan.strike()).mark("hit") * 20);
		var proposed = DefenceStep.approach(mob.getYRot(), actual, target.getX() - mob.getX(),
				target.getZ() - mob.getZ(), stop, plan.speed() / 20.0, mark, plan.running(), DefenceStep.Grip.NORMAL,
				mob.getDeltaMovement().horizontalDistance());
		if (ENABLED) {
			log(mob, target, "proposal", "legacy", "observe", proposed.pace(), "yawNext=" + proposed.yaw()
					+ "|ready=" + proposed.ready() + "|toMark=" + proposed.toMark());
		}
	}

	static void log(AnimatedMob mob, @Nullable LivingEntity target, String event, String owner, String route,
			double pace, String details) {
		var action = mob.action();
		var gait = mob.heldGait();
		String mode = target instanceof Player p ? String.valueOf(p.gameMode()).toLowerCase(Locale.ROOT) : "mob";
		LOG.info(String.format(Locale.ROOT, "DEFENCE|tick=%d|id=%d|target=%d|mode=%s|event=%s|owner=%s|route=%s"
				+ "|requested=%.5f|actual=%.5f|x=%.5f|y=%.5f|z=%.5f|yaw=%.3f|body=%.3f|head=%.3f|support=%s"
				+ "|held=%s|action=%s|pose=%s|collision=%s|nav=%s|direct=%s|player=%s|difficulty=%s|%s",
				mob.level().getGameTime(), mob.getId(), target == null ? -1 : target.getId(), MODE, event, owner, route,
				pace * 20, Math.hypot(mob.getX() - mob.xo, mob.getZ() - mob.zo) * 20,
				mob.getX(), mob.getY(), mob.getZ(), mob.getYRot(), mob.yBodyRot, mob.getYHeadRot(), mob.onGround(),
				gait == null ? "-" : gait.name(), action == null ? "-" : action.name(), mob.phase(),
				mob.horizontalCollision, !mob.getNavigation().isDone(), mob.isMoving(), mode, mob.level().getDifficulty(), details));
	}
}
