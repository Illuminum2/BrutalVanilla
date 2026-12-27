package brutalvanilla.kit;

import brutalvanilla.flight.Airframe;
import brutalvanilla.flight.Flyer;
import brutalvanilla.flight.Pilot;
import net.minecraft.world.phys.AABB;

/** Takes an animal that struck its prey out of a dive down with it, and over the ground on its feet to a stop. */
final class Skid {
	/** Blocks per second it skids at when its feet meet the ground, at most, and the seconds in which it slows to that. */
	private static final double SKIDS = 7, SLOWS = 0.15;
	/** Speed down that keeps it on the ground, and speed over it at which it stands, in blocks per second. */
	private static final double PRESSES = 1, STANDS = 0.3;
	/** Blocks of free fall under it from which it does not come down with what it struck but flies on. */
	private static final double FALLS_WITH = 3;
	/** Blocks between two looks along the way it skids. */
	private static final double SLIDES = 0.5;
	/** Ticks after which it no longer skids, whatever happens. */
	private static final int SKIDDED = 2 * Wings.SECOND;

	private final AnimatedMob mob;
	private final Flyer flyer;
	private final Pilot pilot;
	private final AirSpace space;
	private final FlightClips clips;

	/** How it slows on the ground, in blocks per second squared; 0 until its feet are there. */
	private double brakes;
	/** Ticks since it struck. */
	private int skidded;

	Skid(AnimatedMob mob, Flyer flyer, Pilot pilot, AirSpace space, FlightClips clips) {
		this.mob = mob;
		this.flyer = flyer;
		this.pilot = pilot;
		this.space = space;
		this.clips = clips;
	}

	/** From the strike on. */
	void begin() {
		brakes = 0;
		skidded = 0;
	}

	/** Whether it goes on for another step, rather than fly on. */
	boolean goesOn(boolean onFeet) {
		return ++skidded <= SKIDDED && (onFeet || brakes != 0 || space.below() <= FALLS_WITH && !space.overWater());
	}

	/** Its feet are on the ground: from the first time on it brakes. */
	void touch() {
		if (brakes == 0) {
			brakes = Math.max(1, Math.min(flyer.forward(), SKIDS)) / clips.skid();
		}
	}

	/** Whether it has come to rest. */
	boolean stands() {
		return brakes > 0 && flyer.forward() < STANDS;
	}

	void step(boolean onFeet) {
		double forward = flyer.forward();
		double slows = Math.max(0, forward - SKIDS) / SLOWS;
		if (brakes > 0) {
			double free = slideway(forward * forward / (2 * brakes));
			slows = Math.max((forward - SKIDS) / Wings.TICK, Math.max(brakes, forward * forward / (2 * free)));
		}
		pilot.skid(-Math.min(slows, forward / Wings.TICK),
				onFeet ? (-PRESSES - flyer.up()) / Wings.TICK : -Airframe.GRAVITY);
	}

	/** Blocks it can slide on the way it faces, at most so many: up to a wall, an edge, water or where nothing ticks. */
	private double slideway(double far) {
		double x = -Math.sin(flyer.heading()), z = Math.cos(flyer.heading());
		double step = mob.maxUpStep(), down = 0;
		for (double way = SLIDES; way < far + SLIDES; way += SLIDES) {
			AABB at = mob.getBoundingBox().move(x * way, step - down, z * way);
			if (!mob.level().noCollision(mob, at) || mob.level().noCollision(mob, at.move(0, -step - 1.1, 0))
					|| mob.level().containsAnyLiquid(at.move(0, -step, 0)) || Harm.at(mob, at.move(0, -step, 0))
					|| !space.ticks(mob.getX() + x * way, mob.getZ() + z * way)) {
				return way - SLIDES + 0.01;
			}
			if (mob.level().noCollision(mob, at.move(0, -step - 1, 0))) {
				down++;
			}
		}
		return far;
	}
}
