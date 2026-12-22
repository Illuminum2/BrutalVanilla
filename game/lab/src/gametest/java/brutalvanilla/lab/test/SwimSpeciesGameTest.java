package brutalvanilla.lab.test;

import brutalvanilla.lab.LabAnimal;
import brutalvanilla.lab.Species;
import java.util.TreeSet;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** The green sea turtle by its own plan (#448) in water 5 blocks deep: it dives to its food and flees a threat. */
public final class SwimSpeciesGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int PAD_SIZE = 25;
	/** The pool's bottom layer of water and its surface layer; the middle 15 by 15 blocks of the pad. */
	private static final int BOTTOM = 1, TOP = 5, FROM = 5, TO = 19;
	private static final Vec3 AFLOAT = new Vec3(12.5, TOP, 12.5);

	/** 5 blocks down, where only the block above the wool counts as its food. */
	@GameTest(structure = PAD, maxTicks = 1200, padding = 32)
	public void theTurtleDivesToSeagrass(GameTestHelper helper) {
		pool(helper);
		helper.setBlock(15, BOTTOM - 1, 15, Blocks.WOOL.lime());
		LabAnimal turtle = helper.spawn(Species.GREEN_SEA_TURTLE, AFLOAT);
		turtle.automatic("day");
		var seen = new TreeSet<String>();
		helper.startSequence()
				.thenWaitUntil(() -> {
					seen.add(turtle.behaviour() + ": " + turtle.reason());
					helper.assertTrue(turtle.isHeld() && turtle.behaviour().equals("feed")
							&& helper.getLevel().getBlockState(turtle.blockPosition().below()).is(Blocks.WOOL.lime()),
							"does not feed on the floor: " + seen);
				})
				.thenExecute(() -> helper.assertTrue(turtle.getHealth() == turtle.getMaxHealth(), "was hurt: " + seen))
				.thenSucceed();
	}

	/** Its own plan's alert at 12 blocks and flee at 10. */
	@GameTest(structure = PAD, maxTicks = 600, padding = 32)
	public void theTurtleFleesAWolfOnTheShore(GameTestHelper helper) {
		pool(helper);
		LabAnimal turtle = helper.spawn(Species.GREEN_SEA_TURTLE, AFLOAT);
		// Awake: by the world's clock it may be night, and a sleeper does not sense the wolf yet.
		turtle.automatic("morning");
		var wolf = helper.spawnWithNoFreeWill(EntityTypes.WOLF, new Vec3(12.5, TOP + 1, TO + 1.5));
		double from = turtle.distanceTo(wolf);
		var seen = new TreeSet<String>();
		helper.startSequence()
				.thenWaitUntil(() -> {
					seen.add(turtle.behaviour() + ": " + turtle.reason());
					helper.assertTrue(turtle.behaviour().equals("flee") && turtle.distanceTo(wolf) > from + 2,
							"did not get away: " + seen);
				})
				.thenSucceed();
	}

	private static void pool(GameTestHelper helper) {
		for (int x = 0; x < PAD_SIZE; x++) {
			for (int z = 0; z < PAD_SIZE; z++) {
				boolean pool = x >= FROM && x <= TO && z >= FROM && z <= TO;
				for (int y = BOTTOM - 1; y <= TOP; y++) {
					helper.setBlock(x, y, z, pool && y >= BOTTOM ? Blocks.WATER : Blocks.DIRT);
				}
			}
		}
	}
}
