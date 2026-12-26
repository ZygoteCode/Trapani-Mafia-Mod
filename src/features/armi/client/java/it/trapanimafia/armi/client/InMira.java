package it.trapanimafia.armi.client;

import com.mojang.blaze3d.platform.InputConstants;
import it.trapanimafia.armi.ArmaItem;
import it.trapanimafia.armi.ArmiSuoni;
import it.trapanimafia.armi.Carica;
import it.trapanimafia.armi.Catalogo.Arma;
import it.trapanimafia.armi.Messaggi;
import it.trapanimafia.client.TrapaniKeys;
import it.trapanimafia.core.TrapaniConfig;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.forze.Mira;
import it.trapanimafia.provincia.client.Tela;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.fabricmc.fabric.api.event.client.player.ClientPreAttackCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * What one sees and feels who takes aim (phase 29 [AR-2, AR-3]): the view nearer, the breath that moves it, the jump when one has gone, a mark that says that somebody is in the way, how many are left. What happens is for the server to say.
 */
public final class InMira {
	static final KeyMapping RICARICA = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.trapani_mafia.ricarica", InputConstants.KEY_R, TrapaniKeys.CATEGORY));
	private static final int SCOSSA = 8;
	private static int guardando, scossa, sicura;
	/** How it is going, and for how long it has been on the screen. */
	private static Messaggi.Punti punti;
	private static int mostrati;
	private static final int RESTANO = 900;
	private static float rinculo;
	private static double prima = -1, dato, datoSu;

	private InMira() {
	}

	/** What somebody aims with now, or null. */
	public static Arma mira(Player p) {
		return p != null && p.isUsingItem() && p.getUseItem().getItem() instanceof ArmaItem gun && !Carica.di(p.getUseItem()).custodia() ? gun.arma() : null;
	}

	/** Whether who plays here looks through the glass of the carbine. */
	public static boolean vetro(Player p) {
		Arma a = p instanceof LocalPlayer ? mira(p) : null;
		return a != null && a.vista() < 0.5f;
	}

