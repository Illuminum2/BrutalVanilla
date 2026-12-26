package brutalvanilla.lab.test.mixin;

import brutalvanilla.lab.test.PathCount;
import brutalvanilla.lab.test.TickCost;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.PathNavigationRegion;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.level.pathfinder.PathFinder;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(PathFinder.class)
abstract class PathFinderMixin {
	@WrapMethod(method = "findPath(Lnet/minecraft/world/level/PathNavigationRegion;Lnet/minecraft/world/entity/Mob;Ljava/util/Set;FIF)Lnet/minecraft/world/level/pathfinder/Path;")
	private Path brutalvanilla$counts(PathNavigationRegion region, Mob mob, Set<BlockPos> targets, float maxLength,
			int reach, float lengths, Operation<Path> find) {
		PathCount.add(mob);
		return TickCost.ofPath(() -> find.call(region, mob, targets, maxLength, reach, lengths));
	}
}
