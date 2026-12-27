package it.trapanimafia.ombre.client;

import it.trapanimafia.core.TrapaniConfig;
import it.trapanimafia.core.TrapaniConfig.Shadows;
import it.trapanimafia.ombre.Livello;
import it.trapanimafia.ombre.Riprese;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.network.chat.Component;

import java.util.List;

/**
 * Whoever makes a world says how much of the addictions is in it (phase 30 [DD-1]), with a small button over that of the licences. The first two levels are there for everybody; the other two only with the second file of the mod, and only
 * after a notice that says what it is, whom one can call, and asks for somebody of age.
 */
final class SceltaLivello {
	private static final int LARGO = 132, ALTO = 20, BORDO = 5;
	private static final String T = "trapani_mafia.ombre.";

	private SceltaLivello() {
	}

	/** What one may choose: without the second file there is nothing to say yes to. */
	static List<Livello> scelte(boolean module) {
		return module ? List.of(Livello.values()) : List.of(Livello.SPENTO, Livello.RACCONTO);
	}

	/** Whether the notice comes first. */
	static boolean avvisa(Livello l, Shadows s) {
		return l.chiede() && s.noticeConfirmed < Livello.AVVISO;
	}

	static void register() {
		ScreenEvents.AFTER_INIT.register((mc, screen, w, h) -> {
			if (!(screen instanceof CreateWorldScreen)) {
				return;
			}
			List<Livello> all = scelte(Riprese.presenti());
			Livello now = Livello.di(TrapaniConfig.get().shadows.level);
			Screens.getWidgets(screen).add(CycleButton.<Livello>builder(l -> Component.translatable(l.key()), all.contains(now) ? now : Livello.RACCONTO).withValues(all).withTooltip(l -> Tooltip.create(Component.translatable(l.key() + ".dice")))
					.create(w - LARGO - BORDO, h - 36 - 2 * (ALTO + BORDO), LARGO, ALTO, Component.translatable(T + "livello"), (button, l) -> sceglie(mc, screen, l)));
		});
	}

	private static void sceglie(Minecraft mc, Screen from, Livello l) {
		Shadows s = TrapaniConfig.get().shadows;
		if (!avvisa(l, s)) {
			l.scrivi(s, false);
			TrapaniConfig.salva();
			return;
		}
		mc.gui.setScreen(new ConfirmScreen(yes -> {
			(yes ? l : Livello.RACCONTO).scrivi(s, yes);
			TrapaniConfig.salva();
			mc.gui.setScreen(from);
		}, Component.translatable(T + "avviso.titolo"), Component.translatable(T + "avviso.testo").append("\n\n").append(Component.translatable(T + "avviso.numeri")), Component.translatable(T + "avviso.si"), Component.translatable(T + "avviso.no")));
	}
}
