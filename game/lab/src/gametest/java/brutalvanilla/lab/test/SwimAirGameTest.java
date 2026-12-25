package brutalvanilla.lab.test;

import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.LabAnimal;
import brutalvanilla.lab.Species;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.phys.Vec3;

/** One that breathes finds its way up from the bottom of a pool 11 deep, whatever is over it, and never waits there. */
public final class SwimAirGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int PAD_SIZE = 25, FROM = 3, TO = 21, TOP = 11;
	/** The height of what is over it, and that of a lip hanging from its edge. */
	private static final int LID = 7, LIP = 4, EDGE = 14;

	/**
	 * A layer of falling water right through the pool, as where a floor gave way under it: it has no still water beside
	 * it to fill up from. That is no waterfall it has to stay below.
	 */
	@GameTest(structure = PAD, maxTicks = 1200, padding = 32)
	public void theOrcaComesUpThroughFallingWater(GameTestHelper helper) {
		throughFallingWater(helper, Species.ORCA, new Vec3(12.5, 2, 12.5));
	}

	@GameTest(structure = PAD, maxTicks = 1200, padding = 32)
	public void theOrcaComesUpThroughFallingWaterAtTheWall(GameTestHelper helper) {
		throughFallingWater(helper, Species.ORCA, new Vec3(4, 5, 6.5));
	}

	@GameTest(structure = PAD, maxTicks = 1200, padding = 32)
	public void theWalrusComesUpThroughFallingWater(GameTestHelper helper) {
		throughFallingWater(helper, Species.WALRUS, new Vec3(17.5, 4, 8.5));
	}

	private static void throughFallingWater(GameTestHelper helper, EntityType<Grazer> species, Vec3 at) {
		pool(helper);
		for (int x = FROM; x <= TO; x++) {
			for (int z = FROM; z <= TO; z++) {
				helper.setBlock(x, LID, z, Blocks.WATER.defaultBlockState().setValue(LiquidBlock.LEVEL, 8));
			}
		}
		breathes(helper, species, at);
	}

	/** Far under a ledge over the most of the pool, with the open water beyond its edge. */
	@GameTest(structure = PAD, maxTicks = 1200, padding = 32)
	public void theOrcaComesOutFromUnderALedge(GameTestHelper helper) {
		pool(helper);
		slab(helper, LID, FROM, EDGE);
		breathes(helper, Species.ORCA, new Vec3(6.5, 5, 12.5));
	}

	/** Its breath lasts for the way itself, but not for places half under the ledge, where its body does not get up. */
	@GameTest(structure = PAD, maxTicks = 1200, padding = 32)
	public void theOrcaComesStraightOutFromUnderALedge(GameTestHelper helper) {
		pool(helper);
		slab(helper, LID, FROM, EDGE);
		breathes(helper, Species.ORCA, new Vec3(11.5, 5, 9.5)).setAirSupply(150);
	}

	@GameTest(structure = PAD, maxTicks = 1200, padding = 32)
	public void theWalrusComesOutFromUnderALedge(GameTestHelper helper) {
		pool(helper);
		slab(helper, LID, FROM, EDGE);
		breathes(helper, Species.WALRUS, new Vec3(5.5, 5, 17.5));
	}

	/** The ledge's edge hangs down: the way up leads down first. */
	@GameTest(structure = PAD, maxTicks = 1200, padding = 32)
	public void theOrcaDivesUnderALipToComeUp(GameTestHelper helper) {
		underALip(helper, Species.ORCA, new Vec3(7.5, 5, 12.5));
	}

	@GameTest(structure = PAD, maxTicks = 1200, padding = 32)
	public void theGreySealDivesUnderALipToComeUp(GameTestHelper helper) {
		underALip(helper, Species.GREY_SEAL, new Vec3(6.5, 5, 7.5));
	}

	private static void underALip(GameTestHelper helper, EntityType<Grazer> species, Vec3 at) {
		pool(helper);
		slab(helper, LID, FROM, EDGE);
		for (int y = LIP; y < LID; y++) {
			slab(helper, y, EDGE, EDGE);
		}
		breathes(helper, species, at);
	}

	/** A slope in steps below a ledge of the same rock, which narrows the water to a pocket at their meeting. */
	@GameTest(structure = PAD, maxTicks = 1200, padding = 32)
	public void theOrcaComesOutOfAPocketAtASlope(GameTestHelper helper) {
		pool(helper);
		for (int x = FROM; x < FROM + 5; x++) {
			for (int y = 1; y < LID - 1 - (x - FROM); y++) {
				slab(helper, y, x, x);
			}
		}
		slab(helper, LID, FROM, EDGE);
		breathes(helper, Species.ORCA, new Vec3(8.5, 4, 12.5));
	}

	/** Shut in under a lid with no hole it cannot be saved, but it swims about and looks for one to the end. */
	@GameTest(structure = PAD, maxTicks = 1200, padding = 32)
	public void theOrcaKeepsLookingUnderALid(GameTestHelper helper) {
		pool(helper);
		slab(helper, LID, FROM, TO);
		LabAnimal orca = low(helper, Species.ORCA, new Vec3(12.5, 5, 12.5));
		Vec3[] at = {orca.position()};
		int[] still = {0};
		helper.onEachTick(() -> {
			if (at[0].distanceTo(orca.position()) > 0.5) {
				at[0] = orca.position();
				still[0] = 0;
			}
			helper.assertTrue(++still[0] <= 80, "stays still at " + helper.relativeVec(orca.position()) + ", "
					+ orca.behaviour() + ": " + orca.reason());
		});
		helper.runAfterDelay(500, helper::succeed);
	}

	/** Short of breath from the start, it gets all of it back unhurt. */
	private static LabAnimal breathes(GameTestHelper helper, EntityType<Grazer> species, Vec3 at) {
		LabAnimal mob = low(helper, species, at);
		List<String> trace = new ArrayList<>();
		helper.onEachTick(() -> {
			if (mob.tickCount % 20 == 0) {
				trace.add(helper.relativeVec(mob.position()) + " " + mob.behaviour());
			}
			helper.assertTrue(mob.getHealth() >= mob.getMaxHealth(), "drowns: " + trace);
		});
		helper.succeedWhen(() -> helper.assertTrue(mob.getAirSupply() == mob.getMaxAirSupply(),
				"air " + mob.getAirSupply() + ": " + trace));
		return mob;
	}

	private static LabAnimal low(GameTestHelper helper, EntityType<Grazer> species, Vec3 at) {
		LabAnimal mob = helper.spawn(species, at);
		mob.automatic("morning");
		mob.setAirSupply(mob.getMaxAirSupply() / 9);
		return mob;
	}

	private static void pool(GameTestHelper helper) {
		for (int y = 0; y <= TOP; y++) {
			for (int x = 0; x < PAD_SIZE; x++) {
				for (int z = 0; z < PAD_SIZE; z++) {
					boolean pool = y > 0 && x >= FROM && x <= TO && z >= FROM && z <= TO;
					helper.setBlock(x, y, z, pool ? Blocks.WATER : Blocks.DIRT);
				}
			}
		}
	}

	/** Stone across the whole pool from one x to another, one block thick. */
	private static void slab(GameTestHelper helper, int y, int fromX, int toX) {
		for (int x = fromX; x <= toX; x++) {
			for (int z = FROM; z <= TO; z++) {
				helper.setBlock(x, y, z, Blocks.STONE);
			}
		}
	}
}
