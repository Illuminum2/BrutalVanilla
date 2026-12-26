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
	/** Its plan's {@code flee.starts}, and the ticks from one think to the next. */
	private static final int FLEES_WITHIN = 10, THINK = 10;
	private static final Vec3 SEAL = new Vec3(17.5, TOP, 12.5);

	/**
	 * The hungry orca's chase is a threat from the 10 blocks of the seal's flee: it flees at its next think, by when the
	 * orca is up to 4 blocks nearer.
	 */
	@GameTest(structure = PAD, maxTicks = 400, padding = 64)
	public void aSealFleesAnOrcaThatComesAtIt(GameTestHelper helper) {
		pool(helper);
		LabAnimal seal = animal(helper, Species.GREY_SEAL, SEAL);
		LabAnimal orca = animal(helper, Species.ORCA, new Vec3(6.5, TOP, 12.5));
		orca.drives(0.9, 0, false);
		var seen = new LinkedHashSet<String>();
		int[] comes = {0};
		helper.onEachTick(() -> {
			seen.add(seal.behaviour() + ": " + seal.reason() + " | " + orca.behaviour());
			if (!seal.behaviour().equals("flee") && (comes[0] > 0
					|| orca.behaviour().equals("hunt") && seal.distanceTo(orca) <= FLEES_WITHIN)) {
				comes[0]++;
				helper.assertTrue(comes[0] <= THINK, "did not flee: " + seen);
			}
		});
		helper.succeedWhen(() -> helper.assertTrue(comes[0] > 0 && seal.behaviour().equals("flee")
				&& seal.getHealth() == seal.getMaxHealth(), "did not flee unhurt: " + seen));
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

	/** Out in the pool, where a polar bear takes nothing: its kind in the tag frightens the seal no more than its diet. */
	@GameTest(structure = PAD, maxTicks = 200, padding = 64)
	public void aSealInDeepWaterStaysCalmNearAFedPolarBear(GameTestHelper helper) {
		pool(helper);
		LabAnimal seal = animal(helper, Species.GREY_SEAL, new Vec3(12.5, TOP, 12.5));
		LabAnimal bear = animal(helper, Species.POLAR_BEAR, new Vec3(12.5, TOP + 1, 3.5));
		// Held there: at the pool's edge the bear could take it.
		Vec3 put = seal.position();
		helper.onEachTick(() -> seal.snapTo(put.x, put.y, put.z));
		staysCalm(helper, seal, bear);
	}

	/** A land animal that no orca takes, a few blocks from the water. */
	@GameTest(structure = PAD, maxTicks = 200, padding = 64)
	public void aDeerOnTheShoreStaysCalmByAFedOrca(GameTestHelper helper) {
		pool(helper);
		LabAnimal deer = animal(helper, Species.RED_DEER, new Vec3(22.5, TOP + 1, 12.5));
		LabAnimal orca = animal(helper, Species.ORCA, SEAL);
		staysCalm(helper, deer, orca);
	}

	/** At the water's edge the orca could snatch it. */
	@GameTest(structure = PAD, maxTicks = 200, padding = 64)
	public void aDeerAtTheWatersEdgeFearsAFedOrca(GameTestHelper helper) {
		pool(helper);
		LabAnimal deer = animal(helper, Species.RED_DEER, new Vec3(20.5, TOP + 1, 12.5));
		LabAnimal orca = animal(helper, Species.ORCA, SEAL.add(-3, 0, 0));
		getsUneasy(helper, deer, orca);
	}

	/** Nor is it safe from one that hunts it, wherever it stands. */
	@GameTest(structure = PAD, maxTicks = 200, padding = 64)
	public void aDeerOnTheShoreFearsTheOrcaThatIsAfterIt(GameTestHelper helper) {
		pool(helper);
		LabAnimal deer = animal(helper, Species.RED_DEER, new Vec3(22.5, TOP + 1, 12.5));
		LabAnimal orca = animal(helper, Species.ORCA, SEAL);
		helper.onEachTick(() -> orca.setTarget(deer));
		getsUneasy(helper, deer, orca);
	}

	private static void getsUneasy(GameTestHelper helper, LabAnimal prey, LabAnimal hunter) {
		hunter.drives(0, 0, false);
		helper.succeedWhen(() -> helper.assertTrue(prey.behaviour().equals("flee") || prey.behaviour().equals("alert"),
				prey.behaviour() + ": " + prey.reason()));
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
