package brutalvanilla.lab.test.mixin;

import net.minecraft.world.level.block.entity.TestInstanceBlockEntity;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * A test's chunks tick out to its padding, not only under its structure: an animal beyond that stood still, or hung in
 * the air, whenever the place of the test put a chunk's border before it.
 */
@Mixin(TestInstanceBlockEntity.class)
abstract class TestInstanceBlockEntityMixin {
	@Redirect(method = "forceLoadChunks", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/level/block/entity/TestInstanceBlockEntity;getStructureBoundingBox()Lnet/minecraft/world/level/levelgen/structure/BoundingBox;"))
	private BoundingBox brutalvanilla$withPadding(TestInstanceBlockEntity test) {
		return test.getTestBoundingBox();
	}
}
