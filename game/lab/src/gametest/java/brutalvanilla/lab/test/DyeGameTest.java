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
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.Vec3;

/** A player dyes a sheep's wool ({@code [owner] dye}, #385). */
public final class DyeGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";

	@GameTest(structure = PAD, maxTicks = 100, padding = 8)
	public void aDyeColoursASheepAndIsUsedUp(GameTestHelper helper) {
		LabAnimal sheep = animal(helper, Species.DOMESTIC_SHEEP);
		ServerPlayer player = player(helper);
		helper.assertTrue(sheep.dyeColor() == null, "dyed from the start");
		ItemStack dyes = use(player, sheep, new ItemStack(Items.DYE.pick(DyeColor.RED), 3));
		helper.assertTrue(sheep.dyeColor() == DyeColor.RED, "colour " + sheep.dyeColor());
		helper.assertTrue(dyes.getCount() == 2, "dyes left: " + dyes.getCount());
		use(player, sheep, dyes);
		helper.assertTrue(dyes.getCount() == 2, "the same colour took a dye: " + dyes.getCount());
		use(player, sheep, new ItemStack(Items.DYE.pick(DyeColor.BLUE)));
		helper.assertTrue(sheep.dyeColor() == DyeColor.BLUE, "colour " + sheep.dyeColor());
		player.level().getServer().getPlayerList().remove(player);
		helper.succeed();
	}

	@GameTest(structure = PAD, maxTicks = 100, padding = 8)
	public void aCowTakesNoDye(GameTestHelper helper) {
		LabAnimal cow = animal(helper, Species.CATTLE);
		ServerPlayer player = player(helper);
		ItemStack dyes = use(player, cow, new ItemStack(Items.DYE.pick(DyeColor.RED), 3));
		helper.assertTrue(cow.dyeColor() == null && dyes.getCount() == 3, cow.dyeColor() + ", " + dyes.getCount());
		// The sheep beside it does, so the use itself works.
		LabAnimal sheep = animal(helper, Species.DOMESTIC_SHEEP);
		use(player, sheep, dyes);
		helper.assertTrue(dyes.getCount() == 2, "no sheep took it: " + dyes.getCount());
		player.level().getServer().getPlayerList().remove(player);
		helper.succeed();
	}

	@GameTest(structure = PAD, maxTicks = 100, padding = 8)
	public void aDyedSheepIsSavedAndComesBack(GameTestHelper helper) {
		LabAnimal sheep = animal(helper, Species.DOMESTIC_SHEEP);
		ServerPlayer player = player(helper);
		use(player, sheep, new ItemStack(Items.DYE.pick(DyeColor.LIME)));
		player.level().getServer().getPlayerList().remove(player);
		var output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, helper.getLevel().registryAccess());
		sheep.saveWithoutId(output);
		sheep.discard();
		LabAnimal back = animal(helper, Species.DOMESTIC_SHEEP);
		back.load(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(),
				output.buildResult()));
		helper.assertTrue(back.dyeColor() == DyeColor.LIME, "colour " + back.dyeColor());
		helper.succeed();
	}

	private static LabAnimal animal(GameTestHelper helper, EntityType<? extends LabAnimal> type) {
		for (int x = 2; x <= 6; x++) {
			for (int z = 2; z <= 6; z++) {
				helper.setBlock(x, 1, z, Blocks.STONE);
			}
		}
		LabAnimal animal = type.create(helper.getLevel(), EntitySpawnReason.COMMAND);
		Vec3 at = helper.absoluteVec(new Vec3(4.5, 2, 4.5));
		animal.snapTo(at.x, at.y, at.z, 0.0F, 0.0F);
		animal.manual();
		helper.getLevel().addFreshEntity(animal);
		return animal;
	}

	/** A survival player of the server, without a client. */
	private static ServerPlayer player(GameTestHelper helper) {
		var server = helper.getLevel().getServer();
		var cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), "dyer"), false);
		ServerPlayer player = new ServerPlayer(server, helper.getLevel(), cookie.gameProfile(), cookie.clientInformation());
		Connection connection = new Connection(PacketFlow.SERVERBOUND);
		new EmbeddedChannel(connection);
		server.getPlayerList().placeNewPlayer(connection, player, cookie);
		player.setGameMode(GameType.SURVIVAL);
		return player;
	}

	/** Uses the stack on the animal as a right click does, and returns what is in the hand. */
	private static ItemStack use(ServerPlayer player, LabAnimal animal, ItemStack stack) {
		player.setItemInHand(InteractionHand.MAIN_HAND, stack);
		player.snapTo(animal.getX() + 1, animal.getY(), animal.getZ(), 0.0F, 0.0F);
		player.interactOn(animal, InteractionHand.MAIN_HAND, animal.position());
		return stack;
	}
}
