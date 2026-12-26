package it.trapanimafia.armi.client;

import it.trapanimafia.armi.Parte.Livello;
import it.trapanimafia.core.TrapaniConfig;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.network.chat.Component;

/** Whoever makes a world says how much of the module is in it (phase 29 [AR-1]): none, hunting and targets, all. A small button in the corner of that screen; it writes the configuration, as the command does. */
final class SceltaMondo {
	private static final int LARGO = 132, ALTO = 20, BORDO = 5;

	private SceltaMondo() {
	}

	static void register() {
		ScreenEvents.AFTER_INIT.register((mc, screen, w, h) -> {
			if (screen instanceof CreateWorldScreen) {
				Screens.getWidgets(screen).add(CycleButton.<Livello>builder(l -> Component.translatable(l.key()), Livello.di(TrapaniConfig.get().weapons)).withValues(Livello.values()).withTooltip(l -> Tooltip.create(Component.translatable(l.key() + ".dice")))
						.create(w - LARGO - BORDO, h - 36 - ALTO - BORDO, LARGO, ALTO, Component.translatable("trapani_mafia.armi.livello"), (button, l) -> {
							l.scrivi(TrapaniConfig.get().weapons);
							TrapaniConfig.salva();
						}));
			}
		});
	}
}
