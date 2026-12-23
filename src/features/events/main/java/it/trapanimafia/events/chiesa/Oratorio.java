package it.trapanimafia.events.chiesa;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.DailyEvents;
import it.trapanimafia.events.chiesa.Parrocchie.Chiesa;
import it.trapanimafia.events.processioni.FestaPaese;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.Programme;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import it.trapanimafia.world.city.CityFeatures.Poi;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.guide.Messe.Comunita;
import it.trapanimafia.world.live.SetUps;

import java.util.ArrayList;
import java.util.List;

/**
 * The courtyard of a parish (phase 23 [CC-17, CC-18, CC-20]): in the afternoons after school the children with the table football and the ping-pong; the mornings of the Grest when school is over; the rail
 * with the clothes that have been given; the tables of the lunch that is for everybody, once in autumn. Pure but for the map.
 */
public final class Oratorio {
	/** The Sunday of the lunch, the nearest in this calendar to the one of the poor, in November; and its hours. */
	public static final int TAVOLATA = 20, TAVOLI = 4;
	static final double PRANZO_DA = 12.3, PRANZO_A = 15.2;
	private static final double DOPO_SCUOLA = 16.2, CENA = 18.5, MATTINA = 9, MEZZOGIORNO = 12.7;

	private Oratorio() {
	}

	/** Two parishes in three have a courtyard and somebody to look after it. */
	public static boolean ha(Chiesa c) {
		return c.comunita() == Comunita.PARROCCHIA && Math.floorMod(CityHash.mix(c.ref() * 7 + 3), 3L) != 0;
	}

	/** The weeks of games of the beginning of the summer. */
	public static boolean grest(long day) {
		int c = CityCalendar.cycleDay(day), wd = CityCalendar.weekday(day);
		return c >= 11 && c <= 15 && wd != 6 && !CityCalendar.solemn(day);
	}

	/** From when to when it is open on a day; null when it is not. */
	static double[] orario(long day) {
		return grest(day) ? new double[] {MATTINA, MEZZOGIORNO} : DailyEvents.school(day) && CityCalendar.weekday(day) < 5 && !CityCalendar.solemn(day) ? new double[] {DOPO_SCUOLA, CENA} : null;
	}

	public static boolean aperto(long day, double hour) {
		double[] h = orario(day);
		return h != null && hour >= h[0] && hour < h[1];
	}

	/** Whether the lunch for everybody is laid at a parish: at the bigger ones, those that give out the parcels in the street. */
	public static boolean tavolata(Chiesa c, long day) {
		return CityCalendar.cycleDay(day) == TAVOLATA && Banco.tavolo(c) && Math.floorMod(CityHash.mix(c.ref() * 29), 3L) == 0;
	}

	static String nome(Chiesa c, String what) {
		return SetUps.FAR + "oratorio/" + c.ref() + "/" + what;
	}

	static List<SetUps.SetUp> intorno(long day, int x0, int z0, int side) {
		CityRepository.Loaded data = CityRepository.ready(x0 + side / 2, z0 + side / 2);
		if (data == null) {
			return null;
		}
		List<SetUps.SetUp> out = new ArrayList<>();
		for (int k : data.index().pois(x0, z0, x0 + side - 1, z0 + side - 1)) {
			Poi p = data.data().pois().get(k);
			Chiesa c = p.kind() == PoiKind.PLACE_OF_WORSHIP ? Parrocchie.di(data, p) : null;
			if (c != null) {
				out.addAll(allestimenti(c, day));
			}
		}
		return out;
	}

	/** What stands in the churchyard of a parish on a day. */
	public static List<SetUps.SetUp> allestimenti(Chiesa c, long day) {
		List<SetUps.SetUp> out = new ArrayList<>();
		double[] door = {c.sagrato()[0] + 0.5, c.sagrato()[1] + 0.5}, open = orario(day);
		if (ha(c) && open != null && !tavolata(c, day)) {
			out.add(FestaPaese.vicino(nome(c, "balilla"), "calcio_balilla", door, 5, 40, open[0] - 0.3, open[1] + 0.2));
			out.add(FestaPaese.vicino(nome(c, "pingpong"), "tavolo_pingpong", door, 9, 40, open[0] - 0.3, open[1] + 0.2));
			if (grest(day)) {
				out.add(FestaPaese.vicino(nome(c, "grest"), "striscione_grest", door, 4, 40, open[0] - 1, open[1] + 1));
			}
		}
		if (Banco.tavolo(c) && Dispensa.distribuisce(day)) {
			out.add(FestaPaese.vicino(nome(c, "guardaroba"), "appenderia", door, 7, 40, Dispensa.DALLE - 0.4, Dispensa.ALLE + 0.2));
		}
		if (tavolata(c, day)) {
			out.add(FestaPaese.vicino(nome(c, "pentola"), "pentolone_sagra", door, 4, 40, PRANZO_DA - 1.5, PRANZO_A + 0.3));
			for (int n = 0; n < TAVOLI; n++) {
				out.add(FestaPaese.vicino(nome(c, "tavola/" + n), "tavolata_sagra", door, 6 + n * 3, 50, PRANZO_DA - 1, PRANZO_A + 0.3));
			}
		}
		return out;
	}

	/** Where one is by a piece: round it, never on it. */
	public static int[] accanto(int x, int z, long h, int far) {
		double a = Math.floorMod(h, 12L) / 12.0 * Math.PI * 2;
		return new int[] {x + (int) Math.round(Math.cos(a) * far + 0.5), z + (int) Math.round(Math.sin(a) * far)};
	}

	static Programme.Duty duty(Resident r, long day, double hour) {
		int age = r.identity().age();
		boolean games = age >= 6 && age <= 14 && aperto(day, hour), leads = age >= 17 && age <= 23 && aperto(day, hour), lunch = CityCalendar.cycleDay(day) == TAVOLATA && hour >= PRANZO_DA && hour < PRANZO_A;
		if (!games && !leads && !lunch) {
			return null;
		}
		Chiesa c = Parrocchie.di(r.habits().churchX(), r.habits().churchZ());
		long h = CityHash.mix(r.id().getLeastSignificantBits() ^ c.ref() * 17 ^ (lunch ? 0 : day)), share = Math.floorMod(h, 100L);
		if (lunch && tavolata(c, day)) { // who is alone, some families, whoever feels like it: one does not ask who is who
			if (share >= (age >= 65 ? 26 : 8)) {
				return null;
			}
			var at = SetUps.posto(nome(c, "tavola/" + Math.floorMod(h >>> 9, (long) TAVOLI)));
			int[] to = at == null ? c.sagrato() : accanto(at.getX(), at.getZ(), h >>> 14, 2);
			return new Programme.Duty(Activity.LUNCH, to[0], to[1]);
		}
		if (!ha(c) || lunch || share >= (games ? 42 : 5)) {
			return null;
		}
		var at = SetUps.posto(nome(c, Math.floorMod(h >>> 9, 2L) == 0 ? "balilla" : "pingpong"));
		int[] to = at == null ? c.sagrato() : accanto(at.getX(), at.getZ(), h >>> 14, 2 + (int) Math.floorMod(h >>> 20, 2L));
		return new Programme.Duty(Activity.PASSEGGIATA, to[0], to[1]);
	}
}
