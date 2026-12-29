package brutalvanilla.lab.test;

import brutalvanilla.anim.Clip;
import brutalvanilla.kit.AnimatedMob;
import brutalvanilla.kit.client.AnimatedMobRenderer;
import brutalvanilla.kit.client.AnimatedRenderState;
import brutalvanilla.lab.LabAnimal;
import brutalvanilla.lab.LabMod;
import brutalvanilla.lab.Species;
import com.mojang.blaze3d.platform.NativeImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Predicate;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;

/**
 * Eyes as the kit's renderer draws them, from the generated textures on. Every lab mob's blink texture is there and
 * differs from its open one. The bison, the zebra (asleep on its feet) and the pipistrelle (asleep in its roost) blink
 * while awake, keep their eyes shut through the whole hold of their sleeping action, and blink again once it is
 * released, hurried or cut. The bison blinks through wallow (a low pose that is not sleep), the orca blinks, and a mob
 * without the pair keeps its one texture. {@link EyesFixtures} has the mobs without behaviour. Shots of the
 * eyes are saved as {@code eyes_<mob>_<open|blink|asleep>} under {@code build/run/clientGameTest/screenshots/}. Runs
 * with {@code ./gradlew :lab:runClientGameTest}.
 */
public final class LabEyesClientGameTest implements FabricClientGameTest {
	private static final int SETTLE_TICKS = 10;
	/** Past the loop section's start, so the hold has begun. */
	private static final int INTO_HOLD_TICKS = 10;
	/** Ticks of the blink cycle: each has one blink. */
	private static final int BLINK_CYCLE = 100;
	/** Blocks from the player to the mob. */
	private static final double BESIDE = 4.0;
	/** Blocks above the ground the roosting pipistrelle is shot at. */
	private static final double HANGING = 3.0;

