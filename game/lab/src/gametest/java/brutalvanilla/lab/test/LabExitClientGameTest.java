package brutalvanilla.lab.test;

import brutalvanilla.anim.ActionState.Exit;
import brutalvanilla.anim.Clip;
import brutalvanilla.lab.Bison;
import brutalvanilla.lab.LabMod;
import java.util.List;
import java.util.Locale;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;

/**
 * The ways out of an action side by side, for the owner's comparison of the exit modes ({@link Exit}): for sleep,
 * wallow (lying) and graze (standing), each held a second into its loop section, then hurried (every mode) or
 * released ({@code AUTHORED} and {@code DIRECT_ALL}), with {@value #FRAMES} shots evenly spaced over the exit, from
 * the side, the same camera every time. The shots are saved as {@code exit_<action>_<way>_<mode>_<frame>} under
 * {@code build/run/clientGameTest/screenshots/}. Runs with {@code ./gradlew :lab:runClientGameTest}.
 */
public final class LabExitClientGameTest implements FabricClientGameTest {
	private static final int WINDOW_WIDTH = 1280;
	private static final int WINDOW_HEIGHT = 720;
	private static final int SETTLE_TICKS = 10;
	private static final int FRAMES = 5;
	/** The hurry's budget: the time the owner named for a fast exit. */
	private static final float BUDGET = 1.2F;
	private static final List<String> ACTIONS = List.of("sleep", "wallow", "graze");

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
			context.runOnClient(mc -> {
				if (!mc.gui.hud.isHidden()) {
					mc.gui.hud.toggle();
				}
			});
			LabClientGameTest.tpLooking(server, x + 5.0, y, z + 0.5, x, y + 0.9, z + 0.5);
			for (String action : ACTIONS) {
				for (Exit exit : Exit.values()) {
					shoot(context, server, x, y, z, action, exit, true);
				}
				shoot(context, server, x, y, z, action, Exit.AUTHORED, false);
				shoot(context, server, x, y, z, action, Exit.DIRECT_ALL, false);
			}
		}
	}

	/** A fresh bison holds {@code action} in {@code exit}, is hurried or released, and is shot over the exit. */
	private static void shoot(ClientGameTestContext context, TestServerContext server, double x, double y, double z,
			String action, Exit exit, boolean hurry) {
		int id = server.computeOnServer(s -> {
			Bison bison = LabMod.BISON.create(s.overworld(), EntitySpawnReason.COMMAND);
			bison.snapTo(x, y, z, 0.0F, 0.0F);
			bison.setYBodyRot(0.0F);
			bison.setYHeadRot(0.0F);
			bison.setExit(exit);
			s.overworld().addFreshEntity(bison);
			bison.start(action);
			return bison.getId();
		});
		Clip clip = server.computeOnServer(s -> bison(s.overworld().getEntity(id)).rig().clip(action));
		context.waitTicks(Math.round(clip.loopStart() * 20) + 20);
		float seconds = server.computeOnServer(s -> {
			Bison bison = bison(s.overworld().getEntity(id));
			float left = hurry ? bison.secondsLeftIfHurried(BUDGET) : bison.secondsLeftIfReleased();
			if (hurry) {
				bison.hurry(BUDGET);
			} else {
				bison.release();
			}
			return left;
		});
		int ticks = Math.round(seconds * 20);
		String name = String.format(Locale.ROOT, "exit_%s_%s_%s_", action, hurry ? "hurry" : "release",
				exit.name().toLowerCase(Locale.ROOT));
		int done = 0;
		for (int f = 0; f < FRAMES; f++) {
			int at = Math.round((float) f * ticks / (FRAMES - 1));
			context.waitTicks(at - done);
			done = at;
			context.takeScreenshot(name + f);
		}
		server.runOnServer(s -> s.overworld().getEntity(id).discard());
		context.waitTicks(2);
	}

	private static Bison bison(Entity entity) {
		if (!(entity instanceof Bison bison)) {
			throw new AssertionError("no bison: " + entity);
		}
		return bison;
	}
}
