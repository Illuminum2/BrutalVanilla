package brutalvanilla.lab.test;

import brutalvanilla.lab.LabWorld;
import brutalvanilla.lab.Review;
import brutalvanilla.lab.client.AutoWorld;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.screens.TitleScreen;

/**
 * The dev client's way into the lab's world, with no input: from the title screen into a new world, made for the
 * lab, with the review running and its panel shown (screenshot {@code review_panel}); then, after leaving, into the
 * same world again. The client goes back to the title screen at the end, as the test framework needs.
 */
public final class LabWorldClientGameTest implements FabricClientGameTest {
	private static final int WINDOW_WIDTH = 1280;
	private static final int WINDOW_HEIGHT = 720;
	private static final int OPEN_TICKS = 2400;
	private static final int SETTLE_TICKS = 60;

	@Override
	public void runTest(ClientGameTestContext context) {
		context.getInput().resizeWindow(WINDOW_WIDTH, WINDOW_HEIGHT);
		deleteWorld();
		enter(context);
		context.runOnClient(client -> {
			if (client.gui.hud.isHidden()) {
				client.gui.hud.toggle();
			}
		});
		context.waitTicks(SETTLE_TICKS);
		context.takeScreenshot("review_panel");
		leave(context);
		enter(context);
		leave(context);
	}

	private static void enter(ClientGameTestContext context) {
		context.runOnClient(client -> AutoWorld.start());
		try {
			context.waitFor(client -> client.player != null && client.getSingleplayerServer() != null
					&& Review.published() != null && Review.published().tester().present(), OPEN_TICKS);
		} catch (AssertionError e) {
			throw new AssertionError("the lab's world did not open; on screen: " + context.computeOnClient(client ->
					client.gui.screen() == null ? "none" : client.gui.screen().getClass().getName() + " "
							+ client.gui.screen().getTitle().getString()), e);
		}
		context.runOnClient(client -> {
			String name = client.getSingleplayerServer().getWorldData().getLevelName();
			if (!LabWorld.NAME.equals(name)) {
				throw new AssertionError("opened " + name);
			}
		});
	}

	private static void leave(ClientGameTestContext context) {
		context.runOnClient(client -> client.disconnect(new TitleScreen(), false));
		context.waitForScreen(TitleScreen.class);
	}

	private static void deleteWorld() {
		Path world = FabricLoader.getInstance().getGameDir().resolve("saves").resolve(LabWorld.FOLDER);
		if (!Files.exists(world)) {
			return;
		}
		try (Stream<Path> files = Files.walk(world)) {
			for (Path file : files.sorted(Comparator.reverseOrder()).toList()) {
				Files.delete(file);
			}
		} catch (IOException e) {
			throw new AssertionError("could not delete " + world, e);
		}
	}
}
