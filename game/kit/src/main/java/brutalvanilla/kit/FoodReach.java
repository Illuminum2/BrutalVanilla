package brutalvanilla.kit;

import java.util.List;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Where a ground animal stands to have a block of food at its mouth: a trunk in front of it, a plant beside it, leaves
 * overhead. How high and how far its mouth gets is that of its feeding clip ({@link BodyShape.Mouth}), so nothing here is
 * said per species. A ground feed can use the lowest point of the same clip.
 */
final class FoodReach {
	/** One block of food and where the animal stands to eat it. */
	record Serving(GroundPlan.Feed feed, BlockPos block, Vec3 stand) {}

	/** Directions it may stand in, seen from the food: first where it comes from, then ever further round. */
	private static final float[] ROUND = {0, 45, -45, 90, -90, 135, -135, 180};
	/** A small sidestep can clear the wet bank while staying within one straight approach. */
	private static final float[] BANK = {0, 22.5F, -22.5F, 45, -45, 90, -90, 135, -135, 180};
	/** Blocks its mouth goes into what is solid, and the room it leaves between its body and that. */
	private static final double INTO = 0.1, ROOM = 0.02;
	/** Blocks it may be off its stand: at a solid block, where a gap shows, and at a plant, whose block its mouth stays in. */
	private static final double AT_SOLID = 0.12, AT_PLANT = 0.4;
	/** Degrees it may look past its food, and turns in a tick towards it. Provisional, by eye. */
	private static final float FACING = 3, TURN = 9;

	private final AnimatedMob mob;
	private final GroundSite site;

	FoodReach(AnimatedMob mob, GroundSite site) {
		this.mob = mob;
		this.site = site;
	}

	/** Where its mouth is in this feed; null for one eaten in the water or without a measured clip. */
	private BodyShape.@Nullable Mouth mouth(GroundPlan.Feed feed) {
		return feed.afloat() || feed.wades() ? null : mob.mouth(feed.action().clip());
	}

	/** Whether this feed is eaten with a mouth whose reach is known. */
	boolean knows(GroundPlan.Feed feed) {
		return mouth(feed) != null;
	}

	/** A named feed takes food off the ground ahead, even when its feet are on bare dirt. */
	boolean ground(GroundPlan.Feed feed) {
		return mob.groundActions != null && mob.groundActions.options.groundFeeds().contains(feed.action().clip());
	}

	/** Project the lowest measured point on the actual heading, including during a step. */
	boolean touchesGround(GroundPlan.Feed feed, Vec3 stand) {
		BodyShape.Mouth mouth = mouth(feed);
		if (mouth == null || mouth.low() > 0.15 || mouth.lowAhead() <= 0) {
			return false;
		}
		Vec3 tip = stand.add(mob.heading().scale(mouth.lowAhead()));
		BlockPos at = BlockPos.containing(tip);
		if (!mob.groundActions.corridor(stand, tip, 0) || !isFood(feed, at)) {
			return false;
		}
		// Just above the ground, so the floor itself does not interrupt the bite.
		var ray = new ClipContext(stand.add(0, 0.1, 0), tip.add(0, 0.1, 0), ClipContext.Block.COLLIDER,
				ClipContext.Fluid.NONE, mob);
		return mob.level().clip(ray).getType() == HitResult.Type.MISS;
	}

	/** Blocks above its feet the highest food of this feed begins at. */
	int top(GroundPlan.Feed feed) {
		BodyShape.Mouth mouth = mouth(feed);
		return mouth == null || ground(feed) ? 0 : mouth.top();
	}

	/** Whether this block is food of this feed that something can get at: one look for nearly every block. */
	boolean offers(GroundPlan.Feed feed, BlockPos block) {
		return knows(feed) && isFood(feed, block)
				&& Direction.Plane.HORIZONTAL.stream().anyMatch(side -> !full(block.relative(side)));
	}

	boolean isFood(GroundPlan.Feed feed, BlockPos block) {
		if (mob.groundActions != null && !mob.groundActions.available(block)) {
			return false;
		}
		if (ground(feed)) {
			return site.underfoot(mob.level(), block).contains(feed.source().name())
					&& mob.level().getBlockState(block).getCollisionShape(mob.level(), block).isEmpty();
		}
		return site.foodAt(mob.level(), block).contains(feed.source().name());
	}

