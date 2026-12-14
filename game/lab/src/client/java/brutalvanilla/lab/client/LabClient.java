package brutalvanilla.lab.client;

import brutalvanilla.kit.client.AnimatedMobRenderer;
import brutalvanilla.lab.LabMod;
import brutalvanilla.lab.client.gen.BisonAnimations;
import brutalvanilla.lab.client.gen.BisonModel;
import brutalvanilla.lab.gen.BisonPlay;
import com.mojang.brigadier.arguments.BoolArgumentType;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.network.chat.Component;

/**
 * Renders the bison with the kit's renderer over its generated classes, with its hit shapes outlined; the client
 * command {@code /labhitboxes [true|false]} switches the outlines (no argument toggles them).
 */
public final class LabClient implements ClientModInitializer {
	private static final ModelLayerLocation BISON_LAYER = new ModelLayerLocation(LabMod.id("bison"), "main");
	private static final float BISON_SHADOW = 1.0F;

	@Override
	public void onInitializeClient() {
		ModelLayerRegistry.registerModelLayer(BISON_LAYER, BisonModel::createBodyLayer);
		EntityRendererRegistry.register(LabMod.BISON, context -> new AnimatedMobRenderer<>(context, BISON_LAYER,
				BisonPlay.RIG, BisonAnimations.BY_NAME, LabMod.id("textures/entity/bison.png"),
				LabMod.id("textures/entity/bison_blink.png"), BISON_SHADOW));
		AnimatedMobRenderer.showHitShapes(true);
		ClientCommandRegistrationCallback.EVENT.register((dispatcher, registries) -> dispatcher.register(
				ClientCommands.literal("labhitboxes")
						.executes(context -> showHitShapes(context.getSource(), !AnimatedMobRenderer.hitShapesShown()))
						.then(ClientCommands.argument("shown", BoolArgumentType.bool())
								.executes(context -> showHitShapes(context.getSource(),
										BoolArgumentType.getBool(context, "shown"))))));
	}

	private static int showHitShapes(FabricClientCommandSource source, boolean shown) {
		AnimatedMobRenderer.showHitShapes(shown);
		source.sendFeedback(Component.literal("Hit shapes " + (shown ? "shown" : "hidden")));
		return 1;
	}
}
