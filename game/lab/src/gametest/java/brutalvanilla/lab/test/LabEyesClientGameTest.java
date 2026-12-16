package brutalvanilla.lab.test;

import brutalvanilla.anim.Clip;
import brutalvanilla.kit.client.AnimatedMobRenderer;
import brutalvanilla.kit.client.AnimatedRenderState;
import brutalvanilla.lab.Bison;
import brutalvanilla.lab.LabMod;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;

/**
 * The bison's eyes as the kit's renderer draws them: blinking while awake, shut through a whole cycle of sleep's loop
 * section, blinking again once sleep is released, hurried or cut, and blinking through wallow (a low pose that is
 * not sleep). The {@link EyesFixtures} do the same in a sleeping action of another name, and keep the one texture
 * without a blink pair. Runs with {@code ./gradlew :lab:runClientGameTest}.
 */
public final class LabEyesClientGameTest implements FabricClientGameTest {
	private static final int SETTLE_TICKS = 10;
	/** Past the loop section's start, so the hold has begun. */
	private static final int INTO_HOLD_TICKS = 10;
	/** Ticks of the blink cycle: each has one blink. */
	private static final int BLINK_CYCLE = 100;

	@Override
	public void runTest(ClientGameTestContext context) {
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			TestServerContext server = world.getServer();
			BlockPos spawn = server.computeOnServer(s -> s.getPlayerList().getPlayers().getFirst().blockPosition());

			int awake = spawn(context, server, spawn, LabMod.BISON, null);
			expectBlinking(context, awake, BLINK_CYCLE, "awake");

			sleeps(context, server, spawn, LabMod.BISON, "sleep");
			sleeps(context, server, spawn, EyesFixtures.roosting, EyesFixtures.ROOST);

			int wallowing = spawn(context, server, spawn, LabMod.BISON, "wallow");
			Clip wallow = clip(server, wallowing, "wallow");
			expectBlinking(context, wallowing, Math.round((wallow.loopEnd() - wallow.loopStart()) * 20), "wallowing");
			neverSwaps(context, spawn(context, server, spawn, EyesFixtures.unpaired, null), "awake without a pair");
			neverSwaps(context, spawn(context, server, spawn, EyesFixtures.unpaired, "sleep"), "asleep without a pair");
		}
	}

	/** Shut through a whole loop and blink cycle of the hold, on the blink texture; blinking again however it wakes. */
	private static void sleeps(ClientGameTestContext context, TestServerContext server, BlockPos spawn,
			EntityType<Bison> type, String action) {
		int asleep = spawn(context, server, spawn, type, action);
		Clip sleep = clip(server, asleep, action);
		int cycle = Math.max(BLINK_CYCLE, Math.round((sleep.loopEnd() - sleep.loopStart()) * 20) + 1);
		for (int tick = 0; tick < cycle; tick++) {
			if (!texture(context, asleep).endsWith("_blink.png")) {
				throw new AssertionError("eyes opened " + tick + " ticks into the hold of " + action);
			}
			context.waitTick();
		}
		wake(context, server, spawn, type, action, "released", Bison::release);
		wake(context, server, spawn, type, action, "hurried", b -> b.hurry(1.2F));
		wake(context, server, spawn, type, action, "cut", Bison::cut);
	}

	/** Without a blink texture it keeps its own through a whole blink cycle. */
	private static void neverSwaps(ClientGameTestContext context, int id, String when) {
		for (int tick = 0; tick < BLINK_CYCLE; tick++) {
			String texture = texture(context, id);
			if (!texture.equals("textures/entity/bison.png")) {
				throw new AssertionError(when + ": drew " + texture + ", tick " + tick);
			}
			context.waitTick();
		}
	}

	/** A sleeping bison woken by {@code wake} blinks as usual from the next tick, for a whole blink cycle. */
	private static void wake(ClientGameTestContext context, TestServerContext server, BlockPos spawn,
			EntityType<Bison> type, String action, String how, Consumer<Bison> wake) {
		int id = spawn(context, server, spawn, type, action);
		server.runOnServer(s -> wake.accept((Bison) s.overworld().getEntity(id)));
		context.waitTick();
		expectBlinking(context, id, BLINK_CYCLE, how + " from " + action);
	}

	/** A fresh bison next to the player, holding {@code action} (if any) a little past its way in. */
	private static int spawn(ClientGameTestContext context, TestServerContext server, BlockPos spawn,
			EntityType<Bison> type, String action) {
		server.runCommand("kill @e[type=!player]");
		int id = server.computeOnServer(s -> {
			Bison bison = type.create(s.overworld(), EntitySpawnReason.COMMAND);
			bison.snapTo(spawn.getX() + 4.0, spawn.getY(), spawn.getZ(), 0.0F, 0.0F);
			s.overworld().addFreshEntity(bison);
			if (action != null) {
				bison.start(action);
			}
			return bison.getId();
		});
		int wait = action == null ? 0 : Math.round(clip(server, id, action).loopStart() * 20) + INTO_HOLD_TICKS;
		context.waitTicks(SETTLE_TICKS + wait);
		return id;
	}

	/** For {@code ticks}, the eyes are shut exactly while the bison blinks, and open at least once. */
	private static void expectBlinking(ClientGameTestContext context, int id, int ticks, String when) {
		boolean opened = false;
		for (int tick = 0; tick < ticks; tick++) {
			boolean[] shutAndBlinking = context.computeOnClient(mc -> {
				Entity entity = mc.level.getEntity(id);
				return new boolean[] {render(entity).blinking,
						AnimatedMobRenderer.isBlinking(entity.getId(), entity.tickCount)};
			});
			if (shutAndBlinking[0] != shutAndBlinking[1]) {
				throw new AssertionError(when + ": eyes " + (shutAndBlinking[0] ? "shut" : "open")
						+ " out of blink, tick " + tick);
			}
			opened |= !shutAndBlinking[0];
			context.waitTick();
		}
		if (!opened) {
			throw new AssertionError(when + ": eyes never opened");
		}
	}

	/** The path of the texture the renderer draws it with now. */
	private static String texture(ClientGameTestContext context, int id) {
		return context.computeOnClient(mc -> {
			Entity entity = mc.level.getEntity(id);
			return renderer(entity).getTextureLocation(render(entity)).getPath();
		});
	}

	private static Clip clip(TestServerContext server, int id, String action) {
		return server.computeOnServer(s -> ((Bison) s.overworld().getEntity(id)).rig().clip(action));
	}

	@SuppressWarnings("unchecked")
	private static AnimatedMobRenderer<Bison> renderer(Entity entity) {
		return (AnimatedMobRenderer<Bison>) (Object) Minecraft.getInstance().getEntityRenderDispatcher()
				.getRenderer(entity);
	}

	/** The render state the bison's renderer extracts for it now. */
	private static AnimatedRenderState render(Entity entity) {
		AnimatedMobRenderer<Bison> renderer = renderer(entity);
		AnimatedRenderState state = renderer.createRenderState();
		renderer.extractRenderState((Bison) entity, state, 0.0F);
		return state;
	}
}
