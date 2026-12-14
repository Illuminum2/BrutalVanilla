package brutalvanilla.lab.test;

import brutalvanilla.lab.Bison;
import brutalvanilla.lab.LabMod;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.Locale;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EntitySpawnReason;

/**
 * The bison on the client, rendered by the kit: it grazes in the test world (flat), seen from the side, and the shot
 * is saved as {@code <backend>_bison_grazing} under {@code build/run/clientGameTest/screenshots/}. Runs with
 * {@code ./gradlew :lab:runClientGameTest}.
 */
public final class LabClientGameTest implements FabricClientGameTest {
	/** Bigger than the default 854 x 480, so the textures are readable in the shot. */
	private static final int WINDOW_WIDTH = 1280;
	private static final int WINDOW_HEIGHT = 720;
	private static final int SETTLE_TICKS = 10;
	/** Into graze's loop section (its head is down by then). */
	private static final int GRAZE_TICKS = 60;
	private static final double EYE_HEIGHT = 1.62;

	@Override
	public void runTest(ClientGameTestContext context) {
		context.getInput().resizeWindow(WINDOW_WIDTH, WINDOW_HEIGHT);
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			TestServerContext server = world.getServer();
			server.runCommand("time set noon");
			BlockPos spawn = server.computeOnServer(s -> s.getPlayerList().getPlayers().getFirst().blockPosition());
			double x = spawn.getX() - 6.0;
			double y = spawn.getY();
			double z = spawn.getZ() - 6.5;
			int id = server.computeOnServer(s -> {
				Bison bison = LabMod.BISON.create(s.overworld(), EntitySpawnReason.COMMAND);
				bison.snapTo(x, y, z, 0.0F, 0.0F);
				bison.setYBodyRot(0.0F);
				bison.setYHeadRot(0.0F);
				s.overworld().addFreshEntity(bison);
				bison.start("graze");
				return bison.getId();
			});
			context.runOnClient(mc -> {
				if (!mc.gui.hud.isHidden()) {
					mc.gui.hud.toggle();
				}
			});
			context.waitTicks(SETTLE_TICKS);
			context.runOnClient(mc -> {
				if (mc.level == null || !(mc.level.getEntity(id) instanceof Bison)) {
					throw new AssertionError("bison did not reach the client");
				}
			});
			tpLooking(server, x + 5.0, y, z + 0.5, x, y + 0.9, z + 0.5);
			context.waitTicks(GRAZE_TICKS);
			String backend = context.computeOnClient(mc -> RenderSystem.getDevice().getDeviceInfo().backendName())
					.toLowerCase(Locale.ROOT);
			context.takeScreenshot(backend + "_bison_grazing");
		}
	}

	/** Moves the player to the feet position and turns the eyes towards the target. */
	private static void tpLooking(TestServerContext server, double x, double y, double z, double tx, double ty,
			double tz) {
		double dx = tx - x;
		double dy = ty - (y + EYE_HEIGHT);
		double dz = tz - z;
		double yaw = Math.toDegrees(Math.atan2(dz, dx)) - 90.0;
		double pitch = -Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz)));
		server.runCommand(String.format(Locale.ROOT, "tp @a %.3f %.3f %.3f %.2f %.2f", x, y, z, yaw, pitch));
	}
}
