package brutalvanilla.lab.test;

import brutalvanilla.kit.AnimatedMob;
import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.Species;
import brutalvanilla.lab.gen.BrownThroatedSlothClimb;
import brutalvanilla.lab.gen.CattlePlan;
import brutalvanilla.lab.gen.EurasianOtterSwim;
import brutalvanilla.lab.gen.CommonPipistrelleFlit;
import brutalvanilla.lab.gen.GoldenEagleFlight;
import brutalvanilla.lab.gen.GriffonVultureFlight;
import java.util.HashMap;
import java.util.Map;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.Vec3;

/**
 * The young of a plan (#385): they stand at their own size and follow a grown one of their species. The floor is stone,
 * so the young one, rested and fed, has nowhere to wander to and only following moves it.
 */
public final class YoungGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final String FOLLOW = "follow_parent";

	/** 10 blocks from its mother, within the herd's 12: the calf goes to her, a grown one would stay. */
	@GameTest(structure = PAD, maxTicks = 1200, padding = 40)
	public void aCalfWalksToItsMother(GameTestHelper helper) {
		floor(helper);
		Grazer cow = grown(helper, Species.CATTLE, 14.5);
		Grazer calf = young(helper, Species.CATTLE, 4.5);
		helper.assertFalse(cow.withYoung(), "a calf nobody saw yet follows the cow");
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(calf.behaviour().equals(FOLLOW),
						"not following: " + calf.behaviour() + ", " + calf.reason()))
				.thenExecute(() -> {
					helper.assertTrue(cow.withYoung(), "the cow has a calf after her and does not know it");
					helper.assertFalse(calf.withYoung(), "the calf has young");
					double scale = calf.getBbWidth() / cow.getBbWidth();
					helper.assertTrue(Math.abs(scale - CattlePlan.PLAN.young().scale()) < 0.01, "the calf is " + scale);
				})
				.thenWaitUntil(() -> helper.assertFalse(calf.behaviour().equals(FOLLOW), "still following"))
				.thenExecute(() -> helper.assertTrue(calf.distanceTo(cow) <= 3.5, "stopped at " + calf.distanceTo(cow)))
				.thenSucceed();
	}

	/** Bears live alone, so no group rule moves one; a cub still keeps to its mother. */
	@GameTest(structure = PAD, maxTicks = 1200, padding = 40)
	public void aCubFollowsThoughBearsLiveAlone(GameTestHelper helper) {
		floor(helper);
		Grazer bear = grown(helper, Species.BEAR, 14.5);
		Grazer cub = young(helper, Species.BEAR, 4.5);
		helper.succeedWhen(() -> helper.assertTrue(cub.distanceTo(bear) <= 3.5,
				cub.behaviour() + " at " + cub.distanceTo(bear) + ", " + cub.reason()));
	}

	/** Two calves without a grown one are no parents to each other; the form is saved with the animal. */
	@GameTest(structure = PAD, maxTicks = 300, padding = 40)
	public void calvesAloneFollowNobodyAndStayCalves(GameTestHelper helper) {
		floor(helper);
		Grazer one = young(helper, Species.CATTLE, 4.5);
		Grazer other = young(helper, Species.CATTLE, 14.5);
		var saved = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, helper.getLevel().registryAccess());
		one.saveWithoutId(saved);
		other.setForm(AnimatedMob.MAIN);
		other.load(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(),
				saved.buildResult()));
		helper.assertTrue(other.isYoung(), "loaded as " + other.form());
		other.setPos(helper.absoluteVec(new Vec3(14.5, 2, 12.5)));
		helper.onEachTick(() -> helper.assertFalse(one.behaviour().equals(FOLLOW), "followed: " + one.reason()));
		helper.runAfterDelay(200, helper::succeed);
	}

	/** In a pool, its mother in the other corner: the otter's cub swims to her, at its own size. */
	@GameTest(structure = PAD, maxTicks = 1200, padding = 40)
	public void anOtterCubSwimsToItsMother(GameTestHelper helper) {
		pool(helper);
		Grazer mother = grown(helper, Species.EURASIAN_OTTER, 18.5);
		Grazer cub = young(helper, Species.EURASIAN_OTTER, 6.5);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(cub.behaviour().equals(FOLLOW),
						"not following: " + cub.behaviour() + ", " + cub.reason()))
				.thenExecute(() -> {
					helper.assertTrue(mother.withYoung(), "the otter has a cub after her and does not know it");
					double scale = cub.getBbWidth() / mother.getBbWidth();
					helper.assertTrue(Math.abs(scale - EurasianOtterSwim.SWIM.young().scale()) < 0.01, "the cub is " + scale);
				})
				.thenWaitUntil(() -> helper.assertFalse(cub.behaviour().equals(FOLLOW), "still following"))
				.thenExecute(() -> helper.assertTrue(cub.isInWater() && cub.distanceTo(mother) <= 3.5,
						"stopped at " + cub.distanceTo(mother)))
				.thenSucceed();
	}

	/** It follows in the water only: with its mother on the bank it stays in, and nobody has it as its young. */
	@GameTest(structure = PAD, maxTicks = 300, padding = 40)
	public void anOtterCubDoesNotFollowOntoLand(GameTestHelper helper) {
		pool(helper);
		Grazer mother = grown(helper, Species.EURASIAN_OTTER, 23.5);
		Grazer cub = young(helper, Species.EURASIAN_OTTER, 6.5);
		helper.onEachTick(() -> {
			helper.assertFalse(cub.behaviour().equals(FOLLOW), "followed: " + cub.reason());
			helper.assertFalse(mother.withYoung(), "has young on land");
		});
		helper.runAfterDelay(200, helper::succeed);
	}

	/** Water two blocks deep between banks, from x 3 to 21; the banks are as high as the other tests' floor. */
	private static void pool(GameTestHelper helper) {
		for (int x = 0; x < 25; x++) {
			for (int z = 0; z < 25; z++) {
				boolean pool = x >= 3 && x <= 21 && z >= 3 && z <= 21;
				helper.setBlock(x, -1, z, Blocks.STONE);
				helper.setBlock(x, 0, z, pool ? Blocks.WATER : Blocks.STONE);
				helper.setBlock(x, 1, z, pool ? Blocks.WATER : Blocks.STONE);
			}
		}
	}

	/** The young that fly or live in the crowns have the size of their plan's masses too, each by its own driver. */
	@GameTest(structure = PAD, maxTicks = 100, padding = 40)
	public void youngFliersAndSlothsAreSmaller(GameTestHelper helper) {
		floor(helper);
		var scales = Map.of(Species.GOLDEN_EAGLE, GoldenEagleFlight.PLAN.young().scale(), Species.GRIFFON_VULTURE,
				GriffonVultureFlight.PLAN.young().scale(), Species.COMMON_PIPISTRELLE, CommonPipistrelleFlit.PLAN.young().scale(),
				Species.BROWN_THROATED_SLOTH, BrownThroatedSlothClimb.ROUTINE.young());
		Map<Grazer, Grazer> pairs = new HashMap<>();
		scales.keySet().forEach(type -> pairs.put(young(helper, type, 4.5), grown(helper, type, 14.5)));
		// The game fits the box to the size a tick later.
		helper.runAfterDelay(5, () -> {
			pairs.forEach((young, grown) -> {
				double scale = scales.get(young.getType());
				helper.assertTrue(scale < 1 && Math.abs(young.getBbWidth() / grown.getBbWidth() - scale) < 0.01,
						young.name() + ": " + young.getBbWidth() + " beside " + grown.getBbWidth() + ", not " + scale);
			});
			helper.succeed();
		});
	}

	private static void floor(GameTestHelper helper) {
		for (int x = 0; x < 25; x++) {
			for (int z = 0; z < 25; z++) {
				helper.setBlock(x, 1, z, Blocks.STONE);
			}
		}
	}

	private static Grazer grown(GameTestHelper helper, EntityType<Grazer> type, double x) {
		Grazer mob = helper.spawnWithNoFreeWill(type, new Vec3(x, 2, 12.5));
		mob.manual();
		return mob;
	}

	private static Grazer young(GameTestHelper helper, EntityType<Grazer> type, double x) {
		Grazer mob = helper.spawnWithNoFreeWill(type, new Vec3(x, 2, 12.5));
		mob.setForm(AnimatedMob.YOUNG);
		mob.automatic("morning");
		return mob;
	}
}
