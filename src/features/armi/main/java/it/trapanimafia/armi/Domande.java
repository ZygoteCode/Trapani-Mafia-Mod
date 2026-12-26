package it.trapanimafia.armi;

import it.trapanimafia.armi.Fauna.Specie;
import it.trapanimafia.armi.Fauna.Stato;
import it.trapanimafia.world.gen.CityHash;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.SplittableRandom;

/**
 * The archive of the questions (phase 29 [AR-8, AR-16]): some written by hand on the rules, on safety, on first aid, on how one behaves; the others made from the table of the animals and from the calendar, so that they stay right when those
 * change. Never one on how something works. The first answer of each is the right one until the sheet is made. Pure.
 */
final class Domande {
	static final String K = "trapani_mafia.armi.esame.";

	enum Materia {
		/** How many are written by hand, and how many are on a sheet of twenty. */
		NORME(28, 5), SICUREZZA(26, 5), SOCCORSO(14, 2), ETICA(16, 2), FAUNA(0, 6);

		final int scritte, nel_foglio;

		Materia(int written, int onSheet) {
			scritte = written;
			nel_foglio = onSheet;
		}

		String id() {
			return name().toLowerCase(Locale.ROOT);
		}

		Component nome() {
			return Component.translatable(K + "materia." + id());
		}
	}

	/** One question: what is asked, the plate of an animal or null, three answers, which of them is right. */
	record Domanda(String id, Materia materia, Component testo, String tavola, List<Component> risposte, int giusta) {
		/** The same with its answers in another order. */
		Domanda mischiata(SplittableRandom rng) {
			int turn = rng.nextInt(3);
			boolean swap = rng.nextBoolean();
			int[] order = swap ? new int[] {turn, (turn + 2) % 3, (turn + 1) % 3} : new int[] {turn, (turn + 1) % 3, (turn + 2) % 3};
			List<Component> all = new ArrayList<>();
			int right = 0;
			for (int k = 0; k < 3; k++) {
				all.add(risposte.get(order[k]));
				right = order[k] == giusta ? k : right;
			}
			return new Domanda(id, materia, testo, tavola, all, right);
		}
	}

	private static volatile List<Domanda> archivio;

	private Domande() {
	}

	private static Component t(String key, Object... args) {
		return Component.translatable(K + key, args);
	}

	private static Domanda scritta(Materia m, int n) {
		String key = m.id() + "." + n;
		return new Domanda(key, m, t(key), null, List.of(t(key + ".1"), t(key + ".2"), t(key + ".3")), 0);
	}

	/** Everything there is to be asked. */
	static List<Domanda> tutte() {
		List<Domanda> known = archivio;
		if (known != null) {
			return known;
		}
		List<Domanda> out = new ArrayList<>();
		for (Materia m : Materia.values()) {
			for (int n = 0; n < m.scritte; n++) {
				out.add(scritta(m, n));
			}
		}
		for (Specie s : Fauna.tutte()) {
			SplittableRandom rng = new SplittableRandom(CityHash.mix(s.id().hashCode() * 31L));
			out.add(sagoma(s, rng));
			out.add(stato(s));
			out.add(dove(s));
			out.add(ora(s));
			if (s.stato() == Stato.TUTELATA) {
				out.add(tutelata(s, rng));
			}
			Calendario.Apertura open = Calendario.di(s.id());
			if (open != null) {
				out.add(periodo(s, open));
				if (open.giorno() < Calendario.CAPI) {
					out.add(carniere(s, open));
				}
			}
		}
		return archivio = List.copyOf(out);
	}

	private static Domanda fauna(String kind, Specie s, Component text, boolean plate, List<Component> answers) {
		return new Domanda("fauna." + kind + "." + s.id(), Materia.FAUNA, text, plate ? s.id() : null, answers, 0);
	}

	/** Its picture: which one is it? The two others are of the same class, birds with birds. */
	private static Domanda sagoma(Specie s, SplittableRandom rng) {
		List<Specie> like = new ArrayList<>(Fauna.tutte().stream().filter(o -> o.uccello() == s.uccello() && o != s).toList());
		Specie a = like.remove(rng.nextInt(like.size())), b = like.get(rng.nextInt(like.size()));
		return fauna("sagoma", s, t("fauna.sagoma"), true, List.of(s.nome(), a.nome(), b.nome()));
	}

