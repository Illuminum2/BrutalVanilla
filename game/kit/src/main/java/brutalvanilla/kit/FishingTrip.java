package brutalvanilla.kit;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * The fishing of a ground animal (#450), for {@link GroundRoutine}: its {@link StrikeDriver}, and before it the plan's
 * {@link ShortFlight} to the zone the feed starts in. It owns the animal while {@link #active()}.
 */
final class FishingTrip {
	private static final int SECOND = 20;
	/** Ticks until it looks for water to fly to again, and after a hit. shortcut: provisional, as StrikeDriver's. */
	private static final int LOOK_AGAIN = 5 * SECOND, SHAKEN = 3 * SECOND;
	/** Blocks across and up or down it looks for water to fly to in, and how many spots it tries a way to. */
	private static final int SEARCH = 16, LAYERS = 4, TRIES = 8;
	private final GroundPlan.Fishing plan;
	private final AnimatedMob mob;
	private final GroundSite site;
	private final BlockPos home;
	private final double range;
	private final StrikeDriver strike;
	private final @Nullable ShortFlight flight;
	private int nextFlight;
	private String reason = "settling";

	/** @param range blocks round its home it goes fishing in, its wander's range */
	FishingTrip(GroundPlan.Fishing plan, AnimatedMob mob, GroundSite site, BlockPos home, double range, long seed) {
		this.plan = plan;
		this.mob = mob;
		this.site = site;
		this.home = home;
		this.range = range;
		strike = new StrikeDriver(plan.feed(), mob, site, range, false, seed);
		GroundPlan.Flight fly = plan.fly();
		flight = fly == null ? null : new ShortFlight(mob, fly.leave(), fly.arrive());
	}

	boolean flying() {
		return flight != null && flight.flying();
	}

	boolean active() {
		return flying() || strike.active();
	}

	String behaviour() {
		return flying() ? plan.fly().behaviour() : strike.behaviour();
	}

	String gait() {
		return flying() ? plan.fly().gait() : strike.gait();
	}

	String reason() {
		return reason;
	}

	/**
	 * One tick in which nothing more urgent runs: goes on with what it does, or else starts to fish where it stands, or
	 * takes off for water. Returns the hunger to keep.
	 */
	double tick(double hunger) {
		if (flying()) {
			flight.tick();
			if (!flight.flying()) {
				reason = flight.reason();
				nextFlight = mob.tickCount + (reason.equals("landed") ? 0 : SHAKEN);
			}
			return hunger;
		}
		boolean fished = strike.active();
		hunger = strike.tick(hunger);
		if (strike.active() || fished) {
			reason = strike.reason();
		} else {
			fly(hunger);
		}
		return hunger;
	}

	private void fly(double hunger) {
		GroundPlan.Flight fly = plan.fly();
		if (fly == null || !(hunger > fly.hungerAbove()) || mob.tickCount < nextFlight || !mob.onGround()
				|| mob.action() != null || mob.hasWaiting() || inZone(mob.position())
				|| mob.getLastHurtByMob() != null && mob.tickCount - mob.getLastHurtByMobTimestamp() < SHAKEN) {
			return;
		}
		for (Vec3 spot : spots()) {
			if (flight.start(spot, fly.speed())) {
				reason = "hungry, flying to " + plan.feed().startZone();
				return;
			}
		}
		nextFlight = mob.tickCount + LOOK_AGAIN;
	}

	/** Where it could land to fish, the nearest first: on the floor of water in the zone, with its catch. */
	private List<Vec3> spots() {
		BlockPos feet = mob.blockPosition();
		int r = (int) Math.min(Math.ceil(range), SEARCH);
		List<Vec3> spots = new ArrayList<>();
		for (BlockPos pos : BlockPos.betweenClosed(feet.offset(-r, -LAYERS, -r), feet.offset(r, LAYERS, r))) {
			if (water(pos) && !water(pos.below()) && pos.distSqr(home) <= range * range && catches(pos)
					&& inZone(Vec3.atBottomCenterOf(pos))) {
				spots.add(Vec3.atBottomCenterOf(pos));
			}
		}
		spots.sort(Comparator.comparingDouble(mob.position()::distanceToSqr));
		return spots.subList(0, Math.min(spots.size(), TRIES));
	}

	/** Whether the feed's source is at these feet. */
	boolean catches(BlockPos pos) {
		return site.food(mob.level(), pos).contains(plan.feed().source().name());
	}

	/** Whether it stands in water of the zone its feed starts in. */
	boolean wading() {
		return mob.isInWater() && inZone(mob.position());
	}

	private boolean inZone(Vec3 at) {
		String zone = plan.feed().startZone();
		// A block up from a point on the floor is still its zone; the water round the feet decides.
		return zone != null && zone.equals(SwimDriver.zoneAt(mob.level(), new Vec3(at.x, Mth.floor(at.y + 0.2), at.z),
				mob.getBbHeight(), site));
	}

	private boolean water(BlockPos pos) {
		return mob.level().getFluidState(pos).is(FluidTags.WATER);
	}

	/** Breaks off whatever it does, leaving no clip, move or missing gravity of its own. */
	void stop(String why) {
		reason = why;
		if (flight != null) {
			flight.stop(why);
		}
		strike.stop(why);
	}
}
