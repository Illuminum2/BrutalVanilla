package brutalvanilla.lab.test;

import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.LabAnimal;
import brutalvanilla.lab.Species;
import java.util.LinkedHashSet;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** To prey a hunter is a threat by its hunt, not by its type, in the water as on the ground, each on its own plan. */
public final class WaterHunterSeenGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int PAD_SIZE = 25, POOL_FROM = 5, POOL_TO = 19, TOP = 5;
	private static final Vec3 SEAL = new Vec3(17.5, TOP, 12.5);

	/**
	 * The hungry orca's chase is a threat from its flee's 10 blocks: it comes a few on as the seal reacts, but not to the
	 * third of its range from which a stalk would be seen.
	 */
	@GameTest(structure = PAD, maxTicks = 400, padding = 64)
	public void aSealFleesAnOrcaThatComesAtIt(GameTestHelper helper) {
		pool(helper);
		LabAnimal seal = animal(helper, Species.GREY_SEAL, SEAL);
		LabAnimal orca = animal(helper, Species.ORCA, new Vec3(6.5, TOP, 12.5));
		orca.drives(0.9, 0, false);
		var seen = new LinkedHashSet<String>();
		double[] from = {0};
		helper.onEachTick(() -> {
			seen.add(seal.behaviour() + ": " + seal.reason() + " | " + orca.behaviour());
			if (from[0] == 0 && seal.behaviour().equals("flee")) {
				from[0] = seal.distanceTo(orca);
				helper.assertTrue(orca.behaviour().equals("hunt") && seal.getHealth() == seal.getMaxHealth()
						&& from[0] > 6, "fled at " + from[0] + ": " + seen);
			}
		});
		helper.succeedWhen(() -> helper.assertTrue(from[0] > 0, "did not flee: " + seen));
	}

	/** A fed orca as near as that is no threat to it. */
	@GameTest(structure = PAD, maxTicks = 200, padding = 64)
	public void aSealStaysCalmBesideAFedOrca(GameTestHelper helper) {
		pool(helper);
		LabAnimal seal = animal(helper, Species.GREY_SEAL, SEAL);
		LabAnimal orca = animal(helper, Species.ORCA, SEAL.add(-5, 0, 0));
		staysCalm(helper, seal, orca);
	}

	/** The shark is in the threats tag, but it could take the seal: fed, it is no threat by its type. */
	@GameTest(structure = PAD, maxTicks = 200, padding = 64)
	public void aSealStaysCalmBesideAFedShark(GameTestHelper helper) {
		pool(helper);
		LabAnimal seal = animal(helper, Species.GREY_SEAL, SEAL);
		LabAnimal shark = animal(helper, Species.GREAT_WHITE_SHARK, SEAL.add(-5, 0, 0));
		staysCalm(helper, seal, shark);
	}

	/** Nor is a fed polar bear on the shore, beyond the third of its range from which the seal is wary of a calm one. */
	@GameTest(structure = PAD, maxTicks = 200, padding = 64)
	public void aSealStaysCalmNearAFedPolarBear(GameTestHelper helper) {
		pool(helper);
		LabAnimal seal = animal(helper, Species.GREY_SEAL, new Vec3(22.5, TOP + 1, 17.5));
		LabAnimal bear = animal(helper, Species.POLAR_BEAR, new Vec3(22.5, TOP + 1, 7.5));
		staysCalm(helper, seal, bear);
	}

	private static void staysCalm(GameTestHelper helper, LabAnimal seal, LabAnimal hunter) {
		hunter.drives(0, 0, false);
		helper.startSequence()
				.thenExecuteFor(100, () -> helper.assertFalse(seal.behaviour().equals("flee")
						|| seal.behaviour().equals("alert"), seal.reason()))
				.thenSucceed();
	}

	/** Neither hungry nor tired. */
	private static LabAnimal animal(GameTestHelper helper, EntityType<Grazer> type, Vec3 at) {
		LabAnimal animal = helper.spawnWithNoFreeWill(type, at);
		animal.automatic("day");
		animal.drives(0, 0, false);
		return animal;
	}

	private static void pool(GameTestHelper helper) {
		for (int x = 0; x < PAD_SIZE; x++) {
			for (int z = 0; z < PAD_SIZE; z++) {
				boolean pool = x >= POOL_FROM && x <= POOL_TO && z >= POOL_FROM && z <= POOL_TO;
				for (int y = 1; y <= TOP; y++) {
					helper.setBlock(x, y, z, pool ? Blocks.WATER : Blocks.DIRT);
				}
			}
		}
	}
}
