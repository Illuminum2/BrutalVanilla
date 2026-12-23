package brutalvanilla.lab.test;

import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.Species;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * The noise of a splash and of a take-off (#385). An ocelot, which freezes at a noise, hears the splash; a rhino, which
 * lifts its head at any, hears the heron: the ocelot hunts herons, and its prey's noise does not freeze it.
 */
public final class SplashNoiseGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int PAD_SIZE = 25;
	private static final Vec3 START = new Vec3(7.5, 2.0, 12.5);
	/** In the pool, 7 blocks from the start. */
	private static final Vec3 POOL = new Vec3(14.5, 2.0, 12.5);
	private static final String HEARD = "a noise nearby";

	@GameTest(structure = PAD, maxTicks = 300, padding = 32)
	public void aBadgerThatRunsIntoWaterIsHeard(GameTestHelper helper) {
		Grazer ocelot = ocelot(helper);
		Grazer badger = into(helper, 5.8F);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(ocelot.reason().equals(HEARD), ocelot.behaviour() + ": " + ocelot.reason()))
				.thenExecute(() -> helper.assertTrue(badger.isInWater(), "heard before it was in the water"))
				.thenSucceed();
	}

	@GameTest(structure = PAD, maxTicks = 700, padding = 32)
	public void aBadgerThatWadesInIsNot(GameTestHelper helper) {
		Grazer ocelot = ocelot(helper);
		Grazer badger = into(helper, 0.5F);
		helper.onEachTick(() -> helper.assertTrue(!ocelot.reason().equals(HEARD), "heard it wade in"));
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(badger.isInWater(), "not in the water"))
				.thenIdle(20)
				.thenSucceed();
	}

	@GameTest(structure = PAD, maxTicks = 100, padding = 32)
	public void aHeronThatTakesOffIsHeard(GameTestHelper helper) {
		heron(helper, "take_off", rhino -> helper.succeedWhen(() -> helper.assertTrue(rhino.reason().equals(HEARD),
				rhino.behaviour() + ": " + rhino.reason())));
	}

	@GameTest(structure = PAD, maxTicks = 100, padding = 32)
	public void aHeronThatPreensIsNot(GameTestHelper helper) {
		heron(helper, "preen", rhino -> {
			helper.onEachTick(() -> helper.assertTrue(!rhino.reason().equals(HEARD), "heard it preen"));
			helper.runAfterDelay(60, helper::succeed);
		});
	}

	private static void heron(GameTestHelper helper, String clip, Consumer<Grazer> then) {
		Grazer rhino = listener(helper, Species.WHITE_RHINOCEROS);
		Grazer heron = spawn(helper, Species.HERON, START);
		heron.manual();
		helper.runAfterDelay(20, () -> heron.play(clip));
		then.accept(rhino);
	}

	private static Grazer ocelot(GameTestHelper helper) {
		return listener(helper, Species.OCELOT);
	}

	/** An animal at its routine, 4 blocks from the edge of the pool and within 8 of the start. */
	private static Grazer listener(GameTestHelper helper, EntityType<Grazer> species) {
		for (int x = 0; x < PAD_SIZE; x++) {
			for (int z = 0; z < PAD_SIZE; z++) {
				helper.setBlock(x, 1, z, Blocks.GRASS_BLOCK);
			}
		}
		for (int x = 12; x < 17; x++) {
			for (int z = 10; z < 15; z++) {
				helper.setBlock(x, 0, z, Blocks.SAND);
				helper.setBlock(x, 1, z, Blocks.WATER);
			}
		}
		Grazer listener = spawn(helper, species, new Vec3(11.5, 2.0, 17.5));
		listener.automatic("morning");
		return listener;
	}

	/** A badger that goes to the middle of the pool at this speed. */
	private static Grazer into(GameTestHelper helper, float speed) {
		Grazer badger = spawn(helper, Species.BADGER, START);
		badger.manual();
		helper.runAfterDelay(20, () -> badger.move(helper.absoluteVec(POOL), speed));
		return badger;
	}

	private static Grazer spawn(GameTestHelper helper, EntityType<Grazer> species, Vec3 at) {
		return helper.spawnWithNoFreeWill(species, at);
	}
}
