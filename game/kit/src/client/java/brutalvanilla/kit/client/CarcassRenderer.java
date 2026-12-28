package brutalvanilla.kit.client;

import brutalvanilla.kit.Carcass;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import org.jspecify.annotations.Nullable;

/**
 * Draws a {@link Carcass} by its prey's own renderer: it falls onto its side about the middle of its trunk, which then
 * lies on the ground, and shrinks as it is eaten. One in a hunter's jaws is drawn by that one ({@link CarriedPreyLayer}).
 */
final class CarcassRenderer extends EntityRenderer<Carcass, CarcassRenderer.State> {
	static final class State extends EntityRenderState {
		@Nullable LivingEntityRenderState prey;
		float yaw;
		float size;
		float fallen;
		DeadPrey.Trunk trunk;
	}

	CarcassRenderer(EntityRendererProvider.Context context) {
		super(context);
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(Carcass carcass, State state, float partialTicks) {
		super.extractRenderState(carcass, state, partialTicks);
		state.prey = null;
		if (carcass.standIn == null || carcass.holder() != null) {
			return;
		}
		state.trunk = DeadPrey.trunk(carcass);
		state.prey = DeadPrey.state(carcass.standIn, partialTicks);
		state.prey.bodyRot = 180;
		state.prey.lightCoords = state.lightCoords;
		state.prey.outlineColor = state.outlineColor;
		state.yaw = carcass.getYRot(partialTicks);
		state.size = carcass.shownSize(partialTicks);
		state.fallen = carcass.fallen(partialTicks);
	}

	@Override
	public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
		if (state.prey != null && state.size > 0) {
			poseStack.pushPose();
			poseStack.scale(state.size, state.size, state.size);
			poseStack.rotateDegrees(Axis.YP, 180 - state.yaw);
			poseStack.translate(0, Mth.lerp(state.fallen, state.trunk.middle(), state.trunk.half()), 0);
			poseStack.rotateDegrees(Axis.ZP, 90 * state.fallen);
			poseStack.translate(0, -state.trunk.middle(), 0);
			DeadPrey.submit(state.prey, poseStack, collector, camera);
			poseStack.popPose();
		}
		super.submit(state, poseStack, collector, camera);
	}

	/** Its box is that of its trunk: legs and neck reach further, as far as the prey was high. */
	@Override
	protected AABB getBoundingBoxForCulling(Carcass carcass, float partialTicks) {
		AABB box = super.getBoundingBoxForCulling(carcass, partialTicks);
		return carcass.standIn == null ? box : box.inflate(carcass.standIn.getBbHeight());
	}
}
