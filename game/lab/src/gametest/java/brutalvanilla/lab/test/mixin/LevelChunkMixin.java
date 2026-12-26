package brutalvanilla.lab.test.mixin;

import brutalvanilla.lab.test.TickCost;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.material.FluidState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** All reads pass here: those of the level, of a look for collisions and of a path search. */
@Mixin(LevelChunk.class)
abstract class LevelChunkMixin {
	@Inject(method = "getBlockState", at = @At("HEAD"))
	private void brutalvanilla$countsBlock(BlockPos pos, CallbackInfoReturnable<BlockState> state) {
		TickCost.read();
	}

	@Inject(method = "getFluidState(III)Lnet/minecraft/world/level/material/FluidState;", at = @At("HEAD"))
	private void brutalvanilla$countsFluid(int x, int y, int z, CallbackInfoReturnable<FluidState> state) {
		TickCost.read();
	}
}
