package it.trapanimafia.provincia.orto;

import it.trapanimafia.core.provincia.Tempo;
import it.trapanimafia.world.gen.CityHash;

import java.util.List;

/**
 * What a trattoria asks of who grows (phase 25 [IT-31]): so many pieces of something of the season, by a day, at a price a little better than the market's because it comes from near. Saved as its fields.
 */
public final class Ordine {
	public static final int GIORNI = 4;
	public String locale = "", che = "";
	public int quanti, x, z;
	public long entro, prezzo;
	public boolean accettato;

	/** The order of a day in a town, or null: every other day somebody calls. @param worth what a piece is worth at the greengrocer's, in cents */
	public static Ordine di(String town, long day, List<String> names, List<int[]> doors, java.util.function.ToLongFunction<String> worth) {
		long h = CityHash.mix(town.hashCode() * 71L + day / 2);
		int month = Tempo.mese(day / 2 * 2); // the same call for two days, also when the month turns
		List<Ortaggio> now = Ortaggio.tutti().stream().filter(o -> o.cresce().contains(month)).toList();
		if (names.isEmpty() || now.isEmpty()) {
			return null;
		}
		Ordine o = new Ordine();
		int k = (int) Math.floorMod(h, (long) names.size());
		Ortaggio what = now.get((int) Math.floorMod(h >>> 9, (long) now.size()));
		o.locale = names.get(k);
		o.x = doors.get(k)[0];
		o.z = doors.get(k)[1];
		o.che = what.id();
		o.quanti = 6 + (int) Math.floorMod(h >>> 17, 9L);
		o.entro = day + GIORNI;
		o.prezzo = Math.round(worth.applyAsLong(what.oggetto()) * o.quanti * 1.6 / 50.0) * 50;
		return o;
	}
}
