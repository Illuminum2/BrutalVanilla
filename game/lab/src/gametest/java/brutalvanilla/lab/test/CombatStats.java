package brutalvanilla.lab.test;

import static java.util.Map.entry;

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
	static final Map<EntityType<Grazer>, Stats> OF = Map.ofEntries(
			entry(Species.LION, new Stats(32, 10)),
			entry(Species.EURASIAN_LYNX, new Stats(18, 6)),
			entry(Species.GREY_WOLF, new Stats(20, 5)),
			entry(Species.CROCODILE, new Stats(40, 12)),
			entry(Species.TIGER, new Stats(40, 12)),
			entry(Species.SABRE_TOOTHED_TIGER, new Stats(40, 12)),
			entry(Species.SPOTTED_HYENA, new Stats(24, 6)),
			entry(Species.POLAR_BEAR, new Stats(45, 12)),
			entry(Species.SAND_CAT, new Stats(8, 3)),
			entry(Species.GOLDEN_EAGLE, new Stats(10, 6)),
			entry(Species.PLAINS_ZEBRA, new Stats(25, 4)),
			entry(Species.RED_DEER, new Stats(18, 4)),
			entry(Species.ALPINE_IBEX, new Stats(18, 4)),
			entry(Species.MUSK_OX, new Stats(35, 6)),
			entry(Species.GREY_SEAL, new Stats(30, 6)),
			entry(Species.DOMESTIC_SHEEP, new Stats(10, 2)),
			entry(Species.ALPINE_CHAMOIS, new Stats(12, 3)),
			entry(Species.SAIGA_ANTELOPE, new Stats(10, 2)),
			entry(Species.EUROPEAN_RABBIT, new Stats(4, 1)),
			entry(Species.COMMON_FROG, new Stats(2, 1)));

	@SuppressWarnings("unchecked")
	static void apply(Grazer mob) {
		Stats stats = OF.get((EntityType<Grazer>) mob.getType());
		mob.getAttribute(Attributes.MAX_HEALTH).setBaseValue(stats.health());
		mob.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(stats.damage());
		mob.setHealth(mob.getMaxHealth());
	}
}
