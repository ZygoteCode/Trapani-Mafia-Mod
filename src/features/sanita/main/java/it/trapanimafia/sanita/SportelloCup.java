package it.trapanimafia.sanita;

import it.trapanimafia.core.Scelte;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.economy.Money;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.sanita.Cup.Impegnativa;
import it.trapanimafia.sanita.Cup.Offerta;
import it.trapanimafia.sanita.Cup.Prenotazione;
import it.trapanimafia.sanita.Cup.Servizio;
import it.trapanimafia.sanita.Reparti.Sala;
import it.trapanimafia.world.gen.interior.Ospedale.Stanza;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.List;

/** The bookings of a player (phase 27 [OS-35]): what they are offered at the desk or on the telephone, the reminder of the evening before and of the morning, the number they are given when they turn up. Server thread. */
final class SportelloCup {
	private static final String K = "trapani_mafia.cup.";
	/** How near the hall of the hospital one must be to be given the number. */
	private static final double INGRESSO = 30;

	private SportelloCup() {
	}

	private static Component t(String key, Object... args) {
		return Component.translatable(K + key, args);
	}

	private static Component dove(String presidio) {
		return presidio.isEmpty() ? t("privato") : Component.literal(Presidio.di(presidio).breve());
	}

	/** The places there are for a letter: one chooses. */
	static void offre(ServerPlayer p, Impegnativa letter) {
		Servizio s = Cup.servizio(letter.servizio());
		if (s == null) {
			return;
		}
		long day = Cure.giorno(p);
		boolean free = Cure.esente(p);
		List<Scelte.Opzione> out = new ArrayList<>();
		for (Offerta o : Cup.offerte(s, Cup.Classe.di(letter.classe()), p.getX(), p.getZ(), day, Cure.di(p).saltate(), free)) {
			out.add(new Scelte.Opzione(t(o.prezzo() == 0 ? "offerta.esente" : "offerta", dove(o.presidio()), Cure.fra(o.giorno(), day), Degenza.orologio(o.ora()), Money.format(o.prezzo())), q -> {
				if (Cure.di(q).impegnativa(s.id()) == null) {
					return;
				}
				Cure.metti(q, Cure.di(q).prenota(new Prenotazione(s.id(), o.presidio(), o.giorno(), o.ora(), 0)));
				PhoneService.notify(q, t("mittente"), "asp", t("fatto", Component.translatable(s.key()), dove(o.presidio()), Cure.fra(o.giorno(), Cure.giorno(q)), Degenza.orologio(o.ora())));
			}));
		}
		Scelte.chiedi(p, t("titolo", Component.translatable(s.key())), t(free ? "testo.esente" : "testo", Component.translatable(Cup.Classe.di(letter.classe()).key())), out);
	}

	/** One gives up a place in time: somebody else has it. */
	static void disdici(ServerPlayer p, int k) {
		List<Prenotazione> all = Cure.di(p).prenotazioni();
		if (k >= 0 && k < all.size()) {
			Prenotazione b = all.get(k);
			Cure.metti(p, Cure.di(p).togli(b, null, false).conImpegnativa(new Impegnativa(b.servizio(), "D", Cure.giorno(p))));
			p.sendSystemMessage(t("disdetta").copy().withStyle(ChatFormatting.GREEN));
		}
	}

	private static void portami(ServerPlayer p, Prenotazione b) {
		if (!b.privata()) {
			Presidio there = Presidio.di(b.presidio());
			Pagine.portami(p, Component.literal(there.nome()), there.ingresso()[0], there.ingresso()[1]);
		}
	}

