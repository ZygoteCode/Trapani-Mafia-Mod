package it.trapanimafia.client.mesh;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import it.trapanimafia.TrapaniMafiaMod;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.io.IOException;
import java.io.Reader;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * The models made of free faces (phase 15 [NC3-202]), written by tools/mesh_bb.py in {@code assets/trapani_mafia/meshes/<name>.json}, as the parts the game already knows: the bones have their names, their
 * places and their turns, so that whoever moves a wheel or hides a sign goes on as before. A «cube» of the game is only a list of six faces: here they are any six.
 */
public final class MeshParts {
	/** How many numbers a corner takes: where it is, and its place in the sheet. */
	private static final int CORNER = 5, FACE = 4 * CORNER;

	private MeshParts() {
	}

	/** The root of a model, or null when there is none of that name or it cannot be read: then one uses the model of boxes. */
	public static ModelPart carica(ResourceManager resources, Identifier id) {
		return dal(resources, id, MeshParts::legge);
	}

	/** What the hands of who drives hold, as tools/gen_mezzi.py wrote it: where the right one and the left one are, in pixels, x to the right, y up, z behind; null when the model does not say. */
	public static float[] prese(ResourceManager resources, Identifier id) {
		return dal(resources, id, model -> model.has("prese") ? numeri(model.getAsJsonArray("prese")) : null);
	}

	private static <T> T dal(ResourceManager resources, Identifier id, Function<JsonObject, T> read) {
		Resource file = resources.getResource(id.withPath("meshes/" + id.getPath() + ".json")).orElse(null);
		if (file == null) {
			return null;
		}
		try (Reader r = file.openAsReader()) {
			return read.apply(JsonParser.parseReader(r).getAsJsonObject());
		} catch (IOException | RuntimeException e) {
			TrapaniMafiaMod.LOGGER.error("Mesh {} non letta: si usa il modello semplice", id, e);
			return null;
		}
	}

	/** Bone by bone: each comes after the one it hangs from. */
	public static ModelPart legge(JsonObject model) {
		Map<String, Map<String, ModelPart>> children = new LinkedHashMap<>();
		Map<String, ModelPart> root = new LinkedHashMap<>();
		for (JsonElement e : model.getAsJsonArray("ossa")) {
			JsonObject o = e.getAsJsonObject();
			String name = o.get("nome").getAsString();
			Map<String, ModelPart> mine = new LinkedHashMap<>();
			ModelPart part = new ModelPart(cubi(o.getAsJsonArray("facce")), mine);
			float[] at = numeri(o.getAsJsonArray("posto")), turn = numeri(o.getAsJsonArray("giro"));
			PartPose pose = PartPose.offsetAndRotation(at[0], at[1], at[2], (float) Math.toRadians(turn[0]), (float) Math.toRadians(turn[1]), (float) Math.toRadians(turn[2]));
			part.setInitialPose(pose);
			part.loadPose(pose);
			children.put(name, mine);
			Map<String, ModelPart> above = o.has("sopra") ? children.get(o.get("sopra").getAsString()) : root;
			if (above == null) {
				throw new IllegalArgumentException("bone " + name + " hangs from nothing");
			}
			above.put(name, part);
		}
		return new ModelPart(List.of(), root);
	}

	private static float[] numeri(JsonArray a) {
		float[] out = new float[a.size()];
		for (int k = 0; k < out.length; k++) {
			out[k] = a.get(k).getAsFloat();
		}
		return out;
	}

	private static List<ModelPart.Cube> cubi(JsonArray numbers) {
		float[] n = numeri(numbers);
		if (n.length % FACE != 0) {
			throw new IllegalArgumentException(n.length + " numbers do not make faces");
		}
		List<ModelPart.Cube> out = new ArrayList<>();
		int faces = n.length / FACE, sides = Direction.values().length;
		for (int first = 0; first < faces; first += sides) {
			int here = Math.min(sides, faces - first);
			EnumSet<Direction> some = EnumSet.noneOf(Direction.class);
			for (int k = 0; k < here; k++) {
				some.add(Direction.values()[k]);
			}
			ModelPart.Cube cube = new Facce(some);
			for (int k = 0; k < here; k++) {
				cube.polygons[k] = faccia(n, (first + k) * FACE);
			}
			out.add(cube);
		}
		return out;
	}

	/**
	 * Up to six faces that draw themselves. Sodium draws the cubes of the game in a way of its own, from the measures of the box and not from its faces: with it the statues, the cars near by, the
	 * boats and the birds were not there at all (phase 33). A cube that has its own way of drawing it leaves alone.
	 */
	static final class Facce extends ModelPart.Cube {
		private Facce(EnumSet<Direction> some) {
			super(0, 0, 0, 0, 0, 1, 1, 1, 0, 0, 0, false, 16, 16, some);
		}

		@Override
		public void compile(PoseStack.Pose pose, VertexConsumer out, int light, int overlay, int colour) {
			Matrix4f place = pose.pose();
			Vector3f normal = new Vector3f(), corner = new Vector3f();
			for (ModelPart.Polygon face : polygons) {
				pose.transformNormal(face.normal(), normal);
				for (ModelPart.Vertex v : face.vertices()) {
					place.transformPosition(v.worldX(), v.worldY(), v.worldZ(), corner);
					out.addVertex(corner.x(), corner.y(), corner.z(), colour, v.u(), v.v(), overlay, light, normal.x(), normal.y(), normal.z());
				}
			}
		}
	}

	private static ModelPart.Polygon faccia(float[] n, int from) {
		ModelPart.Vertex[] corners = new ModelPart.Vertex[4];
		Vector3f[] p = new Vector3f[4];
		for (int k = 0; k < 4; k++) {
			int at = from + k * CORNER;
			corners[k] = new ModelPart.Vertex(n[at], n[at + 1], n[at + 2], n[at + 3], n[at + 4]);
			p[k] = new Vector3f(n[at], n[at + 1], n[at + 2]);
		}
		// by the two diagonals: it holds for a face that is not quite flat, and for a triangle, whose last two corners are one
		Vector3f normal = p[2].sub(p[0], new Vector3f()).cross(p[3].sub(p[1], new Vector3f()));
		return new ModelPart.Polygon(corners, normal.lengthSquared() < 1e-9f ? new Vector3f(0, -1, 0) : normal.normalize());
	}
}
