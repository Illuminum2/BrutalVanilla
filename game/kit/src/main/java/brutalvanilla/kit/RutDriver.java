package brutalvanilla.kit;

import brutalvanilla.anim.Clip;
import brutalvanilla.kit.GroundSeason.Season;
import brutalvanilla.kit.RutEncounter.End;
import brutalvanilla.kit.RutEncounter.Order;
import brutalvanilla.kit.RutEncounter.Seen;
import brutalvanilla.kit.RutEncounter.Until;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.util.LandRandomPos;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Server-side, one animal's side of a rut fight (design.md#9): finds a fitting rival in sight whose own driver agrees,
 * shares one {@link RutEncounter} with it and carries out this animal's orders. It owns the mob's navigation and clips
 * while {@link #fighting()}. The caller ticks it every tick in which the animal has nothing more urgent to do, and
 * calls {@link #stop} when it has; an animal whose driver is not ticked neither joins nor stays in a fight.
 *
 * <p>Who fights whom is kept only in the two drivers, so nothing is left behind when an animal goes.
 * Nobody is hurt: no plan says what a clash does to the loser.
 */
public final class RutDriver {
	private static final int THINK = 10;
	private static final int SECOND = 20;
	/**
	 * Ticks after a fight, however it ended, before either looks for the next. Provisional: no plan has a value, but
	 * without one a pair would start again at once.
	 */
	public static final int PAUSE = 60 * SECOND;
	/** The season a bout in play is started in: it passes in every one. */
	private static final String ANY_SEASON = GroundSeason.Season.SPRING.name().toLowerCase(Locale.ROOT);
	/** Degrees a tick it turns to its rival, and how near it must face before a clip, as the ground routine's. */
	private static final float TURN = 15, FACING = 20;
	/** Blocks within which it goes straight at its rival: a path ends a little short of it. */
	private static final double STRAIGHT = 3;
	/** How far up or down a point to go away to may lie, in blocks. */
	private static final int CLIMB = 7;
	/** Blocks a tick each gives way at most when they are nearer than they met, so a lunge still shows. Provisional. */
	private static final double GIVE_WAY = 0.1;

	/**
	 * The plan's fight as {@code tools/rut_plan.py} writes it; {@code sight}: blocks it sees a rival in; {@code play}
	 * its bout in play, null without one.
	 */
	public record Plan(String name, double sight, RutEncounter.Plan encounter, @Nullable Play play) {
		/** One with no bout in play. */
		public Plan(String name, double sight, RutEncounter.Plan encounter) {
			this(name, sight, encounter, null);
		}
	}

	/**
	 * A bout in play (the ibex's {@code play_spar}): the fight's own steps with a rival of its forms, in any season and
	 * whatever its urge, on average once in {@code minutes} while it is free. Only the one that starts it draws: the
	 * other joins when it is free and of the forms.
	 */
	public record Play(String name, double minutes) {}

	/** An animal's form ("main" or another of its card), mass in kg and seasonal urge, 0 to 1. */
	public record Traits(String form, double mass, double urge) {}

	/** What the kit cannot read from an animal yet. */
	public interface Inputs {
		/** This animal's traits now; null while any of them is unknown, and then it does not fight. */
		@Nullable Traits traits();

		/** The driver of another animal, null for one without. */
		@Nullable RutDriver driver(AnimatedMob other);

		/** Whether it is free to join, by its clips. */
		default boolean idle(AnimatedMob mob) {
			return mob.action() == null && !mob.hasWaiting();
		}

		/** {@code self} as it meets this rival, asked once both are willing; null for no fight between them now. */
		default RutEncounter.@Nullable Animal meet(RutDriver rival, RutEncounter.Animal self,
				RutEncounter.Animal other) {
			return self;
		}
	}

	/** The encounter both drivers hold, and the game tick it last advanced in: the first of them to tick advances it. */
	private static final class Fight {
		private final RutEncounter encounter;
		private final RutDriver self, other;
		/** A bout in play, not the rut's fight. */
		private final boolean play;
		private long advanced;

		private Fight(RutEncounter encounter, RutDriver self, RutDriver other, boolean play, long now) {
			this.encounter = encounter;
			this.self = self;
			this.other = other;
			this.play = play;
			advanced = now;
		}
	}

	private final Plan plan;
	private final AnimatedMob mob;
	private final Inputs inputs;
	private final Function<BlockPos, @Nullable Season> seasons;
	private final Random random;
	/** The fight's steps in play: every season, any urge; null without a bout in play. */
	private final RutEncounter.@Nullable Plan playing;
	private @Nullable Fight fight;
	private @Nullable End lastEnd;
	private boolean lastPlayed, playDue;
	private int pauseUntil;
	/** The game tick it was last ticked in. */
	private long ticked = Long.MIN_VALUE / 2;
	/** Where the step began, and whether it has begun its clip. */
	private Vec3 from = Vec3.ZERO;
	private boolean begun;
	/** How near they came to meet; they hold that distance until one goes. */
	private double met;

	/** {@code seasons}: the season at a place, null while unknown: no fight. */
	public RutDriver(Plan plan, AnimatedMob mob, Inputs inputs, Function<BlockPos, @Nullable Season> seasons,
			Random random) {
		this.plan = plan;
		this.mob = mob;
		this.inputs = inputs;
		this.seasons = seasons;
		this.random = random;
		RutEncounter.Plan rut = plan.encounter();
		playing = plan.play() == null ? null : new RutEncounter.Plan(RutEncounter.Starts.anyTime(rut.starts().forms()),
				rut.other(), rut.steps(), rut.limitTicks());
	}

	public Plan plan() {
		return plan;
	}

	Inputs inputs() {
		return inputs;
	}

	/** The behaviour it plays now: the fight's, or its bout in play's while that is under way. */
	public String name() {
		Fight now = fight;
		return now != null && now.play ? plan.play().name() : plan.name();
	}

	/** Whether its last fight was a bout in play, which leaves the rut's urge alone. */
	public boolean lastPlayed() {
		return lastPlayed;
	}

	public boolean fighting() {
		return fight != null;
	}

	/** The fight under way, the same for both animals; null without one. */
	public @Nullable RutEncounter encounter() {
		return fight == null ? null : fight.encounter;
	}

	/** How its last fight ended, null before the first; the urge it leaves is the caller's. */
	public @Nullable End lastEnd() {
		return lastEnd;
	}

	/** The gait it moves in, {@code stand} when it does not. */
	public String gait() {
		Order order = fight == null ? null : fight.encounter.order(this);
		return order == null || order.slot().action() || mob.getNavigation().isDone() && !mob.isMoving() ? "stand"
				: order.slot().clip();
	}

	/** For the decision log. */
	public String reason() {
		Fight now = fight;
		if (now == null) {
			return lastEnd == null ? "no fight" : "fight ended: " + lastEnd.name().toLowerCase(Locale.ROOT);
		}
		return String.format(Locale.ROOT, "rival at %.1f, step %d of %d", mob.distanceTo(rival(now).mob),
				now.encounter.step() + 1, plan.encounter().steps().size());
	}

	/** One tick; true while it fights, which then owns the mob. */
	public boolean tick() {
		long now = mob.level().getGameTime();
		ticked = now;
		if (fight == null && mob.thinks()) {
			seek(now);
		}
		if (fight != null) {
			advance(fight, now);
		}
		if (fight != null) {
			carryOut(fight);
		}
		return fight != null;
	}

	/** Breaks off the fight for both, for a threat or another interruption. */
	public void stop() {
		if (fight != null) {
			fight.encounter.interrupt();
			end(fight);
		}
	}

	// --- The shared fight -------------------------------------------------------------------------------------

	private void seek(long now) {
		Play play = plan.play();
		if (play != null && !playDue && free(now) && random.nextDouble() < THINK / (play.minutes() * 60 * SECOND)) {
			playDue = true;
		}
		RutEncounter.Animal self = willing(now, false);
		boolean inPlay = self == null && playDue && playing != null;
		if (inPlay) {
			self = willing(now, true);
		}
		String season = inPlay ? ANY_SEASON : season();
		if (self == null || season == null) {
			return;
		}
		RutEncounter.Plan bout = inPlay ? playing : plan.encounter();
		List<AnimatedMob> near = mob.level().getEntitiesOfClass(AnimatedMob.class,
				mob.getBoundingBox().inflate(plan.sight()),
				o -> o != mob && mob.distanceTo(o) <= plan.sight());
		near.sort(Comparator.comparingDouble(mob::distanceToSqr));
		for (AnimatedMob one : near) {
			RutDriver other = inputs.driver(one);
			RutEncounter.Animal rival = other == null ? null : other.willing(now, inPlay);
			if (rival == null || !mob.hasLineOfSight(one)) {
				continue;
			}
			// Both are free, so nobody is engaged; the map serves this fight alone.
			var met = inputs.meet(other, self, rival);
			var encounter = met == null ? null : RutEncounter.start(bout, season, met, rival, new HashMap<>(), random);
			if (encounter != null) {
				var started = new Fight(encounter, this, other, inPlay, now);
				begin(started);
				other.begin(started);
				return;
			}
		}
	}

	/** Whether it could join a fight now: ticked, idle or walking, unhurt, and its last fight long enough ago. */
	private boolean free(long now) {
		return fight == null && present(now) && mob.tickCount >= pauseUntil && inputs.idle(mob)
				&& mob.onGround() && !mob.isInWater() && !hit();
	}

	private boolean present(long now) {
		return mob.isAlive() && now - ticked <= 1;
	}

	/** Hurt by anything just now, or by a mob the game still remembers. */
	private boolean hit() {
		return mob.hurtTime > 0 || mob.getLastHurtByMob() != null;
	}

	/**
	 * This animal if it is free and passes the starts of its fight where it stands, or of its bout in play, else null.
	 * Each asks its own season: the other's not known yet keeps it out of a fight, but not out of play.
	 */
	private RutEncounter.@Nullable Animal willing(long now, boolean inPlay) {
		RutEncounter.Plan bout = inPlay ? playing : plan.encounter();
		if (bout == null || !free(now)) {
			return null;
		}
		String season = inPlay ? ANY_SEASON : season();
		Traits traits = season == null ? null : inputs.traits();
		if (season == null || traits == null) {
			return null;
		}
		var animal = new RutEncounter.Animal(this, EntityType.getKey(mob.getType()).toString(), traits.form(),
				traits.mass(), traits.urge());
		return bout.starts().pass(season, animal) ? animal : null;
	}

	/** The calendar season where it stands, as the plan names it; null while unknown. */
	private @Nullable String season() {
		Season season = seasons.apply(mob.blockPosition());
		return season == null ? null : season.name().toLowerCase(Locale.ROOT);
	}

	private RutDriver rival(Fight fight) {
		return fight.self == this ? fight.other : fight.self;
	}

	private void begin(Fight started) {
		fight = started;
		if (started.play) {
			playDue = false;
		}
		met = 0;
		enter();
	}

	private static void advance(Fight fight, long now) {
		if (fight.advanced == now) {
			return;
		}
		fight.advanced = now;
		int step = fight.encounter.step();
		if (fight.self.hit() || fight.other.hit()) {
			fight.encounter.interrupt();
		} else {
			fight.encounter.tick(fight.self.mob.distanceTo(fight.other.mob), fight.self.seen(now), fight.other.seen(now));
		}
		if (fight.encounter.end() != null) {
			end(fight);
		} else if (fight.encounter.step() != step) {
			if (fight.self.plan.encounter().steps().get(step).until() instanceof Until.Within within) {
				fight.self.met = fight.other.met = within.blocks();
			}
			fight.self.enter();
			fight.other.enter();
		}
	}

	private Seen seen(long now) {
		return new Seen(present(now), begun && mob.action() == null, horizontal(from));
	}

	private static void end(Fight fight) {
		fight.self.leave(fight.encounter.end());
		fight.other.leave(fight.encounter.end());
	}

	private void leave(@Nullable End end) {
		lastPlayed = fight != null && fight.play;
		fight = null;
		lastEnd = end;
		pauseUntil = mob.tickCount + PAUSE;
		halt();
		if (end == End.DONE || end == End.TIE) {
			mob.release();
		} else {
			mob.hurry(MobAnimation.DEFAULT_HURRY);
		}
	}

	/** Its part of a new step begins: what it did in the last one ends, a held clip by its own way out. */
	private void enter() {
		halt();
		mob.release();
		from = mob.position();
		begun = false;
	}

	private void halt() {
		mob.getNavigation().stop();
		mob.stopMove();
	}

	// --- Its orders -------------------------------------------------------------------------------------------

	private void carryOut(Fight fight) {
		AnimatedMob rival = rival(fight).mob;
		Order order = fight.encounter.order(this);
		if (order == null || order.toward()) {
			giveWay(rival);
		}
		if (order == null) {
			face(rival);
			return;
		}
		Clip playing = mob.action();
		String clip = order.slot().clip();
		if (!order.slot().action()) {
			if (playing != null) {
				mob.hurry(MobAnimation.DEFAULT_HURRY);
			} else if (order.toward()) {
				approach(rival, mob.gaitSpeed(clip));
			} else {
				goAway(rival, mob.gaitSpeed(clip));
			}
			return;
		}
		boolean facing = face(rival);
		if (playing != null) {
			// The last step's clip goes first: one left waiting would start after the fight if that ended meanwhile.
			if (!begun) {
				mob.hurry(MobAnimation.DEFAULT_HURRY);
			}
			return;
		}
		boolean once = plan.encounter().steps().get(fight.encounter.step()).until() instanceof Until.ActionDone;
		if (facing && !(once && begun)) {
			begun = true;
			// For a time it holds a clip with a loop section; one without is played again and again.
			if (!once && mob.rig().clip(clip).hasLoop()) {
				mob.start(clip);
			} else {
				mob.play(clip);
			}
		}
	}

	private void approach(AnimatedMob rival, float speed) {
		if (!mob.thinks() && (mob.isMoving() || !mob.getNavigation().isDone())) {
			return;
		}
		// Over the last blocks no path looks at the ground, so it does.
		if (horizontal(rival.position()) <= STRAIGHT && StraightWay.safe(mob, rival.position())) {
			mob.move(rival.position(), speed);
		} else {
			mob.stopMove();
			mob.getNavigation().moveTo(rival, mob.speedModifier(speed));
		}
	}

	private void goAway(AnimatedMob rival, float speed) {
		if (!mob.getNavigation().isDone()) {
			return;
		}
		Vec3 to = LandRandomPos.getPosAway(mob, (int) plan.sight(), CLIMB, rival.position());
		if (to != null) {
			mob.getNavigation().moveTo(to.x, to.y, to.z, mob.speedModifier(speed));
		}
	}

	/** Heads locked they hold the distance they met at: a lunge or a push brings them nearer, never through each other. */
	private void giveWay(AnimatedMob rival) {
		double near = met - horizontal(rival.position());
		if (near > 0) {
			Vec3 away = mob.position().subtract(rival.position()).multiply(1, 0, 1).normalize();
			mob.move(MoverType.SELF, away.scale(Math.min(near / 2, GIVE_WAY)));
		}
	}

	private double horizontal(Vec3 to) {
		return Math.hypot(to.x - mob.getX(), to.z - mob.getZ());
	}

	/** Turns the body towards the target, unless its action holds it; true once facing it. */
	private boolean face(Entity target) {
		mob.getLookControl().setLookAt(target);
		float want = (float) (Mth.atan2(target.getZ() - mob.getZ(), target.getX() - mob.getX()) * Mth.RAD_TO_DEG)
				- 90.0F;
		float off = Mth.wrapDegrees(want - mob.getYRot());
		Clip action = mob.action();
		if (action == null || !action.with().isEmpty()) {
			float turn = Mth.clamp(off, -TURN, TURN);
			mob.setYRot(mob.getYRot() + turn);
			mob.setYBodyRot(mob.getYRot());
			off -= turn;
		}
		return Math.abs(off) <= FACING;
	}
}
