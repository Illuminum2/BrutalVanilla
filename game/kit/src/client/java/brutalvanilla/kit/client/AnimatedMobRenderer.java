package brutalvanilla.kit.client;

import brutalvanilla.anim.AnimRig;
import brutalvanilla.anim.Clip;
import brutalvanilla.kit.AnimatedMob;
import brutalvanilla.kit.MobAnimation.Phase;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.animation.AnimationDefinition;
import net.minecraft.client.color.ColorLerper;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Renders an animated mob. Each frame it advances the mob's animation player to the level's game time and puts the
 * resulting frame into the render state, with the ear lock: a game-driven adder that turns the ears towards the
 * entity the server names, fading in and out over {@link #EAR_FADE} with its yaw eased on the entity (render states
 * are shared between entities); while it has weight it locks the ears for the player (no ear gesture starts, a
 * running one fades). With a blink texture the mob blinks ({@link #isBlinking}), and keeps its eyes shut while it
 * holds an action it sleeps in ({@link #eyesShut}).
 *
 * <p>With {@link #showHitShapes} on, it outlines the mob's collision box and hit parts each frame, without the
 * debug key; off by default.
 */
public class AnimatedMobRenderer<T extends AnimatedMob> extends MobRenderer<T, AnimatedRenderState, AnimatedModel> {
	private static final float EAR_FADE = 0.2F;
	/** Each window of this many ticks has one blink, starting in its first {@link #BLINK_START_SPREAD} ticks. */
	private static final int BLINK_CYCLE = 100;
	private static final int BLINK_START_SPREAD = 60;
	private static final int COLLISION_BOX_COLOUR = 0xFF40E0FF;
	private static final int HIT_PART_COLOUR = 0xFFFF9020;
	private static boolean hitShapesShown;
	private final Identifier texture;
	private final @Nullable Identifier blinkTexture;
	private final Set<String> sleepActions;
	private final long earLocks;
	private final EntityRenderDispatcher dispatcher;

	/**
	 * @param layer the generated geometry's layer
	 * @param rig the play data's rig
	 * @param keyframes the generated keyframes of each clip, by name
	 * @param blinkTexture the texture with the eyes shut, null for a mob that does not blink
	 * @param sleepActions the actions whose hold is sleep, from the plan's rest behaviour; other low poses (wallow)
	 *     blink as usual
	 */
	public AnimatedMobRenderer(EntityRendererProvider.Context context, ModelLayerLocation layer, AnimRig rig,
			Map<String, AnimationDefinition> keyframes, Identifier texture, @Nullable Identifier blinkTexture,
			Set<String> sleepActions, float shadowRadius) {
		super(context, new AnimatedModel(context.bakeLayer(layer), rig, keyframes), shadowRadius);
		this.texture = texture;
		this.blinkTexture = blinkTexture;
		this.sleepActions = Set.copyOf(sleepActions);
		addLayer(new CarriedPreyLayer(this));
		addLayer(new DyedWoolLayer(this, new AnimatedModel(context.bakeLayer(layer), rig, keyframes)));
		dispatcher = context.getEntityRenderDispatcher();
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
		state.blinking = blinkTexture != null
				&& eyesShut(sleepActions, entity.action(), entity.phase(), entity.getId(), entity.tickCount);
		state.prey = prey(entity, partialTicks);
		DyeColor dye = entity.dyeColor();
		// The tints of the game's sheep, which the light grey wool is painted for.
		state.woolColor = dye == null ? 0 : ColorLerper.Type.SHEEP.getColor(dye);
		if (hitShapesShown) {
			outlineHitShapes(entity, partialTicks);
		}
	}

	@Override
	public void submit(AnimatedRenderState state, PoseStack poseStack, SubmitNodeCollector collector,
			CameraRenderState camera) {
		state.camera = camera;
		super.submit(state, poseStack, collector, camera);
	}

	/** The render state of the prey it carries, null for none or one that cannot be made or drawn here. */
	private @Nullable EntityRenderState prey(T hunter, float partialTicks) {
		EntityType<?> type = hunter.carried();
		if (type == null) {
			hunter.standIn = null;
			return null;
		}
		Entity prey = hunter.standIn;
		if (prey == null || prey.getType() != type || prey.level() != hunter.level()) {
			prey = type.create(hunter.level(), EntitySpawnReason.LOAD);
			if (prey == null) {
				return null;
			}
			// Dead to its renderer, so it plays no idle; never ticked, so it does not tip over or turn red.
			if (prey instanceof LivingEntity living) {
				living.setHealth(0);
			}
			// It never enters the level, which would give it one, and the game's renderer asks for it.
			prey.setId(hunter.getId());
			hunter.standIn = prey;
		}
		return renderState(dispatcher.getRenderer(prey), prey, partialTicks);
	}

	private static <E extends Entity> @Nullable EntityRenderState renderState(
			@Nullable EntityRenderer<? super E, ?> renderer, E prey, float partialTicks) {
		return renderer == null ? null : renderer.createRenderState(prey, partialTicks);
	}

	/** Whether every animated mob's hit shapes are outlined. */
	public static void showHitShapes(boolean shown) {
		hitShapesShown = shown;
	}

	public static boolean hitShapesShown() {
		return hitShapesShown;
	}

	/** Outlines the collision box and the hit parts where the mob is drawn this frame. */
	private static void outlineHitShapes(AnimatedMob entity, float partialTicks) {
		Vec3 offset = entity.getPosition(partialTicks).subtract(entity.position());
		Gizmos.cuboid(entity.getBoundingBox().move(offset), GizmoStyle.stroke(COLLISION_BOX_COLOUR));
		for (AABB part : entity.hitParts()) {
			Gizmos.cuboid(part.move(offset), GizmoStyle.stroke(HIT_PART_COLOUR));
		}
	}

	@Override
	public Identifier getTextureLocation(AnimatedRenderState state) {
		return state.blinking && blinkTexture != null ? blinkTexture : texture;
	}

	/**
	 * Whether a mob's eyes are shut at {@code tick}: through the hold of one of its {@code sleepActions}, else
	 * while it blinks. A release, hurry or cut ends the hold, so the eyes open as it wakes.
	 */
	public static boolean eyesShut(Set<String> sleepActions, @Nullable Clip action, Phase phase, int entityId,
			int tick) {
		return phase == Phase.HOLD && action != null && sleepActions.contains(action.name())
				|| isBlinking(entityId, tick);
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
