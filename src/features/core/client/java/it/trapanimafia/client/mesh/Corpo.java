package it.trapanimafia.client.mesh;

import com.mojang.blaze3d.vertex.PoseStack;
import it.trapanimafia.core.TrapaniIds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.LightCoordsUtil;

import java.util.function.Function;

/**
 * What is drawn without an entity that carries it, or by a renderer of its own: ships, trains, aircraft, the boats of the regatta (phase 15 [NC3-211, NC3-237], phase 26 [NC3-210]). The model made of free faces when it is there,
 * that of boxes otherwise; the glass and the discs of what spins in a pass by themselves.
 *
 * @param <S> what a frame knows of it: it is given back to what moves it when it is drawn, so that two of the same kind do not take each other's pose
 */
public final class Corpo<S> {
	private final class Parte extends Model<S> {
		private final Mezzo.Moto<S> moto;
		private final Passata pass;
		private final Passata.Ossa bones;

		Parte(ModelPart root, Mezzo.Moto<S> moto, Passata pass, Passata.Ossa bones) {
			super(root, RenderTypes::entityCutout);
			this.moto = moto;
			this.pass = pass;
			this.bones = bones;
		}

		@Override
		public void setupAnim(S state) {
			super.setupAnim(state);
			moto.posa(state);
			pass.apply(bones);
		}
	}

	private final Parte body, glass, all;
	private final Identifier[] skins;
	private final Identifier lamps;

	/**
	 * @param boxes    the model of boxes; mesh the name of that of free faces (textures/entity/mezzi/mesh_k.png and mesh_luci.png)
	 * @param boxLamps the lamps of the model of boxes, or null when it has none
	 * @param boxSkins its sheets, as many as the liveries
	 */
	public Corpo(Minecraft mc, ModelLayerLocation boxes, String mesh, Function<ModelPart, Mezzo.Moto<S>> moto, Identifier boxLamps, Identifier... boxSkins) {
		this(MeshParts.carica(mc.getResourceManager(), TrapaniIds.id(mesh)), () -> mc.getEntityModels().bakeLayer(boxes), mesh, moto, boxLamps, boxSkins);
	}

	public Corpo(ModelPart found, java.util.function.Supplier<ModelPart> boxes, String mesh, Function<ModelPart, Mezzo.Moto<S>> moto, Identifier boxLamps, Identifier... boxSkins) {
		ModelPart root = found != null ? found : boxes.get();
		Mezzo.Moto<S> move = moto.apply(root);
		Passata.Ossa bones = new Passata.Ossa(root);
		all = new Parte(root, move, Passata.TUTTO, bones);
		if (found == null) {
			body = glass = null;
			skins = boxSkins;
			lamps = boxLamps;
			return;
		}
		body = new Parte(root, move, Passata.CORPO, bones);
		glass = bones.vetri() ? new Parte(root, move, Passata.VETRI, bones) : null;
		skins = new Identifier[boxSkins.length];
		for (int k = 0; k < skins.length; k++) {
			skins[k] = TrapaniIds.id("textures/entity/mezzi/" + mesh + "_" + k + ".png");
		}
		lamps = TrapaniIds.id("textures/entity/mezzi/" + mesh + "_luci.png");
	}

	/** Draws it where the pose is; alpha is less than one when it is lost in the haze, and then all of it is seen through. */
	public void disegna(S state, int livery, PoseStack pose, SubmitNodeCollector nodes, int light, float alpha) {
		Identifier skin = skins[Math.floorMod(livery, skins.length)];
		int colour = ARGB.color(Math.clamp((int) (255 * alpha), 0, 255), 0xFFFFFF);
		if (body == null || alpha < 0.99f) {
			manda(all, state, pose, nodes, RenderTypes.entityTranslucent(skin), light, colour);
			return;
		}
		manda(body, state, pose, nodes, RenderTypes.entityCutout(skin), light, colour);
		if (glass != null) {
			manda(glass, state, pose, nodes, RenderTypes.entityTranslucent(skin), light, colour);
		}
	}

	/** Its lamps, that shine by themselves: fainter with alpha. */
	public void luci(S state, PoseStack pose, SubmitNodeCollector nodes, float alpha) {
		if (lamps != null) {
			int dim = Math.clamp((int) (255 * alpha), 0, 255);
			manda(body != null ? body : all, state, pose, nodes, RenderTypes.eyes(lamps), LightCoordsUtil.FULL_BRIGHT, ARGB.color(255, dim, dim, dim));
		}
	}

	private void manda(Parte part, S state, PoseStack pose, SubmitNodeCollector nodes, RenderType type, int light, int colour) {
		nodes.submitModel(part, state, pose, type, light, OverlayTexture.NO_OVERLAY, colour, null, 0);
	}

	/** For what does not move by itself. */
	public static <S> Function<ModelPart, Mezzo.Moto<S>> fermo() {
		return root -> state -> {
		};
	}
}
