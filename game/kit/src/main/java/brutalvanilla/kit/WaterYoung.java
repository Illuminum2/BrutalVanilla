package brutalvanilla.kit;

import brutalvanilla.anim.Clip;
import java.util.function.Supplier;
import net.minecraft.world.entity.Entity;
import org.jspecify.annotations.Nullable;

/**
 * The young of a land animal that live in the water until they are grown ({@code profile.young.stay_in}, the tadpole):
 * a {@link SwimDriver} with gills, and from the tick it is grown the grown one's own routine, with the same needs. Its
 * water routine follows from the ground plan: its wander's range, its rest, its crossing's speed and its flight.
 * shortcut: the plan does not say what such young eat, so they only get hungry.
 */
final class WaterYoung implements AnimalRoutine {
	private final AnimatedMob mob;
	private final Supplier<AnimalRoutine> grown;
	private AnimalRoutine routine;
	private boolean young = true;
	private NeedRates rates = NeedRates.LAB;

	/** {@code grown} makes the routine it has once it is grown. */
	WaterYoung(GroundPlan plan, AnimatedMob mob, GroundSite site, long seed, Supplier<AnimalRoutine> grown) {
		this.mob = mob;
		this.grown = grown;
		routine = new SwimDriver(swim(plan), plan.rest().time(), plan.crossing().speed(), threats(plan), mob, site, seed);
	}

	private static SwimRoutine swim(GroundPlan plan) {
		GroundPlan.Rest rest = plan.rest();
		SwimRoutine.RestRule rule = rest.time().equals(GroundTime.Gate.ANY) ? SwimRoutine.RestRule.TIRED_ONLY
				: rest.either() ? SwimRoutine.RestRule.TIRED_OR_WINDOW : SwimRoutine.RestRule.TIRED_AND_WINDOW;
		return new SwimRoutine(plan.young().stayIn(), plan.wander().radius(), null, new SwimRoutine.Rest(rest.action(),
				rest.tiredAbove(), rule, null, rest.hurry(), plan.recovery()), SwimRoutine.GILLS).with(plan.young());
	}

	/** It flees as the grown one does, but only by swimming; without a flight there is nothing it answers. */
	private static SwimThreats.@Nullable Plan threats(GroundPlan plan) {
		GroundPlan.Flee flee = plan.threats() == null ? null : plan.threats().flee();
		if (flee == null) {
			return null;
		}
		GroundFlee.Plan run = flee.run();
		return new SwimThreats.Plan(null, new SwimThreats.Flee(run.name(), 0, plan.crossing().speed(), run.threatWithin(),
				run.hurtTicks(), run.distance(), run.time(), flee.sendsAlarm()), plan.rest().wakeAbove());
	}

	@Override
	public void tick(long dayTime) {
		if (young && !mob.isYoung()) {
			young = false;
			Needs needs = routine.needs();
			routine.stop();
			routine = grown.get();
			routine.rates(rates);
			routine.restore(needs);
		}
		routine.tick(dayTime);
	}

	@Override
	public void drives(double hunger, double tired, boolean pastimeDue) {
		routine.drives(hunger, tired, pastimeDue);
	}

	@Override
	public void rates(NeedRates rates) {
		this.rates = rates;
		routine.rates(rates);
	}

	@Override
	public void restore(Needs needs) {
		routine.restore(needs);
	}

	@Override
	public Needs needs() {
		return routine.needs();
	}

	@Override
	public String behaviour() {
		return routine.behaviour();
	}

	@Override
	public boolean respondsToThreat() {
		return routine.respondsToThreat();
	}

	@Override
	public String reason() {
		return routine.reason();
	}

	@Override
	public String gait() {
		return routine.gait();
	}

	@Override
	public void stop() {
		routine.stop();
	}

	@Override
	public void mark(Clip clip, String mark) {
		routine.mark(clip, mark);
	}

	@Override
	public void hear(String signal, Entity from) {
		routine.hear(signal, from);
	}
}
