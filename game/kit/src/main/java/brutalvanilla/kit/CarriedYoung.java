package brutalvanilla.kit;

import java.util.Comparator;
import java.util.Set;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Server-side, one young animal whose plan has {@code care = "carried"}: it gets onto a grown one of the form that
 * cares for it and rides there as the game's passenger, which moves, synchs and saves it with its parent. One parent
 * carries one young. On it the young eats and sleeps as its parent does, and has no will of its own. Its driver, such
 * as {@link ClimbDriver}, looks for a parent with {@link #nearest}, lets go of what it does before {@link #board}, and
 * runs its own routine again once {@link #rides} is false.
 */
final class CarriedYoung {
	static final String NAME = "carried";
	/** Blocks from which it gets onto its parent. Provisional: no plan gives one. */
	static final double REACH = 2;
	/** The clip with the parent's belly up. */
	private static final String HANG = "hang";
	private final AnimatedMob mob;
	private final String form;
	private final Set<String> together;
	private boolean riding;

	/**
	 * @param form     the parent's form, its plan's {@code follows}
	 * @param together the clips it plays along with its parent: those it eats and sleeps in
	 */
	CarriedYoung(AnimatedMob mob, String form, Set<String> together) {
		this.mob = mob;
		this.form = form;
		this.together = together;
	}

	/** Its own parent if that is free within these blocks, else the nearest free one; null with none and for one that has grown up. It need not see it. */
	@Nullable AnimatedMob nearest(double within) {
		AnimatedMob own = mob.ownParent(within);
		return !mob.isYoung() ? null : mob.level().getEntitiesOfClass(AnimatedMob.class, mob.getBoundingBox().inflate(within),
				o -> cares(o) && !o.isVehicle() && !o.isPassenger() && mob.distanceTo(o) <= within).stream()
				.min(Comparator.<AnimatedMob, Boolean>comparing(o -> o != own).thenComparingDouble(mob::distanceToSqr))
				.orElse(null);
	}

	/** Gets onto it. False where the game refuses. */
	boolean board(AnimatedMob parent) {
		mob.getNavigation().stop();
		mob.stopMove();
		if (!mob.startRiding(parent)) {
			return false;
		}
		parent.positionRider(mob);
		return true;
	}

	/** Every tick: whether it rides on its parent. It turns with it and plays along. */
	boolean rides() {
		if (!mob.isYoung() || !(mob.getVehicle() instanceof AnimatedMob parent) || !cares(parent)) {
			return false;
		}
		riding = true;
		mob.parent(parent);
		mob.setYRot(parent.yBodyRot);
		mob.setYBodyRot(parent.yBodyRot);
		mob.setYHeadRot(parent.yBodyRot);
		String hers = parent.isHeld() ? parent.action().name() : "";
		if (mob.action() == null) {
			if (together.contains(hers) && !mob.hasWaiting()) {
				mob.start(hers);
			}
		} else if (!mob.action().name().equals(hers)) {
			if (parent.phase() == MobAnimation.Phase.HURRIED) {
				mob.hurry(MobAnimation.DEFAULT_HURRY);
			} else {
				mob.release();
			}
		}
		return true;
	}

	/** Once after its ride ended, whoever ended it: its parent died or is gone, or it grew up. */
	boolean lost() {
		if (mob.getVehicle() instanceof AnimatedMob) {
			mob.stopRiding();
			riding = true;
		}
		boolean lost = riding;
		riding = false;
		if (lost) {
			mob.parent(null);
		}
		return lost;
	}

	private boolean cares(Entity other) {
		return other instanceof AnimatedMob o && o != mob && o.isAlive() && o.getType() == mob.getType()
				&& o.form().equals(form);
	}

	/**
	 * Both sides: where on its parent a young one is, from the parent's feet. It is in the middle, so it never reaches
	 * further out than its parent, and half its height into the parent's box: on the back of one that lies or walks,
	 * before the belly of one upright on a trunk. In a hang the belly is up and higher, so there it is on that. It
	 * stays within the blocks its parent needs free. Provisional: no plan gives a place.
	 */
	static Vec3 seat(AnimatedMob parent, double height, double young) {
		boolean bellyUp = parent.phase() == MobAnimation.Phase.HOLD && parent.action().name().equals(HANG);
		return new Vec3(0, Mth.clamp(height + (bellyUp ? young : -young) / 2, 0,
				Math.max(0, Math.ceil(height) - young)), 0);
	}
}
