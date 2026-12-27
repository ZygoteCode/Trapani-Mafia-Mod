package it.trapanimafia.world.guide;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.DailyEvents;
import it.trapanimafia.core.SanSilvestro;
import it.trapanimafia.core.provincia.Tempo;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.Derivato;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import it.trapanimafia.world.city.CityFeatures.Poi;
import it.trapanimafia.world.gen.CityHash;

import java.util.ArrayList;
import java.util.List;

/**
 * The hours of one shop (phase 22 [CO-1 to CO-8]). {@link Orari} says how a trade is open; here each shop does as it likes, as the law has allowed since 2012: one opens a quarter of an hour before,
 * one does not shut for lunch, one rests on Tuesday, in summer they open later and stay open longer, in the middle of August some are at the seaside, now and then there is a mourning or a sheet that
 * says «back soon». The pharmacies take turns for the nights and the feasts. Always the same for the same shop and the same day; both sides; pure but for the list of the pharmacies.
 */
public final class Bottega {
	/** Why a shop is shut on a day when others of its trade are open, or open when they are shut. */
	public enum Motivo {
		NESSUNO, RIPOSO, FERIE, LUTTO, TORNO_SUBITO, TURNO,
		/** Who sells to who comes from outside, in the months in which nobody does (phase 32 [AD-24]). */
		STAGIONE;

		public String key() {
			return name().toLowerCase(java.util.Locale.ROOT);
		}
	}

	/** A day of a shop: pairs from-to, as those of {@link Orari}; null for what has no hours. */
	public record Giorno(double[] ore, Motivo motivo) {
		/** "8:30-13:00, 16:30-20:00"; nothing when it is shut. */
		public String scritto() {
			StringBuilder out = new StringBuilder();
			for (int k = 0; ore != null && k + 1 < ore.length; k += 2) {
				out.append(out.isEmpty() ? "" : ", ").append(Orari.clock(ore[k])).append("-").append(Orari.clock(ore[k + 1]));
			}
			return out.toString();
		}
	}

	/** The hours the owner of a shop has decided, when the owner is a player; and whether it is open on Sundays (phase 22 [CO-48]). The same on both sides. */
	public record Propria(double[] ore, boolean domenica) {
	}

	private static volatile java.util.Map<Long, Propria> proprie = java.util.Map.of();

	public static void proprie(java.util.Map<Long, Propria> all) {
		proprie = all;
	}

	/** The shops that pull their shutters down before their hour these days, because the air of the quarter is heavy (leftover of the fifth phase): their numbers on the map. The same on both sides. */
	private static volatile java.util.Set<Long> presto = java.util.Set.of();
	/** At what hour, those days, the shutters come down. */
	public static final double PRESTO = 19.5;

	public static void presto(java.util.Set<Long> shops) {
		presto = shops;
	}

	/** Hours cut at an hour of the evening. Pure. */
	static double[] taglia(double[] hours, double at) {
		int n = 0;
		while (n + 1 < hours.length && hours[n] < at) {
			n += 2;
		}
		double[] out = java.util.Arrays.copyOf(hours, n);
		if (n > 0 && out[n - 1] > at) {
			out[n - 1] = at;
		}
		return out;
	}

	/** Whether a shop opens earlier than the others on a day (phase 28 [FA-8]: the bars and the bakeries by the barracks). The same on both sides. */
	@FunctionalInterface
	public interface Mattiniera {
		boolean apre(PoiKind kind, long ref, long day);
	}

	public static volatile Mattiniera mattiniera = (kind, ref, day) -> false;
	/** At what hour, then, at the latest. */
	public static final double MATTINO = 6;

	private static final double[] CHIUSO = {};
	private static final Derivato<List<Long>> FARMACIE = new Derivato<>((data, index) -> data.pois().stream().filter(p -> p.kind() == PoiKind.PHARMACY).map(Poi::osmRef).sorted().toList());

	private Bottega() {
	}

	private static long tiro(long ref, long day, int salt, long of) {
		return Math.floorMod(CityHash.mix(ref * 0x9E3779B97F4A7C15L ^ day * 7_919L ^ salt * 104_729L), of);
	}

	public static boolean estate(long day) {
		int m = Tempo.mese(day);
		return m >= 6 && m <= 9;
	}

	/** Whether a trade is one of those that each do as they like. */
	private static boolean libera(PoiKind k) {
		return switch (k) {
			case BAR, CAFE, PASTRY, ICE_CREAM, PUB, BAKERY, RESTAURANT, FAST_FOOD, FISHMONGER, GREENGROCER, BUTCHER, DELI, CONVENIENCE, TOBACCO, NEWSAGENT, HAIRDRESSER, BEAUTY, CLOTHES, SHOES, HARDWARE, ELECTRONICS, BOOKS, JEWELRY, FURNITURE,
					BICYCLE, FLORIST, GIFT, OPTICIAN, LAUNDRY, WINE, SHOP_OTHER, CAR_DEALER, CRAFT, CAR_REPAIR -> true;
			default -> false;
		};
	}

