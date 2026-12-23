package brutalvanilla.lab.test;

import static brutalvanilla.lab.test.TemptGameTest.ground;
import static brutalvanilla.lab.test.TemptGameTest.move;
import static brutalvanilla.lab.test.TemptGameTest.player;
import static brutalvanilla.lab.test.TemptGameTest.remove;

import brutalvanilla.lab.LabAnimal;
import brutalvanilla.lab.Species;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** An owned parrot sits on its owner's shoulder ({@code [owner] shoulder}, #385). */
public final class ShoulderGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";

	@GameTest(structure = PAD, maxTicks = 1200, padding = 40)
	public void anOwnedParrotPerchesOnItsOwnersShoulder(GameTestHelper helper) {
		ground(helper);
		LabAnimal parrot = parrot(helper);
		ServerPlayer player = player(helper, 12, Items.STICK);
		parrot.setOwner(player);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(perches(parrot, player), state(parrot, player)))
				.thenExecuteFor(100, () -> {
					Vec3 off = parrot.position().subtract(player.position());
					helper.assertTrue(parrot.getVehicle() == player && parrot.behaviour().equals("perch")
							&& off.y > 1.2 && off.y < 1.6 && off.horizontalDistance() > 0.25 && off.horizontalDistance() < 0.5,
							state(parrot, player) + " at " + off);
				})
				.thenExecute(() -> {
					helper.assertTrue(!parrot.isPickable() && !parrot.isInWall(), "in its owner's way");
					helper.assertTrue(!parrot.hurtServer(helper.getLevel(), helper.getLevel().damageSources().playerAttack(player), 4)
							&& parrot.getHealth() == parrot.getMaxHealth() && parrot.getVehicle() == player, "its owner's sweep hits it");
					// A chunk saved now holds it, and one loaded from that is off the shoulder and out of its clip.
					var saved = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, helper.getLevel().registryAccess());
					helper.assertTrue(parrot.shouldBeSaved() && parrot.save(saved), "left out of its chunk");
					parrot.discard();
					helper.assertTrue(player.getPassengers().isEmpty(), "still carried");
					LabAnimal loaded = parrot(helper);
					loaded.load(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(),
							saved.buildResult()));
					loaded.automatic("morning");
					remove(helper, player);
					helper.runAfterDelay(100, () -> {
						helper.assertTrue(player.getUUID().equals(loaded.ownerId()) && !loaded.isPassenger()
								&& loaded.action() == null, state(loaded, player));
						helper.succeed();
					});
				});
	}

	@GameTest(structure = PAD, maxTicks = 1200, padding = 40)
	public void aParrotKeepsOffAStrangersShoulder(GameTestHelper helper) {
		ground(helper);
		LabAnimal parrot = parrot(helper);
		ServerPlayer owner = player(helper, 12, Items.STICK);
		parrot.setOwner(owner);
		remove(helper, owner);
		ServerPlayer stranger = player(helper, 12, Items.STICK);
		helper.startSequence()
				.thenExecuteFor(100, () -> helper.assertTrue(!parrot.isPassenger(), state(parrot, stranger)))
				.thenExecute(() -> {
					parrot.setOwner(stranger);
					move(helper, stranger, (int) Math.floor(helper.relativeVec(parrot.position()).x) + 1);
				})
				.thenWaitUntil(() -> helper.assertTrue(perches(parrot, stranger), state(parrot, stranger)))
				.thenExecute(() -> remove(helper, stranger))
				.thenSucceed();
	}

	/** Told to sit, it stays off and gets off; a jump of its owner's gets it off for a while. */
	@GameTest(structure = PAD, maxTicks = 2400, padding = 40)
	public void aParrotGetsOffAndStaysAnOwnedParrot(GameTestHelper helper) {
		ground(helper);
		LabAnimal parrot = parrot(helper);
		ServerPlayer player = player(helper, 12, Items.STICK);
		parrot.setOwner(player);
		parrot.setSitting(true);
		helper.startSequence()
				.thenExecuteFor(100, () -> helper.assertTrue(!parrot.isPassenger(), state(parrot, player)))
				.thenExecute(() -> parrot.setSitting(false))
				.thenWaitUntil(() -> comesUp(helper, parrot, player))
				.thenExecute(() -> player.fallDistance = 1)
				.thenWaitUntil(() -> helper.assertTrue(!parrot.isPassenger() && player.getPassengers().isEmpty(),
						state(parrot, player)))
				.thenExecute(() -> player.fallDistance = 0)
				.thenExecuteFor(100, () -> helper.assertTrue(!parrot.isPassenger(), state(parrot, player)))
				.thenExecute(() -> helper.assertTrue(player.getUUID().equals(parrot.ownerId()) && parrot.isAlive()
						&& (parrot.action() == null || !parrot.action().name().equals("perch")), state(parrot, player)))
				.thenWaitUntil(() -> comesUp(helper, parrot, player))
				.thenExecute(() -> parrot.setSitting(true))
				.thenWaitUntil(() -> helper.assertTrue(!parrot.isPassenger() && !parrot.behaviour().equals("perch"),
						state(parrot, player)))
				.thenExecute(() -> remove(helper, player))
				.thenSucceed();
	}

	@GameTest(structure = PAD, maxTicks = 1200, padding = 40)
	public void aParrotIsUnhurtAsItsOwnerDrops(GameTestHelper helper) {
		ground(helper);
		LabAnimal parrot = parrot(helper);
		ServerPlayer player = player(helper, 12, Items.STICK);
		parrot.setOwner(player);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(perches(parrot, player), state(parrot, player)))
				.thenExecute(() -> player.snapTo(player.position().add(0, 12, 0)))
				.thenExecuteAfter(5, () -> player.fallDistance = 1)
				.thenWaitUntil(() -> helper.assertTrue(!parrot.isPassenger() && parrot.onGround(), state(parrot, player)))
				.thenExecute(() -> {
					helper.assertTrue(parrot.getHealth() == parrot.getMaxHealth(), "hurt by the fall");
					remove(helper, player);
				})
				.thenSucceed();
	}

	@GameTest(structure = PAD, maxTicks = 1200, padding = 40)
	public void aParrotStaysBehindOnceWhenItsOwnerLeaves(GameTestHelper helper) {
		ground(helper);
		LabAnimal parrot = parrot(helper);
		ServerPlayer player = player(helper, 12, Items.STICK);
		parrot.setOwner(player);
		AABB pad = new AABB(helper.absoluteVec(Vec3.ZERO), helper.absoluteVec(new Vec3(25, 8, 25)));
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(perches(parrot, player), state(parrot, player)))
				.thenExecute(() -> remove(helper, player))
				.thenExecuteAfter(40, () -> {
					var parrots = helper.getLevel().getEntitiesOfClass(LabAnimal.class, pad, o -> o.getType() == Species.PARROT);
					helper.assertTrue(parrots.size() == 1 && parrots.get(0) == parrot && parrot.isAlive()
							&& !parrot.isPassenger() && parrot.shouldBeSaved() && parrot.action() == null,
							parrots.size() + " parrots, " + state(parrot, player));
				})
				.thenSucceed();
	}

	private static LabAnimal parrot(GameTestHelper helper) {
		LabAnimal parrot = helper.spawn(Species.PARROT, new Vec3(10.5, 2, 12.5));
		parrot.automatic("morning");
		parrot.drives(0, 0, false);
		return parrot;
	}

	/** Its owner goes after it, as it wanders further than it gets on from while it may not. */
	private static void comesUp(GameTestHelper helper, LabAnimal parrot, ServerPlayer player) {
		if (!parrot.isPassenger() && parrot.distanceTo(player) > 2.5) {
			player.snapTo(parrot.position().add(1.5, 0, 0));
		}
		helper.assertTrue(perches(parrot, player), state(parrot, player));
	}

	private static boolean perches(LabAnimal parrot, ServerPlayer player) {
		return parrot.getVehicle() == player && parrot.action() != null && parrot.action().name().equals("perch")
				&& parrot.isHeld();
	}

	private static String state(LabAnimal parrot, ServerPlayer player) {
		return parrot.behaviour() + ", " + parrot.reason() + ", riding " + parrot.getVehicle() + ", "
				+ (parrot.action() == null ? "no clip" : parrot.action().name()) + ", " + parrot.distanceTo(player)
				+ " from the player";
	}
}
