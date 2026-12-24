package brutalvanilla.lab.test.mixin;

import brutalvanilla.lab.test.TestChance;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.gametest.framework.GameTestInfo;
import net.minecraft.world.level.block.entity.TestInstanceBlockEntity;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(GameTestInfo.class)
abstract class GameTestInfoMixin {
	@Unique
	private TestChance brutalvanilla$chance;

	/** It starts once all the chunks tick that {@link TestInstanceBlockEntityMixin} loads. */
	@Redirect(method = "tick", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/level/block/entity/TestInstanceBlockEntity;getStructureBoundingBox()Lnet/minecraft/world/level/levelgen/structure/BoundingBox;"))
	private BoundingBox brutalvanilla$withPadding(TestInstanceBlockEntity test) {
		return test.getTestBoundingBox();
	}

	@WrapMethod(method = "tickInternal")
	private void brutalvanilla$byItsChance(Operation<Void> tick) {
		if (brutalvanilla$chance == null) {
			brutalvanilla$chance = new TestChance(((GameTestInfo) (Object) this).id());
		}
		brutalvanilla$chance.run(tick::call);
	}
}