	/**
	 * Where it stands to eat that block, from the side it is on if it can; null with no room for it, no ground at the right
	 * height or something between. Where it already stands well it stays.
	 */
	@Nullable Serving serve(GroundPlan.Feed feed, BlockPos block) {
		BodyShape.Mouth mouth = mouth(feed);
		if (mouth == null) {
			return null;
		}
		if (ground(feed)) {
			Vec3 stand = stand(block, 0, false, mouth.lowAhead(), 0.1, false);
			return stand == null ? null : new Serving(feed, block, stand);
		}
		boolean solid = !mob.level().getBlockState(block).getCollisionShape(mob.level(), block).isEmpty();
		// Even an ordinary grazer will turn away from a wet flank before biting.
		// Choose a stand that lets it face the food without undoing that turn.
		boolean dry = !feed.source().where().contains("water") && !mob.isInWater();
		return heights(mouth, block).mapToObj(rise -> stand(block, rise, solid, mouth.ahead(rise), mouth.height(rise), dry))
				.flatMap(Stream::ofNullable).findFirst()
				.map(stand -> new Serving(feed, block, stand)).orElse(null);
	}

	/** How far below that block the feet may be, the height it is at now first. */
	private IntStream heights(BodyShape.Mouth mouth, BlockPos block) {
		int now = block.getY() - mob.blockPosition().getY();
		return IntStream.rangeClosed(0, mouth.top()).filter(mouth::reaches).boxed()
				.sorted((a, b) -> Integer.compare(Math.abs(a - now), Math.abs(b - now))).mapToInt(Integer::intValue);
	}

	private @Nullable Vec3 stand(BlockPos block, int rise, boolean solid, double ahead, double height, boolean dry) {
		Vec3 middle = Vec3.atBottomCenterOf(block.below(rise));
		Vec3 from = mob.position().subtract(middle).multiply(1, 0, 1);
		double away = from.length();
		Vec3 side = away < 0.1 ? mob.heading().scale(-1) : from.scale(1 / away);
		for (float turn : dry ? BANK : ROUND) {
			Vec3 towards = side.yRot(turn * Mth.DEG_TO_RAD);
			double best = distance(ahead, towards, solid);
			boolean stays = turn == 0 && Math.abs(away - best) <= (solid ? AT_SOLID : AT_PLANT)
					&& Math.abs(mob.getY() - middle.y) < 1;
			Vec3 stand = stays ? mob.position() : middle.add(towards.scale(best));
			if ((stays || standable(stand)) && open(stand, height, block)
					&& (!dry || LyingPlace.dryFacing(mob, stand, bearing(middle.x - stand.x, middle.z - stand.z)))) {
				return stand;
			}
		}
		return null;
	}

	/** From the middle of a block to the middle of the animal with its mouth in a plant or on the side of what is solid. */
	private double distance(double ahead, Vec3 towards, boolean solid) {
		if (!solid) {
			return ahead;
		}
		double slant = Math.max(Math.abs(towards.x), Math.abs(towards.z));
		return Math.max(ahead - INTO + 0.5 / slant, (0.5 + mob.getBbWidth() / 2 + ROOM) / slant);
	}

	/** Whether it has dry ground and room there. */
	private boolean standable(Vec3 stand) {
		if (mob.groundActions != null && !mob.groundActions.corridor(stand, stand, mob.getBbWidth() / 2)) {
			return false;
		}
		Level level = mob.level();
		AABB body = mob.getDimensions(mob.getPose()).makeBoundingBox(stand).deflate(ROOM / 2);
		BlockPos feet = BlockPos.containing(stand);
		BlockState at = level.getBlockState(feet);
		return at.getFluidState().isEmpty() && at.getCollisionShape(level, feet).isEmpty()
				&& !level.getBlockState(feet.below()).getCollisionShape(level, feet.below()).isEmpty()
				&& level.noCollision(mob, body) && !Harm.kills(mob, body);
	}

	/** Whether nothing solid is between its mouth and that block. */
	private boolean open(Vec3 stand, double height, BlockPos block) {
		if (mob.groundActions != null && !mob.groundActions.corridor(stand, Vec3.atCenterOf(block), 0)) {
			return false;
		}
		Vec3 mouth = stand.add(0, height, 0);
		var hit = mob.level().clip(new ClipContext(mouth, new Vec3(block.getX() + 0.5,
				Mth.clamp(mouth.y, block.getY() + 0.1, block.getY() + 0.9), block.getZ() + 0.5), ClipContext.Block.COLLIDER,
				ClipContext.Fluid.NONE, mob));
		return hit.getType() == HitResult.Type.MISS || hit.getBlockPos().equals(block);
	}

	private boolean full(BlockPos pos) {
		return mob.groundActions != null && !mob.groundActions.available(pos)
				|| mob.level().getBlockState(pos).isCollisionShapeFullBlock(mob.level(), pos);
	}

