package it.trapanimafia.forze;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.Derivato;
import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import it.trapanimafia.world.city.CityFeatures.Poi;
import it.trapanimafia.world.city.ZoneMilitari;
import it.trapanimafia.world.city.ZoneMilitari.Contorno;
import it.trapanimafia.world.guide.Facciate.Fronte;
import it.trapanimafia.world.live.Lavagnette;
import it.trapanimafia.world.live.Pieces;
import it.trapanimafia.world.live.SetUps;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * What a barracks leaves in the shops round it (phase 28 [FA-8]): the bars and the bakeries within two hundred blocks open earlier on working days and take a little more, the nearest trattoria has a fixed menu on Sundays with its blackboard out.
 * Pure, but for the two hooks.
 */
public final class Indotto {
	public static final double VICINO = 200;

	/** The shops of a dataset within reach of a yard with people in it, by their number on the map. */
	private static final Derivato<Map<Long, Poi>> NEGOZI = new Derivato<>((data, index) -> trova(data));

	private Indotto() {
	}

	static void register() {
		it.trapanimafia.world.guide.Bottega.mattiniera = Indotto::mattiniera;
		it.trapanimafia.realestate.bottega.Botteghe.affluenza = Indotto::affluenza;
		SetUps.register(Indotto::menu);
	}

	private static Map<Long, Poi> trova(CityData data) {
		List<Contorno> yards = ZoneMilitari.contorni(data).stream().filter(c -> c.zona().aperta() && c.zona().tipo() != ZoneMilitari.Tipo.ADDESTRAMENTO && c.zona().tipo() != ZoneMilitari.Tipo.ALTURA).toList();
		Map<Long, Poi> out = new HashMap<>();
		for (Poi p : data.pois()) {
			if (mangia(p.kind()) && yards.stream().anyMatch(c -> c.forma().distanceToEdge(p.xDm(), p.zDm()) < VICINO * 10)) {
				out.put(p.osmRef(), p);
			}
		}
		return Map.copyOf(out);
	}

	/** Where who serves goes before and after. */
	private static boolean mangia(PoiKind k) {
		return k == PoiKind.BAR || k == PoiKind.CAFE || k == PoiKind.BAKERY || k == PoiKind.PASTRY || k == PoiKind.RESTAURANT || k == PoiKind.FAST_FOOD || k == PoiKind.TOBACCO;
	}

	/** The shops near a yard in a dataset. */
	public static Map<Long, Poi> negozi(CityData data) {
		Map<Long, Poi> all = NEGOZI.of(data);
		return all == null ? Map.of() : all;
	}

	private static boolean vicino(long ref) {
		CityRepository.Loaded city = CityRepository.get();
		return city != null && negozi(city.data()).containsKey(ref);
	}

	/** Whether a shop opens before the others on a day. */
	static boolean mattiniera(PoiKind kind, long ref, long day) {
		return (kind == PoiKind.BAR || kind == PoiKind.CAFE || kind == PoiKind.BAKERY) && Orario.feriale(day) && vicino(ref);
	}

	/** By how much the takings of a shop grow on a day, one being nothing. */
	static double affluenza(PoiKind kind, long ref, long day) {
		if (!mangia(kind) || !vicino(ref)) {
			return 1;
		}
		boolean work = Orario.feriale(day);
		return switch (kind) {
			case BAR, CAFE, BAKERY, TOBACCO -> work ? 1.18 : 1;
			case RESTAURANT, FAST_FOOD -> CityCalendar.weekday(day) == 6 ? 1.22 : work ? 1.08 : 1.12;
			default -> work ? 1.06 : 1;
		};
	}

	/** The trattoria of the soldiers: the restaurant nearest to a gate, or null when there is none within reach. */
	public static Poi trattoria(CityData data) {
		ZoneMilitari.Zona z = ZoneMilitari.di("giannettino");
		return negozi(data).values().stream().filter(p -> p.kind() == PoiKind.RESTAURANT || p.kind() == PoiKind.FAST_FOOD).min(Comparator.comparingDouble(p -> Math.hypot(p.blockX() - z.varco()[0], p.blockZ() - z.varco()[1]))).orElse(null);
	}

	/** On Sundays its blackboard is out: one price for everything. */
	private static List<SetUps.SetUp> menu(long day) {
		CityRepository.Loaded city = CityRepository.get();
		Poi p = city == null || CityCalendar.weekday(day) != 6 ? null : trattoria(city.data());
		if (p == null) {
			return List.of();
		}
		for (Fronte f : Lavagnette.botteghe(city, p.blockX() - 24, p.blockZ() - 24, 48)) {
			if (f.luogo() != null && f.luogo().osmRef() == p.osmRef()) {
				return List.of(f.allestisce("forze/menu", 1, (at, y) -> new Pieces().add("lavagna_bottega_offerta", at.x(), y, at.z(), f.verso())));
			}
		}
		return List.of();
	}
}
