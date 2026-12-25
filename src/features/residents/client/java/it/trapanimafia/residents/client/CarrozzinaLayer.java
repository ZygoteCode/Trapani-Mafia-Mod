package it.trapanimafia.residents.client;

import com.mojang.blaze3d.vertex.PoseStack;
import it.trapanimafia.client.mesh.MeshParts;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.residents.model.Carrozzine;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;

import java.util.function.Function;

/** The wheelchair under who sits in it (tools/gen_carrozzina.py), its wheels turning with the road (phase 19 [UL-39]). */
final class CarrozzinaLayer extends RenderLayer<CittadinoRenderState, CittadinoModel> {
	/** How much lower than on their feet one is in it, in blocks; and how far it is under the body, which is lowered with it. */
	static final float GIU = 0.21f;
	private static final float RUOTA = 6.6f / 16, ROTELLA = 1.6f / 16;

	private static final class Sedia extends EntityModel<CittadinoRenderState> {
		private final ModelPart[] big, small;

		Sedia(ModelPart root) {
			super(root);
			Function<String, ModelPart> parts = root.createPartLookup();
			big = new ModelPart[] {parts.apply("ruota_dx"), parts.apply("ruota_sx")};
			small = new ModelPart[] {parts.apply("rotella_dx"), parts.apply("rotella_sx")};
		}

		@Override
		public void setupAnim(CittadinoRenderState state) {
			super.setupAnim(state);
			for (ModelPart w : big) {
				if (w != null) {
					w.xRot = state.strada / RUOTA;
				}
			}
			for (ModelPart w : small) {
				if (w != null) {
					w.xRot = state.strada / ROTELLA;
				}
			}
		}
	}

	private final Sedia sedia;
	private final Identifier[] skins = new Identifier[Carrozzine.COLORI];

	CarrozzinaLayer(RenderLayerParent<CittadinoRenderState, CittadinoModel> parent, EntityRendererProvider.Context context) {
		super(parent);
		ModelPart root = MeshParts.carica(context.getResourceManager(), TrapaniIds.id("carrozzina"));
		sedia = root == null ? null : new Sedia(root);
		for (int k = 0; k < skins.length; k++) {
			skins[k] = TrapaniIds.id("textures/entity/carrozzina/carrozzina_" + k + ".png");
		}
	}

	@Override
	public void submit(PoseStack pose, SubmitNodeCollector nodes, int light, CittadinoRenderState state, float yRot, float xRot) {
		if (sedia == null || state.sedia < 0) {
			return;
		}
		pose.pushPose();
		pose.translate(0, -GIU, -0.12); // the ground is where it was, the back of the chair behind the back
		nodes.submitModel(sedia, state, pose, skins[Math.floorMod(state.sedia, skins.length)], light, OverlayTexture.NO_OVERLAY, state.outlineColor);
		pose.popPose();
	}
}
