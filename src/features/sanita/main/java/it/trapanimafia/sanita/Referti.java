package it.trapanimafia.sanita;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.Oggi;
import it.trapanimafia.core.Scelte;
import it.trapanimafia.core.TrapaniScheduler;
import it.trapanimafia.factions.FactionsFeature;
import it.trapanimafia.factions.Profile;
import it.trapanimafia.justice.JusticeService;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.model.Abito;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.sanita.Reparti.Sala;
import it.trapanimafia.world.gen.interior.Ospedale.Stanza;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;
import java.util.UUID;

/**
 * What a doctor has to write when somebody has been hurt by somebody (phase 27 [OS-46]): the paper that goes from the emergency room to who investigates. Who has been hurt is looked after first, and asked afterwards, and may say no; of the
 * violence nothing is shown and nothing is told. Server thread.
 */
final class Referti {
	private static final String K = "trapani_mafia.voce.referto.";
	/** The players somebody has hurt, and on which day; those who have been asked. */
	private static final Oggi AGGREDITO = new Oggi("sanita_aggredito"), CHIESTO = new Oggi("sanita_denuncia");
	/** How long after it the paper is on the table of who investigates. */
	private static final int ARRIVA = 1_200;

	private Referti() {
	}

	static void register() {
		JusticeService.refertato = Referti::vittima;
	}

	/** Somebody of the town has been hurt by a player: they are taken care of, and what the doctors have seen is in the file. */
	private static void vittima(ServerPlayer by, String kind, UUID victim) {
		Resident r = ResidentsFeature.resident(victim);
		if (r == null || !r.alive || !(kind.equals("aggressione") || kind.equals("investimento")) || Ricoveri.di(victim) != null) {
			return;
		}
		UUID id = by.getUUID();
		TrapaniScheduler.later(ARRIVA, server -> {
			Resident still = ResidentsFeature.resident(victim);
			if (still == null || !still.alive) {
				return;
			}
			String what = kind.equals("investimento") ? "frattura" : "ferita";
			Presidio near = Destinazione.da_solo(Condizione.di(what), still.home().doorX(), still.home().doorZ(), CityCalendar.day(server.overworld().getOverworldClockTime()));
			Ricoveri.entra(server, victim, what, near == null ? Presidio.TRAPANI : near.id(), null);
			ServerPlayer p = server.getPlayerList().getPlayer(id);
			if (p != null && JusticeService.heat(p) > 0) {
				JusticeService.prove(p, 1);
				p.sendSystemMessage(Component.translatable(K + "fascicolo").withStyle(ChatFormatting.GRAY));
			}
		});
	}

	/** A player has been hurt by somebody. */
	static void aggredito(ServerPlayer p) {
		AGGREDITO.put(p.getUUID(), Cure.giorno(p));
	}

	/** On the way out of the hospital, whoever has been hurt by somebody is asked, once, if they want to tell. */
	static void chiede(ServerPlayer p) {
		long day = Cure.giorno(p);
		if (AGGREDITO.getOrDefault(p.getUUID(), Long.MIN_VALUE / 4) < day - 1 || CHIESTO.getOrDefault(p.getUUID(), Long.MIN_VALUE / 4) >= day - 1) {
			return;
		}
		CHIESTO.put(p.getUUID(), day);
		Scelte.chiedi(p, Component.translatable(K + "titolo"), Component.translatable(K + "testo"), List.of(new Scelte.Opzione(Component.translatable(K + "racconta"), q -> {
			FactionsFeature.setProfile(q, FactionsFeature.profile(q).withReputation(Profile.CITY, 2));
			q.sendSystemMessage(Component.translatable(K + "raccontato").withStyle(ChatFormatting.GREEN));
		}), new Scelte.Opzione(Component.translatable(K + "ascolto"), q -> {
			q.sendSystemMessage(Component.translatable(K + "ascoltato").withStyle(ChatFormatting.AQUA));
			PaginaSalute.apri(q, "cura/aiuto");
		}), Scelte.Opzione.esce(Component.translatable(K + "no"), q -> q.sendSystemMessage(Component.translatable(K + "va_bene").withStyle(ChatFormatting.GRAY)))));
	}

	/** An officer by the waiting room of the emergency room, by day and in the evening. */
	static void agente(ServerLevel city, double hour) {
		if (hour < 8 || hour >= 23) {
			return;
		}
		for (Presidio p : List.of(Presidio.di(Presidio.TRAPANI), Presidio.di(Presidio.MARSALA))) {
			Sala hall = Reparti.per(p, Stanza.ATTESA_PS, p.ps()[0], p.ps()[1]).stream().findFirst().orElse(null);
			if (hall != null) {
				Custodi.tiene(city, "agente/" + p.id(), 6_000, r -> r.alive && r.profession() == it.trapanimafia.residents.model.Profession.POLIZIOTTO, hall.x(), hall.y(), hall.z(), p.ps()[2], Abito.POLIZIA, null, null, Gesto.MANI_DIETRO);
			}
		}
	}
}
