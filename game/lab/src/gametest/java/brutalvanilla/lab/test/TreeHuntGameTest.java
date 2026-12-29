package brutalvanilla.lab.test;

import brutalvanilla.lab.LabAnimal;
import brutalvanilla.lab.Species;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.phys.Vec3;

/** A hunt that goes up a tree: after prey on the trunk, not out on thin branches, and down again. */
public final class TreeHuntGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int PAD_SIZE = 25, SECOND = 20;
	private static final int GRASS = 1, FOOT = 2, LOGS = 5;
	/** The columns of two trunks whose crowns meet, and how far each crown reaches. */
	private static final int TRUNK = 6, NEXT = 15, ROW = 12, REACHES = 4;
	private static final int ON_TOP = FOOT + LOGS;
	/** Blocks one animal may read in a tick, as in {@link PlaceCostGameTest}. */
	private static final int MOST_READS = 2500;

	@GameTest(structure = PAD, maxTicks = 900, padding = 32)
	public void theOcelotTakesPreyOnItsTrunk(GameTestHelper helper) {
		takesPreyOnItsTrunk(helper, Species.OCELOT);
	}

	@GameTest(structure = PAD, maxTicks = 900, padding = 32)
	public void theDomesticCatTakesPreyOnItsTrunk(GameTestHelper helper) {
		takesPreyOnItsTrunk(helper, Species.DOMESTIC_CAT);
	}

	/** Its prey goes up the bark as it hunts, and holds on there: it climbs after it, strikes and comes down unhurt. */
	private static void takesPreyOnItsTrunk(GameTestHelper helper, EntityType<? extends LabAnimal> type) {
		crowns(helper, TRUNK);
		LabAnimal prey = helper.spawnWithNoFreeWill(Species.RED_SQUIRREL, new Vec3(TRUNK + 2.5, FOOT, ROW + 0.5));
		prey.manual();
		var seen = new LinkedHashSet<String>();
		LabAnimal cat = hunter(helper, type, new Vec3(TRUNK + 9.5, FOOT, ROW + 0.5), seen);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(cat.behaviour().equals("hunt"), "does not hunt: " + seen))
				.thenExecute(() -> {
					prey.setNoGravity(true);
					Vec3 bark = helper.absoluteVec(new Vec3(TRUNK + 1.3, FOOT + 3, ROW + 0.5));
					prey.setPos(bark);
					// Without a hold of its own the first blow would send it floating off.
					helper.onEachTick(() -> {
						if (prey.isAlive()) {
							prey.setDeltaMovement(Vec3.ZERO);
							prey.setPos(bark);
						}
					});
				})
				.thenWaitUntil(() -> helper.assertFalse(prey.isAlive(), "does not take it, with "
						+ prey.getHealth() + " left at " + helper.relativeVec(prey.position()) + " and the cat at "
						+ helper.relativeVec(cat.position()) + ": " + seen))
				.thenExecute(() -> helper.assertTrue(cat.isNoGravity(), "took it from the ground: " + seen))
				.thenWaitUntil(() -> isDown(helper, cat, seen))
				.thenSucceed();
	}

	/** Its prey sits at the end of the branches, which do not carry a cat: after a while it gives up and comes down unhurt. */
	@GameTest(structure = PAD, maxTicks = 1200, padding = 32)
	public void theOcelotGivesUpPreyOnThinBranches(GameTestHelper helper) {
		crowns(helper, TRUNK);
		LabAnimal prey = helper.spawnWithNoFreeWill(Species.RED_SQUIRREL, new Vec3(TRUNK + 2.5, FOOT, ROW + 0.5));
		prey.manual();
		var seen = new LinkedHashSet<String>();
		LabAnimal cat = hunter(helper, Species.OCELOT, new Vec3(TRUNK + 9.5, FOOT, ROW + 0.5), seen);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(cat.behaviour().equals("hunt"), "does not hunt: " + seen))
				.thenExecute(() -> prey.setPos(helper.absoluteVec(new Vec3(TRUNK + REACHES + 0.5, ON_TOP, ROW + 0.5))))
				.thenWaitUntil(() -> helper.assertTrue(cat.getY() >= helper.absoluteVec(new Vec3(0, ON_TOP, 0)).y,
						"does not get up to the crown: " + seen))
				.thenWaitUntil(() -> {
					keepsToTheWood(helper, cat, seen);
					isDown(helper, cat, seen);
				})
				.thenExecute(() -> helper.assertTrue(prey.isAlive(), "took it: " + seen))
				.thenSucceed();
	}

	/** Up a trunk that takes it longer than it waits for prey out of its reach: it waits as long once it is up there. */
	@GameTest(structure = PAD, maxTicks = 1200, padding = 32)
	public void theOcelotWaitsAtTheTopOfAHighTrunk(GameTestHelper helper) {
		crowns(helper);
		int high = 9;
		for (int y = 0; y < high; y++) {
			helper.setBlock(TRUNK, FOOT + y, ROW, Blocks.OAK_LOG);
		}
		int perch = FOOT + high + 5;
		helper.setBlock(TRUNK, perch - 1, ROW, Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true));
		LabAnimal prey = helper.spawnWithNoFreeWill(Species.RED_SQUIRREL, new Vec3(TRUNK + 2.5, FOOT, ROW + 0.5));
		prey.manual();
		var seen = new LinkedHashSet<String>();
		// With the climb counted, its short chase would end below the top.
		LabAnimal cat = hunter(helper, Species.OCELOT, new Vec3(TRUNK + 9.5, FOOT, ROW + 0.5), seen);
		double top = helper.absoluteVec(new Vec3(0, FOOT + high, 0)).y;
		int[] began = {-1}, arrived = {-1};
		helper.onEachTick(() -> {
			began[0] = began[0] < 0 && cat.isNoGravity() ? cat.tickCount : began[0];
			arrived[0] = arrived[0] < 0 && cat.getY() >= top ? cat.tickCount : arrived[0];
		});
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(cat.behaviour().equals("hunt"), "does not hunt: " + seen))
				.thenExecute(() -> prey.setPos(helper.absoluteVec(new Vec3(TRUNK + 0.5, perch, ROW + 0.5))))
				.thenWaitUntil(() -> helper.assertTrue(arrived[0] >= 0, "does not get up: " + seen))
				.thenWaitUntil(() -> helper.assertTrue(cat.reason().equals("down from its hunt"),
						"does not give up: " + seen))
				.thenExecute(() -> {
					int climbed = arrived[0] - began[0], waited = cat.tickCount - arrived[0];
					helper.assertTrue(climbed > 3 * SECOND, "was up in " + climbed + " ticks, which proves nothing");
					helper.assertTrue(waited >= 3 * SECOND && waited <= 5 * SECOND, "gave up after " + waited + " ticks: " + seen);
				})
				.thenWaitUntil(() -> isDown(helper, cat, seen))
				.thenSucceed();
	}

	/** Chased by a cat, the squirrel runs out over the leaves and across to the next tree; the cat stays behind. */
	@GameTest(structure = PAD, maxTicks = 1600, padding = 32)
	public void theSquirrelEscapesIntoTheNextTree(GameTestHelper helper) {
		crowns(helper, TRUNK, NEXT);
		LabAnimal squirrel = helper.spawn(Species.RED_SQUIRREL, new Vec3(TRUNK + 0.5, FOOT, ROW + 1.5));
		squirrel.automatic("morning");
		var seen = new LinkedHashSet<String>();
		var did = new LinkedHashSet<String>();
		LabAnimal cat = hunter(helper, Species.DOMESTIC_CAT, new Vec3(TRUNK + 0.5, FOOT, 1.5), seen);
		TickCost squirrels = TickCost.watch(squirrel), cats = TickCost.watch(cat);
		var harms = new LinkedHashSet<String>();
		helper.onEachTick(() -> {
			did.add(squirrel.behaviour() + ": " + squirrel.reason());
			keepsToTheWood(helper, cat, seen);
			// The cat may get a bite in at the trunk; its climbs and leaps must not hurt it.
			var harm = squirrel.getLastDamageSource();
			if (harm != null) {
				harms.add((harm.getEntity() == cat ? "the cat's " : "") + harm.getMsgId() + " while " + squirrel.reason());
				helper.assertTrue(harm.getEntity() == cat, "was hurt: " + harms + did);
			}
		});
		double border = helper.absoluteVec(new Vec3(TRUNK + REACHES + 1, 0, 0)).x;
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(cat.isNoGravity(), "does not climb after it: " + seen + did))
				.thenWaitUntil(() -> helper.assertTrue(squirrel.getX() > border && squirrel.getY() > cat.getY() - 6
						&& !squirrel.isNoGravity(), "not in the next tree: " + did + seen))
				.thenWaitUntil(() -> isDown(helper, cat, seen))
				.thenExecute(() -> {
					helper.assertTrue(squirrel.isAlive(), "was taken: " + harms + did);
					TickCost.forget(List.of(squirrel, cat));
					helper.assertTrue(Math.max(squirrels.mostReads, cats.mostReads) <= MOST_READS,
							"read in one tick: the squirrel " + squirrels.mostReads + " blocks, the cat " + cats.mostReads);
				})
				.thenSucceed();
	}

	/** A wood of one closed crown with cats after squirrels in it: none of them reads many blocks in one tick. */
	@GameTest(structure = PAD, maxTicks = 65 * SECOND, padding = 48, skyAccess = true)
	public void aHuntThroughAWoodIsCheap(GameTestHelper helper) {
		Walls.open(helper);
		int side = 40;
		for (int x = -side / 2; x < side; x++) {
			for (int z = -side / 2; z < side; z++) {
				helper.setBlock(x, GRASS, z, Blocks.GRASS_BLOCK);
				boolean trunk = Math.floorMod(x, 6) == 0 && Math.floorMod(z, 6) == 0;
				for (int y = 0; y < LOGS; y++) {
					if (trunk || y > 2) {
						helper.setBlock(x, FOOT + y, z, trunk ? Blocks.OAK_LOG.defaultBlockState()
								: Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true));
					}
				}
			}
		}
		List<LabAnimal> all = new ArrayList<>();
		List<TickCost> costs = new ArrayList<>();
		boolean[] climbed = {false};
		for (int i = 0; i < 10; i++) {
			Vec3 at = new Vec3(i % 5 * 9 - 12.5, FOOT, i / 5 * 18 + 2.5);
			LabAnimal squirrel = helper.spawn(Species.RED_SQUIRREL, at);
			squirrel.automatic("day", i);
			LabAnimal cat = helper.spawn(i % 2 == 0 ? Species.OCELOT : Species.DOMESTIC_CAT, at.add(4, 0, 0));
			cat.automatic("day", i);
			all.addAll(List.of(squirrel, cat));
		}
		all.forEach(one -> costs.add(TickCost.watch(one)));
		helper.onEachTick(() -> {
			for (int i = 0; i < all.size(); i++) {
				LabAnimal one = all.get(i);
				if (!one.isAlive()) {
					continue;
				}
				one.drives(0.9, 0, false);
				climbed[0] |= i % 2 == 1 && one.isNoGravity();
			}
		});
		helper.runAfterDelay(60 * SECOND, () -> {
			TickCost.forget(all);
			helper.assertTrue(climbed[0], "no cat climbed");
			List<Integer> most = costs.stream().map(cost -> cost.mostReads).toList();
			helper.assertTrue(Collections.max(most) <= MOST_READS, "blocks read in one tick, squirrel and cat in turn: " + most);
			helper.succeed();
		});
	}

	private static LabAnimal hunter(GameTestHelper helper, EntityType<? extends LabAnimal> type, Vec3 at,
			LinkedHashSet<String> seen) {
		LabAnimal cat = helper.spawn(type, at);
		cat.automatic("day");
		helper.onEachTick(() -> {
			cat.drives(0.9, 0, false);
			seen.add(cat.behaviour() + ": " + cat.reason());
		});
		return cat;
	}

	private static void isDown(GameTestHelper helper, LabAnimal cat, LinkedHashSet<String> seen) {
		helper.assertTrue(cat.getY() == helper.absoluteVec(new Vec3(0, FOOT, 0)).y && cat.onGround() && !cat.isNoGravity(),
				"does not come down: " + seen);
		helper.assertTrue(cat.getHealth() == cat.getMaxHealth(), "was hurt: " + seen);
	}

	/** On the top of the crown a cat stays right by a trunk. */
	private static void keepsToTheWood(GameTestHelper helper, LabAnimal cat, LinkedHashSet<String> seen) {
		Vec3 at = helper.relativeVec(cat.position());
		helper.assertTrue(at.y < ON_TOP || Math.abs(at.x - TRUNK - 0.5) <= 2 && Math.abs(at.z - ROW - 0.5) <= 2,
				"went out on thin branches, at " + at + ": " + seen);
	}

	/** Trees in a row, each trunk with a flat crown whose top is level with its own. */
	private static void crowns(GameTestHelper helper, int... trunks) {
		for (int x = 0; x < PAD_SIZE; x++) {
			for (int z = 0; z < PAD_SIZE; z++) {
				helper.setBlock(x, GRASS, z, Blocks.GRASS_BLOCK);
			}
		}
		for (int trunk : trunks) {
			for (int dx = -REACHES; dx <= REACHES; dx++) {
				for (int dz = -REACHES; dz <= REACHES; dz++) {
					helper.setBlock(trunk + dx, ON_TOP - 1, ROW + dz,
							Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true));
				}
			}
			for (int y = 0; y < LOGS; y++) {
				helper.setBlock(trunk, FOOT + y, ROW, Blocks.OAK_LOG);
			}
		}
	}
}
