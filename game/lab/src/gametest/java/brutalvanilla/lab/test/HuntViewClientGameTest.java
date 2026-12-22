package brutalvanilla.lab.test;

import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.Species;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;

/**
 * Hunts to look at: hunters and prey, each on its own plan, in the rendered game, with one shot a second as
 * {@code hunt_<scene>_<second>} and what each animal does in {@code hunt_<scene>.txt} beside them. It checks only that
 * the animals live on the client; whether a hunt looks right is for whoever reads the shots.
 */
public final class HuntViewClientGameTest implements FabricClientGameTest {
	private static final int SECOND = 20;

	/** @param health and {@code attack}: provisional stand-ins, as no animal has its own yet */
	private record Actor(EntityType<Grazer> type, double x, double z, double health, double attack, double hunger) {}

	private record Scene(String name, int seconds, List<Actor> actors) {}

	private static final List<Scene> SCENES = List.of(
			new Scene("lion_zebras", 30, List.of(
					new Actor(Species.LION, 0, 0, 40, 10, 0.8),
					new Actor(Species.PLAINS_ZEBRA, 9, 0, 25, 4, 1),
					new Actor(Species.PLAINS_ZEBRA, 13, 4, 25, 4, 1),
					new Actor(Species.PLAINS_ZEBRA, 14, -4, 25, 4, 0))),
			// Close enough to strike before the zebra has finished its meal.
			new Scene("lion_zebra_near", 60, List.of(
					new Actor(Species.LION, 0, 0, 40, 10, 0.8),
					new Actor(Species.PLAINS_ZEBRA, 6, 0, 25, 4, 1),
					new Actor(Species.PLAINS_ZEBRA, 11, 5, 25, 4, 1))),
			new Scene("wolves_deer", 45, List.of(
					new Actor(Species.GREY_WOLF, 0, 0, 20, 5, 0.8),
					new Actor(Species.GREY_WOLF, 0, 3, 20, 5, 0.8),
					new Actor(Species.GREY_WOLF, -2, -3, 20, 5, 0.8),
					new Actor(Species.RED_DEER, 14, 0, 18, 3, 1),
					new Actor(Species.RED_DEER, 17, 3, 18, 3, 0),
					new Actor(Species.RED_DEER, 17, -3, 18, 3, 0))));

	@Override
	public void runTest(ClientGameTestContext context) {
		context.getInput().resizeWindow(960, 540);
		for (Scene scene : SCENES) {
			try (TestSingleplayerContext world = context.worldBuilder().create()) {
				world.getConnection().waitForChunksRender();
				watch(context, world.getServer(), scene);
			}
		}
	}

	private static void watch(ClientGameTestContext context, TestServerContext server, Scene scene) {
		server.runCommand("time set noon");
		// A player on foot is a threat to every animal.
		server.runCommand("gamemode spectator @a");
		BlockPos spawn = server.computeOnServer(s -> s.getPlayerList().getPlayers().getFirst().blockPosition());
		Vec3 origin = Vec3.atBottomCenterOf(spawn);
		List<Integer> ids = server.computeOnServer(s -> scene.actors.stream().map(a -> spawn(s, a, origin)).toList());
		context.runOnClient(mc -> {
			if (!mc.gui.hud.isHidden()) {
				mc.gui.hud.toggle();
			}
		});
		List<String> log = new ArrayList<>();
		for (int second = 0; second < scene.seconds; second++) {
			Vec3 middle = server.computeOnServer(s -> middle(s, ids));
			LabClientGameTest.tpLooking(server, middle.x, middle.y + 4, middle.z + 7, middle.x, middle.y + 0.5, middle.z);
			context.waitTicks(3);
			context.takeScreenshot(String.format(Locale.ROOT, "hunt_%s_%02d", scene.name, second));
			String at = String.format(Locale.ROOT, "%02d", second);
			log.addAll(server.computeOnServer(s -> ids.stream().map(id -> at + " " + line(s, id)).toList()));
			context.waitTicks(SECOND - 3);
		}
		int seen = context.computeOnClient(mc -> (int) ids.stream().filter(id -> mc.level.getEntity(id) != null).count());
		Path shots = FabricLoader.getInstance().getGameDir().resolve("screenshots");
		try {
			Files.write(shots.resolve("hunt_" + scene.name + ".txt"), log);
		} catch (IOException e) {
			throw new AssertionError("could not write the log", e);
		}
		if (seen == 0) {
			throw new AssertionError("no animal of " + scene.name + " is on the client");
		}
	}

	private static int spawn(MinecraftServer server, Actor actor, Vec3 origin) {
		Grazer mob = actor.type.create(server.overworld(), EntitySpawnReason.COMMAND);
		float yaw = actor.x < 5 ? -90 : 90;
		mob.snapTo(origin.x + actor.x, origin.y, origin.z + actor.z, yaw, 0);
		mob.setYBodyRot(yaw);
		mob.setYHeadRot(yaw);
		mob.getAttribute(Attributes.MAX_HEALTH).setBaseValue(actor.health);
		mob.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(actor.attack);
		mob.setHealth(mob.getMaxHealth());
		mob.setPersistenceRequired();
		server.overworld().addFreshEntity(mob);
		mob.automatic("day");
		mob.drives(actor.hunger, 0, false);
		return mob.getId();
	}

	/** Between the first hunter and the nearest living prey, so both stay in the picture. */
	private static Vec3 middle(MinecraftServer server, List<Integer> ids) {
		Entity hunter = server.overworld().getEntity(ids.getFirst());
		return ids.stream().skip(1).map(server.overworld()::getEntity)
				.filter(e -> e != null && e.getType() != hunter.getType())
				.min((a, b) -> Double.compare(a.distanceToSqr(hunter), b.distanceToSqr(hunter)))
				.map(prey -> hunter.position().add(prey.position()).scale(0.5)).orElse(hunter.position());
	}

	private static String line(MinecraftServer server, int id) {
		return server.overworld().getEntity(id) instanceof Grazer mob
				? String.format(Locale.ROOT, "%s %d at %.1f %.1f, health %.0f, %s: %s", mob.name(), id, mob.getX(), mob.getZ(),
						mob.getHealth(), mob.behaviour(), mob.reason())
				: "gone " + id;
	}
}
