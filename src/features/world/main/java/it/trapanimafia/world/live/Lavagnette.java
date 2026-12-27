package it.trapanimafia.world.live;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import it.trapanimafia.world.city.CityFeatures.Building;
import it.trapanimafia.world.city.CityFeatures.Poi;
import it.trapanimafia.world.guide.Bottega;
import it.trapanimafia.world.guide.Facciate;
import it.trapanimafia.world.guide.Facciate.Fronte;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.util.Util;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The blackboards before the shops (phase 22 [CO-2, CO-8, CO-21]): one shop in three has one out, and whoever is shut for holidays, for a mourning or for rest says so there; before the pharmacy on duty
 * there is the green cross in chalk; in the weeks of the sales the poster hangs over it at the shops of clothes and shoes.
 */
public final class Lavagnette {
	private static final Map<Long, List<Fronte>> TROVATE = new ConcurrentHashMap<>();
	private static final Set<Long> CHIESTE = ConcurrentHashMap.newKeySet();

	private Lavagnette() {
	}

	public static void register() {
		ServerLifecycleEvents.SERVER_STOPPED.register(s -> {
			TROVATE.clear();
			CHIESTE.clear();
		});
		SetUps.register(Lavagnette::intorno);
	}

	private static List<SetUps.SetUp> intorno(long day, int x0, int z0, int side) {
		CityRepository.Loaded data = CityRepository.ready(x0 + side / 2, z0 + side / 2);
		if (data == null) {
			return null;
		}
		long key = (long) x0 << 32 | z0 & 0xFFFFFFFFL;
		List<Fronte> fronts = TROVATE.get(key);
		if (fronts == null) {
			if (CHIESTE.add(key)) {
				Util.backgroundExecutor().execute(() -> {
					List<Fronte> found = List.of();
					try {
						found = botteghe(data, x0, z0, side);
					} catch (RuntimeException e) {
						it.trapanimafia.TrapaniMafiaMod.LOGGER.warn("Lavagnette: {} {}", x0, z0, e);
					}
					TROVATE.put(key, found);
					CHIESTE.remove(key);
				});
			}
			return null;
		}
		return cose(fronts, day);
	}

	/** The fronts of the shops of a square that the map knows. Any thread. */
	public static List<Fronte> botteghe(CityRepository.Loaded data, int x0, int z0, int side) {
		List<Fronte> out = new ArrayList<>();
		for (int b : data.index().buildings(x0, z0, x0 + side, z0 + side)) {
			Building bd = data.data().buildings().get(b);
			for (int li = 0; li < bd.lots().size(); li++) {
				int x = bd.lots().get(li).doorX(), z = bd.lots().get(li).doorZ();
				if (x < x0 || z < z0 || x >= x0 + side || z >= z0 + side || it.trapanimafia.world.gen.Houses.business(data.data(), data.index(), b, li) == null) {
					continue;
				}
				Fronte f = Facciate.di(data, (px, pz) -> "bottega", b, li);
				if (f != null && f.luogo() != null) {
					out.add(f);
				}
			}
		}
		return List.copyOf(out);
	}

	/** The things of some shops on a day. */
	public static List<SetUps.SetUp> cose(List<Fronte> fronts, long day) {
		List<Poi> with = Bottega.conCartello(fronts.stream().map(Fronte::luogo).toList(), day);
		List<SetUps.SetUp> out = new ArrayList<>();
		for (Fronte f : fronts) {
			Poi shop = f.luogo();
			if (distributore(shop)) {
				out.add(f.allestisce(SetUps.FAR + "distributore/" + shop.osmRef(), 3, (at, y) -> new Pieces().add("distributore_automatico", at.x(), y, at.z(), f.verso())));
			}
			boolean sales = saldi(day) && (shop.kind() == PoiKind.CLOTHES || shop.kind() == PoiKind.SHOES || shop.kind() == PoiKind.GIFT);
			if (!with.contains(shop) && !sales) {
				continue;
			}
			String what = quale(shop, day);
			if (what == null) {
				continue;
			}
			out.add(f.allestisce(SetUps.FAR + "lavagna/" + shop.osmRef() + "/" + what + (sales ? "/saldi" : ""), 1, (at, y) -> {
				Pieces p = new Pieces().add("lavagna_bottega_" + what, at.x(), y, at.z(), f.verso());
				return sales ? p.add("manifesto_saldi", at.x(), y + 1, at.z(), f.verso()) : p;
			}));
		}
		return out;
	}

	/** Whether there is a vending machine beside a shop (phase 22 [CO-9]): one tobacconist in two, one laundry or supermarket in three. */
	static boolean distributore(Poi shop) {
		int of = shop.kind() == PoiKind.TOBACCO ? 2 : shop.kind() == PoiKind.SUPERMARKET || shop.kind() == PoiKind.LAUNDRY || shop.kind() == PoiKind.NEWSAGENT ? 3 : 0;
		return of > 0 && Math.floorMod(shop.osmRef() / 7, (long) of) == 0;
	}

	/** What a shop writes on it; null for a pharmacy that has nothing to say. */
	static String quale(Poi shop, long day) {
		Bottega.Giorno g = Bottega.di(shop.kind(), shop.osmRef(), day);
		return switch (g.motivo()) {
			case FERIE, STAGIONE -> "ferie";
			case LUTTO -> "lutto";
			case RIPOSO -> "riposo";
			case TURNO -> "turno";
			default -> shop.kind() == PoiKind.PHARMACY ? null : g.ore() == null || g.ore().length == 0 ? "riposo" : Math.floorMod(shop.osmRef() + day / 3, 4L) == 0 ? "offerta" : "aperto";
		};
	}

	/** The sales (phase 22 [CO-21]): in Sicily from the first days of January to the middle of March, and from the first of July to the middle of September. */
	public static boolean saldi(long day) {
		int m = it.trapanimafia.core.provincia.Tempo.mese(day);
		return m <= 2 || m == 7 || m == 8;
	}

	/** How many hundredths a shop takes off on a day of the sales, more as they go on; nothing outside of them. */
	public static int sconto(long ref, long day) {
		if (!saldi(day)) {
			return 0;
		}
		int since = 0;
		while (since < CityCalendar.CYCLE && saldi(day - since - 1)) {
			since++;
		}
		int start = 20 + (int) Math.floorMod(ref * 31, 3L) * 5;
		return Math.min(50, start + since * 5);
	}
}
