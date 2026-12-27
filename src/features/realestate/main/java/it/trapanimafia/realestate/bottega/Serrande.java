package it.trapanimafia.realestate.bottega;

import it.trapanimafia.realestate.bottega.Contratto.Inizio;
import it.trapanimafia.realestate.bottega.Ricambio.Stato;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.guide.Bottega;
import it.trapanimafia.world.guide.Facciate;
import it.trapanimafia.world.guide.Facciate.Fronte;
import it.trapanimafia.world.live.LotLife;
import it.trapanimafia.world.live.Pieces;
import it.trapanimafia.world.live.SetUps;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * What is behind the rolling shutters nobody has a name for (phase 22 [CO-1, CO-49, CO-50]): of some a garage, of the others a shop of a trade, that opens and shuts by its hours: then the shutter
 * goes up and there are its windows. Over the years some shut for good and some open ({@link Ricambio}); a board says so. Those of the quarter and those rented by a player are said by who keeps
 * them. Any thread; whose a shop is and how much the traders stand together is written by {@link Locali}.
 */
public final class Serrande implements LotLife.Anonime {
	/** How much the traders and the town have stood together, year by year, in hundredths. */
	static volatile Map<Long, Integer> insieme = Map.of();
	/** The rented ones by the house they are in. */
	static volatile Map<String, Contratto> affittati = Map.of();

	/** The hours of a shop that has no name on the map but has somebody in it. */
	@FunctionalInterface
	public interface Ore {
		boolean aperto(long day, double hour);
	}

	static volatile Map<String, Ore> occupati = Map.of();

	/** Who has a shop behind a shutter today: its trade, what is in the windows, the number it goes by, the lease of the player who has it or null, whether it is selling off, or has just opened. */
	public record Chi(Fronte fronte, PoiKind mestiere, String vetrina, long ref, Contratto contratto, Stato stato) {
		public double[] ore(long day) {
			double[] own = Bottega.di(mestiere, contratto != null ? contratto.numero() : abitudini(fronte.seme()), day).ore();
			return own == null ? new double[0] : own;
		}

		public boolean aperta(long day, double hour) {
			return Bottega.aperta(mestiere, contratto != null ? contratto.numero() : abitudini(fronte.seme()), day, hour);
		}
	}

	/** The trade there is behind the shutter of a front, open or not; null for a garage. */
	public static PoiKind mestiere(Fronte f) {
		Tipo t = tipo(f);
		return t == null ? null : t.mestiere;
	}

	/** Who is behind the shutter of a front on a day; null for a garage, for an empty shop, for one that is kept by somebody of ours. */
	public static Chi chi(Fronte f, long day) {
		Contratto c = affittati.get(f.id());
		if (c != null) {
			return new Chi(f, c.mestiere(), Contratto.inizio(c.mestiere()).vetrina(), c.numero(), c, Stato.APERTO);
		}
		Tipo t = occupati.containsKey(f.id()) ? null : tipo(f);
		if (t == null) {
			return null;
		}
		Stato s;
		if (f.paese().equals("trapani")) {
			s = stato(f, day);
		} else {
			LotLife.Vuoti who = LotLife.vuoti;
			s = who != null && who.bottega(f.paese(), f.seme(), day) ? Stato.VUOTO : Stato.APERTO;
		}
		return s.serrandaSu() ? new Chi(f, t.mestiere, t.vetrina, numero(f.id()), null, s) : null;
	}

	/** The number a shop without a name goes by: that of its building and of its lot, below zero, where the map has no numbers. */
	public static long numero(String id) {
		String[] w = id.split("/");
		return -(Long.parseLong(w[0]) * 64 + Integer.parseInt(w[1]) + 1);
	}

	Serrande() {
	}

	/** Says that some of the shops without a name have somebody: the quarter shops, by the house they are in. */
	public static void occupa(Map<String, Ore> shops) {
		Map<String, Ore> all = new HashMap<>(occupati);
		all.putAll(shops);
		occupati = Map.copyOf(all);
	}

	/** Whether a shop without a name has somebody of ours. */
	public static boolean occupato(String id) {
		return occupati.containsKey(id);
	}