	@Override
	public void runTest(ClientGameTestContext context) {
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			TestServerContext server = world.getServer();
			BlockPos spawn = server.computeOnServer(s -> s.getPlayerList().getPlayers().getFirst().blockPosition());

			List<EntityType<? extends AnimatedMob>> paired = new ArrayList<>(labMobs());
			paired.add(EyesFixtures.pipistrelle);
			paired.add(EyesFixtures.orca);
			context.runOnClient(mc -> paired.forEach(type -> pair(mc, type)));

			blinks(context, server, spawn, LabMod.BISON);
			blinks(context, server, spawn, Species.PLAINS_ZEBRA);
			blinks(context, server, spawn, EyesFixtures.pipistrelle);
			blinks(context, server, spawn, EyesFixtures.orca);

			sleeps(context, server, spawn, LabMod.BISON, "sleep");
			sleeps(context, server, spawn, Species.PLAINS_ZEBRA, "sleep");
			sleeps(context, server, spawn, EyesFixtures.pipistrelle, "roost");

			int wallowing = spawn(context, server, spawn, LabMod.BISON, "wallow");
			Clip wallow = clip(server, wallowing, "wallow");
			expectBlinking(context, wallowing, Math.round((wallow.loopEnd() - wallow.loopStart()) * 20), "wallowing");
			neverSwaps(context, spawn(context, server, spawn, EyesFixtures.unpaired, null), "awake without a pair");
			neverSwaps(context, spawn(context, server, spawn, EyesFixtures.unpaired, "sleep"), "asleep without a pair");

			shots(context, server, spawn);
		}
	}

	/** Every mob the lab registers. */
	@SuppressWarnings("unchecked")
	private static List<EntityType<? extends AnimatedMob>> labMobs() {
		List<EntityType<? extends AnimatedMob>> mobs = new ArrayList<>();
		for (EntityType<?> type : BuiltInRegistries.ENTITY_TYPE) {
			if (EntityType.getKey(type).getNamespace().equals(LabMod.id("bison").getNamespace())) {
				mobs.add((EntityType<? extends AnimatedMob>) type);
			}
		}
		if (!mobs.contains(Species.PLAINS_ZEBRA)) {
			throw new AssertionError("the zebra is not among the lab's mobs: " + mobs);
		}
		return mobs;
	}

	/** For a mob with a blink pair: the textures the renderer swaps between load from the resources, in one size, and differ somewhere. */
	private static void pair(Minecraft mc, EntityType<? extends AnimatedMob> type) {
		AnimatedMob mob = type.create(mc.level, EntitySpawnReason.COMMAND);
		AnimatedRenderState state = renderer(mob).createRenderState();
		Identifier open = renderer(mob).getTextureLocation(state);
		state.blinking = true;
		Identifier shut = renderer(mob).getTextureLocation(state);
		if (shut.equals(open)) {
			return;    // Built without a blink pair, as the shark, which has no lids.
		}
		try (NativeImage a = image(mc, open); NativeImage b = image(mc, shut)) {
			if (a.getWidth() != b.getWidth() || a.getHeight() != b.getHeight()) {
				throw new AssertionError(shut + " has another size than " + open);
			}
			for (int y = 0; y < a.getHeight(); y++) {
				for (int x = 0; x < a.getWidth(); x++) {
					if (a.getPixel(x, y) != b.getPixel(x, y)) {
						return;
					}
				}
			}
		} catch (IOException error) {
			throw new AssertionError("no texture pair " + open + ", " + shut, error);
		}
		throw new AssertionError(shut + " is the same picture as " + open);
	}

	private static NativeImage image(Minecraft mc, Identifier texture) throws IOException {
		try (InputStream in = mc.getResourceManager().open(texture)) {
			return NativeImage.read(in);
		}
	}

	/** Awake, it blinks through a whole blink cycle and opens its eyes again. */
	private static void blinks(ClientGameTestContext context, TestServerContext server, BlockPos spawn,
			EntityType<? extends AnimatedMob> type) {
		expectBlinking(context, spawn(context, server, spawn, type, null), BLINK_CYCLE, "awake " + type);
	}

	/**
	 * The eyes, close: from the side the zebra's and the orca's open and in a blink, and the zebra's asleep; from
	 * below, as it hangs with its face down, the pipistrelle's asleep.
	 */
	private static void shots(ClientGameTestContext context, TestServerContext server, BlockPos spawn) {
		server.runCommand("time set noon");
		boolean shapes = AnimatedMobRenderer.hitShapesShown();
		context.runOnClient(mc -> {
			AnimatedMobRenderer.showHitShapes(false);
			if (!mc.gui.hud.isHidden()) {
				mc.gui.hud.toggle();
			}
		});
		int zebra = spawn(context, server, spawn, Species.PLAINS_ZEBRA, null);
		look(context, server, spawn, 1.5, 1.1, -1.6, 0.0, 0.0);
		openAndBlink(context, zebra, "plains_zebra");
		spawn(context, server, spawn, Species.PLAINS_ZEBRA, "sleep");
		look(context, server, spawn, 1.2, 1.1, -1.6, 0.0, 0.0);
		context.takeScreenshot("eyes_plains_zebra_asleep");
		int orca = spawn(context, server, spawn, EyesFixtures.orca, null);
		look(context, server, spawn, 0.8, 2.4, -2.2, 0.0, 0.0);
		openAndBlink(context, orca, "orca");
		int bat = spawn(context, server, spawn, EyesFixtures.pipistrelle, "roost");
		server.runOnServer(s -> {
			Entity entity = s.overworld().getEntity(bat);
			entity.setNoGravity(true);
			entity.snapTo(entity.getX(), spawn.getY() + HANGING, entity.getZ(), 0.0F, 0.0F);
		});
		look(context, server, spawn, HANGING, 0.0, 0.0, 0.3, 0.5);
		context.takeScreenshot("eyes_common_pipistrelle_asleep");
		context.runOnClient(mc -> AnimatedMobRenderer.showHitShapes(shapes));
	}

	private static void openAndBlink(ClientGameTestContext context, int id, String mob) {
		Predicate<Minecraft> blinking = mc -> render(mc.level.getEntity(id)).blinking;
		context.waitFor(blinking.negate());
		context.takeScreenshot("eyes_" + mob + "_open");
		context.waitFor(blinking);
		context.takeScreenshot("eyes_" + mob + "_blink");
	}

	/**
	 * Turns the player's eyes to the point {@code up} and {@code ahead} of the mob (it faces south), from {@code east},
	 * {@code south} and {@code below} of that point.
	 */
	private static void look(ClientGameTestContext context, TestServerContext server, BlockPos spawn, double up,
			double ahead, double east, double south, double below) {
		double x = spawn.getX() + BESIDE;
		double y = spawn.getY() + up;
		double z = spawn.getZ() + ahead;
		server.runCommand("gamemode spectator @a");
		LabClientGameTest.tpLooking(server, x + east, y - below - LabClientGameTest.EYE_HEIGHT, z + south, x, y, z);
		context.waitTicks(SETTLE_TICKS);
	}

	/** Shut through a whole loop and blink cycle of the hold, on the blink texture; blinking again however it wakes. */
	private static void sleeps(ClientGameTestContext context, TestServerContext server, BlockPos spawn,
			EntityType<? extends AnimatedMob> type, String action) {
		int asleep = spawn(context, server, spawn, type, action);
		Clip sleep = clip(server, asleep, action);
		int cycle = Math.max(BLINK_CYCLE, Math.round((sleep.loopEnd() - sleep.loopStart()) * 20) + 1);
		for (int tick = 0; tick < cycle; tick++) {
			if (!texture(context, asleep).endsWith("_blink.png")) {
				throw new AssertionError(type + ": eyes opened " + tick + " ticks into the hold of " + action);
			}
			context.waitTick();
		}
		wake(context, server, spawn, type, action, "released", AnimatedMob::release);
		wake(context, server, spawn, type, action, "hurried", b -> b.hurry(1.2F));
		wake(context, server, spawn, type, action, "cut", AnimatedMob::cut);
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

	/** A sleeping mob woken by {@code wake} blinks as usual from the next tick, for a whole blink cycle. */
	private static void wake(ClientGameTestContext context, TestServerContext server, BlockPos spawn,
			EntityType<? extends AnimatedMob> type, String action, String how, Consumer<AnimatedMob> wake) {
		int id = spawn(context, server, spawn, type, action);
		server.runOnServer(s -> wake.accept((AnimatedMob) s.overworld().getEntity(id)));
		context.waitTick();
		expectBlinking(context, id, BLINK_CYCLE, type + " " + how + " from " + action);
	}

	/** A fresh mob next to the player, holding {@code action} (if any) a little past its way in. */
	private static int spawn(ClientGameTestContext context, TestServerContext server, BlockPos spawn,
			EntityType<? extends AnimatedMob> type, String action) {
		server.runOnServer(s -> {
			List<Entity> mobs = new ArrayList<>();
			s.overworld().getAllEntities().forEach(mobs::add);
			mobs.stream().filter(AnimatedMob.class::isInstance).forEach(Entity::discard);
		});
		int id = server.computeOnServer(s -> {
			AnimatedMob mob = type.create(s.overworld(), EntitySpawnReason.COMMAND);
			if (mob instanceof LabAnimal animal) {
				animal.manual();
			}
			mob.snapTo(spawn.getX() + BESIDE, spawn.getY(), spawn.getZ(), 0.0F, 0.0F);
			s.overworld().addFreshEntity(mob);
			if (action != null) {
				mob.start(action);
			}
			return mob.getId();
		});
		int wait = action == null ? 0 : Math.round(clip(server, id, action).loopStart() * 20) + INTO_HOLD_TICKS;
		context.waitTicks(SETTLE_TICKS + wait);
		return id;
	}

	/** For {@code ticks}, the eyes are shut exactly while the mob blinks, and open at least once. */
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
		return server.computeOnServer(s -> ((AnimatedMob) s.overworld().getEntity(id)).rig().clip(action));
	}

	@SuppressWarnings("unchecked")
	private static AnimatedMobRenderer<AnimatedMob> renderer(Entity entity) {
		return (AnimatedMobRenderer<AnimatedMob>) (Object) Minecraft.getInstance().getEntityRenderDispatcher()
				.getRenderer(entity);
	}

	/** The render state the mob's renderer extracts for it now. */
	private static AnimatedRenderState render(Entity entity) {
		AnimatedMobRenderer<AnimatedMob> renderer = renderer(entity);
		AnimatedRenderState state = renderer.createRenderState();
		renderer.extractRenderState((AnimatedMob) entity, state, 0.0F);
		return state;
	}
}
