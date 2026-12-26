package it.trapanimafia.residents.model;

import it.trapanimafia.residents.model.Guardaroba.Pezzo;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.SplittableRandom;

/**
 * What somebody looks like (NC-32, faces and builds by the thousand): the layers that make the picture of the body, one over the other and each with its
 * cloths, the colours of the skin, the hair, the eyes and the lips, the parts of the body that others have not, how broad one is. It all comes out of one
 * number, the same for the server and the clients, that says who it is and how they are dressed: the face never changes, the clothes do with the
 * day, the weather and what one is doing.
 */
public record Aspetto(List<Strato> layers, int skin, int hair, int eyes, int lips, Set<Parte> parts, float breadth, boolean slim) {
	/** A layer and the colours of its two cloths (0xRRGGBB). */
	public record Strato(String name, int a, int b) {
	}

	/** The outfits one turns over in the wardrobe. */
	public static final int OUTFITS = 3;
	/** Child, teenager, young, adult, elder; hot, mild, cold: as the wardrobe writes them. */
	private static final String AGES = "ctyae", WEATHERS = "hmc";

	private static final int[] SKIN = {0xF0CDB0, 8, 0xE8BC98, 20, 0xDFAE88, 26, 0xD39E76, 22, 0xC08A62, 12, 0xA8734E, 5, 0x8A5A3C, 2, 0x6A4330, 2};
	/** The shades of who comes from elsewhere (Origine.skin): olive and brown, dark, fair. The first is the Mediterranean one above. */
	private static final int[][] SKINS = {SKIN, {0xD7A67E, 10, 0xC8956C, 24, 0xB78458, 28, 0xA06E48, 22, 0x87593A, 12, 0x6E4630, 4},
			{0x8A5A3C, 10, 0x744A30, 26, 0x5E3A26, 32, 0x4A2E1E, 24, 0x3A2418, 8}, {0xF6DCC8, 18, 0xF2D0B4, 32, 0xEAC2A0, 30, 0xE0B48E, 20}};
	private static final int[] DARK_EYES = {0x2A1C12, 40, 0x3A2818, 40, 0x4E3620, 20}, FAIR_EYES = {0x3A2818, 14, 0x4E3620, 16, 0x6A5A30, 14, 0x46683E, 18, 0x4A6C92, 24, 0x6C7A80, 14};
	private static final int[] HAIR = {0x1E1A18, 20, 0x33261E, 24, 0x4A3526, 20, 0x5E4430, 12, 0x6E4A2E, 8, 0x8A5F3A, 6, 0xA97E4E, 4, 0xC9A468, 2, 0x7A3322, 2};
	private static final int[] DYED = {0xC9A468, 10, 0xDCC08A, 6, 0x7A3322, 8, 0x9A4A2E, 6, 0x4A2A3A, 4, 0x1E1A18, 6};
	/** The hair goes with the shades of the skin: the olive and the dark ones have it dark, the fair ones often fair. The dyes too, and the lips. */
	private static final int[][] HAIRS = {HAIR, {0x15110F, 40, 0x1E1A18, 34, 0x33261E, 20, 0x4A3526, 6}, {0x100D0C, 60, 0x1A1614, 34, 0x2A201A, 6},
			{0x33261E, 10, 0x4A3526, 16, 0x6E4A2E, 18, 0x8A5F3A, 16, 0xA97E4E, 16, 0xC9A468, 14, 0xDCC08A, 6, 0x7A3322, 4}};
	private static final int[][] DYES = {DYED, {0x15110F, 18, 0x4A2A3A, 6, 0x5E2A1E, 8, 0x5E4430, 6}, {0x100D0C, 20, 0x3E2230, 6, 0x4A2218, 5}, DYED};
	private static final int[] GREY = {0x6E6A66, 6, 0x8C8884, 10, 0xB4B0AC, 12, 0xDEDBD6, 8};
	private static final int[] EYES = {0x3A2818, 30, 0x4E3620, 26, 0x6A5A30, 12, 0x46683E, 7, 0x4A6C92, 7, 0x6C7A80, 3};
	private static final int[] MEN_LIPS = {0xA8685A, 10, 0x9A5C50, 8, 0xB4766A, 6}, WOMEN_LIPS = {0xB86A60, 14, 0xB85A56, 10, 0xA84848, 8, 0xC0343C, 6, 0x8E3A4A, 4, 0xC87A80, 5};
	private static final int[][] LIPS_M = {MEN_LIPS, {0x94584A, 10, 0x865044, 8, 0xA0665A, 6}, {0x6E4438, 10, 0x5E3A30, 8, 0x7A4E42, 6}, MEN_LIPS},
			LIPS_F = {WOMEN_LIPS, {0xA05A50, 14, 0x9A4A48, 10, 0x8E3A4A, 6, 0xA84848, 6}, {0x7E4A40, 12, 0x6E4438, 10, 0x8E3A4A, 6, 0x9A3A3C, 4}, WOMEN_LIPS};

