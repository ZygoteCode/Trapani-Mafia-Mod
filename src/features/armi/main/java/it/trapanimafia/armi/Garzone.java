package it.trapanimafia.armi;

import it.trapanimafia.phone.Agenda;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.gen.NameBank;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.sanita.Custodi;
import it.trapanimafia.usi.Maestri;
import it.trapanimafia.world.gen.OurPlaces;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.SplittableRandom;
import java.util.UUID;

/**
 * The shop-boy of a gunsmith (phase 29 [AR-40]): two hours at the counter, as in every trade of the catalogue. Somebody comes, asks for something, puts a paper down; one reads it and says whether it may be sold, and what is sold is written in the
 * book, on the right line. Without the paper nothing goes over the counter, whoever asks. Server thread, but for what is pure.
 */
final class Garzone {
	static final String K = "trapani_mafia.armi.garzone.", MESTIERE = "armiere";

	/** Whether it may be sold, and if not why. */
	enum Perche {
		SI, SENZA, SCADUTA, ALTRUI, ALTRA;

		String key() {
			return K + "perche." + name().toLowerCase(java.util.Locale.ROOT);
		}
	}

	/**
	 * Who stands at the counter.
	 *
	 * @param cosa  what they ask for, as it is called in the shop; {@code carta} the paper they show, or null
	 * @param scade the day it runs out, or -1; {@code intestata} the name that is on it
	 */
	record Cliente(String nome, String cosa, Documento carta, long scade, String intestata, Perche giusto) {
		/** Whether what they ask for is written in the book. */
		boolean aRegistro() {
			return cosa.startsWith("scatola_");
		}
	}

	/** What anybody may buy, and what takes a paper. */
	static final List<String> LIBERE = List.of("cuffie", "giubbino", "kit"), CON_CARTA = List.of("scatola_tiro", "scatola_caccia");

	private static final class Banco {
		final long giorno;
		int fatti, giusti, sbagli;
		Cliente ora;
		boolean registro;
		long prossimo;
		String detto = "";

		Banco(long day) {
			giorno = day;
		}
	}

	private static final Map<UUID, Banco> BANCHI = new HashMap<>();

	private Garzone() {
	}

	static void clear() {
		BANCHI.clear();
	}

	static int quanti(String what) {
		return Dati.leggi("garzone").get(what).getAsInt();
	}

	// ------------------------------------------------------------------ who comes. Pure

	/** Somebody at the counter on a day: always the same for the same seed. Half of them may have what they ask for. */
	static Cliente cliente(long seed, long day) {
		SplittableRandom rng = new SplittableRandom(it.trapanimafia.world.gen.CityHash.mix(seed));
		String name = nome(rng), other = nome(rng);
		while (other.equals(name)) {
			other = nome(rng);
		}
		if (rng.nextInt(6) == 0) {
			return new Cliente(name, LIBERE.get(rng.nextInt(LIBERE.size())), null, -1, "", Perche.SI);
		}
		String what = CON_CARTA.get(rng.nextInt(2));
		Documento good = what.equals("scatola_tiro") || rng.nextInt(3) == 0 ? Documento.PORTO_SPORTIVO : Documento.PORTO_CACCIA;
		long until = day + 1 + rng.nextInt(130);
		return switch (rng.nextInt(8)) {
			case 0 -> new Cliente(name, what, null, -1, "", Perche.SENZA);
			case 1 -> new Cliente(name, what, good, day - 1 - rng.nextInt(60), name, Perche.SCADUTA);
			case 2 -> new Cliente(name, what, good, until, other, Perche.ALTRUI);
			case 3 -> new Cliente(name, what, what.equals("scatola_tiro") && rng.nextBoolean() ? Documento.PORTO_CACCIA : rng.nextBoolean() ? Documento.TESSERA : Documento.ASSICURAZIONE, until, name, Perche.ALTRA);
			default -> new Cliente(name, what, good, until, name, Perche.SI);
		};
	}

	private static String nome(SplittableRandom rng) {
		boolean female = rng.nextInt(4) == 0;
		return NameBank.firstName(female, 24 + rng.nextInt(46), rng) + " " + NameBank.surname(rng);
	}

