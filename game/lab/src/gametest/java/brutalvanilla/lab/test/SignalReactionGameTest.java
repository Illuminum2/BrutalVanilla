package brutalvanilla.lab.test;

import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.Species;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** A glance at a signal and a walk to a hurt animal's call (#385), each on a real species with its compiled plan. */
public final class SignalReactionGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int PAD_SIZE = 25;
	private static final Vec3 START = new Vec3(8.5, 2.0, 8.5);

	/** The badger's plan only looks at its group's alarm. */
	@GameTest(structure = PAD, maxTicks = 200, padding = 64)
	public void aBadgerLooksAtItsGroupsAlarm(GameTestHelper helper) {
		Grazer badger = animal(helper, Species.BADGER, START);
		Grazer other = animal(helper, Species.BADGER, START.add(6, 0, 3));
		other.manual();
		helper.startSequence()
				.thenIdle(5)
				.thenExecute(() -> badger.hear("alarm", other))
				.thenWaitUntil(() -> helper.assertTrue(looksAt(badger, other), "looks away"))
				.thenExecuteFor(40, () -> helper.assertFalse(badger.behaviour().equals("alert"), badger.reason()))
				.thenSucceed();
	}

	/** The noise of something it hunts turns its head and nothing else. */
	@GameTest(structure = PAD, maxTicks = 200, padding = 64)
	public void aLynxLooksAtANoise(GameTestHelper helper) {
		Grazer lynx = animal(helper, Species.EURASIAN_LYNX, START);
		Grazer rabbit = animal(helper, Species.EUROPEAN_RABBIT, START.add(10, 0, 6));
		rabbit.manual();
		helper.startSequence()
				.thenIdle(5)
				.thenExecute(() -> lynx.hear("noise", rabbit))
				.thenWaitUntil(() -> helper.assertTrue(looksAt(lynx, rabbit), "looks away"))
				.thenSucceed();
	}

	/** The ocelot's plan freezes it at a noise, but not at that of what it hunts. */
	@GameTest(structure = PAD, maxTicks = 200, padding = 64)
	public void anOcelotOnlyLooksAtItsPreysNoise(GameTestHelper helper) {
		Grazer ocelot = animal(helper, Species.OCELOT, START);
		Grazer rabbit = animal(helper, Species.EUROPEAN_RABBIT, START.add(10, 0, 6));
		rabbit.manual();
		helper.startSequence()
				.thenIdle(5)
				.thenExecute(() -> ocelot.hear("noise", rabbit))
				.thenWaitUntil(() -> helper.assertTrue(looksAt(ocelot, rabbit), "looks away"))
				.thenExecuteFor(40, () -> helper.assertFalse(ocelot.behaviour().equals("freeze"), ocelot.reason()))
				.thenSucceed();
	}

	/** Hungry and without its pack a goblin may not start a hunt, but it comes to a hurt chicken's call and stops there. */
	@GameTest(structure = PAD, maxTicks = 400, padding = 64)
	public void aHungryGoblinComesToAHurtChicken(GameTestHelper helper) {
		Grazer goblin = animal(helper, Species.GOBLIN, START);
		goblin.automatic("day");
		Grazer chicken = animal(helper, Species.CHICKEN, START.add(7, 0, 5));
		chicken.manual();
		helper.startSequence()
				.thenIdle(5)
				.thenExecute(() -> goblin.hear("distress", chicken))
				.thenWaitUntil(() -> helper.assertTrue(goblin.reason().equals("comes to a hurt animal"), goblin.reason()))
				.thenWaitUntil(() -> helper.assertTrue(goblin.distanceTo(chicken) < 4, "at " + goblin.distanceTo(chicken)))
				.thenSucceed();
	}

	/** Whether its head is turned to the other, within 20 degrees. */
	private static boolean looksAt(Grazer animal, Entity other) {
		float want = (float) (Mth.atan2(other.getZ() - animal.getZ(), other.getX() - animal.getX()) * Mth.RAD_TO_DEG) - 90;
		return Math.abs(Mth.wrapDegrees(want - animal.getYHeadRot())) < 20;
	}

	private static Grazer animal(GameTestHelper helper, EntityType<Grazer> type, Vec3 at) {
		for (int x = 0; x < PAD_SIZE; x++) {
			for (int z = 0; z < PAD_SIZE; z++) {
				helper.setBlock(x, 1, z, Blocks.GRASS_BLOCK);
			}
		}
		Grazer animal = helper.spawnWithNoFreeWill(type, at);
		animal.automatic("morning");
		return animal;
	}

	@GameTest(structure = PAD, maxTicks = 200, padding = 64)
	public void repeat0anOcelotOnlyLooksAtItsPreysNoise(GameTestHelper helper) {
		anOcelotOnlyLooksAtItsPreysNoise(helper);
	}

	@GameTest(structure = PAD, maxTicks = 200, padding = 64)
	public void repeat1anOcelotOnlyLooksAtItsPreysNoise(GameTestHelper helper) {
		anOcelotOnlyLooksAtItsPreysNoise(helper);
	}

	@GameTest(structure = PAD, maxTicks = 200, padding = 64)
	public void repeat2anOcelotOnlyLooksAtItsPreysNoise(GameTestHelper helper) {
		anOcelotOnlyLooksAtItsPreysNoise(helper);
	}

	@GameTest(structure = PAD, maxTicks = 200, padding = 64)
	public void repeat3anOcelotOnlyLooksAtItsPreysNoise(GameTestHelper helper) {
		anOcelotOnlyLooksAtItsPreysNoise(helper);
	}

	@GameTest(structure = PAD, maxTicks = 200, padding = 64)
	public void repeat4anOcelotOnlyLooksAtItsPreysNoise(GameTestHelper helper) {
		anOcelotOnlyLooksAtItsPreysNoise(helper);
	}

	@GameTest(structure = PAD, maxTicks = 200, padding = 64)
	public void repeat5anOcelotOnlyLooksAtItsPreysNoise(GameTestHelper helper) {
		anOcelotOnlyLooksAtItsPreysNoise(helper);
	}

	@GameTest(structure = PAD, maxTicks = 200, padding = 64)
	public void repeat6anOcelotOnlyLooksAtItsPreysNoise(GameTestHelper helper) {
		anOcelotOnlyLooksAtItsPreysNoise(helper);
	}

	@GameTest(structure = PAD, maxTicks = 200, padding = 64)
	public void repeat7anOcelotOnlyLooksAtItsPreysNoise(GameTestHelper helper) {
		anOcelotOnlyLooksAtItsPreysNoise(helper);
	}

	@GameTest(structure = PAD, maxTicks = 200, padding = 64)
	public void repeat8anOcelotOnlyLooksAtItsPreysNoise(GameTestHelper helper) {
		anOcelotOnlyLooksAtItsPreysNoise(helper);
	}

	@GameTest(structure = PAD, maxTicks = 200, padding = 64)
	public void repeat9anOcelotOnlyLooksAtItsPreysNoise(GameTestHelper helper) {
		anOcelotOnlyLooksAtItsPreysNoise(helper);
	}
}
