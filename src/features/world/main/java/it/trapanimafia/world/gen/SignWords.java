package it.trapanimafia.world.gen;

import it.trapanimafia.world.city.CityEnums.PoiKind;

import java.util.ArrayList;
import java.util.List;

/** Text of the facade signs: which places have one and how a name is laid out on four short lines. Pure. */
public final class SignWords {
	/** Characters that fit on a line of a wall sign. */
	public static final int LINE = 15;

	/** The look of a sign: warm glowing letters for food and drink, green for health, white for shops, plaques for offices. */
	public enum Group {
		FOOD, HEALTH, SHOP, OFFICE
	}

	private SignWords() {
	}

	/** The sign group of a kind of place, or null for places without a sign (benches, stops, monuments...). */
	public static Group group(PoiKind kind) {
		return switch (kind) {
			case BAR, CAFE, RESTAURANT, FAST_FOOD, ICE_CREAM, PUB, BAKERY, PASTRY, WINE, DELI -> Group.FOOD;
			case PHARMACY, CLINIC, DOCTORS, DENTIST, OPTICIAN -> Group.HEALTH;
			case FISHMONGER, BUTCHER, GREENGROCER, SUPERMARKET, CONVENIENCE, TOBACCO, CLOTHES, SHOES, HAIRDRESSER, BEAUTY,
				 HARDWARE, ELECTRONICS, BOOKS, NEWSAGENT, JEWELRY, FURNITURE, CAR_REPAIR, CAR_DEALER, BICYCLE, FLORIST, GIFT,
				 LAUNDRY, ESTATE_AGENT, TRAVEL_AGENCY, SHOP_OTHER, HOTEL, GUEST_HOUSE, CINEMA, THEATRE, GYM, BANK -> Group.SHOP;
			case POST_OFFICE, POLICE, TOWNHALL, COURTHOUSE, LIBRARY, MUSEUM, SCHOOL, UNIVERSITY, HOSPITAL, LAWYER, NOTARY,
				 FIRE_STATION -> Group.OFFICE;
			default -> null;
		};
	}

	/** What a shop without a name writes over its door, or null for a kind one cannot tell in a word. */
	public static String plain(PoiKind kind) {
		return switch (kind) {
			case BAR -> "Bar";
			case CAFE -> "Caffè";
			case PUB -> "Pub";
			case RESTAURANT -> "Trattoria";
			case FAST_FOOD -> "Tavola calda";
			case ICE_CREAM -> "Gelateria";
			case BAKERY -> "Panificio";
			case PASTRY -> "Pasticceria";
			case FISHMONGER -> "Pescheria";
			case BUTCHER -> "Macelleria";
			case GREENGROCER -> "Frutta e verdura";
			case SUPERMARKET -> "Supermercato";
			case CONVENIENCE -> "Alimentari";
			case DELI -> "Gastronomia";
			case WINE -> "Enoteca";
			case TOBACCO -> "Tabacchi";
			case PHARMACY -> "Farmacia";
			case OPTICIAN -> "Ottica";
			case BANK -> "Banca";
			case POST_OFFICE -> "Ufficio postale";
			case CLOTHES -> "Abbigliamento";
			case SHOES -> "Calzature";
			case HAIRDRESSER -> "Parrucchiere";
			case BEAUTY -> "Centro estetico";
			case HARDWARE -> "Ferramenta";
			case ELECTRONICS -> "Elettronica";
			case BOOKS -> "Libreria";
			case NEWSAGENT -> "Giornali";
			case JEWELRY -> "Gioielleria";
			case FURNITURE -> "Arredamenti";
			case CAR_REPAIR -> "Officina";
			case CAR_DEALER -> "Autosalone";
			case BICYCLE -> "Biciclette";
			case FLORIST -> "Fiori";
			case GIFT -> "Articoli da regalo";
			case LAUNDRY -> "Lavanderia";
			case ESTATE_AGENT -> "Agenzia immobiliare";
			case TRAVEL_AGENCY -> "Agenzia di viaggi";
			case HOTEL -> "Albergo";
			case GUEST_HOUSE -> "Camere";
			case CINEMA -> "Cinema";
			case THEATRE -> "Teatro";
			case GYM -> "Palestra";
			case LAWYER -> "Studio legale";
			case NOTARY -> "Notaio";
			case DOCTORS -> "Studio medico";
			case DENTIST -> "Dentista";
			case CLINIC -> "Ambulatorio";
			case HOSPITAL -> "Ospedale";
			case SCHOOL -> "Scuola";
			case UNIVERSITY -> "Università";
			case LIBRARY -> "Biblioteca";
			case MUSEUM -> "Museo";
			case TOWNHALL -> "Municipio";
			case COURTHOUSE -> "Tribunale";
			case POLICE -> "Polizia";
			case FIRE_STATION -> "Vigili del fuoco";
			default -> null;
		};
	}

