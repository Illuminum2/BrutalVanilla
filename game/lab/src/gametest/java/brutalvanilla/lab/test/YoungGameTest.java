package brutalvanilla.lab.test;

import brutalvanilla.kit.AnimatedMob;
import brutalvanilla.kit.Needs;
import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.Species;
import brutalvanilla.lab.gen.BrownThroatedSlothClimb;
import brutalvanilla.lab.gen.CattlePlan;
import brutalvanilla.lab.gen.Childhoods;
import brutalvanilla.lab.gen.EurasianOtterSwim;
import brutalvanilla.lab.gen.CommonPipistrelleFlit;
import brutalvanilla.lab.gen.GoldenEagleFlight;
import brutalvanilla.lab.gen.GriffonVultureFlight;
import java.util.HashMap;
import java.util.Map;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.Vec3;

/**
 * The young of a plan (#385): they stand at their own size and follow a grown one of their species. The floor is stone,
 * so the young one, rested and fed, has nowhere to wander to and only following moves it. On live time they grow up.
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

	@GameTest(structure = PAD, maxTicks = 2400, padding = 40)
	public void aHungryCalfEatsAwayFromItsMotherAndGoesBack(GameTestHelper helper) {
		eatsAwayFromItsMother(helper, 7.5, 18.5);
	}

	@GameTest(structure = PAD, maxTicks = 2400, padding = 40)
	public void aHungryCalfFarFromBothEatsAndGoesBack(GameTestHelper helper) {
		eatsAwayFromItsMother(helper, 13.5, 16.5);
	}

	/** The nearest grass is too far from its mother: it goes to the other, farther from itself. */
	@GameTest(structure = PAD, maxTicks = 1200, padding = 40)
	public void aHungryCalfPassesOverGrassTooFarFromItsMother(GameTestHelper helper) {
		floor(helper);
		helper.setBlock(24, 1, 23, Blocks.GRASS_BLOCK);
		helper.setBlock(1, 1, 2, Blocks.GRASS_BLOCK);
		Grazer cow = grown(helper, Species.CATTLE, 12.5);
		Grazer calf = young(helper, Species.CATTLE, 15.5);
		calf.setBornTo(cow);
		calf.drives(0.95, 0, false);
		helper.succeedWhen(() -> helper.assertTrue(calf.needs().hunger() < 0.8,
				"hunger " + calf.needs().hunger() + " at " + calf.distanceTo(cow) + ", " + calf.reason()));
	}

	/** Its mother stands at 4.5 and never moves, on stone; the only grass is over there. */
	private static void eatsAwayFromItsMother(GameTestHelper helper, double from, double food) {
		floor(helper);
		helper.setBlock((int) food, 1, 13, Blocks.GRASS_BLOCK);
		Grazer cow = grown(helper, Species.CATTLE, 4.5);
		cow.manual();
		Grazer calf = young(helper, Species.CATTLE, from);
		calf.setBornTo(cow);
		calf.drives(0.95, 0, false);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(calf.needs().hunger() < 0.8,
						"hunger " + calf.needs().hunger() + " at " + calf.distanceTo(cow) + ", " + calf.reason()))
				.thenExecute(() -> calf.drives(0, 0, false))
				.thenWaitUntil(() -> helper.assertTrue(calf.distanceTo(cow) <= 3.5,
						calf.behaviour() + " at " + calf.distanceTo(cow) + ", " + calf.reason()))
				.thenSucceed();
	}

	/** Named at its birth, its mother is the farther cow: it walks past the near one, also once reloaded; with her gone the other will do. */
	@GameTest(structure = PAD, maxTicks = 2400, padding = 40)
	public void aCalfKeepsToTheCowItWasBornTo(GameTestHelper helper) {
		floor(helper);
		Grazer other = grown(helper, Species.CATTLE, 5.5);
		Grazer mother = grown(helper, Species.CATTLE, 19.5);
		Grazer born = young(helper, Species.CATTLE, 9.5);
		born.setBornTo(mother);
		CompoundTag saved = saved(helper, born);
		born.discard();
		Grazer calf = young(helper, Species.CATTLE, 9.5);
		calf.load(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), saved));
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(calf.distanceTo(mother) <= 3.5,
						calf.behaviour() + " at " + calf.distanceTo(mother) + " from its mother, " + calf.reason()))
				.thenExecute(mother::discard)
				.thenWaitUntil(() -> helper.assertTrue(calf.distanceTo(other) <= 3.5,
						calf.behaviour() + " at " + calf.distanceTo(other) + " from the other cow, " + calf.reason()))
				.thenSucceed();
	}

	/** Its plan follows the hind: with no parent of its own a fawn walks past the nearer stag, and goes to him once she is gone. */
	@GameTest(structure = PAD, maxTicks = 2400, padding = 40)
	public void aFawnWithoutAMotherTakesAHindBeforeAStag(GameTestHelper helper) {
		floor(helper);
		Grazer stag = grown(helper, Species.RED_DEER, 5.5);
		Grazer hind = grown(helper, Species.RED_DEER, 19.5);
		hind.setForm("female");
		Grazer fawn = young(helper, Species.RED_DEER, 9.5);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(fawn.parent() != null, "no parent: " + fawn.reason()))
				.thenExecute(() -> helper.assertTrue(fawn.parent() == hind, "it took the stag"))
				.thenExecute(hind::discard)
				.thenWaitUntil(() -> helper.assertTrue(fawn.parent() == stag, "the stag will not do: " + fawn.reason()))
				.thenSucceed();
	}

	/** The same in the water. */
	@GameTest(structure = PAD, maxTicks = 1200, padding = 40)
	public void anOtterCubKeepsToTheOneItWasBornTo(GameTestHelper helper) {
		pool(helper);
		Grazer other = grown(helper, Species.EURASIAN_OTTER, 5.5);
		Grazer mother = grown(helper, Species.EURASIAN_OTTER, 19.5);
		Grazer cub = young(helper, Species.EURASIAN_OTTER, 8.5);
		cub.setBornTo(mother);
		helper.onEachTick(() -> helper.assertFalse(cub.parent() == other, "follows the nearer one: " + cub.reason()));
		helper.succeedWhen(() -> helper.assertTrue(cub.distanceTo(mother) <= 3.5,
				cub.behaviour() + " at " + cub.distanceTo(mother) + ", " + cub.reason()));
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
		other.setForm(AnimatedMob.MAIN);
		other.load(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(),
				saved(helper, one)));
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

	/** The tadpole swims about and keeps to the water, whatever the frogs on the bank do. */
	@GameTest(structure = PAD, maxTicks = 1300, padding = 40)
	public void aTadpoleStaysInTheWater(GameTestHelper helper) {
		pool(helper);
		grown(helper, Species.COMMON_FROG, 23.5);
		staysInTheWater(helper, tadpole(helper, 12.5), 1200);
	}

	@GameTest(structure = PAD, maxTicks = 1300, padding = 40)
	public void aTadpoleAtTheBankStaysInTheWater(GameTestHelper helper) {
		pool(helper);
		grown(helper, Species.COMMON_FROG, 1.5);
		staysInTheWater(helper, tadpole(helper, 3.5), 1200);
	}

	@GameTest(structure = PAD, maxTicks = 1000, padding = 40)
	public void aTadpoleOnLandGoesBackToTheWater(GameTestHelper helper) {
		pool(helper);
		Grazer tadpole = tadpole(helper, 1.5);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(tadpole.isInWater(), "on land: " + tadpole.reason()))
				.thenExecuteFor(400, () -> helper.assertTrue(tadpole.isInWater(), "left the water: " + tadpole.reason()))
				.thenSucceed();
	}

	/** From the tick it is a frog it lives as one: out of the pond, with the needs it had. */
	@GameTest(structure = PAD, maxTicks = 2400, padding = 40)
	public void aTadpoleGrowsIntoAFrogThatComesOut(GameTestHelper helper) {
		pool(helper);
		Grazer tadpole = growing(helper, Species.COMMON_FROG, 12.5, 40);
		// Hungry, then on live time again to grow.
		tadpole.automatic("evening");
		tadpole.automatic("live");
		Needs before = tadpole.needs();
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertFalse(tadpole.isYoung(), "still young"))
				.thenExecuteAfter(2, () -> {
					Needs now = tadpole.needs();
					helper.assertTrue(Math.abs(now.hunger() - before.hunger()) < 0.1 && Math.abs(now.tired() - before.tired()) < 0.1,
							"had " + before + ", has " + now);
					tadpole.automatic("evening");
				})
				.thenWaitUntil(() -> helper.assertTrue(tadpole.onGround() && !tadpole.isInWater(), "in the water: " + tadpole.reason()))
				.thenSucceed();
	}

	/** Hungry at night, when the frogs are about. */
	private static Grazer tadpole(GameTestHelper helper, double x) {
		Grazer mob = young(helper, Species.COMMON_FROG, x);
		mob.automatic("evening");
		return mob;
	}

	private static void staysInTheWater(GameTestHelper helper, Grazer tadpole, int ticks) {
		Vec3 from = tadpole.position();
		double[] farthest = {0};
		helper.startSequence()
				// It drops in first.
				.thenIdle(20)
				.thenExecuteFor(ticks, () -> {
					helper.assertTrue(tadpole.isInWater(), "left the water: " + tadpole.behaviour() + ", " + tadpole.reason());
					farthest[0] = Math.max(farthest[0], tadpole.position().distanceTo(from));
				})
				.thenExecute(() -> helper.assertTrue(farthest[0] > 2, "swam only " + farthest[0]))
				.thenSucceed();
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
				Species.BROWN_THROATED_SLOTH, BrownThroatedSlothClimb.ROUTINE.young().scale());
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

	/** On land, in the water and in the air: the young of an old enough age stand at their full size, with their drives. */
	@GameTest(structure = PAD, maxTicks = 200, padding = 40)
	public void theYoungGrowUp(GameTestHelper helper) {
		pool(helper);
		var young = Map.of(growing(helper, Species.CATTLE, 23.5, 1), grown(helper, Species.CATTLE, 1.5),
				growing(helper, Species.EURASIAN_OTTER, 8.5, 1), grown(helper, Species.EURASIAN_OTTER, 14.5),
				growing(helper, Species.GOLDEN_EAGLE, 21.5, 1), grown(helper, Species.GOLDEN_EAGLE, 2.5));
		Map<Grazer, Needs> before = new HashMap<>();
		young.keySet().forEach(mob -> before.put(mob, mob.needs()));
		helper.succeedWhen(() -> young.forEach((mob, like) -> {
			helper.assertFalse(mob.isYoung(), mob.name() + " is still young");
			helper.assertTrue(mob.getBbWidth() == like.getBbWidth() && helper.getLevel().noBlockCollision(mob, mob.getBoundingBox()),
					mob.name() + " is " + mob.getBbWidth() + " wide at " + mob.position());
			Needs now = mob.needs(), was = before.get(mob);
			helper.assertTrue(Math.abs(now.hunger() - was.hunger()) < 0.1 && Math.abs(now.tired() - was.tired()) < 0.1,
					mob.name() + " had " + was + ", has " + now);
		}));
	}

	/** In a pen one block high the calf stays a calf however old; with the roof off it grows up. */
	@GameTest(structure = PAD, maxTicks = 300, padding = 40)
	public void aCalfUnderALowRoofGrowsUpOnceItHasRoom(GameTestHelper helper) {
		floor(helper);
		for (int x = 9; x <= 15; x++) {
			for (int z = 9; z <= 15; z++) {
				boolean wall = x == 9 || x == 15 || z == 9 || z == 15;
				helper.setBlock(x, 2, z, wall ? Blocks.STONE : Blocks.AIR);
				helper.setBlock(x, 3, z, Blocks.STONE);
			}
		}
		Grazer calf = growing(helper, Species.CATTLE, 12.5, 0);
		helper.startSequence()
				.thenExecuteFor(60, () -> helper.assertTrue(calf.isYoung(), "grew up under the roof"))
				.thenExecute(() -> {
					for (int x = 9; x <= 15; x++) {
						for (int z = 9; z <= 15; z++) {
							helper.setBlock(x, 3, z, Blocks.AIR);
						}
					}
				})
				.thenWaitUntil(() -> helper.assertFalse(calf.isYoung(), "still a calf in the open"))
				.thenExecute(() -> helper.assertTrue(calf.getBbHeight() > 1, "is " + calf.getBbHeight() + " high"))
				.thenSucceed();
	}

	/** Hanging from a ceiling a young bat makes room downwards and stays at the ceiling. */
	@GameTest(structure = PAD, maxTicks = 100, padding = 40)
	public void aYoungBatGrowsUpAtItsCeiling(GameTestHelper helper) {
		floor(helper);
		helper.setBlock(4, 6, 12, Blocks.STONE);
		Grazer bat = young(helper, Species.COMMON_PIPISTRELLE, 4.5);
		bat.manual();
		bat.setNoGravity(true);
		helper.runAfterDelay(5, () -> {
			double ceiling = helper.absoluteVec(new Vec3(0, 6, 0)).y;
			bat.setPos(helper.absoluteVec(new Vec3(4.5, 6 - bat.getBbHeight(), 12.5)));
			helper.assertTrue(bat.growUp(), "has no room");
			helper.assertTrue(Math.abs(bat.getBoundingBox().maxY - ceiling) < 0.001,
					"hangs " + (ceiling - bat.getBoundingBox().maxY) + " below the ceiling");
			helper.succeed();
		});
	}

	/** A cub that grows up on its way to its mother, on land and in the water, stops following her at once. */
	@GameTest(structure = PAD, maxTicks = 1200, padding = 40)
	public void aGrownCubFollowsItsMotherNoMore(GameTestHelper helper) {
		pool(helper);
		for (int x = 0; x < 25; x++) {
			helper.setBlock(x, 1, 12, Blocks.STONE);
		}
		growsUpOnItsWay(helper, grown(helper, Species.BEAR, 23.5), young(helper, Species.BEAR, 1.5));
		Grazer otter = grown(helper, Species.EURASIAN_OTTER, 18.5), cub = young(helper, Species.EURASIAN_OTTER, 6.5);
		otter.setPos(helper.absoluteVec(new Vec3(18.5, 1, 6.5)));
		cub.setPos(helper.absoluteVec(new Vec3(6.5, 1, 6.5)));
		growsUpOnItsWay(helper, otter, cub);
		helper.runAfterDelay(400, helper::succeed);
	}

	private static void growsUpOnItsWay(GameTestHelper helper, Grazer mother, Grazer cub) {
		helper.onEachTick(() -> {
			if (cub.isYoung() && cub.behaviour().equals(FOLLOW)) {
				helper.assertTrue(mother.withYoung(), mother.name() + " has no young");
				helper.assertTrue(cub.growUp(), cub.name() + " has no room");
			}
			if (!cub.isYoung()) {
				helper.assertFalse(cub.behaviour().equals(FOLLOW), cub.name() + " still follows: " + cub.reason());
				helper.assertFalse(mother.withYoung(), mother.name() + " still has young");
			}
		});
		helper.runAfterDelay(390, () -> helper.assertFalse(cub.isYoung(), cub.name() + " never followed"));
	}

	/** Its age is saved with it and goes on from there on live time; a scene's time does not make it older. */
	@GameTest(structure = PAD, maxTicks = 100, padding = 40)
	public void aCalfKeepsItsAgeAndGrowsOlderOnLiveTimeOnly(GameTestHelper helper) {
		floor(helper);
		Grazer live = growing(helper, Species.CATTLE, 4.5, 1000);
		Grazer scene = growing(helper, Species.CATTLE, 14.5, 1000);
		scene.automatic("morning");
		int age = Childhoods.TICKS.get("cattle") - 1000;
		helper.assertTrue(age(helper, live) == age, "loaded at " + age(helper, live) + ", not " + age);
		helper.runAfterDelay(20, () -> {
			int older = age(helper, live) - age;
			helper.assertTrue(older >= 19 && older <= 21, "grew " + older + " ticks older in 20");
			helper.assertTrue(age(helper, scene) == age, "grew older in a scene");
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

	/** A young one on live time with these ticks to go until it is due to grow up. */
	private static Grazer growing(GameTestHelper helper, EntityType<Grazer> type, double x, int left) {
		Grazer mob = young(helper, type, x);
		mob.automatic("live");
		CompoundTag saved = saved(helper, mob);
		saved.putInt("Age", Childhoods.TICKS.get(mob.name()) - left);
		mob.load(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), saved));
		return mob;
	}

	private static int age(GameTestHelper helper, Grazer mob) {
		return saved(helper, mob).getIntOr("Age", -1);
	}

	private static CompoundTag saved(GameTestHelper helper, Grazer mob) {
		var saved = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, helper.getLevel().registryAccess());
		mob.saveWithoutId(saved);
		return saved.buildResult();
	}
}
