package brutalvanilla.kit.client;

import brutalvanilla.anim.AnimRig;
import brutalvanilla.kit.AnimatedMob;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.animation.AnimationDefinition;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import org.jspecify.annotations.Nullable;

/**
 * Renders an animated mob. Each frame it advances the mob's animation player to the level's game time and puts the
 * resulting frame into the render state, with the ear lock: a game-driven adder that turns the ears towards the
 * entity the server names, fading in and out over {@link #EAR_FADE} with its yaw eased on the entity (render states
 * are shared between entities); while it has weight it locks the ears for the player (no ear gesture starts, a
 * running one fades). With a blink texture the mob blinks ({@link #isBlinking}).
 */
public class AnimatedMobRenderer<T extends AnimatedMob> extends MobRenderer<T, AnimatedRenderState, AnimatedModel> {
	private static final float EAR_FADE = 0.2F;
	/** Each window of this many ticks has one blink, starting in its first {@link #BLINK_START_SPREAD} ticks. */
	private static final int BLINK_CYCLE = 100;
	private static final int BLINK_START_SPREAD = 60;
	private final Identifier texture;
	private final @Nullable Identifier blinkTexture;
	private final long earLocks;

	/**
	 * @param layer the generated geometry's layer
	 * @param rig the play data's rig
	 * @param keyframes the generated keyframes of each clip, by name
	 * @param blinkTexture the texture with the eyes shut, null for a mob that does not blink
	 */
	public AnimatedMobRenderer(EntityRendererProvider.Context context, ModelLayerLocation layer, AnimRig rig,
			Map<String, AnimationDefinition> keyframes, Identifier texture, @Nullable Identifier blinkTexture,
			float shadowRadius) {
		super(context, new AnimatedModel(context.bakeLayer(layer), rig, keyframes), shadowRadius);
		this.texture = texture;
		this.blinkTexture = blinkTexture;
		earLocks = rig.mask(Set.of(AnimatedModel.EAR_RIGHT, AnimatedModel.EAR_LEFT));
	}

	@Override
	public AnimatedRenderState createRenderState() {
		return new AnimatedRenderState();
	}

	@Override
	public void extractRenderState(T entity, AnimatedRenderState state, float partialTicks) {
		super.extractRenderState(entity, state, partialTicks);
		double now = (entity.level().getGameTime() + partialTicks) / AnimatedMob.TICKS_PER_SECOND;
		Entity target = entity.level().getEntity(entity.earTargetId());
		float targetYaw = Float.NaN;
		if (target != null) {
			double dx = target.getX() - entity.getX();
			double dz = target.getZ() - entity.getZ();
			targetYaw = Mth.wrapDegrees((float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90.0F - state.bodyRot);
		}
		entity.updateEarLock(now, EAR_FADE, targetYaw);
		state.earLock = entity.earLockWeight();
		state.earYaw = entity.earYaw();
		entity.animPlayer().update(
				now,
				entity.isAlive(),
				entity.actionState(),
				entity.walkedDistance(partialTicks),
				entity.walkSpeed(partialTicks),
				state.earLock > 0 ? earLocks : 0L,
				state.frame);
		state.blinking = blinkTexture != null && isBlinking(entity.getId(), entity.tickCount);
	}

	@Override
	public Identifier getTextureLocation(AnimatedRenderState state) {
		return state.blinking && blinkTexture != null ? blinkTexture : texture;
	}

	/** Whether a mob blinks at {@code tick}: one blink of 3 or 4 ticks per cycle, spread by entity id. */
	public static boolean isBlinking(int entityId, int tick) {
		int cycle = Math.floorDiv(tick, BLINK_CYCLE);
		int hash = Mth.murmurHash3Mixer(Mth.murmurHash3Mixer(entityId) + cycle);
		int start = Math.floorMod(hash, BLINK_START_SPREAD);
		int length = 3 + (hash >>> 31);
		int inCycle = tick - cycle * BLINK_CYCLE;
		return inCycle >= start && inCycle < start + length;
	}
}