	static void register() {
		ClientPlayNetworking.registerGlobalReceiver(Messaggi.Partito.TYPE, (m, context) -> {
			scossa = SCOSSA;
			rinculo = m.rinculo() * (TrapaniConfig.get().accessibility.reduceEffects ? 0.4f : 1);
		});
		ClientPlayNetworking.registerGlobalReceiver(Messaggi.Sicura.TYPE, (m, context) -> sicura = m.stato());
		ClientPlayNetworking.registerGlobalReceiver(Messaggi.Sente.TYPE, (m, context) -> {
			SoundEvent what = m.quale() == 0 ? ArmiSuoni.TIRO : m.quale() == 1 ? ArmiSuoni.CACCIA : ArmiSuoni.OVATTATO;
			float loud = TrapaniConfig.get().accessibility.reduceEffects ? Math.min(0.5f, m.forte()) : m.forte();
			context.player().level().playLocalSound(m.x(), m.y(), m.z(), what, m.quale() == 2 ? SoundSource.AMBIENT : SoundSource.PLAYERS, loud, 0.95f + context.player().getRandom().nextFloat() * 0.1f, false);
		});
		ClientPlayNetworking.registerGlobalReceiver(Messaggi.Punti.TYPE, (m, context) -> {
			punti = m.cosa() == 0 ? null : m;
			mostrati = 0;
		});
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
			sicura = 0;
			punti = null;
		});
		ClientTickEvents.END_CLIENT_TICK.register(InMira::tick);
		LevelRenderEvents.COLLECT_SUBMITS.register(context -> respira(Minecraft.getInstance()));
		ClientPreAttackCallback.EVENT.register((mc, player, clicks) -> {
			ItemStack held = player.getMainHandItem();
			if (!(held.getItem() instanceof ArmaItem)) {
				return false;
			}
			if (clicks > 0) {
				if (mira(player) != null) {
					ClientPlayNetworking.send(new Messaggi.Lascia(player.getYRot(), player.getXRot()));
				} else if (!Carica.di(held).custodia()) {
					player.sendOverlayMessage(Component.translatable("trapani_mafia.armi.mano.prima_mira").withStyle(ChatFormatting.GRAY));
				}
			}
			return true; // one does not knock on things with it
		});
		// the cross of the game goes away while one looks along the barrels
		HudElementRegistry.replaceElement(VanillaHudElements.CROSSHAIR, cross -> g -> {
			if (mira(Minecraft.getInstance().player) == null || !Minecraft.getInstance().options.getCameraType().isFirstPerson()) {
				cross.extractRenderState(g);
			}
		});
		HudElementRegistry.addFirst(TrapaniIds.id("armi_mira"), InMira::hud);
	}

	private static void tick(Minecraft mc) {
		if (mc.player == null || mc.isPaused()) {
			return;
		}
		if (punti != null && ++mostrati > RESTANO) {
			punti = null;
		}
		while (RICARICA.consumeClick()) {
			if (mc.player.getMainHandItem().getItem() instanceof ArmaItem && mc.player.getVehicle() == null) {
				ClientPlayNetworking.send(Messaggi.Carica.ORA);
			}
		}
		if (mira(mc.player) != null) {
			guardando++;
		} else if (guardando > 0) {
			guardando = 0;
			prima = -1;
			dato = datoSu = 0;
		}
		if (scossa > 0) { // up at once, and down again little by little, not all the way
			mc.player.setXRot(Math.clamp(mc.player.getXRot() + (scossa == SCOSSA ? -rinculo : rinculo * 0.8f / (SCOSSA - 1)), -90f, 90f));
			scossa--;
			if (scossa == SCOSSA - 1) {
				guardando = Math.min(guardando, 6); // and one has to be still again
			}
		}
	}

	/** Every picture: the view is turned by as much as the breath has moved since the one before. */
	private static void respira(Minecraft mc) {
		LocalPlayer p = mc.player;
		Arma a = p == null || guardando == 0 || mc.isPaused() ? null : mira(p);
		if (a == null) {
			return;
		}
		double now = (guardando - 1 + mc.getDeltaTracker().getGameTimeDeltaPartialTick(false)) / 20.0;
		double[] at = Mira.respiro(now, p.getUUID().getLeastSignificantBits(), TrapaniConfig.get().accessibility.reduceEffects);
		at[0] *= a.respiro();
		at[1] *= a.respiro();
		if (prima >= 0 && now >= prima) {
			p.setYRot(p.getYRot() + (float) (at[0] - dato));
			p.setXRot(Math.clamp(p.getXRot() + (float) (at[1] - datoSu), -90f, 90f));
		}
		prima = now;
		dato = at[0];
		datoSu = at[1];
	}

	private static void hud(GuiGraphicsExtractor g) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null || mc.gui.hud.isHidden()) {
			return;
		}
		Messaggi.Punti score = punti;
		if (score != null) {
			MiraDisegnata.punti(Tela.gioco(g, mc.font, 0, 0, false, (name, x, y, w, h) -> {
			}), g.guiWidth(), g.guiHeight(), score);
		}
		if (!(mc.player.getMainHandItem().getItem() instanceof ArmaItem gun)) {
			return;
		}
		Carica c = Carica.di(mc.player.getMainHandItem());
		boolean aims = mira(mc.player) != null;
		int look = Carica.aspetto(mc.player.getMainHandItem());
		MiraDisegnata.disegna(Tela.gioco(g, mc.font, 0, 0, false, (name, x, y, w, h) -> {
		}), g.guiWidth(), g.guiHeight(), new MiraDisegnata.Quadro(c.colpi(), gun.arma().colpi(), c.custodia(), look >= Carica.APERTA && look < Carica.SENZA_CARICATORE, aims ? sicura : 0, aims ? Mira.fermezza(guardando / 20.0) : -1, vetro(mc.player) && mc.options.getCameraType().isFirstPerson()));
	}
}
