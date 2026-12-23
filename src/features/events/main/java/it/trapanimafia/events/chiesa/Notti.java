package it.trapanimafia.events.chiesa;

import it.trapanimafia.core.provincia.Tempo;
import it.trapanimafia.events.processioni.FestaPaese;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import it.trapanimafia.world.city.CityFeatures.Poi;
import it.trapanimafia.world.guide.Guida;
import it.trapanimafia.world.live.SetUps;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * The cold nights (phase 23 [CC-37]): some volunteers go round with hot tea to those who sleep outside. Each of them has a name and a life, invented; one sees only where they sleep. After some evenings
 * of words they trust somebody and come to the room of the parish, and there is nobody at that place any more. No real shelter is meant. Pure but for the map.
 */
public final class Notti {
	/** Those who are outside at the beginning; how many are out at the same time, after how many evenings one accepts a roof. */
	public static final List<String> PERSONE = List.of("nunzio", "rosalba", "saro", "beppe", "lina");
	public static final int INSIEME = 3, SERE = 4;
	static final double DALLE = 20, ALLE = 23.4;
	private static final int FREDDO = 16;

	private Notti() {
	}

	public static boolean fredda(long day) {
		return Tempo.di(day).massima() <= FREDDO;
	}

	public static boolean ora(long day, double hour) {
		return fredda(day) && hour >= DALLE - 0.5 && hour < ALLE;
	}

	/** Who sleeps outside now, given the evenings each has been visited. */
	public static List<String> fuori(Map<String, Integer> evenings) {
		return PERSONE.stream().filter(p -> evenings.getOrDefault(p, 0) < SERE).limit(INSIEME).toList();
	}

	/** Where somebody sleeps: by the station, by the ferries, behind a bank; always the same place. Null where the map has none. */
	public static int[] posto(CityRepository.Loaded data, String who) {
		int k = PERSONE.indexOf(who);
		PoiKind[] kinds = {PoiKind.TRAIN_STATION, PoiKind.FERRY_TERMINAL, PoiKind.BANK, PoiKind.POST_OFFICE, PoiKind.LIBRARY};
		for (Poi p : data.data().pois()) {
			if (p.kind() == kinds[k]) {
				return Guida.door(data, p);
			}
		}
		return null;
	}

	static List<SetUps.SetUp> intorno(CityRepository.Loaded data, Map<String, Integer> evenings, long day, int x0, int z0, int side) {
		List<SetUps.SetUp> out = new ArrayList<>();
		for (String who : fredda(day) ? fuori(evenings) : List.<String>of()) {
			int[] at = posto(data, who);
			if (at != null && at[0] >= x0 && at[0] < x0 + side && at[1] >= z0 && at[1] < z0 + side) {
				out.add(giaciglio(who, at));
			}
		}
		return out;
	}

	public static SetUps.SetUp giaciglio(String who, int[] at) {
		return FestaPaese.vicino(SetUps.FAR + "giaciglio/" + who, "giaciglio", new double[] {at[0] + 0.5, at[1] + 0.5}, 3, 40, 18.5, 24);
	}
}
