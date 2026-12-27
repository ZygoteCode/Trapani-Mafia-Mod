package it.trapanimafia.events.client;

import com.mojang.blaze3d.vertex.PoseStack;
import it.trapanimafia.client.mesh.Mezzo;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.events.traslochi.FurgoneEntity;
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
 * Draws the removal van, and the one of the penitentiary police that has the same frame ({@link TraslochiModels}, tools/gen_mezzi.py): the back doors swing open in a second when it has parked and close again before it leaves; the clip «aperto» is played up to the moment the doors rest
 * against the corners, and backwards to close them.
 */
public final class FurgoneRenderer extends EntityRenderer<FurgoneEntity, FurgoneRenderer.Stato> {
	public static final ModelLayerLocation LAYER = new ModelLayerLocation(TrapaniIds.id("furgone_traslochi"), "main");
	/** Where the clip «aperto» has the doors open and still, in seconds; it loops after 1.5. */
	private static final float OPEN = 1.4f, SWING = 0.9f;

	/** What a frame knows of it: also which of the two it is. */
	public static final class Stato extends Mezzo.Stato {
		boolean traduzioni;
	}

	private final Mezzo<Stato> model, police;

	public FurgoneRenderer(EntityRendererProvider.Context context) {
		super(context);
		model = new Mezzo<>(context, LAYER, "furgone_traslochi", FurgoneRenderer::moto, TrapaniIds.id("textures/entity/traslochi/furgone_traslochi.png"));
		police = new Mezzo<>(context, LAYER, "furgone_traduzioni", FurgoneRenderer::moto, TrapaniIds.id("textures/entity/traslochi/furgone_traduzioni.png"));
		shadowRadius = 1.4f;
	}

	private static Mezzo.Moto<Stato> moto(ModelPart root) {
		KeyframeAnimation shut = TraslochiModels.FURGONE_CHIUSO.bake(root), opening = TraslochiModels.FURGONE_APERTO.bake(root);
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

	/** For a van that only stands there: its back doors open, nobody in the cab (phase 30 [DD-14]). */
	public static <S extends Mezzo.Stato> Mezzo.Moto<S> aperto(ModelPart root) {
		KeyframeAnimation opening = TraslochiModels.FURGONE_APERTO.bake(root);
		Function<String, ModelPart> parts = root.createPartLookup();
		ModelPart[] crew = {parts.apply("driver"), parts.apply("compagno")};
		return state -> {
			opening.apply((long) (OPEN * 1000), 1f);
			for (ModelPart who : crew) {
				if (who != null) {
					who.visible = false;
				}
			}
		};
	}

	@Override
	public Stato createRenderState() {
		return new Stato();
	}

	@Override
	public void extractRenderState(FurgoneEntity van, Stato state, float partial) {
		super.extractRenderState(van, state, partial);
		state.traduzioni = van.traduzioni();
		state.leggi(van, partial, state.traduzioni ? police : model);
		state.open = van.open();
		state.since = van.sinceChange(partial);
	}

	@Override
	public void submit(Stato state, PoseStack pose, SubmitNodeCollector nodes, CameraRenderState camera) {
		(state.traduzioni ? police : model).disegna(state, pose, nodes);
		super.submit(state, pose, nodes, camera);
	}

	/** Six metres of van go well beyond the box of the entity. */
	@Override
	protected AABB getBoundingBoxForCulling(FurgoneEntity van, float partial) {
		return super.getBoundingBoxForCulling(van, partial).inflate(3.5, 0.5, 3.5);
	}
}