	/** The number at the head of a house number ("12/A" is 12), 0 where there is none or it has more than three digits. */
	public static int number(String text) {
		int n = 0;
		for (int i = 0; text != null && i < text.length() && Character.isDigit(text.charAt(i)); i++) {
			n = n * 10 + text.charAt(i) - '0';
			if (n > 999) {
				return 0;
			}
		}
		return n;
	}

	/** How tall the capitals of the typefaces are, and how much of that is left between two lines (ScrittaRenderer). */
	private static final double CAPITAL = 0.7, GAP = 0.42;

	/** How large the letters of some lines come out on a strip; {@code letter} is how wide one is, to the size of the typeface. */
	private static double size(List<String> lines, double wide, double high, double letter) {
		int longest = 1;
		for (String l : lines) {
			longest = Math.max(longest, l.length());
		}
		return Math.min(wide / (longest * letter), high / (CAPITAL * (lines.size() + GAP * (lines.size() - 1))));
	}

	/** The same words in {@code n} lines as even as they come. */
	private static List<String> lines(String[] words, int n) {
		List<String> best = null;
		int least = Integer.MAX_VALUE, total = String.join(" ", words).length();
		for (int limit = total / n; limit <= total && best == null; limit++) {
			List<String> out = new ArrayList<>();
			StringBuilder line = new StringBuilder();
			for (String w : words) {
				if (!line.isEmpty() && line.length() + 1 + w.length() > limit) {
					out.add(line.toString());
					line.setLength(0);
				}
				line.append(line.isEmpty() ? "" : " ").append(w);
			}
			out.add(line.toString());
			if (out.size() <= n && least > limit) {
				best = out;
				least = limit;
			}
		}
		return best;
	}

	/** The lines, up to three, in which some words come out largest on a strip {@code wide} by {@code high}. */
	/**
	 * The offices a building of the map houses besides the name it has there, each with a plaque of its own beside the door (phase 13 [9]): the Palazzo di
	 * Giustizia is the seat of the Tribunale and of the Procura (their sites, «dove siamo»).
	 */
	public static List<String> offices(long osmRef) {
		return osmRef == 713765710L ? List.of("Tribunale di Trapani", "Procura della Repubblica presso il Tribunale di Trapani") : List.of();
	}

	public static List<String> fit(String text, double wide, double high, double letter) {
		String[] words = text.trim().split("\\s+");
		List<String> best = List.of(text.trim());
		for (int n = 2; n <= Math.min(3, words.length); n++) {
			List<String> lines = lines(words, n);
			if (size(lines, wide, high, letter) > size(best, wide, high, letter) * 1.02) {
				best = lines;
			}
		}
		return List.copyOf(best);
	}

	private static final java.util.Set<String> WAYS = java.util.Set.of("via", "viale", "vicolo", "corso", "piazza", "piazzetta", "piazzale", "largo", "lungomare", "strada", "salita",
			"scalinata", "cortile", "contrada", "traversa", "molo", "passeggiata", "rampa", "vico", "discesa");

	/** The name of a street as it is cut on its plaque: what it is on the first line, whose it is under it. */
	public static List<String> street(String name, double wide, double high, double letter) {
		String[] words = name.trim().split("\\s+", 2);
		if (words.length < 2 || !WAYS.contains(words[0].toLowerCase(java.util.Locale.ROOT))) {
			return fit(name, wide, high, letter);
		}
		List<String> best = null;
		String[] rest = words[1].split("\\s+");
		for (int n = 1; n <= Math.min(2, rest.length); n++) {
			List<String> lines = new ArrayList<>(lines(rest, n));
			lines.addFirst(words[0]);
			if (best == null || size(lines, wide, high, letter) > size(best, wide, high, letter) * 1.02) {
				best = lines;
			}
		}
		return List.copyOf(best);
	}

	/** Splits a name into at most four lines of about {@link #LINE} characters, word by word. */
	public static List<String> wrap(String text) {
		List<String> lines = new ArrayList<>();
		StringBuilder line = new StringBuilder();
		for (String word : text.trim().split("\\s+")) {
			if (word.isEmpty()) {
				continue;
			}
			if (line.length() > 0 && line.length() + 1 + word.length() > LINE) {
				lines.add(line.toString());
				line.setLength(0);
			}
			if (line.length() > 0) {
				line.append(' ');
			}
			line.append(word.length() > LINE + 3 ? word.substring(0, LINE) + "." : word);
		}
		if (line.length() > 0) {
			lines.add(line.toString());
		}
		if (lines.size() > 4) {
			List<String> cut = new ArrayList<>(lines.subList(0, 4));
			cut.set(3, cut.get(3) + "...");
			return cut;
		}
		return lines;
	}
}
