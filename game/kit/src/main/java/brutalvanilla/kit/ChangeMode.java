package brutalvanilla.kit;

import brutalvanilla.anim.Clip;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * The {@code change_mode} behaviours of the ground (#385): a short jump as its walk crosses into a zone (the ibex onto a
 * ledge), and a shake once it is out of the water again. Either plays its clip over the walk, which goes on afterwards.
 *
 * <p>The routine calls {@link #tick} each tick no threat takes; while it returns true this owns the mob. A change a
 * threat interrupts is dropped. shortcut: only a walk the navigation leads is leapt on, not the straight step from the
 * block before its place, and that it was in water is not saved.
 */
public final class ChangeMode {
	/** Its path leads into {@code zone}: it plays {@code clip} and jumps there. */
	public record Hop(String name, String clip, String zone) {}

	/** It was in water and stands on dry ground: it plays {@code clip}. */
	public record Shake(String name, String clip) {}

	/** Either is null without one in the plan. */
	public record Plan(@Nullable Hop hop, @Nullable Shake shake) {}

	/** Blocks from the middle of the block it lands on at which it takes off. Provisional: no plan gives a distance. */
	private static final double LEAP_FROM = 1.5;
	/** Shares of the leap clip at take-off and touchdown, as the leaps in the mobs' build.py have them. Provisional. */
	private static final double TAKE_OFF = 0.27, TOUCH_DOWN = 0.67;

	private final AnimatedMob mob;
	private final Plan plan;
	private final GroundSite site;
	private boolean wet;
	/** The behaviour whose clip plays, null with none, with its clip and the ticks it began and ends. */
	private @Nullable String name;
	private String clip = "", reason = "";
	private int from, until;
	/** Where a leap comes down, null for a shake; kept until it is in the zone, so it never leaps there twice. */
	private @Nullable Vec3 landing;
	private @Nullable BlockPos leapt;
	/** The walk the clip interrupts, null with none. */
	private @Nullable Path walk;
	private double speedModifier;

	public ChangeMode(AnimatedMob mob, Plan plan, GroundSite site) {
		this.mob = mob;
		this.plan = plan;
		this.site = site;
	}

	/** The behaviour under way, null with none. */
	public @Nullable String behaviour() {
		return name;
	}

	public String reason() {
		return reason;
	}

	public boolean tick() {
		if (name != null) {
			Clip action = mob.action();
			boolean mine = action != null && action.name().equals(clip);
			// The clip may outlast its rounded length by a tick.
			if (mine) {
				if (landing != null && mob.tickCount <= until) {
					leap(landing);
				}
				return true;
			}
			name = null;
			// Ended on time, not cut short or long ago by a threat: the walk goes on.
			if (walk != null && Math.abs(mob.tickCount - until) <= 2) {
				mob.getNavigation().moveTo(walk, speedModifier);
			}
		}
		if (mob.isInWater()) {
			wet = true;
			return false;
		}
		if (!mob.onGround() || mob.action() != null || mob.hasWaiting()) {
			return false;
		}
		if (plan.shake() != null && wet) {
			wet = false;
			walk = mob.getNavigation().isDone() ? null : mob.getNavigation().getPath();
			begin(plan.shake().name(), plan.shake().clip(), "out of the water");
			landing = null;
			return true;
		}
		return plan.hop() != null && leapAhead(plan.hop());
	}

	/** Leaps if its path now leads from outside the zone into it within reach. */
	private boolean leapAhead(Hop hop) {
		if (in(hop.zone(), mob.blockPosition())) {
			leapt = null;
			return false;
		}
		Path path = mob.getNavigation().getPath();
		if (path == null || path.isDone()) {
			return false;
		}
		for (int i = path.getNextNodeIndex(); i < path.getNodeCount(); i++) {
			BlockPos node = path.getNodePos(i);
			Vec3 to = Vec3.atBottomCenterOf(node);
			if (Math.hypot(to.x - mob.getX(), to.z - mob.getZ()) > LEAP_FROM) {
				return false;
			}
			if (in(hop.zone(), node)) {
				if (node.equals(leapt)) {
					return false;
				}
				leapt = node;
				landing = to;
				path.setNextNodeIndex(i + 1);
				walk = path;
				float yaw = (float) Math.toDegrees(Math.atan2(to.z - mob.getZ(), to.x - mob.getX())) - 90;
				mob.setYRot(yaw);
				mob.setYBodyRot(yaw);
				mob.setYHeadRot(yaw);
				begin(hop.name(), hop.clip(), "its path leads into the " + hop.zone());
				return true;
			}
		}
		return false;
	}

	private boolean in(String zone, BlockPos feet) {
		GroundRestPlace.Observation place = site.place(mob.level(), feet);
		return place != null && place.zone().equals(zone);
	}

	/** Stops where it is and plays the clip; the walk it was on is resumed when it ends. */
	private void begin(String behaviour, String action, String why) {
		speedModifier = mob.getMoveControl().getSpeedModifier();
		mob.getNavigation().stop();
		mob.stopMove();
		mob.getMoveControl().setWait();
		mob.setDeltaMovement(0, mob.getDeltaMovement().y, 0);
		mob.play(action);
		name = behaviour;
		clip = action;
		reason = why;
		from = mob.tickCount;
		until = from + AnimatedMob.ticks(mob.rig().clip(action).length());
	}

	/** One tick of the jump: in place until take-off, then over to the landing by touchdown, rising first if it is up. */
	private void leap(Vec3 to) {
		int length = until - from;
		int off = from + (int) (TAKE_OFF * length), down = from + (int) (TOUCH_DOWN * length);
		int now = mob.tickCount;
		if (now < off || now > down) {
			return;
		}
		if (now == down) {
			mob.setDeltaMovement(0, mob.getDeltaMovement().y, 0);
			return;
		}
		double left = down - now;
		double rise = to.y + 0.1 - mob.getY();
		double up = to.y > mob.getY() + 0.05 ? rise / Math.max(1, left - (down - off) / 2) : mob.getDeltaMovement().y;
		mob.setDeltaMovement((to.x - mob.getX()) / left, up, (to.z - mob.getZ()) / left);
	}
}