	/** Every two seconds: who is told what. */
	static void tick(ServerPlayer p, long day, double hour) {
		for (Prenotazione b : Cure.di(p).prenotazioni()) {
			double left = b.manca(day, hour);
			Component what = Component.translatable(Cup.servizio(b.servizio()) == null ? b.servizio() : Cup.servizio(b.servizio()).key());
			if (Cup.persa(b, day, hour)) {
				Cure.metti(p, Cure.di(p).togli(b, null, true));
				PhoneService.notify(p, t("mittente"), "asp", t("persa", what));
				return;
			}
			if (b.detto() < 1 && left < 16 && left > 3) {
				Cure.metti(p, Cure.di(p).togli(b, new Prenotazione(b.servizio(), b.presidio(), b.giorno(), b.ora(), 1), false));
				PhoneService.notify(p, t("mittente"), "asp", t("promemoria", what, dove(b.presidio()), Cure.fra(b.giorno(), day), Degenza.orologio(b.ora())));
				return;
			}
			if (b.detto() < 2 && left <= 2.2) {
				Cure.metti(p, Cure.di(p).togli(b, new Prenotazione(b.servizio(), b.presidio(), b.giorno(), b.ora(), 2), false));
				PhoneService.notify(p, t("mittente"), "asp", t("adesso", what, dove(b.presidio()), Degenza.orologio(b.ora())));
				portami(p, b);
				return;
			}
			if (!b.privata() && Cup.adesso(b, day, hour) && !Accoglienza.inCorso(p) && Soccorsi.di(p.getUUID()) == null) {
				Presidio there = Presidio.di(b.presidio());
				if (Math.hypot(p.getX() - there.ingresso()[0], p.getZ() - there.ingresso()[1]) < INGRESSO && !Reparti.sale(there).isEmpty()) {
					accetta(p, there, b);
					return;
				}
			}
		}
	}

	/** The desk has seen them: they pay, they have a number. */
	private static void accetta(ServerPlayer p, Presidio there, Prenotazione b) {
		// the letter stays good until it is done: whoever goes away, or leaves the game, books again
		Cure.metti(p, Cure.di(p).togli(b, null, false).conImpegnativa(new Impegnativa(b.servizio(), "D", Cure.giorno(p))));
		long due = Cup.ticket();
		if (Cure.esente(p) || !EconomyService.pay(p, due, "trapani_mafia.ledger.ticket_visita", there.nome())) {
			p.sendSystemMessage(t("esente").copy().withStyle(ChatFormatting.GRAY));
		} else {
			p.sendSystemMessage(Component.translatable("trapani_mafia.sanita.ticket", Money.format(due)).withStyle(ChatFormatting.GRAY));
		}
		Accoglienza.prenotata(p, there, b);
	}

	/** Without a booking: who comes for the tests of the blood, or to give some, only has to take a number. */
	static void subito(ServerPlayer p, Presidio there, String what) {
		if (what.equals("analisi")) {
			long due = (long) Territorio.numero("analisi", "ticket");
			if (Cure.esente(p) || !EconomyService.pay(p, due, "trapani_mafia.ledger.ticket_visita", there.nome())) {
				p.sendSystemMessage(t("esente").copy().withStyle(ChatFormatting.GRAY));
			}
		}
		Accoglienza.prenotata(p, there, new Prenotazione(what, there.id(), Cure.giorno(p), Cure.ora(p), 2));
	}

	/** The visit that was paid for: one is received at once, in the surgery of a doctor of the town. @return whether there was one */
	static boolean privata(ServerPlayer p) {
		long day = Cure.giorno(p);
		double hour = Cure.ora(p);
		Prenotazione b = Cure.di(p).prenotazioni().stream().filter(o -> o.privata() && Cup.adesso(o, day, hour)).findFirst().orElse(null);
		if (b == null) {
			return false;
		}
		long price = Territorio.di("cup").get("privato").getAsLong();
		if (!EconomyService.pay(p, price, "trapani_mafia.ledger.visita_privata", "")) {
			return false;
		}
		Cure.metti(p, Cure.di(p).togli(b, null, false));
		Cure.fatta(p, b);
		return true;
	}

	/** In which room of a hospital a service receives: one of the surgeries of the ground floor, always the same. */
	static Sala stanza(Presidio there, String servizio) {
		List<Sala> all = Reparti.sale(there).stream().filter(s -> s.stanza() == Stanza.AMBULATORIO && s.primo("lettino_medico") != null).toList();
		List<Sala> low = all.stream().filter(s -> s.piano() == 0).toList();
		List<Sala> from = low.isEmpty() ? all : low;
		return from.isEmpty() ? null : from.get(Cup.stanza(servizio) % Math.min(8, from.size()));
	}
}
