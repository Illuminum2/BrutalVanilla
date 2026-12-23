package brutalvanilla.lab.test;

import brutalvanilla.anim.Clip;
import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.LabAnimal;
import brutalvanilla.lab.LabMod;
import brutalvanilla.lab.Species;
import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/**
 * A real client player rides ({@code [owner] ride}, #385): the client moves the animal, the server follows it. Shots of
 * riders from the side are saved as {@code ride_*} under {@code build/run/clientGameTest/screenshots/}. Runs with
 * {@code ./gradlew :lab:runClientGameTest}.
 */
public final class RideClientGameTest implements FabricClientGameTest {
	/** Blocks the server's animal may lag the client's: two ticks of a run. */
	private static final double APART = 1.0;

	@Override
	public void runTest(ClientGameTestContext context) {
		context.getInput().resizeWindow(1280, 720);
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			TestServerContext server = world.getServer();
			server.runCommand("time set noon");
			server.runCommand("gamemode survival @a");
			context.runOnClient(mc -> {
				if (!mc.gui.hud.isHidden()) {
					mc.gui.hud.toggle();
				}
			});
			Vec3 spawn = server.computeOnServer(s -> s.getPlayerList().getPlayers().getFirst().position());
			portrait(context, server, spawn.add(0, 0, -12), Species.DROMEDARY, "dromedary", 1);
			portrait(context, server, spawn.add(12, 0, -12), Species.DROMEDARY, "dromedary", 2);
			portrait(context, server, spawn.add(24, 0, -12), Species.HORSE, "horse", 1);
			portrait(context, server, spawn.add(36, 0, -12), Species.DONKEY, "donkey", 1);
			List<String> failures = new ArrayList<>();
			ride(context, server, spawn, Species.DROMEDARY, "dromedary", "dash", failures);
			ride(context, server, spawn.add(12, 0, 0), Species.HORSE, "horse", "leap", failures);
			ride(context, server, spawn.add(24, 0, 0), Species.DONKEY, "donkey", null, failures);
			if (!failures.isEmpty()) {
				throw new AssertionError(String.join("; ", failures));
			}
		}
	}

	/** Saddles one, mounts it, walks, runs, jumps and gets off, by the keys alone. */
	private static void ride(ClientGameTestContext context, TestServerContext server, Vec3 at,
			EntityType<Grazer> type, String name, String jump, List<String> failures) {
		var input = context.getInput();
		// Under manual control it stands until mounted: its routine would have it flee the player on foot.
		int id = server.computeOnServer(s -> {
			Grazer animal = type.create(s.overworld(), EntitySpawnReason.COMMAND);
			animal.snapTo(at.x, at.y, at.z + 6, 0.0F, 0.0F);
			animal.manual();
			animal.setOwner(s.getPlayerList().getPlayers().getFirst());    // a wild horse takes no saddle
			s.overworld().addFreshEntity(animal);
			return animal.getId();
		});
		LabClientGameTest.tpLooking(server, at.x - 2, at.y, at.z + 6, at.x, at.y + 1, at.z + 6);
		server.runCommand("item replace entity @a weapon.mainhand with minecraft:saddle");
		context.waitTicks(20);
		input.pressKey(options -> options.keyUse);
		context.waitTicks(10);
		input.pressKey(options -> options.keyUse);
		context.waitTicks(10);
		check(failures, context.computeOnClient(mc -> mc.player.getVehicle() != null
				&& mc.player.getVehicle().getId() == id), name + ": did not mount");
		server.runOnServer(s -> animal(s.overworld().getEntity(id)).automatic("morning"));
		context.runOnClient(mc -> {
			mc.player.setYRot(0);
			mc.player.setXRot(0);
		});
		context.waitTicks(10);
		check(failures, server.computeOnServer(s -> animal(s.overworld().getEntity(id)).behaviour()).equals("ridden"),
				name + ": routine not suspended");

		input.holdKey(options -> options.keyUp);
		context.waitTicks(20);
		measure(context, server, id, name, "walk", failures);
		input.holdKey(options -> options.keySprint);
		context.waitTicks(15);
		measure(context, server, id, name, "run", failures);
		input.releaseKey(options -> options.keySprint);
		input.releaseKey(options -> options.keyUp);
		context.waitTicks(30);

		if (jump != null) {
			double from = context.computeOnClient(mc -> mc.level.getEntity(id).getZ());
			input.holdKeyFor(options -> options.keyJump, 5);
			context.waitFor(mc -> clip(mc, id) != null && clip(mc, id).name().equals(jump), 40);
			context.waitTicks(53);
			double leapt = context.computeOnClient(mc -> mc.level.getEntity(id).getZ()) - from;
			double apart = apart(context, server, id);
			LabMod.LOGGER.info("ride {}: {} carried {} blocks, client and server {} apart", name, jump, leapt, apart);
			check(failures, leapt > 4 && leapt < 8 && apart < APART, name + ": " + jump + " " + leapt + ", apart " + apart);
		}

		input.holdKeyFor(options -> options.keyShift, 5);
		context.waitTicks(10);
		check(failures, context.computeOnClient(mc -> mc.player.getVehicle() == null), name + ": did not get off");
		server.runCommand("gamemode creative @a");
		server.runCommand("tp @a " + (at.x - 40) + " " + at.y + " " + at.z);
		server.runOnServer(s -> animal(s.overworld().getEntity(id)).drives(0.8, 0, false));
		context.waitTicks(200);
		String after = server.computeOnServer(s -> animal(s.overworld().getEntity(id)).behaviour());
		LabMod.LOGGER.info("ride {}: after getting off it does {}", name, after);
		check(failures, !after.equals("ridden"), name + ": routine did not resume");
		server.runOnServer(s -> s.overworld().getEntity(id).discard());
		server.runCommand("gamemode survival @a");
		context.waitTicks(5);
	}

	/** Twenty ticks of riding: the server's speed, the client's gait, and whether the client was ever set back. */
	private static void measure(ClientGameTestContext context, TestServerContext server, int id, String name,
			String gait, List<String> failures) {
		float expected = server.computeOnServer(s -> animal(s.overworld().getEntity(id)).gaitSpeed(gait));
		double start = server.computeOnServer(s -> s.overworld().getEntity(id).getZ());
		double last = context.computeOnClient(mc -> mc.level.getEntity(id).getZ());
		double back = 0, apart = 0;
		List<String> gaits = new ArrayList<>();
		for (int tick = 0; tick < 20; tick++) {
			context.waitTick();
			double z = context.computeOnClient(mc -> mc.level.getEntity(id).getZ());
			back = Math.max(back, last - z);
			last = z;
			apart = Math.max(apart, apart(context, server, id));
			gaits.add(context.computeOnClient(mc -> {
				LabAnimal animal = animal(mc.level.getEntity(id));
				Clip seen = animal.rig().gaitFor(animal.walkSpeed(1));
				return seen == null ? "stand" : seen.name();
			}));
		}
		double speed = server.computeOnServer(s -> s.overworld().getEntity(id).getZ()) - start;
		LabMod.LOGGER.info(String.format(Locale.ROOT,
				"ride %s %s: server %.2f blocks/s (gait %.2f), client gaits %s, apart %.2f, set back %.3f", name, gait, speed,
				expected, gaits.stream().distinct().toList(), apart, back));
		check(failures, Math.abs(speed - expected) < 0.15 * expected, name + " " + gait + ": " + speed + " not " + expected);
		check(failures, apart < APART && back < 0.01, name + " " + gait + ": apart " + apart + ", set back " + back);
		check(failures, gaits.stream().filter(gait::equals).count() >= 18, name + " " + gait + ": client gait " + gaits);
	}

	private static double apart(ClientGameTestContext context, TestServerContext server, int id) {
		double there = server.computeOnServer(s -> s.overworld().getEntity(id).getZ());
		return Math.abs(context.computeOnClient(mc -> mc.level.getEntity(id).getZ()) - there);
	}

	/**
	 * A shot from its side of one standing with riders on. The game does not draw the client's own player for a camera
	 * that is not it, so the riders are further players of the server.
	 */
	private static void portrait(ClientGameTestContext context, TestServerContext server, Vec3 at,
			EntityType<Grazer> type, String name, int riders) {
		LabClientGameTest.tpLooking(server, at.x - 14, at.y, at.z, at.x, at.y + 1, at.z);
		List<ServerPlayer> seated = new ArrayList<>();
		int id = server.computeOnServer(s -> {
			Grazer animal = type.create(s.overworld(), EntitySpawnReason.COMMAND);
			animal.snapTo(at.x, at.y, at.z, 0.0F, 0.0F);
			animal.setYBodyRot(0.0F);
			animal.setYHeadRot(0.0F);
			animal.manual();
			animal.setItemSlot(EquipmentSlot.SADDLE, new ItemStack(Items.SADDLE));
			s.overworld().addFreshEntity(animal);
			for (int i = 0; i < riders; i++) {
				var cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), "rider" + i), false);
				ServerPlayer rider = new ServerPlayer(s, s.overworld(), cookie.gameProfile(), cookie.clientInformation());
				Connection connection = new Connection(PacketFlow.SERVERBOUND);
				new EmbeddedChannel(connection);
				s.getPlayerList().placeNewPlayer(connection, rider, cookie);
				rider.snapTo(at.x, at.y, at.z, 0.0F, 0.0F);
				if (i == 0) {
					animal.setOwner(rider);    // a wild horse throws its rider
				}
				rider.startRiding(animal);
				seated.add(rider);
			}
			return animal.getId();
		});
		context.waitTicks(40);
		context.runOnClient(mc -> {
			Entity animal = mc.level.getEntity(id);
			if (animal.getPassengers().size() != riders) {
				throw new AssertionError(name + " carries " + animal.getPassengers().size());
			}
			ArmorStand camera = new ArmorStand(EntityTypes.ARMOR_STAND, mc.level);
			camera.snapTo(animal.getX() - 4.5, animal.getY(), animal.getZ(), -90.0F, 5.0F);
			camera.setYHeadRot(-90.0F);
			mc.setCameraEntity(camera);
		});
		context.waitTicks(5);
		context.takeScreenshot("ride_" + name + "_" + riders);
		context.runOnClient(mc -> mc.setCameraEntity(mc.player));
		server.runOnServer(s -> {
			seated.forEach(rider -> {
				rider.stopRiding();
				s.getPlayerList().remove(rider);
			});
			s.overworld().getEntity(id).discard();
		});
		context.waitTicks(5);
	}

	private static Clip clip(Minecraft mc, int id) {
		return animal(mc.level.getEntity(id)).action();
	}

	private static LabAnimal animal(Entity entity) {
		return (LabAnimal) entity;
	}

	private static void check(List<String> failures, boolean ok, String what) {
		if (!ok) {
			LabMod.LOGGER.error("ride: {}", what);
			failures.add(what);
		}
	}
}
