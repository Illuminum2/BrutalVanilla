package brutalvanilla.kit;

import brutalvanilla.anim.AnimRig;
import java.util.Map;
import org.jspecify.annotations.Nullable;

/**
 * One species as {@code tools/lab_species.py --mod} generates it: everything a mod needs to register it.
 *
 * @param id its folder in {@code mobs/}, such as {@code musk_ox}
 * @param rig the rig it moves by; of one that lives in the crowns, its climbing one
 * @param waterRig its swimming gaits, null for one that has none ({@link AnimatedMob#movesBy})
 * @param airRig its flying gaits, or its climbing ones on a trunk, null for one that has neither
 * @param ride its {@code ride}, null for one that is no mount ({@link AnimatedMob#rides})
 * @param dye whether a player can dye it ({@link AnimatedMob#dyeable})
 * @param prey what a hunter's diet asks of its main form (#450)
 * @param formPrey the same of its other forms, by form
 * @param childhood the ticks a young one takes until it is due to {@link AnimatedMob#growUp grow up}
 * @param parent the form of the parent a young one keeps to, null where it goes its own way from birth
 * @param group who is in its groups in the wild
 */
public record AnimalSpecies(String id, Kind kind, AnimRig rig, @Nullable AnimRig waterRig, @Nullable AnimRig airRig,
		BodyShape shape, Ride.@Nullable Plan ride, boolean dye, AnimalRoutine.Factory routine, HuntRoutine.Profile prey,
		Map<String, HuntRoutine.Profile> formPrey, int childhood, @Nullable String parent, GroupMakeup group) {
	/** The driver that runs it. */
	public enum Kind {
		GROUND, SWIM, FLIGHT, FLIT, CLIMB
	}

	/** What a hunter's diet asks of an animal in this form ({@link AnimatedMob#form}); an unknown one has the main one's. */
	public HuntRoutine.Profile prey(String form) {
		return formPrey.getOrDefault(form, prey);
	}

	/** The form of a grown one of this sex: the form named after the sex, or the main one where it has none. */
	public String grownForm(boolean female) {
		String sex = female ? "female" : "male";
		return formPrey.containsKey(sex) ? sex : AnimatedMob.MAIN;
	}

	/** Whom the young of these two keeps to: its mother, unless only its father has the {@link #parent} form; or nobody. */
	public @Nullable AnimatedMob keepsTo(AnimatedMob mother, @Nullable AnimatedMob father) {
		if (parent == null) {
			return null;
		}
		return father != null && father.form().equals(parent) && !mother.form().equals(parent) ? father : mother;
	}
}
