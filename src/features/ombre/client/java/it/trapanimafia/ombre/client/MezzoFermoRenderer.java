package it.trapanimafia.ombre.client;

import com.mojang.blaze3d.vertex.PoseStack;
import it.trapanimafia.client.mesh.Mezzo;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.events.client.FurgoneRenderer;
import it.trapanimafia.ombre.MezzoFermoEntity;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.phys.AABB;

/** Draws the vans that have been parked (phase 30 [DD-14, DD-28]): the frame is that of the removals, their back doors stand open, there is nobody in the cab. */
final class MezzoFermoRenderer extends EntityRenderer<MezzoFermoEntity, MezzoFermoRenderer.Stato> {
	static final class Stato extends Mezzo.Stato {
		int quale;
	}

	private static final String[] QUALI = {"furgone_cinofili", "camper_prevenzione"};
	private final Mezzo<Stato>[] models;

	@SuppressWarnings("unchecked")
	MezzoFermoRenderer(EntityRendererProvider.Context context) {
		super(context);
		models = new Mezzo[QUALI.length];
		for (int k = 0; k < models.length; k++) {
			models[k] = new Mezzo<>(context, FurgoneRenderer.LAYER, QUALI[k], MezzoFermoRenderer::moto, TrapaniIds.id("textures/entity/traslochi/furgone_traduzioni.png"));
		}
		shadowRadius = 1.4f;
	}

	private static Mezzo.Moto<Stato> moto(ModelPart root) {
		return FurgoneRenderer.aperto(root);
	}

	@Override
	public Stato createRenderState() {
		return new Stato();
	}

	@Override
	public void extractRenderState(MezzoFermoEntity van, Stato state, float partial) {
		super.extractRenderState(van, state, partial);
		state.quale = Math.clamp(van.quale(), 0, models.length - 1);
		state.leggi(van, partial, models[state.quale]);
	}

	@Override
	public void submit(Stato state, PoseStack pose, SubmitNodeCollector nodes, CameraRenderState camera) {
		models[state.quale].disegna(state, pose, nodes);
		super.submit(state, pose, nodes, camera);
	}

	@Override
	protected AABB getBoundingBoxForCulling(MezzoFermoEntity van, float partial) {
		return super.getBoundingBoxForCulling(van, partial).inflate(3.5, 0.5, 3.5);
	}
}
