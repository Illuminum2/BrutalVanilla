package brutalvanilla.lab.client;

import brutalvanilla.lab.LabWorld;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.AccessibilityOnboardingScreen;
import net.minecraft.client.gui.screens.BackupConfirmScreen;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.client.tutorial.TutorialSteps;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

/**
 * Takes the dev client straight into the lab's world ({@link LabWorld}): past the first-start accessibility screen
 * and the tutorial, from the title screen into the world (made superflat and creative the first time), confirming the
 * backup and experimental-settings prompts on the way. Once per start: back on the title screen the client stays
 * there. Client game tests start their own worlds, so there it waits for {@link #start}.
 */
public final class AutoWorld {
	private static final String BACKUP_SKIP = "selectWorld.backupJoinSkipButton";
	private static final String EXPERIMENTAL = "selectWorld.warning.experimental.title";
	private static final String YES = "gui.yes";
	private static boolean wanted = System.getProperty("fabric.client.gametest") == null;
	private static boolean opening;

	private AutoWorld() {
	}

	static void register() {
		ClientTickEvents.END_CLIENT_TICK.register(AutoWorld::tick);
		ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> wanted = false);
	}

	/** Client: goes into the lab's world from the title screen, as at the start of the dev client. */
	public static void start() {
		wanted = true;
		opening = false;
	}

	private static void tick(Minecraft client) {
		if (!wanted) {
			return;
		}
		Screen screen = client.gui.screen();
		if (screen instanceof AccessibilityOnboardingScreen) {
			client.options.onboardingAccessibilityFinished();
			client.options.tutorialStep = TutorialSteps.NONE;
			client.options.save();
			client.gui.setScreen(new TitleScreen());
		} else if (screen instanceof TitleScreen && !opening) {
			opening = true;
			client.options.tutorialStep = TutorialSteps.NONE;
			open(client);
		} else if (screen instanceof BackupConfirmScreen) {
			press(screen, BACKUP_SKIP);
		} else if (screen instanceof ConfirmScreen && screen.getTitle().getString()
				.equals(Component.translatable(EXPERIMENTAL).getString())) {
			press(screen, YES);
		}
	}

	private static void open(Minecraft client) {
		if (client.getLevelSource().levelExists(LabWorld.FOLDER)) {
			client.createWorldOpenFlows().openWorld(LabWorld.FOLDER, () -> client.gui.setScreen(new TitleScreen()));
			return;
		}
		LevelSettings settings = new LevelSettings(LabWorld.NAME, GameType.CREATIVE,
				new LevelSettings.DifficultySettings(Difficulty.PEACEFUL, false, false), true,
				WorldDataConfiguration.DEFAULT);
		client.createWorldOpenFlows().createFreshLevel(LabWorld.FOLDER, settings, new WorldOptions(0L, false, false),
				registries -> registries.lookupOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT).value()
						.createWorldDimensions(), new TitleScreen());
	}

	private static void press(Screen screen, String key) {
		String label = Component.translatable(key).getString();
		for (AbstractWidget widget : Screens.getWidgets(screen)) {
			if (widget instanceof Button button && button.getMessage().getString().equals(label)) {
				button.onPress(new MouseButtonInfo(0, 0));
				return;
			}
		}
	}
}
