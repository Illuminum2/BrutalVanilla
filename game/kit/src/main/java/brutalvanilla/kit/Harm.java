package brutalvanilla.kit;

import brutalvanilla.anim.Clip;
import brutalvanilla.terrain.Footway;
import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;
import java.util.stream.IntStream;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.NodeEvaluator;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * The blocks that burn or hurt an animal, and its way out of them. Paths, runs and landings keep out of them; one that was
 * thrown, dropped or built into them leaves by the shortest way, which no path does from the middle of a wide field of fire.
 */
final class Harm {
	/** Blocks it looks for a way out. */
	private static final int LOOKS = 8;
	/** Ticks until it looks again where it found none. */
	private static final int AGAIN = 50;
	/** How far below its feet a block carries it, or would let it in. */
	private static final double UNDER = 0.1;
	/** How far a body lies in a block to be in it. */
	private static final double INSIDE = 1.0E-3;
	/** How far ahead of its body it holds out against a push. */
	private static final double HOLDS = 0.6;
	/** The columns round it, the nearest first. */
	private static final List<BlockPos> ROUND = IntStream.rangeClosed(-LOOKS, LOOKS).boxed()
			.flatMap(x -> IntStream.rangeClosed(-LOOKS, LOOKS).mapToObj(z -> new BlockPos(x, 0, z)))
			.filter(at -> at.distSqr(BlockPos.ZERO) <= LOOKS * LOOKS)
			.sorted(Comparator.comparingDouble(at -> at.distSqr(BlockPos.ZERO))).toList();
	private static final int[] HEIGHTS = {0, 1, -1};

	private final AnimatedMob mob;
	private @Nullable Vec3 out;
	/** Where it found no way out, and when it looks again from there. */
	private @Nullable BlockPos shutIn;
	private int nextLook;

	Harm(AnimatedMob mob) {
		this.mob = mob;
	}

	/** Whether a block burns, stings or swallows what stands in or on it. */
	static boolean in(BlockState state) {
		return NodeEvaluator.isBurningBlock(state) || state.is(Blocks.CACTUS) || state.is(Blocks.SWEET_BERRY_BUSH)
				|| state.is(Blocks.POWDER_SNOW);
	}

	/** Whether a body of this animal would stand or fall into something that harms it. */
	static boolean at(Mob mob, AABB body) {
		return touches(mob, under(body), state -> in(mob, state));
	}

	/** Whether it would burn or sink in there. Thorns are left out: they do not catch one on its wings, and it eats of them. */
	static boolean kills(Mob mob, AABB body) {
		return touches(mob, under(body), state -> kills(mob, state));
	}

	/** Whether it would burn or sink in there in a block it does not stand at already, so that it may walk away from one. */
	static boolean killsBeyond(Mob mob, AABB body) {
		AABB here = under(mob.getBoundingBox()).deflate(INSIDE);
		return BlockPos.betweenClosedStream(under(body).deflate(INSIDE))
				.anyMatch(at -> kills(mob, mob.level().getBlockState(at)) && !here.intersects(new AABB(at)));
	}

	private static AABB under(AABB body) {
		return body.expandTowards(0, -UNDER, 0);
	}

	private static boolean in(Mob mob, BlockState state) {
		return kills(mob, state) || state.is(Blocks.CACTUS) || thorns(state);
	}

	/** Whether it hurts only what moves in it. */
	private static boolean thorns(BlockState state) {
		return state.is(Blocks.SWEET_BERRY_BUSH);
	}

	private static boolean kills(Mob mob, BlockState state) {
		return NodeEvaluator.isBurningBlock(state) && !mob.fireImmune()
				|| state.is(Blocks.POWDER_SNOW) && !mob.is(EntityTypeTags.POWDER_SNOW_WALKABLE_MOBS);
	}

	private static boolean touches(Mob mob, AABB body, Predicate<BlockState> harms) {
		return BlockPos.betweenClosedStream(body.deflate(INSIDE)).anyMatch(at -> harms.test(mob.level().getBlockState(at)));
	}

