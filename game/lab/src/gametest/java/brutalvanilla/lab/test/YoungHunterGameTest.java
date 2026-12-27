package brutalvanilla.lab.test;

import brutalvanilla.kit.AnimatedMob;
import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.Species;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Young hunters by their own plans: they leave grown prey, hunt what fits their weight and eat from their group's kill. */
public final class YoungHunterGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int PAD_SIZE = 25, SECOND = 20;
	/** Farther than a hunter sees prey, or it goes for the prey of the test beside. */
	private static final int PADDING = 60;
	private static final Vec3 MIDDLE = new Vec3(12.5, 2, 12.5);

	@GameTest(structure = PAD, maxTicks = 40 * SECOND, padding = PADDING, skyAccess = true)
	public void aWolfPupLeavesAGrownDeer(GameTestHelper helper) {
		leaves(helper, Species.GREY_WOLF, Species.RED_DEER, 0);
	}

	@GameTest(structure = PAD, maxTicks = 40 * SECOND, padding = PADDING, skyAccess = true)
	public void aWolfPupBesideAGrownDeerLeavesIt(GameTestHelper helper) {
		leaves(helper, Species.GREY_WOLF, Species.RED_DEER, 7);
	}

	@GameTest(structure = PAD, maxTicks = 40 * SECOND, padding = PADDING, skyAccess = true)
	public void aLionCubLeavesAGrownZebra(GameTestHelper helper) {
		leaves(helper, Species.LION, Species.PLAINS_ZEBRA, 0);
	}

	@GameTest(structure = PAD, maxTicks = 40 * SECOND, padding = PADDING, skyAccess = true)
	public void aLionCubBesideAGrownZebraLeavesIt(GameTestHelper helper) {
		leaves(helper, Species.LION, Species.PLAINS_ZEBRA, 7);
	}

	@GameTest(structure = PAD, maxTicks = 60 * SECOND, padding = PADDING, skyAccess = true)
	public void aWolfPupHuntsAMarmot(GameTestHelper helper) {
		meadow(helper);
		Grazer pup = hungry(helper, Species.GREY_WOLF, AnimatedMob.YOUNG, new Vec3(4.5, 2, 12.5));
		Grazer marmot = still(helper, Species.ALPINE_MARMOT, MIDDLE);
		helper.succeedWhen(() -> helper.assertTrue(marmot.isDeadOrDying(), "the marmot lives: " + pup.reason()));
	}

	@GameTest(structure = PAD, maxTicks = 90 * SECOND, padding = PADDING, skyAccess = true)
	public void aPupEatsFromItsParentsKill(GameTestHelper helper) {
		eatsWithIts(helper, Species.GREY_WOLF, Species.RED_DEER, new Vec3(2.5, 2, 9.5));
	}

	@GameTest(structure = PAD, maxTicks = 90 * SECOND, padding = PADDING, skyAccess = true)
	public void aPupAcrossTheKillEatsFromIt(GameTestHelper helper) {
		eatsWithIts(helper, Species.GREY_WOLF, Species.RED_DEER, new Vec3(22.5, 2, 20.5));
	}

	@GameTest(structure = PAD, maxTicks = 90 * SECOND, padding = PADDING, skyAccess = true)
	public void aCubEatsFromItsParentsKill(GameTestHelper helper) {
		eatsWithIts(helper, Species.LION, Species.PLAINS_ZEBRA, new Vec3(2.5, 2, 9.5));
	}

	private static void leaves(GameTestHelper helper, EntityType<Grazer> hunts, EntityType<Grazer> prey, double nearer) {
		meadow(helper);
		Grazer cub = hungry(helper, hunts, AnimatedMob.YOUNG, new Vec3(1.5 + nearer, 2, 12.5));
		Grazer grown = still(helper, prey, new Vec3(13.5, 2, 12.5));
		helper.startSequence()
				.thenExecuteFor(30 * SECOND, () -> {
					helper.assertTrue(cub.getTarget() != grown, "hunts the grown one: " + cub.reason());
					helper.assertTrue(grown.getHealth() == grown.getMaxHealth(), "hurt the grown one: " + cub.reason());
				})
				.thenSucceed();
	}

	private static void eatsWithIts(GameTestHelper helper, EntityType<Grazer> hunts, EntityType<Grazer> prey, Vec3 from) {
		meadow(helper);
		Grazer parent = hungry(helper, hunts, AnimatedMob.MAIN, new Vec3(3.5, 2, 12.5));
		Grazer cub = hungry(helper, hunts, AnimatedMob.YOUNG, from);
		Grazer killed = still(helper, prey, MIDDLE);
		killed.setHealth(1);
		List<String> trace = new ArrayList<>();
		helper.onEachTick(() -> {
			String now = cub.behaviour() + ": " + cub.reason();
			if (trace.isEmpty() || !trace.getLast().endsWith(now)) {
				trace.add(cub.tickCount + " " + now);
			}
			helper.assertTrue(cub.getTarget() != killed, "the cub hunts the grown one: " + trace);
		});
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(killed.isDeadOrDying(), "not killed: " + parent.reason()))
				.thenWaitUntil(() -> helper.assertTrue(cub.behaviour().equals("eat_kill") && cub.action() != null,
						"does not eat: " + trace))
				.thenWaitUntil(() -> helper.assertTrue(cub.needs().hunger() < 0.4, "not half fed: " + cub.needs().hunger() + trace))
				.thenSucceed();
	}

	private static void meadow(GameTestHelper helper) {
		Walls.open(helper);
		for (int x = 0; x < PAD_SIZE; x++) {
			for (int z = 0; z < PAD_SIZE; z++) {
				helper.setBlock(x, 1, z, Blocks.GRASS_BLOCK);
			}
		}
	}

	private static Grazer hungry(GameTestHelper helper, EntityType<Grazer> type, String form, Vec3 at) {
		Grazer mob = helper.spawnWithNoFreeWill(type, at);
		CombatStats.apply(mob);
		mob.setForm(form);
		mob.automatic("day");
		mob.drives(0.9, 0.1, false);
		return mob;
	}

	private static Grazer still(GameTestHelper helper, EntityType<Grazer> type, Vec3 at) {
		Grazer mob = helper.spawnWithNoFreeWill(type, at);
		mob.manual();
		mob.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0);
		return mob;
	}
}