	/**
	 * Food of this feed close by, beside its feet or where its mouth comes to when it only turns; null with none. Twelve looks
	 * for a rabbit, 36 for an elephant.
	 */
	@Nullable Serving beside(GroundPlan.Feed feed, double within) {
		BodyShape.Mouth mouth = mouth(feed);
		if (mouth == null) {
			return null;
		}
		BlockPos feet = mob.blockPosition();
		Stream<BlockPos> next = Direction.Plane.HORIZONTAL.stream().map(feet::relative);
		boolean ground = ground(feed);
		IntStream heights = ground ? IntStream.of(0) : IntStream.rangeClosed(0, mouth.top()).filter(mouth::reaches);
		Stream<BlockPos> turned = heights.boxed().flatMap(rise -> {
			Vec3 ahead = mob.heading().scale(ground ? mouth.lowAhead() : mouth.ahead(rise) + INTO);
			return IntStream.range(0, ROUND.length)
					.mapToObj(i -> BlockPos.containing(mob.position().add(ahead.yRot(ROUND[i] * Mth.DEG_TO_RAD))).above(rise));
		});
		return List.of(turned, next).stream().flatMap(s -> s).filter(block -> offers(feed, block)).map(block -> serve(feed, block))
				.filter(s -> s != null && s.stand().distanceTo(mob.position()) <= within).findFirst().orElse(null);
	}

	/** Whether it stands where it eats that. */
	boolean at(Serving serving) {
		Vec3 off = serving.stand().subtract(mob.position());
		return off.horizontalDistance() <= AT_SOLID && Math.abs(off.y) < 1;
	}

	/** A remembered ground bite can lose its footing or sight line while the food itself stays put. */
	boolean stillApproachable(Serving serving) {
		return !ground(serving.feed()) || standable(serving.stand()) && open(serving.stand(), 0.1, serving.block());
	}

	/** Recheck the actual mouth, its facing and the line to the food before and during a meal. */
	boolean contact(Serving serving) {
		var mouth = mouth(serving.feed());
		BlockPos block = serving.block();
		if (mouth == null || !at(serving) || !isFood(serving.feed(), block)) {
			return false;
		}
		double rise = block.getY() - mob.getY();
		if (!mouth.reaches(rise)) {
			return false;
		}
		Vec3 towards = Vec3.atCenterOf(block).subtract(mob.position()).horizontal();
		double away = towards.length();
		if (away < 0.5 || mob.heading().dot(towards) < away * Math.cos(Math.toRadians(FACING))) {
			return false;
		}
		boolean solid = !mob.level().getBlockState(block).getCollisionShape(mob.level(), block).isEmpty();
		double target = distance(mouth.ahead(rise), towards.scale(1 / away), solid);
		return Math.abs(away - target) <= (solid ? AT_SOLID : AT_PLANT)
				&& open(mob.position(), mouth.height(rise), block);
	}

	/** Where a straight step to there aims at: a move ends that much short of its aim. */
	Vec3 aim(Serving serving, double speed) {
		Vec3 way = serving.stand().subtract(mob.position()).multiply(1, 0, 1);
		// Stop asking for strides a little earlier. On ordinary ground the last stride
		// leaves the body coasting even after move control stops. Keep the contact test exact.
		double stop = AnimatedMob.ARRIVED;
		if (mob.groundActions != null) {
			var grip = DefenceStep.Grip.NORMAL;
			double drift = grip.coast(grip.drag() * speed / AnimatedMob.TICKS_PER_SECOND, 0);
			stop -= Math.min(AT_SOLID, drift);
		}
		return serving.stand().add(way.normalize().scale(stop));
	}

	/** Turns towards its food, a step each tick; true once its mouth is there. */
	boolean faces(Serving serving) {
		double x = serving.block().getX() + 0.5 - mob.getX(), z = serving.block().getZ() + 0.5 - mob.getZ();
		if (Math.hypot(x, z) < 0.5) {
			return true;	// it stands in it, whichever way it looks
		}
		float off = Mth.wrapDegrees(bearing(x, z) - mob.getYRot());
		if (Math.abs(off) <= FACING) {
			return true;
		}
		mob.setYRot(mob.getYRot() + Mth.clamp(off, -TURN, TURN));
		mob.setYBodyRot(mob.getYRot());
		return false;
	}

	private static float bearing(double x, double z) {
		return (float) (Mth.atan2(z, x) * Mth.RAD_TO_DEG) - 90;
	}
}
