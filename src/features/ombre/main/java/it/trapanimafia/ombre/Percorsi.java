package it.trapanimafia.ombre;

import it.trapanimafia.core.Oggi;
import it.trapanimafia.core.TrapaniConfig;
import it.trapanimafia.core.TrapaniScheduler;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.events.Mamma;
import it.trapanimafia.events.chiesa.CentroAscolto;
import it.trapanimafia.ombre.Procedimento.Fase;
import it.trapanimafia.phone.Agenda;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.sanita.Custodi;
import it.trapanimafia.sanita.Serd;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The way out of it, for who plays (phase 30 [DD-18, DD-22, DD-26]): the desk of the public service and whoever listens there, the meetings with their days, what the telephone says of them; the volunteer of the parish who knows where to send
 * somebody; the morning after a fall. Server thread.
 */
final class Percorsi implements DialogueOptions.Provider {
	private static final String S = "trapani_mafia.ombre.serd.", T = PaginaPercorso.T;
	/** From how far one is «there». */
	private static final double LI = 16;
	/** What one has answered at the meeting that is just over: which, what. */
	private static final Map<UUID, int[]> DETTO = new HashMap<>();
	private static final Oggi AVVISATO = new Oggi("ombre_incontro"), CADUTO = new Oggi("ombre_ricaduta"), PARROCCHIA = new Oggi("ombre_parrocchia");

	static void clear() {
		DETTO.clear();
	}

