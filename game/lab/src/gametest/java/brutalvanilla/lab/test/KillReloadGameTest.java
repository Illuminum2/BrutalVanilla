package brutalvanilla.lab.test;

import brutalvanilla.kit.Needs;
import brutalvanilla.kit.PredatorFeed;
import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.Species;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.Vec3;

/** A hunter's kill is no entity, so it is saved with its hunter (#385, #450). */
public final class KillReloadGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int PAD_SIZE = 25;
	private static final Vec3 START = new Vec3(6.5, 2.0, 12.5);

	/**
	 * Reloaded in the middle of its meal, the tiger eats on where its kill lies. Reloaded again after it, it still knows
	 * the kill and comes back to it hungry.
	 */
	@GameTest(structure = PAD, maxTicks = 6000, padding = 40)
	public void aTigersKillOutlastsReloads(GameTestHelper helper) {
		grass(helper);
		Grazer sheep = helper.spawnWithNoFreeWill(Species.DOMESTIC_SHEEP, START.add(6, 0, 0));
		sheep.manual();
		outlastsReloads(helper, helper.spawnWithNoFreeWill(Species.TIGER, START), sheep);
	}

	/** The same for a hunter in the water: the crocodile and its zebra of {@link CrocodileGameTest}. */
	@GameTest(structure = PAD, maxTicks = 6000, padding = 40)
	public void aCrocodilesKillOutlastsReloads(GameTestHelper helper) {
		CrocodileGameTest.pool(helper);
		Grazer zebra = helper.spawn(Species.PLAINS_ZEBRA, CrocodileGameTest.AT_THE_EDGE);
		zebra.manual();
		zebra.setHealth(CrocodileGameTest.ONE_BITE);
		outlastsReloads(helper, helper.spawn(Species.CROCODILE, CrocodileGameTest.IN_POOL), zebra);
	}

	private static void outlastsReloads(GameTestHelper helper, Grazer first, Grazer prey) {
		Grazer[] hunter = {first};
		first.automatic("day");
		Vec3[] lies = {null};
		List<String> trace = new ArrayList<>();
		helper.onEachTick(() -> {
			String now = hunter[0].behaviour() + ": " + hunter[0].reason();
			if (trace.isEmpty() || !trace.getLast().equals(now)) {
				trace.add(now);
			}
		});
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(eats(hunter[0]) && hunter[0].needs().hunger() < 0.6,
						"not in its meal: " + trace))
				.thenExecute(() -> {
					prey.discard();
					Needs.Kill kill = hunter[0].needs().kill();
					helper.assertTrue(kill != null && kill.atIt() && kill.meals() == 0, "saves " + kill);
					lies[0] = new Vec3(kill.x(), kill.y(), kill.z());
					hunter[0] = reload(helper, hunter[0]);
				})
				.thenWaitUntil(() -> helper.assertTrue(eats(hunter[0]), "does not eat on: " + trace))
				.thenExecute(() -> atKill(helper, hunter[0], lies[0]))
				.thenWaitUntil(() -> helper.assertTrue(hunter[0].needs().hunger() < 0.05 && !eats(hunter[0]),
						"not fed: " + trace))
				.thenExecute(() -> {
					Needs.Kill kill = hunter[0].needs().kill();
					helper.assertTrue(kill != null && !kill.atIt() && kill.meals() == 1, "after its meal " + kill);
					hunter[0] = reload(helper, hunter[0]);
					hunter[0].automatic("day");
				})
				.thenWaitUntil(() -> helper.assertTrue(eats(hunter[0]), "does not come back: " + trace))
				.thenExecute(() -> atKill(helper, hunter[0], lies[0]))
				.thenSucceed();
	}

	/** A kill without a place, as in a broken save, is none; the drives beside it stay. */
	@GameTest(structure = PAD, maxTicks = 20)
	public void aBrokenKillIsNone(GameTestHelper helper) {
		TagValueOutput output = output(helper);
		new Needs(0.5, 0.25, 0, new Needs.Kill(1, 2, 3, "ground", 1, false)).save(output);
		CompoundTag tag = output.buildResult();
		helper.assertTrue(needs(helper, tag).kill().meals() == 1, "lost a whole one: " + tag);
		tag.getCompoundOrEmpty("Kill").putDouble("X", Double.NaN);
		helper.assertTrue(needs(helper, tag).equals(new Needs(0.5, 0.25)), "took up a broken one: " + tag);
		helper.succeed();
	}

	/** So is a bat's roost, and a save from before it was kept has none. */
	@GameTest(structure = PAD, maxTicks = 20)
	public void aBatsBrokenRoostIsNone(GameTestHelper helper) {
		Needs saved = new Needs(0.5, 0.25, 0, null, GlobalPos.of(helper.getLevel().dimension(), new BlockPos(1, -2, 3)));
		TagValueOutput output = output(helper);
		saved.save(output);
		CompoundTag tag = output.buildResult();
		helper.assertTrue(needs(helper, tag).equals(saved), "lost a whole one: " + tag);
		CompoundTag old = tag.copy();
		old.remove("Roost");
		helper.assertTrue(needs(helper, old).equals(new Needs(0.5, 0.25)), "an old save has one: " + old);
		tag.getCompoundOrEmpty("Roost").putString("pos", "nowhere");
		helper.assertTrue(needs(helper, tag).equals(new Needs(0.5, 0.25)), "took up a broken one: " + tag);
		helper.succeed();
	}

	private static boolean eats(Grazer mob) {
		return mob.behaviour().equals("eat_kill") && mob.action() != null && mob.action().name().equals("eat_ground");
	}

	private static void atKill(GameTestHelper helper, Grazer mob, Vec3 kill) {
		helper.assertTrue(mob.position().distanceTo(kill) <= PredatorFeed.AT_FOOD + 0.1, "eats away from its kill");
	}

	private static TagValueOutput output(GameTestHelper helper) {
		return TagValueOutput.createWithContext(ProblemReporter.DISCARDING, helper.getLevel().registryAccess());
	}

	private static Needs needs(GameTestHelper helper, CompoundTag tag) {
		return Needs.load(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), tag));
	}

	static Grazer reload(GameTestHelper helper, Grazer animal) {
		TagValueOutput output = output(helper);
		animal.saveWithoutId(output);
		animal.discard();
		ServerLevel level = helper.getLevel();
		Grazer copy = (Grazer) animal.getType().create(level, EntitySpawnReason.LOAD);
		copy.load(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), output.buildResult()));
		helper.assertTrue(animal.needs().equals(copy.needs()), "loaded " + copy.needs() + ", not " + animal.needs());
		level.addFreshEntity(copy);
		return copy;
	}

	private static void grass(GameTestHelper helper) {
		for (int x = 0; x < PAD_SIZE; x++) {
			for (int z = 0; z < PAD_SIZE; z++) {
				helper.setBlock(x, 1, z, Blocks.GRASS_BLOCK);
			}
		}
	}
}
