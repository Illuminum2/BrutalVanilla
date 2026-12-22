package brutalvanilla.kit.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import org.jspecify.annotations.Nullable;

/**
 * The prey a hunter carries, drawn by the prey's own renderer: on its side across the front of the hunter's
 * {@value AnimatedModel#HEAD} part, shrunk if it is longer than the hunter is tall. A model without that part shows none.
 */
final class CarriedPreyLayer extends RenderLayer<AnimatedRenderState, AnimatedModel> {
	CarriedPreyLayer(RenderLayerParent<AnimatedRenderState, AnimatedModel> parent) {
		super(parent);
	}

	/** The head's pose and the lower front of its foremost box, in model units. */
	private static final class Mouth {
		PoseStack.@Nullable Pose pose;
		float x;
		float y;
		float z = Float.MAX_VALUE;
	}

	@Override
	public void submit(PoseStack poseStack, SubmitNodeCollector collector, int light, AnimatedRenderState state,
			float yRot, float xRot) {
		EntityRenderState prey = state.prey;
		CameraRenderState camera = state.camera;
		if (prey == null || camera == null || state.isInvisible || state.deathTime > 0) {
			return;
		}
		Mouth mouth = mouth(getParentModel().root(), poseStack);
		if (mouth.pose == null) {
			return;
		}
		prey.lightCoords = state.lightCoords;
		prey.outlineColor = state.outlineColor;
		prey.shadowPieces.clear();
		if (prey instanceof LivingEntityRenderState living) {
			living.bodyRot = 90;
			living.yRot = 0;
			living.xRot = 0;
			// A fish out of water would flop.
			living.isInWater = true;
		}
		float longest = Math.max(prey.boundingBoxWidth, prey.boundingBoxHeight);
		float fit = Math.min(1, state.boundingBoxHeight / longest) / state.scale;
		poseStack.pushPose();
		poseStack.last().set(mouth.pose);
		poseStack.translate(mouth.x / 16, mouth.y / 16, mouth.z / 16);
		poseStack.scale(fit, fit, fit);
		// Out of the model's upside-down space, then tipped onto its side.
		poseStack.rotateDegrees(Axis.ZP, 180);
		poseStack.rotateDegrees(Axis.XP, -90);
		poseStack.translate(0, -prey.boundingBoxHeight / 2, 0);
		submitPrey(prey, poseStack, collector, camera);
		poseStack.popPose();
	}

	private static Mouth mouth(ModelPart root, PoseStack poseStack) {
		Mouth mouth = new Mouth();
		root.visit(poseStack, (pose, path, index, cube) -> {
			if (path.endsWith("/" + AnimatedModel.HEAD) && cube.minZ < mouth.z) {
				mouth.pose = pose.copy();
				mouth.x = (cube.minX + cube.maxX) / 2;
				mouth.y = cube.maxY;
				mouth.z = cube.minZ;
			}
		});
		return mouth;
	}

	private static <S extends EntityRenderState> void submitPrey(S prey, PoseStack poseStack,
			SubmitNodeCollector collector, CameraRenderState camera) {
		EntityRenderDispatcher dispatcher = Minecraft.getInstance().getEntityRenderDispatcher();
		EntityRenderer<?, ? super S> renderer = dispatcher.getRenderer(prey);
		renderer.submit(prey, poseStack, collector, camera);
	}
}
