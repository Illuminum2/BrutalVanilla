package brutalvanilla.lab;

import brutalvanilla.anim.AnimRig;
import brutalvanilla.lab.gen.Rigs;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import org.jspecify.annotations.Nullable;

/** The mobs a scene can name: every one whose plan compiles, by id. */
final class LabMobs {
	static final String DEFAULT = "bison";

	private LabMobs() {
	}

	/** The mob's rig; throws {@link IllegalArgumentException} for a mob the lab does not have. */
	static AnimRig rig(String mob) {
		AnimRig rig = Rigs.BY_MOB.get(mob);
		if (rig == null) {
			throw new IllegalArgumentException("no lab mob " + mob + "; mobs are " + Rigs.BY_MOB.keySet().stream()
					.sorted().toList());
		}
		return rig;
	}

	/** The actions of all the lab's mobs. */
	static List<String> actions() {
		return Rigs.BY_MOB.values().stream().flatMap(rig -> Step.actions(rig).stream()).distinct().sorted().toList();
	}

	static @Nullable LabAnimal create(String mob, ServerLevel level) {
		return (LabAnimal) BuiltInRegistries.ENTITY_TYPE.getValue(LabMod.id(mob))
				.create(level, EntitySpawnReason.COMMAND);
	}
}
