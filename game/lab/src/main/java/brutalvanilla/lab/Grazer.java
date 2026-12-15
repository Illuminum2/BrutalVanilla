package brutalvanilla.lab;

import brutalvanilla.anim.AnimRig;
import brutalvanilla.anim.Clip;
import brutalvanilla.kit.AnimatedMob;
import brutalvanilla.kit.BodyShape;
import brutalvanilla.kit.GroundPlan;
import brutalvanilla.kit.GroundRoutine;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

/** A lab animal that starts its routine at its spawn position on the first server tick. */
public final class Grazer extends AnimatedMob {
	private final GroundPlan plan;
	private @Nullable GroundRoutine routine;

	private Grazer(EntityType<Grazer> type, Level level, AnimRig rig, BodyShape shape, GroundPlan plan) {
		super(type, level, rig, shape);
		this.plan = plan;
		listen(new ActionListener() {
			@Override
			public void mark(Clip action, String mark) {
				if (routine != null) {
					routine.mark(mark);
				}
			}
		});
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
	public void hear(String signal, Entity from) {
		if (routine != null) {
			routine.hear(signal, from);
		}
	}

	@Override
	public void tick() {
		super.tick();
		if (!level().isClientSide()) {
			if (routine == null) {
				routine = new GroundRoutine(plan, this, getUUID().getLeastSignificantBits());
			}
			routine.tick(level().isDarkOutside());
		}
	}
}
