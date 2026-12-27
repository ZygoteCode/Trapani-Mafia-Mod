package it.trapanimafia.quotidiano.studi;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.DailyEvents;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.economy.Money;
import it.trapanimafia.phone.Agenda;
import it.trapanimafia.provincia.giornate.Momento;
import it.trapanimafia.quotidiano.Dati;
import it.trapanimafia.quotidiano.Vita;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.sanita.Custodi;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.gen.OurPlaces;
import it.trapanimafia.world.live.ATerra;
import it.trapanimafia.world.signals.Premises;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Util;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The Polo, for who studies there (phase 32 [AD-29]): one puts one's name down, goes to the lessons, sits before the professor on a Wednesday or a Friday, and is told a mark one may refuse. What is taught and asked is true, and stands with its
 * sources in docs/studi/TRAPANI.md. The course and whoever teaches in it are invented. Server thread, but for the pages.
 */
public final class Polo implements DialogueOptions.Provider {
	/** An oral under way. */
	static final class Orale {
		final String materia;
		final long seme;
		int n, giuste, pronte;
		long da;
		/** What came of the last answer: right, wrong, silence. */
		String ultima = "";

		Orale(String subject, long seed, long now) {
			materia = subject;
			seme = seed;
			da = now;
		}

		boolean finito() {
			return n >= Esame.DOMANDE;
		}

		int voto() {
			return Esame.voto(giuste, pronte);
		}

		/** An answer, by its place on the sheet; −1 for a silence. {@code seconds} how long it took. Pure. */
		void risponde(int which, double seconds) {
			if (finito()) {
				return;
			}
			boolean right = which >= 0 && Esame.ordine(seme, n)[which] == 0;
			giuste += right ? 1 : 0;
			pronte += right && seconds <= Esame.PRONTA ? 1 : 0;
			ultima = which < 0 ? "silenzio" : right ? "bene" : "male";
			n++;
		}
	}

	static final String APP = "universita", FOGLIO = "polo", LEZIONE = "lezione", ESAME = "esame_orale", K = "trapani_mafia.studi.";
	private static final double VICINO = 30;
	private static final int TESI = 3;
	private static final AttachmentType<Studente> DATO = AttachmentRegistry.create(TrapaniIds.id("studente"), b -> b.persistent(Studente.CODEC).copyOnDeath());
	private static final Map<UUID, Orale> ORALI = new HashMap<>();
	/** The last lesson and the last oral of each: which two hours, which day. */
	private static final Map<UUID, Long> SEGUITE = new HashMap<>(), SOSTENUTI = new HashMap<>();

	private Polo() {
	}

	static void clear() {
		ORALI.clear();
		SEGUITE.clear();
		SOSTENUTI.clear();
	}

	static Studente di(ServerPlayer p) {
		return p.getAttachedOrElse(DATO, Studente.NESSUNO);
	}

	static void metti(ServerPlayer p, Studente s) {
		p.setAttached(DATO, s);
	}

	/** Whether one has a degree. */
	public static boolean laureato(ServerPlayer p) {
		return di(p).laurea() >= 0;
	}

	private static Component t(String key, Object... args) {
		return Component.translatable(K + key, args);
	}

	// ------------------------------------------------------------------ when and where

	static OurPlaces.Place luogo() {
		CityRepository.Loaded l = CityRepository.get();
		return l == null ? null : OurPlaces.all(l.data(), l.index()).stream().filter(p -> p.name().equals(OurPlaces.POLO)).findFirst().orElse(null);
	}

	private static boolean la(ServerPlayer p) {
		OurPlaces.Place at = luogo();
		return at != null && Math.hypot(p.getX() - at.doorX(), p.getZ() - at.doorZ()) < VICINO;
	}

