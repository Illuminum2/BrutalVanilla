package brutalvanilla.lab.test;

import brutalvanilla.kit.AnimatedMob;
import brutalvanilla.kit.FlightRoutine;
import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.Species;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Random;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * Young fliers follow a grown one of their species through the air (#385, #449), each on its own compiled plan: up and
 * down with it, landing beside it and not on it, and after a threat, a rest that is due and food in reach.
 */
public final class YoungFliersGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int PAD_SIZE = 25;
	/** An environment of its own, which runs its tests while no others do. */
	private static final String APART = "brutalvanilla-lab-test:apart";
	private static final String FOLLOW = "follow_parent";
	/** The rule's numbers, those of the ground. */
	private static final double BEYOND = 6, KEEP = 3;
	private static final Vec3 PARENT = new Vec3(18.5, 2, 12.5), YOUNG = new Vec3(14.5, 2, 12.5), FAR = new Vec3(4.5, 2, 12.5);

	/**
	 * Its parent soars: it goes up too and stays by it. Its parent comes down: it lands beside it and stays down. Where the
	 * young one stands and which way both face differ from place to place, as the parent's id does. Apart from the other
	 * tests: a carcass in one of theirs, within the 96 blocks a vulture sees, called the parent off.
	 */
	@GameTest(structure = PAD, environment = APART, maxTicks = 2400, padding = 48, skyAccess = true)
	public void aYoungVultureGoesUpAndComesDownWithItsParent(GameTestHelper helper) {
		Walls.open(helper);
		pad(helper);
		Grazer parent = grown(helper, Species.GRIFFON_VULTURE, PARENT);
		Random starts = new Random(parent.getUUID().getLeastSignificantBits());
		Vec3 aside = new Vec3(PARENT.x - YOUNG.x, 0, 0).yRot(starts.nextFloat() * Mth.TWO_PI);
		Grazer young = young(helper, Species.GRIFFON_VULTURE, PARENT.add(aside), "morning");
		parent.setYRot(starts.nextFloat() * 360);
		young.setYRot(starts.nextFloat() * 360);
		double grass = parent.getY();
		helper.startSequence()
				.thenExecuteFor(60, () -> helper.assertTrue(!young.isNoGravity() && !young.behaviour().equals(FOLLOW),
						"leaves its parent's side: " + state(young, parent)))
				.thenExecute(() -> parent.automatic("day"))
				.thenWaitUntil(() -> helper.assertTrue(parent.getY() > grass + 30, "its parent does not soar: "
						+ parent.behaviour()))
				.thenIdle(200)
				.thenExecuteFor(400, () -> {
					helper.assertTrue(young.behaviour().equals(FOLLOW) && young.isNoGravity(),
							"does not follow: " + state(young, parent));
					helper.assertTrue(young.distanceTo(parent) < 20 && young.distanceTo(parent) > 1.5,
							"not by its parent: " + state(young, parent));
					helper.assertTrue(parent.withYoung(), "has no young after it");
				})
				.thenExecute(() -> parent.automatic("morning"))
				.thenWaitUntil(() -> {
					// Sated all the way, or its hunger calls it up again before it is down.
					parent.drives(0, 0, false);
					helper.assertTrue(parent.onGround() && !parent.isNoGravity(),
							"its parent does not land: " + state(young, parent));
				})
				// Held there, or it soars again once hungry.
				.thenExecute(parent::manual)
				.thenWaitUntil(() -> helper.assertTrue(young.onGround() && !young.isNoGravity(),
						"does not land: " + state(young, parent)))
				.thenExecuteFor(200, () -> besides(helper, young, parent))
				.thenSucceed();
	}

	/** From the ground to the ledge its parent stands on: it lands there, by it and not on it, and stays. */
	@GameTest(structure = PAD, maxTicks = 800, padding = 48, skyAccess = true)
	public void aYoungEagleLandsOnItsParentsLedge(GameTestHelper helper) {
		pad(helper);
		// No higher, or its edge hides the parent from the young one on the ground.
		pillar(helper, 2, 3);
		Grazer parent = grown(helper, Species.GOLDEN_EAGLE, PARENT.add(0, 3, 0));
		Grazer young = young(helper, Species.GOLDEN_EAGLE, FAR, "morning");
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(young.behaviour().equals(FOLLOW) && young.isNoGravity(),
						"does not follow: " + state(young, parent)))
				.thenWaitUntil(() -> helper.assertTrue(young.onGround() && !young.isNoGravity(),
						"does not land: " + state(young, parent)))
				.thenExecuteFor(200, () -> {
					besides(helper, young, parent);
					helper.assertTrue(young.getY() > parent.getY() - 0.5, "not on the ledge: " + state(young, parent));
				})
				.thenSucceed();
	}

	/** Grown up in the air behind its parent, it follows it no longer and soars on its own. */
	@GameTest(structure = PAD, environment = APART, maxTicks = 1200, padding = 48, skyAccess = true)
	public void onceGrownItSoarsOnItsOwn(GameTestHelper helper) {
		pad(helper);
		Grazer parent = grown(helper, Species.GRIFFON_VULTURE, PARENT);
		Grazer young = young(helper, Species.GRIFFON_VULTURE, YOUNG, "day");
		parent.automatic("day");
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(young.behaviour().equals(FOLLOW)
						&& parent.getY() > helper.absoluteVec(PARENT).y + 20, "does not follow: " + state(young, parent)))
				.thenExecute(() -> helper.assertTrue(young.growUp(), "has no room to grow up"))
				// It chooses again once its take_off has played out.
				.thenWaitUntil(() -> helper.assertTrue(young.behaviour().equals("soar"), "does not soar: "
						+ state(young, parent)))
				.thenExecuteFor(100, () -> helper.assertTrue(young.behaviour().equals("soar") && !parent.withYoung(),
						"does not soar: " + state(young, parent)))
				.thenSucceed();
	}

	/** With room for its parent only up there, it stays where it is instead of landing on it or circling. */
	@GameTest(structure = PAD, maxTicks = 400, padding = 48, skyAccess = true)
	public void withNoRoomByItsParentItStaysDown(GameTestHelper helper) {
		pad(helper);
		pillar(helper, 0, 4);
		Grazer parent = grown(helper, Species.GOLDEN_EAGLE, PARENT.add(0, 4, 0));
		Grazer young = young(helper, Species.GOLDEN_EAGLE, FAR, "morning");
		helper.onEachTick(() -> helper.assertTrue(!young.isNoGravity(), "flies up: " + state(young, parent)));
		helper.runAfterDelay(300, helper::succeed);
	}

	/** Its parent goes on soaring, and it is tired: it leaves it, comes down to its ledge and sleeps. */
	@GameTest(structure = PAD, environment = APART, maxTicks = 1600, padding = 48, skyAccess = true)
	public void aTiredYoungVultureSleepsWhileItsParentSoars(GameTestHelper helper) {
		Walls.open(helper);
		pad(helper);
		Grazer parent = grown(helper, Species.GRIFFON_VULTURE, PARENT);
		Grazer young = young(helper, Species.GRIFFON_VULTURE, YOUNG, "morning");
		parent.automatic("day");
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(young.behaviour().equals(FOLLOW) && young.getY() > parent.getY() - 12
						&& parent.getY() > helper.absoluteVec(PARENT).y + 20, "does not follow: " + state(young, parent)))
				.thenExecute(() -> {
					young.automatic("tired");
					// Hungrier than tired, but with no food in reach.
					young.drives(0.95, 0.9, false);
				})
				.thenWaitUntil(() -> helper.assertTrue(young.behaviour().equals("sleep") && young.onGround(),
						"does not sleep: " + state(young, parent)))
				.thenExecuteFor(100, () -> helper.assertTrue(young.behaviour().equals("sleep") && parent.isNoGravity(),
						"does not sleep on: " + state(young, parent)))
				.thenSucceed();
	}

	/** Hungry with a carcass in reach, it eats there before it goes back to its parent. */
	@GameTest(structure = PAD, maxTicks = 1600, padding = 48, skyAccess = true)
	public void aHungryYoungVultureEatsBeforeItFollows(GameTestHelper helper) {
		pad(helper);
		helper.setBlock(new BlockPos(5, 2, 20), Blocks.CARPET.pink());
		Grazer parent = grown(helper, Species.GRIFFON_VULTURE, PARENT);
		Grazer young = young(helper, Species.GRIFFON_VULTURE, new Vec3(8.5, 2, 18.5), "day");
		boolean[] ate = {false};
		helper.onEachTick(() -> {
			ate[0] |= young.action() != null && young.action().name().equals("eat_ground");
			helper.assertTrue(ate[0] || !young.behaviour().equals(FOLLOW), "follows hungry: " + state(young, parent));
		});
		helper.succeedWhen(() -> {
			helper.assertTrue(ate[0], "does not eat: " + state(young, parent));
			helper.assertTrue(young.distanceTo(parent) <= KEEP && young.onGround(), "does not go back: "
					+ state(young, parent));
		});
	}

	/** A threat comes before its parent: with a wolf between them it flies away from both. */
	@GameTest(structure = PAD, maxTicks = 400, padding = 48, skyAccess = true)
	public void aYoungVultureFleesFirst(GameTestHelper helper) {
		Walls.open(helper);
		pad(helper);
		helper.spawnWithNoFreeWill(EntityTypes.WOLF, FAR.add(4, 0, 0));
		Grazer parent = grown(helper, Species.GRIFFON_VULTURE, PARENT);
		Grazer young = young(helper, Species.GRIFFON_VULTURE, FAR, "morning");
		// Its first look for threats may come a think after the one for its parent.
		helper.startSequence()
				.thenIdle(20)
				.thenExecute(() -> helper.assertTrue(young.behaviour().equals("flee"), "does not flee: "
						+ state(young, parent)))
				// A heavy bird crouches before it leaps.
				.thenWaitUntil(() -> helper.assertTrue(young.isNoGravity(), "does not fly: " + state(young, parent)))
				.thenExecuteFor(40, () -> helper.assertTrue(young.behaviour().equals("flee") && young.isNoGravity(),
						"does not flee: " + state(young, parent)))
				.thenExecute(() -> helper.assertTrue(young.distanceTo(parent) > 14, "flees past the wolf: "
						+ state(young, parent)))
				.thenSucceed();
	}

	/** Left behind on the ground, where it would crawl about for a minute, a young bat flies to its parent and keeps to it. */
	@GameTest(structure = PAD, maxTicks = 1200, padding = 48, skyAccess = true)
	public void aYoungBatFliesToItsParentAndStaysAboutIt(GameTestHelper helper) {
		pad(helper);
		Grazer parent = grown(helper, Species.COMMON_PIPISTRELLE, PARENT);
		Grazer young = onTheGround(helper, parent, "dusk");
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(young.behaviour().equals(FOLLOW) && young.isNoGravity(),
						"does not follow: " + state(young, parent)))
				.thenWaitUntil(() -> helper.assertTrue(young.distanceTo(parent) <= KEEP, "does not get there: "
						+ state(young, parent)))
				// It flits about its parent now, where it would go as far as 32 blocks from its roost; it turns back in a
				// curve of a few blocks.
				.thenExecuteFor(600, () -> helper.assertTrue(young.distanceTo(parent) < BEYOND + 6,
						"strays: " + state(young, parent)))
				.thenSucceed();
	}

	/** Its parent hovers near it, nearer than it would follow on the ground: it goes up to it, not to a point of its own. */
	@GameTest(structure = PAD, maxTicks = 600, padding = 48, skyAccess = true)
	public void aYoungBatTakesOffStraightAfterItsParent(GameTestHelper helper) {
		pad(helper);
		Grazer parent = grown(helper, Species.COMMON_PIPISTRELLE, PARENT);
		Grazer young = young(helper, Species.COMMON_PIPISTRELLE, PARENT, "dusk");
		parent.setPos(parent.position().add(-6, 3, 0));
		parent.setNoGravity(true);
		young.setPos(parent.position().add(3, -3, 0));
		// Once there it flits about its parent as any young bat.
		helper.onEachTick(() -> helper.assertTrue(young.distanceTo(parent) < BEYOND, "flies off elsewhere: "
				+ state(young, parent)));
		helper.succeedWhen(() -> helper.assertTrue(young.isNoGravity() && young.distanceTo(parent) <= KEEP,
				"does not get there: " + state(young, parent)));
	}

	/** It feeds on the wing by its parent: hungry, its hunger falls while it goes after it. */
	@GameTest(structure = PAD, maxTicks = 1600, padding = 48, skyAccess = true)
	public void aHungryYoungBatFeedsByItsParent(GameTestHelper helper) {
		pad(helper);
		Grazer parent = grown(helper, Species.COMMON_PIPISTRELLE, PARENT);
		Grazer young = onTheGround(helper, parent, "evening");
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(young.behaviour().equals("hawk_insects")
						&& young.distanceTo(parent) <= KEEP, "does not feed by its parent: " + state(young, parent)))
				.thenWaitUntil(() -> {
					helper.assertTrue(young.distanceTo(parent) < BEYOND + 4, "strays: " + state(young, parent));
					helper.assertTrue(young.needs().hunger() < 0.1, "still hungry: " + state(young, parent));
				})
				.thenSucceed();
	}

	/** Tired, a young bat hangs at its roost and sleeps, its parent 14 blocks off. */
	@GameTest(structure = PAD, maxTicks = 800, padding = 48, skyAccess = true)
	public void aTiredYoungBatSleepsAtItsRoost(GameTestHelper helper) {
		pad(helper);
		Grazer parent = grown(helper, Species.COMMON_PIPISTRELLE, PARENT);
		Grazer young = young(helper, Species.COMMON_PIPISTRELLE, FAR, "night");
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(young.behaviour().equals("sleep"), "does not sleep: "
						+ state(young, parent)))
				.thenExecuteFor(200, () -> helper.assertTrue(young.behaviour().equals("sleep"), "does not sleep on: "
						+ state(young, parent)))
				.thenSucceed();
	}

	/** Out of its sight but not out of its hearing, a young bat still finds back to its parent. */
	@GameTest(structure = PAD, maxTicks = 800, padding = 48, skyAccess = true)
	public void aYoungBatFindsBackFromBeyondItsSight(GameTestHelper helper) {
		pad(helper);
		Grazer parent = grown(helper, Species.COMMON_PIPISTRELLE, PARENT);
		// Hovering past the end of the pad, further than a pipistrelle sees (16 blocks).
		parent.setPos(helper.absoluteVec(new Vec3(36.5, 8, 12.5)));
		parent.setNoGravity(true);
		Grazer young = young(helper, Species.COMMON_PIPISTRELLE, FAR, "dusk");
		young.setPos(helper.absoluteVec(new Vec3(6.5, 8, 12.5)));
		young.setNoGravity(true);
		young.setBornTo(parent);
		helper.startSequence()
				.thenIdle(20)
				.thenExecute(() -> helper.assertTrue(young.behaviour().equals(FOLLOW) && young.distanceTo(parent) > 16,
						"does not follow: " + state(young, parent)))
				.thenWaitUntil(() -> helper.assertTrue(young.distanceTo(parent) <= KEEP, "does not get there: "
						+ state(young, parent)))
				.thenSucceed();
	}

	/** On the ground beside its parent, a young one that then is 10 blocks from it, away from its roost's block. */
	private static Grazer onTheGround(GameTestHelper helper, Grazer parent, String setting) {
		Grazer young = young(helper, Species.COMMON_PIPISTRELLE, PARENT, setting);
		young.setPos(parent.position().add(-10, 0, 0));
		return young;
	}

	private static void besides(GameTestHelper helper, Grazer young, Grazer parent) {
		helper.assertTrue(young.onGround() && !young.isNoGravity(), "takes off again: " + state(young, parent));
		helper.assertTrue(young.distanceTo(parent) <= KEEP + 0.1, "not by its parent: " + state(young, parent));
		helper.assertFalse(young.getBoundingBox().intersects(parent.getBoundingBox()), "on its parent: "
				+ state(young, parent));
	}

	private static String state(Grazer young, Grazer parent) {
		return young.behaviour() + " " + young.position().subtract(parent.position()) + " from its parent ("
				+ parent.behaviour() + "): " + young.reason();
	}

	private static void pad(GameTestHelper helper) {
		for (int x = 0; x < PAD_SIZE; x++) {
			for (int z = 0; z < PAD_SIZE; z++) {
				helper.setBlock(x, 1, z, Blocks.STONE);
			}
		}
		// A soaring bird circles past the pad.
		BlockPos centre = helper.absolutePos(new BlockPos(12, 2, 12));
		for (int x = (centre.getX() - 60) >> 4; x <= (centre.getX() + 60) >> 4; x++) {
			for (int z = (centre.getZ() - 60) >> 4; z <= (centre.getZ() + 60) >> 4; z++) {
				helper.getLevel().setChunkForced(x, z, true);
			}
		}
	}

	/** Under its parent, this many blocks high, with this much room round it. */
	private static void pillar(GameTestHelper helper, int around, int high) {
		BlockPos foot = BlockPos.containing(PARENT);
		for (BlockPos pos : BlockPos.betweenClosed(foot.offset(-around, 0, -around), foot.offset(around, high - 1, around))) {
			helper.setBlock(pos, Blocks.STONE);
		}
	}

	/** Pushed clear during a bite, it must come back before it can feed. */
	@GameTest(structure = PAD, maxTicks = 1200, padding = 160, skyAccess = true)
	public void aVulturePushedOffItsMealHasToReturn(GameTestHelper helper) {
		Walls.open(helper);
		pad(helper);
		helper.setBlock(12, 2, 12, Blocks.CARPET.pink());
		Grazer bird = helper.spawnWithNoFreeWill(Species.GRIFFON_VULTURE, new Vec3(11.5, 2, 12.5));
		bird.automatic("day");
		bird.drives(0.9, 0, false);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(bird.isHeld() && bird.action().name().equals("eat_ground"),
						"never started eating: " + bird.reason()))
				.thenExecute(() -> bird.snapTo(helper.absoluteVec(new Vec3(8.5, 2, 12.5))))
				.thenExecuteAfter(2, () -> {
					helper.assertTrue(bird.action() == null || !bird.action().name().equals("eat_ground"),
							"still eating away from the carcass");
					helper.assertTrue(bird.needs().hunger() > 0.8, "got credit for an interrupted meal");
				})
				.thenWaitUntil(() -> helper.assertTrue(bird.needs().hunger() < 0.1, "did not finish: " + bird.reason()))
				.thenExecute(() -> helper.assertTrue(bird.position().distanceTo(helper.absoluteVec(new Vec3(12.5, 2, 12.5)))
						<= FlightRoutine.AT_FOOD, "ate without returning to the carcass"))
				.thenSucceed();
	}

	/** Four come down to one carcass from all sides: each eats at it, on a place of its own. */
	@GameTest(structure = PAD, maxTicks = 2400, padding = 160, skyAccess = true)
	public void eachVultureHasItsOwnPlaceAtACarcass(GameTestHelper helper) {
		eatApart(helper, 500, new Vec3(4.5, 2, 4.5), new Vec3(20.5, 2, 4.5), new Vec3(4.5, 2, 20.5), new Vec3(20.5, 2, 20.5));
	}

	/** Two from the same side, down on it nearly together. */
	@GameTest(structure = PAD, maxTicks = 2400, padding = 160, skyAccess = true)
	public void twoVulturesDownTogetherHaveTheirOwnPlaces(GameTestHelper helper) {
		eatApart(helper, 500, new Vec3(4.5, 2, 4.5), new Vec3(4.5, 2, 5.5));
	}

	/** On the ground from the start, the same way: they walk there. */
	@GameTest(structure = PAD, maxTicks = 2400, padding = 160, skyAccess = true)
	public void vulturesOnFootHaveTheirOwnPlaces(GameTestHelper helper) {
		eatApart(helper, 1, new Vec3(6.5, 2, 12.5), new Vec3(5.9, 2, 12.5), new Vec3(5.3, 2, 12.5));
	}

	/** So far from the other tests that none soars over to their carcass. */
	private static void eatApart(GameTestHelper helper, int lies, Vec3... from) {
		Walls.open(helper);
		pad(helper);
		Vec3 carcass = helper.absoluteVec(new Vec3(12.5, 2, 12.5));
		var birds = new ArrayList<Grazer>();
		var ate = new HashSet<Grazer>();
		for (Vec3 at : from) {
			Grazer bird = helper.spawnWithNoFreeWill(Species.GRIFFON_VULTURE, at);
			bird.automatic("day");
			bird.drives(0.9, 0, false);
			birds.add(bird);
		}
		// They soar until there is one.
		helper.runAtTickTime(lies, () -> helper.setBlock(12, 2, 12, Blocks.CARPET.pink()));
		helper.onEachTick(() -> {
			var eating = birds.stream().filter(b -> b.onGround() && b.action() != null
					&& b.action().name().equals("eat_ground")).toList();
			for (Grazer bird : eating) {
				ate.add(bird);
				// The corner of the blocks round it, and the 0.6 blocks a landing may be off.
				helper.assertTrue(bird.position().distanceTo(carcass) <= Math.sqrt(2) + 0.6,
						"eats away from the carcass: " + bird.position().subtract(carcass));
				helper.assertTrue(eating.stream().allMatch(o -> o == bird || o.distanceTo(bird) > 0.7),
						"eat on one place: " + eating.stream().map(b -> b.position().subtract(carcass)).toList());
			}
		});
		helper.runAtTickTime(2300, () -> {
			helper.assertTrue(ate.size() == birds.size(), "only " + ate.size() + " ate");
			helper.succeed();
		});
	}

	private static Grazer grown(GameTestHelper helper, EntityType<Grazer> type, Vec3 at) {
		Grazer mob = helper.spawnWithNoFreeWill(type, at);
		mob.manual();
		return mob;
	}

	private static Grazer young(GameTestHelper helper, EntityType<Grazer> type, Vec3 at, String setting) {
		Grazer mob = helper.spawnWithNoFreeWill(type, at);
		mob.setForm(AnimatedMob.YOUNG);
		mob.automatic(setting);
		return mob;
	}
}
