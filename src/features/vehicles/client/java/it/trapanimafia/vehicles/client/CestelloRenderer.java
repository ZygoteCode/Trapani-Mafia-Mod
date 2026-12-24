package it.trapanimafia.vehicles.client;

import com.mojang.blaze3d.vertex.PoseStack;
import it.trapanimafia.client.mesh.Mezzo;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.vehicles.CestelloEntity;
import net.minecraft.client.animation.KeyframeAnimation;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.phys.AABB;

/**
 * Draws the truck of the electricians, and that of who looks after the trees ({@link CestelloModels}, tools/gen_mezzi.py): the beacon always turning, the boom that unfolds up to the lamp once it is up (the clip «sale», played
 * once and held at its end).
 */
public final class CestelloRenderer extends EntityRenderer<CestelloEntity, Mezzo.Stato> {
	static final ModelLayerLocation LAYER = new ModelLayerLocation(TrapaniIds.id("cestello"), "main");
	private static Mezzo.Moto<Mezzo.Stato> moto(ModelPart root) {
		KeyframeAnimation still = CestelloModels.CESTELLO_FERMO.bake(root), up = CestelloModels.CESTELLO_SALE.bake(root);
		return state -> {
			if (state.open) {
				up.apply((long) (Math.min(state.since, 5.9f) * 1000), 1f); // once, held at the lamp
			} else {
				still.apply((long) (state.age * 1000), 1f);
			}
		};
	}

	private final Mezzo<Mezzo.Stato> model;

	public CestelloRenderer(EntityRendererProvider.Context context) {
		super(context);
		model = new Mezzo<>(context, LAYER, "cestello", CestelloRenderer::moto, TrapaniIds.id("textures/entity/luci/cestello.png"), TrapaniIds.id("textures/entity/luci/cestello_verde.png"));
		shadowRadius = 1.4f;
	}

	@Override
	public Mezzo.Stato createRenderState() {
		return new Mezzo.Stato();
	}

	@Override
	public void extractRenderState(CestelloEntity truck, Mezzo.Stato state, float partial) {
		super.extractRenderState(truck, state, partial);
		state.leggi(truck, partial, model);
		state.open = truck.open();
		state.since = truck.sinceChange(partial);
		state.livery = truck.green() ? 1 : 0;
	}

	@Override
	public void submit(Mezzo.Stato state, PoseStack pose, SubmitNodeCollector nodes, CameraRenderState camera) {
		model.disegna(state, pose, nodes);
		super.submit(state, pose, nodes, camera);
	}

	@Override
	protected AABB getBoundingBoxForCulling(CestelloEntity truck, float partial) {
		return super.getBoundingBoxForCulling(truck, partial).inflate(3.5, 0.5, 3.5);
	}
}
