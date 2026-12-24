package brutalvanilla.kit;

import brutalvanilla.kit.FlightRoutine.Choice;
import brutalvanilla.kit.FlightRoutine.Decision;
import brutalvanilla.kit.FlightRoutine.Where;
import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Server-side, a young flier after its parent (#385), by the rule of the ground routine ({@link GroundPlan.Follow}): within
 * the rule's range (for a flier the further of its sight and hearing), once that is {@code beyond} blocks off, until within {@code keepWithin}. It
 * stays that much short of its parent, never on it. {@link FlightDriver} and {@link FlitDriver} move it, and ask only
 * when no threat, rest that is due or food in reach comes first.
 *
 * <p>A soaring bird ({@link #over}) stays up as long as its parent does and lands beside it. A bat ({@link #goes}) lives
 * on the wing anyway, so it flies to its parent and goes on flitting or feeding there.
 */
final class AirFollow {
	private static final int SECOND = 20;
	/** How long it leaves a parent it cannot get to alone, as the ground routine does. Provisional. */
	private static final int PAUSE = 30 * SECOND;
	/** Blocks nearer than {@code keepWithin} it flies to, so that it gets within it. */
	private static final double INSIDE = 0.5;
	/** Seconds in which it closes a gap, and how much faster than it cruises it flies for that at most (estimates). */
	private static final double CLOSES = 4, HURRIES = 1.35;
	/** Seconds of its parent's way it flies ahead: to where that will be, not to where it is. */
	private static final double LEADS = 1.5;
	/** The same by its parent, where a nearer goal would lie inside its turning circle and it would fly on past it. */
	private static final double BESIDE = 4;

	private final GroundPlan.Young young;
	private final GroundPlan.Follow rule;
	private final AnimatedMob mob;
	private boolean going;
	/** The tick from which it may follow again. */
	private int from;
	/** Where it lands by its parent, null while that is in the air. */
	private @Nullable Vec3 spot;
	private String reason = "";

	private AirFollow(GroundPlan.Young young, AnimatedMob mob) {
		this.young = young;
		this.rule = young.follow();
		this.mob = mob;
	}

	/** Gives a young one its size; null for a grown one, and for young that follow nobody. */
	static @Nullable AirFollow of(GroundPlan.@Nullable Young young, AnimatedMob mob) {
		if (young == null || !mob.isYoung()) {
			return null;
		}
		mob.sizeYoung(young.scale());
		return young.follow() == null ? null : new AirFollow(young, mob);
	}

	GroundPlan.Follow rule() {
		return rule;
	}

	String reason() {
		return reason;
	}

	/**
	 * A soaring bird's choice while it sees its parent, in place of one no need of its own asks for: up and after it, down
	 * beside it, or staying by it.
	 */
	Decision over(Decision own, Where where) {
		AnimatedMob parent = parent();
		if (parent == null || mob.tickCount < from) {
			return own;
		}
		boolean aloft = where == Where.AIR;
		double distance = mob.distanceTo(parent);
		if (!aloft && !rule.leftBehind(distance)) {
			return new Decision(null, null, null, false, "by its parent");
		}
		if (parent.isNoGravity()) {
			spot = null;
		} else if (spot == null || !lands(spot, parent)) {
			spot = spot(parent);
			if (spot == null) {
				giveUp();
				return own;
			}
		}
		return new Decision(Choice.FOLLOW, rule.name(), null, !aloft, at(distance));
	}

	/** Where it lands by its parent now, null while it follows it through the air. */
	@Nullable Vec3 spot() {
		return spot;
	}

	/** At a bat's think: whether it goes after its parent now. On the ground it goes up as soon as its parent flies. */
	boolean goes() {
		AnimatedMob parent = parent();
		double distance = parent == null || mob.tickCount < from ? Double.POSITIVE_INFINITY : mob.distanceTo(parent);
		boolean flown = distance < Double.POSITIVE_INFINITY && parent.isNoGravity() && !mob.isNoGravity();
		going = flown || (going ? !rule.regrouped(distance) : rule.leftBehind(distance));
		if (going) {
			reason = at(distance);
		}
		return going;
	}

	/** Whether the last {@link #goes} said so and it has not given up since. */
	boolean going() {
		return going;
	}

	/** Where a bat's young flits about: its parent, null while it has none by it. */
	@Nullable Vec3 about() {
		AnimatedMob parent = parent();
		return parent == null || mob.tickCount < from ? null : parent.position();
	}

	/** Each tick in the air: flies after its parent, or along with it once by it. False when it gives up. */
	boolean fly() {
		AnimatedMob parent = mob.parent();
		double gap = parent == null ? 0 : mob.distanceTo(parent) - (rule.keepWithin() - INSIDE);
		Vec3 flies = parent != null && parent.isNoGravity() ? parent.getDeltaMovement().scale(SECOND) : Vec3.ZERO;
		if (gap <= 0) {
			if (flies.horizontalDistance() < rule.speed() / 2) {
				mob.wings().coast();
				return true;
			}
			// Beside it the same way, round its curves too: straight on it would lose it at once.
			Vec3 along = mob.position().add(flies.scale(BESIDE));
			mob.wings().after(new Vec3(along.x, parent.getY(), along.z), flies.horizontalDistance());
			return true;
		}
		double fastest = Math.max(rule.speed(), HURRIES * mob.wings().cruise());
		// Height is not won by haste: only what lies ahead beyond the climb hurries it.
		double ahead = Math.hypot(parent.getX() - mob.getX(), parent.getZ() - mob.getZ())
				- Math.abs(parent.getY() - mob.getY());
		double speed = Math.clamp(flies.horizontalDistance() + ahead / CLOSES, rule.speed(), fastest);
		if (!mob.wings().after(parent.position().add(flies.scale(Math.max(LEADS, BESIDE - gap / speed))), speed)) {
			giveUp();
			return false;
		}
		return true;
	}

	/** It cannot get to its parent: for a while it lives as with none in sight. */
	void giveUp() {
		reason = "gets no nearer to its parent";
		going = false;
		from = mob.tickCount + PAUSE;
		spot = null;
	}

	private String at(double distance) {
		return String.format(Locale.ROOT, "parent at %.1f, beyond %s", distance, rule.beyond());
	}

	/**
	 * Its parent, as the ground routine picks it: its own, else the one it has while that is alive and in
	 * range, else one it {@link GroundPlan.Young#adopt adopts}.
	 */
	private @Nullable AnimatedMob parent() {
		if (!mob.isYoung()) {
			return null;    // it has grown up
		}
		AnimatedMob own = mob.ownParent(rule.sight());
		if (own != null) {
			mob.parent(own);
			return own;
		}
		AnimatedMob parent = mob.parent();
		if (parent == null || !parent.isAlive() || parent.isYoung() || parent.level() != mob.level()
				|| mob.distanceTo(parent) > rule.sight()) {
			parent = young.adopt(mob, mob.level().getEntitiesOfClass(AnimatedMob.class,
					mob.getBoundingBox().inflate(rule.sight()),
					o -> o != mob && o.isAlive() && o.getType() == mob.getType()));
			mob.parent(parent);
		}
		return parent;
	}

	/** The nearest free place to stand within {@code keepWithin} of its parent, a block higher or lower at most. */
	private @Nullable Vec3 spot(AnimatedMob parent) {
		Level level = mob.level();
		int across = Mth.floor(rule.keepWithin());
		BlockPos at = parent.blockPosition();
		Vec3 nearest = null;
		for (BlockPos pos : BlockPos.betweenClosed(at.offset(-across, -1, -across), at.offset(across, 1, across))) {
			double floor = level.getBlockFloorHeight(pos);
			Vec3 to = new Vec3(pos.getX() + 0.5, pos.getY() + floor, pos.getZ() + 0.5);
			if (Double.isFinite(floor) && (nearest == null
					|| to.distanceToSqr(mob.position()) < nearest.distanceToSqr(mob.position())) && lands(to, parent)) {
				nearest = to;
			}
		}
		return nearest;
	}

	/** Whether it can come straight down there, by its parent and on nobody. */
	private boolean lands(Vec3 to, AnimatedMob parent) {
		AABB body = mob.getDimensions(mob.getPose()).makeBoundingBox(to);
		return to.distanceTo(parent.position()) <= rule.keepWithin() - INSIDE
				&& mob.level().getFluidState(BlockPos.containing(to)).isEmpty()
				&& mob.level().noCollision(mob, body.expandTowards(0, FlightDriver.CLEAR, 0).deflate(1.0E-3))
				&& mob.level().getEntitiesOfClass(LivingEntity.class, body, o -> o != mob && o.isAlive()).isEmpty();
	}
}
