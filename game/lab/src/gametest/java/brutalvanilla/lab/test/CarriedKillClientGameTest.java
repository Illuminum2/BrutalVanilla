package brutalvanilla.lab.test;

import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.Species;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EntitySpawnReason;

/** A cat with the squirrel it killed in its mouth, drawn on the client: the game does not crash, and it is in the shot. */
public final class CarriedKillClientGameTest implements FabricClientGameTest {
	private static final int DRAWN_TICKS = 20;

	@Override
	public void runTest(ClientGameTestContext context) {
		context.getInput().resizeWindow(1280, 720);
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			TestServerContext server = world.getServer();
			server.runCommand("time set noon");
			BlockPos spawn = server.computeOnServer(s -> s.getPlayerList().getPlayers().getFirst().blockPosition());
			double x = spawn.getX() + 0.5, y = spawn.getY(), z = spawn.getZ() + 4.5;
			int id = server.computeOnServer(s -> {
				var level = s.overworld();
				Grazer cat = Species.DOMESTIC_CAT.create(level, EntitySpawnReason.COMMAND);
				cat.snapTo(x, y, z, 0, 0);
				cat.manual();
				level.addFreshEntity(cat);
				cat.killedEntity(level, Species.RED_SQUIRREL.create(level, EntitySpawnReason.COMMAND),
						cat.damageSources().mobAttack(cat));
				cat.carry(true);
				return cat.getId();
			});
			LabClientGameTest.tpLooking(server, x + 1.5, y, z + 1.5, x, y + 0.3, z);
			context.waitTicks(DRAWN_TICKS);
			context.runOnClient(mc -> {
				if (mc.level == null || !(mc.level.getEntity(id) instanceof Grazer cat)
						|| cat.carried() != Species.RED_SQUIRREL) {
					throw new AssertionError("no cat with a squirrel on the client");
				}
			});
			context.takeScreenshot("carried_kill");
		}
	}
}
