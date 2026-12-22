package brutalvanilla.lab.test;

import brutalvanilla.kit.AnimalRoutine;
import brutalvanilla.kit.AnimalRoutines;
import brutalvanilla.kit.GroundSite;
import brutalvanilla.kit.NeedRates;
import brutalvanilla.kit.Needs;
import brutalvanilla.lab.LabAnimal;
import brutalvanilla.lab.Species;
import brutalvanilla.lab.gen.BrownThroatedSlothClimb;
import brutalvanilla.lab.gen.CattlePlan;
import brutalvanilla.lab.gen.CommonPipistrelleFlit;
import brutalvanilla.lab.gen.GriffonVultureFlight;
import brutalvanilla.lab.gen.PlatypusSwim;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.phys.Vec3;

/** Each driver's animal gets hungry and tired at its world's rates, and at the lab's where a world names none (#385). */
public final class NeedRatesGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final Vec3 CENTRE = new Vec3(12.5, 2.0, 12.5);
	private static final AnimalRoutines.World LAB = new AnimalRoutines.World(GroundSite.GRASS, other -> null, (animal, place) -> null);

	@GameTest(structure = PAD, padding = 32)
	public void aWorldWithoutRatesHasTheLabs(GameTestHelper helper) {
		eachDriverGrowsBy(helper, LAB, 1.0 / 1200, 1.0 / 12000);
	}

	@GameTest(structure = PAD, padding = 32)
	public void aWorldSetsItsRates(GameTestHelper helper) {
		eachDriverGrowsBy(helper, new AnimalRoutines.World(LAB.site(), LAB.prey(), LAB.season(), new NeedRates(500, 200)),
				1.0 / 500, 1.0 / 200);
	}

	private static void eachDriverGrowsBy(GameTestHelper helper, AnimalRoutines.World world, double hunger, double tired) {
		growsBy(helper, Species.CATTLE, AnimalRoutines.ground(world, CattlePlan.PLAN), hunger, tired);
		growsBy(helper, Species.PLATYPUS, AnimalRoutines.swim(world, PlatypusSwim.SWIM, PlatypusSwim.SWIM_WINDOW,
				PlatypusSwim.SWIM_SPEED, PlatypusSwim.SWIM_THREATS), hunger, tired);
		growsBy(helper, Species.GRIFFON_VULTURE, AnimalRoutines.flight(world, GriffonVultureFlight.PLAN), hunger, tired);
		growsBy(helper, Species.COMMON_PIPISTRELLE, AnimalRoutines.flit(world, CommonPipistrelleFlit.PLAN), hunger, tired);
		growsBy(helper, Species.BROWN_THROATED_SLOTH, AnimalRoutines.climb(world, BrownThroatedSlothClimb.ROUTINE), hunger, tired);
		helper.succeed();
	}

	/** From neither hungry nor tired, over one tick. */
	private static void growsBy(GameTestHelper helper, EntityType<? extends LabAnimal> type, AnimalRoutine.Factory routines,
			double hunger, double tired) {
		LabAnimal animal = helper.spawnWithNoFreeWill(type, CENTRE);
		animal.manual();
		AnimalRoutine routine = routines.create(animal, 1);
		routine.drives(0, 0, false);
		routine.tick(LabAnimal.DAY);
		Needs needs = routine.needs();
		helper.assertTrue(Math.abs(needs.hunger() - hunger) < 1e-9 && Math.abs(needs.tired() - tired) < 1e-9,
				type + " after a tick: " + needs);
		animal.discard();
	}
}
