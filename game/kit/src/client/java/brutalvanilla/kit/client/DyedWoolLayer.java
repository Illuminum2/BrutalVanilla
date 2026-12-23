package brutalvanilla.kit.client;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.function.Function;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import org.jspecify.annotations.Nullable;

/**
 * Dyed wool: the parts named {@code wool_*} and all in them, drawn again over the painted ones in the dye's tint. It
 * takes a model of its own, posed by the same state, as the game draws a submitted model later.
 */
final class DyedWoolLayer extends RenderLayer<AnimatedRenderState, AnimatedModel> {
	private final AnimatedModel wool;
	private final AnimatedMobRenderer<?> renderer;

	DyedWoolLayer(AnimatedMobRenderer<?> renderer, AnimatedModel wool) {
		super(renderer);
		this.renderer = renderer;
		this.wool = wool;
		Function<String, @Nullable ModelPart> parts = wool.root().createPartLookup();
		wool.root().visit(new PoseStack(), (pose, path, index, cube) -> {
			ModelPart part = parts.apply(path.substring(path.lastIndexOf('/') + 1));
			if (part != null && !path.contains("/wool_")) {
				part.skipDraw = true;
			}
		});
	}

	@Override
	public void submit(PoseStack poseStack, SubmitNodeCollector collector, int light, AnimatedRenderState state,
			float yRot, float xRot) {
		if (state.woolColor != 0) {
			coloredCutoutModelCopyLayerRender(wool, renderer.getTextureLocation(state), poseStack, collector, light,
					state, state.woolColor, 1);
		}
	}
}
