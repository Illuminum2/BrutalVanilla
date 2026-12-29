package brutalvanilla.lab.test;

import brutalvanilla.lab.LabAnimal;
import brutalvanilla.lab.Species;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** A tame donkey carries a chest ({@code [owner] carry}, #385). */
public final class PackGameTest {
	private static final String PAD = "brutalvanilla-lab-test:pad";

	@GameTest(structure = PAD, maxTicks = 100, padding = 40)
	public void aWildDonkeyTakesNoChestAndATameOneDoes(GameTestHelper helper) {
		RideGameTest.ground(helper);
		LabAnimal donkey = RideGameTest.animal(helper, Species.DONKEY, 12, 12);
		ServerPlayer player = near(helper, donkey);
		RideGameTest.use(player, donkey, new ItemStack(Items.CHEST));
		helper.assertTrue(!chested(donkey) && !player.getMainHandItem().isEmpty(), "a wild one took a chest");
		donkey.setOwner(player);
		RideGameTest.use(player, donkey, new ItemStack(Items.CHEST));
		helper.assertTrue(chested(donkey) && player.getMainHandItem().isEmpty(), "no chest on a tame one");
		// Saddled and ridden all the same.
		RideGameTest.use(player, donkey, new ItemStack(Items.SADDLE));
		RideGameTest.use(player, donkey, ItemStack.EMPTY);
		helper.assertTrue(player.getVehicle() == donkey, "did not mount with a chest on");
		RideGameTest.remove(helper, player);
		helper.succeed();
	}

	@GameTest(structure = PAD, maxTicks = 100, padding = 40)
	public void itsOwnerAloneOpensTheChest(GameTestHelper helper) {
		RideGameTest.ground(helper);
		LabAnimal donkey = RideGameTest.animal(helper, Species.DONKEY, 12, 12);
		ServerPlayer owner = near(helper, donkey);
		ServerPlayer other = near(helper, donkey);
		chest(owner, donkey);
		open(other, donkey);
		helper.assertTrue(other.containerMenu == other.inventoryMenu, "another player opened it");
		open(owner, donkey);
		helper.assertTrue(owner.containerMenu instanceof ChestMenu, "its owner did not open it");
		helper.assertTrue(owner.getVehicle() == null, "mounted while sneaking");
		ChestMenu menu = (ChestMenu) owner.containerMenu;
		helper.assertTrue(menu.stillValid(owner), "closes at once");
		owner.snapTo(donkey.position().add(12, 0, 0));
		helper.assertTrue(!menu.stillValid(owner), "open from afar");
		owner.snapTo(donkey.position().add(1.5, 0, 0));
		donkey.discard();
		helper.assertTrue(!menu.stillValid(owner), "open with the animal gone");
		RideGameTest.remove(helper, owner);
		RideGameTest.remove(helper, other);
		helper.succeed();
	}

	@GameTest(structure = PAD, maxTicks = 200, padding = 40)
	public void aChestAndItsContentsAreSavedAndDroppedOnce(GameTestHelper helper) {
		RideGameTest.ground(helper);
		LabAnimal donkey = RideGameTest.animal(helper, Species.DONKEY, 12, 12);
		ServerPlayer owner = near(helper, donkey);
		chest(owner, donkey);
		open(owner, donkey);
		// The last slot, which a save that packs the items together would move.
		owner.containerMenu.getSlot(17).set(new ItemStack(Items.DIAMOND, 3));
		var registries = helper.getLevel().registryAccess();
		TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, registries);
		donkey.saveWithoutId(output);
		donkey.discard();
		LabAnimal loaded = (LabAnimal) Species.DONKEY.create(helper.getLevel(), EntitySpawnReason.LOAD);
		loaded.load(TagValueInput.create(ProblemReporter.DISCARDING, registries, output.buildResult()));
		helper.getLevel().addFreshEntity(loaded);
		helper.assertTrue(chested(loaded), "the chest was not saved");
		owner.closeContainer();
		open(owner, loaded);
		ChestMenu menu = (ChestMenu) owner.containerMenu;
		helper.assertTrue(menu.getSlot(17).getItem().getCount() == 3, "the contents were not saved");
		var blow = helper.getLevel().damageSources().generic();
		loaded.hurtServer(helper.getLevel(), blow, 1000);
		loaded.hurtServer(helper.getLevel(), blow, 1000);
		helper.assertTrue(menu.getSlot(17).getItem().isEmpty() && !menu.stillValid(owner), "still to be taken");
		RideGameTest.remove(helper, owner);
		helper.startSequence()
				.thenIdle(40)
				.thenExecute(() -> {
					int chests = dropped(helper, loaded, Items.CHEST), diamonds = dropped(helper, loaded, Items.DIAMOND);
					helper.assertTrue(chests == 1 && diamonds == 3, chests + " chests, " + diamonds + " diamonds");
				})
				.thenSucceed();
	}

	private static int dropped(GameTestHelper helper, LabAnimal animal, Item item) {
		return helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(animal.blockPosition()).inflate(8),
				entity -> entity.getItem().is(item)).stream().mapToInt(entity -> entity.getItem().getCount()).sum();
	}

	private static boolean chested(LabAnimal donkey) {
		return donkey.getItemBySlot(EquipmentSlot.BODY).is(Items.CHEST);
	}

	/** A player beside it, in reach. */
	private static ServerPlayer near(GameTestHelper helper, LabAnimal animal) {
		ServerPlayer player = RideGameTest.player(helper);
		player.snapTo(animal.position().add(new Vec3(1.5, 0, 0)));
		return player;
	}

	private static void chest(ServerPlayer owner, LabAnimal donkey) {
		donkey.setOwner(owner);
		RideGameTest.use(owner, donkey, new ItemStack(Items.CHEST));
	}

	private static void open(ServerPlayer player, LabAnimal donkey) {
		player.setShiftKeyDown(true);
		RideGameTest.use(player, donkey, ItemStack.EMPTY);
		player.setShiftKeyDown(false);
	}
}
