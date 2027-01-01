package brutalvanilla.kit.client;

import brutalvanilla.kit.mixin.client.ModelPartAccessor;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.core.Direction;
import org.joml.Matrix4f;
import org.jspecify.annotations.Nullable;

/**
 * Which of two boxes is seen where their faces lie in one plane, so that they do not flicker: the one with the lower
 * place in the order. A box is drawn {@link #STEP} of its distance nearer to the camera per place below the model's last.
 * It moves along the line of sight, so it stays where it is on the screen. Parts that lie apart are not affected.
 *
 * <p>The step is twice the least at which no pixel came out wrong at 64 blocks in a simulation of the depth buffer
 * without clip control ({@code docs/reference/java/kit.md}); the game's own layering takes 1/4096.
 */
public final class DrawOrder {
	static final float STEP = 1.0F / 8192;
	/** The pose of the box being drawn. Models are drawn on the render thread only. */
	private static final Matrix4f KEPT = new Matrix4f();

	private DrawOrder() {}

	/**
	 * Orders the boxes of a model.
	 *
	 * @param root a newly baked model, which is changed
	 * @param order the place of each box of a part, by the part's name
	 * @return {@code root}
	 */
	public static ModelPart apply(ModelPart root, Map<String, int[]> order) {
		int last = order.values().stream().flatMapToInt(Arrays::stream).max().orElse(0);
		Function<String, @Nullable ModelPart> parts = root.createPartLookup();
		order.forEach((name, places) -> {
			if ((Object) parts.apply(name) instanceof ModelPartAccessor part) {
				List<ModelPart.Cube> ordered = new ArrayList<>();
				for (ModelPart.Cube cube : part.brutalvanilla$cubes()) {
					ordered.add(new Ordered(cube, 1.0F - (last - places[ordered.size()]) * STEP));
				}
				part.brutalvanilla$setCubes(ordered);
			}
		});
		return root;
	}

	/** A box drawn at {@code nearness} of its distance to the camera. */
	private static final class Ordered extends ModelPart.Cube {
		private final ModelPart.Cube cube;
		private final float nearness;

		Ordered(ModelPart.Cube cube, float nearness) {
			super(0, 0, cube.minX, cube.minY, cube.minZ, cube.maxX - cube.minX, cube.maxY - cube.minY,
					cube.maxZ - cube.minZ, 0, 0, 0, false, 1, 1, faces(cube.polygons.length));
			this.cube = cube;
			this.nearness = nearness;
			// For who reads a model's faces instead of drawing it.
			System.arraycopy(cube.polygons, 0, polygons, 0, polygons.length);
		}

		private static EnumSet<Direction> faces(int count) {
			EnumSet<Direction> faces = EnumSet.allOf(Direction.class);
			faces.removeIf(face -> face.ordinal() >= count);
			return faces;
		}

		@Override
		public void compile(PoseStack.Pose pose, VertexConsumer builder, int light, int overlay, int color) {
			Matrix4f matrix = pose.pose();
			KEPT.set(matrix);
			matrix.scaleLocal(nearness);
			cube.compile(pose, builder, light, overlay, color);
			matrix.set(KEPT);
		}
	}
}
