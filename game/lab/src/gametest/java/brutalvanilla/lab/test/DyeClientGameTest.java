package brutalvanilla.lab.test;

import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.Species;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.phys.Vec3;

/**
 * An undyed, a red and a blue sheep side by side ({@code [owner] dye}, #385), saved as {@code dye_sheep} under
 * {@code build/run/clientGameTest/screenshots/}. Runs with {@code ./gradlew :lab:runClientGameTest}.
 */
public final class DyeClientGameTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		context.getInput().resizeWindow(1280, 720);
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			TestServerContext server = world.getServer();
			server.runCommand("time set noon");
			context.runOnClient(mc -> {
				if (!mc.gui.hud.isHidden()) {
					mc.gui.hud.toggle();
				}
			});
			Vec3 at = server.computeOnServer(s -> s.getPlayerList().getPlayers().getFirst().position()).add(0, 0, -12);
			LabClientGameTest.tpLooking(server, at.x, at.y, at.z + 14, at.x, at.y + 1, at.z);
			DyeColor[] colours = {null, DyeColor.RED, DyeColor.BLUE};
			server.runOnServer(s -> {
				for (int i = 0; i < colours.length; i++) {
					Grazer sheep = Species.DOMESTIC_SHEEP.create(s.overworld(), EntitySpawnReason.COMMAND);
					// Turned a little, so the face, a flank and the legs all show.
					sheep.snapTo(at.x + 2 * (i - 1), at.y, at.z, 40.0F, 0.0F);
					sheep.setYBodyRot(40.0F);
					sheep.setYHeadRot(40.0F);
					sheep.manual();
					sheep.setDyeColor(colours[i]);
					s.overworld().addFreshEntity(sheep);
				}
			});
			context.waitTicks(40);
			context.runOnClient(mc -> {
				ArmorStand camera = new ArmorStand(EntityTypes.ARMOR_STAND, mc.level);
				camera.snapTo(at.x, at.y, at.z + 4, 180.0F, 14.0F);
				camera.setYHeadRot(180.0F);
				mc.setCameraEntity(camera);
			});
			context.waitTicks(5);
			context.takeScreenshot("dye_sheep");
			context.runOnClient(mc -> mc.setCameraEntity(mc.player));
		}
	}
}
