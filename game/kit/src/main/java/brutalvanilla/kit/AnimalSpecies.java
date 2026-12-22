package brutalvanilla.kit;

import brutalvanilla.anim.AnimRig;
import org.jspecify.annotations.Nullable;

/**
 * One species as {@code tools/lab_species.py --mod} generates it: everything a mod needs to register it.
 *
 * @param id its folder in {@code mobs/}, such as {@code musk_ox}
 * @param rig the rig it moves by; of one that lives in the crowns, its climbing one
 * @param waterRig its swimming gaits, null without any ({@link AnimatedMob#movesBy})
 * @param airRig   its flying or climbing gaits, null without any
 * @param prey what a hunter's diet asks of it (#450)
 */
public record AnimalSpecies(String id, Kind kind, AnimRig rig, @Nullable AnimRig waterRig, @Nullable AnimRig airRig, BodyShape shape,
		AnimalRoutine.Factory routine, HuntRoutine.Profile prey) {
	/** The driver that runs it. */
	public enum Kind {
		GROUND, SWIM, FLIGHT, FLIT, CLIMB
	}
}
