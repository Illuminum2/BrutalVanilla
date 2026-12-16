package brutalvanilla.lab.test;

import brutalvanilla.kit.Needs;
import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.LabMod;
import brutalvanilla.lab.Species;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;

/**
 * Hunger and tiredness over a stopped server (#353): the world is saved to disk and closed with a hungry donkey and
 * a tired horse in it, and opened again by a new server. Runs with {@code ./gradlew :lab:runClientGameTest}.
 */
public final class NeedsReloadClientGameTest implements FabricClientGameTest {
	private static final int OPEN_TICKS = 2400;

	@Override
	public void runTest(ClientGameTestContext context) {
		// As each animal leaves and enters a server: after its last tick and before its first.
		Map<UUID, Needs> left = new ConcurrentHashMap<>();
		Map<UUID, Needs> entered = new ConcurrentHashMap<>();
		ServerEntityEvents.ENTITY_UNLOAD.register((entity, level) -> record(entity, left));
		ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> record(entity, entered));
		List<UUID> ids;
		TestWorldSave save;
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			save = world.getWorldSave();
			ids = world.getServer().computeOnServer(server -> {
				BlockPos at = server.getPlayerList().getPlayers().getFirst().blockPosition();
				return List.of(spawn(server.overworld(), Species.DONKEY, at.east(4), "day"),
						spawn(server.overworld(), Species.HORSE, at.west(4), "tired"));
			});
			context.waitTicks(40);
			entered.clear();
		}
		try (TestSingleplayerContext world = save.open()) {
			context.waitFor(client -> entered.keySet().containsAll(ids), OPEN_TICKS);
			for (UUID id : ids) {
				LabMod.LOGGER.info("needs of {}: closed with {}, opened with {}", id, left.get(id), entered.get(id));
				if (left.get(id) == null || !left.get(id).equals(entered.get(id))) {
					throw new AssertionError("closed with " + left.get(id) + ", opened with " + entered.get(id));
				}
			}
		}
	}

	private static UUID spawn(ServerLevel level, EntityType<Grazer> type, BlockPos at,
			String setting) {
		Grazer animal = type.create(level, EntitySpawnReason.COMMAND);
		animal.snapTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0.0F, 0.0F);
		animal.automatic(setting);
		level.addFreshEntity(animal);
		return animal.getUUID();
	}

	private static void record(Entity entity, Map<UUID, Needs> needs) {
		if (entity instanceof Grazer animal && animal.needs() != null) {
			needs.put(animal.getUUID(), animal.needs());
		}
	}
}
