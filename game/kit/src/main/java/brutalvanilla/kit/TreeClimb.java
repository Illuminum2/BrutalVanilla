package brutalvanilla.kit;

import brutalvanilla.anim.Clip;
import brutalvanilla.kit.GroundProgress.Outcome;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * Server-side, moves one animal in a tree: up a trunk and about its crown, from block to block, straight and without
 * gravity. A trunk is a column of logs with a free column beside it, a crown the leaves and log tops it can stand on.
 * It passes through leaves, as the crown closes round the trunk, and bends over the edge onto the top of what it climbed
 * and over the edge down from it.
 * An animal no longer than a block also goes along the underside of branches, back down, and round their inner and outer
 * corners ({@link #holds}). Whoever decides where it goes ({@link ClimbDriver}, {@link GroundClimb}) calls {@link #tick}
 * every tick.
 *
 * <p>It has gravity on a level step from one floor to the next, where it moves in a gait of the ground. Onto a floor one
 * block higher or lower next to it it hops, and only climbs the rest of its way. It has it for good as soon as something
 * carries it at the end, or when no log or leaf is left round it or in reach of its claws: then it falls. The way is
 * not saved, only that it has no gravity and its {@link Surface}: its owner calls {@link #resume} or gives it its gravity back.
 */
final class TreeClimb {
	/** Roots that stand free of the ground and carry a trunk: a climber gets over them to that. */
	private static final TagKey<Block> ROOTS = TagKey.create(Registries.BLOCK,
			Identifier.fromNamespaceAndPath("brutalvanilla-kit", "climbed_roots"));
	/** Blocks up or down that it looks for the foot of a trunk in, as the ground routine for food. */
	private static final int LAYERS = 2;
	/** Highest climb in blocks. This and the most blocks of a crown, and in and round one, looked at for a way only bound the cost of looking. */
	static final int HIGHEST = 64;
	private static final int CROWN = 256, AROUND = 2048;
	/** The most places of a tree looked at for one to hang at, and how many of the nearest it may choose from. The first bounds the cost, the second is provisional. */
	private static final int HOLDS = 2048, BRANCHES = 8;
	/** The most places round a trunk looked at for a hidden one: all of one three logs thick. */
	private static final int RING = 16;
	/** Blocks its searches read in one tick before they stop where they are: it bounds their cost. */
	private static final int READS = 1800;
	/** Ticks after which a search along the tree that had to stop is not carried on any more. */
	private static final int LAPSES = 20;
	/** Blocks wide up to which a trunk of one log hides an animal: half of it. */
	private static final double SLIM = 0.5;
	/** Ticks a client sees it move later than its surface change, so that it is round a corner as its drawn turn ends. */
	private static final int LAG = 3;
	/** Blocks up or down between two neighbouring places of a crown it still climbs. Provisional: no plan gives one. */
	private static final int STEP = 2;
	/** Blocks high up to which what lies on a floor is no obstacle: a carpet of moss. */
	private static final double CARPET = 1 / 16.0;
	/** Ticks of a hop and how high in blocks it arches, about a jump up one block. Provisional, by eye. */
	private static final int HOP_TICKS = 10;
	private static final double HOP_ARCH = 0.4;

	/** The farthest its feet get over the edge of a top as it bends over it, in blocks: a longer body would be past the block. */
	private static final double ON_TOP = 0.99;

	/**
	 * Degrees a tick it turns along a branch, how near to that it counts as turned, and how far past square to it what it
	 * faces goes before it turns about. Estimates.
	 */
	private static final float TURN = 15, FACING = 20, PAST = 20;

	/** What it can hold on to: anything beside or over it. */
	private static final Direction[] SIDES = {Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST, Direction.UP};

	/** Where and which way it stands on wood narrower than it is long: on the middle of this block, both ends over the wood. */
	private record Footing(BlockPos feet, Direction ahead) {
	}

	/** A hop from one floor to the next. */
	private record Hop(Vec3 from, BlockPos to, int age) {
	}

	/**
	 * A stop on a way.
	 *
	 * @param feet the block its feet are in
	 * @param side the side of that block it holds on to; null on a floor, and for a way up or down through a crown or
	 *             beside a trunk, which finds its bark as it goes
	 */
	record Place(BlockPos feet, @Nullable Direction side) {
		static Place at(BlockPos feet) {
			return new Place(feet, null);
		}
	}

	/**
	 * From one side of a tree round to the next: from {@code start} by {@code over} to {@code end}, on the {@code next}
	 * side, in {@code ticks}, the last {@code rest} of them at the end. Below age 0 it waits at the start, on the side before.
	 */
	private record Corner(Surface before, Vec3 start, Vec3 over, Vec3 end, Surface next, int age, int ticks, int rest) {
		boolean upright() {
			return before.towards().getAxis().isHorizontal() && next.towards().getAxis().isHorizontal();
		}

		Vec3 at() {
			double done = Mth.clamp(2.0 * age / (ticks - rest), 0, 2);
			return done < 1 ? start.lerp(over, done) : over.lerp(end, done - 1);
		}

		Corner later() {
			return new Corner(before, start, over, end, next, age + 1, ticks, rest);
		}
	}

	/** How a search got to a place: from where, and over which stops, the place itself last. */
	private record Step(Place from, List<Place> stops) {
	}

	/** The way it found from this foot over the roots and up their trunk, null with none, and when. */
	private record OverRoots(BlockPos foot, int at, @Nullable List<Place> way) {
	}

	/** A search along the tree for {@code what} from one place, which goes on where it stopped. */
	private static final class Search {
		private final Object what;
		private final Place start;
		private final Map<Place, Step> cameFrom = new HashMap<>();
		private final Deque<Place> open = new ArrayDeque<>();
		/** When it last had to stop. */
		private int last;

		private Search(Object what, Place start, int now) {
			this.what = what;
			this.start = start;
			last = now;
			cameFrom.put(start, new Step(start, List.of()));
			open.add(start);
		}

		private boolean done() {
			return open.isEmpty() || cameFrom.size() >= HOLDS;
		}
	}

	private final AnimatedMob mob;
	private float speed;
	/** How many blocks over the foot of a trunk a grown one gets, as in {@link GroundClimb.Plan}. */
	private final int height;
	/** The places it still goes to, in order. */
	private final Deque<Place> way = new ArrayDeque<>();
	/** Without gravity, on its way or holding on to the trunk. */
	private boolean holding;
	/** The blocks it has read in the tick {@code seenAt}. */
	private final Long2ObjectOpenHashMap<BlockState> seen = new Long2ObjectOpenHashMap<>();
	private int seenAt = -1;
	/** The search along the tree that found nothing yet, or nothing at all; null with none. */
	private @Nullable Search search;
	/** The tick its last look had to stop in before it knew, -1 if it did not, see {@link #searching}. */
	private int stopped = -1;
	/** What its last search over roots came to, which its walk to that foot asks for again and again; null with none. */
	private @Nullable OverRoots overRoots;
	/** On its way along a floor or hopping to the next, on its own feet. */
	private boolean level;
	private @Nullable Hop hop;
	private final @Nullable GroundActions actions;
	/** Hold the original launch block through the turn, even if the body falls below its level. */
	private @Nullable BlockPos departure;
	/** A placed step can end on the launch log one physics tick before onGround catches up. */
	private int steppedAt = -1;
	private @Nullable BranchLeap crossing;
	private int turnTick = -1;
	private float turnFrom;
	/** The corner before the next place, from when it heads for it. */
	private @Nullable Corner corner;
	/** Up on its feet it has not looked yet how to stand there: once as it arrives or is loaded. */
	private boolean arrived = true;
	/** Null where it stands as it likes. */
	private @Nullable Footing footing;
	/** On its way to that. */
	private boolean settling;

	/** @param speed blocks per second, its {@code profile.moves.climb} gait's */
	TreeClimb(AnimatedMob mob, float speed) {
		this(mob, speed, HIGHEST);
	}

	TreeClimb(AnimatedMob mob, float speed, int height) {
		mob.treeClimb = this;
		this.mob = mob;
		this.speed = speed;
		this.height = height;
		actions = mob.groundActions;
	}

	/** Whether it is too heavy for a crown: it only climbs onto wood no more than its {@link #height} up, and stays there. */
	boolean low() {
		return height < HIGHEST && !mob.isYoung();
	}

	/** From now on at this speed. */
	void pace(float speed) {
		this.speed = speed;
	}

	@Nullable BlockPos landing() {
		return crossing != null ? crossing.landing() : gap() ? way.peek().feet : null;
	}

	boolean airborne() {
		return hop != null || crossing != null;
	}

	/** On its way up, down or across. */
	boolean moving() {
		return airborne() || !way.isEmpty() || settling;
	}

	/** The gait it moves in: this one up, down and past what does not carry it, and one of the ground along a floor. */
	String gait(String climbing) {
		return level ? mob.rig().gaitFor(speed).name() : climbing;
	}

	/** In the {@code tree} zone: holding on to a trunk, or on leaves or a log. */
	boolean inTree() {
		return holding || inTree(feet());
	}

	/**
	 * Its feet. Where its middle is over air at the rim of a crown but its body still rests on the tree, those on what
	 * carries it, or a nudge over the edge would count as down on the ground.
	 */
	BlockPos feet() {
		BlockPos feet = mob.blockPosition();
		if (holding || !mob.onGround() || inTree(feet) || floor(feet)) {
			return feet;
		}
		return mob.mainSupportingBlockPos.filter(this::carries).map(BlockPos::above).orElse(feet);
	}

	/** Whether these feet are on leaves or a log, or among leaves. */
	boolean inTree(BlockPos feet) {
		return carries(feet.below()) || leaves(feet);
	}

	/** The first tick after a reload: one saved without gravity holds on where it is, and falls if no tree is left there. */
	void resume() {
		holding |= mob.isNoGravity();
		if (actions != null && holding && (here().side == null || !holds(here())) && !underBranch(mob.blockPosition())) {
			stop();
			return;
		}
		if (holding && mob.surface() == null && underBranch(mob.blockPosition())) {
			mob.setSurface(new Surface(Direction.UP, mob.getDirection()), speed);
		}
	}

	/**
	 * Whether any animal is up a tree, out of reach from the ground: without gravity at a trunk or branch, or on leaves or
	 * logs at least two high. One on a fallen log is not, nor one on roots, which any animal gets onto.
	 */
	static boolean up(LivingEntity animal) {
		Level level = animal.level();
		BlockPos feet = animal.blockPosition();
		if (animal.isNoGravity() && !animal.onGround()) {
			return BlockPos.betweenClosedStream(feet.offset(-1, -1, -1), feet.offset(1, 1, 1))
					.anyMatch(pos -> crown(level.getBlockState(pos)));
		}
		BlockPos under = feet.below(), lower = under.below();
		BlockState beneath = level.getBlockState(lower);
		return (crown(level.getBlockState(under)) || level.getBlockState(feet).is(BlockTags.LEAVES))
				&& (crown(beneath) || beneath.getCollisionShape(level, lower).isEmpty());
	}

	/** Holding on where nothing carries it. */
	boolean holding() {
		return holding;
	}

	void go(List<Place> to) {
		if (crossing != null) {
			return;
		}
		way.clear();
		departure = null;
		corner = null;
		way.addAll(overEdges(to));
		if (hop == null && way.isEmpty()) {
			return;
		}
		leaveFooting();
		mob.getNavigation().stop();
		mob.stopMove();
		holding = true;
		// Known before the first tick, or it would show the climb for one.
		hop = hop == null ? nextHop() : hop;
		level = hop != null || along(way.peek());
		if (gap()) {
			departure = mob.blockPosition();
		}
		mob.setNoGravity(!level);
	}

	/** Whether it goes to that place over a floor, as far as the rim of its own where there is none. */
	private boolean along(Place to) {
		BlockPos at = mob.blockPosition();
		return to.side == null && to.feet.getY() == at.getY() && floor(at);
	}

	/** Lets go: in the air it falls. */
	void stop() {
		departure = null;
		crossing = null;
		way.clear();
		hop = null;
		corner = null;
		level = false;
		leaveFooting();
		if (holding) {
			holding = false;
			mob.setNoGravity(false);
			mob.setSurface(null, speed);
		}
	}

	/** Every tick: on along its way. False when it has just lost its hold and falls. */
	boolean tick() {
		boolean held = tick(true);
		if (!holding && (actions == null || !actions.falling())) {
			stand();
		}
		return held;
	}

	/** {@code goes}: false to stay where it is for this tick, holding on. */
	boolean tick(boolean goes) {
		if (!holding) {
			return true;
		}
		if (crossing != null) {
			Outcome result = crossing.tick();
			if (result == null) {
				return true;
			}
			crossing = null;
			actions.finish(result);
			if (result != Outcome.ARRIVED) {
				actions.letGo();
				stop();
				return false;
			}
			mob.setDeltaMovement(Vec3.ZERO);
			if (way.isEmpty()) {
				stop();
				arrived = true;
			}
			return true;
		}
		if (gap()) {
			boolean displaced = departure != null && !departure.equals(mob.blockPosition());
			if (!displaced && mob.tickCount == steppedAt + 1 && !mob.onGround() && !mob.isInWater()
					&& DefenceWay.supported((ServerLevel) level(), mob)) {
				// Let gravity confirm the contact. Launch still needs the ordinary live support checks.
				return true;
			}
			if (displaced || !actions.planted()) {
				actions.finish(Outcome.LOST_SUPPORT);
				actions.letGo();
				stop();
				return false;
			}
			return !goes || takeOff(way.peek().feet);
		}
		BlockPos next = hop != null ? hop.to : way.isEmpty() ? mob.blockPosition() : way.peek().feet;
		if (!mob.isAlive() || !touchesTree(next) || !fits(next)) {
			stop();
			return false;
		}
		if (!way.isEmpty() && way.peek().side != null && !holds(way.peek())) {
			// What it was about to hold on to is gone: whoever decides finds another way.
			way.clear();
			corner = null;
		}
		if (!moving() && hangs() && !carries(mob.blockPosition().above()) && steps(here()).isEmpty()) {
			stop();
			return false;
		}
		mob.setDeltaMovement(Vec3.ZERO);
		mob.resetFallDistance();
		double left = speed / AnimatedMob.TICKS_PER_SECOND;
		level &= moving();
		if (hop == null && goes) {
			hop = nextHop();
		}
		if (hop != null) {
			hop(hop);
			left = 0;
		}
		while (goes && moving() && left > 0) {
			Place to = way.peek();
			corner = corner == null ? corner(to) : corner;
			if (corner != null && corner.age > 0) {
				round(corner);
				break;
			}
			Vec3 target = corner == null ? place(to) : corner.start;
			Vec3 step = target.subtract(mob.position());
			double length = step.length();
			level = corner == null && to.side == null && step.y == 0 && floor(mob.blockPosition());
			Surface surface = level ? null : corner != null ? corner.before
					: to.side != null ? along(to.side, step) : surface(to.feet, step);
			if (to.side == null && corner == null) {
				face(to.feet, step);
			} else {
				face(surface);
			}
			mob.setSurface(surface, speed);
			Vec3 at = length <= left ? target : mob.position().add(step.scale(left / length));
			mob.setPos(at.x, at.y, at.z);
			left -= length;
			if (left >= 0 && corner != null) {
				// Moving to the edge and taking the first full step round it must not share a tick.
				if (length == 0 || !corner.upright()) {
					round(corner);
				}
				break;
			}
			if (left >= 0) {
				way.remove();
				if (gap()) {
					departure = mob.blockPosition();
					steppedAt = mob.tickCount;
					level = true;
					break;
				}
				hop = nextHop();
				if (hop != null) {
					break;
				}
			}
		}
		mob.setNoGravity(!level);
		if (!moving() && !hangs()) {
			if (floor(mob.blockPosition())) {
				stop();
				arrived = true;
			} else {
				mob.setSurface(held(mob.blockPosition()), speed);
			}
		}
		return true;
	}

	// --- On a narrow branch ----------------------------------------------------------------------------------

	/** Each tick on its own feet: to its footing, and turned along it whenever no lying action holds its body. */
	private void stand() {
		Clip action = mob.action();
		if (action != null && action.with().isEmpty()) {
			return;
		}
		if (arrived || footing != null && !settling && mob.onGround() && !mob.blockPosition().equals(footing.feet)) {
			arrived = false;
			footing = footing(feet());
			settling = footing != null;
			mob.setAlong(footing != null);
		}
		if (footing == null) {
			return;
		}
		float yaw = Mth.approachDegrees(mob.getYRot(), footing.ahead.toYRot(), TURN);
		mob.setYRot(yaw);
		mob.setYBodyRot(yaw);
		if (settling) {
			Vec3 middle = Vec3.atBottomCenterOf(footing.feet).with(Direction.Axis.Y, mob.getY());
			Vec3 step = middle.subtract(mob.position());
			double left = speed / AnimatedMob.TICKS_PER_SECOND, length = step.length();
			Vec3 at = length <= left ? middle : mob.position().add(step.scale(left / length));
			mob.setPos(at.x, at.y, at.z);
			settling = length > left || !facing();
			level = settling;
		}
	}

	private void leaveFooting() {
		footing = null;
		settling = false;
		mob.setAlong(false);
	}

	/** Whether it keeps its body along the wood it stands on. */
	boolean footed() {
		return footing != null;
	}

	/** To face what is this many degrees off, it only turns about on its footing, once that is well behind it; true as it stands so. */
	boolean faces(float off) {
		float yaw = mob.getYRot() + off;
		if (Math.abs(Mth.wrapDegrees(yaw - footing.ahead.toYRot())) > 90 + PAST) {
			footing = new Footing(footing.feet, footing.ahead.getOpposite());
		}
		return facing();
	}

	private boolean facing() {
		return Math.abs(Mth.wrapDegrees(footing.ahead.toYRot() - mob.getYRot())) <= FACING;
	}

	/**
	 * How it stands on wood narrower than it is long: here or one block on, along the only line with something under both
	 * its ends. Null for a body one block carries, where it may stand either way, and where no such line is.
	 */
	private @Nullable Footing footing(BlockPos feet) {
		int ends = Mth.ceil(mob.bodyLength() / 2 - LyingPlace.ENDS - 0.5);
		if (ends <= 0 || !carriesAt(feet) || lies(feet, Direction.EAST, ends) && lies(feet, Direction.SOUTH, ends)) {
			return null;
		}
		return Stream.concat(Stream.of(feet), Direction.Plane.HORIZONTAL.stream().map(feet::relative))
				.filter(this::carriesAt)
				.filter(at -> lies(at, Direction.EAST, ends) != lies(at, Direction.SOUTH, ends)).findFirst()
				.map(at -> {
					Direction line = lies(at, Direction.EAST, ends) ? Direction.EAST : Direction.SOUTH;
					boolean about = Math.abs(Mth.wrapDegrees(line.toYRot() - mob.getYRot())) > 90;
					return new Footing(at, about ? line.getOpposite() : line);
				}).orElse(null);
	}

	/** Whether something carries it on each of so many blocks before and behind these feet. */
	private boolean lies(BlockPos feet, Direction line, int ends) {
		return IntStream.rangeClosed(1, ends).allMatch(i -> stands(feet.relative(line, i)) && stands(feet.relative(line, -i)));
	}

	private boolean carriesAt(BlockPos feet) {
		return inTree(feet) && stands(feet);
	}

	private boolean stands(BlockPos feet) {
		return floor(feet) && fits(feet);
	}

	/** On the underside of a branch, back down. */
	private boolean hangs() {
		Surface surface = mob.surface();
		return surface != null && surface.towards() == Direction.UP;
	}

	/**
	 * The corner between the side it is on and the next place's, null with none: an inner one within its block, from a
	 * trunk to the branch over it and back, and an outer one round the end of a branch or an edge of a top. It starts where the front of its
	 * body is at the edge and ends where its rear is past it, as {@link BodyTurn} draws it.
	 */
	private @Nullable Corner corner(Place to) {
		if (to.side == null) {
			Corner top = overTop(to.feet);
			return top == null ? overRim(to.feet) : top;
		}
		Surface now = mob.surface();
		if (now != null && to.feet.equals(mob.blockPosition().relative(now.towards()).relative(to.side.getOpposite()))
				&& now.towards().getAxis().isHorizontal() && to.side.getAxis() != now.towards().getAxis()) {
			return roundTrunk(now.towards(), to);
		}
		if (now == null || (now.towards() == Direction.UP) == (to.side == Direction.UP)
				|| now.towards().getAxis().isVertical() && to.side.getAxis().isVertical()) {
			return null;
		}
		boolean fromUnder = now.towards() == Direction.UP;
		Direction wall = fromUnder ? to.side : now.towards();
		boolean inner = to.feet.equals(mob.blockPosition());
		double length = mob.bodyLength(), width = mob.getBbWidth();
		Vec3 out = wall.getOpposite().getUnitVec3();
		// The branch's edge at the bottom of the block under it.
		Vec3 edge = Vec3.atBottomCenterOf(inner || !fromUnder ? to.feet : mob.blockPosition()).add(out.scale(inner ? -0.5 : 0.5));
		Vec3 under = edge.add(out.scale(inner ? length / 2 : -length / 2));
		Vec3 beside = edge.add(out.scale(width / 2)).add(0, inner ? 1 - length : 1, 0);
		Vec3 over = inner ? under.lerp(beside, 0.5) : beside.add(0, -1, 0);
		Direction heading = fromUnder ? inner ? Direction.DOWN : Direction.UP : inner ? wall.getOpposite() : wall;
		Surface next = new Surface(to.side, heading);
		Surface before = new Surface(now.towards(), inner ? to.side : next.out());
		return new Corner(before, fromUnder ? under : beside, over, fromUnder ? beside : under, next, 0,
				Math.max(1, BodyTurn.ticks(mob, before, next, speed) - LAG), 0);
	}

	/** The upright edge of a trunk, from the bark towards {@code wall} level round to the next side. */
	private Corner roundTrunk(Direction wall, Place to) {
		Vec3 log = Vec3.atBottomCenterOf(to.feet.relative(to.side)).with(Direction.Axis.Y, mob.getY());
		Vec3 turn = to.side.getOpposite().getUnitVec3();
		Vec3 in = wall.getUnitVec3();
		double off = 0.5 + mob.getBbWidth() / 2, back = 0.5 - mob.bodyLength() / 2;
		Surface before = new Surface(wall, to.side.getOpposite()), next = new Surface(to.side, wall);
		// Each leg takes whole ticks so the box visits the outside corner instead of cutting through it.
		int leg = (int) Math.ceil((off - back) * AnimatedMob.TICKS_PER_SECOND / speed);
		int ticks = Math.max(2 * leg, BodyTurn.ticks(mob, before, next, speed) - LAG);
		return new Corner(before, log.add(in.scale(-off)).add(turn.scale(back)), log.add(in.scale(-off)).add(turn.scale(off)),
				log.add(turn.scale(off)).add(in.scale(-back)), next, 0, ticks, 0);
	}

	/** The corner from the side of what it climbs onto its top, null with no such step: a way crosses an edge nowhere else. */
	private @Nullable Corner overTop(BlockPos top) {
		BlockPos at = mob.blockPosition();
		Direction wall = Direction.Plane.HORIZONTAL.stream().filter(side -> at.relative(side).equals(top.atY(at.getY())))
				.findFirst().orElse(null);
		if (wall == null || top.getY() <= at.getY()) {
			return null;
		}
		double length = mob.bodyLength();
		Vec3 on = wall.getUnitVec3();
		Vec3 edge = Vec3.atBottomCenterOf(top).add(on.scale(-0.5));
		Vec3 over = edge.add(on.scale(-Math.min(0.5, mob.getBbWidth() / 2)));
		Surface before = new Surface(wall, Direction.UP), next = new Surface(Direction.DOWN, wall);
		// A wall lower than its body is long it does not go down first.
		Vec3 start = over.with(Direction.Axis.Y, Math.max(over.y - length, mob.getY()));
		// It rests there until its drawn turn has ended: on its feet it has no surface, and the turn would break off.
		return new Corner(before, start, over, edge.add(on.scale(Math.min(length / 2, ON_TOP))), next, 0,
				BodyTurn.ticks(mob, before, next, speed), LAG);
	}

	/**
	 * The corner from the top of the tree down its side by the {@code rim} beside it, null where it does not go down there.
	 * The rim may be on leaves too, as it goes down through those.
	 */
	private @Nullable Corner overRim(BlockPos rim) {
		BlockPos at = mob.blockPosition();
		Direction out = Direction.Plane.HORIZONTAL.stream().filter(side -> at.relative(side).equals(rim)).findFirst().orElse(null);
		if (out == null || !floor(at) || !carries(at.below())) {
			return null;
		}
		int lowest = rim.getY();
		for (Place stop : way) {
			lowest = stop.feet.equals(rim.atY(lowest - 1)) ? lowest - 1 : lowest;
		}
		if (lowest == rim.getY()) {
			return null;
		}
		double length = mob.bodyLength();
		Vec3 ahead = out.getUnitVec3();
		Vec3 edge = Vec3.atBottomCenterOf(at).add(ahead.scale(0.5));
		// It does not back away from an edge its front is past already.
		double behind = Math.min(length / 2, edge.subtract(mob.position()).dot(ahead));
		Vec3 over = edge.add(ahead.scale(Math.min(0.5, mob.getBbWidth() / 2)));
		Surface before = new Surface(Direction.DOWN, out), next = new Surface(out.getOpposite(), Direction.DOWN);
		// It turns to the edge first.
		return new Corner(before, edge.subtract(ahead.scale(behind)), over,
				over.with(Direction.Axis.Y, Math.max(over.y - length, lowest)), next, -LAG,
				Math.max(1, BodyTurn.ticks(mob, before, next, speed) - LAG), 0);
	}

	/** One tick on round it. */
	private void round(Corner now) {
		Surface surface = now.age < 0 ? now.before : now.next;
		mob.setSurface(surface, speed);
		face(surface);
		Corner later = now.later();
		Vec3 at = later.at();
		mob.setPos(at.x, at.y, at.z);
		corner = later.age < later.ticks ? later : null;
		if (corner == null && way.peek().side == null) {
			BlockPos done = way.remove().feet;
			// Down over a rim it has passed the stops beside its body too.
			while (!way.isEmpty() && way.peek().side == null && way.peek().feet.getY() >= mob.getY()
					&& way.peek().feet.equals(done.atY(way.peek().feet.getY()))) {
				way.remove();
			}
		}
	}

	/** Only overCrown adds a level step longer than one block. Never run or set a position across it. */
	private boolean gap() {
		if (actions == null || actions.options.leap() == null || hop != null || way.isEmpty() || way.peek().side != null) {
			return false;
		}
		BlockPos offset = way.peek().feet.subtract(mob.blockPosition());
		return departure != null || offset.getY() == 0 && Math.max(Math.abs(offset.getX()), Math.abs(offset.getZ())) > 1;
	}

	private boolean takeOff(BlockPos landing) {
		Vec3 direction = Vec3.atBottomCenterOf(landing).subtract(mob.position());
		float target = (float) (Mth.atan2(direction.z, direction.x) * Mth.RAD_TO_DEG) - 90;
		float yaw = Mth.approachDegrees(mob.yBodyRot, target, TURN);
		mob.setYRot(yaw);
		mob.setYBodyRot(yaw);
		mob.setYHeadRot(yaw);
		mob.setSurface(null, speed);
		mob.setNoGravity(false);
		level = true;
		if (Math.abs(Mth.wrapDegrees(yaw - target)) > 1) {
			return true;
		}
		var leap = new BranchLeap(mob, actions, actions.options.leap(), landing);
		if (!leap.launch()) {
			actions.finish(Outcome.BLOCKED);
			actions.letGo();
			stop();
			return false;
		}
		way.remove();
		departure = null;
		crossing = leap;
		return true;
	}

	/** Whether it is faster on the ground than on a trunk: one that is not only crawls there, and climbs even one block. */
	private boolean hops() {
		return mob.rig().gaitSpeed(mob.rig().gaitFor(Float.MAX_VALUE)) > speed;
	}

	/** The hop its way goes on with, taken off the way; null where it goes on otherwise. */
	private @Nullable Hop nextHop() {
		if (way.isEmpty() || gap() || !hops() || !floor(mob.blockPosition())) {
			return null;
		}
		// Straight over the edge, or by the block above it or out beside it.
		Place first = way.remove();
		if (hopsTo(first)) {
			return new Hop(mob.position(), first.feet, 0);
		}
		if (!way.isEmpty() && hopsTo(way.peek())) {
			return new Hop(mob.position(), way.remove().feet, 0);
		}
		way.addFirst(first);
		return null;
	}

	/** Whether that is the floor one block higher or lower beside its own. */
	private boolean hopsTo(Place to) {
		BlockPos step = to.feet.subtract(mob.blockPosition());
		return Math.abs(step.getY()) == 1 && Math.abs(step.getX()) + Math.abs(step.getZ()) == 1 && to.side == null
				&& floor(to.feet);
	}

	/** One tick on through the air, and down on the other floor at the end. */
	private void hop(Hop now) {
		Vec3 to = place(Place.at(now.to));
		double done = (now.age + 1.0) / HOP_TICKS;
		Vec3 at = now.from.lerp(to, done).add(0, 4 * HOP_ARCH * done * (1 - done), 0);
		face(to.subtract(now.from));
		mob.setSurface(null, speed);
		mob.setPos(at.x, at.y, at.z);
		level = true;
		hop = now.age + 1 < HOP_TICKS ? new Hop(now.from, now.to, now.age + 1) : null;
		if (hop == null && gap()) {
			departure = mob.blockPosition();
			steppedAt = mob.tickCount;
		}
	}

	/**
	 * The foot of the nearest trunk within these blocks across, null with none. Away from a {@code threat}, only one the
	 * animal is nearer to than the threat is.
	 */
	@Nullable BlockPos foot(double within, @Nullable Vec3 threat) {
		return foot(mob.blockPosition(), within, threat);
	}

	/** The same, nearest to {@code feet} and within these blocks of it. */
	@Nullable BlockPos foot(BlockPos feet, double within, @Nullable Vec3 threat) {
		int reach = (int) Math.ceil(within) + 1;
		BlockPos best = null;
		double bestDistance = within * within;
		for (BlockPos log : BlockPos.withinBoxByManhattanDistance(feet, reach, LAYERS, reach)) {
			if (spent()) {
				break;
			}
			// The game keeps this height, so open ground and leaves cost no read of a block.
			if (actions != null && !actions.available(log)
					|| level().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, log.getX(), log.getZ()) < log.getY() + 2) {
				continue;
			}
			if (!roots(log) && (!log(log) || !log(log.above()))) {
				continue;
			}
			for (Direction side : Direction.Plane.HORIZONTAL) {
				BlockPos foot = log.relative(side);
				double distance = foot.distSqr(feet);
				if (distance <= bestDistance && floor(foot) && !inTree(foot) && up(foot) != null && (threat == null
						|| foot.distToCenterSqr(threat) > foot.distToCenterSqr(mob.position()))) {
					best = foot;
					bestDistance = distance;
				}
			}
		}
		return best;
	}

	/** The way to the ground down the nearest trunk of its crown within these blocks, null with none. */
	@Nullable List<Place> down(double range) {
		var last = crown(feet(), range, place -> true, place -> below(place) != null).lastEntry();
		List<Place> below = below(last.getKey());
		if (below == null) {
			return null;
		}
		List<Place> way = new ArrayList<>(last.getValue());
		way.addAll(below);
		return way;
	}

	/** The way from a place of the crown to the ground, down its own column or one beside it and over the roots under that, null with none. */
	private @Nullable List<Place> below(BlockPos place) {
		List<BlockPos> tops = new ArrayList<>(List.of(place));
		Direction.Plane.HORIZONTAL.forEach(side -> tops.add(place.relative(side)));
		for (BlockPos top : tops) {
			List<Place> way = new ArrayList<>();
			BlockPos at = top;
			while (fits(at) && way.size() < HIGHEST) {
				way.add(Place.at(at));
				if (floor(at) && !inTree(at)) {
					return way;
				}
				if (roots(at.below())) {
					List<Place> over = round(at, next -> !inTree(next) && floor(next));
					if (over != null) {
						way.addAll(over);
						return way;
					}
				}
				at = at.below();
				if (!leaves(at) && besideLog(at) == null) {
					break;
				}
			}
		}
		return null;
	}

	/**
	 * The ways to places to hang under a branch, back down along the tree all the way: the nearest within {@code range}
	 * blocks across of {@code home}. Only an empty one when it is at such a place, none with no such place.
	 */
	List<List<Place>> toBranches(BlockPos home, double range) {
		return along(List.of(home, range), at -> at.side == Direction.UP && underBranch(at.feet), BRANCHES,
				at -> Math.hypot(at.feet.getX() - home.getX(), at.feet.getZ() - home.getZ()) <= range);
	}

	/**
	 * The way to a place of the tree that carries it, null with none: along the tree for one that {@link #holds} on to
	 * every side, else the shortest through free blocks and leaves. One too heavy for the crown only goes up its trunk.
	 */
	@Nullable List<Place> toFloor() {
		stopped = -1;
		if (low()) {
			return up(mob.blockPosition());
		}
		if (!mob.position().equals(place(Place.at(feet()))) || !floor(feet())) {
			List<List<Place>> ways = along("floor", at -> at.side == null && inTree(at.feet) && floor(at.feet), 1,
					at -> true);
			if (!ways.isEmpty()) {
				return ways.getFirst();
			}
			// The way through the leaves has a tick to itself.
			if (spent()) {
				stopped = mob.tickCount;
			}
			if (searching()) {
				return null;
			}
		}
		return round(at -> inTree(at) && floor(at));
	}

	/** The shortest such way to the ground, null with none: round the branches where {@link #down} finds none straight down. */
	@Nullable List<Place> toGround() {
		return round(at -> !inTree(at) && floor(at));
	}

	/**
	 * Whether the last {@link #toBranches} or {@link #toFloor} read all it may in a tick and found nothing yet: asked again
	 * at the next think, from the same place, it goes on.
	 */
	boolean searching() {
		return stopped >= 0 && mob.tickCount - stopped <= LAPSES;
	}

	/**
	 * The ways along the tree to the nearest places that are {@code there}, so many at most, over places {@code within}:
	 * those it finds in a tick, or in the next ones if that is none. {@code what} tells its searches apart.
	 */
	private List<List<Place>> along(Object what, Predicate<Place> there, int most, Predicate<Place> within) {
		stopped = -1;
		List<List<Place>> ways = new ArrayList<>();
		if (mob.bodyLength() > 1) {
			return ways;
		}
		Place start = here();
		if (there.test(start)) {
			return List.of(List.of());
		}
		if (search == null || !search.what.equals(what) || !search.start.equals(start)
				|| mob.tickCount - search.last > LAPSES) {
			search = new Search(what, start, mob.tickCount);
		}
		Map<Place, Step> cameFrom = search.cameFrom;
		Deque<Place> open = search.open;
		while (!search.done() && ways.size() < most && !spent()) {
			Place at = open.remove();
			if (there.test(at)) {
				Deque<Place> way = new ArrayDeque<>();
				for (Place stop = at; !stop.equals(start); stop = cameFrom.get(stop).from) {
					cameFrom.get(stop).stops.reversed().forEach(way::push);
				}
				ways.add(List.copyOf(way));
			}
			for (List<Place> stops : steps(at)) {
				Place next = stops.getLast();
				if (!cameFrom.containsKey(next) && within.test(next)) {
					cameFrom.put(next, new Step(at, stops));
					open.add(next);
				}
			}
			search.last = mob.tickCount;
		}
		if (!ways.isEmpty()) {
			search = null;
		} else if (!search.done()) {
			stopped = mob.tickCount;
		}
		return ways;
	}

	/** Where it holds on: the side it is on or, with none yet, one beside or over it, a log before leaves; none on a floor. */
	private Place here() {
		BlockPos feet = feet();
		Surface surface = mob.surface();
		if (surface != null && surface.towards() != Direction.DOWN) {
			return new Place(feet, surface.towards());
		}
		if (floor(feet)) {
			return Place.at(feet);
		}
		return Arrays.stream(SIDES).map(side -> new Place(feet, side)).filter(this::holds)
				.min(Comparator.comparing(at -> !log(at.feet.relative(at.side)))).orElse(Place.at(feet));
	}

	/**
	 * Whether it can hold on there: to a log or leaves beside it, among leaves too, or over it in a free block. An animal
	 * longer than a block has no room to turn at the corners between them.
	 */
	private boolean holds(Place at) {
		return carries(at.feet.relative(at.side)) && fits(at.feet) && (at.side != Direction.UP || !leaves(at.feet));
	}

	/** Whether its body has room here in the open. */
	private boolean free(BlockPos feet) {
		return fits(feet) && !leaves(feet);
	}

	/** Each next place along the tree from one of its places, with the stops on the way there. */
	private List<List<Place>> steps(Place from) {
		List<List<Place>> steps = new ArrayList<>();
		BlockPos feet = from.feet;
		if (from.side != null && !carries(feet.relative(from.side)) || from.side == null && !floor(feet)) {
			reachOver(feet, steps);
		} else if (from.side == null) {
			fromFloor(feet, steps);
		} else if (from.side == Direction.UP) {
			fromUnder(feet, steps);
		} else {
			fromBark(feet, from.side, steps);
		}
		return steps;
	}

	/** What it held on to is gone: whatever it can hold on to or stand on from the next blocks. */
	private void reachOver(BlockPos feet, List<List<Place>> steps) {
		for (Direction to : Direction.values()) {
			BlockPos next = feet.relative(to);
			addFloor(steps, next);
			for (Direction side : SIDES) {
				addHold(steps, new Place(next, side));
			}
		}
	}

	/** Over the crown, down among its leaves along a log, and over its rim down the side of what it stands on. */
	private void fromFloor(BlockPos feet, List<List<Place>> steps) {
		BlockPos below = feet.below();
		for (Direction side : Direction.Plane.HORIZONTAL) {
			steps.addAll(overCrown(feet, side));
			if (logBelow(below, side)) {
				addHold(steps, new Place(below, side));
			}
			BlockPos rim = feet.relative(side);
			if (carries(below) && free(rim) && free(rim.below())) {
				steps.add(List.of(Place.at(rim), new Place(rim.below(), side.getOpposite())));
			}
		}
	}

	/** Whether these leaves lead down to a log on that side: a search of each way through a big crown would never end. */
	private boolean logBelow(BlockPos leaves, Direction side) {
		BlockPos at = leaves;
		while (leaves(at) && !log(at.relative(side))) {
			at = at.below();
		}
		return leaves(at);
	}

	/** On under the branch, round its end up its side, and onto the trunk or branch beside it. */
	private void fromUnder(BlockPos feet, List<List<Place>> steps) {
		for (Direction side : Direction.Plane.HORIZONTAL) {
			BlockPos next = feet.relative(side);
			addHold(steps, new Place(next, Direction.UP));
			addHold(steps, new Place(feet, side));
			if (free(next) && free(next.above())) {
				addHold(steps, new Place(next.above(), side.getOpposite()));
			}
		}
	}

	/** Up and down, over the edge onto its top or else onto a floor over it, onto the underside of a branch over it, and round the lower end of its own. */
	private void fromBark(BlockPos feet, Direction side, List<List<Place>> steps) {
		BlockPos above = feet.above(), below = feet.below(), top = above.relative(side);
		addFloor(steps, feet);
		if (fits(above)) {
			addFloor(steps, top);
		}
		addFloor(steps, above);
		addHold(steps, new Place(above, side));
		addHold(steps, new Place(feet, Direction.UP));
		addHold(steps, new Place(below, side));
		if (free(feet) && free(below)) {
			addHold(steps, new Place(below.relative(side), Direction.UP));
		}
	}

	private void addHold(List<List<Place>> steps, Place to) {
		if (holds(to)) {
			steps.add(List.of(to));
		}
	}

	private void addFloor(List<List<Place>> steps, BlockPos to) {
		if (inTree(to) && floor(to) && fits(to)) {
			steps.add(List.of(Place.at(to)));
		}
	}

	private @Nullable List<Place> round(Predicate<BlockPos> there) {
		return round(feet(), there);
	}

	private @Nullable List<Place> round(BlockPos start, Predicate<BlockPos> there) {
		Map<BlockPos, BlockPos> cameFrom = new HashMap<>();
		cameFrom.put(start, start);
		Deque<BlockPos> open = new ArrayDeque<>(List.of(start));
		while (!open.isEmpty() && cameFrom.size() < AROUND && !spent()) {
			BlockPos at = open.remove();
			if (there.test(at)) {
				Deque<Place> way = new ArrayDeque<>();
				for (BlockPos step = at; !step.equals(start); step = cameFrom.get(step)) {
					way.push(Place.at(step));
				}
				return List.copyOf(way);
			}
			for (Direction side : Direction.values()) {
				BlockPos next = at.relative(side);
				if (!cameFrom.containsKey(next) && fits(next) && touchesTree(next)) {
					cameFrom.put(next, at);
					open.add(next);
				}
			}
		}
		return null;
	}

	/** On the bark of a trunk, with nothing under it, and small enough to go round it and be hidden by it. */
	boolean onBark() {
		Surface surface = mob.surface();
		return holding && mob.bodyLength() <= 1 && mob.getBbWidth() <= SLIM && surface != null
				&& surface.towards().getAxis().isHorizontal()
				&& log(mob.blockPosition().relative(surface.towards()));
	}

	/**
	 * The shortest way level round the trunk to a side that is {@code hidden}, by where its feet are there, and up to
	 * {@code up} blocks on up that side while it is; empty where it is on such a side, null with none and off the bark.
	 */
	@Nullable List<Place> aside(Predicate<Vec3> hidden, int up) {
		if (!onBark() || corner != null) {
			return null;
		}
		Place start = here();
		if (hidden.test(mob.position())) {
			return List.of();
		}
		Map<Place, Place> cameFrom = new HashMap<>();
		cameFrom.put(start, start);
		Deque<Place> open = new ArrayDeque<>(List.of(start));
		while (!open.isEmpty() && cameFrom.size() < RING) {
			Place at = open.remove();
			if (at != start && hidden.test(place(at))) {
				Deque<Place> way = new ArrayDeque<>();
				for (Place stop = at; stop != start; stop = cameFrom.get(stop)) {
					way.push(stop);
				}
				List<Place> stops = new ArrayList<>(way);
				Place next = new Place(at.feet.above(), at.side);
				for (int i = 0; i < up && onLog(next) && hidden.test(place(next)); i++) {
					stops.add(next);
					next = new Place(next.feet.above(), next.side);
				}
				return stops;
			}
			for (Direction turn : new Direction[] {at.side.getClockWise(), at.side.getCounterClockWise()}) {
				BlockPos beside = at.feet.relative(turn);
				Place next = new Place(beside, at.side);
				if (fits(beside) && !log(beside.relative(at.side))) {
					next = new Place(beside.relative(at.side), turn.getOpposite());
				}
				if (fits(beside) && onLog(next) && cameFrom.putIfAbsent(next, at) == null) {
					open.add(next);
				}
			}
		}
		return null;
	}

	private boolean onLog(Place at) {
		return fits(at.feet) && log(at.feet.relative(at.side));
	}

	/** Whether an animal here can grip leaves or a log right above it, off the ground and with no trunk in its way. */
	boolean underBranch(BlockPos feet) {
		return carries(feet.above()) && !leaves(feet) && fits(feet) && besideLog(feet) == null
				&& (inTree(feet) || !floor(feet));
	}

	/**
	 * The way up the trunk beside these feet, null with none: up along the logs and the leaves over them, and over the edge
	 * onto their top. With no room there it goes on through the leaves beside them, and under something solid it ends,
	 * holding on. One too heavy for the crown takes only a way onto wood that is low enough. The others also get up a trunk
	 * that begins above its roots, over those.
	 */
	@Nullable List<Place> up(BlockPos foot) {
		List<Place> up = upTrunk(foot);
		if (up != null || low() || inTree(foot) || !floor(foot)
				|| Direction.Plane.HORIZONTAL.stream().noneMatch(side -> roots(foot.relative(side)))) {
			return up;
		}
		if (overRoots == null || !overRoots.foot.equals(foot) || mob.tickCount - overRoots.at > LAPSES) {
			List<Place> way = round(foot, at -> upTrunk(at) != null);
			if (way != null) {
				way = new ArrayList<>(way);
				way.addAll(upTrunk(way.isEmpty() ? foot : way.getLast().feet));
			}
			overRoots = new OverRoots(foot, mob.tickCount, way);
		}
		return overRoots.way;
	}

	/** The way up the trunk right beside these feet, null with none. */
	private @Nullable List<Place> upTrunk(BlockPos foot) {
		for (Direction towards : Direction.Plane.HORIZONTAL) {
			if (!log(foot.relative(towards)) || !log(foot.above().relative(towards))) {
				// A stump or a fallen log is no trunk.
				continue;
			}
			List<Place> up = up(foot, towards);
			if (!up.isEmpty() && (!low() || lowWood(up.getLast().feet, foot))) {
				return up;
			}
		}
		return null;
	}

	private List<Place> up(BlockPos foot, Direction towards) {
		List<Place> up = new ArrayList<>();
		BlockPos at = foot;
		int most = low() ? height : HIGHEST;
		while (up.size() < most && fits(at.above())) {
			BlockPos above = at.above(), top = above.relative(towards);
			if (!carries(top) && carries(top.below()) && fits(top)) {
				up.add(Place.at(above));
				up.add(Place.at(top));
				return up;
			}
			if (!carries(top) && !leaves(at) && !leaves(above)) {
				break;
			}
			up.add(Place.at(above));
			at = above;
		}
		return up;
	}

	/** Whether this end of a way up from {@code from}, at the foot of the trunk or on it, is wood within its height. */
	private boolean lowWood(BlockPos end, BlockPos from) {
		BlockPos ground = from;
		while (!floor(ground) && end.getY() - ground.getY() <= height) {
			ground = ground.below();
		}
		return log(end.below()) && end.getY() - ground.getY() <= height;
	}

	/**
	 * This way without the stops from which the front of its body is past the edge of the top beside them: from there it
	 * bends over that edge ({@link #overTop}).
	 */
	private List<Place> overEdges(List<Place> way) {
		List<Place> stops = new ArrayList<>(List.of(Place.at(mob.blockPosition())));
		for (Place to : way) {
			BlockPos top = to.feet, beside = stops.getLast().feet;
			if (to.side == null && floor(top) && beside.getY() == top.getY() && beside.distManhattan(top) == 1) {
				int kept = stops.size();
				while (kept > 1 && stops.get(kept - 1).side == null && stops.get(kept - 1).feet.getY() > top.getY() - mob.bodyLength()
						&& stops.get(kept - 2).feet.equals(stops.get(kept - 1).feet.below())) {
					kept--;
				}
				stops.subList(kept, stops.size()).clear();
			}
			stops.add(to);
		}
		return stops.subList(1, stops.size());
	}

	/**
	 * Each place of the crown it can get to within {@code range} blocks across of {@code home}, with the way there; none for
	 * one too heavy for it.
	 */
	Map<BlockPos, List<Place>> crown(BlockPos home, double range) {
		return low() ? Map.of() : others(crown(home, range, place -> true, place -> false));
	}

	/** The same by nothing but the thick wood: a log or leaves right beside one under its feet. */
	Map<BlockPos, List<Place>> thickWood(BlockPos home, double range) {
		return low() ? Map.of() : others(crown(home, range, this::thick, place -> false));
	}

	private Map<BlockPos, List<Place>> others(LinkedHashMap<BlockPos, List<Place>> places) {
		places.remove(feet());
		return Collections.unmodifiableMap(places);
	}

	private boolean thick(BlockPos feet) {
		BlockPos under = feet.below();
		return log(under) || Arrays.stream(Direction.values()).anyMatch(side -> log(under.relative(side)));
	}

	/** Its own place and those that carry it, the nearest first, up to one that is {@code enough}. */
	private LinkedHashMap<BlockPos, List<Place>> crown(BlockPos home, double range, Predicate<BlockPos> carriesIt,
			Predicate<BlockPos> enough) {
		BlockPos start = feet();
		LinkedHashMap<BlockPos, List<Place>> ways = new LinkedHashMap<>();
		ways.put(start, List.of());
		Deque<BlockPos> open = new ArrayDeque<>(ways.keySet());
		if (enough.test(start)) {
			return ways;
		}
		while (!open.isEmpty() && ways.size() < CROWN && !spent()) {
			BlockPos from = open.remove();
			for (Direction side : Direction.Plane.HORIZONTAL) {
				for (List<Place> stops : overCrown(from, side)) {
					BlockPos to = stops.getLast().feet;
					if (ways.containsKey(to) || Math.hypot(to.getX() - home.getX(), to.getZ() - home.getZ()) > range
							|| !carriesIt.test(to)) {
						continue;
					}
					List<Place> way = new ArrayList<>(ways.get(from));
					way.addAll(stops);
					ways.put(to, way);
					if (enough.test(to)) {
						return ways;
					}
					open.add(to);
				}
			}
		}
		return ways;
	}

	/** To the places of the crown on that side of one: up its own column and over the edge, or across and down the other one. */
	private List<List<Place>> overCrown(BlockPos from, Direction side) {
		List<List<Place>> steps = new ArrayList<>();
		for (int dy = -STEP; dy <= STEP; dy++) {
			BlockPos to = from.relative(side).above(dy);
			if (leaves(to) || !carries(to.below())) {
				continue;
			}
			List<Place> stops = IntStream.rangeClosed(dy > 0 ? 1 : 0, Math.abs(dy))
					.mapToObj(y -> Place.at(to.getY() > from.getY() ? from.above(y) : from.relative(side).below(y)))
					.collect(Collectors.toCollection(ArrayList::new));
			if (dy > 0) {
				stops.add(Place.at(to));
			}
			if (stops.stream().allMatch(stop -> fits(stop.feet))) {
				steps.add(stops);
			}
		}
		// Prefer a walk over a gap. Recheck the whole sweep against the live world at launch.
		if (steps.isEmpty() && actions != null && actions.options.leap() != null && !low() && log(from.below())) {
			for (int span = 2; span <= actions.options.leap().span(); span++) {
				BlockPos to = from.relative(side, span);
				BlockPos between = to.relative(side.getOpposite());
				if (!free(between) || !flat(between.below())) {
					break;
				}
				if (log(to.below()) && free(to)
						&& !actions.observations.approaches(Vec3.atBottomCenterOf(from), Vec3.atBottomCenterOf(to))) {
					steps.add(List.of(Place.at(to)));
					break;
				}
			}
		}
		return steps;
	}

	/** Leaves on the block it is in or next to it, which it can reach to eat. */
	boolean leavesInReach() {
		return near(feet(), true);
	}

	/** Whether something carries it in this block, so that it need not hold on; on a carpet its feet are in the carpet's own. */
	boolean floor(BlockPos feet) {
		return (actions == null || actions.available(feet)) && !leaves(feet) && !flat(feet.below());
	}

	/**
	 * Where its feet are in a block: in the middle on a floor and under a branch, against the bark on a trunk. At the foot of one it comes
	 * down as far out as its body behind it needs, where there is room.
	 */
	private Vec3 place(Place at) {
		BlockPos feet = at.feet;
		Vec3 middle = Vec3.atBottomCenterOf(feet);
		Direction bark = at.side == null ? besideLog(feet) : at.side;
		if (bark == null || bark == Direction.UP) {
			return middle;
		}
		if (at.side != null || !floor(feet)) {
			// A level dodge may start partway up a log. The block identifies the grip, not its height.
			if (at.side != null && feet.getY() == mob.getBlockY() && onBark()) {
				middle = middle.with(Direction.Axis.Y, mob.getY());
			}
			return middle.add(bark.getUnitVec3().scale(Math.max(0, 0.5 - mob.getBbWidth() / 2)));
		}
		Vec3 out = middle.add(bark.getOpposite().getUnitVec3().scale(Math.max(0, (mob.bodyLength() - 1) / 2)));
		boolean room = !inTree(feet) && floor(BlockPos.containing(out))
				&& level().noCollision(mob, mob.getBoundingBox().move(out.subtract(mob.position())));
		return room ? out : middle;
	}

	/** Turns to where it goes, going up to the bark and going down away from it, as it steps off there. */
	private void face(BlockPos to, Vec3 step) {
		Vec3 ahead = step;
		if (step.horizontalDistance() < Math.abs(step.y)) {
			Direction bark = besideLog(to);
			ahead = bark == null ? step : (step.y > 0 ? bark : bark.getOpposite()).getUnitVec3();
		}
		face(ahead);
	}

	/** Turns as it lies on this side: up to the bark and down away from it, as above. */
	private void face(Surface surface) {
		Direction ahead = switch (surface.heading()) {
			case UP -> surface.towards();
			case DOWN -> surface.out();
			default -> surface.heading();
		};
		face(ahead.getUnitVec3());
	}

	/** This side with its head the way of the step along it; as it was, or head up or ahead, on a step onto it. */
	private Surface along(Direction side, Vec3 step) {
		Vec3 on = step.with(side.getAxis(), 0);
		Surface now = mob.surface();
		if (on.lengthSqr() > 1.0E-6) {
			return new Surface(side, Direction.getApproximateNearest(on));
		}
		return now != null && now.towards() == side ? now
				: new Surface(side, side.getAxis().isVertical() ? mob.getDirection() : Direction.UP);
	}

	/** What carries it on this step: the trunk's or crown's side it goes along, null on or over the rim of a floor. */
	private @Nullable Surface surface(BlockPos to, Vec3 step) {
		if (step.lengthSqr() < 1.0E-6) {
			return mob.surface();
		}
		Direction heading = Direction.getApproximateNearest(step);
		return heading.getAxis().isHorizontal() && floor(to) ? null : trunk(mob.blockPosition(), to, heading);
	}

	/** What it holds on to as it stays here: the trunk beside it or the leaves it was on, null with none. */
	private @Nullable Surface held(BlockPos feet) {
		Surface now = mob.surface();
		Surface held = trunk(feet, feet, now == null ? Direction.UP : now.heading());
		return held != null && log(feet.relative(held.towards())) ? held
				: now != null && carries(feet.relative(now.towards())) ? now : null;
	}

	/** The side of either block it goes along: the one it is on already before others, a log before leaves; null with none. */
	private @Nullable Surface trunk(BlockPos from, BlockPos to, Direction heading) {
		Surface now = mob.surface();
		return Direction.Plane.HORIZONTAL.stream().filter(side -> side.getAxis() != heading.getAxis())
				.filter(side -> carries(from.relative(side)) || carries(to.relative(side)))
				.min(Comparator.comparing((Direction side) -> !log(from.relative(side)) && !log(to.relative(side)))
						.thenComparing(side -> now == null || side != now.towards()))
				.map(side -> new Surface(side, heading)).orElse(null);
	}

	/** Turns this way, whatever its height. */
	void face(Vec3 ahead) {
		if (ahead.horizontalDistanceSqr() > 1.0E-6) {
			float yaw = (float) (Mth.atan2(ahead.z, ahead.x) * Mth.RAD_TO_DEG) - 90.0F;
			if (actions != null) {
				// A single tick may finish one step and start another. Share its turn allowance.
				if (turnTick != mob.tickCount) {
					turnTick = mob.tickCount;
					turnFrom = mob.yBodyRot;
				}
				yaw = Mth.approachDegrees(turnFrom, yaw, TURN);
			}
			mob.setYRot(yaw);
			mob.setYBodyRot(yaw);
			mob.setYHeadRot(yaw);
		}
	}

	/** Whether its body has room with its feet in this block; leaves give way, and moss it steps on. */
	private boolean fits(BlockPos feet) {
		for (int y = 0; y < Math.ceil(mob.getBbHeight()); y++) {
			BlockPos pos = feet.above(y);
			if (!leaves(pos) && !(y == 0 ? flat(pos) : state(pos).getCollisionShape(level(), pos).isEmpty())) {
				return false;
			}
		}
		return true;
	}

	/** Whether nothing in this block stands higher than a carpet. */
	private boolean flat(BlockPos pos) {
		VoxelShape shape = state(pos).getCollisionShape(level(), pos);
		return shape.isEmpty() || shape.max(Direction.Axis.Y) <= CARPET;
	}

	/** The side of these feet a log is on, null with none. */
	private @Nullable Direction besideLog(BlockPos feet) {
		return Direction.Plane.HORIZONTAL.stream().filter(side -> log(feet.relative(side))).findFirst().orElse(null);
	}

	private boolean touchesTree(BlockPos feet) {
		return near(feet, false);
	}

	private boolean near(BlockPos feet, boolean leavesOnly) {
		for (BlockPos pos : BlockPos.betweenClosed(feet.offset(-1, -1, -1), feet.offset(1, 1, 1))) {
			if (leavesOnly ? leaves(pos) : carries(pos)) {
				return true;
			}
		}
		return false;
	}

	private boolean carries(BlockPos pos) {
		return carries(state(pos));
	}

	static boolean carries(Level level, BlockPos pos) {
		return carries(level.getBlockState(pos));
	}

	private static boolean carries(BlockState state) {
		return crown(state) || state.is(ROOTS);
	}

	/** Whether this is trunk, branch or leaves. */
	private static boolean crown(BlockState state) {
		return state.is(BlockTags.LOGS) || state.is(BlockTags.LEAVES);
	}

	private boolean roots(BlockPos pos) {
		return state(pos).is(ROOTS);
	}

	private boolean log(BlockPos pos) {
		return state(pos).is(BlockTags.LOGS);
	}

	private boolean leaves(BlockPos pos) {
		return state(pos).is(BlockTags.LEAVES);
	}

	/** What is there, read once in a tick, however often its searches ask for it. */
	private BlockState state(BlockPos pos) {
		if (seenAt != mob.tickCount) {
			seenAt = mob.tickCount;
			seen.clear();
		}
		return seen.computeIfAbsent(pos.asLong(), at -> actions != null && !actions.available(pos)
				? Blocks.BARRIER.defaultBlockState() : level().getBlockState(pos));
	}

	/** Whether its searches have read all they may in this tick: what they found by then has to do. */
	boolean spent() {
		return seenAt == mob.tickCount && seen.size() >= READS;
	}

	private Level level() {
		return mob.level();
	}
}
