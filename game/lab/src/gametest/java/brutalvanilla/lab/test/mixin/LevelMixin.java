package brutalvanilla.lab.test.mixin;

import brutalvanilla.lab.test.TickCost;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Level.class)
abstract class LevelMixin {
	@Inject(method = "getBlockState", at = @At("HEAD"))
	private void brutalvanilla$countsBlock(BlockPos pos, CallbackInfoReturnable<BlockState> state) {
		TickCost.read();
	}

	@Inject(method = "getFluidState", at = @At("HEAD"))
	private void brutalvanilla$countsFluid(BlockPos pos, CallbackInfoReturnable<FluidState> state) {
		TickCost.read();
	}
}
