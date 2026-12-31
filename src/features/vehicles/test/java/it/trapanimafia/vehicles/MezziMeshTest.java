package it.trapanimafia.vehicles;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import it.trapanimafia.client.mesh.MeshParts;
import it.trapanimafia.client.mesh.Passata;
import it.trapanimafia.client.mesh.Ruote;
import it.trapanimafia.vehicles.client.VehicleModel;
import it.trapanimafia.vehicles.client.VehicleModels;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.core.Direction;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.function.Function;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The models made of free faces of every feature (phase 15 [NC3-201...NC3-214]): read as the game reads them. */
class MezziMeshTest {
	private static final Path FEATURES = Path.of("src/features");
	/** More than this would weigh in a street full of traffic. */
	private static final int MOST = 2_400;

	private static Vector3f way(ModelPart.Polygon p) {
		ModelPart.Vertex[] v = p.vertices();
		Vector3f a = new Vector3f(v[2].x() - v[0].x(), v[2].y() - v[0].y(), v[2].z() - v[0].z()), b = new Vector3f(v[3].x() - v[1].x(), v[3].y() - v[1].y(), v[3].z() - v[1].z());
		return a.cross(b);
	}

	private static List<ModelPart.Polygon> faces(ModelPart part) {
		List<ModelPart.Polygon> out = new ArrayList<>();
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

	/** What a cube gives to who draws, corner by corner. */
	private static List<List<Object>> drawn(ModelPart.Cube cube) {
		List<List<Object>> out = new ArrayList<>();
		var pose = new com.mojang.blaze3d.vertex.PoseStack();
		pose.translate(3, -1, 2);
		pose.rotate(com.mojang.math.Axis.YP.rotationDegrees(33));
		cube.compile(pose.last(), (com.mojang.blaze3d.vertex.VertexConsumer) java.lang.reflect.Proxy.newProxyInstance(MezziMeshTest.class.getClassLoader(),
				new Class<?>[] {com.mojang.blaze3d.vertex.VertexConsumer.class}, (self, method, with) -> {
					out.add(List.of(with));
					return method.getReturnType() == void.class ? null : self;
				}), 0xF000F0, 7, 0xFF336699);
		return out;
	}

	/**
	 * Our faces draw themselves, and just as the game would: what is a plain cube of the game is drawn by Sodium in its own way, from the measures of the box, and the statues and the cars were
	 * not to be seen (phase 33).
	 */
	@Test
	void theFacesDrawThemselves() throws IOException {
		int cubes = 0;
		for (Path file : meshes().stream().limit(12).toList()) {
			List<ModelPart.Cube> all = new ArrayList<>();
			it.trapanimafia.client.mesh.MeshParts.legge(com.google.gson.JsonParser.parseString(java.nio.file.Files.readString(file)).getAsJsonObject()).visit(new com.mojang.blaze3d.vertex.PoseStack(), (pose, path, k, cube) -> all.add(cube));
			for (ModelPart.Cube c : all) {
				assertTrue(c.getClass() != ModelPart.Cube.class, file + ": a plain cube");
				EnumSet<Direction> sides = EnumSet.noneOf(Direction.class);
				for (int k = 0; k < c.polygons.length; k++) {
					sides.add(Direction.values()[k]);
				}
				ModelPart.Cube plain = new ModelPart.Cube(0, 0, 0, 0, 0, 1, 1, 1, 0, 0, 0, false, 16, 16, sides);
				System.arraycopy(c.polygons, 0, plain.polygons, 0, c.polygons.length);
				assertEquals(drawn(plain), drawn(c), file.toString());
				cubes++;
			}
		}
		assertTrue(cubes > 100, "cubes: " + cubes);
	}

	/** Every mesh of the mod. */
	private static List<Path> meshes() throws IOException {
		List<Path> out = new ArrayList<>();
		try (Stream<Path> features = Files.list(FEATURES)) {
			for (Path feature : features.sorted().toList()) {
				Path folder = feature.resolve("client/resources/assets/trapani_mafia/meshes");
				if (Files.isDirectory(folder)) {
					try (Stream<Path> files = Files.list(folder)) {
						files.filter(Files::isRegularFile).sorted().forEach(out::add); // the animals of the country have a folder of their own, and a test of their own
					}
				}
			}
		}
		return out;
	}

	private static String name(Path file) {
		return file.getFileName().toString().replace(".json", "");
	}

	private static JsonObject text(Path file) throws IOException {
		return JsonParser.parseString(Files.readString(file)).getAsJsonObject();
	}

	private static VehicleType kind(String name) {
		return Stream.of(VehicleType.values()).filter(k -> k.id().equals(name)).findFirst().orElse(null);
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
	void everyModelIsWhole() throws IOException {
		float sign = game();
		List<Path> all = meshes();
		assertTrue(all.size() >= 23, "only " + all.size());
		for (Path file : all) {
			String name = name(file);
			ModelPart root = MeshParts.legge(text(file));
			List<ModelPart.Polygon> faces = faces(root);
			System.out.println("  " + name + ": " + faces.size() + " facce");
			assertTrue(faces.size() < (name.startsWith("portale_") ? 3_200 : name.equals("zefira") ? 5_600 : MOST), name + " has too many faces: " + faces.size()); // there is one of each portal in the whole city, and one ship with rooms one walks through (three days a year)
			for (ModelPart.Polygon p : faces) {
				assertEquals(1, new Vector3f(p.normal()).length(), 1e-3);
				assertEquals(sign, Math.signum(way(p).dot(new Vector3f(p.normal()))), name);
				for (ModelPart.Vertex v : p.vertices()) {
					assertTrue(v.u() >= 0 && v.u() <= 1 && v.v() >= 0 && v.v() <= 1, name + ": off the sheet");
				}
			}
			Path textures = file.getParent().resolveSibling("textures/entity");
			if (kind(name) != null) {
				for (String sheet : new String[] {"0", "1", "2", "3", "luci", "frecce"}) {
					assertTrue(Files.exists(textures.resolve("veicolo/" + name + "_mesh_" + sheet + ".png")), name + " " + sheet);
				}
			} else if (Files.exists(textures.resolve("statue/" + name + ".png")) || Files.exists(textures.resolve("fauna/nuovi/" + name + ".png"))
					|| Files.exists(textures.resolve("basket/" + name + "_mesh.png")) || Files.exists(textures.resolve("basket/" + name + "_casa_4_mesh.png"))) {
				System.out.println("    di pietra, con le piume o da basket"); // the statues and the portals, the birds of the salt pans, the balls and who plays with them: no lamps
			} else if (Files.exists(textures.resolve(name + "/" + name + "_0.png"))) {
				System.out.println("    con i suoi colori, senza luci"); // the wheelchairs
			} else {
				assertTrue(Files.exists(textures.resolve("mezzi/" + name + "_0.png")), name);
				assertTrue(Files.exists(textures.resolve("mezzi/" + name + "_luci.png")), name + " luci");
			}
		}
	}

	/** What rolls on the road stands on it, and its wheels are as high as they are round. */
	@Test
	void theyStandOnTheRoad() throws IOException {
		for (Path file : meshes()) {
			ModelPart root = MeshParts.legge(text(file));
			Ruote wheels = new Ruote(root);
			if (wheels.nomi().isEmpty()) {
				continue;
			}
			float[] low = {-99};
			root.visit(new com.mojang.blaze3d.vertex.PoseStack(), (pose, path, k, cube) -> {
				if (path.contains("wheel")) {
					for (ModelPart.Polygon p : cube.polygons) {
						for (ModelPart.Vertex v : p.vertices()) {
							low[0] = Math.max(low[0], pose.pose().transformPosition(new Vector3f(v.worldX(), v.worldY(), v.worldZ())).y * 16);
						}
					}
				}
			});
			assertEquals(24, low[0], 0.35, name(file) + " stands on the road");
			assertTrue(wheels.passo() > 0.8 && wheels.passo() < 7, name(file) + ": " + wheels.passo());
		}
	}

	/** The vehicles of the players and of the traffic: what was moved, shown or hidden in the model of boxes has kept its name, and both can be posed. */
	@Test
	void theVehiclesKeepTheirParts() throws IOException {
		int read = 0;
		for (Path file : meshes()) {
			VehicleType kind = kind(name(file));
			if (kind == null) {
				continue;
			}
			ModelPart root = MeshParts.legge(text(file));
			Function<String, ModelPart> parts = root.createPartLookup();
			assertTrue(text(file).has("prese"), name(file) + ": where are the hands?");
			assertNotNull(parts.apply("driver"), name(file));
			for (Passata pass : Passata.values()) {
				new VehicleModel(root, pass);
			}
			if (kind.emergenza()) {
				for (String bone : new String[] {"vetri", "lampo_destro", "lampo_sinistro"}) {
					assertNotNull(parts.apply(bone), name(file) + ": " + bone);
				}
			} else if (kind.servizio()) { // those of the regiment and of the Protezione civile never had one of boxes
				assertNotNull(parts.apply("vetri"), name(file));
				if (kind.cingoli()) { // two tracks, each drawn four times, with six wheels in them; the turret with its tube
					for (String side : new String[] {"dx", "sx"}) {
						for (int k = 0; k < 6; k++) {
							assertNotNull(parts.apply("rullo_" + side + "_" + k), side + k);
							assertTrue(k > 3 || parts.apply("cinghia_" + side + "_" + k) != null, side + k);
						}
					}
					assertNotNull(parts.apply("torre"));
					assertNotNull(parts.apply("canna"));
					read++;
					continue;
				}
				assertTrue(new Ruote(root).nomi().size() >= 4, name(file) + ": " + new Ruote(root).nomi());
			} else {
				ModelPart before = VehicleModels.create(kind).bakeRoot();
				assertEquals(new Ruote(before).nomi(), new Ruote(root).nomi(), name(file));
				for (String bone : new String[] {"driver", "taxi_sign", "venditore", "load", "ombrellone", "scuola", "istruttore", "rimorchio", "carico_uva", "carico_olive", "carico_fieno"}) {
					assertEquals(before.createPartLookup().apply(bone) != null, parts.apply(bone) != null, name(file) + ": " + bone);
				}
				new VehicleModel(before, Passata.TUTTO);
			}
			read++;
		}
		assertEquals(VehicleType.values().length, read, "every kind has a model of free faces");
	}

	/** In the pass of the body the glass is out of sight, in that of the glass nothing else is drawn. */
	@Test
	void theGlassGoesByItself() throws IOException {
		Path file = meshes().stream().filter(f -> name(f).equals("utilitaria")).findFirst().orElseThrow();
		ModelPart root = MeshParts.legge(text(file));
		Passata.Ossa bones = new Passata.Ossa(root);
		ModelPart glass = root.createPartLookup().apply("vetri"), body = root.getChild("body");
		Passata.CORPO.apply(bones);
		assertTrue(!glass.visible && !body.skipDraw);
		Passata.VETRI.apply(bones);
		assertTrue(glass.visible && !glass.skipDraw && body.skipDraw);
		// the panes of the doors are glass too, and turn with their door
		java.util.Set<ModelPart> clear = new java.util.HashSet<>(glass.getAllParts());
		for (String side : new String[] {"sx", "dx"}) {
			clear.addAll(root.createPartLookup().apply("vetri_sportello_" + side).getAllParts());
		}
		assertEquals(clear, new java.util.HashSet<>(root.getAllParts().stream().filter(p -> !p.skipDraw).toList()));
	}
}
