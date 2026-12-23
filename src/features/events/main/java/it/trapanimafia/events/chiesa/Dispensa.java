package it.trapanimafia.events.chiesa;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.world.gen.CityHash;

/**
 * The larder of a parish (phase 23 [CC-15, CC-16]): what comes in from the offerings, from the shops, from who brings a bag of shopping, and what goes out twice a week to the families that need it. What
 * goes out is never more than what has come in; and when there is not enough for everybody the parcels are lighter, nobody is sent away. Pure.
 *
 * @param scorte the parcels there are; {@code giorno} the last day counted; {@code dati} the parcels given in all, {@code entrati} those that have come in
 */
public record Dispensa(double scorte, long giorno, double entrati, double dati, double ultima) {
	public static final Codec<Dispensa> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.DOUBLE.fieldOf("scorte").forGetter(Dispensa::scorte), Codec.LONG.fieldOf("giorno").forGetter(Dispensa::giorno), Codec.DOUBLE.optionalFieldOf("entrati", 0.0).forGetter(Dispensa::entrati),
			Codec.DOUBLE.optionalFieldOf("dati", 0.0).forGetter(Dispensa::dati), Codec.DOUBLE.optionalFieldOf("ultima", 1.0).forGetter(Dispensa::ultima)).apply(i, Dispensa::new));

	/** What a parcel is worth, in cents of an offering; how much of one makes a thing to eat brought by hand, a crate of what the shops have not sold. */
	public static final long PACCO = 1_500;
	public static final double COSA = 0.15, CASSETTA = 2.5;
	/** The days one gives out the parcels, and the hours. */
	public static final double DALLE = 10, ALLE = 12.5;
	private static final double MOLTI = 60;

	public static Dispensa nuova(long parish, long day) {
		return new Dispensa(6 + tiro(parish, 0, 1, 8), day, 0, 0, 1);
	}

	private static long tiro(long parish, long day, int salt, long of) {
		return Math.floorMod(CityHash.mix(parish * 0x9E3779B97F4A7C15L ^ day * 6_151L ^ salt * 104_729L), of);
	}

	/** On Tuesdays and Fridays, but for the feasts. */
	public static boolean distribuisce(long day) {
		int wd = CityCalendar.weekday(day);
		return (wd == 1 || wd == 4) && !CityCalendar.holiday(day) && CityCalendar.cycleDay(day) != CityCalendar.MISTERI_DAY;
	}

	/** The families a parish looks after: from eight to twenty, more in winter. */
	public static int famiglie(long parish, long day) {
		int month = it.trapanimafia.core.provincia.Tempo.mese(day);
		return 8 + (int) tiro(parish, 0, 2, 10) + (month <= 2 || month == 12 ? 3 : 0);
	}

	public Dispensa entra(double parcels) {
		double in = Math.min(parcels, MOLTI - scorte);
		return new Dispensa(scorte + in, giorno, entrati + in, dati, ultima);
	}

	/** Brings it to a day: the small things that the neighbourhood brings by itself, and the days of the parcels. */
	public Dispensa fino(long parish, long day) {
		Dispensa d = this;
		for (long k = Math.max(giorno + 1, day - 28); k <= day; k++) {
			d = d.entra(1.6 + tiro(parish, k, 3, 20) / 10.0 + (CityCalendar.weekday(k) == 6 ? 5 : 0)); // on Sundays the collection
			if (distribuisce(k)) {
				double want = famiglie(parish, k), given = Math.min(want, d.scorte);
				d = new Dispensa(d.scorte - given, k, d.entrati, d.dati + given, given / want);
			}
			d = new Dispensa(d.scorte, k, d.entrati, d.dati, d.ultima);
		}
		return d;
	}

	/** How it stands, from 0 (empty) to 3 (enough for more than a week). */
	public int stato(long parish, long day) {
		double need = famiglie(parish, day);
		return scorte < need * 0.35 ? 0 : scorte < need * 0.8 ? 1 : scorte < need * 2 ? 2 : 3;
	}
}
