package it.trapanimafia.sanita;

import it.trapanimafia.sanita.Accoglienza.Permanenza;
import it.trapanimafia.sanita.Personale.Ruolo;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/**
 * An operation as whoever has it remembers it (phase 27 [OS-20]): the lamp over one's head, a voice behind a mask, one counts back from five, it is dark, and somebody says one's name. Nothing else is
 * ever seen. Server thread.
 */
final class Operazione {
	/** When one begins to count, how long the dark lasts, when one is spoken to again. */
	static final int CONTA = 150, BUIO = 210, SVEGLIA = 260;

	private Operazione() {
	}

	static void scena(ServerLevel city, ServerPlayer p, Permanenza o, int gone) {
		if (gone < CONTA && gone % 22 == 0) {
			Accoglienza.suono(p, SanitaSuoni.BIP, 0.35f);
		}
		if (gone == 14) {
			Accoglienza.dice(p, o, Ruolo.ROSSO, "sala.0");
		}
		if (gone == 82) {
			Accoglienza.dice(p, o, Ruolo.ROSSO, "sala.1");
		}
		if (gone >= CONTA && gone < BUIO && (gone - CONTA) % 12 == 0) {
			p.sendOverlayMessage(Component.translatable("trapani_mafia.ospedale.sala.conta", 5 - (gone - CONTA) / 12));
		}
		if (gone == BUIO - 4) {
			SaluteServer.stacco(p, SVEGLIA - BUIO + 60, Component.translatable("trapani_mafia.ospedale.sala.buio"), Component.empty());
		}
		if (gone == SVEGLIA + 70) {
			Accoglienza.dice(p, o, Ruolo.ROSSO, "sala.2");
		}
		if (gone == SVEGLIA + 150) {
			Accoglienza.dice(p, o, Ruolo.ROSSO, "sala.3");
		}
	}
}