	/** The three things one may answer: that it may be sold, and two reasons why not; where there is one, it is among them. */
	static List<Perche> risposte(Cliente c, long seed) {
		SplittableRandom rng = new SplittableRandom(it.trapanimafia.world.gen.CityHash.mix(seed * 31 + 7));
		List<Perche> no = new ArrayList<>(List.of(Perche.SENZA, Perche.SCADUTA, Perche.ALTRUI, Perche.ALTRA));
		if (c.carta == null) {
			no.remove(Perche.SCADUTA);
			no.remove(Perche.ALTRUI);
		} else {
			no.remove(Perche.SENZA);
		}
		List<Perche> out = new ArrayList<>();
		if (c.giusto != Perche.SI) {
			out.add(c.giusto);
			no.remove(c.giusto);
		}
		while (out.size() < 2) {
			out.add(no.remove(rng.nextInt(no.size())));
		}
		if (rng.nextBoolean()) {
			out.add(out.removeFirst());
		}
		out.addFirst(Perche.SI);
		return out;
	}

	/** The three lines one may write in the book: {whose, what}; the right one is where {@link #giusta} says. */
	static List<String[]> righe(Cliente c, long seed) {
		SplittableRandom rng = new SplittableRandom(it.trapanimafia.world.gen.CityHash.mix(seed * 31 + 11));
		String other = nome(rng);
		List<String[]> out = new ArrayList<>(List.of(new String[] {other.equals(c.nome) ? "—" : other, c.cosa}, new String[] {c.nome, c.cosa.equals("scatola_tiro") ? "scatola_caccia" : "scatola_tiro"}));
		out.add(giusta(seed), new String[] {c.nome, c.cosa});
		return out;
	}

	static int giusta(long seed) {
		return (int) Math.floorMod(it.trapanimafia.world.gen.CityHash.mix(seed * 31 + 13), 3L);
	}

	// ------------------------------------------------------------------ the page. Pure

	private static Component t(String key, Object... args) {
		return Component.translatable(K + key, args);
	}

	private static Component data(long day) {
		return Component.translatable("trapani_mafia.armi.verifica.data", Agenda.breve(day), Math.floorDiv(day, (long) it.trapanimafia.core.CityCalendar.CYCLE) + 1);
	}

	/** A thing as one asks for it, with its article; {@link #breve} as one writes it on a line. */
	static Component cosa(String what) {
		return t("cosa." + what);
	}

	private static Component breve(String what) {
		return t("breve." + what);
	}

	/** Who is at the counter, what they want, the paper on it. */
	static Pagina banco(Cliente c, long seed, long day, String said) {
		Pagina.Penna w = new Pagina.Penna().titolo(t("titolo"));
		if (!said.isEmpty()) {
			w.piccolo(t("detto." + said));
		}
		w.testo(t("chiede", c.nome, cosa(c.cosa))).dato(t("oggi"), data(day));
		if (c.carta == null) {
			w.avviso(t(c.aRegistro() ? "niente_carta" : "niente_serve"));
		} else {
			w.avviso(t("mostra", Component.translatable(c.carta.key()))).dato(t("intestata"), Component.literal(c.intestata)).dato(t("scade"), data(c.scade));
		}
		for (Perche p : risposte(c, seed)) {
			w.tasto(Component.translatable(p.key()), "garzone:dice/" + p.name().toLowerCase(java.util.Locale.ROOT));
		}
		return w.pagina("garzone");
	}

	/** The book: one of the three lines is the right one. */
	static Pagina libro(Cliente c, long seed) {
		Pagina.Penna w = new Pagina.Penna().titolo(t("registro")).testo(t("registro.testo", c.nome, cosa(c.cosa)));
		List<String[]> all = righe(c, seed);
		for (int k = 0; k < all.size(); k++) {
			w.tasto(t("riga", all.get(k)[0], breve(all.get(k)[1])), "garzone:riga/" + k);
		}
		return w.pagina("garzone");
	}

	// ------------------------------------------------------------------ in the shop