	/** Which two hours of lessons it is, or −1: from nine to one and from three to five, on the working days outside of August. Pure. */
	static int fascia(long day, double hour) {
		if (CityCalendar.weekday(day) > 4 || CityCalendar.holiday(day) || DailyEvents.christmas(day) || it.trapanimafia.core.provincia.Tempo.mese(day) == 8) {
			return -1;
		}
		return hour >= 9 && hour < 11 ? 0 : hour >= 11 && hour < 13 ? 1 : hour >= 15 && hour < 17 ? 2 : -1;
	}

	/** Whether the professors sit: Wednesday and Friday mornings. Pure. */
	static boolean appello(long day, double hour) {
		return (CityCalendar.weekday(day) == 2 || CityCalendar.weekday(day) == 4) && fascia(day, hour) >= 0 && hour < 13;
	}

	/** The next day on which they sit. Pure. */
	static long prossimoAppello(long day) {
		for (long d = day; d < day + 60; d++) {
			if (appello(d, 10)) {
				return d;
			}
		}
		return -1;
	}

	// ------------------------------------------------------------------ the sheets

	/** The booklet. {@code there} whether one is at the Polo; {@code busy} whether one has had one's lesson of these two hours, {@code sat} one's oral of today. Pure. */
	static Pagina libretto(Studente s, String pre, long day, double hour, boolean there, boolean busy, boolean sat) {
		Pagina.Penna w = new Pagina.Penna().titolo(t("titolo")).piccolo(t("corso"));
		if (s.laurea() >= 0) {
			w.riga().buono(t("dottore", Agenda.data(s.laurea()))).dato(t("voto_finale"), Component.literal(s.finale() == Esame.CENTODIECI_E_LODE ? "110 e lode" : s.finale() + "/110")).piccolo(t("tesi." + s.tesi()));
		} else if (!s.studia()) {
			w.riga().testo(t("che")).dato(t("tassa"), Component.literal(Money.format(tassa()))).piccolo(t("tassa_nota"));
			if (there) {
				return w.tasto(t("tasto.iscriviti"), pre + ":iscriviti").pagina(pre);
			}
			return w.tasto(t("tasto.portami"), pre + ":portami").pagina(pre);
		} else if (!s.voti().isEmpty()) {
			w.dato(t("media"), Component.literal(String.format(java.util.Locale.ITALY, "%.1f", Esame.media(s.voti().values()) / 100.0)));
		}
		for (String m : Esame.MATERIE) {
			Integer mark = s.voti().get(m);
			w.riga().dato(t(m), mark != null ? Component.literal(mark == Esame.LODE ? "30 e lode" : String.valueOf(mark)) : t("lezioni", s.quante(m), Esame.LEZIONI));
			if (mark != null || !s.studia()) {
				continue;
			}
			if (s.prossima(m) >= 0) {
				if (there && fascia(day, hour) >= 0 && !busy) {
					w.tasto(t("tasto.lezione"), pre + ":segui/" + m);
				}
			} else if (there && appello(day, hour) && !sat) {
				w.tasto(t("tasto.esame"), pre + ":esame/" + m);
			} else {
				w.piccolo(t("appello", Agenda.data(prossimoAppello(appello(day, 10) && (sat || hour >= 13) ? day + 1 : day))));
			}
		}
		if (s.studia() && s.finiti()) {
			w.riga();
			if (s.tesi() < 0) {
				w.testo(t("scegli_tesi", Money.format(bollo())));
				for (int k = 0; k < TESI; k++) {
					w.tasto(t("tesi." + k), pre + ":tesi/" + k);
				}
			} else {
				w.buono(t("discute", Agenda.data(s.discute()))).piccolo(t("tesi." + s.tesi()));
			}
		}
		if (s.studia()) {
			w.riga().piccolo(t(there ? busy ? "prossima_ora" : "orari" : "orari"));
			if (!there) {
				w.tasto(t("tasto.portami"), pre + ":portami");
			}
		}
		return w.pagina(pre);
	}