	private static Domanda stato(Specie s) {
		List<Component> all = new ArrayList<>();
		all.add(Component.translatable(s.stato().key()));
		for (Stato other : Stato.values()) {
			if (other != s.stato()) {
				all.add(Component.translatable(other.key()));
			}
		}
		return fauna("stato", s, t("fauna.stato", s.nome()), true, all);
	}

	/** Where nobody would look for what lives in each place. */
	private static final Map<String, String> ALTROVE = Map.of("bosco", "ruderi", "oliveto", "rocce", "stoppie", "bosco", "prato", "ruderi", "macchia", "ruderi", "rocce", "oliveto", "ruderi", "bosco", "acqua", "bosco");

	private static Domanda dove(Specie s) {
		String home = s.habitat().getFirst();
		return fauna("dove", s, t("fauna.dove", s.nome()), false, List.of(luogo(home), luogo(home.equals("acqua") ? "stoppie" : "acqua"), luogo(ALTROVE.get(home))));
	}

	static Component luogo(String habitat) {
		return Component.translatable("trapani_mafia.armi.fauna.habitat." + habitat);
	}

	static Component momento(String hours) {
		return Component.translatable("trapani_mafia.armi.fauna.ore." + hours);
	}

	private static Domanda ora(Specie s) {
		String[] wrong = switch (s.ore()) {
			case "alba" -> new String[] {"caldo", "vento"};
			case "giorno" -> new String[] {"notte", "vento"};
			case "notte" -> new String[] {"giorno", "caldo"};
			default -> new String[] {"notte", "caldo"};
		};
		return fauna("ora", s, t("fauna.ora", s.nome()), false, List.of(momento(s.ore()), momento(wrong[0]), momento(wrong[1])));
	}

	private static Domanda tutelata(Specie s, SplittableRandom rng) {
		List<Specie> open = new ArrayList<>(Fauna.tutte().stream().filter(o -> o.stato() == Stato.CACCIABILE).toList());
		Specie a = open.remove(rng.nextInt(open.size())), b = open.get(rng.nextInt(open.size()));
		return fauna("tutelata", s, t("fauna.tutelata"), false, List.of(s.nome(), a.nome(), b.nome()));
	}

	/** «from September to January». */
	static Component mesi(int from, int to) {
		return t("fauna.mesi", Component.translatable("trapani_mafia.mese." + from), Component.translatable("trapani_mafia.mese." + to));
	}

	private static Domanda periodo(Specie s, Calendario.Apertura open) {
		return fauna("periodo", s, t("fauna.periodo", s.nome()), false, List.of(mesi(Calendario.mese(open.dal()), Calendario.mese(open.al())), mesi(2, 5), mesi(6, 8)));
	}

	private static Domanda carniere(Specie s, Calendario.Apertura open) {
		int n = open.giorno();
		return fauna("carniere", s, t("fauna.carniere", s.nome()), false, List.of(Component.literal(String.valueOf(n)), Component.literal(String.valueOf(n * 4)), Component.literal(String.valueOf(n * 10))));
	}

	// ------------------------------------------------------------------ the sheets

	/** So many of a subject, never the same twice; {@code seed} says which. */
	static List<Domanda> pesca(Materia m, int many, long seed) {
		List<Domanda> left = new ArrayList<>(tutte().stream().filter(d -> d.materia == m).toList()), out = new ArrayList<>();
		SplittableRandom rng = new SplittableRandom(CityHash.mix(seed ^ m.ordinal() * 0x9E3779B97F4A7C15L));
		List<String> animals = new ArrayList<>();
		while (out.size() < many && !left.isEmpty()) {
			Domanda d = left.remove(rng.nextInt(left.size()));
			String animal = m == Materia.FAUNA ? d.id.substring(d.id.lastIndexOf('.') + 1) : "";
			if (m == Materia.FAUNA && animals.contains(animal)) {
				continue; // another animal each time: the picture of one would answer the question on its name
			}
			animals.add(animal);
			out.add(d.mischiata(rng));
		}
		return out;
	}

	/** The twenty of an exam: so many of each subject, one subject after the other. */
	static List<Domanda> foglio(long seed) {
		List<Domanda> out = new ArrayList<>();
		for (Materia m : Materia.values()) {
			out.addAll(pesca(m, m.nel_foglio, seed));
		}
		return List.copyOf(out);
	}
}
