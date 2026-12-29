package brutalvanilla.lab.client;

import brutalvanilla.kit.client.AnimatedMobRenderer;
import brutalvanilla.lab.LabMod;
import brutalvanilla.lab.client.gen.FormModels;
import brutalvanilla.lab.gen.BisonPlan;
import brutalvanilla.lab.gen.BisonPlay;
import java.util.Set;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;

/**
 * Renders the bison with the kit's renderer over its generated classes, its hit shapes outlined; takes the client into
 * the lab's world ({@link AutoWorld}) and shows the review there ({@link ReviewPanel}).
 */
public final class LabClient implements ClientModInitializer {
	private static final float BISON_SHADOW = 1.0F;

	@Override
	public void onInitializeClient() {
		FormModels.BY_MOB.values().forEach(forms -> forms.values()
				.forEach(form -> ModelLayerRegistry.registerModelLayer(form.layer(), form.geometry()::get)));
		EntityRendererRegistry.register(LabMod.BISON, context -> new AnimatedMobRenderer<>(context, BisonPlay.RIG,
				FormModels.BY_MOB.get("bison"), Set.of(BisonPlan.PLAN.rest().action().clip()), BISON_SHADOW));
		SpeciesRenderers.register();
		AnimatedMobRenderer.showHitShapes(true);
		AutoWorld.register();
		ReviewPanel.register();
	}
}
