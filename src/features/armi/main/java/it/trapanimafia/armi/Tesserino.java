package it.trapanimafia.armi;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.trapanimafia.core.CityCalendar;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * What is written on the card of the season (phase 29 [AR-22, AR-25]): a cross for each day one goes out, made before going, and what was taken, written down at once. The season is told by the cycle it begins in. Pure.
 */
public record Tesserino(long stagione, List<Uscita> uscite) {
	/** A day out: when, in which district, how many of each species. */
	public record Uscita(long giorno, String ambito, Map<String, Integer> capi) {
		static final Codec<Uscita> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.LONG.fieldOf("giorno").forGetter(Uscita::giorno), Codec.STRING.optionalFieldOf("ambito", "").forGetter(Uscita::ambito),
				Codec.unboundedMap(Codec.STRING, Codec.INT).optionalFieldOf("capi", Map.of()).forGetter(Uscita::capi)).apply(i, Uscita::new));

		int tutti() {
			return capi.values().stream().mapToInt(Integer::intValue).sum();
		}
	}

	public static final Tesserino BIANCO = new Tesserino(Long.MIN_VALUE, List.of());
	public static final Codec<Tesserino> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.LONG.fieldOf("stagione").forGetter(Tesserino::stagione), Uscita.CODEC.listOf().optionalFieldOf("uscite", List.of()).forGetter(Tesserino::uscite)).apply(i, Tesserino::new));

	public Tesserino {
		uscite = List.copyOf(uscite);
	}

	/** The season a day belongs to, by the cycle it began in: January still belongs to the one before. */
	static long stagione(long day) {
		long cycle = Math.floorDiv(day, (long) CityCalendar.CYCLE);
		return CityCalendar.cycleDay(day) <= Calendario.AL ? cycle - 1 : cycle;
	}

	/** The card as it stands on a day: a new season, a white card. */
	Tesserino per(long day) {
		return stagione == stagione(day) ? this : new Tesserino(stagione(day), List.of());
	}

	Uscita di(long day) {
		return uscite.stream().filter(u -> u.giorno == day).findFirst().orElse(null);
	}

	/** How many days out there are in the week of a day, from Monday to Sunday. */
	int settimana(long day) {
		long monday = day - CityCalendar.weekday(day);
		return (int) uscite.stream().filter(u -> u.giorno >= monday && u.giorno < monday + 7).count();
	}

	/** Whether another cross may be made for a day. */
	boolean puo(long day) {
		return per(day).di(day) == null && per(day).settimana(day) < Calendario.A_SETTIMANA;
	}

	/** The cross of a day; nothing changes when there is one already, or when the week is full. */
	Tesserino segna(long day, String district) {
		if (!puo(day)) {
			return this;
		}
		List<Uscita> all = new ArrayList<>(per(day).uscite);
		all.add(new Uscita(day, district, Map.of()));
		return new Tesserino(stagione(day), all);
	}

	/** How many of a species over the season. */
	int stagionali(String species) {
		return uscite.stream().mapToInt(u -> u.capi.getOrDefault(species, 0)).sum();
	}

	/** One more, written down there and then. */
	Tesserino prende(long day, String species) {
		return new Tesserino(stagione, uscite.stream().map(u -> {
			if (u.giorno != day) {
				return u;
			}
			Map<String, Integer> more = new HashMap<>(u.capi);
			more.merge(species, 1, Integer::sum);
			return new Uscita(u.giorno, u.ambito, Map.copyOf(more));
		}).toList());
	}

	/** Whether one more of a species goes over what is allowed: in a day of that species, in a day of all together, in the season. Pure. */
	boolean troppi(long day, String species, Calendario.Apertura a) {
		Uscita u = di(day);
		return u == null || u.capi.getOrDefault(species, 0) >= a.giorno() || u.tutti() >= Calendario.CAPI || a.stagione() > 0 && stagionali(species) >= a.stagione();
	}
}
