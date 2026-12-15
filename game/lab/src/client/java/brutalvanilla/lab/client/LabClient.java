package brutalvanilla.lab.client;

import brutalvanilla.kit.client.AnimatedMobRenderer;
import brutalvanilla.lab.LabMod;
import brutalvanilla.lab.client.gen.BisonAnimations;
import brutalvanilla.lab.client.gen.BisonModel;
import brutalvanilla.lab.client.gen.DomesticSheepAnimations;
import brutalvanilla.lab.client.gen.DomesticSheepModel;
import brutalvanilla.lab.client.gen.PlainsZebraAnimations;
import brutalvanilla.lab.client.gen.PlainsZebraModel;
import brutalvanilla.lab.client.gen.RedDeerAnimations;
import brutalvanilla.lab.client.gen.RedDeerModel;
import brutalvanilla.lab.gen.BisonPlay;
import brutalvanilla.lab.gen.DomesticSheepPlay;
import brutalvanilla.lab.gen.PlainsZebraPlay;
import brutalvanilla.lab.gen.RedDeerPlay;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.minecraft.client.model.geom.ModelLayerLocation;

/**
 * Renders the lab's species with the kit's renderer over their generated classes, their hit shapes outlined; takes
 * the client into the lab's world ({@link AutoWorld}) and shows the review there ({@link ReviewPanel}).
 */
public final class LabClient implements ClientModInitializer {
	private static final ModelLayerLocation BISON_LAYER = new ModelLayerLocation(LabMod.id("bison"), "main");
	private static final ModelLayerLocation DOMESTIC_SHEEP_LAYER = new ModelLayerLocation(LabMod.id("domestic_sheep"),
			"main");
	private static final ModelLayerLocation PLAINS_ZEBRA_LAYER = new ModelLayerLocation(LabMod.id("plains_zebra"),
			"main");
	private static final ModelLayerLocation RED_DEER_LAYER = new ModelLayerLocation(LabMod.id("red_deer"), "main");
	private static final float BISON_SHADOW = 1.0F;
	private static final float DOMESTIC_SHEEP_SHADOW = 0.7F;
	private static final float PLAINS_ZEBRA_SHADOW = 0.9F;
	private static final float RED_DEER_SHADOW = 0.8F;

	@Override
	public void onInitializeClient() {
		ModelLayerRegistry.registerModelLayer(BISON_LAYER, BisonModel::createBodyLayer);
		EntityRendererRegistry.register(LabMod.BISON, context -> new AnimatedMobRenderer<>(context, BISON_LAYER,
				BisonPlay.RIG, BisonAnimations.BY_NAME, LabMod.id("textures/entity/bison.png"),
				LabMod.id("textures/entity/bison_blink.png"), BISON_SHADOW));
		ModelLayerRegistry.registerModelLayer(DOMESTIC_SHEEP_LAYER, DomesticSheepModel::createBodyLayer);
		EntityRendererRegistry.register(LabMod.DOMESTIC_SHEEP, context -> new AnimatedMobRenderer<>(context,
				DOMESTIC_SHEEP_LAYER, DomesticSheepPlay.RIG, DomesticSheepAnimations.BY_NAME,
				LabMod.id("textures/entity/domestic_sheep.png"),
				LabMod.id("textures/entity/domestic_sheep_blink.png"), DOMESTIC_SHEEP_SHADOW));
		ModelLayerRegistry.registerModelLayer(PLAINS_ZEBRA_LAYER, PlainsZebraModel::createBodyLayer);
		EntityRendererRegistry.register(LabMod.PLAINS_ZEBRA, context -> new AnimatedMobRenderer<>(context,
				PLAINS_ZEBRA_LAYER, PlainsZebraPlay.RIG, PlainsZebraAnimations.BY_NAME,
				LabMod.id("textures/entity/plains_zebra.png"),
				LabMod.id("textures/entity/plains_zebra_blink.png"), PLAINS_ZEBRA_SHADOW));
		ModelLayerRegistry.registerModelLayer(RED_DEER_LAYER, RedDeerModel::createBodyLayer);
		EntityRendererRegistry.register(LabMod.RED_DEER, context -> new AnimatedMobRenderer<>(context,
				RED_DEER_LAYER, RedDeerPlay.RIG, RedDeerAnimations.BY_NAME,
				LabMod.id("textures/entity/red_deer.png"),
				LabMod.id("textures/entity/red_deer_blink.png"), RED_DEER_SHADOW));
		AnimatedMobRenderer.showHitShapes(true);
		AutoWorld.register();
		ReviewPanel.register();
	}
}
