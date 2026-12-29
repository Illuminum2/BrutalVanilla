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
	/** Its own turning circles within which it flies along with its parent, and beyond which it chases it again. */
	private static final double JOINS = 4, LOSES = 6;
	/**
	 * Its place by its parent, in that one's wing spans: so far behind, or further where the rule keeps it further, and so
	 * much lower, so that their wings do not meet where the parent turns across its way.
	 */
	private static final double SPANS = 2, LOWER = 0.75;
	/** Behind one that goes down this fast, blocks per second, it is no lower, so as not to come down before it. */
	private static final double SINKS = 1;
	/** Behind its parent it drifts from side to side: so far round it, once in so many seconds (estimates). */
	private static final double DRIFTS = Math.toRadians(50), DRIFT = 25;

	private final GroundPlan.Young young;
	private final GroundPlan.Follow rule;
	private final AnimatedMob mob;
	private boolean going;
	/** Whether it flies along with its parent rather than after it. */
	private boolean along;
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
		if (parent == null) {
			mob.wings().coast();
			return true;
		}
		Vec3 flies = parent.isNoGravity() ? parent.getDeltaMovement().scale(SECOND) : Vec3.ZERO;
		double across = Math.hypot(parent.getX() - mob.getX(), parent.getZ() - mob.getZ());
		boolean slow = flies.horizontalDistance() < rule.speed() / 2;
		along = !slow && across < Math.max(rule.keepWithin(), (along ? LOSES : JOINS) * mob.wings().turningCircle());
		boolean gets = along ? along(parent, flies) : after(parent, flies, across, slow);
		if (!gets) {
			giveUp();
		}
		return gets;
	}

	/** In a loose place behind its parent, at its speed and round the same curves. */
	private boolean along(AnimatedMob parent, Vec3 flies) {
		double span = parent.wings().span();
		double off = Math.max(rule.keepWithin() - INSIDE, SPANS * span);
		double seconds = (mob.tickCount + mob.getId()) / (double) SECOND;
		float drift = (float) (DRIFTS * Math.sin(2 * Math.PI * seconds / DRIFT));
		Vec3 behind = new Vec3(-flies.x, 0, -flies.z).normalize().scale(off).yRot(drift);
		// In a curve the outer place goes faster than the inner one.
		double turns = parent.wings().turns();
		double lower = LOWER * span * Math.clamp(1 + flies.y / SINKS, 0, 1);
		Vec3 goes = flies.add(-behind.z * turns, 0, behind.x * turns);
		return mob.wings().along(parent.position().add(behind.x, -lower, behind.z), goes, turns, fastest());
	}

	private boolean after(AnimatedMob parent, Vec3 flies, double across, boolean slow) {
		if (slow && mob.distanceTo(parent) <= rule.keepWithin() - INSIDE) {
			mob.wings().coast();
			return true;
		}
		// Height is not won by haste: only what lies ahead beyond the climb hurries it.
		double ahead = across - Math.abs(parent.getY() - mob.getY());
		double speed = Math.clamp(flies.horizontalDistance() + ahead / CLOSES, rule.speed(), fastest());
		return mob.wings().after(parent.position().add(flies.scale(LEADS)), speed);
	}

	private double fastest() {
		return Math.max(rule.speed(), HURRIES * mob.wings().cruise());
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

	/** Whether it has room to come down there, by its parent and on nobody. */
	private boolean lands(Vec3 to, AnimatedMob parent) {
		AABB body = mob.getDimensions(mob.getPose()).makeBoundingBox(to);
		return to.distanceTo(parent.position()) <= rule.keepWithin() - INSIDE
				&& mob.level().getFluidState(BlockPos.containing(to)).isEmpty() && !Harm.at(mob, body)
				&& mob.level().noCollision(mob, body.expandTowards(0, FlightDriver.CLEAR, 0).deflate(1.0E-3))
				&& mob.level().getEntitiesOfClass(LivingEntity.class, body, o -> o != mob && o.isAlive()).isEmpty();
	}
}
