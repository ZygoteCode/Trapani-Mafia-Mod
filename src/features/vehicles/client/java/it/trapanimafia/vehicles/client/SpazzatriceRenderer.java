package it.trapanimafia.vehicles.client;

import com.mojang.blaze3d.vertex.PoseStack;
import it.trapanimafia.client.mesh.Mezzo;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.vehicles.SpazzatriceEntity;
import net.minecraft.client.animation.KeyframeAnimation;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.phys.AABB;

/**
 * Draws the street sweeper ({@link SpazzatriceModels}, tools/gen_mezzi.py): the brushes turning, the beacon turning and the water spraying (the clip «spazza»), always while it is about.
 */
public final class SpazzatriceRenderer extends EntityRenderer<SpazzatriceEntity, Mezzo.Stato> {
	static final ModelLayerLocation LAYER = new ModelLayerLocation(TrapaniIds.id("spazzatrice"), "main");
	private static Mezzo.Moto<Mezzo.Stato> moto(ModelPart root) {
		KeyframeAnimation sweep = SpazzatriceModels.SPAZZATRICE_SPAZZA.bake(root);
		return state -> sweep.apply((long) (state.age * 1000), 1f);
	}

	private final Mezzo<Mezzo.Stato> model;

	public SpazzatriceRenderer(EntityRendererProvider.Context context) {
		super(context);
		model = new Mezzo<>(context, LAYER, "spazzatrice", SpazzatriceRenderer::moto, TrapaniIds.id("textures/entity/pulizia/spazzatrice.png"));
		shadowRadius = 0.9f;
	}

	@Override
	public Mezzo.Stato createRenderState() {
		return new Mezzo.Stato();
	}

	@Override
	public void extractRenderState(SpazzatriceEntity truck, Mezzo.Stato state, float partial) {
		super.extractRenderState(truck, state, partial);
		state.leggi(truck, partial, model);
		state.open = truck.open();
		state.since = truck.sinceChange(partial);
	}

	@Override
	public void submit(Mezzo.Stato state, PoseStack pose, SubmitNodeCollector nodes, CameraRenderState camera) {
		model.disegna(state, pose, nodes);
		super.submit(state, pose, nodes, camera);
	}

	@Override
	protected AABB getBoundingBoxForCulling(SpazzatriceEntity truck, float partial) {
		return super.getBoundingBoxForCulling(truck, partial).inflate(3.5, 0.5, 3.5);
	}
}
