package brutalvanilla.lab.test;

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

/**
 * A pod of orcas on its own compiled plan hunts one prey together (#385, #450): each has a seal of its own nearer by, yet
 * both go for the same one, and both eat from it. Health and damage are provisional, as in {@link RealisticWaterHuntGameTest}.
 */
public final class PodHuntGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int PAD_SIZE = 25, TOP = 8;

	@GameTest(structure = PAD, maxTicks = 3600, padding = 40)
	public void twoOrcasHuntOneSealAndBothEatIt(GameTestHelper helper) {
		pool(helper);
		var first = new Animal(helper, Species.ORCA, new Vec3(5.5, 6, 6.5), "day", 60);
		var second = new Animal(helper, Species.ORCA, new Vec3(5.5, 6, 18.5), "day", 60);
		var seals = List.of(new Animal(helper, Species.GREY_SEAL, new Vec3(14.5, 6, 6.5), "morning", 30),
				new Animal(helper, Species.GREY_SEAL, new Vec3(14.5, 6, 18.5), "morning", 30));
		boolean[] both = {false};
		helper.onEachTick(() -> {
			var one = first.mob.getTarget();
			var other = second.mob.getTarget();
			if (!both[0] && one != null && other != null) {
				both[0] = true;
				helper.assertTrue(one == other, "each hunts its own: " + first.trace + second.trace);
			}
		});
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(seals.stream().anyMatch(s -> !s.mob.isAlive()),
						"none killed: " + first.trace + second.trace))
				.thenExecute(() -> helper.assertTrue(both[0], "never hunted at once: " + first.trace + second.trace))
				.thenWaitUntil(() -> helper.assertTrue(first.said("eat_kill: ") && second.said("eat_kill: "),
						"not both at a kill: " + first.trace + second.trace))
				.thenExecute(() -> helper.assertTrue(seals.stream().filter(s -> !s.mob.isAlive()).count() == 1,
						"a kill each: " + first.trace + second.trace))
				.thenWaitUntil(() -> helper.assertTrue(first.mob.needs().hunger() < 0.05 && second.mob.needs().hunger() < 0.05,
						"not both fed: " + first.trace + second.trace))
				.thenSucceed();
	}

	private static void pool(GameTestHelper helper) {
		for (int x = 0; x < PAD_SIZE; x++) {
			for (int z = 0; z < PAD_SIZE; z++) {
				boolean water = x > 0 && x < PAD_SIZE - 1 && z > 0 && z < PAD_SIZE - 1;
				for (int y = 0; y <= TOP; y++) {
					helper.setBlock(x, y, z, water && y > 0 ? Blocks.WATER : Blocks.STONE);
				}
			}
		}
	}

	private static final class Animal {
		final Grazer mob;
		final List<String> trace = new ArrayList<>();

		Animal(GameTestHelper helper, EntityType<Grazer> type, Vec3 at, String setting, double health) {
			mob = helper.spawnWithNoFreeWill(type, at);
			mob.getAttribute(Attributes.MAX_HEALTH).setBaseValue(health);
			mob.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(14);
			mob.setHealth(mob.getMaxHealth());
			mob.automatic(setting);
			helper.onEachTick(() -> {
				String now = mob.behaviour() + ": " + mob.reason();
				if (trace.isEmpty() || !trace.getLast().endsWith(" " + now)) {
					trace.add(mob.tickCount + " " + now);
				}
			});
		}

		boolean said(String what) {
			return trace.stream().anyMatch(t -> t.contains(what));
		}
	}
}
