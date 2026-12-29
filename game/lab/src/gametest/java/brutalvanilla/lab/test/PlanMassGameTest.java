package brutalvanilla.lab.test;

import brutalvanilla.kit.AnimatedMob;
import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.LabAnimal;
import brutalvanilla.lab.LabMod;
import brutalvanilla.lab.Species;
import java.util.Map;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * {@code threat_heavier} between two of our mobs goes by their plans' masses, not by their boxes (#385): the tiger (220 kg)
 * gives way only to what outweighs it. A bear's box alone would make 140 kg, an ostrich's 224.
 */
public final class PlanMassGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int PAD_SIZE = 25;

	@GameTest(structure = PAD, maxTicks = 200, padding = 64)
	public void theTigerGivesWayToAHeavierBear(GameTestHelper helper) {
		Grazer tiger = hitBy(helper, Species.BEAR);
		helper.succeedWhen(() -> helper.assertTrue(tiger.behaviour().equals("flee"),
				tiger.behaviour() + ": " + tiger.reason()));
	}

	@GameTest(structure = PAD, maxTicks = 200, padding = 64)
	public void theTigerDoesNotFleeALighterOstrich(GameTestHelper helper) {
		Grazer tiger = hitBy(helper, Species.COMMON_OSTRICH);
		boolean[] answered = {false};
		helper.onEachTick(() -> {
			helper.assertFalse(tiger.behaviour().equals("flee"), "fled: " + tiger.reason());
			answered[0] |= tiger.behaviour().equals("defend");
		});
		helper.runAfterDelay(100, () -> {
			helper.assertTrue(answered[0], "never answered the hit: " + tiger.behaviour() + ", " + tiger.reason());
			helper.succeed();
		});
	}

	/** A cub weighs 15 kg, so it gives way to the ostrich that a grown tiger answers. */
	@GameTest(structure = PAD, maxTicks = 200, padding = 64)
	public void theTigerCubFleesTheOstrich(GameTestHelper helper) {
		Grazer cub = hitBy(helper, Species.COMMON_OSTRICH, AnimatedMob.YOUNG);
		helper.succeedWhen(() -> helper.assertTrue(cub.behaviour().equals("flee"), cub.behaviour() + ": " + cub.reason()));
	}

	/** The bull, the cow and the calf each weigh what the bison's plan gives their form. */
	@GameTest(structure = PAD, maxTicks = 20, padding = 64)
	public void eachFormWeighsItsOwn(GameTestHelper helper) {
		LabAnimal bison = helper.spawnWithNoFreeWill(LabMod.BISON, new Vec3(12.5, 2, 12.5));
		Map.of("main", 600.0, "female", 400.0, AnimatedMob.YOUNG, 90.0).forEach((form, mass) -> {
			bison.setForm(form);
			helper.assertTrue(mass.equals(bison.kilograms()), form + " weighs " + bison.kilograms() + ", not " + mass);
		});
		helper.succeed();
	}

	/** A rested, fed tiger, hit once by one of these that stands 4 blocks from it. */
	private static Grazer hitBy(GameTestHelper helper, EntityType<Grazer> type) {
		return hitBy(helper, type, AnimatedMob.MAIN);
	}

	private static Grazer hitBy(GameTestHelper helper, EntityType<Grazer> type, String form) {
		for (int x = 0; x < PAD_SIZE; x++) {
			for (int z = 0; z < PAD_SIZE; z++) {
				helper.setBlock(x, 1, z, Blocks.STONE);
			}
		}
		Grazer tiger = helper.spawn(Species.TIGER, new Vec3(12.5, 2, 12.5));
		Grazer other = helper.spawnWithNoFreeWill(type, new Vec3(8.5, 2, 12.5));
		other.manual();
		tiger.setForm(form);
		tiger.automatic("morning");
		helper.runAfterDelay(20, () -> tiger.hurtServer(helper.getLevel(), tiger.damageSources().mobAttack(other), 1));
		return tiger;
	}
}
