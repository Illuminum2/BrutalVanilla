package brutalvanilla.kit;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * The chest on one animal's back ({@code [owner] carry}, #385). The chest itself is its body equipment, which the game
 * saves and tells clients; its contents are here.
 */
final class Pack {
	/** The game's donkey holds 15; its menu of chests has rows of 9 only. Provisional. */
	private static final int ROWS = 2;
	private final AnimatedMob mob;
	private final SimpleContainer items = new SimpleContainer(ROWS * 9) {
		/** Asked each tick and before each click, so no menu outlives the animal, its owner's claim or their reach. */
		@Override
		public boolean stillValid(Player player) {
			return mob.isAlive() && opens(player) && player.isWithinEntityInteractionRange(mob, 4.0);
		}
	};

	Pack(AnimatedMob mob) {
		this.mob = mob;
	}

	private boolean on() {
		return mob.getItemBySlot(EquipmentSlot.BODY).is(Items.CHEST);
	}

	private boolean opens(Player player) {
		return player.getUUID().equals(mob.ownerId());
	}

	InteractionResult interact(Player player, InteractionHand hand) {
		if (!mob.isAlive() || mob.isYoung()) {
			return InteractionResult.PASS;
		}
		ItemStack held = player.getItemInHand(hand);
		boolean server = !mob.level().isClientSide();
		if (!on() && held.is(Items.CHEST)) {
			if (server) {
				// Wild.
				if (mob.ownerId() == null) {
					return InteractionResult.FAIL;
				}
				mob.setItemSlot(EquipmentSlot.BODY, held.consumeAndReturn(1, player));
				mob.setPersistenceRequired();
			}
			return InteractionResult.SUCCESS;
		}
		if (on() && player.isSecondaryUseActive() && hand == InteractionHand.MAIN_HAND) {
			// Clients are not told the owner.
			if (server) {
				if (!opens(player)) {
					return InteractionResult.PASS;
				}
				player.openMenu(new SimpleMenuProvider(
						(id, inventory, opener) -> new ChestMenu(MenuType.GENERIC_9x2, id, inventory, items, ROWS),
						mob.getDisplayName()));
			}
			return InteractionResult.SUCCESS;
		}
		return InteractionResult.PASS;
	}

	/**
	 * At its death, mob loot or not, as the game's donkey. The container is emptied, so an open menu has nothing left to
	 * take.
	 */
	void drop(ServerLevel level) {
		// Empty already if the game's equipment drop took it.
		if (on()) {
			mob.spawnAtLocation(level, mob.getItemBySlot(EquipmentSlot.BODY));
			mob.setItemSlot(EquipmentSlot.BODY, ItemStack.EMPTY);
		}
		items.removeAllItems().forEach(stack -> mob.spawnAtLocation(level, stack));
	}

	void save(ValueOutput output) {
		ContainerHelper.saveAllItems(output, items.getItems());
	}

	void load(ValueInput input) {
		items.clearContent();
		ContainerHelper.loadAllItems(input, items.getItems());
	}
}
