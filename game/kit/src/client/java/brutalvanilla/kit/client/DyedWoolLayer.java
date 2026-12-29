package brutalvanilla.kit.client;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.function.Function;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import org.jspecify.annotations.Nullable;

/**
 * Dyed wool: the parts named {@code wool_*} and all in them, drawn again over the painted ones in the dye's tint. It
 * takes models of its own ({@link #hasWool}), posed by the same state, as the game draws a submitted model later.
 */
final class DyedWoolLayer extends RenderLayer<AnimatedRenderState, AnimatedModel> {
	private final AnimatedMobRenderer<?> renderer;

	DyedWoolLayer(AnimatedMobRenderer<?> renderer) {
		super(renderer);
		this.renderer = renderer;
	}

	/** Whether a model has any wool to dye. */
	static boolean hasWool(AnimatedModel model) {
		boolean[] found = new boolean[1];
		model.root().visit(new PoseStack(), (pose, path, index, cube) -> found[0] |= path.contains("/wool_"));
		return found[0];
	}

	/** Leaves only the wool of a model to be drawn. */
	static AnimatedModel onlyWool(AnimatedModel wool) {
		Function<String, @Nullable ModelPart> parts = wool.root().createPartLookup();
		wool.root().visit(new PoseStack(), (pose, path, index, cube) -> {
			ModelPart part = parts.apply(path.substring(path.lastIndexOf('/') + 1));
			if (part != null && !path.contains("/wool_")) {
				part.skipDraw = true;
			}
		});
		return wool;
	}

	@Override
	public void submit(PoseStack poseStack, SubmitNodeCollector collector, int light, AnimatedRenderState state,
			float yRot, float xRot) {
		AnimatedModel wool = renderer.wool(state);
		if (state.woolColor != 0 && wool != null) {
			coloredCutoutModelCopyLayerRender(wool, renderer.getTextureLocation(state), poseStack, collector, light,
					state, state.woolColor, 1);
		}
	}
}
