package brutalvanilla.kit.client;

import brutalvanilla.kit.AnimatedMob;
import brutalvanilla.kit.Carcass;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.SubmitNodeStorage;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

/** Draws dead prey by its own renderer, as a stand-in that is in no level: how it lies is its caller's to say. */
final class DeadPrey {
	/** Blocks above its feet at which the game's renderer puts the origin of every model, which grows downwards. */
	private static final float MODEL_ORIGIN = 1.501F;

	private DeadPrey() {}

	/** A stand-in of this type, null for one that cannot be made here or is no living entity. */
	static @Nullable LivingEntity make(EntityType<?> type, Level level, int id) {
		if (!(type.create(level, EntitySpawnReason.LOAD) instanceof LivingEntity made)) {
			return null;
		}
		// Dead to its renderer, so it plays no idle; never ticked, so it does not tip over or turn red.
		made.setHealth(0);
		// It never enters the level, which would give it one, and the game's renderer asks for it.
		made.setId(id);
		return made;
	}

	/** What its renderer draws of it, without what only a living or burning one shows. */
	static LivingEntityRenderState state(LivingEntity standIn, float partialTicks) {
		// Nobody ticks it: between two of its ticks the game's animals would tremble. An animated mob keeps its last frame.
		float at = standIn instanceof AnimatedMob ? partialTicks : 1;
		var state = (LivingEntityRenderState) renderer(standIn).createRenderState(standIn, at);
		state.deathTime = 0;
		state.hasRedOverlay = false;
		state.displayFireAnimation = false;
		state.nameTag = null;
		state.scoreText = null;
		state.leashStates = null;
		state.shadowPieces.clear();
		// A fish out of water would flop.
		state.isInWater = true;
		if (state instanceof AnimatedRenderState animated) {
			animated.turn = null;
			animated.blinking = true;
			animated.prey = null;
		}
		return state;
	}

	@SuppressWarnings("unchecked")
	private static EntityRenderer<LivingEntity, ?> renderer(LivingEntity standIn) {
		return (EntityRenderer<LivingEntity, ?>) Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(standIn);
	}

	static <S extends EntityRenderState> void submit(S prey, PoseStack poseStack, SubmitNodeCollector collector,
			CameraRenderState camera) {
		EntityRenderer<?, ? super S> renderer = Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(prey);
		renderer.submit(prey, poseStack, collector, camera);
	}

	/** The middle of its trunk above its feet and half the trunk's thickness, in blocks. */
	record Trunk(float middle, float half) {}

	/** The trunk of a carcass's stand-in, measured once. */
	static Trunk trunk(Carcass carcass) {
		if (Float.isNaN(carcass.trunkMiddle)) {
			Trunk trunk = measure(carcass.standIn);
			carcass.trunkMiddle = trunk.middle;
			carcass.trunkHalf = trunk.half;
		}
		return new Trunk(carcass.trunkMiddle, carcass.trunkHalf);
	}

	/** Measured on the model as posed: its biggest box is the trunk of every animal. */
	private static Trunk measure(LivingEntity standIn) {
		LivingEntityRenderState state = state(standIn, 1);
		if (!(renderer(standIn) instanceof LivingEntityRenderer<?, ?, ?> renderer)) {
			return new Trunk(standIn.getBbHeight() / 2, standIn.getBbWidth() / 2);
		}
		// A renderer with several models, as for the young, takes the right one as it draws.
		submit(state, new PoseStack(), new SubmitNodeStorage(), new CameraRenderState());
		var measured = new Object() {
			float volume, middle, half;
		};
		var toBlocks = new PoseStack();
		toBlocks.scale(state.scale, state.scale, state.scale);
		if (renderer instanceof AnimatedMobRenderer<?> animated) {
			animated.scale((AnimatedRenderState) state, toBlocks);
		}
		posed(renderer.getModel(), state).root().visit(toBlocks, (pose, path, index, cube) -> {
			float volume = (cube.maxX - cube.minX) * (cube.maxY - cube.minY) * (cube.maxZ - cube.minZ);
			if (volume <= measured.volume) {
				return;
			}
			var min = new Vector3f(Float.MAX_VALUE);
			var max = new Vector3f(-Float.MAX_VALUE);
			for (int corner = 0; corner < 8; corner++) {
				var at = pose.pose().transformPosition(((corner & 1) == 0 ? cube.minX : cube.maxX) / 16,
						((corner & 2) == 0 ? cube.minY : cube.maxY) / 16, ((corner & 4) == 0 ? cube.minZ : cube.maxZ) / 16,
						new Vector3f());
				min.min(at);
				max.max(at);
			}
			measured.volume = volume;
			measured.middle = MODEL_ORIGIN * toBlocks.last().pose().m11() - (min.y + max.y) / 2;
			measured.half = (max.x - min.x) / 2;
		});
		return new Trunk(measured.middle, measured.half);
	}

	@SuppressWarnings("unchecked")
	private static <S extends LivingEntityRenderState> EntityModel<S> posed(EntityModel<?> model, S state) {
		var own = (EntityModel<S>) model;
		own.setupAnim(state);
		return own;
	}
}
