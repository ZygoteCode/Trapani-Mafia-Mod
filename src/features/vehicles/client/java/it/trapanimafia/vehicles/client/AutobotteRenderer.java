package it.trapanimafia.vehicles.client;

import com.mojang.blaze3d.vertex.PoseStack;
import it.trapanimafia.client.mesh.Mezzo;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.vehicles.AutobotteEntity;
import net.minecraft.client.animation.KeyframeAnimation;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.phys.AABB;

/**
 * Draws the water tanker of the Protezione civile ({@link AutobotteModels}, tools/gen_mezzi.py): the amber beacon always turning, the hose swinging and the water running from it while the valve is open (the clip «eroga»).
 */
public final class AutobotteRenderer extends EntityRenderer<AutobotteEntity, Mezzo.Stato> {
	static final ModelLayerLocation LAYER = new ModelLayerLocation(TrapaniIds.id("autobotte"), "main");
	private static Mezzo.Moto<Mezzo.Stato> moto(ModelPart root) {
		KeyframeAnimation still = AutobotteModels.AUTOBOTTE_FERMO.bake(root), running = AutobotteModels.AUTOBOTTE_EROGA.bake(root);
		return state -> (state.open ? running : still).apply((long) (state.age * 1000), 1f);
	}

	private final Mezzo<Mezzo.Stato> model;

	public AutobotteRenderer(EntityRendererProvider.Context context) {
		super(context);
		model = new Mezzo<>(context, LAYER, "autobotte", AutobotteRenderer::moto, TrapaniIds.id("textures/entity/acqua/autobotte.png"));
		shadowRadius = 1.4f;
	}

	@Override
	public Mezzo.Stato createRenderState() {
		return new Mezzo.Stato();
	}

	@Override
	public void extractRenderState(AutobotteEntity truck, Mezzo.Stato state, float partial) {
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
	protected AABB getBoundingBoxForCulling(AutobotteEntity truck, float partial) {
		return super.getBoundingBoxForCulling(truck, partial).inflate(3.5, 0.5, 3.5);
	}
}