	/** A lesson: the blackboard, three things, and what the professor says besides. Pure. */
	static Pagina lezione(String subject, int lesson, String pre) {
		Pagina.Penna w = new Pagina.Penna().titolo(t(subject)).piccolo(t("lezione_n", lesson + 1, Esame.LEZIONI)).disegno(Lavagna.di(subject, lesson));
		for (int k = 0; k < Esame.PER_LEZIONE; k++) {
			w.testo(t(subject + "." + (lesson * Esame.PER_LEZIONE + k) + ".fatto"));
		}
		return w.piccolo(t(subject + ".battuta." + lesson)).tasto(t("tasto.appunti"), pre + ":fatta").pagina(pre);
	}

	/** Before the professor. Pure. */
	static Pagina orale(Orale o) {
		Pagina.Penna w = new Pagina.Penna().titolo(t(o.materia));
		if (!o.ultima.isEmpty()) {
			Component said = t("ultima." + o.ultima + "." + Math.floorMod(o.seme + o.n, 3L));
			if (o.ultima.equals("bene")) {
				w.buono(said);
			} else {
				w.male(said).piccolo(t("era", t(o.materia + "." + Esame.domande(o.seme)[o.n - 1] + ".risposta.0")));
			}
			w.riga();
		}
		if (!o.finito()) {
			int q = Esame.domande(o.seme)[o.n];
			w.piccolo(t("domanda_n", o.n + 1, Esame.DOMANDE)).testo(t(o.materia + "." + q + ".domanda"));
			int[] order = Esame.ordine(o.seme, o.n);
			for (int k = 0; k < Esame.RISPOSTE; k++) {
				w.tasto(t(o.materia + "." + q + ".risposta." + order[k]), ESAME + ":" + k);
			}
			return w.piccolo(t("in_fretta", Esame.SILENZIO)).pagina(ESAME);
		}
		int mark = o.voto();
		if (mark == 0) {
			return w.male(t("bocciato." + Math.floorMod(o.seme, 3L))).tasto(t("tasto.torno"), ESAME + ":rifiuta").pagina(ESAME);
		}
		return w.testo(t("proposta." + (mark >= 30 ? "alta" : mark >= 24 ? "media" : "bassa"), mark == Esame.LODE ? "30 e lode" : String.valueOf(mark))).tasto(t("tasto.accetto"), ESAME + ":accetta").tasto(t("tasto.rifiuto"), ESAME + ":rifiuta").pagina(ESAME);
	}

	static long tassa() {
		return (long) Dati.numero("studi", "iscrizione");
	}

	static long bollo() {
		return (long) Dati.numero("studi", "bollo_tesi");
	}

	// ------------------------------------------------------------------ what one does

