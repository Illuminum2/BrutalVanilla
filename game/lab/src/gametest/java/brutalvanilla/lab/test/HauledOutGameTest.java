package brutalvanilla.lab.test;

import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.LabAnimal;
import brutalvanilla.lab.Species;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** A seal on an island stays there while an orca it has seen swims about it, until it is hungry or the orca is gone. */
public final class HauledOutGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int SECOND = 20, PAD_SIZE = 25, FROM = 9, TO = 15, TOP = 5;

	@GameTest(structure = PAD, maxTicks = 65 * SECOND, padding = 32)
	public void itStaysAshoreFromTheOrca(GameTestHelper helper) {
		stays(helper, new Vec3(12.5, TOP, 12.5), new Vec3(4, 3, 12));
	}

	@GameTest(structure = PAD, maxTicks = 65 * SECOND, padding = 32)
	public void itStaysAshoreFromTheOrcaBesideTheWater(GameTestHelper helper) {
		stays(helper, new Vec3(10.5, TOP, 13.5), new Vec3(3, 3, 17));
	}

	@GameTest(structure = PAD, maxTicks = 65 * SECOND, padding = 32)
	public void itGoesBackInOnceTheOrcaIsGone(GameTestHelper helper) {
		LabAnimal seal = seal(helper, new Vec3(12.5, TOP, 12.5));
		LabAnimal orca = heldOrca(helper);
		helper.startSequence()
				.thenIdle(25 * SECOND)
				.thenExecute(() -> helper.assertFalse(seal.isInWater(), "went in: " + state(seal)))
				.thenExecute(orca::discard)
				.thenWaitUntil(() -> helper.assertTrue(seal.isInWater(), "stays: " + state(seal)))
				.thenSucceed();
	}

	/** Hunger has the last word: it does not starve beside the water. */
	@GameTest(structure = PAD, maxTicks = 65 * SECOND, padding = 32)
	public void itGoesBackInOnceItIsHungry(GameTestHelper helper) {
		LabAnimal seal = seal(helper, new Vec3(12.5, TOP, 12.5));
		heldOrca(helper);
		helper.startSequence()
				.thenIdle(25 * SECOND)
				.thenExecute(() -> helper.assertFalse(seal.isInWater(), "went in: " + state(seal)))
				.thenExecute(() -> seal.drives(0.95, 0, false))
				.thenWaitUntil(() -> helper.assertTrue(seal.isInWater(), "stays: " + state(seal)))
				.thenSucceed();
	}

	private static void stays(GameTestHelper helper, Vec3 at, Vec3 orcaAt) {
		LabAnimal seal = seal(helper, at);
		LabAnimal orca = orca(helper, orcaAt);
		List<String> trace = new ArrayList<>();
		helper.onEachTick(() -> {
			if (trace.isEmpty() || !trace.getLast().endsWith(state(seal))) {
				trace.add(seal.tickCount + " " + seal.needs() + " " + helper.relativeVec(seal.position()) + ", the orca "
						+ seal.distanceTo(orca) + " off, " + state(seal));
			}
			helper.assertFalse(seal.isInWater(), "went in: " + trace);
		});
		helper.runAfterDelay(60 * SECOND, helper::succeed);
	}

	private static String state(LabAnimal seal) {
		return seal.behaviour() + ": " + seal.reason();
	}

	/** Its hunger, which grows fast in the lab, is held until a test makes it hungry. */
	private static LabAnimal seal(GameTestHelper helper, Vec3 at) {
		island(helper);
		LabAnimal seal = animal(helper, Species.GREY_SEAL, at, 0.2);
		helper.onEachTick(() -> {
			if (seal.needs().hunger() < 0.5) {
				seal.drives(0.2, 0, false);
			}
		});
		return seal;
	}

	private static LabAnimal orca(GameTestHelper helper, Vec3 at) {
		return animal(helper, Species.ORCA, at, 0.95);
	}

	/** One that stays off in a corner, too far to be fled from. */
	private static LabAnimal heldOrca(GameTestHelper helper) {
		LabAnimal orca = orca(helper, new Vec3(3, 3, 3));
		Vec3 held = orca.position();
		helper.onEachTick(() -> orca.snapTo(held));
		return orca;
	}

	private static LabAnimal animal(GameTestHelper helper, EntityType<Grazer> species, Vec3 at, double hunger) {
		LabAnimal animal = helper.spawn(species, at);
		animal.automatic("day");
		animal.drives(hunger, 0, false);
		return animal;
	}

	/** An island of 7 by 7 in a pool, level with the water. */
	private static void island(GameTestHelper helper) {
		for (BlockPos pos : BlockPos.betweenClosed(0, 0, 0, PAD_SIZE - 1, TOP - 1, PAD_SIZE - 1)) {
			boolean island = pos.getX() >= FROM && pos.getX() <= TO && pos.getZ() >= FROM && pos.getZ() <= TO;
			boolean edge = pos.getX() == 0 || pos.getX() == PAD_SIZE - 1 || pos.getZ() == 0 || pos.getZ() == PAD_SIZE - 1;
			helper.setBlock(pos, pos.getY() == 0 || edge ? Blocks.STONE : island ? Blocks.GRAVEL : Blocks.WATER);
		}
	}
}
