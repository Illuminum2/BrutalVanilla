package brutalvanilla.kit;

import brutalvanilla.kit.RutEncounter.Other;
import brutalvanilla.kit.RutEncounter.Role;
import brutalvanilla.kit.RutEncounter.Slot;
import brutalvanilla.kit.RutEncounter.Starts;
import brutalvanilla.kit.RutEncounter.Step;
import brutalvanilla.kit.RutEncounter.Until;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.world.entity.ai.attributes.Attributes;
import org.jspecify.annotations.Nullable;

/**
 * Two of a kind at one carcass (#385, a flier's {@code squabble}): the heavier displays, then the lighter walks off its
 * place. A {@link RutDriver} fights it out; this is what it asks of a bird. {@link FlightDriver} ticks it while the bird
 * stands at a carcass.
 *
 * <p>Once per encounter, one time the two are at the same carcass: {@link Met} remembers whom a bird has met until it
 * leaves. The owner's rule for two of the very same weight (#385): a small chance that one of them, picked at random,
 * starts.
 */
public final class Squabble implements RutDriver.Inputs {
	/** The chance of a squabble between two of the very same weight, rolled once an encounter. Provisional. */
	public static final double CHANCE = 0.2;
	/** Blocks in which it looks for the other: both stand within the carcass's reach of one. Provisional. */
	private static final double SIGHT = 8;
	/** Blocks from a carcass at which a bird has left it, and its encounters there are over. Provisional. */
	static final double LEFT = 8;
	/** The longest a step takes, in ticks. Provisional. */
	private static final int LIMIT = 200;

	/**
	 * @param within  blocks to the carcass they squabble within
	 * @param hunger  both are hungrier than this
	 * @param display the heavier's clip
	 * @param gait    the lighter walks off in it, {@code away} blocks
	 * @param chance  {@link #CHANCE}
	 */
	public record Plan(String name, double within, double hunger, String display, String gait, double away,
			double chance) {
		public Plan(String name, double within, double hunger, String display, String gait, double away) {
			this(name, within, hunger, display, gait, away, CHANCE);
		}
	}

	/** Whom one bird has met at this carcass, and who starts. */
	public static final class Met {
		private final Set<Met> met = Collections.newSetFromMap(new WeakHashMap<>());

		/**
		 * The weight it meets {@code other} with: its own, so the heavier starts, or for two of the same weight a hair
		 * more or less, by chance. NaN for no squabble: they met already, or the roll failed.
		 */
		public double meet(Met other, double mass, double otherMass, double chance, Random random) {
			if (met.contains(other) && other.met.contains(this)) {
				return Double.NaN;
			}
			met.add(other);
			other.met.add(this);
			if (mass != otherMass) {
				return mass;
			}
			if (random.nextDouble() >= chance) {
				return Double.NaN;
			}
			return random.nextBoolean() ? Math.nextUp(mass) : Math.nextDown(mass);
		}

		/** It left the carcass. */
		public void leave() {
			met.clear();
		}
	}

	private final Plan plan;
	private final AnimatedMob mob;
	private final double mass;
	/** The clip it eats with, which a squabble breaks off. */
	private final String feed;
	private final Random random;
	private final RutDriver driver;
	private final Met met = new Met();
	/** Its drive and whether it stands at the carcass, at its last tick. */
	private double hunger;
	private boolean there;

	Squabble(Plan plan, AnimatedMob mob, double mass, String feed, Random random) {
		this.plan = plan;
		this.mob = mob;
		this.mass = mass;
		this.feed = feed;
		this.random = random;
		var encounter = new RutEncounter.Plan(new Starts("spring", mob.form(), plan.hunger),
				new Other(true, mob.form(), 1),
				List.of(new Step(Role.HEAVIER, new Slot(true, plan.display), new Until.ActionDone()),
						new Step(Role.LIGHTER, new Slot(false, plan.gait), new Until.Moved(plan.away))),
				LIMIT);
		// Its starts ask no real season: it squabbles all year.
		driver = new RutDriver(new RutDriver.Plan(plan.name, SIGHT, encounter), mob, this,
				place -> GroundSeason.Season.SPRING, random);
		mob.rut(driver);
	}

	Plan plan() {
		return plan;
	}

	RutDriver driver() {
		return driver;
	}

	/**
	 * A tick on the ground.
	 *
	 * @param atCarcass it stands within {@link Plan#within} of one
	 * @return true while it squabbles, which then owns the bird
	 */
	boolean tick(double hunger, boolean atCarcass) {
		this.hunger = hunger;
		there = atCarcass;
		return driver.tick();
	}

	void stop() {
		driver.stop();
	}

	void leave() {
		met.leave();
	}

	/** What it weighs itself, else its plan's mass by its size. */
	private double weight() {
		return GroundRoutine.ownMass(mob, mass * mob.getAttributeValue(Attributes.SCALE));
	}

	@Override
	public RutDriver.@Nullable Traits traits() {
		return there ? new RutDriver.Traits(mob.form(), weight(), hunger) : null;
	}

	@Override
	public @Nullable RutDriver driver(AnimatedMob other) {
		return other.rut();
	}

	@Override
	public boolean idle(AnimatedMob mob) {
		return mob.action() == null || mob.action().name().equals(feed) && !mob.hasWaiting();
	}

	@Override
	public RutEncounter.@Nullable Animal meet(RutDriver rival, RutEncounter.Animal self, RutEncounter.Animal other) {
		if (!(rival.inputs() instanceof Squabble theirs)) {
			return null;
		}
		double weight = met.meet(theirs.met, self.mass(), other.mass(), plan.chance, random);
		return Double.isNaN(weight) ? null
				: new RutEncounter.Animal(self.id(), self.species(), self.form(), weight, self.urge());
	}
}