	/** Whether what shoves it this way would shove it into harm or water, or over an edge it would not go down itself. */
	boolean lies(double x, double z) {
		double way = Math.hypot(x, z), ahead = mob.getBbWidth() / 2 + HOLDS;
		return way > 0 && mob.onGround() && Footway.standing(WorldTerrain.of((ServerLevel) mob.level()),
				Mth.floor(mob.getX() + x / way * ahead), Mth.floor(mob.getY() + 0.01), Mth.floor(mob.getZ() + z / way * ahead),
				RunWay.gait(mob)) == Footway.NOWHERE;
	}

	/**
	 * Before the move control: heads out of what harms it, whatever it is about. It looks at the blocks its body is in when
	 * it thinks, and from inside of them at up to 200 columns round it until one is free; with none free it looks again
	 * from another block, or after a while. Thorns it stands in to eat do not drive it out.
	 *
	 * @return whether it is on its way out
	 */
	boolean leaves() {
		if (mob.thinks()) {
			looks();
		}
		if (out == null) {
			return false;
		}
		Clip fastest = mob.rig().gaitFor(Float.MAX_VALUE);
		float speed = fastest == null ? 1 : mob.rig().gaitSpeed(fastest);
		mob.getNavigation().stop();
		mob.stopMove();
		if (!mob.mayMoveAt(speed)) {
			mob.hurry(MobAnimation.DEFAULT_HURRY);
		}
		mob.getMoveControl().setWantedPosition(out.x, out.y, out.z, mob.speedModifier(speed));
		if (mob.isInLava() || mob.horizontalCollision) {
			mob.getJumpControl().jump();
		}
		return true;
	}

	private void looks() {
		BlockPos here = mob.blockPosition();
		if (!isIn()) {
			out = null;
			shutIn = null;
		} else if (!here.equals(shutIn) || mob.tickCount >= nextLook) {
			out = wayOut();
			shutIn = out == null ? here : null;
			nextLook = mob.tickCount + AGAIN;
		}
	}

	/** One in water, on its wings or holding on to a tree is steered by others. */
	private boolean isIn() {
		return !mob.isInWater() && !mob.isNoGravity() && mob.surface() == null && !mob.isPassenger()
				&& (isIn(state -> in(mob, state) && !thorns(state)) || isIn(Harm::thorns) && !mob.eatsWhereItStands());
	}

	private boolean isIn(Predicate<BlockState> harms) {
		return touches(mob, mob.getBoundingBox(), state -> harms.test(state) && !state.is(Blocks.MAGMA_BLOCK))
				|| harms.test(mob.level().getBlockState(mob.getOnPos()));
	}

	private @Nullable Vec3 wayOut() {
		BlockPos feet = mob.blockPosition();
		for (BlockPos column : ROUND) {
			for (int up : HEIGHTS) {
				BlockPos at = feet.offset(column.getX(), up, column.getZ());
				double floor = mob.level().getBlockFloorHeight(at);
				Vec3 to = new Vec3(at.getX() + 0.5, at.getY() + floor, at.getZ() + 0.5);
				if (Double.isFinite(floor) && stands(to) && reaches(to)) {
					return to;
				}
			}
		}
		return null;
	}

	private boolean stands(Vec3 to) {
		AABB body = body(to);
		return mob.level().noCollision(mob, body) && !at(mob, body);
	}

	/** No wall between here and there, at the height it has to jump to. */
	private boolean reaches(Vec3 to) {
		Vec3 from = new Vec3(mob.getX(), Math.max(mob.getY(), to.y), mob.getZ());
		Vec3 over = new Vec3(to.x, from.y, to.z);
		int steps = Mth.ceil(from.distanceTo(over) * 2);
		return IntStream.rangeClosed(0, steps)
				.allMatch(i -> mob.level().noCollision(mob, body(from.lerp(over, steps == 0 ? 0 : (double) i / steps))));
	}

	/** Its body at a place, clear of what it stands on. */
	private AABB body(Vec3 at) {
		return mob.getDimensions(mob.getPose()).makeBoundingBox(at.add(0, 0.01, 0));
	}
}
