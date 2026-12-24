package it.trapanimafia.vehicles.client;

import com.mojang.blaze3d.vertex.PoseStack;
import it.trapanimafia.client.mesh.Mezzo;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.vehicles.CarroAttrezziEntity;
import net.minecraft.client.animation.KeyframeAnimation;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.phys.AABB;

/**
 * Draws the tow truck ({@link SoccorsoModels}, tools/gen_mezzi.py): the amber bar always flashing, the bed that slides back and goes down when it is to load (the clip «inclina» played up to where the bed rests on the road) and
 * comes up again backwards.
 */
public final class CarroAttrezziRenderer extends EntityRenderer<CarroAttrezziEntity, Mezzo.Stato> {
	static final ModelLayerLocation LAYER = new ModelLayerLocation(TrapaniIds.id("carro_attrezzi"), "main");
	/** Where «inclina» has the bed down and still, in seconds. */
	private static final float DOWN = 1.45f;

	private static Mezzo.Moto<Mezzo.Stato> moto(ModelPart root) {
		KeyframeAnimation flash = SoccorsoModels.CARRO_VIAGGIO.bake(root), tilt = SoccorsoModels.CARRO_INCLINA.bake(root);
		return state -> {
			flash.apply((long) (state.age * 1000), 1f);
			if (state.open) {
				tilt.apply((long) (Math.min(DOWN, state.since) * 1000), 1f);
			} else if (state.since < DOWN) {
				tilt.apply((long) (Math.max(0f, DOWN - state.since) * 1000), 1f);
			}
		};
	}

	private final Mezzo<Mezzo.Stato> model;

	public CarroAttrezziRenderer(EntityRendererProvider.Context context) {
		super(context);
		model = new Mezzo<>(context, LAYER, "carro_attrezzi", CarroAttrezziRenderer::moto, TrapaniIds.id("textures/entity/soccorso/carro_attrezzi.png"));
		shadowRadius = 1.4f;
	}

	@Override
	public Mezzo.Stato createRenderState() {
		return new Mezzo.Stato();
	}

	@Override
	public void extractRenderState(CarroAttrezziEntity truck, Mezzo.Stato state, float partial) {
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
	protected AABB getBoundingBoxForCulling(CarroAttrezziEntity truck, float partial) {
		return super.getBoundingBoxForCulling(truck, partial).inflate(3.5, 0.5, 3.5);
	}
}
