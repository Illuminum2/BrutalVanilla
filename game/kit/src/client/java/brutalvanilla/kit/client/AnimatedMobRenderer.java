package brutalvanilla.kit.client;

import brutalvanilla.anim.AnimRig;
import brutalvanilla.anim.Clip;
import brutalvanilla.flight.Airframe;
import brutalvanilla.kit.AnimatedMob;
import brutalvanilla.kit.MobAnimation.Phase;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.color.ColorLerper;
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
import org.joml.Quaternionf;
import org.jspecify.annotations.Nullable;

/**
 * Renders an animated mob. Each frame it advances the mob's animation player to the level's game time and puts the
 * resulting frame into the render state, with the ear lock: a game-driven adder that turns the ears towards the
 * entity the server names, fading in and out over {@link #EAR_FADE} with its yaw eased on the entity (render states
 * are shared between entities); while it has weight it locks the ears for the player (no ear gesture starts, a
 * running one fades). With a blink texture the mob blinks ({@link #isBlinking}), and keeps its eyes shut while it
 * holds an action it sleeps in ({@link #eyesShut}). Each form has its own model, animations and textures
 * ({@link FormModel}).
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
	private final Map<String, Look> looks = new HashMap<>();
	private final Set<String> sleepActions;
	private final long earLocks;
	private final EntityRenderDispatcher dispatcher;

	/** One form's baked models; {@code wool} draws its dyed wool, null for one without. */
	private record Look(FormModel form, AnimatedModel model, @Nullable AnimatedModel wool) {}

	/**
	 * @param rig the play data's rig
	 * @param forms what each form is drawn with, by name; a form that is not among them is drawn as the main one
	 * @param sleepActions the actions whose hold is sleep, from the plan's rest behaviour; other low poses (wallow)
	 *     blink as usual
	 */
	public AnimatedMobRenderer(EntityRendererProvider.Context context, AnimRig rig, Map<String, FormModel> forms,
			Set<String> sleepActions, float shadowRadius) {
		super(context, bake(context, rig, forms.get(AnimatedMob.MAIN), true), shadowRadius);
		forms.forEach((name, form) -> {
			boolean main = name.equals(AnimatedMob.MAIN);
			AnimatedModel baked = main ? model : bake(context, rig, form, false);
			looks.put(name, new Look(form, baked, DyedWoolLayer.hasWool(baked)
					? DyedWoolLayer.onlyWool(bake(context, rig, form, main)) : null));
		});
		this.sleepActions = Set.copyOf(sleepActions);
		addLayer(new CarriedPreyLayer(this));
		addLayer(new DyedWoolLayer(this));
		dispatcher = context.getEntityRenderDispatcher();
		earLocks = rig.mask(Set.of(AnimatedModel.EAR_RIGHT, AnimatedModel.EAR_LEFT));
	}

	private static AnimatedModel bake(EntityRendererProvider.Context context, AnimRig rig, FormModel form, boolean main) {
		return new AnimatedModel(context.bakeLayer(form.layer()), rig, form.animations(), main);
	}

	private Look look(AnimatedRenderState state) {
		return looks.getOrDefault(state.form, looks.get(AnimatedMob.MAIN));
	}

	/** The model that draws only its form's wool, null for a form without. */
	@Nullable AnimatedModel wool(AnimatedRenderState state) {
		return look(state).wool();
	}

	/** With the wings, which reach far out of the body's box. */
	@Override
	protected AABB getBoundingBoxForCulling(T entity, float partialTicks) {
		AABB box = super.getBoundingBoxForCulling(entity, partialTicks);
		Airframe wings = entity.shape().wings();
		return wings == null ? box : box.inflate(wings.span() / 2);
	}

	@Override
	public AnimatedRenderState createRenderState() {
		return new AnimatedRenderState();
	}

	@Override
	public void extractRenderState(T entity, AnimatedRenderState state, float partialTicks) {
		super.extractRenderState(entity, state, partialTicks);
		state.turn = entity.bodyTurn().at(partialTicks);
		if (state.turn != null) {
			// Along a surface it looks ahead.
			state.yRot *= 1.0F - state.turn.share();
			state.xRot *= 1.0F - state.turn.share();
		}
		double now = (entity.level().getGameTime() + partialTicks) / AnimatedMob.TICKS_PER_SECOND;
		Entity target = entity.level().getEntity(entity.earTargetId());
		float targetYaw = Float.NaN;
		if (target != null) {
			Vec3 there = target.position().subtract(entity.position());
			if (state.turn == null) {
				targetYaw = Mth.wrapDegrees((float) (Mth.atan2(there.z, there.x) * Mth.RAD_TO_DEG) - 90.0F - state.bodyRot);
			} else {
				Vec3 seen = state.turn.inBody(there);
				targetYaw = (float) (Mth.atan2(seen.x, -seen.z) * Mth.RAD_TO_DEG);
			}
		}
		entity.updateEarLock(now, EAR_FADE, targetYaw);
		state.earLock = entity.earLockWeight();
		state.earYaw = entity.earYaw();
		entity.showFlight(partialTicks);
		entity.animPlayer().update(
				now,
				entity.isAlive(),
				entity.actionState(),
				entity.walkedDistance(partialTicks),
				entity.walkSpeed(partialTicks),
				state.earLock > 0 ? earLocks : 0L,
				state.frame);
		state.form = entity.form();
		state.blinking = eyesShut(sleepActions, entity.action(), entity.phase(), entity.getId(),
				entity.tickCount);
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
		model = look(state).model();
		super.submit(state, poseStack, collector, camera);
	}

	/** Turned to what carries it about the middle of its ground, before anything the game turns itself. */
	@Override
	protected void setupRotations(AnimatedRenderState state, PoseStack poseStack, float bodyRot, float entityScale) {
		if (state.turn != null) {
			Vec3 offset = state.turn.offset().scale(1.0 / entityScale);
			poseStack.translate(offset.x, offset.y, offset.z);
			poseStack.rotate(new Quaternionf(state.turn.rotation()).rotateY((bodyRot - 180.0F) * Mth.DEG_TO_RAD));
		}
		super.setupRotations(state, poseStack, bodyRot, entityScale);
	}

	@Override
	protected void scale(AnimatedRenderState state, PoseStack poseStack) {
		float scale = look(state).form().scale();
		poseStack.scale(scale, scale, scale);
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
		FormModel form = look(state).form();
		return state.blinking && form.blinkTexture() != null ? form.blinkTexture() : form.texture();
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
