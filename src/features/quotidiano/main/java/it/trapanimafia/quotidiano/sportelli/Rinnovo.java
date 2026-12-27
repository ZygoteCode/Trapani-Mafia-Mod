package it.trapanimafia.quotidiano.sportelli;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.Oggi;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.quotidiano.Dati;
import it.trapanimafia.quotidiano.Vita;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.compra.Disegno;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.usi.quartiere.Vista;
import it.trapanimafia.world.gen.CityHash;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The licence of who has driven for fifty years (phase 32 [AD-86]): after seventy one is looked at every three years, after eighty every two. The day before they want to try, with the chart of the optician pinned on a door: they say
 * the letters, the player says whether they are right. What one tells them afterwards counts more than the letters. Server thread.
 */
final class Rinnovo implements DialogueOptions.Provider {
	static final String KIND = "rinnovo", T = "trapani_mafia.rinnovo.";
	static final int LETTERE = 5;
	private static final Oggi FATTO = new Oggi("rinnovo_patente");

	/** A trial: what they read, which are right, what the player has said of it. */
	static final class Prova {
		final UUID chi;
		final String nome;
		final long seme;
		int n, giusti, storti;
		Boolean ultima;

		Prova(UUID chi, String nome, long seme) {
			this.chi = chi;
			this.nome = nome;
			this.seme = seme;
		}

		private long tiro(int salt, int of) {
			return Math.floorMod(CityHash.mix(seme + salt * 7_919L), (long) of);
		}

		/** The row and the place of a letter, from the third row down. */
		int riga(int k) {
			return Math.min(Vista.RIGHE.length - 1, 2 + k);
		}

		int posto(int k) {
			return (int) tiro(k, Vista.RIGHE[riga(k)].length());
		}

		char vera(int k) {
			return Vista.RIGHE[riga(k)].charAt(posto(k));
		}

		/** Whether they see it: the smaller the harder. */
		boolean vede(int k) {
			return tiro(40 + k, 100) < 92 - 15 * k;
		}

		/** What they say: the letter, or one that is like it. */
		char dice(int k) {
			char right = vera(k);
			if (vede(k)) {
				return right;
			}
			for (String like : new String[] {"EFB", "OCQ", "IL", "NMU", "PRB", "TI", "SZ", "VAU", "ZS"}) {
				int at = like.indexOf(right);
				if (at >= 0) {
					return like.charAt((at + 1) % like.length());
				}
			}
			return 'E';
		}

		/** The player says whether it was right. */
		void risponde(boolean right) {
			boolean was = dice(n) == vera(n);
			ultima = was == right;
			giusti += ultima ? 1 : 0;
			storti += was ? 0 : 1;
			n++;
		}

		boolean finita() {
			return n >= LETTERE;
		}
	}

	private static final Map<UUID, Prova> PROVE = new HashMap<>();

	private Rinnovo() {
	}

	static void clear() {
		PROVE.clear();
	}

	/** Every how many years somebody has to be looked at. */
	static int anni(int age) {
		return (int) Dati.fascia(age, "sportelli", "patente", "anni");
	}

	/** Whether the licence of somebody falls due in the days about this one: once every so many years, always on the same day. Pure. */
	static boolean scade(UUID who, int age, long day) {
		if (age < 70 || age > 88) {
			return false;
		}
		long every = (long) anni(age) * CityCalendar.CYCLE, at = Math.floorMod(CityHash.mix(who.getMostSignificantBits() ^ 0x9A7E7L), every);
		long left = Math.floorMod(at - day, every);
		return left < 4;
	}

