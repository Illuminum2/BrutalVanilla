package brutalvanilla.lab;

import brutalvanilla.anim.AnimRig;
import brutalvanilla.kit.BodyShape;
import brutalvanilla.kit.GroundPlan;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.Level;

/** A lab animal that starts its routine on the first server tick, unless a scene or command takes control first. */
public final class Grazer extends LabAnimal {
	private boolean started;

	private Grazer(EntityType<Grazer> type, Level level, AnimRig rig, BodyShape shape, GroundPlan plan) {
		super(type, level, rig, shape, plan);
	}

	static EntityType<Grazer> register(String id, AnimRig rig, BodyShape shape, GroundPlan plan) {
		ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, LabMod.id(id));
		var type = Registry.register(BuiltInRegistries.ENTITY_TYPE, key, EntityType.Builder.<Grazer>of(
				(t, level) -> new Grazer(t, level, rig, shape, plan), MobCategory.CREATURE)
				.sized(shape.side(), shape.height()).clientTrackingRange(10).build(key));
		FabricDefaultAttributeRegistry.register(type, Bison.createAttributes());
		return type;
	}

	@Override
	public void automatic(String setting) {
		started = true;
		super.automatic(setting);
	}

	@Override
	public void manual() {
		started = true;
		super.manual();
	}

	@Override
	public void tick() {
		if (!started && !level().isClientSide()) {
			automatic("live");
		}
		super.tick();
	}
}
