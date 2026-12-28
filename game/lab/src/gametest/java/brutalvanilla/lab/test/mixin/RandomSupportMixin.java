package brutalvanilla.lab.test.mixin;

import brutalvanilla.lab.test.TestChance;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.world.level.levelgen.RandomSupport;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(RandomSupport.class)
abstract class RandomSupportMixin {
	@ModifyReturnValue(method = "generateUniqueSeed", at = @At("RETURN"))
	private static long brutalvanilla$ofTheTest(long unique) {
		TestChance chance = TestChance.running();
		return chance == null ? unique : chance.seed();
	}
}
