package brutalvanilla.lab.test.mixin;

import brutalvanilla.lab.test.PathCount;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.PathNavigationRegion;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.level.pathfinder.PathFinder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PathFinder.class)
abstract class PathFinderMixin {
	@Inject(method = "findPath(Lnet/minecraft/world/level/PathNavigationRegion;Lnet/minecraft/world/entity/Mob;Ljava/util/Set;FIF)Lnet/minecraft/world/level/pathfinder/Path;",
			at = @At("HEAD"))
	private void brutalvanilla$counts(PathNavigationRegion region, Mob mob, Set<BlockPos> targets, float maxLength,
			int reach, float lengths, CallbackInfoReturnable<Path> found) {
		PathCount.add(mob);
	}
}
