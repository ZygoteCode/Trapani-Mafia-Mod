package it.trapanimafia.vehicles.client;

import com.mojang.blaze3d.vertex.PoseStack;
import it.trapanimafia.client.mesh.Mezzo;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.vehicles.CompattatoreEntity;
import net.minecraft.client.animation.KeyframeAnimation;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.phys.AABB;

/**
 * Draws the garbage truck ({@link RifiutiModels}, tools/gen_mezzi.py): the amber bar always flashing, the lifter that takes a bin up over the hopper and brings it down again (the clip «svuota», played once from when the lifter
 * starts).
 */
public final class CompattatoreRenderer extends EntityRenderer<CompattatoreEntity, Mezzo.Stato> {
	static final ModelLayerLocation LAYER = new ModelLayerLocation(TrapaniIds.id("compattatore"), "main");
	/** How long the lifter takes, up and down, in seconds. */
	private static final float LIFT = 2.45f;

	private static Mezzo.Moto<Mezzo.Stato> moto(ModelPart root) {
		KeyframeAnimation flash = RifiutiModels.COMPATTATORE_VIAGGIO.bake(root), lift = RifiutiModels.COMPATTATORE_SVUOTA.bake(root);
		return state -> {
			flash.apply((long) (state.age * 1000), 1f);
			if (state.open && state.since < LIFT) {
				lift.apply((long) (state.since * 1000), 1f);
			}
		};
	}

	private final Mezzo<Mezzo.Stato> model;

	public CompattatoreRenderer(EntityRendererProvider.Context context) {
		super(context);
		model = new Mezzo<>(context, LAYER, "compattatore", CompattatoreRenderer::moto, TrapaniIds.id("textures/entity/rifiuti/compattatore.png"));
		shadowRadius = 1.4f;
	}

	@Override
	public Mezzo.Stato createRenderState() {
		return new Mezzo.Stato();
	}

	@Override
	public void extractRenderState(CompattatoreEntity truck, Mezzo.Stato state, float partial) {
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
	protected AABB getBoundingBoxForCulling(CompattatoreEntity truck, float partial) {
		return super.getBoundingBoxForCulling(truck, partial).inflate(3.5, 0.5, 3.5);
	}
}
