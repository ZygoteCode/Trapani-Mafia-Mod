package it.trapanimafia.client.mesh;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.TrapaniIds;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;

import java.util.function.Function;

/**
 * A vehicle that nobody drives but the city, as one draws it: near, the model made of free faces (tools/gen_mezzi.py) with its glass apart and its lamps lit in the evening; from afar, or when that is not there, the one made of
 * boxes. The clips are the same for both, since their bones are.
 */
public final class Mezzo<S extends Mezzo.Stato> {
	/** From how far the model of boxes is enough, in blocks (phase 32 [NC3-205]). */
	public static final double LONTANO = 48;

	/** What a frame knows of it. */
	public static class Stato extends EntityRenderState {
		/** Its doors, its lifter or its valve are at work; for how long, in seconds; how long it has been there. */
		public boolean open;
		public float since, age;
		public float yRot;
		/** Which of its liveries. */
		public int livery;
		boolean far, lamps;
		double road;
		float steer;
		float[] lies;

		/** What is the same for all: where it looks, how its wheels are, whether it is evening. */
		public void leggi(Entity e, float partial, Mezzo<?> kind) {
			yRot = e.getYRot(partial);
			age = (e.tickCount + partial) / 20f;
			Rullata r = Rullata.di(e, kind.passo());
			road = r.strada(partial);
			steer = r.sterzata(partial);
			lies = Assetto.di(e, Math.max(0.6, kind.passo() / 2), e.getBbWidth() * 0.4).ora(partial);
			far = distanceToCameraSq > LONTANO * LONTANO;
			double hour = CityCalendar.hour(e.level().getOverworldClockTime());
			lamps = hour < 6.8 || hour >= 18.2 || e.level().isRaining();
		}
	}

	/** What moves on it besides the wheels. */
	@FunctionalInterface
	public interface Moto<S> {
		void posa(S state);
	}

	private static final class Modello<S extends Stato> extends EntityModel<S> {
		private final Moto<S> moto;
		private final Ruote wheels;
		private final Passata pass;
		private final Passata.Ossa bones;

		Modello(ModelPart root, Moto<S> moto, Ruote wheels, Passata pass, Passata.Ossa bones) {
			super(root);
			this.moto = moto;
			this.wheels = wheels;
			this.pass = pass;
			this.bones = bones;
		}

		@Override
		public void setupAnim(S state) {
			super.setupAnim(state);
			wheels.gira(state.road, state.steer);
			moto.posa(state);
			pass.apply(bones);
		}
	}

	private final Modello<S> body, glass, boxes;
	private final Identifier[] skins, boxSkins;
	private final Identifier lamps;

	/**
	 * @param layer    the model of boxes
	 * @param mesh     the name of the one of free faces: meshes/mesh.json, textures/entity/mezzi/mesh_k.png and mesh_luci.png
	 * @param moto     given the bones, what moves them
	 * @param boxSkins the sheets of the model of boxes, as many as the liveries
	 */
	public Mezzo(EntityRendererProvider.Context context, ModelLayerLocation layer, String mesh, Function<ModelPart, Moto<S>> moto, Identifier... boxSkins) {
		this.boxSkins = boxSkins;
		ModelPart simple = context.bakeLayer(layer);
		boxes = new Modello<>(simple, moto.apply(simple), new Ruote(simple), Passata.TUTTO, new Passata.Ossa(simple));
		ModelPart root = MeshParts.carica(context.getResourceManager(), TrapaniIds.id(mesh));
		skins = new Identifier[boxSkins.length];
		for (int k = 0; k < skins.length; k++) {
			skins[k] = TrapaniIds.id("textures/entity/mezzi/" + mesh + "_" + k + ".png");
		}
		lamps = TrapaniIds.id("textures/entity/mezzi/" + mesh + "_luci.png");
		if (root == null) {
			body = glass = null;
			return;
		}
		Ruote wheels = new Ruote(root);
		Passata.Ossa bones = new Passata.Ossa(root);
		Moto<S> move = moto.apply(root);
		body = new Modello<>(root, move, wheels, Passata.CORPO, bones);
		glass = bones.vetri() ? new Modello<>(root, move, wheels, Passata.VETRI, bones) : null;
	}

	/** How far its axles are from each other, in blocks. */
	public float passo() {
		return (body != null ? body : boxes).wheels.passo();
	}

	/** Draws it where the pose is, turned as its state says. */
	public void disegna(S state, PoseStack pose, SubmitNodeCollector nodes) {
		pose.pushPose();
		pose.rotateDegrees(Axis.YP, 180 - state.yRot);
		Assetto.inclina(pose, state.lies); // the nose up where the street climbs
		pose.scale(-1, -1, 1);
		pose.translate(0, -1.501, 0);
		int k = Math.floorMod(state.livery, skins.length);
		if (body == null || state.far) {
			nodes.submitModel(boxes, state, pose, boxSkins[k], state.lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor);
		} else {
			nodes.submitModel(body, state, pose, skins[k], state.lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor);
			if (glass != null) {
				nodes.submitModel(glass, state, pose, RenderTypes.entityTranslucent(skins[k]), state.lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor);
			}
			if (state.lamps) {
				nodes.order(1).submitModel(body, state, pose, RenderTypes.eyes(lamps), state.lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor);
			}
		}
		pose.popPose();
	}
}
