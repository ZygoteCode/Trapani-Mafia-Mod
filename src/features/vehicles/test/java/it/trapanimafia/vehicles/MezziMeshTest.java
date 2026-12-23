package it.trapanimafia.vehicles;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import it.trapanimafia.client.mesh.MeshParts;
import it.trapanimafia.vehicles.client.VehicleModels;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.core.Direction;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumSet;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The vehicles made of free faces (phase 15 [NC3-202, NC3-206]): read as the game reads them. */
class MezziMeshTest {
	private static final Path RESOURCES = Path.of("src/features/vehicles/client/resources/assets/trapani_mafia");

	private static Vector3f way(ModelPart.Polygon p) {
		ModelPart.Vertex[] v = p.vertices();
		Vector3f a = new Vector3f(v[2].x() - v[0].x(), v[2].y() - v[0].y(), v[2].z() - v[0].z()), b = new Vector3f(v[3].x() - v[1].x(), v[3].y() - v[1].y(), v[3].z() - v[1].z());
		return a.cross(b);
	}

	private static List<ModelPart.Polygon> faces(ModelPart part) {
		List<ModelPart.Polygon> out = new java.util.ArrayList<>();
		part.visit(new com.mojang.blaze3d.vertex.PoseStack(), (pose, path, k, cube) -> out.addAll(List.of(cube.polygons)));
		return out;
	}

	/** Whether the corners of the game's own boxes go round the same way as ours: seen from outside. */
	private static float game() {
		ModelPart.Cube cube = new ModelPart.Cube(0, 0, 0, 0, 0, 2, 2, 2, 0, 0, 0, false, 16, 16, EnumSet.allOf(Direction.class));
		float sign = 0;
		for (ModelPart.Polygon p : cube.polygons) {
			float here = Math.signum(way(p).dot(new Vector3f(p.normal())));
			assertTrue(here != 0 && (sign == 0 || sign == here), "the game turns them all the same way");
			sign = here;
		}
		return sign;
	}

	@Test
	void aFaceLooksWhereItShould() {
		// six faces of a box, written as the tool writes them, corners going round as one looks at them from outside
		StringBuilder numbers = new StringBuilder();
		float[][][] box = {{{0, 0, 0}, {0, 0, 1}, {0, 1, 1}, {0, 1, 0}}, {{1, 0, 0}, {1, 1, 0}, {1, 1, 1}, {1, 0, 1}}, {{0, 0, 0}, {1, 0, 0}, {1, 0, 1}, {0, 0, 1}}, {{0, 1, 0}, {0, 1, 1}, {1, 1, 1}, {1, 1, 0}},
				{{0, 0, 0}, {0, 1, 0}, {1, 1, 0}, {1, 0, 0}}, {{0, 0, 1}, {1, 0, 1}, {1, 1, 1}, {0, 1, 1}}};
		int[][] away = {{-1, 0, 0}, {1, 0, 0}, {0, -1, 0}, {0, 1, 0}, {0, 0, -1}, {0, 0, 1}};
		for (float[][] f : box) {
			for (float[] p : f) {
				numbers.append(numbers.isEmpty() ? "" : ",").append(p[0]).append(',').append(p[1]).append(',').append(p[2]).append(",0,0");
			}
		}
		ModelPart root = MeshParts.legge(JsonParser.parseString("{\"ossa\":[{\"nome\":\"a\",\"posto\":[0,0,0],\"giro\":[0,0,0],\"facce\":[" + numbers + "]}]}").getAsJsonObject());
		List<ModelPart.Polygon> all = faces(root);
		assertEquals(6, all.size());
		for (int k = 0; k < 6; k++) {
			Vector3f n = new Vector3f(all.get(k).normal());
			assertEquals(1, n.dot(away[k][0], away[k][1], away[k][2]), 1e-5, "face " + k + " looks out");
		}
	}

	@Test
	void theVehiclesAreWhole() throws IOException {
		float sign = game();
		int read = 0;
		try (Stream<Path> files = Files.list(RESOURCES.resolve("meshes"))) {
			for (Path file : files.toList()) {
				String name = file.getFileName().toString().replace(".json", "");
				VehicleType kind = Stream.of(VehicleType.values()).filter(k -> k.id().equals(name)).findFirst().orElse(null);
				JsonObject text = JsonParser.parseString(Files.readString(file)).getAsJsonObject();
				ModelPart root = MeshParts.legge(text);
				List<ModelPart.Polygon> all = faces(root);
				System.out.println("  " + name + ": " + all.size() + " facce");
				assertTrue(all.size() < 2_400, name + " has too many faces: " + all.size());
				for (ModelPart.Polygon p : all) {
					assertEquals(1, new Vector3f(p.normal()).length(), 1e-3);
					assertEquals(sign, Math.signum(way(p).dot(new Vector3f(p.normal()))), name);
					for (ModelPart.Vertex v : p.vertices()) {
						assertTrue(v.u() >= 0 && v.u() <= 1 && v.v() >= 0 && v.v() <= 1, name + ": off the sheet");
					}
				}
				float[] low = {-99};
				root.visit(new com.mojang.blaze3d.vertex.PoseStack(), (pose, path, k, cube) -> {
					for (ModelPart.Polygon p : cube.polygons) {
						for (ModelPart.Vertex v : p.vertices()) {
							low[0] = Math.max(low[0], pose.pose().transformPosition(new Vector3f(v.worldX(), v.worldY(), v.worldZ())).y * 16);
						}
					}
				});
				assertEquals(24, low[0], 0.35, name + " stands on the road");
				for (String sheet : new String[] {"0", "1", "2", "3", "luci", "frecce"}) {
					assertTrue(Files.exists(RESOURCES.resolve("textures/entity/veicolo/" + name + "_mesh_" + sheet + ".png")), name + " " + sheet);
				}
				if (kind != null && kind.soloFacce()) {
					for (String bone : new String[] {"driver", "vetri", "lampo_destro", "lampo_sinistro"}) {
						assertTrue(root.getChild("body").hasChild(bone), name + ": " + bone);
					}
					new it.trapanimafia.vehicles.client.VehicleModel(root, VehicleModels.wheels(kind));
				} else if (kind != null) {
					ModelPart body = root.getChild("body");
					for (String wheel : VehicleModels.wheels(kind)) {
						assertNotNull(body.getChild(wheel), wheel);
					}
					ModelPart before = VehicleModels.create(kind).bakeRoot().getChild("body"); // what was moved, shown or hidden has kept its name
					for (String bone : new String[] {"driver", "vetri", "taxi_sign", "venditore", "load", "ombrellone", "scuola", "istruttore", "rimorchio"}) {
						assertEquals(before.hasChild(bone), body.hasChild(bone), name + ": " + bone);
					}
					new it.trapanimafia.vehicles.client.VehicleModel(root, VehicleModels.wheels(kind));
				}
				read++;
			}
		}
		assertTrue(read > 0);
	}
}
