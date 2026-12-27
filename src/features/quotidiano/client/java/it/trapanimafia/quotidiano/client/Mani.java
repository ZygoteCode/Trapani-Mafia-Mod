package it.trapanimafia.quotidiano.client;

import com.mojang.blaze3d.vertex.PoseStack;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.quotidiano.Corpo;
import it.trapanimafia.residents.client.CittadinoRenderer;
import it.trapanimafia.residents.client.GestiPose;
import it.trapanimafia.residents.client.GestiState;
import it.trapanimafia.residents.model.Gesti;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.Map;
import java.util.WeakHashMap;

/** The hands of the players do what those of the citizens have always done (phase 32): the same clips, on the same shape. */
public final class Mani {
	private static final RenderStateDataKey<GestiState> KEY = RenderStateDataKey.create(() -> "trapani_mafia: le mani");
	/** What each body near is doing, measured on its own ticks. */
	private static final Map<Avatar, Gesti> CORPI = new WeakHashMap<>();
	private static final Map<Avatar, Integer> VISTI = new WeakHashMap<>();
	private static final Map<PlayerModel, GestiPose> POSE = new WeakHashMap<>();

	private Mani() {
	}

	/** Takes in what a body is doing in this picture; nothing when it is doing nothing. */
	public static void prende(Avatar who, AvatarRenderState state, float partial) {
		int number = Corpo.numero(who);
		Gesti hands = CORPI.get(who);
		if (hands == null) { // what was done before one saw them is over
			hands = new Gesti();
			hands.take(number, 0);
			CORPI.put(who, hands);
			VISTI.put(who, number);
		} else if (VISTI.put(who, number) != number) {
			hands.take(number, Math.max(1, who.tickCount));
		}
		if (number == 0) {
			state.setData(KEY, null);
			return;
		}
		GestiState out = new GestiState();
		out.extract(hands, who.tickCount, partial, who.getId(), state.walkAnimationSpeed);
		state.setData(KEY, out);
		String lent = Corpo.prestito(who);
		if (!lent.isEmpty()) {
			ItemStack stack = new ItemStack(Items.STICK);
			stack.set(DataComponents.ITEM_MODEL, TrapaniIds.id(lent));
			boolean right = state.mainArm == HumanoidArm.RIGHT;
			Minecraft.getInstance().getItemModelResolver().updateForLiving(right ? state.rightHandItemState : state.leftHandItemState, stack, right ? ItemDisplayContext.THIRD_PERSON_RIGHT_HAND : ItemDisplayContext.THIRD_PERSON_LEFT_HAND, who);
		}
	}

	/** On the mat: who has been thrown is down, and gets up. */
	public static void cade(AvatarRenderState state, PoseStack pose) {
		GestiState s = state.getData(KEY);
		if (s != null && s.terra() > 0) {
			CittadinoRenderer.cade(pose, s.terra());
		}
	}

	/** Moves the body so. */
	public static void posa(PlayerModel model, AvatarRenderState state) {
		GestiState s = state.getData(KEY);
		if (s != null) {
			POSE.computeIfAbsent(model, GestiPose::new).apply(s);
		}
	}
}
