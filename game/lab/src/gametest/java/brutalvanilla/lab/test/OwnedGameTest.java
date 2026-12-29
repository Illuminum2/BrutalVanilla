package brutalvanilla.lab.test;

import static brutalvanilla.lab.test.TemptGameTest.ground;
import static brutalvanilla.lab.test.TemptGameTest.move;
import static brutalvanilla.lab.test.TemptGameTest.player;
import static brutalvanilla.lab.test.TemptGameTest.remove;
import static brutalvanilla.lab.test.TemptGameTest.responds;

import brutalvanilla.lab.LabAnimal;
import brutalvanilla.lab.Species;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.Vec3;

/** A tamed animal follows its owner and sits when told to ({@code [owner] tame}, #385). */
public final class OwnedGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";

	@GameTest(structure = PAD, maxTicks = 1200, padding = 40)
	public void aCatFollowsItsOwnerAndStopsShort(GameTestHelper helper) {
		ground(helper);
		LabAnimal cat = animal(helper, Species.DOMESTIC_CAT, 4);
		ServerPlayer player = player(helper, 18, Items.STICK);
		cat.setOwner(player);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(cat.behaviour().equals("follow_owner"), state(cat, player)))
				.thenWaitUntil(() -> helper.assertTrue(!cat.behaviour().equals("follow_owner") && cat.distanceTo(player) <= 3,
						state(cat, player)))
				// Its owner is no threat to it, food or not.
				.thenExecuteFor(100, () -> helper.assertTrue(!responds(cat), state(cat, player)))
				.thenExecute(() -> remove(helper, player))
				.thenSucceed();
	}

	@GameTest(structure = PAD, maxTicks = 1600, padding = 40)
	public void aCatWithNoWayToItsOwnerStillSleeps(GameTestHelper helper) {
		ground(helper);
		LabAnimal cat = animal(helper, Species.DOMESTIC_CAT, 8);
		ServerPlayer player = player(helper, 9, Items.STICK);
		player.snapTo(helper.absoluteVec(new Vec3(9.5, 16, 12.5)));
		cat.setOwner(player);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(cat.behaviour().equals("follow_owner"), state(cat, player)))
				.thenExecute(() -> cat.drives(0, 0.9, false))
				.thenWaitUntil(() -> helper.assertTrue(asleep(cat), state(cat, player)))
				.thenExecute(() -> remove(helper, player))
				.thenSucceed();
	}

	/** Its sleep's held clip comes back with it, and the order must still get it up. */
	@GameTest(structure = PAD, maxTicks = 2400, padding = 40)
	public void aCatToldToSitInItsSleepSitsAfterAReload(GameTestHelper helper) {
		ground(helper);
		LabAnimal cat = animal(helper, Species.DOMESTIC_CAT, 8);
		ServerPlayer player = player(helper, 12, Items.STICK);
		cat.setOwner(player);
		cat.drives(0, 0.9, false);
		LabAnimal[] loaded = {null};
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(asleep(cat) && cat.isHeld(), state(cat, player)))
				.thenExecute(() -> {
					cat.setSitting(true);
					loaded[0] = reload(helper, cat);
				})
				.thenWaitUntil(() -> helper.assertTrue(sits(loaded[0]), state(loaded[0], player)))
				.thenExecute(() -> remove(helper, player))
				.thenSucceed();
	}

	@GameTest(structure = PAD, maxTicks = 1200, padding = 40)
	public void anOwnedWolfSitsUntilToldToStand(GameTestHelper helper) {
		ground(helper);
		LabAnimal wolf = animal(helper, Species.GREY_WOLF, 4);
		ServerPlayer player = player(helper, 8, Items.STICK);
		wolf.setOwner(player);
		wolf.setSitting(true);
		Vec3[] at = {null};
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(sits(wolf), state(wolf, player)))
				.thenExecute(() -> {
					at[0] = wolf.position();
					wolf.drives(0.9, 0.9, true);
					move(helper, player, 22);
				})
				.thenExecuteFor(200, () -> helper.assertTrue(sits(wolf) && wolf.position().distanceTo(at[0]) < 0.5,
						state(wolf, player)))
				.thenExecute(() -> {
					wolf.drives(0, 0, false);
					wolf.setSitting(false);
				})
				.thenWaitUntil(() -> helper.assertTrue(wolf.behaviour().equals("follow_owner"), state(wolf, player)))
				.thenWaitUntil(() -> helper.assertTrue(wolf.distanceTo(player) <= 3, state(wolf, player)))
				.thenExecute(() -> remove(helper, player))
				.thenSucceed();
	}

	/** A hit from its owner gets it up as a threat does, and it sits down again after. */
	@GameTest(structure = PAD, maxTicks = 2400, padding = 40)
	public void aHitBreaksTheSit(GameTestHelper helper) {
		ground(helper);
		LabAnimal cat = animal(helper, Species.DOMESTIC_CAT, 8);
		ServerPlayer player = player(helper, 12, Items.STICK);
		cat.setOwner(player);
		cat.setSitting(true);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(sits(cat), state(cat, player)))
				.thenExecute(() -> cat.hurtServer(helper.getLevel(), helper.getLevel().damageSources().playerAttack(player), 1))
				.thenWaitUntil(() -> helper.assertTrue(responds(cat), state(cat, player)))
				.thenExecute(() -> move(helper, player, 24))
				.thenWaitUntil(() -> helper.assertTrue(sits(cat), state(cat, player)))
				.thenExecute(() -> remove(helper, player))
				.thenSucceed();
	}

	@GameTest(structure = PAD, maxTicks = 1200, padding = 40)
	public void aWolfGetsASittingCatUp(GameTestHelper helper) {
		ground(helper);
		LabAnimal cat = animal(helper, Species.DOMESTIC_CAT, 8);
		ServerPlayer player = player(helper, 12, Items.STICK);
		cat.setOwner(player);
		cat.setSitting(true);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(sits(cat), state(cat, player)))
				.thenExecute(() -> helper.spawnWithNoFreeWill(EntityTypes.WOLF, new Vec3(8.5, 2, 15.5)))
				.thenWaitUntil(() -> helper.assertTrue(responds(cat), state(cat, player)))
				.thenExecute(() -> remove(helper, player))
				.thenSucceed();
	}

	@GameTest(structure = PAD, maxTicks = 1200, padding = 40)
	public void ownerAndSitAreSaved(GameTestHelper helper) {
		ground(helper);
		LabAnimal cat = animal(helper, Species.DOMESTIC_CAT, 8);
		ServerPlayer player = player(helper, 12, Items.STICK);
		cat.setOwner(player);
		cat.setSitting(true);
		LabAnimal[] loaded = {null};
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(sits(cat), state(cat, player)))
				.thenExecute(() -> {
					loaded[0] = reload(helper, cat);
					helper.assertTrue(player.getUUID().equals(loaded[0].ownerId()) && loaded[0].isSitting(), "not saved");
				})
				.thenExecuteAfter(20, () -> helper.assertTrue(sits(loaded[0]), state(loaded[0], player)))
				.thenExecute(() -> loaded[0].setSitting(false))
				.thenWaitUntil(() -> helper.assertTrue(!sits(loaded[0]) && loaded[0].action() == null,
						state(loaded[0], player)))
				.thenExecute(() -> remove(helper, player))
				.thenSucceed();
	}

	@GameTest(structure = PAD, maxTicks = 600, padding = 40)
	public void anAlarmAboutItsOwnerIsIgnored(GameTestHelper helper) {
		ground(helper);
		LabAnimal horse = animal(helper, Species.HORSE, 8);
		// A donkey, as one of its own kind that flees the player would take the horse with it.
		LabAnimal other = helper.spawn(Species.DONKEY, new Vec3(8.5, 2, 16.5));
		ServerPlayer player = player(helper, 14, Items.STICK);
		horse.setOwner(player);
		helper.startSequence()
				.thenExecute(() -> {
					other.earTarget(player);
					horse.hear("alarm", other);
				})
				.thenExecuteFor(40, () -> helper.assertTrue(!responds(horse), state(horse, player)))
				.thenExecute(() -> remove(helper, player))
				.thenSucceed();
	}

	/** Without an owner it takes no order, and a player is a threat or nothing as before. */
	@GameTest(structure = PAD, maxTicks = 600, padding = 40)
	public void aWildCatTakesNoOrder(GameTestHelper helper) {
		ground(helper);
		LabAnimal cat = animal(helper, Species.DOMESTIC_CAT, 8);
		ServerPlayer player = player(helper, 12, Items.STICK);
		cat.setSitting(true);
		helper.startSequence()
				.thenExecute(() -> helper.assertTrue(!cat.isSitting() && cat.ownerId() == null, "took an order"))
				.thenWaitUntil(() -> helper.assertTrue(responds(cat), state(cat, player)))
				.thenExecute(() -> remove(helper, player))
				.thenSucceed();
	}

	/** Once each time they have been apart, not again while its owner stays. */
	@GameTest(structure = PAD, maxTicks = 1600, padding = 40)
	public void aCatGreetsItsOwnerOnceTheyAreTogether(GameTestHelper helper) {
		ground(helper);
		LabAnimal cat = animal(helper, Species.DOMESTIC_CAT, 4);
		cat.drives(0, 0, false);
		ServerPlayer player = player(helper, 18, Items.STICK);
		cat.setOwner(player);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(cat.behaviour().equals("greet") && cat.distanceTo(player) <= 3.5
						&& cat.action().name().equals("rub"), state(cat, player)))
				.thenWaitUntil(() -> helper.assertTrue(!cat.behaviour().equals("greet"), state(cat, player)))
				.thenExecuteFor(200, () -> helper.assertTrue(!cat.behaviour().equals("greet"), "greets again"))
				.thenExecute(() -> remove(helper, player))
				.thenSucceed();
	}

	/** It bites what hurt its owner, a golem here, which it would run from for its own sake. */
	@GameTest(structure = PAD, maxTicks = 800, padding = 40)
	public void aWolfTurnsOnWhatHurtsItsOwner(GameTestHelper helper) {
		ground(helper);
		LabAnimal wolf = animal(helper, Species.GREY_WOLF, 6);
		wolf.drives(0, 0, false);
		ServerPlayer player = player(helper, 9, Items.STICK);
		wolf.setOwner(player);
		// The test level is creative, whose players nothing hurts.
		player.getAbilities().invulnerable = false;
		LivingEntity golem = helper.spawnWithNoFreeWill(EntityTypes.IRON_GOLEM, new Vec3(14.5, 2, 12.5));
		helper.startSequence()
				.thenExecuteFor(60, () -> helper.assertTrue(!wolf.behaviour().equals("defend"), state(wolf, player)))
				.thenWaitUntil(() -> {
					player.hurtServer(helper.getLevel(), helper.getLevel().damageSources().mobAttack(golem), 1);
					helper.assertTrue(wolf.behaviour().equals("defend"), state(wolf, player));
				})
				.thenWaitUntil(() -> helper.assertTrue(golem.getHealth() < golem.getMaxHealth(), state(wolf, player)))
				.thenExecute(() -> remove(helper, player))
				.thenSucceed();
	}

	@GameTest(structure = PAD, maxTicks = 600, padding = 40)
	public void aWolfToldToSitDoesNotDefend(GameTestHelper helper) {
		ground(helper);
		LabAnimal wolf = animal(helper, Species.GREY_WOLF, 6);
		wolf.drives(0, 0, false);
		ServerPlayer player = player(helper, 9, Items.STICK);
		wolf.setOwner(player);
		// The test level is creative, whose players nothing hurts.
		player.getAbilities().invulnerable = false;
		wolf.setSitting(true);
		LivingEntity golem = helper.spawnWithNoFreeWill(EntityTypes.IRON_GOLEM, new Vec3(14.5, 2, 12.5));
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(sits(wolf), state(wolf, player)))
				.thenExecuteFor(60, () -> {
					player.hurtServer(helper.getLevel(), helper.getLevel().damageSources().mobAttack(golem), 1);
					helper.assertTrue(sits(wolf), state(wolf, player));
				})
				.thenExecute(() -> remove(helper, player))
				.thenSucceed();
	}

	private static LabAnimal animal(GameTestHelper helper, EntityType<? extends LabAnimal> species, int x) {
		LabAnimal animal = helper.spawn(species, new Vec3(x + 0.5, 2, 12.5));
		animal.automatic("morning");
		return animal;
	}

	private static LabAnimal reload(GameTestHelper helper, LabAnimal cat) {
		var saved = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, helper.getLevel().registryAccess());
		cat.saveWithoutId(saved);
		cat.discard();
		LabAnimal loaded = animal(helper, Species.DOMESTIC_CAT, 8);
		loaded.load(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), saved.buildResult()));
		loaded.automatic("morning");
		return loaded;
	}

	private static boolean asleep(LabAnimal animal) {
		return animal.action() != null && animal.action().name().equals("sleep");
	}

	private static boolean sits(LabAnimal animal) {
		return animal.behaviour().equals("sit") && animal.action() != null && animal.action().name().equals("sit");
	}

	private static String state(LabAnimal animal, ServerPlayer player) {
		return animal.behaviour() + ", " + animal.reason() + ", " + animal.distanceTo(player) + " from the player";
	}
}
