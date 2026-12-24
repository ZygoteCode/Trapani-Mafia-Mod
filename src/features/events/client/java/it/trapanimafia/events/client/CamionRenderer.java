package it.trapanimafia.events.client;

import com.mojang.blaze3d.vertex.PoseStack;
import it.trapanimafia.client.mesh.Mezzo;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.events.porto.CamionEntity;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.phys.AABB;

/**
 * Draws a lorry of the port ({@link PortoModels}, tools/gen_mezzi.py) with the curtains of its colour.
 */
public final class CamionRenderer extends EntityRenderer<CamionEntity, Mezzo.Stato> {
	static final ModelLayerLocation LAYER = new ModelLayerLocation(TrapaniIds.id("camion"), "main");
	private final Mezzo<Mezzo.Stato> model;

	public CamionRenderer(EntityRendererProvider.Context context) {
		super(context);
		model = new Mezzo<>(context, LAYER, "camion_porto", root -> state -> {
		}, TrapaniIds.id("textures/entity/porto/camion_0.png"), TrapaniIds.id("textures/entity/porto/camion_1.png"), TrapaniIds.id("textures/entity/porto/camion_2.png"));
		shadowRadius = 1.4f;
	}

	@Override
	public Mezzo.Stato createRenderState() {
		return new Mezzo.Stato();
	}

	@Override
	public void extractRenderState(CamionEntity truck, Mezzo.Stato state, float partial) {
		super.extractRenderState(truck, state, partial);
		state.leggi(truck, partial, model);
		state.livery = truck.firm();
	}

	@Override
	public void submit(Mezzo.Stato state, PoseStack pose, SubmitNodeCollector nodes, CameraRenderState camera) {
		model.disegna(state, pose, nodes);
		super.submit(state, pose, nodes, camera);
	}

	/** Fourteen metres of lorry go well beyond the box of the entity. */
	@Override
	protected AABB getBoundingBoxForCulling(CamionEntity truck, float partial) {
		return super.getBoundingBoxForCulling(truck, partial).inflate(9, 1.5, 9);
	}
}