	static void register() {
		Maestri.register(r -> {
			String key = Custodi.chiave(r.id());
			Armerie.Bottega b = key == null || !key.startsWith("armeria/") || !Parte.ARMERIE.acceso() ? null : Armerie.di(key.substring(8));
			OurPlaces.Place at = b == null ? null : Armerie.luogo(b);
			return at == null ? null : new Maestri.Bottega(MESTIERE, at.doorX(), at.doorZ(), Armerie.porta(at));
		});
		Pagine.register("garzone", new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				Banco b = BANCHI.get(p.getUUID());
				return b == null || b.ora == null ? Pagina.VUOTA : b.registro ? libro(b.ora, seme(p, b)) : banco(b.ora, seme(p, b), b.giorno, b.detto);
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				Banco b = BANCHI.get(p.getUUID());
				if (b != null && b.ora != null && MESTIERE.equals(Maestri.inTurno(p))) {
					risponde(p, b, action);
				}
			}
		});
	}

	private static long seme(ServerPlayer p, Banco b) {
		return p.getUUID().getLeastSignificantBits() ^ b.giorno * 7919L + b.fatti * 104_729L;
	}

	/** The counter is touched by who works there. @return whether they do: everybody else is served */
	static boolean serve(ServerPlayer p) {
		if (!MESTIERE.equals(Maestri.inTurno(p))) {
			return false;
		}
		long day = Carte.giorno(p), now = p.level().getGameTime();
		Banco b = BANCHI.get(p.getUUID());
		if (b == null || b.giorno != day) {
			b = new Banco(day);
			BANCHI.put(p.getUUID(), b);
		}
		if (b.sbagli >= quanti("sbagli")) {
			p.sendOverlayMessage(t("basta").copy().withStyle(ChatFormatting.YELLOW));
			return true;
		}
		if (b.ora == null) {
			if (b.fatti >= quanti("clienti") || now < b.prossimo) {
				p.sendOverlayMessage(t("nessuno").copy().withStyle(ChatFormatting.GRAY));
				return true;
			}
			b.ora = cliente(seme(p, b), day);
			b.registro = false;
			b.detto = "";
		}
		Pagine.mostra(p, "garzone:");
		return true;
	}

	private static void risponde(ServerPlayer p, Banco b, String action) {
		Armerie.Bottega shop = Armerie.qui(p);
		CittadinoEntity master = shop == null ? null : Armerie.armiere(shop);
		if (!b.registro && action.startsWith("dice/")) {
			boolean right = b.ora.giusto.name().equalsIgnoreCase(action.substring(5));
			if (!right) {
				sbaglia(p, b, master, "sbaglio." + b.ora.giusto.name().toLowerCase(java.util.Locale.ROOT));
			} else if (b.ora.giusto == Perche.SI && b.ora.aRegistro()) {
				b.registro = true;
				Pagine.rinfresca(p, "garzone");
				return;
			} else {
				bene(p, b, master, b.ora.giusto == Perche.SI ? "bene.si" : "bene.no");
			}
		} else if (b.registro && action.startsWith("riga/") && action.length() == 6) {
			if (action.charAt(5) - '0' == giusta(seme(p, b))) {
				bene(p, b, master, "bene.registro");
			} else {
				sbaglia(p, b, master, "sbaglio.registro");
			}
		} else {
			return;
		}
		b.fatti++;
		b.ora = null;
		b.registro = false;
		b.prossimo = p.level().getGameTime() + 20L * quanti("ogni");
		Pagine.chiudi(p);
		p.closeContainer();
	}

	private static void bene(ServerPlayer p, Banco b, CittadinoEntity master, String key) {
		b.giusti++;
		Maestri.gesto(p, quanti("vale"));
		p.level().playSound(null, p.blockPosition(), ArmiSuoni.TIMBRO, SoundSource.PLAYERS, 0.7f, 1);
		p.sendSystemMessage(t(key, b.ora.nome).copy().withStyle(ChatFormatting.GREEN));
		if (master != null) {
			master.gesture(Gesto.MANO_A_CARCIOFO);
		}
	}

	private static void sbaglia(ServerPlayer p, Banco b, CittadinoEntity master, String key) {
		b.sbagli++;
		p.sendSystemMessage(t(key, b.ora.nome).copy().withStyle(ChatFormatting.YELLOW));
		if (master != null) {
			master.face(p, 60);
			master.gesture(Gesto.NZU);
			it.trapanimafia.dialogue.Spoken.key(K + (b.sbagli >= quanti("sbagli") ? "mastro.basta" : "mastro." + b.sbagli)).aloud(master, 80);
		}
	}
}