	private static final int[] TOPS = {0xE9E7E0, 14, 0x26282E, 12, 0x2E3F66, 12, 0x4E6F9E, 8, 0x8FB2D3, 8, 0x6C7A58, 5, 0x3E6B52, 5, 0x8E3B3A, 6, 0xB9564A, 5, 0xD98E4A, 3, 0xE2C36A, 3, 0x8A6A9C, 3, 0xC98DA0, 4, 0x8C8577, 6, 0xC9B48E, 6, 0x5E4A3C, 4, 0x3F7C86, 4,
			0xB7BCC2, 7};
	private static final int[] SECOND = {0xE9E7E0, 12, 0x26282E, 6, 0x2E3F66, 8, 0x8E3B3A, 6, 0xE2C36A, 5, 0x8FB2D3, 6, 0xD98E4A, 4, 0x3E6B52, 4, 0xC98DA0, 4, 0xB7BCC2, 6};
	private static final int[] DENIM = {0x3F5E8C, 14, 0x2E4468, 12, 0x6E8DB4, 7, 0x24282F, 8, 0x8A8E94, 3};
	private static final int[] TROUSERS = {0x2B2E36, 12, 0x32405E, 9, 0x6E6A62, 8, 0xB7A27C, 10, 0x8A7658, 8, 0x5A4A3C, 7, 0x59624A, 6, 0x9AA0A6, 5, 0xD8D0BC, 3};
	private static final int[] SKIRTS = {0x26282E, 10, 0x32405E, 8, 0x8E3B3A, 6, 0x6C7A58, 5, 0xB7A27C, 7, 0x8A6A9C, 4, 0xC98DA0, 5, 0xE4DCC8, 5, 0x3F7C86, 4, 0xB9664A, 4, 0x5E4A3C, 5};
	private static final int[] DARK = {0x26282E, 10, 0x32363E, 8, 0x2C3650, 5, 0x3A302C, 5};
	private static final int[] JACKETS = {0x26282E, 12, 0x2E3A56, 12, 0x5A5E66, 9, 0x6A5440, 8, 0x8C8170, 7, 0x4E5A44, 6, 0x7A2E34, 4, 0xB8A88A, 6, 0x3A4A58, 6};
	private static final int[] WINTER = {0x26282E, 14, 0x2E3A56, 12, 0x7A2E34, 6, 0x3E5A48, 6, 0xB9564A, 3, 0xC0A060, 3, 0x5A5E66, 8, 0x8A6A9C, 2, 0x3F7C86, 4};
	private static final int[] LEATHER = {0x2A2422, 14, 0x4A3224, 12, 0x6E4A2E, 8, 0x8A5F3A, 4, 0x5A2A28, 2};
	private static final int[] TRAINERS = {0xD8D6D0, 14, 0x26282E, 10, 0x3F5E8C, 5, 0x8E3B3A, 4, 0x8A8E94, 6, 0x4E7A58, 2, 0xC98DA0, 2};
	private static final int[] BAGS = {0x4A3224, 8, 0x26282E, 8, 0x8A5F3A, 6, 0xB8A88A, 4, 0x7A2E34, 4, 0x6C7A58, 3, 0xC98DA0, 2};
	private static final int[] BATHING = {0x2E3F66, 8, 0xB9564A, 7, 0x3F7C86, 7, 0xE2C36A, 4, 0x26282E, 6, 0xD98E4A, 4, 0x8A6A9C, 4, 0x3E6B52, 4};

	/** Who one is and how one is dressed, in a number. */
	public static long number(boolean female, int age, int who, Abito dress, int dayOfYear, int outfit) {
		int years = age < 13 ? 0 : age < 19 ? 1 : age < 32 ? 2 : age < 64 ? 3 : 4;
		return (female ? 1 : 0) | years << 1 | (dress.ordinal() & 63) << 4 | (long) (dress.ordinal() >> 6) << 48 | WEATHERS.indexOf(weather(dayOfYear)) << 10 | (long) Math.floorMod(outfit, OUTFITS) << 12 | (who & 0xFFFFFFFFL) << 16;
	}

	/** The same number with the shades of the skin of an origin (0 to 3, see Origine.skin); the bits were free, so 0 changes nobody. */
	public static long withSkin(long number, int shades) {
		return number & ~(3L << 14) | (long) (shades & 3) << 14;
	}

