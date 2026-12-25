package it.trapanimafia.provincia.politica;

import it.trapanimafia.core.provincia.Comuni.Problema;
import it.trapanimafia.provincia.StatoProvincia;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.world.gen.CityHash;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * What a quarter talks about (phase 24 [PE-3]): worked out from who lives there, how old they are, and from how the town stands today. The old ask for a bench in the shade, the young for a place to
 * play, everybody for the hole that has been there since the last mayor; a hole mended is talked about less. Pure.
 */
public final class Temi {
	/** Something people ask for, and the problem of the town it is part of: a promise on that answers it. */
	public enum Tema {
		BUCHE(Problema.STRADE), PARCHEGGI(Problema.STRADE), AUTOBUS(Problema.STRADE), ACQUA(Problema.ACQUA), PANCHINE(Problema.SPOPOLAMENTO), SPORT(Problema.SPOPOLAMENTO), ASILO(Problema.SPOPOLAMENTO),
		NOTTI(Problema.TURISMO), PULIZIA(Problema.TURISMO), ERBACCE(Problema.INCENDI);

		public final Problema per;

		Tema(Problema per) {
			this.per = per;
		}

		public String key() {
			return name().toLowerCase(Locale.ROOT);
		}
	}

	/** How much it is talked about, from nothing to five. */
	public record Peso(Tema tema, int peso) {
	}

	private Temi() {
	}

	private static int peso(double v) {
		return (int) Math.clamp(Math.round(v), 0, 5);
	}

	/** The three things a quarter cares most about, the first the most. */
	public static List<Peso> calcola(List<Resident> people, StatoProvincia.Paese town) {
		double n = Math.max(1, people.size()), old = 0, young = 0, little = 0, grown = 0;
		for (Resident r : people) {
			int age = r.identity().age();
			old += age >= 65 ? 1 : 0;
			young += age >= 13 && age <= 24 ? 1 : 0;
			little += age <= 9 ? 1 : 0;
			grown += age >= 25 && age < 65 ? 1 : 0;
		}
		List<Peso> all = new ArrayList<>();
		for (Tema t : Tema.values()) {
			double bad = 100 - town.indice(t.per);
			all.add(new Peso(t, switch (t) {
				case BUCHE -> peso(bad / 17);
				case PARCHEGGI -> peso(grown / n * 4.4);
				case AUTOBUS -> peso(old / n * 6 + young / n * 6);
				case ACQUA -> peso(bad / 15);
				case PANCHINE -> peso(old / n * 13);
				case SPORT -> peso(young / n * 19);
				case ASILO -> peso(little / n * 30);
				case NOTTI -> peso(bad / 21);
				case PULIZIA -> peso((100 - town.decoro) / 12);
				case ERBACCE -> peso(bad / 19);
			}));
		}
		all.sort(java.util.Comparator.<Peso>comparingInt(q -> -q.peso).thenComparing(Peso::tema));
		return List.copyOf(all.subList(0, 3));
	}

	/** What one of them cares about: mostly what the quarter does, sometimes what their age does. */
	public static Tema di(long own, int age, List<Peso> quarter) {
		long h = CityHash.mix(own ^ 0x7E3AL);
		int total = quarter.stream().mapToInt(Peso::peso).sum();
		if (total == 0 || Math.floorMod(h, 100L) >= 72) {
			return age >= 65 ? Tema.PANCHINE : age <= 24 ? Tema.SPORT : age <= 42 && Math.floorMod(h >>> 9, 2L) == 0 ? Tema.ASILO : Math.floorMod(h >>> 11, 2L) == 0 ? Tema.PARCHEGGI : Tema.PULIZIA;
		}
		long at = Math.floorMod(h >>> 20, (long) total);
		for (Peso q : quarter) {
			if (at < q.peso) {
				return q.tema;
			}
			at -= q.peso;
		}
		return quarter.getFirst().tema;
	}
}
