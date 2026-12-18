package brutalvanilla.lab.client;

import brutalvanilla.kit.client.AnimatedMobRenderer;
import brutalvanilla.lab.LabMod;
import brutalvanilla.lab.client.gen.BisonAnimations;
import brutalvanilla.lab.client.gen.BisonModel;
import brutalvanilla.lab.gen.BisonPlan;
import brutalvanilla.lab.gen.BisonPlay;
import java.util.Set;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.minecraft.client.model.geom.ModelLayerLocation;

/**
 * Renders the bison with the kit's renderer over its generated classes, its hit shapes outlined; takes the client into
 * the lab's world ({@link AutoWorld}) and shows the review there ({@link ReviewPanel}).
 */
public final class LabClient implements ClientModInitializer {
	private static final ModelLayerLocation BISON_LAYER = new ModelLayerLocation(LabMod.id("bison"), "main");
	private static final float BISON_SHADOW = 1.0F;

	@Override
	public void onInitializeClient() {
		ModelLayerRegistry.registerModelLayer(BISON_LAYER, BisonModel::createBodyLayer);
		EntityRendererRegistry.register(LabMod.BISON, context -> new AnimatedMobRenderer<>(context, BISON_LAYER,
				BisonPlay.RIG, BisonAnimations.BY_NAME, LabMod.id("textures/entity/bison.png"),
				LabMod.id("textures/entity/bison_blink.png"), Set.of(BisonPlan.PLAN.rest().action().clip()),
				BISON_SHADOW));
		SpeciesRenderers.register();
		AnimatedMobRenderer.showHitShapes(true);
		AutoWorld.register();
		ReviewPanel.register();
	}
}
