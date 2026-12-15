package brutalvanilla.kit;

import brutalvanilla.kit.GroundPlan.Action;
import brutalvanilla.kit.MobAnimation.Phase;
import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import org.jspecify.annotations.Nullable;

/** Server-side, one ground animal. The kit owns action timing, poses and synchronization. */
public final class GroundRoutine {
	private static final int THINK = 10;
	private static final int SECOND = 20;
	private final GroundPlan plan;
	private final AnimatedMob mob;
	private final BlockPos home;
	private final Random random;
	private double hunger;
	private double tired;
	private int nextChoice;
	private int nextWalk;
	private int walkLeft;
	private @Nullable Action current;
	private int holdLeft;
	private boolean pastimeDue;
	private String reason = "settling";

	public GroundRoutine(GroundPlan plan, AnimatedMob mob, long seed) {
		this.plan = plan;
		this.mob = mob;
		home = mob.blockPosition();
		random = new Random(seed);
		hunger = random.nextDouble();
		tired = random.nextDouble();
	}

	/** Set the drives for a repeatable observation. Let the kit play out any action it interrupts. */
	public void drives(double hunger, double tired, boolean pastimeDue) {
		this.hunger = hunger;
		this.tired = tired;
		this.pastimeDue = pastimeDue;
		nextChoice = 0;
	}

	public String behaviour() {
		if (current != null) {
			return current.name();
		}
		return walking() ? plan.wander().name() : "idle";
	}

	public String reason() {
		return reason;
	}

	public String gait() {
		if (mob.isMoving()) {
			var gait = mob.rig().gaitFor(plan.feed().stepSpeed());
			return gait == null ? "stand" : gait.name();
		}
		return walking() ? plan.wander().gait() : "stand";
	}

	private boolean walking() {
		return !mob.getNavigation().isDone();
	}

	public void stop() {
		mob.getNavigation().stop();
		mob.stopMove();
		mob.cut();
	}

	public void tick(boolean night) {
		// Provisional lab rates: a minute to work up an appetite, half a day to tire.
		hunger = Math.min(1, hunger + 1.0 / (60 * SECOND));
		tired = Math.min(1, tired + 1.0 / (600 * SECOND));
		if (current != null) {
			if (mob.action() != null) {
				continueAction(night);
				return;
			}
			current = null;
			nextChoice = 0;
		}
		if (walkLeft > 0 && --walkLeft == 0) {
			mob.getNavigation().stop();
		}
		if (--nextChoice > 0) {
			return;
		}
		nextChoice = THINK;
		nextWalk -= THINK;
		if (!mob.onGround() || mob.isInWater()) {
			reason = "waiting for dry ground";
			return;
		}
		boolean grass = grassAt(mob.blockPosition());
		GroundPlan.Pastime pastime = plan.pastime();
		if (pastime != null && random.nextDouble() < THINK / (pastime.minutes() * 60 * SECOND)) {
			pastimeDue = true;
		}
		Action choice = plan.choose(hunger, tired, night, grass, pastimeDue && !walking());
		if (choice != null) {
			mob.getNavigation().stop();
			walkLeft = 0;
			current = choice;
			holdLeft = choice.hold().sample(random);
			if (choice == plan.feed().action()) {
				reason = "hungry on grass";
			} else if (choice == plan.rest().action()) {
				reason = "tired at rest time";
			} else {
				reason = "pastime due while idle";
				pastimeDue = false;
			}
			mob.start(choice.clip());
		} else if (!walking() && nextWalk <= 0) {
			wander();
		}
	}

	private void continueAction(boolean night) {
		boolean feeding = current == plan.feed().action();
		boolean sleeping = current == plan.rest().action();
		if (!mob.isHeld()) {
			return;
		}
		boolean rest = plan.choose(hunger, tired, night, feeding, false) == plan.rest().action();
		if (mob.isInWater() || (sleeping ? !plan.rest().allowed(night) : rest)) {
			reason = mob.isInWater() ? "water" : sleeping ? "rest time ended" : "time to rest";
			mob.stopMove();
			mob.release();
			return;
		}
		if (mob.phase() != Phase.HOLD) {
			return;
		}
		if (feeding && holdLeft % THINK == 0 && !grassAt(mob.blockPosition())) {
			reason = "left grass";
			mob.stopMove();
			mob.release();
			return;
		}
		if (feeding && holdLeft == 2 * SECOND && plan.feed().stepSpeed() > 0) {
			var target = mob.position().add(mob.heading());
			if (grassAt(BlockPos.containing(target)) && mob.mayMoveAt(plan.feed().stepSpeed())) {
				mob.move(target, plan.feed().stepSpeed());
			}
		}
		if (--holdLeft <= 0) {
			if (feeding) {
				hunger = 0;
			} else if (sleeping) {
				tired = 0;
			}
			mob.stopMove();
			mob.release();
		}
	}

	private boolean grassAt(BlockPos feet) {
		return mob.level().getBlockState(feet.below()).is(Blocks.GRASS_BLOCK);
	}

	/** At most one path request per walk. Give up blocked walks and pause between them. */
	private void wander() {
		nextWalk = random.nextInt(3, 7) * SECOND;
		GroundPlan.Wander walk = plan.wander();
		BlockPos feet = mob.blockPosition();
		for (int i = 0; i < 6; i++) {
			BlockPos target = feet.offset(random.nextInt(-5, 6), 0, random.nextInt(-5, 6));
			if (target.distSqr(feet) < 4 || target.distSqr(home) > walk.radius() * walk.radius()
					|| !grassAt(target)) {
				continue;
			}
			if (mob.getNavigation().moveTo(target.getX() + 0.5, target.getY(), target.getZ() + 0.5,
					mob.speedModifier(walk.speed()))) {
				walkLeft = 15 * SECOND;
				reason = "walking to grass";
			} else {
				reason = "no path to grass";
			}
			return;
		}
		reason = "no nearby grass";
	}
}
