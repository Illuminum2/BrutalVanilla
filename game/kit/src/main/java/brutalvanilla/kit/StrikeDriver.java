package brutalvanilla.kit;

import brutalvanilla.kit.StrikeFeed.Phase;
import brutalvanilla.kit.StrikeFeed.Spot;
import brutalvanilla.kit.StrikeFeed.Step;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Server-side, one animal that fishes (#450): finds water in the zones of its {@link StrikeFeed} plan, walks or swims
 * there and carries out the feed. A spot is the top block of water in one of those zones ({@link Wading#catchAt})
 * where its {@link GroundSite#food} has the plan's source, as for a swimmer's food; the kit's own site has none.
 *
 * <p>It owns the animal only while {@link #active()}. The caller ticks it every tick in which nothing more urgent runs,
 * moves the animal no other way while it is active (a swimmer's own keeping afloat included), and calls {@link #stop}
 * when a threat or another drive takes over. A hit ends it by itself.
 *
 * <p>Ended early during the wait, the clip is cut: hurried out, a wait whose way out is the strike would strike.
 */
public final class StrikeDriver {
	private static final int THINK = 10;
	private static final int SECOND = 20;
	/**
	 * Ticks until it looks again after finding no spot, leaves a spot it gave up and does nothing after a hit.
	 * shortcut: provisional, as no plan gives them; {@link SwimDriver}'s and {@link HuntDriver}'s.
	 */
	private static final int LOOK_AGAIN = 5 * SECOND, AVOID = 30 * SECOND, SHAKEN = 3 * SECOND;
	/** Longest search for a spot, in blocks, as {@link SwimDriver}'s. */
	private static final int SEARCH = 16;
	/** Spots it tries a path to in one look, and thinks in a row without a path before it gives its spot up. */
	private static final int TRIES = 3, NO_PATH = 2;
	/** Blocks across within which it walks straight at its spot, as {@link GroundRoutine} does at a carcass. */
	private static final double STEP_TO = 3;

	/** Blocks up and down it looks for a bank, and blocks from it at which it is there. */
	private static final int BANK_LAYERS = 2;
	/** Blocks read to tell whether one is dry ground, at most. */
	private static final int BANK_LOOKS = 3;
	private static final double ON_BANK = 1;
	/** What a catch looks like in its mouth: the water gives no species. */
	private static final EntityType<?> CATCH = EntityTypes.SALMON;

	/** A spot it gave up, and the age until which it leaves the water round it. */
	private record Left(BlockPos at, int until) {}

	private final StrikeFeed.Plan plan;
	private final StrikeFeed feed;
	private final AnimatedMob mob;
	private final GroundSite site;
	private final double range;
	private final boolean swims;
	private final List<Left> left = new ArrayList<>();
	/** The spot it goes to or waits at. */
	private @Nullable Spot spot;
	private int targetUntil;
	private int pathless;
	private int nextLook;
	/** Where it carries its catch to. */
	private @Nullable BlockPos bank;
	/** Its search for that place, spread over ticks: it stays with its catch meanwhile. */
	private @Nullable PlaceSearch banks;
	/** When it looks no longer for one and eats where it is. */
	private int banksUntil;
	private boolean carries;
	private String reason = "settling";

	/**
	 * @param range blocks around it in which it looks for a spot, at most 16: its wander's range, as no feed gives one
	 * @param swims whether it gets to its spot by swimming, else on foot, wading where the water is shallow, a wader from the bank where it is not
	 */
	public StrikeDriver(StrikeFeed.Plan plan, AnimatedMob mob, GroundSite site, double range, boolean swims, long seed) {
		this.plan = plan;
		this.mob = mob;
		this.site = site;
		this.range = Math.min(range, SEARCH);
		this.swims = swims;
		feed = new StrikeFeed(plan, new Random(seed));
	}

	/** Whether it goes fishing, waits, strikes or eats: then it owns the animal's moves and actions. */
	public boolean active() {
		return feed.phase() != Phase.IDLE;
	}

	/** Whether it has caught nothing yet: another drive may still take over without wasting a catch. */
	public boolean empty() {
		return feed.phase() == Phase.GOING || feed.phase() == Phase.WAITING;
	}

	public String behaviour() {
		return active() ? plan.behaviour() : "idle";
	}

	public String reason() {
		return reason;
	}

	/** The gait it moves in, {@code stand} when it does not. */
	public String gait() {
		boolean moving = (feed.phase() == Phase.GOING || feed.phase() == Phase.CARRYING) && (swims || mob.isMoving() || !mob.getNavigation().isDone());
		return moving && plan.gait() != null ? plan.gait() : "stand";
	}

	/** Breaks off its feed, leaving no clip or move of its own. The hunger it has eaten off stays with the caller. */
	public void stop(String why) {
		if (!active()) {
			return;
		}
		reason = why;
		boolean waiting = feed.phase() == Phase.WAITING || mob.hasWaiting();
		feed.stop();
		spot = null;
		dropCatch();
		halt();
		if (mob.action() != null && ours(mob.action().name()) || mob.hasWaiting()) {
			if (waiting) {
				mob.cut();
			} else {
				mob.hurry(MobAnimation.DEFAULT_HURRY);
			}
		}
		nextLook = mob.tickCount + THINK;
	}

	/** One tick at this hunger (0 to 1); returns the hunger to keep, which falls once it has its catch. */
	public double tick(double hunger) {
		if (active() && mob.getLastHurtByMob() != null && mob.getLastHurtByMobTimestamp() >= mob.tickCount - 1) {
			stop("hit by " + EntityType.getKey(mob.getLastHurtByMob().getType()).getPath());
			nextLook = mob.tickCount + SHAKEN;
		}
		if (!active()) {
			return look(hunger);
		}
		if (feed.phase() == Phase.WAITING && mob.action() == null && !mob.hasWaiting()) {
			stop("its wait was cut short");
			return hunger;
		}
		if (feed.phase() == Phase.GOING && (mob.tickCount >= targetUntil || pathless >= NO_PATH)) {
			leave(BlockPos.containing(spot.x(), spot.y(), spot.z()));
			stop("gave up the spot: did not get there");
			return hunger;
		}
		if (feed.phase() == Phase.CARRYING) {
			carry();
		}
		return carryOut(hunger, spot);
	}

	/** Once a think while it does nothing: starts the feed at the nearest spot it can use. */
	private double look(double hunger) {
		if (mob.tickCount < nextLook || mob.action() != null || mob.hasWaiting()
				|| !mob.onGround() && !mob.isInWater()) {
			return hunger;
		}
		nextLook = mob.tickCount + THINK;
		Spot found = null;
		// Looking costs a pass over the blocks round it: not while its feed would not start.
		if (hunger > plan.hungerAbove() && (plan.startZone() == null || plan.startZone().equals(Wading.standingAt(mob, mob.position(), site)))) {
			left.removeIf(l -> l.until() <= mob.tickCount);
			found = nearest();
			if (found == null) {
				nextLook = mob.tickCount + LOOK_AGAIN;
				if (!left.isEmpty()) {
					reason = "gave up the spot: no way to it";
					return hunger;
				}
			}
		}
		return carryOut(hunger, found);
	}

	private double carryOut(double hunger, @Nullable Spot sensed) {
		Phase before = feed.phase();
		int actionTicks = mob.action() == null && !mob.hasWaiting() ? 0
				: Math.max(1, Mth.ceil(mob.secondsLeftIfReleased() * SECOND));
		Step step = feed.tick(mob.getX(), mob.getY(), mob.getZ(), Wading.standingAt(mob, mob.position(), site), hunger, actionTicks,
				sensed == null || !usable(sensed) ? List.of() : List.of(sensed));
		reason = step.reason();
		spot = step.target();
		if (step.phase() != before || step.cue() == StrikeFeed.Cue.START) {
			halt();
		}
		// A catch carried out is eaten as it stands: turned to the spot, its head would be back over the water.
		boolean carried = step.phase() == Phase.FINISHING && bank != null;
		if (spot != null && !carried && (step.cue() == StrikeFeed.Cue.START || step.cue() == StrikeFeed.Cue.PLAY)) {
			face(spot.x(), spot.z());
		}
		if (step.phase() == Phase.CARRYING && before != Phase.CARRYING) {
			takeCatch();
		} else if (step.phase() == Phase.IDLE && before != Phase.IDLE) {
			dropCatch();
		}
		switch (step.cue()) {
			case START -> mob.start(step.clip());
			case RELEASE -> mob.release();
			case PLAY -> mob.play(step.clip());
			case HURRY -> mob.cut();
			case NONE -> {}
		}
		if (step.phase() == Phase.GOING) {
			if (before != Phase.GOING) {
				double far = mob.position().distanceTo(new Vec3(spot.x(), spot.y(), spot.z()));
				targetUntil = mob.tickCount + (int) (2 * far / plan.speed() * SECOND) + 5 * SECOND;
				pathless = 0;
			}
			if (!swims) {
				walk(spot);
			}
		}
		if (swims && (active() || before != Phase.IDLE) && mob.isInWater()) {
			swim(step.phase() == Phase.GOING ? spot : null);
		}
		return step.hunger();
	}

	/** The catch in its mouth, to be carried to the nearest dry place it has a way to. */
	private void takeCatch() {
		carries = true;
		mob.carryCatch(CATCH);
		banksUntil = mob.tickCount + SECOND;
		banks = new PlaceSearch(mob.blockPosition(), range, BANK_LAYERS, BANK_LAYERS, List.of(new PlaceSearch.Pass(
				pos -> Wading.stands(mob.level(), pos), pos -> true, pos -> true, BANK_LOOKS)));
	}

	private void setOut(@Nullable BlockPos to) {
		banks = null;
		bank = to;
		// Wading is slow: twice the time it has for a way on the ground.
		double far = bank == null ? 0 : mob.position().distanceTo(Vec3.atBottomCenterOf(bank));
		targetUntil = mob.tickCount + (int) (4 * far / plan.speed() * SECOND) + 10 * SECOND;
		pathless = 0;
	}

	private void dropCatch() {
		banks = null;
		bank = null;
		if (carries) {
			carries = false;
			mob.carryCatch(null);
		}
	}

	/** On to the bank; there, or with no way on to one, it eats where it is. */
	private void carry() {
		if (banks != null) {
			banks.goOn();
			if (!banks.done() && mob.tickCount < banksUntil) {
				return;
			}
			setOut(banks.best());
		}
		if (bank == null || mob.tickCount >= targetUntil || pathless >= NO_PATH
				|| !mob.isInWater() && mob.getNavigation().isDone()
						&& Vec3.atBottomCenterOf(bank).closerThan(mob.position(), ON_BANK)) {
			feed.ashore();
		} else if (mob.thinks() || mob.getNavigation().isDone()) {
			// Always by a path: only that climbs out over the edge.
			Path path = mob.getNavigation().createPath(bank, 0);
			if (path != null && path.canReach()) {
				pathless = 0;
				mob.getNavigation().moveTo(path, mob.speedModifier(plan.speed()));
			} else {
				pathless++;
			}
		}
	}

	/**
	 * A spot it may still use: its water still there, and once within reach nothing solid between it and the spot.
	 */
	private boolean usable(Spot at) {
		BlockPos pos = BlockPos.containing(at.x(), at.y(), at.z());
		if (!fishable(pos)) {
			return false;
		}
		Vec3 to = new Vec3(at.x(), at.y(), at.z());
		return mob.position().distanceTo(to) > plan.strikeWithin() || sees(pos);
	}

	/** The nearest spot it can see from where it is in reach of it, or has a way to. Those it cannot use are left. */
	private @Nullable Spot nearest() {
		BlockPos feet = mob.blockPosition();
		int r = Mth.ceil(range);
		List<BlockPos> found = new ArrayList<>();
		for (BlockPos pos : BlockPos.betweenClosed(feet.offset(-r, -2, -r), feet.offset(r, 1, r))) {
			double dx = pos.getX() - feet.getX(), dz = pos.getZ() - feet.getZ();
			if (dx * dx + dz * dz <= range * range && fishable(pos) && (plan.waitZone() == null || room(pos))
					&& plan.source().where().contains(Wading.catchAt(mob, Vec3.atBottomCenterOf(pos), site))) {
				found.add(pos.immutable());
			}
		}
		found.sort(Comparator.comparingDouble(p -> mob.position().distanceToSqr(Vec3.atBottomCenterOf(p))));
		int tries = 0;
		for (BlockPos pos : found) {
			if (left.stream().anyMatch(l -> l.at().closerThan(pos, plan.strikeWithin() + 2))) {
				continue;
			}
			Vec3 at = Vec3.atBottomCenterOf(pos);
			boolean near = mob.position().distanceTo(at) <= plan.strikeWithin();
			if (near ? sees(pos) : plan.speed() > 0 && (swims || path(pos) != null)) {
				return new Spot(pos.hashCode(), plan.source().name(), at.x, at.y, at.z, Wading.catchAt(mob, at, site));
			}
			leave(pos);
			if (++tries >= TRIES) {
				break;
			}
		}
		return null;
	}

	private void leave(BlockPos pos) {
		left.add(new Left(pos, mob.tickCount + AVOID));
	}

	/** Whether nothing solid stands between its eyes and the water's surface there, over the bank's edge too. */
	private boolean sees(BlockPos pos) {
		return mob.level().clip(new ClipContext(mob.getEyePosition(), Vec3.upFromBottomCenterOf(pos, 0.9), ClipContext.Block.COLLIDER,
				ClipContext.Fluid.NONE, mob)).getType() == HitResult.Type.MISS;
	}

	private @Nullable Path path(BlockPos pos) {
		BlockPos bank = Wading.bank(mob, pos);
		Path path = bank == null ? mob.getNavigation().createPath(pos, 1) : mob.getNavigation().createPath(bank, 0);
		return path != null && path.canReach() ? path : null;
	}

	/** On foot: a path once a think, or straight on once it is near and sees the water. */
	private void walk(Spot to) {
		if (!mob.thinks() && (mob.isMoving() || !mob.getNavigation().isDone())) {
			return;
		}
		BlockPos pos = BlockPos.containing(to.x(), to.y(), to.z());
		if (Math.hypot(to.x() - mob.getX(), to.z() - mob.getZ()) <= STEP_TO
				&& Math.abs(to.y() - mob.getY()) <= mob.maxUpStep() + 0.5 && sees(pos)) {
			pathless = 0;
			mob.move(new Vec3(to.x(), to.y(), to.z()), plan.speed());
			return;
		}
		mob.stopMove();
		Path path = path(pos);
		if (path != null) {
			pathless = 0;
			mob.getNavigation().moveTo(path, mob.speedModifier(plan.speed()));
		} else {
			pathless++;
		}
	}

	/** In water, each tick: afloat at the surface, and on towards {@code to} at its speed. */
	private void swim(@Nullable Spot to) {
		Level level = mob.level();
		BlockPos.MutableBlockPos top = mob.blockPosition().mutable();
		for (int i = 0; i < SEARCH && water(level, top.above()); i++) {
			top.move(0, 1, 0);
		}
		Vec3 velocity = Vec3.ZERO;
		if (to != null) {
			Vec3 flat = new Vec3(to.x() - mob.getX(), 0, to.z() - mob.getZ());
			double length = flat.length();
			if (length > 0.1) {
				velocity = flat.scale(Math.min(length, plan.speed() / SECOND) / length);
				face(to.x(), to.z());
			}
		}
		double floatY = top.getY() + 1 - SwimDriver.draught(mob);
		mob.setDeltaMovement(velocity.x, Mth.clamp((floatY - mob.getY()) * 0.2, -0.1, 0.1), velocity.z);
	}

	/**
	 * Water all round, as wide as it is: on the bank's edge a wide animal stays standing on the bank and never gets in.
	 * shortcut: water narrower than the animal is not fished by one that waits standing in it.
	 */
	private boolean room(BlockPos pos) {
		int half = Mth.ceil(mob.getBbWidth() / 2);
		return BlockPos.betweenClosedStream(pos.offset(-half, 0, -half), pos.offset(half, 0, half))
				.allMatch(p -> water(mob.level(), p));
	}

	/** The top block of a water column with something to catch. */
	private boolean fishable(BlockPos pos) {
		return water(mob.level(), pos) && !water(mob.level(), pos.above())
				&& site.food(mob.level(), pos).contains(plan.source().name());
	}

	private static boolean water(Level level, BlockPos pos) {
		return level.getFluidState(pos).is(FluidTags.WATER);
	}

	private boolean ours(String clip) {
		return clip.equals(plan.waitClip()) || clip.equals(plan.strikeClip()) || clip.equals(plan.finishClip());
	}

	private void halt() {
		mob.getNavigation().stop();
		mob.stopMove();
		if (swims && mob.isInWater()) {
			mob.setDeltaMovement(0, mob.getDeltaMovement().y, 0);
		}
	}

	private void face(double x, double z) {
		if (Math.hypot(x - mob.getX(), z - mob.getZ()) < 0.1) {
			return;
		}
		float yaw = (float) (Mth.atan2(z - mob.getZ(), x - mob.getX()) * Mth.RAD_TO_DEG) - 90.0F;
		mob.setYRot(yaw);
		mob.setYBodyRot(yaw);
		mob.setYHeadRot(yaw);
	}
}
