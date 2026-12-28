package brutalvanilla.lab.test.mixin;

import brutalvanilla.kit.WorldTerrain;
import brutalvanilla.lab.test.TickCost;
import brutalvanilla.terrain.Terrain;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** It reads the sections of a chunk by itself. */
@Mixin(value = WorldTerrain.class, remap = false)
abstract class WorldTerrainMixin {
	@Inject(method = "at", at = @At("HEAD"))
	private void brutalvanilla$countsStuff(int x, int y, int z, CallbackInfoReturnable<Terrain.Stuff> stuff) {
		TickCost.readTerrain();
	}

	@Inject(method = "state", at = @At("HEAD"))
	private void brutalvanilla$countsBlock(int x, int y, int z, CallbackInfoReturnable<BlockState> state) {
		TickCost.readTerrain();
	}
}
