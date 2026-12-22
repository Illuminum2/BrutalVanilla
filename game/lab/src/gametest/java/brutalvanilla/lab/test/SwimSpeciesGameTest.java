package brutalvanilla.lab.test;

import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.LabAnimal;
import brutalvanilla.lab.Marks;
import brutalvanilla.lab.Species;
import java.util.TreeSet;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * Swimmers by their own plans (#448) in water 5 blocks deep: diving to food, fishing in bites, fleeing a threat,
 * fleeing with a group.
 */
public final class SwimSpeciesGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int PAD_SIZE = 25;
	/** The pool's bottom layer of water and its surface layer; the middle 15 by 15 blocks of the pad. */
	private static final int BOTTOM = 1, TOP = 5, FROM = 5, TO = 19;
	private static final Vec3 AFLOAT = new Vec3(12.5, TOP, 12.5);

	/** 5 blocks down, where only the block above the wool counts as its food. */
	@GameTest(structure = PAD, maxTicks = 1200, padding = 32)
	public void theTurtleDivesToSeagrass(GameTestHelper helper) {
		pool(helper);
		helper.setBlock(15, BOTTOM - 1, 15, Blocks.WOOL.lime());
		LabAnimal turtle = helper.spawn(Species.GREEN_SEA_TURTLE, AFLOAT);
		turtle.automatic("day");
		var seen = new TreeSet<String>();
		helper.startSequence()
				.thenWaitUntil(() -> {
					seen.add(turtle.behaviour() + ": " + turtle.reason());
					helper.assertTrue(turtle.isHeld() && turtle.behaviour().equals("feed")
							&& helper.getLevel().getBlockState(turtle.blockPosition().below()).is(Blocks.WOOL.lime()),
							"does not feed on the floor: " + seen);
				})
				.thenExecute(() -> helper.assertTrue(turtle.getHealth() == turtle.getMaxHealth(), "was hurt: " + seen))
				.thenSucceed();
	}

	@GameTest(structure = PAD, maxTicks = 1200, padding = 32)
	public void theOrcaFishesInBites(GameTestHelper helper) {
		fishesInBites(helper, Species.ORCA);
	}

	@GameTest(structure = PAD, maxTicks = 1200, padding = 32)
	public void theGreatWhiteSharkFishesInBites(GameTestHelper helper) {
		fishesInBites(helper, Species.GREAT_WHITE_SHARK);
	}

	/** Its bite has no loop to hold: it plays it again and again among its fish until it is no longer hungry. */
	private static void fishesInBites(GameTestHelper helper, EntityType<Grazer> species) {
		pool(helper);
		for (int x = 13; x <= TO; x++) {
			for (int z = 13; z <= TO; z++) {
				helper.setBlock(x, BOTTOM - 1, z, Blocks.WOOL.lightBlue());
			}
		}
		LabAnimal hunter = helper.spawn(species, new Vec3(9.5, TOP, 9.5));
		hunter.automatic("day");
		var seen = new TreeSet<String>();
		int[] bites = {0};
		boolean[] biting = {false};
		helper.onEachTick(() -> {
			boolean bite = hunter.action() != null;
			if (bite && !biting[0]) {
				bites[0]++;
				helper.assertTrue(hunter.action().name().equals("attack") && Marks.SITE.food(helper.getLevel(),
						hunter.blockPosition()).contains("water_catch"), "bites away from its fish: " + seen);
			}
			biting[0] = bite;
			seen.add(hunter.behaviour() + ": " + hunter.reason());
		});
		helper.succeedWhen(() -> {
			helper.assertTrue(bites[0] >= 3, bites[0] + " bites: " + seen);
			helper.assertTrue(!biting[0] && hunter.needs().hunger() < 0.3, "still hungry: " + hunter.needs() + seen);
			helper.assertTrue(hunter.getHealth() == hunter.getMaxHealth(), "was hurt: " + seen);
		});
	}

	/** Its own plan's alert at 12 blocks and flee at 10. */
	@GameTest(structure = PAD, maxTicks = 600, padding = 32)
	public void theTurtleFleesAWolfOnTheShore(GameTestHelper helper) {
		pool(helper);
		LabAnimal turtle = helper.spawn(Species.GREEN_SEA_TURTLE, AFLOAT);
		turtle.automatic("morning");
		var wolf = helper.spawnWithNoFreeWill(EntityTypes.WOLF, new Vec3(12.5, TOP + 1, TO + 1.5));
		double from = turtle.distanceTo(wolf);
		var seen = new TreeSet<String>();
		helper.startSequence()
				.thenWaitUntil(() -> {
					seen.add(turtle.behaviour() + ": " + turtle.reason());
					helper.assertTrue(turtle.behaviour().equals("flee") && turtle.distanceTo(wolf) > from + 2,
							"did not get away: " + seen);
				})
				.thenSucceed();
	}

	/** A wolf within one seal's flee distance only: the other, beyond its own, flees because it sees the first one flee. */
	@GameTest(structure = PAD, maxTicks = 600, padding = 32)
	public void aSealFleesWithItsGroup(GameTestHelper helper) {
		pool(helper);
		LabAnimal near = helper.spawn(Species.GREY_SEAL, new Vec3(9.5, TOP, 15.5));
		LabAnimal far = helper.spawn(Species.GREY_SEAL, new Vec3(12.5, TOP, 7.5));
		near.automatic("morning");
		far.automatic("morning");
		var wolf = helper.spawnWithNoFreeWill(EntityTypes.WOLF, new Vec3(12.5, TOP + 1, TO + 1.5));
		var seen = new TreeSet<String>();
		boolean[] own = {false};
		helper.onEachTick(() -> own[0] |= far.distanceTo(wolf) <= 10 && !far.behaviour().equals("flee"));
		helper.startSequence()
				.thenWaitUntil(() -> {
					seen.add("near " + near.behaviour() + ": " + near.reason());
					seen.add("far " + far.behaviour() + ": " + far.reason());
					helper.assertTrue(far.behaviour().equals("flee"), "does not flee: " + seen);
				})
				.thenExecute(() -> {
					helper.assertFalse(own[0], "came within its own flee distance first: " + seen);
					helper.assertTrue(far.reason().contains("member fleeing"), "fled something else: " + seen);
				})
				.thenSucceed();
	}

	private static void pool(GameTestHelper helper) {
		for (int x = 0; x < PAD_SIZE; x++) {
			for (int z = 0; z < PAD_SIZE; z++) {
				boolean pool = x >= FROM && x <= TO && z >= FROM && z <= TO;
				for (int y = BOTTOM - 1; y <= TOP; y++) {
					helper.setBlock(x, y, z, pool && y >= BOTTOM ? Blocks.WATER : Blocks.DIRT);
				}
			}
		}
	}
}
