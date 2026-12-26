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
	/** Who speaks in the theatre. */
	private static final Ruolo MASCHERA = Ruolo.CHIRURGO;
	/** When one begins to count, how long the dark lasts, when one is spoken to again. */
	static final int CONTA = 150, BUIO = 210, SVEGLIA = 260;

	private Operazione() {
	}

	/** On to Palermo (phase 27 [OS-24]): one is asleep nearly all the way; what one remembers is the motorway in the dark, a corridor longer than the others, a voice with another accent. Then back home. */
	static void palermo(ServerPlayer p, Permanenza o, int gone) {
		if (gone < 160 && gone % 24 == 0) {
			Accoglienza.suono(p, SanitaSuoni.BIP, 0.22f);
		}
		if (gone == 60) {
			Accoglienza.suono(p, SanitaSuoni.RADIO, 0.4f);
		}
		if (gone == 160) {
			SaluteServer.stacco(p, 180, Component.translatable("trapani_mafia.ospedale.palermo.arrivo"), Component.translatable("trapani_mafia.ospedale.palermo.sala"));
		}
		if (gone == 200) {
			p.sendSystemMessage(Component.translatable("trapani_mafia.ospedale.palermo.voce").withStyle(net.minecraft.ChatFormatting.AQUA));
		}
		if (gone == 350) {
			SaluteServer.stacco(p, 190, Component.translatable("trapani_mafia.ospedale.palermo.dopo"), Component.translatable("trapani_mafia.ospedale.palermo.rientro", o.dove.nome()));
		}
		if (gone == 580) {
			Accoglienza.dice(p, o, Ruolo.ROSSO, "palermo.bentornato");
		}
	}

	static void scena(ServerLevel city, ServerPlayer p, Permanenza o, int gone) {
		if (gone < CONTA && gone % 22 == 0) {
			Accoglienza.suono(p, SanitaSuoni.BIP, 0.35f);
		}
		if (gone == 14) {
			Accoglienza.dice(p, o, MASCHERA, "sala.0");
		}
		if (gone == 82) {
			Accoglienza.dice(p, o, MASCHERA, "sala.1");
		}
		if (gone >= CONTA && gone < BUIO && (gone - CONTA) % 12 == 0) {
			p.sendOverlayMessage(Component.translatable("trapani_mafia.ospedale.sala.conta", 5 - (gone - CONTA) / 12));
		}
		if (gone == BUIO - 4) {
			SaluteServer.stacco(p, SVEGLIA - BUIO + 60, Component.translatable("trapani_mafia.ospedale.sala.buio"), Component.empty());
		}
		if (gone == SVEGLIA + 70) {
			Accoglienza.dice(p, o, MASCHERA, "sala.2");
		}
		if (gone == SVEGLIA + 150) {
			Accoglienza.dice(p, o, MASCHERA, "sala.3");
		}
	}
}