	/** Those that never go on holiday all together: one has to eat. */
	private static boolean serveSempre(PoiKind k) {
		return k == PoiKind.BAKERY || k == PoiKind.TOBACCO || k == PoiKind.CONVENIENCE || k == PoiKind.BAR || k == PoiKind.ICE_CREAM;
	}

	/** The hours of a shop on a day. {@code turno} whether it is a pharmacy whose turn it is. */
	static Giorno di(PoiKind kind, long ref, long day, boolean turno) {
		double[] base = Orari.of(kind, day);
		if (turno) {
			return new Giorno(new double[] {0, 24}, Motivo.TURNO);
		}
		if (base == null || ref == 0 || !libera(kind)) {
			return new Giorno(base, Motivo.NESSUNO);
		}
		SanSilvestro.Fase end = SanSilvestro.di(day);
		if (end == SanSilvestro.Fase.SILVESTRO || end == SanSilvestro.Fase.PRIMO) { // nobody takes a day of rest on the one, everybody has the same on the other
			double[] own = base.clone();
			if (own.length > 0) {
				own[0] += new double[] {-0.5, -0.25, 0, 0, 0.25, 0.5}[(int) tiro(ref, 0, 7, 6)];
			}
			return new Giorno(own, Motivo.NESSUNO);
		}
		int month = Tempo.mese(day), wd = CityCalendar.weekday(day), cycle = CityCalendar.cycleDay(day);
		// the holidays: in the two middle days of August three shops in ten, some with a day before or after; in January some of the bars
		if (month == 8) {
			int share = serveSempre(kind) ? 12 : 30;
			long own = tiro(ref, 0, 1, 100);
			int first = cycle(8), from = first + 1 - (int) tiro(ref, 0, 2, 2), to = first + 2 + (int) tiro(ref, 0, 3, 2);
			if (own < share && cycle >= from && cycle <= to) {
				return new Giorno(CHIUSO, Motivo.FERIE);
			}
		} else if (month == 1 && (kind == PoiKind.ICE_CREAM || kind == PoiKind.RESTAURANT || kind == PoiKind.PUB) && tiro(ref, 0, 1, 100) < 35) {
			return new Giorno(CHIUSO, Motivo.FERIE);
		}
		if (kind == PoiKind.GIFT) {
			if (DailyEvents.turisti(day) < 0.12 && tiro(ref, 0, 1, 100) < 45) {
				return new Giorno(CHIUSO, Motivo.STAGIONE);
			}
			if (estate(day)) { // in the months of the visitors there are no Sundays, and it is after dinner that they buy
				base = new double[] {9, 13, 17, 22};
			}
		}
		// one day of rest for who has none of the trade
		if ((kind == PoiKind.BAR || kind == PoiKind.CAFE || kind == PoiKind.ICE_CREAM || kind == PoiKind.PUB || kind == PoiKind.FAST_FOOD || kind == PoiKind.PASTRY) && !estate(day) && tiro(ref, 0, 4, 100) < 55 && wd == tiro(ref, 0, 5, 4)
				&& !CityCalendar.holiday(day)) {
			return new Giorno(CHIUSO, Motivo.RIPOSO);
		}
		if (kind == PoiKind.RESTAURANT && tiro(ref, 0, 4, 100) < 45) { // not all of them on Monday
			int own = 1 + (int) tiro(ref, 0, 5, 3);
			if (wd == own) {
				return new Giorno(CHIUSO, Motivo.RIPOSO);
			}
			base = Orari.of(kind, 1);
		}
		if (base.length == 0) {
			return new Giorno(base, wd == 6 || CityCalendar.holiday(day) ? Motivo.NESSUNO : Motivo.RIPOSO);
		}
		if (tiro(ref, day, 6, 1000) < 5) {
			return new Giorno(CHIUSO, Motivo.LUTTO);
		}
		double[] out = base.clone();
		double open = new double[] {-0.5, -0.25, 0, 0, 0.25, 0.5}[(int) tiro(ref, 0, 7, 6)], close = new double[] {-0.5, 0, 0, 0.25, 0.5}[(int) tiro(ref, 0, 8, 5)];
		out[0] = Math.max(0, out[0] + open);
		out[out.length - 1] += close;
		boolean pause = out.length == 4 && kind != PoiKind.RESTAURANT && kind != PoiKind.FAST_FOOD;
		if (pause && estate(day)) { // too hot to open again at half past four
			out[2] += 0.5;
			out[3] += 0.5;
		}
		if (estate(day) && (kind == PoiKind.BAR || kind == PoiKind.CAFE) && tiro(ref, 0, 9, 100) < 60) {
			out[out.length - 1] = 24;
		} else if (kind == PoiKind.ICE_CREAM) {
			out[out.length - 1] = estate(day) ? 25 : 20.5;
		} else if (kind == PoiKind.BAKERY && tiro(ref, 0, 9, 100) < 20) {
			out[0] = 5; // the bakeries that sell to who comes home when the others get up
		}
		if (pause && tiro(ref, 0, 10, 100) < 17) { // no pause at midday
			out = new double[] {out[0], out[3]};
		} else if (tiro(ref, day, 11, 1000) < 26) { // a sheet on the glass: back soon. It is not always soon
			double at = Math.floor(out[0] + 1.5 + tiro(ref, day, 12, 3));
			if (at + 1 < out[1]) {
				double[] cut = new double[out.length + 2];
				cut[0] = out[0];
				cut[1] = at;
				cut[2] = at + 1;
				System.arraycopy(out, 1, cut, 3, out.length - 1);
				return new Giorno(cut, Motivo.TORNO_SUBITO);
			}
		}
		return new Giorno(out, Motivo.NESSUNO);
	}

