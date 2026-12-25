package it.trapanimafia.personaggi.vita;

import it.trapanimafia.arredi.Tocco;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.CityWeather;
import it.trapanimafia.core.provincia.Tempo;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.Programme;
import it.trapanimafia.world.CityIndex;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.live.Pieces;
import it.trapanimafia.world.live.SetUps;
import it.trapanimafia.world.signals.Premises;
import it.trapanimafia.world.signals.Premises.Spot;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The old men who fish with the rod on its forked stick (phase 15): a straw chair on the quay, the rod that does everything by itself, the bucket. Early in the morning and before supper, when it does not blow
 * and does not rain. What they catch is not the point.
 */
public final class Lenze {
	private static final int PLACES = 7, APART = 26, FRASI = 6;
	private static CityData of;
	private static List<Spot> spots = List.of();
	private static final Map<UUID, Integer> WHO = new HashMap<>();
	private static long shift = Long.MIN_VALUE;
	private static Object census;

	private Lenze() {
	}

	static void register() {
		SetUps.register(Lenze::setUps);
		Premises.open(Lenze::place);
		Programme.register(Lenze::duty);
		Tocco.on((p, city, pos, state) -> {
			boolean bite = Math.floorMod(CityHash.mix(pos.asLong() ^ city.getGameTime() / 400), 5L) == 0;
			p.sendOverlayMessage(Component.translatable("trapani_mafia.lenza." + (bite ? "abbocca" : Math.floorMod(CityHash.mix(city.getGameTime() / 60 ^ pos.asLong()), (long) FRASI))));
			city.playSound(null, pos, bite ? SoundEvents.FISHING_BOBBER_SPLASH : SoundEvents.FISHING_BOBBER_RETRIEVE, SoundSource.BLOCKS, 0.5f, 1);
			return true;
		}, "canna_riposo");
	}

	/** Whether they are there at that hour. */
	public static boolean hours(long day, double hour) {
		if (CityCalendar.quiet(day) || CityWeather.of(day) == CityWeather.Wind.MAESTRALE || Tempo.di(day).pioggia() > 0) {
			return false;
		}
		return Tempo.stagione(day) == Tempo.Stagione.INVERNO ? hour >= 9 && hour < 11.8 : hour >= 6.4 && hour < 9.4 || hour >= 17.2 && hour < 19.6;
	}

	/** Along the quays of the harbour and the sea front, away from who mends the nets: the rod a step before them, and then the water. */
	public static synchronized List<Spot> spots(CityData data, CityIndex index) {
		if (of != data) {
			List<Spot> nets = Reti.spots(data, index);
			spots = Reti.cerca(data, index, new int[][] {{-1700, 150, 900, 640}, {-1500, -620, 1200, -140}}, (x, z) -> nets.stream().allMatch(o -> Math.hypot(o.x() - x, o.z() - z) > 12), 1, 3, 0x7A3, PLACES, APART);
			of = data;
		}
		return spots;
	}

	private static List<Spot> spots() {
		CityRepository.Loaded city = CityRepository.get();
		return city == null ? List.of() : spots(city.data(), city.index());
	}

	private static List<SetUps.SetUp> setUps(long day) {
		List<SetUps.SetUp> out = new ArrayList<>();
		List<Spot> all = spots();
		for (int k = 0; k < all.size(); k++) {
			Spot s = all.get(k);
			for (double[] turn : new double[][] {{6.1, 11.9}, {17, 19.8}}) {
				if (hours(day, turn[0] < 12 ? Tempo.stagione(day) == Tempo.Stagione.INVERNO ? 10 : 8 : 18)) {
					out.add(new SetUps.SetUp("lenza/" + k + (turn[0] < 12 ? "/m" : "/s"), s.x(), s.z(), turn[0], turn[1],
							() -> new Pieces().add("sedia_impagliata", s.x(), s.y(), s.z(), s.way()).add("canna_riposo", s.x() + s.dx(), s.y(), s.z() + s.dz(), s.way()).blocks()));
				}
			}
		}
		return out;
	}

	private static Premises.Place place(int x, int z) {
		for (Spot s : spots()) {
			if (s.x() == x && s.z() == z) {
				return new Premises.Place(0, List.of(s), List.of(s));
			}
		}
		return null;
	}

	private static Programme.Duty duty(Resident r, long day, double hour) {
		if (r.profession() != Profession.PENSIONATO || r.identity().female() || !hours(day, hour)) {
			return null;
		}
		if (census != ResidentsFeature.census() || shift != day) {
			census = ResidentsFeature.census();
			shift = day;
			WHO.clear();
			List<Resident> men = new ArrayList<>();
			for (Resident m : ResidentsFeature.census() == null ? List.<Resident>of() : ResidentsFeature.census().residents()) {
				if (m.alive && m.profession() == Profession.PENSIONATO && !m.identity().female() && m.identity().age() < 84) {
					men.add(m);
				}
			}
			men.sort(Comparator.comparingLong(m -> CityHash.mix(m.id().getLeastSignificantBits() * 31 ^ day / 7))); // the same ones for a week
			for (int k = 0; k < Math.min(men.size(), spots().size()); k++) {
				WHO.put(men.get(k).id(), k);
			}
		}
		Integer k = WHO.get(r.id());
		return k == null ? null : new Programme.Duty(Activity.FRESCO, spots().get(k).x(), spots().get(k).z());
	}
}
