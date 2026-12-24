package brutalvanilla.lab.test;

import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.LabAnimal;
import brutalvanilla.lab.Species;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.phys.Vec3;

/**
 * A strike meets the prey's side, whatever the length of the two: a long hunter strikes from further off than a short
 * one, and eats what lies before its mouth and not beneath its body. The zebra and the rabbit are held still by the lab.
 */
public final class StrikeReachGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int SECOND = 20;
	/** Blocks from the middle of a crocodile and of a sand cat to what their jaws reach (the generated {@code striking}). */
	private static final double CROCODILE = 1.76, SAND_CAT = 0.56;
	/** Blocks the jaws may be short of the side or in it as the strike begins: one step of the hunter, and its bite. */
	private static final double OFF = 0.55;
	/** Half a zebra's and a rabbit's width, turned with their side to the hunter. */
	private static final double ZEBRA = Species.PLAINS_ZEBRA.getWidth() / 2, RABBIT = Species.EUROPEAN_RABBIT.getWidth() / 2;

	@GameTest(structure = PAD, maxTicks = 60 * SECOND, padding = 32)
	public void aCrocodileBitesAZebrasSide(GameTestHelper helper) {
		CrocodileGameTest.pool(helper);
		strikes(helper, Species.CROCODILE, CrocodileGameTest.IN_POOL, Species.PLAINS_ZEBRA, CrocodileGameTest.AT_THE_EDGE,
				CROCODILE + ZEBRA);
	}

	@GameTest(structure = PAD, maxTicks = 60 * SECOND, padding = 32)
	public void aSandCatBitesARabbitsSide(GameTestHelper helper) {
		strikes(helper, Species.SAND_CAT, new Vec3(6.5, 1, 12.5), Species.EUROPEAN_RABBIT, new Vec3(14.5, 1, 12.5),
				SAND_CAT + RABBIT);
	}

	/** Its hunter comes from the west, the prey looks south. */
	private static void strikes(GameTestHelper helper, EntityType<Grazer> hunts, Vec3 from, EntityType<Grazer> hunted, Vec3 at,
			double side) {
		LabAnimal prey = helper.spawn(hunted, at);
		prey.manual();
		LabAnimal hunter = helper.spawn(hunts, from);
		hunter.automatic("day");
		List<Double> strikes = new ArrayList<>();
		helper.onEachTick(() -> {
			prey.setYRot(0);
			prey.setYBodyRot(0);
			if (strikes.isEmpty() && hunter.behaviour().equals("hunt") && hunter.action() != null
					&& hunter.action().name().equals("attack")) {
				strikes.add(hunter.position().subtract(prey.position()).horizontalDistance());
			}
		});
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(!strikes.isEmpty(), "no strike: " + hunter.reason()))
				.thenExecute(() -> helper.assertTrue(Math.abs(strikes.getFirst() - side) <= OFF,
						"struck from " + strikes.getFirst() + " blocks, its jaws meet the side at " + side))
				.thenSucceed();
	}
}
