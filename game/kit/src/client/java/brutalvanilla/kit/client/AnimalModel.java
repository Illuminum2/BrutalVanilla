package brutalvanilla.kit.client;

import brutalvanilla.anim.AnimRig;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;
import net.minecraft.client.animation.AnimationDefinition;
import net.minecraft.client.model.geom.builders.LayerDefinition;

/**
 * One species' model as {@code tools/lab_species.py --mod} generates it: what an {@link AnimatedMobRenderer} takes. Its
 * texture is {@code textures/entity/<id>.png}.
 *
 * @param blink whether {@code textures/entity/<id>_blink.png} exists
 */
public record AnimalModel(String id, AnimRig rig, Supplier<LayerDefinition> layer,
		Map<String, AnimationDefinition> animations, boolean blink, Set<String> sleepActions, float shadow) {
}