	static void register() {
		DialogueOptions.register(new Percorsi());
		Agenda.register((p, from, to, out) -> {
			Programma q = Taccuino.programma(p);
			if (q.aperto() && q.prossimo() >= from && q.prossimo() <= to) {
				out.accept(new Agenda.Impegno(q.prossimo(), 9, Agenda.Tipo.IMPEGNO, t("agenda")));
			}
		});
		CentroAscolto.ANCHE.add(new CentroAscolto.Anche(t("caritas.voce"), p -> {
			long day = Ombre.giorno(p);
			if (PARROCCHIA.getOrDefault(p.getUUID(), -1L) != day) {
				PARROCCHIA.put(p.getUUID(), day);
				Ombre.salva(p, Ombre.di(p).aiuta(8, 2));
			}
			Pagine.apri(p, "percorso:caritas");
		}));
		Pagine.register("percorso", new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				int[] said = DETTO.get(p.getUUID());
				Programma q = Taccuino.programma(p);
				return switch (about) {
					case "bene" -> PaginaPercorso.bene();
					case "sapere" -> PaginaPercorso.sapere();
					case "altro" -> PaginaPercorso.altro(Serd.familiari(Ombre.giorno(p), Taccuino.ora(p)));
					case "caritas" -> PaginaPercorso.caritas(q.aperto());
					case "incontro" -> q.atteso(Ombre.giorno(p)) ? PaginaPercorso.incontro(q.incontri(), -1, q) : null;
					case "dopo" -> said == null ? null : PaginaPercorso.incontro(said[0], said[1], q);
					case "ricaduta" -> PaginaPercorso.ricaduta(Ombre.di(p).recupero());
					default -> PaginaPercorso.chi();
				};
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				Percorsi.tasto(p, action);
			}
		});
	}

	private static Component t(String key, Object... args) {
		return Component.translatable(T + key, args);
	}

	private static void sms(ServerPlayer p, String key, Object... args) {
		PhoneService.notify(p, t("mittente"), "percorso", t(key, args));
	}

	/** Whether somebody is helping them, these days: then it all goes sooner. */
	static boolean seguito(ServerPlayer p) {
		Programma q = Taccuino.programma(p);
		return q.aperto() && q.assenze() == 0 && q.incontri() > 0 || Taccuino.gruppo(p).segue(Ombre.giorno(p)) || Taccuino.comunita(p).dentro();
	}

	private static boolean li(ServerPlayer p) {
		Serd.Sede s = Serd.vicina(p.getX(), p.getZ());
		return Math.hypot(s.x() - p.getX(), s.z() - p.getZ()) < LI && Serd.aperto(Ombre.giorno(p), Taccuino.ora(p));
	}

	/** One has said yes to an appointment, wherever one is. */
	static void chiede(ServerPlayer p) {
		Taccuino.salva(p, Taccuino.pensieri(p).dettaLaVerita());
		Programma q = Taccuino.programma(p);
		if (!q.aperto()) {
			long day = Ombre.giorno(p);
			q = q.chiede(Taccuino.ora(p) < 12 ? day : day + 1);
			Taccuino.salva(p, q);
		}
		sms(p, "sms.appuntamento", Agenda.data(q.prossimo()), Serd.orari(q.prossimo()));
	}

	private static void tasto(ServerPlayer p, String action) {
		long day = Ombre.giorno(p);
		Programma q = Taccuino.programma(p);
		switch (action) {
			case "io" -> {
				if (Ombre.di(p).mai() && q.mai()) {
					Pagine.apri(p, "percorso:bene");
				} else {
					Taccuino.salva(p, q = q.chiede(day));
					Pagine.apri(p, q.atteso(day) && li(p) ? "percorso:incontro" : "percorso:sapere");
				}
			}
			case "altro", "sapere" -> Pagine.apri(p, "percorso:" + action);
			case "appuntamento" -> {
				chiede(p);
				Pagine.chiudi(p);
			}
			case "linea" -> Aiuto.chiama(p);
			case "portami" -> {
				Serd.Sede s = Serd.vicina(p.getX(), p.getZ());
				Pagine.portami(p, t("sede", s.nome()), s.x(), s.z());
			}
			case "cerchio" -> Pagine.portami(p, Component.translatable(PaginaPercorso.C + "titolo"), Serd.sedi().getFirst().x(), Serd.sedi().getFirst().z());
			case "entra" -> Pagine.apri(p, "familiari:");
			default -> {
				if (action.startsWith("dice/") && action.length() == 6 && q.atteso(day) && li(p)) {
					dice(p, q, action.charAt(5) - '0', day);
				}
			}
		}
	}

	/** One of the meetings: one has said something, and it is over for today. */
	private static void dice(ServerPlayer p, Programma q, int answer, long day) {
		if (answer < 0 || answer > 2) {
			return;
		}
		boolean pact = q.fase() == Programma.Fase.PATTO;
		Programma after = q.incontro(answer, day);
		Taccuino.salva(p, after);
		DETTO.put(p.getUUID(), new int[] {q.incontri(), answer});
		Ombre.salva(p, Ombre.di(p).aiuta(14, 5));
		presenza(p, day);
		if (pact && answer == Programma.CASA) {
			Taccuino.salva(p, Taccuino.pensieri(p).dettaLaVerita());
			Resident mother = Mamma.mother(p);
			if (mother != null) {
				mother.relation(p.getUUID()).changeTrust(10);
				ResidentsFeature.markDirty();
			}
		}
		if (after.concluso()) {
			sms(p, "sms.concluso");
			Reinserimento.offre(p, day);
		}
		Pagine.apri(p, "percorso:dopo");
	}

	/** It counts for the Prefecture too, once a day. @return the procedure as it is now, or null when it did not count */
	private static Procedimento presenza(ServerPlayer p, long day) {
		Procedimento q = Taccuino.procedimento(p), next = q.presente(day);
		if (next.equals(q)) {
			return null;
		}
		Taccuino.salva(p, next);
		if (next.fase() == Fase.NIENTE) {
			PhoneService.notify(p, Component.translatable(Prefettura.T + "mittente"), "prefettura", Component.translatable(Prefettura.T + "sms.programma"));
		}
		return next;
	}

	// ------------------------------------------------------------------ by the clock

	/** Every five seconds, for each player. */
	static void tick(ServerPlayer p) {
		long day = Ombre.giorno(p);
		double hour = Taccuino.ora(p);
		Programma q = Taccuino.programma(p);
		if (hour >= 10) {
			Programma next = q.passa(day);
			if (next != q) {
				Taccuino.salva(p, next);
				sms(p, next.aperto() ? "sms.spostato" : "sms.chiuso", Agenda.data(next.prossimo()));
				q = next;
			}
		}
		if (q.atteso(day) && q.prossimo() == day && hour >= 8.5 && hour < 12 && AVVISATO.getOrDefault(p.getUUID(), -1L) != day) {
			AVVISATO.put(p.getUUID(), day);
			sms(p, "sms.oggi", Serd.orari(day));
		}
		if (hour >= 9.5 && hour < 20 && Ombre.di(p).ricaduto(day) && CADUTO.getOrDefault(p.getUUID(), -1L) != day && !Malore.sta(p)) {
			CADUTO.put(p.getUUID(), day);
			Pagine.quandoVuole(p, "percorso:ricaduta");
		}
	}

	// ------------------------------------------------------------------ what one says there

	private static String dove(Resident r) {
		String key = Custodi.chiave(r.id());
		return key == null || !key.startsWith("serd/") ? "" : key;
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		String at = dove(r);
		if (at.isEmpty() || TrapaniConfig.get().gameplay.schoolMode) {
			return;
		}
		long day = Ombre.giorno(p);
		Programma q = Taccuino.programma(p);
		boolean listens = at.startsWith("serd/ascolto/"), large = at.endsWith("/trapani");
		if (listens && q.atteso(day)) {
			out.add(new DialogueOptions.Option("ombre_incontro", Component.translatable(S + "opzione.incontro"), 0));
		} else if (listens && Taccuino.procedimento(p).fase() == Fase.PROGRAMMA) {
			out.add(new DialogueOptions.Option("ombre_presenza", Component.translatable(S + "opzione.presenza"), 0));
		}
		if ((!listens || !large) && !q.aperto()) {
			out.add(new DialogueOptions.Option("ombre_vorrei", Component.translatable(S + "opzione.vorrei"), 0));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		if (!id.startsWith("ombre_") || dove(r).isEmpty()) {
			return null;
		}
		long day = Ombre.giorno(p);
		switch (id) {
			case "ombre_vorrei" -> {
				TrapaniScheduler.later(10, server -> Pagine.mostra(p, "percorso:"));
				return new DialogueOptions.Reply(Spoken.key(S + "vorrei." + Math.floorMod(day, 2L)), true);
			}
			case "ombre_incontro" -> {
				if (!Taccuino.programma(p).atteso(day)) {
					return null;
				}
				TrapaniScheduler.later(10, server -> Pagine.mostra(p, "percorso:incontro"));
				return new DialogueOptions.Reply(Spoken.key(S + (Taccuino.programma(p).assenze() > 0 ? "incontro.tardi" : "incontro")), true);
			}
			case "ombre_presenza" -> {
				Procedimento next = presenza(p, day);
				if (next == null) {
					return DialogueOptions.Reply.of(Spoken.key(S + "presenza.fatta"));
				}
				Taccuino.salva(p, Taccuino.pensieri(p).dettaLaVerita());
				return DialogueOptions.Reply.of(Spoken.key(S + "presenza." + (next.fase() == Fase.NIENTE ? "ultima" : Math.floorMod(next.presenze() - 1, 3))));
			}
			default -> {
				return null;
			}
		}
	}
}
