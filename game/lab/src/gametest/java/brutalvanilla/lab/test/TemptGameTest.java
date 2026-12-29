package brutalvanilla.lab.test;

import brutalvanilla.lab.LabAnimal;
import brutalvanilla.lab.Species;
import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** An animal follows a player who holds its food ({@code [owner] tempt}, #385), and takes that player for no threat. */
public final class TemptGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int PAD_SIZE = 25;

	@GameTest(structure = PAD, maxTicks = 1200, padding = 40)
	public void aCowFollowsAPlayerWithWheatAndStopsShort(GameTestHelper helper) {
		ground(helper);
		LabAnimal cow = animal(helper, Species.CATTLE, 4);
		ServerPlayer player = player(helper, 12, Items.WHEAT);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(cow.behaviour().equals("tempt") && cow.distanceTo(player) <= 3
						&& cow.getNavigation().isDone(), state(cow, player)))
				.thenExecuteFor(60, () -> helper.assertTrue(cow.behaviour().equals("tempt")
						&& cow.distanceTo(player) > 1.5, state(cow, player)))
				.thenExecute(() -> move(helper, player, 19))
				.thenWaitUntil(() -> helper.assertTrue(cow.distanceTo(player) <= 3, state(cow, player)))
				.thenExecute(() -> player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY))
				// Without the wheat that player is a threat again.
				.thenWaitUntil(() -> helper.assertTrue(responds(cow), state(cow, player)))
				.thenExecute(() -> remove(helper, player))
				.thenSucceed();
	}

	/** A grazing cow leaves its grass for the wheat in the other hand, and a hit from that player ends it. */
	@GameTest(structure = PAD, maxTicks = 1200, padding = 40)
	public void aGrazerComesAndAHitEndsIt(GameTestHelper helper) {
		ground(helper);
		LabAnimal cow = animal(helper, Species.CATTLE, 4);
		cow.drives(0.8, 0, false);
		ServerPlayer[] player = {null};
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(cow.behaviour().equals("graze"), cow.behaviour()))
				.thenExecute(() -> {
					player[0] = player(helper, 12, Items.AIR);
					player[0].setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.WHEAT));
				})
				.thenWaitUntil(() -> helper.assertTrue(cow.behaviour().equals("tempt") && cow.distanceTo(player[0]) <= 3,
						state(cow, player[0])))
				.thenExecute(() -> cow.hurtServer(helper.getLevel(), helper.getLevel().damageSources()
						.playerAttack(player[0]), 1))
				.thenWaitUntil(() -> helper.assertTrue(responds(cow) && !cow.behaviour().equals("tempt"),
						state(cow, player[0])))
				.thenExecute(() -> remove(helper, player[0]))
				.thenSucceed();
	}

	@GameTest(structure = PAD, maxTicks = 1200, padding = 40)
	public void aWolfComesBeforeTheWheat(GameTestHelper helper) {
		ground(helper);
		LabAnimal cow = animal(helper, Species.CATTLE, 4);
		ServerPlayer player = player(helper, 12, Items.WHEAT);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(cow.behaviour().equals("tempt"), state(cow, player)))
				.thenExecute(() -> helper.spawnWithNoFreeWill(EntityTypes.WOLF, new Vec3(12.5, 2, 16.5)))
				.thenWaitUntil(() -> helper.assertTrue(responds(cow) && !cow.behaviour().equals("tempt"),
						state(cow, player)))
				.thenExecute(() -> remove(helper, player))
				.thenSucceed();
	}

	/**
	 * The rabbit senses threats further off than food draws it: a player with a carrot is none there either, and is
	 * followed once within 10 blocks.
	 */
	@GameTest(structure = PAD, maxTicks = 1200, padding = 40)
	public void aRabbitComesToItsFood(GameTestHelper helper) {
		ground(helper);
		LabAnimal rabbit = animal(helper, Species.EUROPEAN_RABBIT, 4);
		ServerPlayer player = player(helper, 18, Items.CARROT);
		helper.startSequence()
				.thenExecuteFor(60, () -> helper.assertTrue(!responds(rabbit)
						&& !rabbit.behaviour().equals("tempt"), state(rabbit, player)))
				// Beside it, wherever it has wandered to.
				.thenExecute(() -> player.snapTo(rabbit.position().add(6, 0, 0)))
				.thenWaitUntil(() -> helper.assertTrue(rabbit.behaviour().equals("tempt")
						&& rabbit.distanceTo(player) <= 3, state(rabbit, player)))
				.thenExecute(() -> helper.assertTrue(!responds(rabbit), state(rabbit, player)))
				.thenExecute(() -> remove(helper, player))
				.thenSucceed();
	}

	@GameTest(structure = PAD, maxTicks = 600, padding = 40)
	public void aRabbitFleesAPlayerWithoutFood(GameTestHelper helper) {
		ground(helper);
		LabAnimal rabbit = animal(helper, Species.EUROPEAN_RABBIT, 8);
		ServerPlayer player = player(helper, 16, Items.STICK);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(responds(rabbit), state(rabbit, player)))
				.thenExecute(() -> remove(helper, player))
				.thenSucceed();
	}

	@GameTest(structure = PAD, maxTicks = 1200, padding = 40)
	public void aChickenComes(GameTestHelper helper) {
		comes(helper, Species.CHICKEN, Items.MELON_SEEDS);
	}

	@GameTest(structure = PAD, maxTicks = 1200, padding = 40)
	public void aCatComes(GameTestHelper helper) {
		comes(helper, Species.DOMESTIC_CAT, Items.COD);
	}

	@GameTest(structure = PAD, maxTicks = 1200, padding = 40)
	public void aSheepComes(GameTestHelper helper) {
		comes(helper, Species.DOMESTIC_SHEEP, Items.WHEAT);
	}

	@GameTest(structure = PAD, maxTicks = 1200, padding = 40)
	public void aDromedaryComes(GameTestHelper helper) {
		comes(helper, Species.DROMEDARY, Items.CACTUS);
	}

	@GameTest(structure = PAD, maxTicks = 1200, padding = 40)
	public void anArmadilloComes(GameTestHelper helper) {
		comes(helper, Species.THREE_BANDED_ARMADILLO, Items.SPIDER_EYE);
	}

	@GameTest(structure = PAD, maxTicks = 1200, padding = 40)
	public void aBoarComes(GameTestHelper helper) {
		comes(helper, Species.WILD_BOAR, Items.POTATO);
	}

	private static void comes(GameTestHelper helper, net.minecraft.world.entity.EntityType<? extends LabAnimal> species, Item food) {
		ground(helper);
		LabAnimal animal = animal(helper, species, 8);
		ServerPlayer player = player(helper, 16, food);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(animal.behaviour().equals("tempt") && animal.distanceTo(player) <= 3,
						state(animal, player)))
				.thenExecute(() -> remove(helper, player))
				.thenSucceed();
	}

	/** From the pool after the seagrass, up the bank and on over land; without it that player is a threat. */
	@GameTest(structure = PAD, maxTicks = 2400, padding = 40)
	public void aTurtleSwimsAndWalksAfterSeagrass(GameTestHelper helper) {
		ground(helper);
		for (int x = 3; x < 16; x++) {
			for (int z = 6; z < 19; z++) {
				helper.setBlock(x, 0, z, Blocks.WATER);
				helper.setBlock(x, 1, z, Blocks.WATER);
				helper.setBlock(x, -1, z, Blocks.STONE);
			}
		}
		LabAnimal turtle = helper.spawn(Species.GREEN_SEA_TURTLE, new Vec3(5.5, 1, 12.5));
		turtle.automatic("morning");
		turtle.drives(0, 0, false);
		ServerPlayer player = player(helper, 13, Items.SEAGRASS);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(turtle.behaviour().equals("tempt") && turtle.isInWater()
						&& turtle.distanceTo(player) <= 3, state(turtle, player)))
				.thenExecute(() -> move(helper, player, 19))
				.thenWaitUntil(() -> helper.assertTrue(turtle.behaviour().equals("tempt") && turtle.onGround()
						&& !turtle.isInWater() && turtle.distanceTo(player) <= 3, state(turtle, player)))
				.thenExecute(() -> move(helper, player, 12))
				.thenWaitUntil(() -> helper.assertTrue(turtle.behaviour().equals("tempt") && turtle.isInWater()
						&& turtle.distanceTo(player) <= 3, state(turtle, player)))
				.thenExecute(() -> player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY))
				.thenWaitUntil(() -> helper.assertTrue(responds(turtle), state(turtle, player)))
				.thenExecute(() -> remove(helper, player))
				.thenSucceed();
	}

	private static LabAnimal animal(GameTestHelper helper, net.minecraft.world.entity.EntityType<? extends LabAnimal> species, int x) {
		LabAnimal animal = helper.spawn(species, new Vec3(x + 0.5, 2, 12.5));
		animal.automatic("morning");
		return animal;
	}

	/**
	 * A survival player in the level's list of players, as a real one is: the helper's own one there is always creative.
	 */
	static ServerPlayer player(GameTestHelper helper, int x, Item holds) {
		return player(helper, new GameProfile(UUID.randomUUID(), "tempter"), x, holds);
	}

	/** Also one who has been here before. */
	static ServerPlayer player(GameTestHelper helper, GameProfile profile, int x, Item holds) {
		var cookie = CommonListenerCookie.createInitial(profile, false);
		var server = helper.getLevel().getServer();
		ServerPlayer player = new ServerPlayer(server, helper.getLevel(), cookie.gameProfile(), cookie.clientInformation()) {
			@Override
			public GameType gameMode() {
				return GameType.SURVIVAL;
			}
		};
		Connection connection = new Connection(PacketFlow.SERVERBOUND);
		new EmbeddedChannel(connection);
		server.getPlayerList().placeNewPlayer(connection, player, cookie);
		move(helper, player, x);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(holds));
		return player;
	}

	static void move(GameTestHelper helper, ServerPlayer player, int x) {
		player.snapTo(helper.absoluteVec(new Vec3(x + 0.5, 2, 12.5)));
	}

	/** Else it stays for the tests after this one. */
	static void remove(GameTestHelper helper, ServerPlayer player) {
		helper.getLevel().getServer().getPlayerList().remove(player);
	}

	/** Whether it answers a threat. */
	static boolean responds(LabAnimal animal) {
		return Set.of("alert", "flee", "panic").contains(animal.behaviour());
	}

	private static String state(LabAnimal animal, ServerPlayer player) {
		return animal.behaviour() + ", " + animal.reason() + ", " + animal.distanceTo(player) + " from the player";
	}

	static void ground(GameTestHelper helper) {
		for (int x = 0; x < PAD_SIZE; x++) {
			for (int z = 0; z < PAD_SIZE; z++) {
				helper.setBlock(x, 0, z, Blocks.DIRT);
				helper.setBlock(x, 1, z, Blocks.GRASS_BLOCK);
			}
		}
	}
}
