package brutalvanilla.kit;

import brutalvanilla.kit.FlightRoutine.Choice;
import brutalvanilla.kit.FlightRoutine.Decision;
import brutalvanilla.kit.FlightRoutine.Where;
import java.util.Comparator;
import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Server-side, a young flier after its parent (#385), by the rule of the ground routine ({@link GroundPlan.Follow}): the
 * nearest grown one of its species it sees within the rule's range (for a flier the
 * further of its sight and hearing), once that is {@code beyond} blocks off, until within {@code keepWithin}. It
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
	/**
	 * A tick on which something is in its way counts 2, a free one takes 1 back, so climbing along a wall counts half of
	 * being held: at this much it gives up. Provisional.
	 */
	private static final int BLOCKED = 4 * SECOND;
	/** Blocks nearer than {@code keepWithin} it flies to, so that it gets within it. */
	private static final double INSIDE = 0.5;

	private final GroundPlan.Follow rule;
	private final AnimatedMob mob;
	private boolean going;
	/** The tick from which it may follow again. */
	private int from;
	private int blocked;
	private @Nullable Vec3 last;
	/** Where it lands by its parent, null while that is in the air. */
	private @Nullable Vec3 spot;
	private String reason = "";

	private AirFollow(GroundPlan.Follow rule, AnimatedMob mob) {
		this.rule = rule;
		this.mob = mob;
	}

	/** Gives a young one its size; null for a grown one, and for young that follow nobody. */
	static @Nullable AirFollow of(GroundPlan.@Nullable Young young, AnimatedMob mob) {
		if (young == null || !mob.isYoung()) {
			return null;
		}
		mob.sizeYoung(young.scale());
		return young.follow() == null ? null : new AirFollow(young.follow(), mob);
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

	/** Each tick in the air: flies after its parent, or in circles once by it. False when it gives up. */
	boolean fly() {
		AnimatedMob parent = mob.parent();
		if (parent == null || mob.distanceTo(parent) <= rule.keepWithin() - INSIDE) {
			mob.wings().coast();
			return true;
		}
		if (!mob.wings().toward(parent.position(), rule.speed(), Wings.HARD)) {
			giveUp();
			return false;
		}
		return true;
	}

	/** For one that moves by itself, a bat, each tick in the air: how it moves after its parent now; null when it gives up, as something is in its way. */
	@Nullable Vec3 step() {
		AnimatedMob parent = mob.parent();
		if (parent == null) {
			return Vec3.ZERO;
		}
		double step = rule.speed() / SECOND;
		Vec3 way = parent.position().subtract(mob.position());
		double left = way.length() - (rule.keepWithin() - INSIDE);
		boolean held = last != null && last.distanceTo(mob.position()) < step / 4;
		last = left > step ? mob.position() : null;
		blocked = mob.horizontalCollision || held ? blocked + 2 : Math.max(0, blocked - 1);
		if (blocked >= BLOCKED) {
			giveUp();
			return null;
		}
		if (mob.horizontalCollision) {
			return new Vec3(0, step, 0);    // over what stands in its way
		}
		return left <= 0 ? Vec3.ZERO : way.normalize().scale(Math.min(left, step));
	}

	/** It cannot get to its parent: for a while it lives as with none in sight. */
	void giveUp() {
		reason = "gets no nearer to its parent";
		going = false;
		from = mob.tickCount + PAUSE;
		blocked = 0;
		last = null;
		spot = null;
	}

	private String at(double distance) {
		return String.format(Locale.ROOT, "parent at %.1f, beyond %s", distance, rule.beyond());
	}

	/**
	 * Its parent, as the ground routine picks it: its own, else the one it has while that is alive and in range, else the nearest grown
	 * one it sees. shortcut: any grown one of its species, not the {@code follows} form (#385).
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
			parent = mob.level().getEntitiesOfClass(AnimatedMob.class, mob.getBoundingBox().inflate(rule.sight()),
					o -> o != mob && o.isAlive() && !o.isYoung() && o.getType() == mob.getType()
							&& mob.distanceTo(o) <= rule.sight() && mob.hasLineOfSight(o)).stream()
					.min(Comparator.comparingDouble(mob::distanceToSqr)).orElse(null);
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
		return to.distanceTo(parent.position()) <= rule.keepWithin()
				&& mob.level().getFluidState(BlockPos.containing(to)).isEmpty()
				&& mob.level().noCollision(mob, body.expandTowards(0, FlightDriver.CLEAR, 0).deflate(1.0E-3))
				&& mob.level().getEntitiesOfClass(LivingEntity.class, body, o -> o != mob && o.isAlive()).isEmpty();
	}
}
