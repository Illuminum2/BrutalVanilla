package brutalvanilla.kit;

import brutalvanilla.kit.PredatorFeedDriver.Seen;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Server-side, a hunter carrying its kill (#450): when its {@link CarryKill} starts, it walks to the nearest place of its
 * {@code to} in the carry's gait, and the kill goes with it. The caller ({@link HuntDriver}) holds the kill and eats it;
 * it ticks this once it is at its kill and before it eats, and again each tick while {@link #carrying()}.
 *
 * <p>It decides once per kill, except a carry that waits only for a threat (the lion): that one looks again on each
 * think, also while it eats, so a threat coming up makes it take its kill away. A hit or another drive ends the carry
 * through {@link #stop}; the kill then lies where it was dropped, and the next {@link #tick} may carry it on.
 *
 * <p>Not here: the kill is not drawn in its mouth, and nothing takes it from the hunter. shortcut: it tries the nearest
 * place only, within {@link #SEARCH} blocks, as {@link GroundRoutine} does for a rest place.
 */
public final class CarryDriver {
	private static final int THINK = 10;
	private static final int SECOND = 20;
	/** Blocks across and up or down it looks for its place; provisional, as {@link GroundRoutine}'s. */
	private static final int SEARCH = 16, LAYERS = 2;
	/** Paths it asks for on the way before it gives up and eats where it is. */
	private static final int TRIES = 3;
	/** Blocks within which it steps straight onto its place. */
	private static final double STEP_ONTO = 2.5;

	private final CarryKill plan;
	private final AnimatedMob mob;
	private final GroundSite site;
	private boolean carrying;
	/** Decided for this kill: no more looking until {@link #reset}. */
	private boolean settled;
	private @Nullable BlockPos target;
	private int until;
	private int tries;
	private int nextLook;
	private String reason = "no kill";

	public CarryDriver(CarryKill plan, AnimatedMob mob, GroundSite site) {
		this.plan = plan;
		this.mob = mob;
		this.site = site;
	}

	public CarryKill plan() {
		return plan;
	}

	/** Whether it is on its way with its kill: then it owns the animal's moves. */
	public boolean carrying() {
		return carrying;
	}

	public String behaviour() {
		return plan.name();
	}

	/** The gait it carries in, {@code stand} when it does not move. */
	public String gait() {
		return carrying && (mob.isMoving() || !mob.getNavigation().isDone()) ? plan.gait().name() : "stand";
	}

	public String reason() {
		return reason;
	}

	/** A new kill: it decides again. */
	public void reset() {
		stop("new kill");
		settled = false;
		nextLook = 0;
	}

	/** Breaks off the carry; the kill lies where the animal is, and the next tick may decide again. */
	public void stop(String why) {
		if (carrying) {
			mob.getNavigation().stop();
			mob.stopMove();
			reason = why;
		}
		carrying = false;
		target = null;
	}

	/**
	 * One tick at its kill or on the way with it. Returns where the kill lies now: under the animal while it carries it,
	 * where it was otherwise.
	 */
	public Seen tick(Seen kill) {
		if (!carrying) {
			if (settled || mob.tickCount < nextLook) {
				return kill;
			}
			nextLook = mob.tickCount + THINK;
			start();
			return carrying ? carried(kill) : kill;
		}
		BlockPos to = target;
		if (plan.to().passes(site.place(mob.level(), mob.blockPosition()))) {
			arrive("at its " + plan.to().place() + ", eats there");
		} else if (mob.tickCount > until) {
			arrive("did not get to its " + plan.to().place() + " in time, eats here");
		} else if (!mob.isMoving() && mob.getNavigation().isDone()) {
			if (Vec3.atBottomCenterOf(to).distanceTo(mob.position()) <= STEP_ONTO) {
				mob.move(Vec3.atBottomCenterOf(to), plan.gait().speed());
			} else if (!walk(to)) {
				arrive("no way to its " + plan.to().place() + ", eats here");
			}
		}
		return carried(kill);
	}

	private void start() {
		String no = plan.refuses(site.place(mob.level(), mob.blockPosition()), threat());
		if (no != null) {
			reason = no;
			// Only a carry that waits for a threat looks again.
			settled = plan.threatWithin() == null || no.startsWith("at its");
			return;
		}
		settled = true;
		BlockPos to = nearest();
		if (to == null) {
			reason = "no " + plan.to().place() + " within " + SEARCH + " blocks, eats where it killed";
			return;
		}
		tries = 0;
		if (!walk(to)) {
			reason = "no way to its " + plan.to().place() + ", eats where it killed";
			return;
		}
		carrying = true;
		target = to;
		reason = "carrying its kill to its " + plan.to().place();
	}

	/** Asks for a path onto its place and walks it; false with none, or after {@link #TRIES}. */
	private boolean walk(BlockPos to) {
		Path path = mob.getNavigation().createPath(to, 0);
		if (path == null || !path.canReach() || ++tries > TRIES) {
			return false;
		}
		mob.getNavigation().moveTo(path, mob.speedModifier(plan.gait().speed()));
		if (tries == 1) {
			until = mob.tickCount + Math.max(15 * SECOND, (int) (2 * path.getNodeCount() / plan.gait().speed() * SECOND));
		}
		return true;
	}

	private void arrive(String why) {
		mob.getNavigation().stop();
		mob.stopMove();
		carrying = false;
		target = null;
		reason = why;
	}

	private Seen carried(Seen kill) {
		return new Seen(kill.id(), mob.getX(), mob.getY(), mob.getZ(),
				SwimDriver.zoneAt(mob.level(), mob.position(), mob.getBbHeight(), site), kill.own(), kill.hunterAtIt());
	}

	/** The nearest block of its place within {@link #SEARCH} blocks; null with none. */
	private @Nullable BlockPos nearest() {
		BlockPos feet = mob.blockPosition();
		BlockPos best = null;
		double bestDistance = Double.POSITIVE_INFINITY;
		for (int dx = -SEARCH; dx <= SEARCH; dx++) {
			for (int dz = -SEARCH; dz <= SEARCH; dz++) {
				for (int dy = -LAYERS; dy <= LAYERS; dy++) {
					BlockPos pos = feet.offset(dx, dy, dz);
					double d = pos.distSqr(feet);
					if (d < bestDistance && d <= SEARCH * SEARCH && plan.to().passes(site.place(mob.level(), pos))) {
						best = pos;
						bestDistance = d;
					}
				}
			}
		}
		return best;
	}

	/** Blocks to the nearest threat in sight within its {@code threat_within}; infinite with none, or none asked. */
	private double threat() {
		Double within = plan.threatWithin();
		if (within == null) {
			return Double.POSITIVE_INFINITY;
		}
		return mob.level().getEntitiesOfClass(LivingEntity.class, mob.getBoundingBox().inflate(within),
						o -> o != mob && o.isAlive() && isThreat(o) && mob.hasLineOfSight(o)).stream()
				.mapToDouble(mob::distanceTo).filter(d -> d <= within).min().orElse(Double.POSITIVE_INFINITY);
	}

	/** As {@link GroundRoutine}'s: a player who can be hurt, or a type in its threats tag. */
	private static boolean isThreat(LivingEntity other) {
		return other instanceof Player player ? !player.isCreative() && !player.isSpectator()
				: other.typeHolder().is(GroundRoutine.THREATS);
	}
}
