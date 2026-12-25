package brutalvanilla.kit.client;

import brutalvanilla.anim.AnimFrame;
import brutalvanilla.anim.AnimRig;
import brutalvanilla.kit.BodyTurn;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import net.minecraft.client.animation.AnimationDefinition;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.util.Mth;
import org.joml.Matrix3f;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

/**
 * An animated mob's model over its generated geometry, keyframes and play data. Two game-driven adders, each scaled
 * by the eased share of its part no gait or action claims ({@link AnimFrame#driven}, which also fades them out at
 * death): head look on the part named {@value #HEAD}, and the ear lock on {@value #EAR_RIGHT} and {@value #EAR_LEFT}
 * (both ears turned towards the target, less the head's turn, and pricked up). A model without such parts goes
 * without that adder. Then the animation player's frame, each entry adding its weighted offsets to one part, and over
 * the edge of what it climbs the reach of its legs on top ({@link BodyTurn.Turn}).
 *
 * <p>Drawn with back faces culled: a flat box (one size 0) has its two faces in one plane, each with its own picture,
 * and without culling the game draws both and they flicker.
 */
public class AnimatedModel extends EntityModel<AnimatedRenderState> {
	public static final String HEAD = "head";
	public static final String EAR_RIGHT = "ear_right";
	public static final String EAR_LEFT = "ear_left";
	private static final List<String> FRONT_LEGS = List.of("front_leg_right", "front_leg_left");
	private static final List<String> HIND_LEGS = List.of("hind_leg_right", "hind_leg_left");
	private static final float MAX_HEAD_YAW = 30.0F;
	private static final float MAX_HEAD_PITCH = 20.0F;
	private static final float MAX_EAR_YAW = 60.0F;
	/** Radians the ears prick up (forward) while locked. */
	private static final float EAR_PRICK = -0.25F;
	private final @Nullable ModelPart head;
	private final @Nullable ModelPart earRight;
	private final @Nullable ModelPart earLeft;
	private final List<ModelPart> frontLegs;
	private final List<ModelPart> hindLegs;
	private final int headIndex;
	private final int earRightIndex;
	private final int earLeftIndex;
	private final BakedRig baked;

	/**
	 * @param root the generated layer's root part
	 * @param rig the play data's rig
	 * @param keyframes the generated keyframes of each clip, by name
	 * @param main whether it is the main model, or another form's ({@link BakedRig})
	 */
	public AnimatedModel(ModelPart root, AnimRig rig, Map<String, AnimationDefinition> keyframes, boolean main) {
		super(root, RenderTypes::entityCutoutCull);
		Function<String, @Nullable ModelPart> parts = root.createPartLookup();
		head = parts.apply(HEAD);
		earRight = parts.apply(EAR_RIGHT);
		earLeft = parts.apply(EAR_LEFT);
		frontLegs = FRONT_LEGS.stream().map(parts).filter(Objects::nonNull).toList();
		hindLegs = HIND_LEGS.stream().map(parts).filter(Objects::nonNull).toList();
		headIndex = rig.part(HEAD);
		earRightIndex = rig.part(EAR_RIGHT);
		earLeftIndex = rig.part(EAR_LEFT);
		baked = new BakedRig(root, rig, keyframes, main);
	}

	/** A part no clip animates (index -1) is fully driven. */
	private static float driven(AnimFrame frame, int part) {
		return part < 0 ? 1.0F : frame.driven(part);
	}

	@Override
	public void setupAnim(AnimatedRenderState state) {
		super.setupAnim(state);
		ModelPart look = head;
		float headYaw = 0.0F;
		if (look != null) {
			float weight = driven(state.frame, headIndex) * Mth.DEG_TO_RAD;
			// On top of the tilt its model gives the head.
			headYaw = Mth.clamp(state.yRot, -MAX_HEAD_YAW, MAX_HEAD_YAW) * weight;
			look.yRot += headYaw;
			look.xRot += (Mth.clamp(state.xRot, -MAX_HEAD_PITCH, MAX_HEAD_PITCH) - state.headRaise) * weight;
		}
		if (state.earLock > 0) {
			float yaw = Mth.clamp(state.earYaw - headYaw * Mth.RAD_TO_DEG, -MAX_EAR_YAW, MAX_EAR_YAW) * Mth.DEG_TO_RAD;
			lockEar(earRight, yaw, state.earLock * driven(state.frame, earRightIndex));
			lockEar(earLeft, yaw, state.earLock * driven(state.frame, earLeftIndex));
		}
		baked.apply(state.frame);
		if (state.turn != null) {
			frontLegs.forEach(leg -> swing(leg, -state.turn.front()));
			hindLegs.forEach(leg -> swing(leg, state.turn.hind()));
		}
	}

	/** Turns a leg as its clip has it about the crossways axis of the body, back if positive. */
	private static void swing(ModelPart leg, float angle) {
		if (angle != 0) {
			Vector3f turned = new Matrix3f().rotationX(angle).rotateZYX(leg.zRot, leg.yRot, leg.xRot).getEulerAnglesZYX(new Vector3f());
			leg.setRotation(turned.x, turned.y, turned.z);
		}
	}

	private static void lockEar(@Nullable ModelPart ear, float yaw, float weight) {
		if (ear != null) {
			ear.yRot += yaw * weight;
			ear.xRot += EAR_PRICK * weight;
		}
	}
}