	/** How warm one dresses on a day of the year: h in the summer, c in the winter, m in between. */
	public static char weather(int dayOfYear) {
		return dayOfYear >= 148 && dayOfYear < 268 ? 'h' : dayOfYear >= 325 || dayOfYear < 78 ? 'c' : 'm';
	}

	/** How somebody with that number looks. */
	public static Aspetto of(long number) {
		boolean female = (number & 1) != 0;
		int years = (int) (number >> 1 & 7);
		char age = AGES.charAt(Math.min(years, AGES.length() - 1)), weather = WEATHERS.charAt(Math.min((int) (number >> 10 & 3), WEATHERS.length() - 1));
		Abito dress = Abito.byNumber((int) (number >> 4 & 63 | (number >>> 48 & 3) << 6)); // sixty-four fill the first six bits: the others go over the person
		long who = number >>> 16 & 0xFFFFFFFFL;
		return new Maker(female, age, weather, dress, who, number >>> 12 & 3, (int) (number >>> 14 & 3)).make();
	}

	/** Puts somebody together: first the body, always drawn in the same order, then the clothes. */
	private static final class Maker {
		private final boolean female;
		private final char age, weather;
		private final Abito dress;
		/** Chance for the body, and for the clothes. */
		private final SplittableRandom born, today;
		private final List<Strato> layers = new ArrayList<>();
		private final Set<Parte> parts = EnumSet.of(Parte.ORECCHIE);

		/** Which shades of the skin (SKINS). */
		private final int shades;

		Maker(boolean female, char age, char weather, Abito dress, long who, long outfit, int shades) {
			this.shades = shades;
			this.female = female;
			this.age = age;
			this.weather = weather;
			this.dress = dress;
			born = new SplittableRandom(who * 0x9E3779B97F4A7C15L + 1);
			today = new SplittableRandom((who * 31 + outfit) * 0xC2B2AE3D27D4EB4FL + WEATHERS.indexOf(weather));
		}

		Aspetto make() {
			boolean child = age == 'c', old = age == 'e';
			int skin = colour(SKINS[shades], born), eyes = colour(shades == 1 || shades == 2 ? DARK_EYES : shades == 3 ? FAIR_EYES : EYES, born), lips = colour((female && !child ? LIPS_F : LIPS_M)[shades], born);
			int chance = born.nextInt(100), natural = colour(HAIRS[shades], born), dyed = colour(DYES[shades], born), grey = colour(GREY, born);
			int hair = old ? (female && chance < 30 ? dyed : chance < 92 ? grey : natural) : age == 'a' ? (chance < 14 ? grey : female && chance < 36 ? dyed : natural) : female && !child && chance < 18 ? dyed : natural;
			layers.add(new Strato("corpo", 0, 0));
			add(piece(Guardaroba.VISI, born), 0, 0);
			int mark = born.nextInt(100);
			if (old || age == 'a' && mark < 55) {
				layers.add(new Strato(old ? "rughe_2" : "rughe_1", 0, 0));
			} else if (!old && age != 'a' && mark < 12) {
				layers.add(new Strato("lentiggini", 0, 0));
			}
			int nose = born.nextInt(10);
			parts.add(child || nose < 4 ? Parte.NASO : nose < 7 ? Parte.NASO_GRANDE : Parte.NASO_LUNGO);
			int beard = born.nextInt(100);
			Pezzo chin = piece(Guardaroba.BARBE, born);
			if (chin != null && beard < 46) {
				add(chin, 0, 0);
			}
			Pezzo head = piece(Guardaroba.CAPELLI, born);
			add(head, 0, colour(SECOND, born));
			int weight = born.nextInt(100);
			if (weight < (child ? 0 : age == 't' || age == 'y' ? 5 : old ? (female ? 24 : 34) : female ? 11 : 26)) {
				parts.add(Parte.PANCIA);
			}
			float breadth = child ? 0.95f + born.nextInt(9) * 0.01f : 0.93f + (born.nextInt(8) + born.nextInt(8)) * 0.01f + (parts.contains(Parte.PANCIA) ? 0.03f : 0);
			boolean glasses = born.nextInt(100) < (child ? 9 : old ? 48 : age == 'a' ? 26 : 15);
			boolean thin = born.nextInt(100) < 45 && (old || age == 'a');
			clothes();
			if (glasses) {
				layers.add(new Strato(thin ? "extra_occhiali_sottili" : "extra_occhiali", 0, 0));
			} else if (weather == 'h' && (age == 'y' || age == 'a') && dress.keeps("extra") && today.nextInt(100) < 16) {
				layers.add(new Strato("extra_occhiali_sole", 0, 0));
			}
			return new Aspetto(List.copyOf(layers), skin, hair, eyes, lips, Set.copyOf(parts), breadth, female);
		}