	/** The first day of the cycle that is of a month. */
	private static int cycle(int month) {
		for (int d = 0; d < CityCalendar.CYCLE; d++) {
			if (Tempo.mese(d) == month) {
				return d;
			}
		}
		return 0;
	}

	public static Giorno di(PoiKind kind, long ref, long day) {
		Propria own = proprie.isEmpty() ? null : proprie.get(ref);
		if (own != null) {
			return !own.domenica && (CityCalendar.weekday(day) == 6 || CityCalendar.holiday(day)) ? new Giorno(CHIUSO, Motivo.NESSUNO) : new Giorno(own.ore, Motivo.NESSUNO);
		}
		Giorno g = di(kind, ref, day, kind == PoiKind.PHARMACY && diTurno(ref, day));
		if (g.ore != null && g.ore.length > 1 && g.ore[0] > MATTINO && ref != 0 && (kind == PoiKind.BAR || kind == PoiKind.CAFE || kind == PoiKind.BAKERY) && mattiniera.apre(kind, ref, day)) {
			double[] early = g.ore.clone();
			early[0] = MATTINO;
			g = new Giorno(early, g.motivo);
		}
		return g.ore != null && libera(kind) && !presto.isEmpty() && presto.contains(ref) ? new Giorno(taglia(g.ore, PRESTO), g.motivo) : g;
	}

	public static boolean aperta(PoiKind kind, long ref, long day, double hour) {
		double[] today = di(kind, ref, day).ore;
		if (today == null) {
			return true;
		}
		return dentro(today, hour) || dentro(di(kind, ref, day - 1).ore, hour + 24);
	}

	private static boolean dentro(double[] hours, double hour) {
		for (int k = 0; hours != null && k + 1 < hours.length; k += 2) {
			if (hour >= hours[k] && hour < hours[k + 1]) {
				return true;
			}
		}
		return false;
	}

	/** At what hour it closes or opens next, today; less than nothing when nothing changes any more. */
	public static double prossima(PoiKind kind, long ref, long day, double hour) {
		Giorno g = di(kind, ref, day);
		if (g.ore == null || g.motivo == Motivo.TURNO) {
			return -1;
		}
		for (double h : g.ore) {
			if (h > hour) {
				return h % 24;
			}
		}
		return -1;
	}

	/** Whether a shop stays shut all day though its trade is open, and whoever works there is not there. */
	public static boolean chiusa(PoiKind kind, long ref, long day) {
		Motivo m = di(kind, ref, day).motivo;
		return m == Motivo.FERIE || m == Motivo.LUTTO || m == Motivo.RIPOSO && di(kind, ref, day).ore.length == 0;
	}

	// ------------------------------------------------------------------ the pharmacies

	/** Which pharmacy of some is on duty on a day: each for a week, one after the other. Pure. */
	static long turno(List<Long> all, long day) {
		return all.isEmpty() ? 0 : all.get((int) Math.floorMod(Math.floorDiv(day, 7L), (long) all.size()));
	}

	/** Whether it is the turn of a pharmacy of the city. The one of a town, that has nobody to take turns with, keeps its hours. */
	public static boolean diTurno(long ref, long day) {
		CityRepository.Loaded city = CityRepository.get();
		return city != null && turno(FARMACIE.of(city.data()), day) == ref;
	}

	/** The pharmacy on duty in the city, or null. */
	public static Poi farmaciaDiTurno(long day) {
		CityRepository.Loaded city = CityRepository.get();
		if (city == null) {
			return null;
		}
		long ref = turno(FARMACIE.of(city.data()), day);
		return city.data().pois().stream().filter(p -> p.osmRef() == ref).findFirst().orElse(null);
	}

	/** All the shops of a place that have a sheet to show, for who puts it up. */
	public static List<Poi> conCartello(List<Poi> shops, long day) {
		List<Poi> out = new ArrayList<>();
		for (Poi p : shops) {
			Motivo m = di(p.kind(), p.osmRef(), day).motivo;
			if (libera(p.kind()) && (m != Motivo.NESSUNO && (m != Motivo.RIPOSO || tiro(p.osmRef(), 0, 13, 2) == 0) || tiro(p.osmRef(), 0, 14, 100) < 30) || p.kind() == PoiKind.PHARMACY) {
				out.add(p);
			}
		}
		return out;
	}
}
