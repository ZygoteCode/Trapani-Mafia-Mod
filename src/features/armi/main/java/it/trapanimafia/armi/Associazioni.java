package it.trapanimafia.armi;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.gen.OurPlaces;
import net.minecraft.network.chat.Component;

import java.util.List;
import java.util.Locale;

/**
 * Who hunts and who counts (phase 29 [AR-42]): two associations that do not exist, «Alba e Stivali» and «Zampa Leggera», each with its office, its leaflet and what it does; and the table at which they sit on Saturday afternoons before the town
 * hall. Neither is right all the time, neither wins: of the three things one may propose only that in the middle is signed by both. What the real institute that gives its opinion on the calendar thinks is in a folder on the table, and nobody
 * here makes up its words. Pure.
 */
final class Associazioni {
	static final String K = "trapani_mafia.armi.sedi.", T = "trapani_mafia.armi.tavolo.";

	enum Quale {
		ALBA, ZAMPA;

		String id() {
			return name().toLowerCase(Locale.ROOT);
		}

		Quale altra() {
			return this == ALBA ? ZAMPA : ALBA;
		}

		/** Its name, as it is over the door. */
		String nome() {
			return this == ALBA ? OurPlaces.CACCIATORI : OurPlaces.NATURA;
		}

		/** About where its office is. */
		int[] zona() {
			return this == ALBA ? new int[] {1640, -330} : new int[] {-520, 60};
		}

		static Quale di(String id) {
			return id.equals("alba") ? ALBA : id.equals("zampa") ? ZAMPA : null;
		}
	}

	/** What may come of a proposal: one of the two does not sign, or both do. */
	enum Esito {
		ZAMPA_NO, ALBA_NO, FIRMA
	}

	static final int PROPOSTE = 3;
	private static List<String> temi;

	private Associazioni() {
	}

	static JsonObject dati() {
		return Dati.leggi("associazioni");
	}

	static JsonObject parte(String what) {
		return dati().getAsJsonObject(what);
	}

	private static double d(JsonObject o, String what) {
		return o.get(what).getAsDouble();
	}

	static long quota() {
		return dati().get("quota").getAsLong();
	}

	static synchronized List<String> temi() {
		if (temi == null) {
			temi = dati().getAsJsonArray("temi").asList().stream().map(JsonElement::getAsString).toList();
		}
		return temi;
	}

	private static boolean festa(long day) {
		return CityCalendar.holiday(day) || CityCalendar.solemn(day) || CityCalendar.quiet(day);
	}

	/** Whether the offices are open: the afternoons of the week, Saturday morning. */
	static boolean sede(long day, double hour) {
		double[] h = ore(day);
		return h != null && hour >= h[0] && hour < h[1];
	}

	/** From when to when on a day; null when they stay shut. */
	static double[] ore(long day) {
		int week = CityCalendar.weekday(day);
		return festa(day) || week == 6 ? null : week == 5 ? new double[] {d(dati(), "sabato_dalle"), d(dati(), "sabato_alle")} : new double[] {d(dati(), "dalle"), d(dati(), "alle")};
	}

	// ------------------------------------------------------------------ the table

	/** Every Saturday that is no feast. */
	static boolean tavolo(long day) {
		return CityCalendar.weekday(day) == 5 && !festa(day) && !Ricordi.chiuso(day);
	}

	static boolean tavolo(long day, double hour) {
		return tavolo(day) && hour >= d(parte("tavolo"), "dalle") && hour < d(parte("tavolo"), "alle");
	}

	static long prossimo(long day) {
		long n = day;
		while (!tavolo(n)) {
			n++;
		}
		return n;
	}

	/** What is spoken of on a Saturday: one thing after the other; the first time after a court has stopped the calendar, that. */
	static String tema(long day) {
		long[] stop = Sospensione.di(Math.floorDiv(day, (long) CityCalendar.CYCLE));
		if (stop != null && day >= stop[0] && day < stop[0] + 7) {
			return temi().getLast();
		}
		return temi().get((int) Math.floorMod(Math.floorDiv(day, 7L), (long) temi().size() - 1));
	}

	/** In which order the three proposals are on the sheet. */
	static int[] ordine(long day) {
		int turn = (int) Math.floorMod(CityHash.mix(day * 31 + 5), 6L);
		int[][] all = {{0, 1, 2}, {0, 2, 1}, {1, 0, 2}, {1, 2, 0}, {2, 0, 1}, {2, 1, 0}};
		return all[turn];
	}

	/** What comes of a proposal: the first is how the hunters would have it, the second how the others would, the third is what both can live with. */
	static Esito esito(int proposal) {
		return proposal == 0 ? Esito.ZAMPA_NO : proposal == 1 ? Esito.ALBA_NO : Esito.FIRMA;
	}

	/** What the paper has on the Sunday after: a page for the two of them, one beside the other; null on the other days. */
	static String notizia(long day) {
		return tavolo(day - 1) ? "trapani_mafia.news.special.a_confronto_caccia." + tema(day - 1) : null;
	}

	// ------------------------------------------------------------------ the crates, the count

	/** The mornings on which rabbits are let go: at the end of the winter, when nobody hunts. */
	static boolean rilascio(long day) {
		return parte("rilascio").getAsJsonArray("giorni").asList().stream().anyMatch(g -> g.getAsInt() == CityCalendar.cycleDay(day)) && !Ricordi.chiuso(day);
	}

	static boolean rilascio(long day, double hour) {
		return rilascio(day) && hour >= d(parte("rilascio"), "dalle") && hour < d(parte("rilascio"), "alle");
	}

	static long prossimoRilascio(long day) {
		long n = day;
		while (!rilascio(n)) {
			n++;
		}
		return n;
	}

	/** Where they are let go in a year: every time in another place. */
	static Uscite.Meta dove(long day) {
		return Uscite.mete().get((int) Math.floorMod(CityHash.mix(Math.floorDiv(day, (long) CityCalendar.CYCLE) * 77 + 3) + CityCalendar.cycleDay(day), (long) Uscite.mete().size()));
	}

	static boolean conta(double hour) {
		return hour >= d(parte("censimento"), "dalle") && hour < d(parte("censimento"), "alle");
	}

	/** How many are members in a year: more or less as many on each side, and never as many as they say. */
	static int soci(Quale which, long day) {
		return 180 + (int) Math.floorMod(CityHash.mix(Math.floorDiv(day, (long) CityCalendar.CYCLE) * 13 + which.ordinal()), 60L);
	}

	static Component t(String key, Object... args) {
		return Component.translatable(K + key, args);
	}
}
