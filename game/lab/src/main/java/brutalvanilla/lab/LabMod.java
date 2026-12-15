package brutalvanilla.lab;

import brutalvanilla.kit.BodyShape;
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
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * The lab: registers the species it runs ({@link Bison}, {@link DomesticSheep}) through the same registration, the
 * {@code /lab} command that drives them by hand, and runs the review in the lab's world ({@link LabWorld},
 * {@link Review}).
 */
public final class LabMod implements ModInitializer {
	public static final String MOD_ID = "brutalvanilla-lab";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);
	public static final EntityType<Bison> BISON = register("bison", Bison::new, Bison.SHAPE);
	public static final EntityType<DomesticSheep> DOMESTIC_SHEEP = register("domestic_sheep", DomesticSheep::new,
			DomesticSheep.SHAPE);
	public static final EntityType<PlainsZebra> PLAINS_ZEBRA = register("plains_zebra", PlainsZebra::new,
			PlainsZebra.SHAPE);
	public static final EntityType<RedDeer> RED_DEER = register("red_deer", RedDeer::new, RedDeer.SHAPE);

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}

	/** Registers a lab species' entity type from its shape, the same way for every species. */
	private static <T extends LabMob> EntityType<T> register(String path, EntityType.EntityFactory<T> factory,
			BodyShape shape) {
		ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, id(path));
		return Registry.register(BuiltInRegistries.ENTITY_TYPE, key,
				EntityType.Builder.of(factory, MobCategory.CREATURE).sized(shape.side(), shape.height())
						.clientTrackingRange(10).build(key));
	}

	/** Server: makes a fresh mob of a species the lab registered. */
	public static LabMob spawn(LabSpecies species, ServerLevel level) {
		EntityType<? extends LabMob> type = switch (species) {
			case BISON -> BISON;
			case DOMESTIC_SHEEP -> DOMESTIC_SHEEP;
			case PLAINS_ZEBRA -> PLAINS_ZEBRA;
			case RED_DEER -> RED_DEER;
		};
		LabMob mob = type.create(level, EntitySpawnReason.COMMAND);
		if (mob == null) {
			throw new IllegalStateException("cannot make a " + species.id());
		}
		return mob;
	}

	@Override
	public void onInitialize() {
		FabricDefaultAttributeRegistry.register(BISON, Bison.createAttributes());
		FabricDefaultAttributeRegistry.register(DOMESTIC_SHEEP, DomesticSheep.createAttributes());
		FabricDefaultAttributeRegistry.register(PLAINS_ZEBRA, PlainsZebra.createAttributes());
		FabricDefaultAttributeRegistry.register(RED_DEER, RedDeer.createAttributes());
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
