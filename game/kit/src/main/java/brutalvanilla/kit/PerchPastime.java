package brutalvanilla.kit;

import brutalvanilla.anim.Clip;
import brutalvanilla.kit.GroundPlan.Action;
import brutalvanilla.kit.GroundTime.Gate;
import java.util.Random;
import java.util.function.BooleanSupplier;

/**
 * A perched flier's pastime (#449), such as preening or basking: on its rest place with nothing wanted, it plays its
 * action now and then, until its hold ends or its routine wants something.
 */
public final class PerchPastime {
	/** @param time when it may start, {@link Gate#ANY} for any idle time */
	public record Plan(Action action, Gate time) {}

	/** shortcut: a plan's {@code idle} pastime gives no interval; provisional lab number. */
	private static final double MINUTES = 1;
	private static final int THINK = 10;
	private static final int SECOND = 20;
	private final Plan plan;
	private final AnimatedMob mob;
	private final Random random;
	private int holdLeft;

	PerchPastime(Plan plan, AnimatedMob mob, Random random) {
		this.plan = plan;
		this.mob = mob;
		this.random = random;
	}

	String name() {
		return plan.action.name();
	}

	boolean playing() {
		Clip action = mob.action();
		return action != null && action.name().equals(plan.action.clip());
	}

	/** Each tick while {@link #playing}; {@code wanted} tells, on a think, that the routine wants something else. */
	void hold(BooleanSupplier wanted) {
		if (mob.isHeld() && (--holdLeft <= 0 || mob.tickCount % THINK == 0 && wanted.getAsBoolean())) {
			mob.release();
		}
	}

	/** On a think with nothing wanted on its perch: true when it starts now. */
	boolean start(long dayTime) {
		if (!plan.time.openAt(dayTime) || random.nextDouble() >= THINK / (MINUTES * 60 * SECOND)) {
			return false;
		}
		holdLeft = plan.action.hold().sample(random);
		mob.start(plan.action.clip());
		return true;
	}
}
