package brutalvanilla.lab.test.mixin;

import net.minecraft.gametest.framework.StructureGridSpawner;
import net.minecraft.util.Mth;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

/** Whole chunks from one test to the next, so each lies the same way across its chunks in every run. */
@Mixin(StructureGridSpawner.class)
abstract class StructureGridSpawnerMixin {
	@ModifyArgs(method = "spawnStructure", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/core/BlockPos$MutableBlockPos;move(III)Lnet/minecraft/core/BlockPos$MutableBlockPos;"))
	private void brutalvanilla$wholeChunks(Args step) {
		step.set(0, Mth.roundToward(step.<Integer>get(0), 16));
		step.set(2, Mth.roundToward(step.<Integer>get(2), 16));
	}
}
