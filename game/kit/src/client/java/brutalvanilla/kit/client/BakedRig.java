package brutalvanilla.kit.client;

import brutalvanilla.anim.AnimFrame;
import brutalvanilla.anim.AnimRig;
import brutalvanilla.anim.Clip;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import net.minecraft.client.animation.AnimationChannel;
import net.minecraft.client.animation.AnimationDefinition;
import net.minecraft.client.animation.KeyframeAnimation;
import net.minecraft.client.model.geom.ModelPart;
import org.jspecify.annotations.Nullable;

/**
 * A rig's clips baked onto one model as one {@link KeyframeAnimation} per (clip, part), so each gets its own weight:
 * vanilla's {@code apply(millis, scale)} scales a whole animation, and the player weights a clip part by part. Each
 * is a sub-{@link AnimationDefinition} holding the clip's channels of that part. Scale channels are baked apart, as
 * they take their own weight ({@link AnimFrame#scaleWeight}). Baking checks every clip's keyframes against its play
 * data ({@link AnimRig#checkKeyframes}).
 */
public final class BakedRig {
	/** {@code animations[clip][part]}: rotation and position keys, null where the clip has none on the part. */
	private final @Nullable KeyframeAnimation[][] animations;
	/** {@code scales[clip][part]}: scale keys, null where the clip has none on the part. */
	private final @Nullable KeyframeAnimation[][] scales;

	/**
	 * @param root the model's root part
	 * @param rig the clips and their play data
	 * @param definitions keyframes of each clip, by {@link Clip#name()}
	 */
	public BakedRig(ModelPart root, AnimRig rig, Map<String, AnimationDefinition> definitions) {
		Function<String, ModelPart> parts = root.createPartLookup();
		List<String> names = rig.parts();
		animations = new KeyframeAnimation[rig.clips().size()][names.size()];
		scales = new KeyframeAnimation[rig.clips().size()][names.size()];
		for (int c = 0; c < animations.length; c++) {
			Clip clip = rig.clips().get(c);
			AnimationDefinition definition = definitions.get(clip.name());
			if (definition == null) {
				throw new IllegalArgumentException("no keyframes for clip " + clip.name());
			}
			AnimRig.checkKeyframes(clip, definition.lengthInSeconds(), definition.boneAnimations().keySet(),
					part -> parts.apply(part) != null);
			for (Map.Entry<String, List<AnimationChannel>> bone : definition.boneAnimations().entrySet()) {
				int part = rig.part(bone.getKey());
				List<AnimationChannel> scale = bone.getValue().stream()
						.filter(channel -> channel.target() == AnimationChannel.Targets.SCALE).toList();
				List<AnimationChannel> rest = bone.getValue().stream()
						.filter(channel -> channel.target() != AnimationChannel.Targets.SCALE).toList();
				animations[c][part] = bake(root, definition, bone.getKey(), rest);
				scales[c][part] = bake(root, definition, bone.getKey(), scale);
			}
		}
	}

	private static @Nullable KeyframeAnimation bake(ModelPart root, AnimationDefinition clip, String part,
			List<AnimationChannel> channels) {
		if (channels.isEmpty()) {
			return null;
		}
		return new AnimationDefinition(clip.lengthInSeconds(), clip.looping(), Map.of(part, channels)).bake(root);
	}

	/** Applies the frame's entries; each adds its weighted offsets to its part. */
	public void apply(AnimFrame frame) {
		for (int i = 0; i < frame.size(); i++) {
			KeyframeAnimation keys = animations[frame.clip(i)][frame.part(i)];
			if (keys != null && frame.weight(i) > 0) {
				keys.apply(frame.millis(i), frame.weight(i));
			}
			KeyframeAnimation scale = scales[frame.clip(i)][frame.part(i)];
			if (scale != null && frame.scaleWeight(i) > 0) {
				scale.apply(frame.millis(i), frame.scaleWeight(i));
			}
		}
	}
}
