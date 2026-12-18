package brutalvanilla.lab;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * The lab: registers the bison and the {@code /lab} command that drives it by hand, and runs the review in the lab's
 * world ({@link LabWorld}, {@link Review}).
 */
public final class LabMod implements ModInitializer {
	public static final String MOD_ID = "brutalvanilla-lab";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);
	private static final ResourceKey<EntityType<?>> BISON_KEY = ResourceKey.create(Registries.ENTITY_TYPE, id("bison"));
	public static final EntityType<Bison> BISON = Registry.register(BuiltInRegistries.ENTITY_TYPE, BISON_KEY,
			EntityType.Builder.of(Bison::new, MobCategory.CREATURE).sized(Bison.SHAPE.side(), Bison.SHAPE.height()).clientTrackingRange(10)
					.build(BISON_KEY));

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}

	@Override
	public void onInitialize() {
		Species.register();
		FabricDefaultAttributeRegistry.register(BISON, Bison.createAttributes());
		CommandRegistrationCallback.EVENT.register((dispatcher, registries, environment) ->
				LabCommand.register(dispatcher));
		ServerLifecycleEvents.SERVER_STARTED.register(server -> {
			if (LabWorld.isLab(server)) {
				LabWorld.prepare(server);
				Review.start(server);
			}
		});
		ServerLifecycleEvents.SERVER_STOPPING.register(server -> Review.stop());
		ServerTickEvents.END_SERVER_TICK.register(server -> Review.tickRunning());
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
			if (Review.running() != null) {
				Review.running().join(handler.getPlayer());
			}
		});
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
			if (Review.running() != null) {
				Review.running().leave(handler.getPlayer());
			}
		});
	}
}
