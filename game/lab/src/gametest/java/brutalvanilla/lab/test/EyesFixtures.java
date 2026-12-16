package brutalvanilla.lab.test;

import brutalvanilla.kit.client.AnimatedMobRenderer;
import brutalvanilla.lab.Bison;
import brutalvanilla.lab.LabMod;
import brutalvanilla.lab.client.gen.BisonAnimations;
import brutalvanilla.lab.gen.BisonPlay;
import java.util.Set;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import org.jspecify.annotations.Nullable;

/**
 * Stand-ins for species the lab does not register, as bisons with their own renderer settings ({@link
 * LabEyesClientGameTest}): one that sleeps in an action not named {@code sleep}, as the pipistrelle does in its
 * {@code roost}, and one without a blink texture.
 */
public final class EyesFixtures implements ClientModInitializer {
	/** The action the roosting stand-in sleeps in. */
	static final String ROOST = "wallow";
	static EntityType<Bison> roosting;
	static EntityType<Bison> unpaired;

	@Override
	public void onInitializeClient() {
		Identifier blink = LabMod.id("textures/entity/bison_blink.png");
		roosting = register("roosting", blink, ROOST);
		unpaired = register("unpaired", null, "sleep");
	}

	private static EntityType<Bison> register(String name, @Nullable Identifier blink, String sleepAction) {
		ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE,
				Identifier.fromNamespaceAndPath("brutalvanilla-lab-test", name));
		EntityType<Bison> type = Registry.register(BuiltInRegistries.ENTITY_TYPE, key,
				EntityType.Builder.<Bison>of(Bison::new, MobCategory.CREATURE)
						.sized(Bison.SHAPE.side(), Bison.SHAPE.height()).clientTrackingRange(10).build(key));
		FabricDefaultAttributeRegistry.register(type, Bison.createAttributes());
		EntityRendererRegistry.register(type, context -> new AnimatedMobRenderer<>(context,
				new ModelLayerLocation(LabMod.id("bison"), "main"), BisonPlay.RIG, BisonAnimations.BY_NAME,
				LabMod.id("textures/entity/bison.png"), blink, Set.of(sleepAction), 1.0F));
		return type;
	}
}
