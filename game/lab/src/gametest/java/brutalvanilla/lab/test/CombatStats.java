package brutalvanilla.lab.test;

import brutalvanilla.lab.Grazer;
import brutalvanilla.lab.Species;
import java.util.Map;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;

/** PROVISIONAL test stand-ins, not balance: the lab gives every species the bison's 40 health and 6 attack. */
final class CombatStats {
	record Stats(double health, double damage) {}

	// Vanilla-scale: a wolf hits for 4 to 6, a big cat for 8 to 12, the crocodile as the biggest of them;
	// sheep-sized prey has 8 to 12 health, a deer 14 to 20, a zebra about 25.
	static final Map<EntityType<Grazer>, Stats> OF = Map.of(
			Species.LION, new Stats(32, 10),
			Species.EURASIAN_LYNX, new Stats(18, 6),
			Species.GREY_WOLF, new Stats(20, 5),
			Species.CROCODILE, new Stats(40, 12),
			Species.PLAINS_ZEBRA, new Stats(25, 4),
			Species.RED_DEER, new Stats(18, 4),
			Species.DOMESTIC_SHEEP, new Stats(10, 2),
			Species.ALPINE_CHAMOIS, new Stats(12, 3),
			Species.SAIGA_ANTELOPE, new Stats(10, 2),
			Species.EUROPEAN_RABBIT, new Stats(4, 1));

	@SuppressWarnings("unchecked")
	static void apply(Grazer mob) {
		Stats stats = OF.get((EntityType<Grazer>) mob.getType());
		mob.getAttribute(Attributes.MAX_HEALTH).setBaseValue(stats.health());
		mob.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(stats.damage());
		mob.setHealth(mob.getMaxHealth());
	}
}
