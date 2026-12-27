package it.trapanimafia.armi.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import it.trapanimafia.armi.SelvaticoEntity;
import it.trapanimafia.client.mesh.MeshParts;
import it.trapanimafia.core.TrapaniIds;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.AABB;

import java.util.HashMap;
import java.util.Map;

/** Draws the animals of the country: their faces are read once, as large as they are in the game. */
public final class SelvaticoRenderer extends EntityRenderer<SelvaticoEntity, SelvaticoStato> {
	static final String[] BIRDS = {"colombaccio", "quaglia", "merlo", "tordo", "beccaccia", "gazza", "coturnice", "gheppio", "poiana", "pellegrino", "barbagianni", "upupa", "cardellino", "pettirosso"}, FURS = {"pastore", "coniglio", "volpe", "cinghiale", "lepre_italica", "riccio", "istrice", "cirneco"};
	private final Map<String, SelvaticoModel> models = new HashMap<>();
	private final Map<String, Identifier> sheets = new HashMap<>();

	public SelvaticoRenderer(EntityRendererProvider.Context context) {
		super(context);
		for (String[] some : new String[][] {BIRDS, FURS}) {
			for (String id : some) {
				ModelPart root = MeshParts.carica(context.getResourceManager(), TrapaniIds.id("selvatici/" + id));
				if (root != null) {
					models.put(id, new SelvaticoModel(root, id, some == BIRDS));
					sheets.put(id, TrapaniIds.id("textures/entity/selvatici/" + id + ".png"));
				}
			}
		}
		shadowRadius = 0.16f;
	}

	@Override
	public SelvaticoStato createRenderState() {
		return new SelvaticoStato();
	}

	@Override
	public void extractRenderState(SelvaticoEntity e, SelvaticoStato s, float partial) {
		super.extractRenderState(e, s, partial);
		s.id = e.id();
		s.uccello = e.uccello();
		s.atto = e.atto();
		s.prima = e.prima();
		s.passaggio = e.passaggio(partial);
		s.tempo = e.tickCount + partial + e.getId() * 37 % 400;
		s.passi = e.passi(partial);
		s.andatura = e.andatura(partial);
		s.inclina = s.atto.aria() ? e.inclina(partial) : 0;
		s.giro = e.getYRot(partial);
	}

	@Override
	public void submit(SelvaticoStato s, PoseStack pose, SubmitNodeCollector nodes, CameraRenderState camera) {
		SelvaticoModel model = models.get(s.id);
		if (model != null) {
			pose.pushPose();
			pose.rotateDegrees(Axis.YP, 180 - s.giro);
			if (s.inclina != 0) {
				pose.translate(0, 0.2, 0);
				pose.rotateDegrees(Axis.ZP, -s.inclina);
				pose.translate(0, -0.2, 0);
			}
			pose.scale(-1, -1, 1);
			pose.translate(0, -1.501, 0);
			nodes.submitModel(model, s, pose, sheets.get(s.id), s.lightCoords, OverlayTexture.NO_OVERLAY, s.outlineColor);
			pose.popPose();
		}
		super.submit(s, pose, nodes, camera);
	}

	/** The wings and the tails go beyond the box. */
	@Override
	protected AABB getBoundingBoxForCulling(SelvaticoEntity e, float partial) {
		return super.getBoundingBoxForCulling(e, partial).inflate(0.8, 0.5, 0.8);
	}
}
