package brutalvanilla.lab.test;

import brutalvanilla.lab.LabAnimal;
import brutalvanilla.lab.Species;
import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.UUID;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * A saddled animal carries a player ({@code [owner] ride}, #385). A real rider's client moves it; the test's player is
 * not client authoritative, so the server runs the same hooks.
 */
public final class RideGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";
	private static final int PAD_SIZE = 25;

	@GameTest(structure = PAD, maxTicks = 600, padding = 40)
	public void aDromedaryIsRiddenAtItsOwnGaits(GameTestHelper helper) {
		ground(helper);
		LabAnimal camel = animal(helper, Species.DROMEDARY, 12, 2);
		ServerPlayer player = player(helper);
		use(player, camel, ItemStack.EMPTY);
		helper.assertTrue(player.getVehicle() == null, "mounted without a saddle");
		use(player, camel, new ItemStack(Items.SADDLE));
		helper.assertTrue(camel.getItemBySlot(EquipmentSlot.SADDLE).is(Items.SADDLE), "no saddle on");
		helper.assertTrue(player.getMainHandItem().isEmpty(), "the saddle stayed in the hand");
		use(player, camel, ItemStack.EMPTY);
		helper.assertTrue(player.getVehicle() == camel, "did not mount");
		camel.drives(0.8, 0, false);
		Vec3[] from = {null};
		helper.startSequence()
				.thenIdle(2)
				.thenExecuteFor(60, () -> {
					helper.assertTrue(camel.behaviour().equals("ridden") && camel.action() == null, camel.behaviour());
					helper.assertTrue(Math.abs(camel.getZ() - helper.absoluteVec(new Vec3(0, 0, 2.5)).z) < 0.5,
							"moved with no input");
				})
				.thenExecute(() -> drive(player, false))
				.thenExecuteAfter(20, () -> from[0] = camel.position())
				// Its walk, 1.1 blocks a second.
				.thenExecuteAfter(40, () -> speed(helper, camel, from[0], 40, camel.gaitSpeed("walk")))
				.thenExecute(() -> drive(player, true))
				.thenExecuteAfter(10, () -> from[0] = camel.position())
				.thenExecuteAfter(20, () -> speed(helper, camel, from[0], 20, camel.gaitSpeed("run")))
				.thenExecute(() -> {
					player.zza = 0;
					player.setSprinting(false);
					player.stopRiding();
				})
				.thenExecute(() -> remove(helper, player))
				// Hungry on grass, it feeds again.
				.thenWaitUntil(() -> helper.assertTrue(camel.behaviour().startsWith("graze"), camel.behaviour() + ", "
						+ camel.reason()))
				.thenSucceed();
	}

	@GameTest(structure = PAD, maxTicks = 400, padding = 40)
	public void aDromedaryDashes(GameTestHelper helper) {
		ground(helper);
		LabAnimal camel = animal(helper, Species.DROMEDARY, 12, 2);
		ServerPlayer player = mounted(helper, camel);
		Vec3[] from = {null};
		boolean[] rose = {false};
		helper.startSequence()
				.thenIdle(10)
				.thenExecute(() -> {
					from[0] = camel.position();
					camel.handleStartJump(100);
					helper.assertTrue(camel.action() != null && camel.action().name().equals("dash"), "no dash");
				})
				.thenExecuteFor(40, () -> rose[0] |= camel.getY() > from[0].y + 0.3)
				.thenExecute(() -> {
					double ahead = camel.getZ() - from[0].z;
					helper.assertTrue(rose[0] && ahead > 4 && ahead < 8, "leapt " + ahead + ", rose " + rose[0]);
					remove(helper, player);
				})
				.thenSucceed();
	}

	@GameTest(structure = PAD, maxTicks = 100, padding = 40)
	public void aDromedaryCarriesTwoAndNoMore(GameTestHelper helper) {
		ground(helper);
		LabAnimal camel = animal(helper, Species.DROMEDARY, 12, 12);
		ServerPlayer first = mounted(helper, camel);
		ServerPlayer second = player(helper);
		use(second, camel, ItemStack.EMPTY);
		ServerPlayer third = player(helper);
		use(third, camel, ItemStack.EMPTY);
		helper.assertTrue(second.getVehicle() == camel && third.getVehicle() == null,
				"carries " + camel.getPassengers().size());
		helper.assertTrue(camel.getControllingPassenger() == first, "the second one steers");
		helper.startSequence()
				.thenExecuteAfter(2, () -> {
					helper.assertTrue(first.getZ() - second.getZ() > 0.5 && first.getY() > camel.getY() + 1,
							"seats " + first.position() + " and " + second.position());
					remove(helper, first);
					remove(helper, second);
					remove(helper, third);
				})
				.thenSucceed();
	}

	@GameTest(structure = PAD, maxTicks = 200, padding = 40)
	public void aSaddleIsSavedAndComesBack(GameTestHelper helper) {
		ground(helper);
		LabAnimal camel = animal(helper, Species.DROMEDARY, 8, 12);
		ServerPlayer player = player(helper);
		use(player, camel, new ItemStack(Items.SADDLE));
		remove(helper, player);
		var registries = helper.getLevel().registryAccess();
		TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, registries);
		camel.saveWithoutId(output);
		camel.discard();
		LabAnimal loaded = (LabAnimal) Species.DROMEDARY.create(helper.getLevel(), EntitySpawnReason.LOAD);
		loaded.load(TagValueInput.create(ProblemReporter.DISCARDING, registries, output.buildResult()));
		helper.getLevel().addFreshEntity(loaded);
		helper.assertTrue(loaded.getItemBySlot(EquipmentSlot.SADDLE).is(Items.SADDLE), "the saddle was not saved");
		DamageSource blow = helper.getLevel().damageSources().generic();
		loaded.hurtServer(helper.getLevel(), blow, 1000);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(!helper.getLevel().getEntitiesOfClass(ItemEntity.class,
						new AABB(loaded.blockPosition()).inflate(5), item -> item.getItem().is(Items.SADDLE)).isEmpty(),
						"no saddle dropped"))
				.thenSucceed();
	}

	/** A horse and a donkey carry one; the horse leaps. */
	@GameTest(structure = PAD, maxTicks = 100, padding = 40)
	public void aHorseAndADonkeyCarryOne(GameTestHelper helper) {
		ground(helper);
		LabAnimal horse = animal(helper, Species.HORSE, 8, 12);
		LabAnimal donkey = animal(helper, Species.DONKEY, 16, 12);
		ServerPlayer rider = mounted(helper, horse);
		ServerPlayer other = mounted(helper, donkey);
		ServerPlayer extra = player(helper);
		use(extra, horse, ItemStack.EMPTY);
		helper.assertTrue(extra.getVehicle() == null, "two on a horse");
		helper.startSequence()
				.thenIdle(10)
				.thenExecute(() -> {
					horse.handleStartJump(100);
					donkey.handleStartJump(100);
					helper.assertTrue(horse.action() != null && horse.action().name().equals("leap")
							&& donkey.action() == null, "only the horse leaps");
					remove(helper, rider);
					remove(helper, other);
					remove(helper, extra);
				})
				.thenSucceed();
	}

	/** A wild horse takes no saddle and throws its rider, rearing, until it takes them as its owner; then it is steered. */
	@GameTest(structure = PAD, maxTicks = 6000, padding = 40)
	public void aWildHorseIsTamedByRidingIt(GameTestHelper helper) {
		ground(helper);
		LabAnimal horse = animal(helper, Species.HORSE, 12, 12);
		ServerPlayer player = player(helper);
		use(player, horse, new ItemStack(Items.SADDLE));
		helper.assertTrue(horse.getItemBySlot(EquipmentSlot.SADDLE).isEmpty() && !player.getMainHandItem().isEmpty(),
				"a wild one took a saddle");
		use(player, horse, ItemStack.EMPTY);
		helper.assertTrue(player.getVehicle() == horse && horse.getControllingPassenger() == null, "not up, or steering");
		int[] throwns = {0};
		helper.startSequence()
				.thenWaitUntil(() -> {
					if (player.getVehicle() == null) {
						helper.assertTrue(horse.ownerId() == null, "threw its owner");
						helper.assertTrue(horse.action() != null && horse.action().name().equals("rear"), "threw without rearing");
						throwns[0]++;
						use(player, horse, ItemStack.EMPTY);
					}
					helper.assertTrue(player.getUUID().equals(horse.ownerId()), "still wild, thrown " + throwns[0] + " times");
				})
				.thenExecute(() -> {
					helper.assertTrue(throwns[0] > 0, "tame at the first ride");
					player.stopRiding();
					use(player, horse, new ItemStack(Items.SADDLE));
					use(player, horse, ItemStack.EMPTY);
					helper.assertTrue(horse.getControllingPassenger() == player, "tame and saddled, not steered");
				})
				.thenIdle(120)
				.thenExecute(() -> helper.assertTrue(player.getVehicle() == horse, "a tame one threw its owner"))
				.thenExecute(() -> remove(helper, player))
				.thenSucceed();
	}

	private static void drive(ServerPlayer player, boolean sprint) {
		player.zza = 0.98F;    // a full key, as the client gives it
		player.setSprinting(sprint);
	}

	private static void speed(GameTestHelper helper, LabAnimal animal, Vec3 from, int ticks, float expected) {
		double speed = animal.position().subtract(from).horizontalDistance() / ticks * 20;
		helper.assertTrue(Math.abs(speed - expected) < 0.15 * expected, "at " + speed + ", not " + expected);
	}

	private static LabAnimal animal(GameTestHelper helper, EntityType<? extends LabAnimal> species, int x, int z) {
		LabAnimal animal = helper.spawn(species, new Vec3(x + 0.5, 2, z + 0.5));
		animal.automatic("morning");
		return animal;
	}

	private static ServerPlayer mounted(GameTestHelper helper, LabAnimal animal) {
		ServerPlayer player = player(helper);
		animal.setOwner(player);
		use(player, animal, new ItemStack(Items.SADDLE));
		use(player, animal, ItemStack.EMPTY);
		helper.assertTrue(player.getVehicle() == animal, "did not mount " + animal.name());
		return player;
	}

	private static void use(ServerPlayer player, LabAnimal animal, ItemStack held) {
		player.setItemInHand(InteractionHand.MAIN_HAND, held);
		player.interactOn(animal, InteractionHand.MAIN_HAND, animal.position());
	}

	/** A survival player in the level's list of players, at the pad's far corner. */
	private static ServerPlayer player(GameTestHelper helper) {
		var cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), "rider"), false);
		var server = helper.getLevel().getServer();
		ServerPlayer player = new ServerPlayer(server, helper.getLevel(), cookie.gameProfile(), cookie.clientInformation()) {
			@Override
			public GameType gameMode() {
				return GameType.SURVIVAL;
			}

			@Override
			public boolean isClientAuthoritative() {
				return false;
			}
		};
		Connection connection = new Connection(PacketFlow.SERVERBOUND);
		new EmbeddedChannel(connection);
		server.getPlayerList().placeNewPlayer(connection, player, cookie);
		// The test level is creative: a survival player uses up what it puts on.
		player.getAbilities().instabuild = false;
		player.snapTo(helper.absoluteVec(new Vec3(1.5, 2, 1.5)));
		return player;
	}

	/** Else it stays for the tests after this one. */
	private static void remove(GameTestHelper helper, ServerPlayer player) {
		player.stopRiding();
		helper.getLevel().getServer().getPlayerList().remove(player);
	}

	private static void ground(GameTestHelper helper) {
		for (int x = 0; x < PAD_SIZE; x++) {
			for (int z = 0; z < PAD_SIZE; z++) {
				helper.setBlock(x, 0, z, Blocks.DIRT);
				helper.setBlock(x, 1, z, Blocks.GRASS_BLOCK);
			}
		}
	}
}
