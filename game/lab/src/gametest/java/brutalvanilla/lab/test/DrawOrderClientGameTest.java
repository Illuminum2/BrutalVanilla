package brutalvanilla.lab.test;

import brutalvanilla.kit.client.DrawOrder;
import brutalvanilla.lab.client.gen.FormModels;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.model.geom.ModelPart;
import org.joml.Vector3f;

/**
 * {@link DrawOrder} on every form of every lab mob: each box is drawn at one share of its distance to the camera, the
 * greater the later its place, with its faces and pictures as they were, and leaves the pose as it found it.
 */
public final class DrawOrderClientGameTest implements FabricClientGameTest {
	private static final float CLOSE = 1.0E-4F;

	@Override
	public void runTest(ClientGameTestContext context) {
		context.runOnClient(mc -> FormModels.BY_MOB.values().forEach(forms -> forms.values().forEach(form -> {
			ModelPart plain = mc.getEntityModels().bakeLayer(form.layer());
			ModelPart ordered = DrawOrder.apply(mc.getEntityModels().bakeLayer(form.layer()), form.drawOrder());
			check(form.layer().toString(), form.drawOrder(), plain, ordered);
		})));
	}

	private static void check(String form, Map<String, int[]> order, ModelPart plain, ModelPart ordered) {
		List<Float> nearness = new ArrayList<>();
		List<Integer> places = new ArrayList<>();
		PoseStack pose = new PoseStack();
		pose.translate(3, -1, -20);
		List<ModelPart.Cube> cubes = new ArrayList<>();
		ordered.visit(pose, (at, path, index, cube) -> cubes.add(cube));
		plain.visit(pose, (at, path, index, cube) -> {
			ModelPart.Cube other = cubes.get(places.size());
			PoseStack.Pose kept = at.copy();
			List<Vector3f> before = vertices(at, cube);
			List<Vector3f> after = vertices(at, other);
			expect(at.pose().equals(kept.pose()), form + path + " changes the pose");
			expect(before.size() == after.size() && before.size() == 4 * other.polygons.length, form + path + " lost a face");
			float share = after.getFirst().length() / before.getFirst().length();
			for (int i = 0; i < before.size(); i++) {
				expect(before.get(i).mul(share).distance(after.get(i)) < CLOSE, form + path + " moves on the screen");
			}
			nearness.add(share);
			places.add(order.get(path.substring(path.lastIndexOf('/') + 1))[index]);
		});
		expect(places.size() == cubes.size() && !places.isEmpty(), form + " has other boxes");
		for (int i = 0; i < places.size(); i++) {
			for (int j = 0; j < places.size(); j++) {
				expect(places.get(i) >= places.get(j) || nearness.get(i) < nearness.get(j), form + " is drawn out of order");
			}
		}
	}

	/**
	 * Where a box's corners are drawn, seen from the camera at the origin. Read from a buffer as the game fills it, so
	 * that a mod that writes to the buffer itself, such as Sodium, is tested too.
	 */
	private static List<Vector3f> vertices(PoseStack.Pose pose, ModelPart.Cube cube) {
		List<Vector3f> vertices = new ArrayList<>();
		try (ByteBufferBuilder bytes = new ByteBufferBuilder(4096)) {
			BufferBuilder buffer = new BufferBuilder(bytes, PrimitiveTopology.QUADS, DefaultVertexFormat.ENTITY);
			cube.compile(pose, buffer, 0, 0, -1);
			try (MeshData mesh = buffer.buildOrThrow()) {
				ByteBuffer drawn = mesh.vertexBuffer();
				int size = mesh.drawState().format().getVertexSize();
				for (int at = 0; at < mesh.drawState().vertexCount() * size; at += size) {
					vertices.add(new Vector3f(drawn.getFloat(at), drawn.getFloat(at + 4), drawn.getFloat(at + 8)));
				}
			}
		}
		return vertices;
	}

	private static void expect(boolean holds, String problem) {
		if (!holds) {
			throw new AssertionError(problem);
		}
	}
}
