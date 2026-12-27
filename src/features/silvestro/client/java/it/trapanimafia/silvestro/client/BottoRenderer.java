package it.trapanimafia.silvestro.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.silvestro.Accensione.Stato;
import it.trapanimafia.silvestro.BottoEntity;
import it.trapanimafia.silvestro.Catalogo.Prodotto;
import it.trapanimafia.silvestro.SilvestroFeature;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/** One of them on the ground (phase 31 [CB-7, CB-8]): as it was in the hand, and black where it has burnt when it is over. What spins, spins. */
final class BottoRenderer extends EntityRenderer<BottoEntity, BottoRenderer.Quadro> {
	static final class Quadro extends EntityRenderState {
		final ItemStackRenderState item = new ItemStackRenderState();
		float yaw, turn, size;
		boolean ferma;
	}

	private final ItemModelResolver models;

	BottoRenderer(EntityRendererProvider.Context context) {
		super(context);
		models = context.getItemModelResolver();
		shadowRadius = 0.16f;
	}

	@Override
	public Quadro createRenderState() {
		return new Quadro();
	}

	/** How large each family stands on the ground. */
	private static float grande(Prodotto p) {
		return switch (p.famiglia()) {
			case BATTERIA -> 1;
			case FONTANA -> 0.62f + 0.05f * p.alto();
			case CANDELA, RAZZO, GIRANDOLA -> 0.9f;
			case RAFFICA -> 0.7f;
			default -> 0.62f;
		};
	}

	@Override
	public void extractRenderState(BottoEntity e, Quadro s, float partial) {
		super.extractRenderState(e, s, partial);
		Prodotto p = e.prodotto();
		Stato now = e.stato();
		ItemStack stack = new ItemStack(SilvestroFeature.cosa(p));
		if (now == Stato.FINITO) {
			stack.set(DataComponents.ITEM_MODEL, TrapaniIds.id(p.cosa() + "_spento"));
		}
		models.updateForNonLiving(s.item, stack, ItemDisplayContext.NONE, e);
		s.yaw = e.getYRot();
		s.size = grande(p);
		boolean spins = p.famiglia() == it.trapanimafia.silvestro.Catalogo.Famiglia.TROTTOLA && now == Stato.VIA;
		s.turn = spins ? (e.tickCount + partial) * 47 : 0;
		// what goes up is no longer there, what has burst lies on its side
		boolean gone = now == Stato.VIA && (p.famiglia() == it.trapanimafia.silvestro.Catalogo.Famiglia.RAZZO || p.famiglia() == it.trapanimafia.silvestro.Catalogo.Famiglia.MOSCONE);
		if (gone) {
			s.size = 0;
		}
		s.ferma = now == Stato.FINITO && p.famiglia() != it.trapanimafia.silvestro.Catalogo.Famiglia.BATTERIA && p.famiglia() != it.trapanimafia.silvestro.Catalogo.Famiglia.FONTANA;
	}

	@Override
	public void submit(Quadro s, PoseStack pose, SubmitNodeCollector nodes, CameraRenderState camera) {
		if (s.size <= 0) {
			return;
		}
		pose.pushPose();
		pose.rotateDegrees(Axis.YP, 180 - s.yaw + s.turn);
		if (s.ferma) {
			pose.translate(0, 0.08f, 0);
			pose.rotateDegrees(Axis.ZP, 84);
		}
		pose.scale(s.size, s.size, s.size);
		pose.translate(0, 0.5f, 0); // an item is drawn about its middle, and these stand on their foot
		s.item.submit(pose, nodes, s.lightCoords, OverlayTexture.NO_OVERLAY, 0);
		pose.popPose();
		super.submit(s, pose, nodes, camera);
	}
}
