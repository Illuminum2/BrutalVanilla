package brutalvanilla.kit.mixin.client;

import java.util.List;
import net.minecraft.client.model.geom.ModelPart;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The boxes of a part, for {@link brutalvanilla.kit.client.DrawOrder}. */
@Mixin(ModelPart.class)
public interface ModelPartAccessor {
	@Accessor("cubes")
	List<ModelPart.Cube> brutalvanilla$cubes();

	@Final
	@Mutable
	@Accessor("cubes")
	void brutalvanilla$setCubes(List<ModelPart.Cube> cubes);
}
