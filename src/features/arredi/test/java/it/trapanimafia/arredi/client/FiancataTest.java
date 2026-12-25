package it.trapanimafia.arredi.client;

import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import it.trapanimafia.client.mesh.MeshParts;
import net.minecraft.client.model.geom.ModelPart;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The name of a gozzo lies on the planks of its bow, and is read from outside (phase 25 [IT-46]). */
class FiancataTest {
	private static ModelPart hull() throws Exception {
		return MeshParts.legge(JsonParser.parseString(Files.readString(Path.of("src/features/arredi/client/resources/assets/trapani_mafia/meshes/gozzo.json"))).getAsJsonObject()).getChild("scafo");
	}

	private static List<Vector3f> corners(ModelPart part) {
		List<Vector3f> out = new ArrayList<>();
		part.visit(new PoseStack(), (pose, path, index, cube) -> {
			for (ModelPart.Polygon p : path.isEmpty() ? cube.polygons : new ModelPart.Polygon[0]) {
				for (ModelPart.Vertex v : p.vertices()) {
					out.add(new Vector3f(v.x(), v.y(), v.z()));
				}
			}
		});
		return out;
	}

	@Test
	void theLettersLieOnThePlanks() throws Exception {
		List<Vector3f> all = corners(hull());
		for (int hand = -1; hand <= 1; hand += 2) {
			// where the drawing has its corners (tools/mezzi_acqua.py, gozzo_): the same formula gives the same points
			for (double z : new double[] {-0.62 * 41, -0.44 * 41, -0.2 * 41, 0.2 * 41}) {
				for (double up : new double[] {0.5, 0.75}) {
					Vector3f p = Fiancata.punto(z, up, hand);
					double near = all.stream().mapToDouble(c -> c.distance(p)).min().orElseThrow();
					assertTrue(near < 0.06, "no corner of the hull at " + p + ": " + near);
				}
			}
			for (double z = Fiancata.DA; z <= Fiancata.A; z += 1.5) {
				Matrix4f m = Fiancata.lettera(z, hand, 0.4f);
				Vector3f right = m.transformDirection(new Vector3f(1, 0, 0)).div(0.4f), down = m.transformDirection(new Vector3f(0, 1, 0)).div(0.4f), out = m.transformDirection(new Vector3f(0, 0, 1)).div(0.4f);
				assertEquals(1, right.length(), 1e-3);
				assertEquals(0, right.dot(down), 1e-3);
				assertTrue(out.x * hand > 0.7, "it looks out of the hull: " + out);
				assertTrue(down.y > 0.8, "the letters are upright: " + down);
				assertTrue(right.z * hand > 0.9, "the bow is on the left of who looks at one side, on the right of who looks at the other");
				assertTrue(m.get3x3(new Matrix3f()).determinant() < 0, "as the game draws its words: x to the right, y down, z to who reads");
			}
		}
	}

	@Test
	void oneSignForEachSide() throws Exception {
		ModelPart hull = hull();
		for (int k = 1; k <= 3; k++) {
			List<Vector3f> sign = corners(hull.getChild("segno_" + k));
			assertFalse(sign.isEmpty());
			assertTrue(sign.stream().anyMatch(v -> v.x > 2) && sign.stream().anyMatch(v -> v.x < -2) && sign.stream().allMatch(v -> v.z < -25), "at the bow, on both sides");
		}
		assertFalse(hull.hasChild("segno_4"));
	}
}
