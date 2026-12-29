package brutalvanilla.lab.test;

import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.Species;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Animals keep out of what burns them, whoever calls or crowds them, and one that stands in it leaves (animal review). */
public final class HarmGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int PAD_SIZE = 25, FLOOR_Y = 1, FEET = 2;
	/** A strip two wide across the pad, with a gap three wide in it. */
	private static final int STRIP = 12, GAP = 19;

	@GameTest(structure = PAD, maxTicks = 1700, padding = 32)
	public void noneWalksThroughCampfires(GameTestHelper helper) {
		strollsBeside(helper, Blocks.CAMPFIRE.defaultBlockState(), FEET);
	}

	@GameTest(structure = PAD, maxTicks = 1700, padding = 32)
	public void noneWalksThroughFire(GameTestHelper helper) {
		strollsBeside(helper, Blocks.FIRE.defaultBlockState(), FEET);
	}

	@GameTest(structure = PAD, maxTicks = 1700, padding = 32)
	public void noneWalksOverMagma(GameTestHelper helper) {
		strollsBeside(helper, Blocks.MAGMA_BLOCK.defaultBlockState(), FLOOR_Y);
	}

	/** Two on either side of the strip stroll for a minute and a quarter, and some of them come up to it. */
	private static void strollsBeside(GameTestHelper helper, BlockState harm, int y) {
		ground(helper);
		for (int z = 1; z < PAD_SIZE - 1; z++) {
			if (Math.abs(z - GAP) > 1) {
				if (harm.is(Blocks.FIRE)) {
					// It burns on for ever.
					helper.setBlock(new BlockPos(STRIP, y - 1, z), Blocks.NETHERRACK);
					helper.setBlock(new BlockPos(STRIP + 1, y - 1, z), Blocks.NETHERRACK);
				}
				helper.setBlock(new BlockPos(STRIP, y, z), harm);
				helper.setBlock(new BlockPos(STRIP + 1, y, z), harm);
			}
		}
		List<Grazer> animals = new ArrayList<>();
		for (EntityType<Grazer> type : List.of(Species.CATTLE, Species.RED_DEER)) {
			animals.add(helper.spawnWithNoFreeWill(type, new Vec3(STRIP - 2, FEET, animals.size() + 5)));
			animals.add(helper.spawnWithNoFreeWill(type, new Vec3(STRIP + 4, FEET, animals.size() + 5)));
		}
		animals.forEach(animal -> animal.automatic("morning"));
		helper.onEachTick(() -> animals.forEach(animal -> unhurt(helper, animal)));
		double[] nearest = {PAD_SIZE};
		helper.onEachTick(() -> animals.forEach(animal -> {
			Vec3 at = helper.relativeVec(animal.position());
			if (at.z < GAP - 1) {
				nearest[0] = Math.min(nearest[0], Math.abs(at.x - STRIP - 1) - 1 - animal.getBbWidth() / 2);
			}
		}));
		helper.startSequence().thenIdle(1500)
				.thenExecute(() -> helper.assertTrue(nearest[0] < 1, "none came nearer than " + nearest[0])).thenSucceed();
	}

	/** Six deer stand in each other at the edge of lava: as they shove apart, none is shoved in. */
	@GameTest(structure = PAD, maxTicks = 300, padding = 32)
	public void itsGroupShovesNoneIntoLava(GameTestHelper helper) {
		ground(helper);
		for (int z = 1; z < PAD_SIZE - 1; z++) {
			helper.setBlock(new BlockPos(STRIP, FLOOR_Y, z), Blocks.LAVA);
			helper.setBlock(new BlockPos(STRIP + 1, FLOOR_Y, z), Blocks.LAVA);
		}
		for (int z = 4; z <= 20; z += 8) {
			for (int i = 0; i < 6; i++) {
				Grazer deer = helper.spawnWithNoFreeWill(Species.RED_DEER, new Vec3(STRIP - 0.5 - 0.05 * i, FEET, z + 0.5));
				helper.onEachTick(() -> unhurt(helper, deer));
			}
		}
		helper.startSequence().thenIdle(200).thenSucceed();
	}

	/** Nor does a shove mostly along the edge, which moves it over little by little. */
	@GameTest(structure = PAD, maxTicks = 400, padding = 32)
	public void noShoveAlongTheEdgeTakesOneIntoLava(GameTestHelper helper) {
		ground(helper);
		for (int z = 1; z < PAD_SIZE - 1; z++) {
			helper.setBlock(new BlockPos(STRIP, FLOOR_Y, z), Blocks.LAVA);
			helper.setBlock(new BlockPos(STRIP + 1, FLOOR_Y, z), Blocks.LAVA);
		}
		Grazer deer = helper.spawnWithNoFreeWill(Species.RED_DEER, new Vec3(STRIP - 0.7, FEET, 4.5));
		double from = deer.getZ();
		helper.onEachTick(() -> {
			unhurt(helper, deer);
			if (deer.getZ() < from + 12) {
				deer.push(0.01, 0, 0.05);
			}
		});
		helper.succeedWhen(() -> helper.assertTrue(deer.getZ() >= from + 12, "does not slide along the edge"));
	}

	@GameTest(structure = PAD, maxTicks = 400, padding = 32)
	public void oneInACampfireFieldLeavesIt(GameTestHelper helper) {
		leaves(helper, Blocks.CAMPFIRE.defaultBlockState(), FEET);
	}

	@GameTest(structure = PAD, maxTicks = 400, padding = 32)
	public void oneOnMagmaLeavesIt(GameTestHelper helper) {
		leaves(helper, Blocks.MAGMA_BLOCK.defaultBlockState(), FLOOR_Y);
	}

	@GameTest(structure = PAD, maxTicks = 400, padding = 32)
	public void oneInLavaLeavesIt(GameTestHelper helper) {
		leaves(helper, Blocks.LAVA.defaultBlockState(), FLOOR_Y);
	}

	/** Young thorns, which hurt none, so that nothing else moves it: only one at its meal may stay, and cattle eat no berries. */
	@GameTest(structure = PAD, maxTicks = 400, padding = 32)
	public void oneInThornsLeavesThem(GameTestHelper helper) {
		leaves(helper, Blocks.SWEET_BERRY_BUSH.defaultBlockState(), FEET);
	}

	/** Thorns as far as it looks: it does not look over all of that again at each thought. */
	@GameTest(structure = PAD, maxTicks = 400, padding = 32)
	public void oneWithNoWayOutLooksForItNowAndThen(GameTestHelper helper) {
		Grazer cow = inWideThorns(helper);
		TickCost cost = TickCost.watch(cow);
		int[] looks = {0};
		helper.onEachTick(() -> looks[0] += cost.reads > 1000 ? 1 : 0);
		helper.runAfterDelay(200, () -> {
			TickCost.forget(List.of(cow));
			helper.assertTrue(looks[0] >= 3 && looks[0] <= 6, looks[0] + " looks in ten seconds");
			helper.succeed();
		});
	}

	/** Its pause is not to hold it: carried to where there is a way out, it sees that at once. */
	@GameTest(structure = PAD, maxTicks = 400, padding = 32)
	public void oneWithNoWayOutLooksAgainWhereItIsMovedTo(GameTestHelper helper) {
		Grazer cow = inWideThorns(helper);
		helper.startSequence().thenIdle(61).thenExecute(() -> {
			Vec3 near = helper.absoluteVec(new Vec3(4.5, FEET, 12.5));
			cow.snapTo(near.x, near.y, near.z);
		}).thenExecuteAfter(15, () -> helper.assertTrue(cow.getX() < helper.absoluteVec(new Vec3(4.2, 0, 0)).x,
				"still at " + helper.relativeVec(cow.position()))).thenSucceed();
	}

	private static Grazer inWideThorns(GameTestHelper helper) {
		ground(helper);
		for (int x = 3; x < PAD_SIZE - 1; x++) {
			for (int z = 1; z < PAD_SIZE - 1; z++) {
				helper.setBlock(new BlockPos(x, FEET, z), Blocks.SWEET_BERRY_BUSH);
			}
		}
		Grazer cow = helper.spawnWithNoFreeWill(Species.CATTLE, new Vec3(12.5, FEET, 12.5));
		cow.manual();
		return cow;
	}

	/** Three fields five blocks square, with an animal in the middle, at a corner and off the middle of one. */
	private static void leaves(GameTestHelper helper, BlockState harm, int y) {
		ground(helper);
		List<Grazer> animals = new ArrayList<>();
		for (int i = 0; i < 3; i++) {
			BlockPos middle = new BlockPos(4 + 8 * i, y, 12);
			BlockPos.betweenClosed(middle.offset(-2, 0, -2), middle.offset(2, 0, 2)).forEach(at -> helper.setBlock(at, harm));
			animals.add(helper.spawnWithNoFreeWill(i == 1 ? Species.CATTLE : Species.RED_DEER,
					new Vec3(middle.getX() + 0.5 + i, y + 1, 12.5 - i)));
		}
		int[] outside = {0};
		helper.onEachTick(() -> {
			boolean out = animals.stream().allMatch(animal -> animal.isAlive() && beside(helper, animal, y));
			outside[0] = out ? outside[0] + 1 : 0;
			if (outside[0] == 40) {
				helper.succeed();
			}
		});
	}

	private static boolean beside(GameTestHelper helper, Grazer animal, int y) {
		Vec3 at = helper.relativeVec(animal.position());
		Block in = helper.getBlockState(BlockPos.containing(at.x, y, at.z)).getBlock();
		return animal.onGround() && at.y >= FEET && (in == Blocks.AIR || in == Blocks.GRASS_BLOCK);
	}

	private static void unhurt(GameTestHelper helper, Grazer animal) {
		helper.assertTrue(animal.getHealth() == animal.getMaxHealth(), "hurt: " + animal.name() + " " + animal.behaviour()
				+ ", " + animal.reason() + " at " + helper.relativeVec(animal.position()));
	}

	private static void ground(GameTestHelper helper) {
		for (int x = 0; x < PAD_SIZE; x++) {
			for (int z = 0; z < PAD_SIZE; z++) {
				boolean edge = x == 0 || z == 0 || x == PAD_SIZE - 1 || z == PAD_SIZE - 1;
				helper.setBlock(x, 0, z, Blocks.STONE);
				helper.setBlock(x, FLOOR_Y, z, Blocks.GRASS_BLOCK);
				for (int y = FEET; edge && y < 5; y++) {
					helper.setBlock(x, y, z, Blocks.BARRIER);
				}
			}
		}
	}
}
