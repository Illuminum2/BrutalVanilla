package brutalvanilla.lab.test.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.gametest.framework.GameTestServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(GameTestServer.class)
abstract class GameTestServerMixin {
	/** {@code -PgtRepeat=50} runs each chosen test that many times beside each other in the one server. */
	@ModifyVariable(method = "<init>", at = @At("CTOR_HEAD"), argsOnly = true)
	private int brutalvanilla$repeat(int repeatCount) {
		return Integer.getInteger("brutalvanilla.gametest.repeat", repeatCount);
	}

	/** The tests start at the world's middle, not anywhere within 15 million blocks: runGameTest starts with a new world. */
	@ModifyExpressionValue(method = "startTests", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/util/RandomSource;nextIntBetweenInclusive(II)I"))
	private int brutalvanilla$start(int random) {
		return 0;
	}
}
