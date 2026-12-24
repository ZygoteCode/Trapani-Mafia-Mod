package it.trapanimafia.civic.client;

import com.mojang.blaze3d.vertex.PoseStack;
import it.trapanimafia.civic.lavori.MezzoLavoriEntity;
import it.trapanimafia.client.mesh.Mezzo;
import it.trapanimafia.core.TrapaniIds;
import net.minecraft.client.animation.AnimationDefinition;
import net.minecraft.client.animation.KeyframeAnimation;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.phys.AABB;

import java.util.function.Function;

/** Draws the excavator or the roller of the road works ({@link MezziLavoriModels}, tools/gen_mezzi.py) and plays its work in the hours of the men. */
public final class MezzoLavoriRenderer extends EntityRenderer<MezzoLavoriEntity, MezzoLavoriRenderer.State> {
	static final ModelLayerLocation DIGGER = new ModelLayerLocation(TrapaniIds.id("escavatore"), "main"), ROLLER = new ModelLayerLocation(TrapaniIds.id("rullo_compressore"), "main");

	public static final class State extends Mezzo.Stato {
		boolean roller;
		/** Milliseconds of work, or -1 when the machine stands still. */
		long work;
	}

	private final Mezzo<State> digger, roller;

	public MezzoLavoriRenderer(EntityRendererProvider.Context context) {
		super(context);
		digger = new Mezzo<>(context, DIGGER, "escavatore", moto(MezziLavoriModels.ESCAVATORE_SCAVA), TrapaniIds.id("textures/entity/lavori/escavatore.png"));
		roller = new Mezzo<>(context, ROLLER, "rullo", moto(MezziLavoriModels.RULLO_RULLA), TrapaniIds.id("textures/entity/lavori/rullo.png"));
		shadowRadius = 1.1f;
	}

	/** Still, it stands as at the first moment of its work. */
	private static Function<ModelPart, Mezzo.Moto<State>> moto(AnimationDefinition clip) {
		return root -> {
			KeyframeAnimation work = clip.bake(root);
			return state -> work.apply(Math.max(0, state.work), 1f);
		};
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(MezzoLavoriEntity machine, State state, float partial) {
		super.extractRenderState(machine, state, partial);
		state.roller = machine.roller();
		state.leggi(machine, partial, state.roller ? roller : digger);
		state.work = machine.working() ? (long) ((machine.tickCount + partial) * 50) : -1;
	}

	@Override
	public void submit(State state, PoseStack pose, SubmitNodeCollector nodes, CameraRenderState camera) {
		(state.roller ? roller : digger).disegna(state, pose, nodes);
		super.submit(state, pose, nodes, camera);
	}

	/** The arm reaches out three metres, the roller goes four ahead. */
	@Override
	protected AABB getBoundingBoxForCulling(MezzoLavoriEntity machine, float partial) {
		return super.getBoundingBoxForCulling(machine, partial).inflate(5, 1.5, 5);
	}
}