	/** Nobody of ours is there any more. */
	public static void libera(String id) {
		Map<String, Ore> all = new HashMap<>(occupati);
		all.remove(id);
		occupati = Map.copyOf(all);
	}

	private static Stato stato(long seed, boolean born, int x, int z, long day) {
		return Ricambio.di(seed, born, centro(x, z), day, y -> insieme.getOrDefault(y, 0) / 100.0);
	}

	/** A trade behind a shutter without a name: what is in its windows, whose hours it keeps, how many of a hundred are of it. */
	record Tipo(String vetrina, PoiKind mestiere, int quanti) {
	}

	static final List<Tipo> TIPI = List.of(new Tipo("alimentari", PoiKind.CONVENIENCE, 15), new Tipo("abiti", PoiKind.CLOTHES, 15), new Tipo("frutta", PoiKind.GREENGROCER, 12), new Tipo("bar", PoiKind.BAR, 11),
			new Tipo("casalinghi", PoiKind.SHOP_OTHER, 10), new Tipo("scarpe", PoiKind.SHOES, 8), new Tipo("pane", PoiKind.BAKERY, 8), new Tipo("ferramenta", PoiKind.HARDWARE, 8), new Tipo("fiori", PoiKind.FLORIST, 5),
			new Tipo("libri", PoiKind.BOOKS, 4), new Tipo("dolci", PoiKind.PASTRY, 4));

	/** The trade behind the shutter of a front; null where there is only a garage: about four shutters in ten, two in ten on the streets where one goes shopping. Always the same. */
	static Tipo tipo(Fronte f) {
		if (f.saracinesche().isEmpty() || f.luogo() != null) {
			return null;
		}
		long h = it.trapanimafia.world.gen.CityHash.mix(f.seme() ^ 0x5A2ACL);
		String street = f.via();
		boolean shopping = street.startsWith("Via Giovanbattista Fardella") || street.startsWith("Corso Vittorio Emanuele") || street.startsWith("Via Giuseppe Garibaldi") || street.startsWith("Via Torrearsa");
		if (Math.floorMod(h, 100L) >= (shopping ? 80 : 58)) {
			return null;
		}
		int roll = (int) Math.floorMod(h >>> 20, 100L);
		for (Tipo t : TIPI) {
			roll -= t.quanti;
			if (roll < 0) {
				return t;
			}
		}
		return TIPI.getFirst();
	}

	/** How a shop behind a shutter without a name goes in the city: one in eight was already empty when the town was built. */
	static Stato stato(Fronte f, long day) {
		boolean born = Math.floorMod(it.trapanimafia.world.gen.CityHash.mix(f.seme() ^ 0x0B02AL), 8L) != 0;
		return stato(f.seme(), f.vetrina() ? f.nata() : born, f.ingresso().x(), f.ingresso().z(), day);
	}

	/** The number whose habits a shop without a name has: its hours are not those of the one next door. */
	private static long abitudini(long seed) {
		return seed >>> 8 | 1;
	}

	/** An open shop in the place of a shutter, in the hours of a day it is open. */
	public static List<SetUps.SetUp> vetrina(String id, Fronte f, String window, double[] hours) {
		List<SetUps.SetUp> out = new ArrayList<>();
		if (f.saracinesche().isEmpty() || hours == null) {
			return out;
		}
		int[] at = f.saracinesche().getFirst();
		for (int k = 0; k + 1 < hours.length; k += 2) {
			double from = Math.max(0, hours[k]), to = Math.min(24, hours[k + 1]);
			if (to > from) {
				out.add(new SetUps.SetUp(id + "/" + k / 2, at[0], at[1], from, to, () -> new Pieces().add("bottega_aperta_" + window, at[0], f.livello() + 1, at[1], f.verso()).blocks()));
			}
		}
		return out;
	}

	/** Whether a place is in the old town: west of the station. */
	static boolean centro(int x, int z) {
		return x < 260 && x > -1_400 && z > -260 && z < 620;
	}

