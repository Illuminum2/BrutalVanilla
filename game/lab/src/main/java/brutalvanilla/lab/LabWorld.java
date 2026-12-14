package brutalvanilla.lab;

import net.minecraft.server.MinecraftServer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.gamerules.GameRules;

/**
 * The lab's world, which the dev client opens by itself (made the first time): superflat and creative, always
 * midday and clear, peaceful, with no mobs but the review's bison and nothing griefed. Its review runs only here, so
 * other worlds, and the tests' worlds, are left as they are.
 */
public final class LabWorld {
	/** The world's name, which tells it apart. */
	public static final String NAME = "Lab world";
	/** The world's folder under {@code saves/}. */
	public static final String FOLDER = "lab-world";
	private static final int CLEAR_TICKS = 1_000_000;

	private LabWorld() {
	}

	static boolean isLab(MinecraftServer server) {
		return NAME.equals(server.getWorldData().getLevelName());
	}

	/** Server, as the world opens: holds the weather and time, and keeps mobs out. */
	static void prepare(MinecraftServer server) {
		GameRules rules = server.getGameRules();
		rules.set(GameRules.ADVANCE_TIME, false, server);
		rules.set(GameRules.ADVANCE_WEATHER, false, server);
		rules.set(GameRules.SPAWN_MOBS, false, server);
		rules.set(GameRules.MOB_GRIEFING, false, server);
		server.setDifficulty(Difficulty.PEACEFUL, true);
		server.setWeatherParameters(CLEAR_TICKS, 0, false, false);
		server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withSuppressedOutput(),
				"time set noon");
	}
}
