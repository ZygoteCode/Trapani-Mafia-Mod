package it.trapanimafia.arredi.client;

import com.mojang.blaze3d.vertex.PoseStack;
import it.trapanimafia.arredi.GozzoEntity;
import it.trapanimafia.client.mesh.MeshParts;
import it.trapanimafia.core.TrapaniIds;
import net.minecraft.client.gui.Font;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.AbstractBoatRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.BoatRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Unit;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;
import net.minecraft.world.phys.AABB;

import java.util.List;

/** Draws a gozzo with the paint of its kind: the hull of free faces with its planks and its ribs (tools/mezzi_acqua.py), or that of boxes ({@link GozzoModel}) when it is not there. */
final class GozzoRenderer extends AbstractBoatRenderer {
	/** The paint of the name, by the colour of the boat; how large a letter is, how long the name may be, in pixels of the boat; from how far it is read, in blocks. */
	private static final int[] INCHIOSTRO = {0xFF2F77B5, 0xFFF2F0E8, 0xFF2F7A55, 0xFF25598A};
	private static final float LETTERA = 0.44f;
	private static final double LONTANO = 40;

	private final EntityModel<BoatRenderState> model;
	private final Model.Simple water;
	private final ModelPart scafo;
	private final int ink;

	GozzoRenderer(EntityRendererProvider.Context context, String colour) {
		this(context, colour, MeshParts.carica(context.getResourceManager(), TrapaniIds.id("gozzo")));
	}

	private GozzoRenderer(EntityRendererProvider.Context context, String colour, ModelPart mesh) {
		super(context, TrapaniIds.id(mesh == null ? "textures/entity/gozzo_" + colour + ".png" : "textures/entity/mezzi/gozzo_" + List.of(GozzoEntity.COLOURS).indexOf(colour) + ".png"));
		ModelPart root = mesh == null ? context.bakeLayer(GozzoModel.LAYER) : mesh;
		model = new GozzoModel(root);
		scafo = root.getChild("scafo");
		ink = INCHIOSTRO[Math.floorMod(List.of(GozzoEntity.COLOURS).indexOf(colour), INCHIOSTRO.length)];
		water = new Model.Simple(context.bakeLayer(GozzoModel.WATER), texture -> RenderTypes.waterMask());
	}

	@Override
	protected EntityModel<BoatRenderState> model() {
		return model;
	}

	@Override
	public BoatRenderState createRenderState() {
		return new GozzoState();
	}

	@Override
	public void extractRenderState(AbstractBoat boat, BoatRenderState state, float partial) {
		super.extractRenderState(boat, state, partial);
		if (!(state instanceof GozzoState s) || !(boat instanceof GozzoEntity g)) {
			return;
		}
		s.segno = g.segno();
		String name = !g.hasCustomName() ? "" : g.getCustomName().getString().toUpperCase(java.util.Locale.ITALIAN);
		if (!name.equals(s.nome)) {
			s.nome = name;
			int n = name.codePointCount(0, name.length());
			s.lettere = new FormattedCharSequence[n];
			s.larghe = new int[n];
			s.larga = 0;
			int[] all = name.codePoints().toArray();
			for (int k = 0; k < n; k++) {
				String one = Character.toString(all[k]);
				s.lettere[k] = FormattedCharSequence.forward(one, net.minecraft.network.chat.Style.EMPTY);
				s.larghe[k] = getFont().width(one);
				s.larga += s.larghe[k];
			}
		}
	}

	/** The name on both sides of the bow, a letter at a time, so that it follows the planks. */
	private void nome(GozzoState s, PoseStack pose, SubmitNodeCollector collector, int light) {
		float size = (float) Math.min(LETTERA, (Fiancata.A - Fiancata.DA) / Math.max(1, s.larga));
		pose.pushPose();
		scafo.translateAndRotate(pose);
		for (int hand = -1; hand <= 1; hand += 2) {
			// it begins at the bow on one side, and ends there on the other
			double at = hand > 0 ? Fiancata.DA : Fiancata.DA + s.larga * size;
			for (int k = 0; k < s.lettere.length; k++) {
				double wide = s.larghe[k] * size, middle = at + hand * wide / 2;
				pose.pushPose();
				pose.scale(1 / 16f, 1 / 16f, 1 / 16f);
				pose.mulPose(Fiancata.lettera(middle, hand, size));
				collector.submitText(pose, -s.larghe[k] / 2f, -4, s.lettere[k], false, Font.DisplayMode.POLYGON_OFFSET, light, ink, 0, 0);
				pose.popPose();
				at += hand * wide;
			}
		}
		pose.popPose();
	}

	@Override
	protected void submitTypeAdditions(BoatRenderState state, PoseStack pose, SubmitNodeCollector collector, int light) {
		if (state instanceof GozzoState s && s.lettere.length > 0 && s.distanceToCameraSq < LONTANO * LONTANO) {
			nome(s, pose, collector, light);
		}
		if (!state.isUnderWater) {
			collector.submitModel(water, Unit.INSTANCE, pose, texture, light, OverlayTexture.NO_OVERLAY, state.outlineColor);
		}
	}

	/** The hull is longer than its square box. */
	@Override
	protected AABB getBoundingBoxForCulling(AbstractBoat boat, float partial) {
		return super.getBoundingBoxForCulling(boat, partial).inflate(2, 0.6, 2);
	}
}
