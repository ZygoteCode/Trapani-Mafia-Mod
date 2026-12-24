package it.trapanimafia.events.client;

import com.mojang.blaze3d.vertex.PoseStack;
import it.trapanimafia.client.mesh.Mezzo;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.events.corrieri.CorriereEntity;
import net.minecraft.client.animation.KeyframeAnimation;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.phys.AABB;

import java.util.function.Function;

/**
 * Draws the van of a courier ({@link CorriereModels}, tools/gen_mezzi.py) in the colours of its firm: the side door slides back along the rail when it has stopped and shut again before it leaves; the clip «aperto» is played to
 * the end, and backwards to shut it.
 */
public final class CorriereRenderer extends EntityRenderer<CorriereEntity, Mezzo.Stato> {
	static final ModelLayerLocation LAYER = new ModelLayerLocation(TrapaniIds.id("furgone_corriere"), "main");
	/** Where the clip «aperto» has the door open and still, in seconds. */
	private static final float OPEN = 1.15f, SWING = 1.15f;

	private final Mezzo<Mezzo.Stato> model;

	public CorriereRenderer(EntityRendererProvider.Context context) {
		super(context);
		model = new Mezzo<>(context, LAYER, "furgone_corriere", CorriereRenderer::moto, TrapaniIds.id("textures/entity/corrieri/furgone_corriere_0.png"), TrapaniIds.id("textures/entity/corrieri/furgone_corriere_1.png"),
				TrapaniIds.id("textures/entity/corrieri/furgone_corriere_2.png"), TrapaniIds.id("textures/entity/corrieri/furgone_corriere_3.png"));
		shadowRadius = 1.4f;
	}

	private static Mezzo.Moto<Mezzo.Stato> moto(ModelPart root) {
		KeyframeAnimation shut = CorriereModels.CORRIERE_CHIUSO.bake(root), opening = CorriereModels.CORRIERE_APERTO.bake(root);
		Function<String, ModelPart> parts = root.createPartLookup();
		ModelPart driver = parts.apply("driver"), mate = parts.apply("compagno");
		return state -> {
			if (state.open) {
				opening.apply((long) (Math.min(OPEN, state.since) * 1000), 1f);
			} else if (state.since < 1f) {
				opening.apply((long) (Math.max(0f, SWING * (1f - state.since)) * 1000), 1f);
			} else {
				shut.apply(0L, 1f);
			}
			// while the door is open who came with the van is about, not in the cab
			for (ModelPart who : new ModelPart[] {driver, mate}) {
				if (who != null) {
					who.visible = !state.open;
				}
			}
		};
	}

	@Override
	public Mezzo.Stato createRenderState() {
		return new Mezzo.Stato();
	}

	@Override
	public void extractRenderState(CorriereEntity van, Mezzo.Stato state, float partial) {
		super.extractRenderState(van, state, partial);
		state.leggi(van, partial, model);
		state.open = van.open();
		state.since = van.sinceChange(partial);
		state.livery = van.firm();
	}

	@Override
	public void submit(Mezzo.Stato state, PoseStack pose, SubmitNodeCollector nodes, CameraRenderState camera) {
		model.disegna(state, pose, nodes);
		super.submit(state, pose, nodes, camera);
	}

	/** Five metres of van go well beyond the box of the entity. */
	@Override
	protected AABB getBoundingBoxForCulling(CorriereEntity van, float partial) {
		return super.getBoundingBoxForCulling(van, partial).inflate(3.5, 0.5, 3.5);
	}
}
