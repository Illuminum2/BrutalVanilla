package brutalvanilla.kit.client;

import brutalvanilla.anim.AnimFrame;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

/** What {@link AnimatedModel} needs from an animated mob for one frame, written by {@link AnimatedMobRenderer}. */
public class AnimatedRenderState extends LivingEntityRenderState {
	/** Room for three gaits, a few actions (two samples each while hurried) and the adders on every part. */
	private static final int FRAME_CAPACITY = 256;

	/** The animation player's frame. */
	public final AnimFrame frame = new AnimFrame(FRAME_CAPACITY);
	public boolean blinking;
	/** Weight of the ear lock, 0 to 1. */
	public float earLock;
	/** Degrees from the body's heading to the ear lock's target, eased; kept while the lock fades out. */
	public float earYaw;
}