	@Override
	public Boolean su(long ref, int lot, long seed, boolean born, int x, int z, String town, long day, double hour) {
		String id = ref + "/" + lot;
		Contratto c = affittati.get(id);
		if (c != null) {
			return Bottega.aperta(c.mestiere(), c.numero(), day, hour);
		}
		Ore own = occupati.get(id);
		if (own != null) {
			return own.aperto(day, hour);
		}
		if (town != null) {
			return null; // the towns have their own story (Demografia)
		}
		Stato s = stato(seed, born, x, z, day);
		return !s.serrandaSu() ? Boolean.FALSE : born ? null : Boolean.valueOf(Bottega.aperta(PoiKind.SHOP_OTHER, abitudini(seed), day, hour));
	}

	/** Whether a player has a shop in a house. */
	public static boolean affittato(String id) {
		return affittati.containsKey(id);
	}

	private static String paese(int x, int z) {
		LotLife.Vuoti who = LotLife.vuoti;
		String town = who == null ? null : who.paese(x, z);
		return town == null ? "trapani" : town;
	}

	/** The fronts of the shops without a name of a square. Any thread. */
	public static List<Fronte> vetrine(CityRepository.Loaded data, int x0, int z0, int side) {
		return Facciate.del(data, Serrande::paese, x0, z0, side).stream().filter(f -> f.luogo() == null && !nostro(data, f) && (f.vetrina() || tipo(f) != null)).toList();
	}

	/** Whether one of the places of the game is on that ground floor (a club, the newsroom, a gunsmith's): it has a name and an owner, and nobody lets it. */
	private static boolean nostro(CityRepository.Loaded data, Fronte f) {
		return it.trapanimafia.world.gen.OurPlaces.at(data.data(), data.index(), f.edificio(), f.lotto()) != null;
	}

	/** The fronts of a square with a rolling shutter and only a garage behind it: they can become something else (the offices of the enterprises, phase 25 [IT-38]). Any thread. */
	public static List<Fronte> garage(CityRepository.Loaded data, int x0, int z0, int side) {
		return Facciate.del(data, Serrande::paese, x0, z0, side).stream().filter(f -> f.luogo() == null && !nostro(data, f) && !f.vetrina() && !f.saracinesche().isEmpty() && tipo(f) == null).toList();
	}

	/** What hangs on some of those shops on a day: whose they are now, or how it goes with them. The towns write their own boards. */
	public static List<SetUps.SetUp> cose(List<Fronte> fronts, long day) {
		List<SetUps.SetUp> out = new ArrayList<>();
		for (Fronte f : fronts) {
			String id = SetUps.FAR + "locale/" + f.id() + "/";
			Contratto c = affittati.get(f.id());
			if (c != null) {
				Inizio start = Contratto.inizio(c.mestiere());
				out.add(f.allestisce(id + "mio", 1, (at, y) -> new Pieces().add("insegna_bandiera_" + start.insegna(), at.x(), y + 2, at.z(), f.verso()).add("lavagna_bottega_aperto", at.x(), y, at.z(), f.verso())));
				out.addAll(vetrina(id + "aperta", f, start.vetrina(), Bottega.di(c.mestiere(), c.numero(), day).ore()));
				continue;
			}
			if (occupati.containsKey(f.id())) {
				continue;
			}
			Tipo t = tipo(f);
			if (!f.paese().equals("trapani")) { // the towns have their own story: here only the ones that are open
				LotLife.Vuoti who = LotLife.vuoti;
				if (t != null && who != null && !who.bottega(f.paese(), f.seme(), day)) {
					out.addAll(vetrina(id + "aperta", f, t.vetrina, Bottega.di(t.mestiere, abitudini(f.seme()), day).ore()));
				}
				continue;
			}
			Stato s = stato(f, day);
			if (t != null && s.serrandaSu()) {
				out.addAll(vetrina(id + "aperta", f, t.vetrina, Bottega.di(t.mestiere, abitudini(f.seme()), day).ore()));
			}
			String board = switch (s) {
				case VUOTO -> "affittasi";
				case LIQUIDA -> "liquidazione";
				case PROSSIMO -> "prossima";
				case NUOVO -> "inaugura";
				case APERTO -> null;
			};
			if (board != null) {
				out.add(f.allestisce(id + board, 1, (at, y) -> new Pieces().add("cartello_casa_" + board, at.x(), y + 1, at.z(), f.verso())));
			}
		}
		return out;
	}
}
