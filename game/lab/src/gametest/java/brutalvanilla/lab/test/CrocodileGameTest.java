package brutalvanilla.lab.test;

import brutalvanilla.lab.LabAnimal;
import brutalvanilla.lab.Species;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.phys.Vec3;

/**
 * The crocodile by its own plan (#450, #448): its only food is what it kills from the water. A zebra, held still by the
 * lab, stands at the water's edge on a shelf half a block deep against a wall; the crocodile floats in the pool, 5
 * blocks deep, 7 blocks off.
 *
 * <p>Every animal of the lab has the bison's 40 health and 6 attack damage. At the crocodile's attack of 1.6 s, seven
 * bites outlast its hunt of 3 to 8 s, so the zebra here is one already down to a single bite's health.
 */
public final class CrocodileGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int PAD_SIZE = 25;
	private static final int SECOND = 20;
	/** The pool's bottom layer of water and its surface layer; the middle 15 by 15 blocks of the pad. */
	private static final int BOTTOM = 1, TOP = 5, FROM = 5, TO = 19;
	private static final Vec3 IN_POOL = new Vec3(TO - 7.5, TOP, 12.5);
	private static final Vec3 AT_THE_EDGE = new Vec3(TO + 0.5, TOP + 0.5, 12.5);
	/** A zebra's health that the lab's one bite of 6 ends. */
	private static final float ONE_BITE = 6.0F;
	/** Its alert's {@code threat_within} in blocks and {@code threat_gone} in ticks. */
	private static final int ALERT = 8, GONE = 10 * SECOND;

	/** Hungry: it swims at the zebra, kills it, rolls it in the water and eats until it is fed. */
	@GameTest(structure = PAD, maxTicks = 2400, padding = 32)
	public void itTakesAZebraAtTheEdgeRollsItAndEats(GameTestHelper helper) {
		pool(helper);
		LabAnimal zebra = helper.spawn(Species.PLAINS_ZEBRA, AT_THE_EDGE);
		zebra.manual();
		zebra.setHealth(ONE_BITE);
		LabAnimal crocodile = helper.spawn(Species.CROCODILE, IN_POOL);
		crocodile.automatic("day");
		List<String> trace = trace(helper, crocodile);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(!zebra.isAlive(),
						"not killed, health " + zebra.getHealth() + ": " + trace))
				.thenExecute(() -> {
					helper.assertTrue(zebra.getLastHurtByMob() == crocodile, "killed by something else");
					helper.assertTrue(said(trace, "hunt: hungry, plains_zebra in reach"), "did not hunt: " + trace);
				})
				.thenWaitUntil(() -> helper.assertTrue(said(trace, "death_roll: rolls its kill"), "no roll: " + trace))
				.thenWaitUntil(() -> helper.assertTrue(crocodile.isHeld() && crocodile.behaviour().equals("eat_kill")
						&& crocodile.action().name().equals("eat_ground"), "not eating: " + trace))
				.thenWaitUntil(() -> helper.assertTrue(crocodile.needs().hunger() < 0.05
						&& !crocodile.behaviour().equals("eat_kill"), "not fed: " + crocodile.needs() + ", " + trace))
				.thenExecute(() -> helper.assertTrue(crocodile.isInWater(), "left the water: " + trace))
				.thenSucceed();
	}

	/** Fed, it leaves the zebra alone and goes on with its own routine. */
	@GameTest(structure = PAD, maxTicks = 400, padding = 32)
	public void fedItLeavesTheZebra(GameTestHelper helper) {
		pool(helper);
		LabAnimal zebra = helper.spawn(Species.PLAINS_ZEBRA, AT_THE_EDGE);
		zebra.manual();
		LabAnimal crocodile = helper.spawn(Species.CROCODILE, IN_POOL);
		crocodile.automatic("morning");
		List<String> trace = trace(helper, crocodile);
		helper.onEachTick(() -> helper.assertFalse(crocodile.behaviour().equals("hunt"), "hunted: " + trace));
		helper.startSequence()
				.thenIdle(10 * SECOND)
				.thenExecute(() -> helper.assertTrue(zebra.getHealth() == zebra.getMaxHealth(), "hurt: " + trace))
				.thenSucceed();
	}

	/**
	 * Asleep on its bank at night and hit: it stays up until the wolf was out of its alert's 8 blocks for the 10 s of
	 * its {@code threat_gone} (#385), and sleeps again after.
	 */
	@GameTest(structure = PAD, maxTicks = 3000, padding = 32)
	public void aHitKeepsItUpUntilTheThreatIsGone(GameTestHelper helper) {
		pool(helper);
		for (int x = 1; x < FROM - 1; x++) {
			for (int z = 11; z <= 13; z++) {
				helper.setBlock(x, TOP + 1, z, Blocks.CARPET.cyan());
			}
		}
		LabAnimal crocodile = helper.spawn(Species.CROCODILE, new Vec3(FROM + 3.5, TOP, 12.5));
		crocodile.automatic("night");
		List<String> trace = trace(helper, crocodile);
		Mob[] wolf = {null};
		int[] near = {0};
		helper.onEachTick(() -> {
			if (wolf[0] == null) {
				return;
			}
			crocodile.drives(0, 1, false);
			if (wolf[0].isAlive()) {
				// It outlives what the crocodile answers the hit with.
				wolf[0].setHealth(wolf[0].getMaxHealth());
			}
			if (wolf[0].isAlive() && crocodile.distanceTo(wolf[0]) <= ALERT) {
				near[0] = crocodile.tickCount;
			}
			boolean lies = crocodile.reason().equals("rest time");
			helper.assertFalse(lies && crocodile.tickCount - near[0] < GONE,
					"lay down " + (crocodile.tickCount - near[0]) + " ticks after the wolf was near: " + trace);
		});
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(asleep(crocodile), "not asleep: " + trace))
				.thenExecute(() -> {
					Mob biter = helper.spawnWithNoFreeWill(EntityTypes.WOLF, new Vec3(2.5, TOP + 1, 15.5));
					crocodile.hurtServer(helper.getLevel(), crocodile.damageSources().mobAttack(biter), 1.0F);
					near[0] = crocodile.tickCount;
					wolf[0] = biter;
				})
				.thenWaitUntil(() -> helper.assertTrue(said(trace, "hit by wolf"), "slept through the hit: " + trace))
				.thenIdle(15 * SECOND)
				.thenExecute(() -> wolf[0].discard())
				.thenWaitUntil(() -> helper.assertTrue(asleep(crocodile), "does not sleep again: " + trace))
				.thenSucceed();
	}

	private static boolean asleep(LabAnimal mob) {
		return mob.isHeld() && mob.action() != null && mob.action().name().equals("sleep");
	}

	private static List<String> trace(GameTestHelper helper, LabAnimal mob) {
		List<String> trace = new ArrayList<>();
		helper.onEachTick(() -> {
			String now = mob.behaviour() + ": " + mob.reason();
			if (trace.isEmpty() || !trace.getLast().endsWith(" " + now)) {
				trace.add(mob.tickCount + " " + now);
			}
		});
		return trace;
	}

	private static boolean said(List<String> trace, String what) {
		return trace.stream().anyMatch(t -> t.contains(what));
	}

	/** The pool, with its east column a shelf: half a block of water over a slab, and a wall of stone behind it. */
	private static void pool(GameTestHelper helper) {
		for (int x = 0; x < PAD_SIZE; x++) {
			for (int z = 0; z < PAD_SIZE; z++) {
				boolean pool = x >= FROM && x <= TO && z >= FROM && z <= TO;
				for (int y = BOTTOM - 1; y <= TOP; y++) {
					boolean shelf = x == TO && y < TOP;
					helper.setBlock(x, y, z, pool && y >= BOTTOM && !shelf ? Blocks.WATER : Blocks.DIRT);
				}
				if (pool && x == TO) {
					helper.setBlock(x, TOP, z, Blocks.STONE_SLAB.defaultBlockState().setValue(SlabBlock.WATERLOGGED, true));
				}
			}
		}
		for (int z = FROM; z <= TO; z++) {
			helper.setBlock(TO + 1, TOP + 1, z, Blocks.STONE);
			helper.setBlock(TO + 1, TOP + 2, z, Blocks.STONE);
		}
	}
}
