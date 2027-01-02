package brutalvanilla.lab.test;

import brutalvanilla.anim.AnimRig;
import brutalvanilla.kit.AnimatedMob;
import brutalvanilla.kit.BodyShape;
import brutalvanilla.kit.client.AnimatedMobRenderer;
import brutalvanilla.kit.client.FormModel;
import brutalvanilla.lab.Bison;
import brutalvanilla.lab.LabMod;
import brutalvanilla.lab.client.gen.BisonAnimations;
import brutalvanilla.lab.client.gen.BisonModel;
import brutalvanilla.lab.gen.BisonPlay;
import brutalvanilla.lab.test.gen.CommonPipistrelleAnimations;
import brutalvanilla.lab.test.gen.CommonPipistrelleModel;
import brutalvanilla.lab.test.gen.OrcaAnimations;
import brutalvanilla.lab.test.gen.OrcaModel;
import brutalvanilla.lab.test.gen.play.CommonPipistrellePlay;
import brutalvanilla.lab.test.gen.play.OrcaPlay;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.client.animation.AnimationDefinition;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

/**
 * Mobs for {@link LabEyesClientGameTest} without any behaviour, apart from the lab's: the pipistrelle, which
 * sleeps in its {@code roost}, and the orca, whose plan has no sleep, each with its own generated model and textures
 * (the build's {@code generateFixtures}); and a bison without a blink texture.
 */
public final class EyesFixtures implements ClientModInitializer {
	private static final String NAMESPACE = "brutalvanilla-lab-test";
	static EntityType<Fixture> pipistrelle;
	static EntityType<Fixture> orca;
	static EntityType<Fixture> unpaired;

	/** An animated mob that does only what the test asks. */
	static final class Fixture extends AnimatedMob {
		private Fixture(EntityType<Fixture> type, Level level, AnimRig rig, BodyShape shape) {
			super(type, level, rig, shape);
		}
	}

	@Override
	public void onInitializeClient() {
		pipistrelle = register("common_pipistrelle", CommonPipistrellePlay.RIG,
				BodyShape.of(CommonPipistrellePlay.SIZE, CommonPipistrellePlay.HIT, CommonPipistrellePlay.CLIPS),
				CommonPipistrelleModel::createBodyLayer, CommonPipistrelleModel.DRAW_ORDER, CommonPipistrelleAnimations.BY_NAME,
				id("textures/entity/common_pipistrelle.png"), id("textures/entity/common_pipistrelle_blink.png"),
				Set.of("roost"));
		orca = register("orca", OrcaPlay.RIG, BodyShape.of(OrcaPlay.SIZE, OrcaPlay.HIT, OrcaPlay.CLIPS),
				OrcaModel::createBodyLayer, OrcaModel.DRAW_ORDER, OrcaAnimations.BY_NAME,
				id("textures/entity/orca.png"), id("textures/entity/orca_blink.png"), Set.of());
		unpaired = register("unpaired", BisonPlay.RIG, Bison.SHAPE, BisonModel::createBodyLayer, BisonModel.DRAW_ORDER,
				BisonAnimations.BY_NAME, LabMod.id("textures/entity/bison.png"), null, Set.of("sleep"));
	}

	private static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(NAMESPACE, path);
	}

	private static EntityType<Fixture> register(String name, AnimRig rig, BodyShape shape,
			Supplier<LayerDefinition> model, Map<String, int[]> drawOrder, Map<String, AnimationDefinition> keyframes,
			Identifier texture, @Nullable Identifier blink, Set<String> sleepActions) {
		ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, id(name));
		EntityType<Fixture> type = Registry.register(BuiltInRegistries.ENTITY_TYPE, key,
				EntityType.Builder.<Fixture>of((t, level) -> new Fixture(t, level, rig, shape), MobCategory.CREATURE)
						.sized(shape.side(), shape.height()).clientTrackingRange(10).build(key));
		FabricDefaultAttributeRegistry.register(type, Bison.createAttributes());
		ModelLayerLocation layer = new ModelLayerLocation(id(name), "main");
		ModelLayerRegistry.registerModelLayer(layer, model::get);
		EntityRendererRegistry.register(type, context -> new AnimatedMobRenderer<>(context, rig,
				Map.of(AnimatedMob.MAIN, new FormModel(layer, model, drawOrder, keyframes, texture, blink, 1, 0)), sleepActions,
				shape.side() / 2));
		return type;
	}
}
