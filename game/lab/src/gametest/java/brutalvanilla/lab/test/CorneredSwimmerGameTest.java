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

/** A crocodile in a pool too small to get away from a hippo in leaves it over a bank, and with none it bites back. */
public final class CorneredSwimmerGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int SECOND = 20, PAD_SIZE = 25, FROM = 9, TO = 15, TOP = 5;

	@GameTest(structure = PAD, maxTicks = 40 * SECOND, padding = 32)
	public void itLeavesByTheBank(GameTestHelper helper) {
		getsOut(helper, new Vec3(10, 4, 10), new Vec3(14, 4, 14));
	}

	@GameTest(structure = PAD, maxTicks = 40 * SECOND, padding = 32)
	public void itLeavesByTheBankBesideTheHippo(GameTestHelper helper) {
		getsOut(helper, new Vec3(12, 4, 14.5), new Vec3(14.5, 4, 11));
	}

	@GameTest(structure = PAD, maxTicks = 60 * SECOND, padding = 32)
	public void itBitesBackBetweenWalls(GameTestHelper helper) {
		bitesBack(helper, new Vec3(10, 4, 10), new Vec3(14, 4, 14));
	}

	@GameTest(structure = PAD, maxTicks = 60 * SECOND, padding = 32)
	public void itBitesBackBetweenWallsBesideTheHippo(GameTestHelper helper) {
		bitesBack(helper, new Vec3(12, 4, 14.5), new Vec3(14.5, 4, 11));
	}

	/** Its hunter climbs out after it and stands on the bank behind it, or beside it. */
	@GameTest(structure = PAD, maxTicks = 60 * SECOND, padding = 32)
	public void itStaysOutWithTheHippoOnTheBank(GameTestHelper helper) {
		staysOut(helper, new Vec3(10, 4, 10), new Vec3(14, 4, 14), 5, 0);
	}

	@GameTest(structure = PAD, maxTicks = 60 * SECOND, padding = 32)
	public void itStaysOutWithTheHippoSoonOnTheBank(GameTestHelper helper) {
		staysOut(helper, new Vec3(12, 4, 14.5), new Vec3(14.5, 4, 11), 2, 0);
	}

	@GameTest(structure = PAD, maxTicks = 60 * SECOND, padding = 32)
	public void itStaysOutWithTheHippoLaterOnTheBank(GameTestHelper helper) {
		staysOut(helper, new Vec3(14, 4, 10), new Vec3(10.5, 4, 13.5), 10, 0);
	}

	@GameTest(structure = PAD, maxTicks = 60 * SECOND, padding = 32)
	public void itStaysOutWithTheHippoAlongTheBank(GameTestHelper helper) {
		staysOut(helper, new Vec3(10, 4, 10), new Vec3(14, 4, 14), 5, 2.5);
	}

	/** Some ticks after the crocodile is out the hippo is put on the bank where that left the pool, or so far along it. */
	private static void staysOut(GameTestHelper helper, Vec3 hippoAt, Vec3 at, int later, double along) {
		pool(helper, TOP);
		LabAnimal crocodile = animal(helper, Species.CROCODILE, at);
		LabAnimal hippo = animal(helper, Species.COMMON_HIPPOPOTAMUS, hippoAt);
		List<String> trace = trace(helper, crocodile, hippo);
		int[] ashore = {0};
		Vec3[] bank = {null};
		helper.onEachTick(() -> {
			if (ashore[0] == 0 && (!crocodile.onGround() || crocodile.isInWater())) {
				return;
			}
			if (++ashore[0] == later) {
				Vec3 now = helper.relativeVec(crocodile.position());
				boolean overX = now.x < FROM || now.x > TO + 1;
				bank[0] = helper.absoluteVec(new Vec3(
						Math.clamp(now.x, FROM - 0.8, TO + 1.8) + (overX ? 0 : along * Math.signum(12.5 - now.x)), TOP,
						Math.clamp(now.z, FROM - 0.8, TO + 1.8) + (overX ? along * Math.signum(12.5 - now.z) : 0)));
			}
			if (bank[0] != null && ashore[0] < 10 * SECOND) {
				hippo.snapTo(bank[0].x, bank[0].y, bank[0].z);
			}
			helper.assertFalse(ashore[0] > later && crocodile.isInWater(), "back in the water after " + ashore[0] + ", "
					+ crocodile.distanceTo(hippo) + " from the hippo: " + trace);
			if (ashore[0] > 10 * SECOND) {
				helper.succeed();
			}
		});
	}

	private static void getsOut(GameTestHelper helper, Vec3 hippoAt, Vec3 at) {
		pool(helper, TOP);
		LabAnimal crocodile = animal(helper, Species.CROCODILE, at);
		LabAnimal hippo = animal(helper, Species.COMMON_HIPPOPOTAMUS, hippoAt);
		List<String> trace = trace(helper, crocodile, hippo);
		helper.succeedWhen(() -> helper.assertTrue(crocodile.onGround() && !crocodile.isInWater()
				&& crocodile.distanceTo(hippo) > 6, "still there: " + trace));
	}

	private static void bitesBack(GameTestHelper helper, Vec3 hippoAt, Vec3 at) {
		pool(helper, TOP + 4);
		LabAnimal crocodile = animal(helper, Species.CROCODILE, at);
		LabAnimal hippo = animal(helper, Species.COMMON_HIPPOPOTAMUS, hippoAt);
		List<String> trace = trace(helper, crocodile, hippo);
		helper.succeedWhen(() -> helper.assertTrue(hippo.getHealth() < hippo.getMaxHealth() && crocodile.isAlive(),
				"did not bite: " + trace));
	}

	private static List<String> trace(GameTestHelper helper, LabAnimal crocodile, LabAnimal hippo) {
		List<String> trace = new ArrayList<>();
		helper.onEachTick(() -> {
			String now = crocodile.behaviour() + ": " + crocodile.reason() + " / " + hippo.behaviour();
			if (trace.isEmpty() || !trace.getLast().endsWith(now)) {
				trace.add(crocodile.tickCount + " " + helper.relativeVec(crocodile.position()) + " "
						+ crocodile.getHealth() + " from " + helper.relativeVec(hippo.position()) + " " + now);
			}
		});
		return trace;
	}

	private static LabAnimal animal(GameTestHelper helper, EntityType<Grazer> species, Vec3 at) {
		LabAnimal animal = helper.spawn(species, at);
		animal.automatic("day");
		animal.drives(0.2, 0, false);
		return animal;
	}

	/** A pool of 7 by 7 in land level with it, or in walls up to there. */
	private static void pool(GameTestHelper helper, int walls) {
		for (BlockPos pos : BlockPos.betweenClosed(0, 0, 0, PAD_SIZE - 1, walls - 1, PAD_SIZE - 1)) {
			boolean pool = pos.getY() > 1 && pos.getX() >= FROM && pos.getX() <= TO && pos.getZ() >= FROM
					&& pos.getZ() <= TO;
			helper.setBlock(pos, !pool ? Blocks.STONE : pos.getY() < TOP ? Blocks.WATER : Blocks.AIR);
		}
	}
}