		private void clothes() {
			Pezzo top = dress.keeps("sopra") ? piece(Guardaroba.SOPRA, today) : null;
			int topColour = colour(TOPS, today), second = other(SECOND, topColour, today);
			Pezzo bottom = dress.keeps("sotto") && (top == null || !top.intero()) ? piece(Guardaroba.SOTTO, today) : null;
			if (bottom != null) {
				String name = bottom.nome();
				add(bottom, other(name.contains("jeans") ? DENIM : name.equals("sotto_gonna_scura") || name.equals("sotto_leggings") ? DARK : name.contains("gonna") ? SKIRTS : TROUSERS, topColour, today), second);
			}
			Pezzo shoes = dress.keeps("scarpe") ? piece(Guardaroba.SCARPE, today) : null;
			if (shoes != null) {
				boolean trainers = shoes.nome().equals("scarpe_ginnastica");
				add(shoes, colour(trainers ? TRAINERS : LEATHER, today), 0);
			}
			if (top != null) {
				add(top, topColour, second);
			}
			Pezzo jacket = dress.keeps("giacca") ? piece(Guardaroba.GIACCHE, today) : null;
			if (jacket != null && today.nextInt(100) < (weather == 'c' ? 88 : 42)) {
				boolean bright = jacket.nome().equals("giacca_piumino") || jacket.nome().equals("giacca_giubbotto");
				add(jacket, other(jacket.nome().equals("giacca_pelle") ? LEATHER : bright ? WINTER : JACKETS, topColour, today), 0);
			}
			if (dress.keeps("extra")) {
				trifles();
			}
			boolean bathing = dress == Abito.MARE_UOMO || dress == Abito.MARE_DONNA || dress == Abito.MARE_BIMBI;
			int a = colour(bathing ? BATHING : TOPS, today), b = other(SECOND, a, today);
			for (String layer : dress.layers()) {
				layers.add(new Strato(layer, a, b));
			}
			if (weather != 'h') {
				for (String layer : dress.cold()) {
					layers.add(new Strato(layer, a, b));
				}
			}
			parts.addAll(dress.parts());
		}

		/** A bag, a scarf, a necklace: one thing or another, or nothing. */
		private void trifles() {
			int bag = today.nextInt(100), scarf = today.nextInt(100), gold = today.nextInt(100), cloth = colour(BAGS, today), wool = colour(SECOND, today);
			boolean small = age == 'c' || age == 't';
			if (small ? bag < 26 : female && bag < 40) {
				layers.add(new Strato(small ? "extra_zaino" : "extra_borsa", cloth, wool));
				parts.add(small ? Parte.ZAINO : Parte.BORSA);
			}
			if (weather == 'c' && scarf < 34) {
				layers.add(new Strato("extra_sciarpa", wool, wool));
				parts.add(Parte.SCIARPA);
			}
			if (female && age != 'c' && gold < 44) {
				layers.add(new Strato(gold < 22 ? "extra_collana" : "extra_orecchini", 0, 0));
			}
		}

		private void add(Pezzo piece, int a, int b) {
			if (piece != null) {
				layers.add(new Strato(piece.nome(), a, b));
				parts.addAll(piece.parti());
			}
		}

		/** A piece among those that suit, the common ones more often; null when there is none. */
		private Pezzo piece(List<Pezzo> from, SplittableRandom chance) {
			int all = 0;
			for (Pezzo p : from) {
				all += p.fits(female, age, weather) ? p.peso() : 0;
			}
			int which = all == 0 ? chance.nextInt() : chance.nextInt(all);
			for (Pezzo p : from) {
				if (all > 0 && p.fits(female, age, weather) && (which -= p.peso()) < 0) {
					return p;
				}
			}
			return null;
		}

		/** A colour of a table (colour, how often). */
		private static int colour(int[] table, SplittableRandom chance) {
			int all = 0;
			for (int k = 1; k < table.length; k += 2) {
				all += table[k];
			}
			int which = chance.nextInt(all);
			for (int k = 0; ; k += 2) {
				if ((which -= table[k + 1]) < 0) {
					return table[k];
				}
			}
		}

		/** A colour that is not the one it goes with. */
		private static int other(int[] table, int than, SplittableRandom chance) {
			int c = colour(table, chance), again = colour(table, chance);
			return c == than ? again : c;
		}
	}
}