	static void register() {
		DATO.identifier();
		DialogueOptions.register(new Polo());
		for (String name : List.of(APP, FOGLIO)) {
			Pagine.Libro book = new Pagine.Libro() {
				@Override
				public Pagina pagina(ServerPlayer p, String about) {
					long day = Vita.giorno(p);
					double hour = Vita.ora(p);
					return libretto(di(p), name, day, hour, la(p), SEGUITE.getOrDefault(p.getUUID(), -1L) == day * 10 + fascia(day, hour), SOSTENUTI.getOrDefault(p.getUUID(), -1L) == day);
				}

				@Override
				public void tasto(ServerPlayer p, String about, String action) {
					preme(p, action);
				}
			};
			if (name.equals(APP)) {
				Pagine.app(name, book);
			} else {
				Pagine.register(name, book);
			}
		}
		Pagine.register(LEZIONE, new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				int at = about.indexOf('/');
				return at < 0 ? null : lezione(about.substring(0, at), Integer.parseInt(about.substring(at + 1)), LEZIONE);
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				int at = about.indexOf('/');
				if (action.equals("fatta") && at > 0) {
					ascoltata(p, about.substring(0, at), Integer.parseInt(about.substring(at + 1)));
				}
			}
		});
		Pagine.register(ESAME, new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				Orale o = ORALI.get(p.getUUID());
				return o == null ? null : orale(o);
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				Orale o = ORALI.get(p.getUUID());
				if (o == null) {
					return;
				}
				long now = p.level().getGameTime();
				if (!o.finito() && action.matches("[0-2]")) {
					o.risponde(Integer.parseInt(action), (now - o.da) / 20.0);
					o.da = now;
				} else if (o.finito() && (action.equals("accetta") || action.equals("rifiuta"))) {
					ORALI.remove(p.getUUID());
					Pagine.chiudi(p);
					chiude(p, o, action.equals("accetta"));
				}
			}
		});
	}

	private static void preme(ServerPlayer p, String action) {
		long day = Vita.giorno(p);
		double hour = Vita.ora(p);
		Studente s = di(p);
		String[] what = action.split("/");
		switch (what[0]) {
			case "portami" -> {
				OurPlaces.Place at = luogo();
				if (at != null) {
					Pagine.portami(p, Component.literal(OurPlaces.POLO), at.doorX(), at.doorZ());
				}
			}
			case "iscriviti" -> {
				if (s.iscritto() < 0 && la(p)) {
					if (!EconomyService.pay(p, tassa(), "trapani_mafia.ledger.universita", OurPlaces.POLO)) {
						Vita.sotto(p, ChatFormatting.YELLOW, "anagrafe.msg.soldi");
						return;
					}
					metti(p, s.iscrive(day));
					Vita.scrive(p, ChatFormatting.GREEN, "studi.iscritto");
				}
			}
			case "segui" -> {
				int slot = fascia(day, hour);
				if (what.length > 1 && Esame.MATERIE.contains(what[1]) && s.studia() && s.prossima(what[1]) >= 0 && slot >= 0 && la(p) && SEGUITE.getOrDefault(p.getUUID(), -1L) != day * 10 + slot) {
					SEGUITE.put(p.getUUID(), day * 10 + slot);
					Pagine.mostra(p, LEZIONE + ":" + what[1] + "/" + s.prossima(what[1]));
				}
			}
			case "esame" -> {
				if (what.length > 1 && s.pronto(what[1]) && appello(day, hour) && la(p) && SOSTENUTI.getOrDefault(p.getUUID(), -1L) != day) {
					SOSTENUTI.put(p.getUUID(), day);
					ORALI.put(p.getUUID(), new Orale(what[1], CityHash.mix(day * 577 + p.getUUID().getLeastSignificantBits() + what[1].hashCode()), p.level().getGameTime()));
					Pagine.mostra(p, ESAME + ":");
				}
			}
			case "tesi" -> {
				int k = Integer.parseInt(what[1]);
				if (s.studia() && s.finiti() && s.tesi() < 0 && k >= 0 && k < TESI) {
					if (!EconomyService.pay(p, bollo(), "trapani_mafia.ledger.universita", OurPlaces.POLO)) {
						Vita.sotto(p, ChatFormatting.YELLOW, "anagrafe.msg.soldi");
						return;
					}
					long when = Laurea.prossima(day + 1);
					metti(p, s.sceglie(k, when));
					Agenda.segna(p, when, Laurea.DALLE, K + "agenda");
					Vita.scrive(p, ChatFormatting.GREEN, "studi.tesi_scelta", Agenda.data(when));
				}
			}
			default -> {
			}
		}
	}

	/** A lesson has been listened to, here or read again in a reading room. */
	static void ascoltata(ServerPlayer p, String subject, int lesson) {
		Studente s = di(p);
		if (!Esame.MATERIE.contains(subject) || !s.studia() || s.prossima(subject) != lesson) {
			return;
		}
		Studente now = s.segue(subject, lesson);
		metti(p, now);
		Pagine.chiudi(p);
		Vita.scrive(p, ChatFormatting.AQUA, now.prossima(subject) < 0 ? "studi.pronto" : "studi.appunti", t(subject), Agenda.data(prossimoAppello(Vita.giorno(p))));
	}

	private static void chiude(ServerPlayer p, Orale o, boolean takes) {
		int mark = o.voto();
		if (mark == 0) {
			Vita.scrive(p, ChatFormatting.GOLD, "studi.riprova");
			return;
		}
		if (!takes) {
			Vita.scrive(p, ChatFormatting.GRAY, "studi.rifiutato", Esame.scritto(mark).replace("L", " e lode"));
			return;
		}
		Studente s = di(p).accetta(o.materia, mark);
		metti(p, s);
		Vita.scrive(p, ChatFormatting.GREEN, "studi.verbalizzato", t(o.materia), Esame.scritto(mark).replace("L", " e lode"));
		Vita.suona(p, it.trapanimafia.quotidiano.QuotidianoSuoni.APPLAUSI, 0.4f, 1.1f);
		if (s.finiti()) {
			Vita.scrive(p, ChatFormatting.GOLD, "studi.finiti");
		}
	}

	/** Every second: who teaches, who waits outside with the notes, and whoever keeps silent too long. */
	static void secondo(ServerLevel city, long day, double hour) {
		long now = city.getGameTime();
		for (Map.Entry<UUID, Orale> e : Map.copyOf(ORALI).entrySet()) {
			Orale o = e.getValue();
			if (!(city.getPlayerByUUID(e.getKey()) instanceof ServerPlayer p) || !la(p)) {
				ORALI.remove(e.getKey());
			} else if (!o.finito() && now - o.da > Esame.SILENZIO * 20L) {
				o.risponde(-1, Esame.SILENZIO);
				o.da = now;
				Pagine.mostra(p, ESAME + ":");
			}
		}
		OurPlaces.Place at = luogo();
		if (at == null || fascia(day, hour) < 0 || city.players().stream().noneMatch(p -> Math.hypot(p.getX() - at.doorX(), p.getZ() - at.doorZ()) < 60)) {
			return;
		}
		Premises.Place in = Premises.at(at.doorX(), at.doorZ(), Util.backgroundExecutor());
		if (in != null && !in.posts().isEmpty()) {
			Premises.Spot s = in.posts().getFirst();
			Custodi.tiene(city, "polo/cattedra", 5_000, r -> Custodi.ADULTI.test(r) && r.identity().age() >= 40, s.x(), s.y(), s.z(), s.way(), null, null, null, fascia(day, hour) == 2 ? Gesto.SCRIVE : Gesto.INDICA);
		}
		for (int k = 0; k < 3; k++) { // outside, with the notes; on the days of the orals they say what has been asked
			BlockPos spot = ATerra.cella(city, at.doorX() + (k - 1) * 3 + 1, at.doorZ() + (k % 2 == 0 ? 3 : 4));
			if (spot == null) {
				continue;
			}
			CittadinoEntity c = Custodi.tiene(city, "polo/studente/" + k, 2_500, r -> r.faction.isEmpty() && r.identity().age() >= 19 && r.identity().age() <= 26, spot.getX(), spot.getY(), spot.getZ(), k == 1 ? 0 : k == 0 ? 1 : 3, null, null, null, k == 1 ? Gesto.LEGGE : Gesto.CHIACCHIERA);
			if (c != null && !c.speaking() && city.getRandom().nextInt(30) == 0) {
				Vita.dice(c, "studi.fuori." + (appello(day, hour) ? "appello." : "lezione.") + city.getRandom().nextInt(4));
			}
		}
	}

	private static boolean cattedra(CittadinoEntity npc) {
		return npc.residentId() != null && Custodi.ruolo(npc.residentId()).equals("polo") && Vita.al("polo/cattedra") == npc;
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		if (cattedra(npc)) {
			out.add(new DialogueOptions.Option("polo/libretto", t("opzione"), 2));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		if (!id.equals("polo/libretto")) {
			return null;
		}
		Pagine.mostra(p, FOGLIO + ":");
		return new DialogueOptions.Reply(null, true);
	}

	/** The day of the degrees, as the calendar of the town has it. */
	static Momento giorno() {
		return Momento.di("laurea");
	}
}
