package brutalvanilla.kit.client;

import brutalvanilla.anim.AnimRig;
import java.util.Map;
import java.util.Set;

/**
 * One species' models as {@code tools/lab_species.py --mod} generates them: what an {@link AnimatedMobRenderer} takes.
 *
 * @param forms what each form is drawn with, by name, the main one among them
 */
public record AnimalModel(String id, AnimRig rig, Map<String, FormModel> forms, Set<String> sleepActions, float shadow) {
}