	static void register() {
		DialogueOptions.register(new Rinnovo());
		Pagine.register(KIND, new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				Prova t = PROVE.get(p.getUUID());
				return t == null ? null : Rinnovo.pagina(t);
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				Prova t = PROVE.get(p.getUUID());
				if (t == null) {
					return;
				}
				if (!t.finita()) {
					t.risponde(action.equals("si"));
				} else {
					consiglia(p, t, action);
				}
			}
		});
	}

	/** What the player advises: glasses, somebody who drives at night, the bus; or nothing. */
	private static void consiglia(ServerPlayer p, Prova t, String how) {
		PROVE.remove(p.getUUID());
		Pagine.chiudi(p);
		Resident r = ResidentsFeature.resident(t.chi);
		boolean good = how.equals("occhiali") || how.equals("bus") || how.equals("bene") && t.storti == 0;
		Vita.affetto(p, r, good ? 6 : how.equals("bene") ? 1 : 0);
		Vita.dice(r == null ? null : ResidentsFeature.director().entityOf(t.chi), "rinnovo.dice." + how);
		it.trapanimafia.core.TrapaniScheduler.later(20 * 50, server -> { // the day of the visit, told on the telephone
			if (!p.hasDisconnected() && r != null) {
				String end = t.storti == 0 ? "rinnovata" : how.equals("occhiali") ? "occhiali" : how.equals("bus") ? "bus" : "limitata";
				PhoneService.notify(p, Component.literal(r.identity().firstName()), t.chi.toString(), Component.translatable(T + "sms." + end, anni(r.identity().age())));
			}
		});
	}

	/** The chart and what they say. Pure. */
	static Pagina pagina(Prova t) {
		int w = Disegno.LARGO;
		Disegno d = new Disegno(84).pieno(0, 0, w, 84, 0xCDB892).pieno(38, 2, 142, 82, 0xFDFCF6).cornice(38, 2, 142, 82, 0x8A6A3E);
		for (int k = 0; k < Vista.RIGHE.length; k++) {
			String row = String.join(" ", Vista.RIGHE[k].split(""));
			d.parola(90 - row.length() * 3, 5 + 11 * k, row, !t.finita() && k == t.riga(t.n) ? 0xC2352B : 0x24262B);
		}
		Pagina.Penna p = new Pagina.Penna().titolo(Component.translatable(T + "titolo", t.nome)).disegno(d);
		if (t.ultima != null) {
			p.piccolo(Component.translatable(T + (t.ultima ? "visto" : "distratto")));
		}
		if (!t.finita()) {
			p.testo(Component.translatable(T + "legge", t.riga(t.n) + 1, t.posto(t.n) + 1, String.valueOf(t.dice(t.n))));
			return p.tasto(Component.translatable(T + "giusta"), KIND + ":si").tasto(Component.translatable(T + "sbagliata"), KIND + ":no").pagina(KIND);
		}
		p.testo(Component.translatable(T + (t.storti == 0 ? "tutto" : t.storti < 3 ? "quasi" : "poco"), LETTERE - t.storti, LETTERE)).riga();
		for (String how : t.storti == 0 ? List.of("bene", "bus") : List.of("occhiali", "bus", "bene")) {
			p.tasto(Component.translatable(T + "consiglio." + how), KIND + ":" + how);
		}
		return p.pagina(KIND);
	}

	@Override
	public void collect(ServerPlayer p, it.trapanimafia.residents.entity.CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		long day = Vita.giorno(p);
		if (r.profession() == Profession.PENSIONATO && r.faction.isEmpty() && scade(r.id(), r.identity().age(), day) && day - FATTO.getOrDefault(r.id(), Long.MIN_VALUE / 2) > CityCalendar.CYCLE) {
			out.add(new DialogueOptions.Option("rinnovo/prova", Component.translatable(T + "opzione"), 25));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, it.trapanimafia.residents.entity.CittadinoEntity npc, Resident r, String id) {
		if (!id.equals("rinnovo/prova")) {
			return null;
		}
		long day = Vita.giorno(p);
		FATTO.put(r.id(), day);
		PROVE.put(p.getUUID(), new Prova(r.id(), r.identity().firstName(), CityHash.mix(r.id().getLeastSignificantBits() ^ day * 13)));
		npc.face(p, 400);
		Pagine.mostra(p, KIND + ":");
		Vita.sotto(p, ChatFormatting.AQUA, "rinnovo.come");
		return new DialogueOptions.Reply(Spoken.key(T + "chiede", r.identity().age()), true);
	}
}
