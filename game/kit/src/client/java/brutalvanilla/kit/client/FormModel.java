package brutalvanilla.kit.client;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.client.animation.AnimationDefinition;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

/**
 * What one form of a species is drawn with ({@code AnimatedMob.form()}), as {@code tools/lab_species.py} generates it.
 *
 * @param layer the layer to register {@code geometry} as
 * @param drawOrder the place of each box of a part in the drawing order ({@link DrawOrder}), by the part's name
 * @param animations the keyframes of each clip, by name
 * @param blinkTexture the texture with the eyes shut, null for a form that does not blink
 * @param scale how much larger than modelled it is drawn, before the mob's own scale. A young one's makes its model as
 *     bulky as the main one, as the mob's scale is the young's share of the grown body
 * @param headRaise the degrees by which it raises its head as it swims, so that its nose is out of the water
 */
public record FormModel(ModelLayerLocation layer, Supplier<LayerDefinition> geometry, Map<String, int[]> drawOrder,
		Map<String, AnimationDefinition> animations, Identifier texture, @Nullable Identifier blinkTexture, float scale,
		float headRaise) {
	/**
	 * A form of the mob {@code id}, drawn with {@code textures/entity/<texture>.png}.
	 *
	 * @param blink whether {@code textures/entity/<texture>_blink.png} exists
	 */
	public static FormModel of(Identifier id, String form, String texture, boolean blink,
			Supplier<LayerDefinition> geometry, Map<String, int[]> drawOrder, Map<String, AnimationDefinition> animations,
			float scale, float headRaise) {
		Identifier path = id.withPath("textures/entity/" + texture);
		return new FormModel(new ModelLayerLocation(id, form), geometry, drawOrder, animations, path.withSuffix(".png"),
				blink ? path.withSuffix("_blink.png") : null, scale, headRaise);
	}

	/** The main model's clips with the form's own in place of those that differ. */
	public static Map<String, AnimationDefinition> clips(Map<String, AnimationDefinition> main,
			Map<String, AnimationDefinition> own) {
		Map<String, AnimationDefinition> clips = new HashMap<>(main);
		clips.putAll(own);
		return Map.copyOf(clips);
	}
}
