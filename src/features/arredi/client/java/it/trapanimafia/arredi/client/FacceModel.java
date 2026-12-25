package it.trapanimafia.arredi.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.blaze3d.platform.Transparency;
import it.trapanimafia.core.TrapaniIds;
import net.fabricmc.fabric.api.client.model.loading.v1.UnbakedModelDeserializer;
import net.minecraft.client.model.geom.builders.UVPair;
import net.minecraft.client.renderer.block.dispatch.ModelState;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ModelDebugName;
import net.minecraft.client.resources.model.UnbakedModel;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.geometry.QuadCollection;
import net.minecraft.client.resources.model.geometry.UnbakedGeometry;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.client.resources.model.sprite.TextureSlots;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import org.joml.Matrix4fc;
import org.joml.Vector3f;
import org.joml.Vector3fc;

import java.util.ArrayList;
import java.util.List;

/**
 * A block made of free faces (phase 15 [NC3-204]): a heap of salt, a melon in its net, a tank on a roof, a ball, whatever no box can say. The file is that of any other block model, with
 * {@code "fabric:type": "trapani_mafia:facce"} and, beside the boxes it had before, the list {@code facce}: twelve numbers for the four corners, in sixteenths of a block, eight for their places in the
 * picture, in sixteenths of its sides, and the light it gives. The faces go into the ground with those of all the other blocks: no entity, nothing to draw frame by frame. Where this is not read, by
 * the tools or by whoever takes the file away, the boxes are still there.
 */
public final class FacceModel implements UnbakedModel {
	public static final Identifier TYPE = TrapaniIds.id("facce");
	/** The name of the picture of the faces among the textures of the model. */
	private static final String SLOT = "facce";
	private static final int NUMBERS = 21;

	/** A face: its corners in blocks, their places in the picture from 0 to 1, how much light it gives. */
	record Faccia(float[] corners, float[] places, int light) {
	}

	private final TextureSlots.Data textures;
	private final Identifier parent;
	private final List<Faccia> faces;

	private FacceModel(TextureSlots.Data textures, Identifier parent, List<Faccia> faces) {
		this.textures = textures;
		this.parent = parent;
		this.faces = faces;
	}

	public static void register() {
		UnbakedModelDeserializer.register(TYPE, FacceModel::read);
	}

	static FacceModel read(JsonObject model, JsonDeserializationContext context) {
		List<Faccia> faces = faces(model.getAsJsonArray(SLOT));
		return new FacceModel(TextureSlots.parseTextureMap(model.getAsJsonObject("textures")), Identifier.parse(model.has("parent") ? model.get("parent").getAsString() : "minecraft:block/block"), faces);
	}

	static List<Faccia> faces(JsonArray all) {
		List<Faccia> out = new ArrayList<>(all.size());
		for (JsonElement e : all) {
			JsonArray v = e.getAsJsonArray();
			if (v.size() != NUMBERS) {
				throw new com.google.gson.JsonParseException("a face of " + v.size() + " numbers instead of " + NUMBERS);
			}
			float[] corners = new float[12], places = new float[8];
			for (int k = 0; k < 12; k++) {
				corners[k] = v.get(k).getAsFloat() / 16;
			}
			for (int k = 0; k < 8; k++) {
				places[k] = v.get(12 + k).getAsFloat() / 16;
			}
			out.add(new Faccia(corners, places, v.get(20).getAsInt()));
		}
		return List.copyOf(out);
	}

	/** Round things get their shades from their picture: the shadow of the corners would cut them. */
	@Override
	public Boolean ambientOcclusion() {
		return false;
	}

	@Override
	public TextureSlots.Data textureSlots() {
		return textures;
	}

	@Override
	public Identifier parent() {
		return parent;
	}

	@Override
	public UnbakedGeometry geometry() {
		return this::bake;
	}

	private QuadCollection bake(TextureSlots slots, ModelBaker baker, ModelState state, ModelDebugName name) {
		Material.Baked picture = baker.materials().resolveSlot(slots, SLOT, name);
		Transparency clear = picture.sprite().transparency();
		Matrix4fc turn = state.transformation().getMatrix();
		QuadCollection.Builder out = new QuadCollection.Builder();
		for (Faccia f : faces) {
			Vector3fc[] at = new Vector3fc[4];
			long[] uv = new long[4];
			for (int k = 0; k < 4; k++) {
				// the turns of a blockstate go round the middle of the block
				at[k] = turn.transformPosition(new Vector3f(f.corners[3 * k] - 0.5f, f.corners[3 * k + 1] - 0.5f, f.corners[3 * k + 2] - 0.5f)).add(0.5f, 0.5f, 0.5f);
				uv[k] = UVPair.pack(picture.sprite().getU(f.places[2 * k]), picture.sprite().getV(f.places[2 * k + 1]));
			}
			out.addUnculledFace(new BakedQuad(at[0], at[1], at[2], at[3], uv[0], uv[1], uv[2], uv[3], side(at), BakedQuad.MaterialInfo.of(picture, clear, -1, null, f.light)));
		}
		return out.build();
	}

	/** The side of the block a face looks towards the most: the game shades it by that. */
	static Direction side(Vector3fc[] at) {
		Vector3f n = at[2].sub(at[0], new Vector3f()).cross(at[3].sub(at[1], new Vector3f()));
		return n.lengthSquared() < 1e-12f ? Direction.UP : Direction.getApproximateNearest(n.x, n.y, n.z);
	}
}
