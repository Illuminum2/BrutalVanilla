package brutalvanilla.lab.test;

import static brutalvanilla.lab.test.TemptGameTest.ground;
import static brutalvanilla.lab.test.TemptGameTest.move;
import static brutalvanilla.lab.test.TemptGameTest.player;
import static brutalvanilla.lab.test.TemptGameTest.remove;

import brutalvanilla.lab.LabAnimal;
import brutalvanilla.lab.Species;
import java.util.ArrayList;
import java.util.List;
import java.util.function.UnaryOperator;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.NameAndId;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Portal;
import net.minecraft.world.level.portal.TeleportTransition;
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

	/** Its owner goes through a nether portal: it gets off in it and goes through after them. */
	@GameTest(structure = PAD, maxTicks = 1200, padding = 40)
	public void aParrotIsNeitherLostNorDoubledInAPortal(GameTestHelper helper) {
		staysOne(helper, player -> {
			BlockPos feet = player.blockPosition();
			helper.getLevel().setBlock(feet, Blocks.NETHER_PORTAL.defaultBlockState(), Block.UPDATE_CLIENTS);
			var through = ((Portal) Blocks.NETHER_PORTAL).getPortalDestination(helper.getLevel(), player, feet);
			helper.assertTrue(through != null && through.newLevel().dimension() == Level.NETHER, "no way through");
			player.teleport(through);
			helper.assertTrue(player.level().dimension() == Level.NETHER, "not through");
			return player;
		});
	}

	/** As by a command, with no portal to go after them through. */
	@GameTest(structure = PAD, maxTicks = 1200, padding = 40)
	public void aParrotStaysBehindOnceWhenItsOwnerChangesDimension(GameTestHelper helper) {
		staysOne(helper, player -> {
			ServerLevel end = helper.getLevel().getServer().getLevel(Level.END);
			player.teleport(new TeleportTransition(end, new Vec3(0, 100, 0), Vec3.ZERO, 0, 0, TeleportTransition.DO_NOTHING));
			helper.assertTrue(player.level() == end, "not there");
			return player;
		});
	}

	/** As through an end gateway: it stays on, and is there again once the chunks at the other end have loaded. */
	@GameTest(structure = PAD, maxTicks = 40000, padding = 40)
	public void aParrotGoesAlongWithinADimension(GameTestHelper helper) {
		staysOne(helper, player -> {
			player.teleport(new TeleportTransition(helper.getLevel(), player.position().add(0, 0, 5000), Vec3.ZERO, 0, 0,
					TeleportTransition.DO_NOTHING));
			// Loads the chunks there, as the client's answer does in the game.
			helper.getLevel().getChunkSource().move(player);
			return player;
		});
	}

	@GameTest(structure = PAD, maxTicks = 1200, padding = 40)
	public void aParrotOutlivesItsOwner(GameTestHelper helper) {
		staysOne(helper, player -> {
			// A blow does nothing to a player whose client has not loaded, as this one's never does.
			player.setHealth(0);
			player.die(helper.getLevel().damageSources().genericKill());
			return helper.getLevel().getServer().getPlayerList().respawn(player, false, Entity.RemovalReason.KILLED);
		});
	}

	/** The player's file is saved with it on their shoulder, and must not bring a second one back. */
	@GameTest(structure = PAD, maxTicks = 1200, padding = 40)
	public void aParrotIsNotDoubledWhenItsOwnerComesBack(GameTestHelper helper) {
		staysOne(helper, player -> {
			remove(helper, player);
			var saved = helper.getLevel().getServer().getPlayerList().loadPlayerData(new NameAndId(player.getGameProfile()));
			helper.assertTrue(saved.isPresent() && saved.get().contains("Passengers"), "saved without it");
			ServerPlayer back = player(helper, player.getGameProfile(), 20, Items.STICK);
			back.load(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), saved.get()));
			return back;
		});
	}

	/** It perches, its owner goes away (and is another player object after that), and for 5 seconds it is there just once. */
	private static void staysOne(GameTestHelper helper, UnaryOperator<ServerPlayer> goes) {
		ground(helper);
		LabAnimal parrot = parrot(helper);
		ServerPlayer player = player(helper, 12, Items.STICK);
		parrot.setOwner(player);
		ServerPlayer[] after = new ServerPlayer[1];
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(perches(parrot, player), state(parrot, player)))
				.thenExecute(() -> after[0] = goes.apply(player))
				// Until then nothing there is in the world's list.
				.thenWaitUntil(() -> helper.assertTrue(after[0].level().areEntitiesLoaded(after[0].chunkPosition().pack()),
						"its owner's chunk does not load"))
				.thenIdle(2)
				.thenExecuteFor(100, () -> {
					var all = owned(helper, player);
					helper.assertTrue(all.size() == 1 && all.get(0).getUUID().equals(parrot.getUUID()) && all.get(0).isAlive()
							&& all.get(0).shouldBeSaved(), all.size() + " parrots: " + all);
					Entity on = all.get(0).getVehicle();
					helper.assertTrue(on == null || on == after[0] && on.level() == all.get(0).level(), "still on " + on);
				})
				.thenExecute(() -> {
					helper.assertTrue(after[0].level().dimension() != Level.NETHER
							|| owned(helper, player).get(0).level() == after[0].level(), "not through the portal after its owner");
					remove(helper, after[0]);
				})
				.thenSucceed();
	}

	/** This player's parrots in every dimension. */
	private static List<LabAnimal> owned(GameTestHelper helper, ServerPlayer player) {
		List<LabAnimal> all = new ArrayList<>();
		for (ServerLevel level : helper.getLevel().getServer().getAllLevels()) {
			for (Entity entity : level.getAllEntities()) {
				if (entity instanceof LabAnimal animal && player.getUUID().equals(animal.ownerId())) {
					all.add(animal);
				}
			}
		}
		return all;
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
