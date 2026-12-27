package it.trapanimafia.civic;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.DailyEvents;
import it.trapanimafia.economy.EconomyFeature;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Census;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.Programme;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.gen.interior.Trade;
import it.trapanimafia.world.live.Campetti;
import it.trapanimafia.world.live.Restituiti;
import net.minecraft.server.MinecraftServer;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The life of the properties given back to the town: when the project opens the rooms of the ground floor are furnished for it ({@link Restituiti}), somebody looks after them in the hours they are open,
 * and the people of the neighbourhood come, the children to do their homework, the old to play cards. Always the same ones, from the census; not all of them every day.
 */
final class CasaComune {
	/** From which hour to which, and on which days, 0 Monday. */
	private record Orario(double from, double to, int lastDay) {
		boolean open(int weekday, double hour) {
			return weekday <= lastDay && hour >= from && hour < to;
		}
	}

	/** A use of a property: its rooms, its hours, how old who goes there is, and how many come. */
	private enum Uso {
		DOPOSCUOLA(Trade.DOPOSCUOLA, 6, 13, 10, Activity.SCHOOL, new Orario(15.5, 18.6, 4)),
		BIBLIOTECA(Trade.BIBLIOTECA, 14, 80, 7, Activity.BAR, new Orario(9, 12.8, 5), new Orario(16, 19.4, 4)),
		CENTRO_GIOVANILE(Trade.GIOVANI, 14, 22, 9, Activity.BAR, new Orario(16.2, 20.4, 6)),
		CENTRO_ANZIANI(Trade.ANZIANI, 65, 99, 10, Activity.BAR, new Orario(9, 12, 6), new Orario(16, 19.2, 6)),
		ANTIRACKET(Trade.ANTIRACKET, 30, 70, 2, Activity.BAR, new Orario(9, 13, 4), new Orario(16, 19, 4)),
		COOPERATIVA(Trade.COOPERATIVA, 25, 75, 3, Activity.MARKET, new Orario(8.5, 13, 5), new Orario(16, 19.5, 5)),
		/** Wooden bows, arrows with a rubber cup and homework (phase 29 [AR-46]): only by the story of the shooting section, never from a call. */
		LABORATORIO_ARCO(Trade.RAGAZZI, 10, 17, 8, Activity.BAR, new Orario(15.8, 18.8, 4)),
		/** The people's gym (phase 16 [NC-93]): boxing and gymnastics for the young of the quarter, in the evening, for a few euros a month. */
		PALESTRA(Trade.GYM, 14, 60, 12, Activity.BAR, new Orario(17, 21, 5)),
		/** A post of the municipal police in what the organisation owned: those who come are who has something to report. */
		PRESIDIO(Trade.POLICE, 18, 90, 2, Activity.BAR, new Orario(8, 20, 6)),
		/**
		 * The pitch given back (phase 16 [NC-93]): the property becomes the seat and the changing rooms of a football school for the children of the
		 * quarter, and the nearest pitch gets its goals ({@link Campetti}); after school, and in summer in the morning too.
		 */
		CAMPETTO(Trade.GYM, 7, 14, 14, Activity.PASSEGGIATA, new Orario(16, 19.5, 5));

		final Trade trade;
		final int youngest, oldest, guests;
		final Activity doing;
		final List<Orario> hours;

		Uso(Trade trade, int youngest, int oldest, int guests, Activity doing, Orario... hours) {
			this.trade = trade;
			this.youngest = youngest;
			this.oldest = oldest;
			this.guests = guests;
			this.doing = doing;
			this.hours = List.of(hours);
		}

		static Uso of(String use) {
			for (Uso u : values()) {
				if (u.name().equalsIgnoreCase(use)) {
					return u;
				}
			}
			return null;
		}

		boolean open(long day, double hour) {
			return !CityCalendar.holiday(day) && (this != DOPOSCUOLA || DailyEvents.school(day)) && (hours.stream().anyMatch(o -> o.open(CityCalendar.weekday(day), hour))
					|| this == CAMPETTO && DailyEvents.summer(day) && CityCalendar.weekday(day) <= 5 && hour >= 9.5 && hour < 12.5);
		}

		/** Who would look after such a place, as a job or for nothing. */
		boolean looksAfter(Resident r) {
			int age = r.identity().age();
			return switch (this) {
				case DOPOSCUOLA -> r.profession() == Profession.PENSIONATO && age < 74 || r.profession() == Profession.STUDENTE && age >= 19;
				case BIBLIOTECA -> r.profession() == Profession.PENSIONATO && age < 76 || r.profession() == Profession.DISOCCUPATO;
				case CENTRO_GIOVANILE -> r.profession() == Profession.DISOCCUPATO || r.profession() == Profession.STUDENTE && age >= 21;
				case CENTRO_ANZIANI -> r.profession() == Profession.CASALINGO || r.profession() == Profession.DISOCCUPATO;
				case ANTIRACKET -> r.profession() == Profession.PENSIONATO && age < 74;
				case LABORATORIO_ARCO -> r.profession() == Profession.PENSIONATO && age < 70 || r.profession() == Profession.STUDENTE && age >= 21 || r.profession() == Profession.CASALINGO && age < 60;
				case COOPERATIVA -> r.profession() == Profession.DISOCCUPATO; // it is work, with a contract
				case PRESIDIO -> r.profession() == Profession.VIGILE;
				// who trains the young for nothing: a fit pensioner, a student of sport, someone without work
				case PALESTRA -> r.profession() == Profession.PENSIONATO && age < 68 || r.profession() == Profession.DISOCCUPATO && age < 50
						|| r.profession() == Profession.STUDENTE && age >= 20;
				// the coach of the children: who played once, who studies sport, who has the afternoon free
				case CAMPETTO -> r.profession() == Profession.PENSIONATO && age < 70 || r.profession() == Profession.STUDENTE && age >= 20
						|| r.profession() == Profession.DISOCCUPATO && age < 45;
			};
		}
	}

	/** What somebody does there: for which property, whether they work in it. */
	private record Parte(CivicData.Confiscation where, Uso use, boolean works) {
	}

	/** How far people come from, in blocks. */
	private static final double NEIGHBOURHOOD = 420;
	private static final int STAFF = 2;
	/** What the cooperative sells, as a stall of the market (ShopCatalog). */
	private static final String GOODS = "cooperativa";

	private static Map<UUID, Parte> parts = Map.of();
	/** The pitch of each football school, by the id of its property. */
	private static Map<Integer, Campetti.Campo> fields = Map.of();
	private static List<CivicData.Confiscation> of = List.of();
	private static Census census;

	private CasaComune() {
	}

	static void register() {
		Programme.register(CasaComune::duty);
	}

	/** Every five seconds: the ground floors, and who sells at the cooperative what the confiscated lands give. */
	static void tick(MinecraftServer server, CivicData data, long day, double hour) {
		update(data);
		parts.forEach((id, p) -> {
			if (p.use == Uso.COOPERATIVA && p.works) {
				CittadinoEntity e = ResidentsFeature.director() == null ? null : ResidentsFeature.director().entityOf(id);
				if (e != null && p.use.open(day, hour) && e.activity() == Activity.WORK && e.arrived()) {
					EconomyFeature.PEDDLERS.putIfAbsent(id, GOODS);
				} else {
					EconomyFeature.PEDDLERS.remove(id, GOODS);
				}
			}
		});
	}

	static void clear() {
		parts.keySet().forEach(id -> EconomyFeature.PEDDLERS.remove(id, GOODS));
		parts = Map.of();
		fields = Map.of();
		of = List.of();
		census = null;
	}

	/** The rooms of a use; null for one the mod knows nothing of. */
	static Trade trade(String use) {
		Uso u = Uso.of(use);
		return u == null ? null : u.trade;
	}

	/** Tells the world which ground floors are the town's, and who goes there, when something has changed. */
	static void update(CivicData data) {
		CityRepository.Loaded city = CityRepository.get();
		Census now = ResidentsFeature.census();
		List<CivicData.Confiscation> open = data.confiscations().stream().filter(c -> c.assigned() && Uso.of(c.use()) != null).toList();
		if (city == null || now == null || now == census && sameAs(open)) {
			return;
		}
		census = now;
		of = open;
		List<Restituiti.Bene> all = new ArrayList<>();
		Map<UUID, Parte> people = new HashMap<>();
		Map<Integer, Campetti.Campo> pitches = new HashMap<>();
		for (CivicData.Confiscation c : open) {
			Uso use = Uso.of(c.use());
			Campetti.Campo field = use == Uso.CAMPETTO ? Campetti.campo(city.data(), city.index(), c.x(), c.z()) : null;
			if (field != null) {
				pitches.put(c.id(), field);
			}
			Restituiti.Bene bene = Restituiti.of(city.data(), city.index(), c.x(), c.z(), use.trade);
			if (bene != null) {
				all.add(bene);
			}
			people.putAll(people(now, c, use, people));
		}
		Restituiti.set(all);
		parts = people;
		fields = pitches;
		Campetti.set(List.copyOf(pitches.values()));
	}

	private static boolean sameAs(List<CivicData.Confiscation> open) {
		if (open.size() != of.size()) {
			return false;
		}
		for (int k = 0; k < open.size(); k++) {
			if (open.get(k).id() != of.get(k).id() || !open.get(k).use().equals(of.get(k).use())) {
				return false;
			}
		}
		return true;
	}

	private static double far(Resident r, CivicData.Confiscation c) {
		return Math.hypot(r.home().doorX() - c.x(), r.home().doorZ() - c.z());
	}

	/** The nearest ones who would work there, and the nearest of the right age. Pure. */
	private static Map<UUID, Parte> people(Census census, CivicData.Confiscation c, Uso use, Map<UUID, Parte> taken) {
		Map<UUID, Parte> out = new HashMap<>();
		Comparator<Resident> nearest = Comparator.<Resident>comparingDouble(r -> far(r, c)).thenComparing(Resident::id);
		List<Resident> free = census.residents().stream().filter(r -> r.alive && r.faction.isEmpty() && !taken.containsKey(r.id())).toList();
		free.stream().filter(use::looksAfter).sorted(nearest).limit(STAFF).forEach(r -> out.put(r.id(), new Parte(c, use, true)));
		free.stream().filter(r -> !out.containsKey(r.id()) && r.identity().age() >= use.youngest && r.identity().age() <= use.oldest && far(r, c) < NEIGHBOURHOOD).sorted(nearest).limit(use.guests)
				.forEach(r -> out.put(r.id(), new Parte(c, use, false)));
		return out;
	}

	private static Programme.Duty duty(Resident r, long day, double hour) {
		Parte p = parts.get(r.id());
		if (p == null || !p.use.open(day, hour)) {
			return null;
		}
		// who looks after it is always there; the others two days in three, and the homework every day
		long turn = r.id().getLeastSignificantBits() ^ day * 0x9E3779B97F4A7C15L;
		if (!p.works && p.use != Uso.DOPOSCUOLA && Math.floorMod(turn >>> 17, 3L) == 0) {
			return null;
		}
		Campetti.Campo field = p.use == Uso.CAMPETTO ? fields.get(p.where.id()) : null;
		if (field != null) {
			int[] at = spot(field, r, day, hour, p.works);
			return new Programme.Duty(Activity.PASSEGGIATA, at[0], at[1]);
		}
		return new Programme.Duty(p.works ? Activity.WORK : p.use.doing, p.where.x(), p.where.z());
	}

	/** Where somebody is on the pitch: the coach on the side line, the children all over it, somewhere else every ten minutes. Pure. */
	static int[] spot(Campetti.Campo field, Resident r, long day, double hour, boolean coach) {
		if (coach) {
			return field.at(0, field.wide());
		}
		long h = CityHash.mix(r.id().getLeastSignificantBits() ^ day * 31 + (long) (hour * 6));
		int along = (int) Math.floorMod(h, 2L * field.half() - 1) - (field.half() - 1);
		int across = (int) Math.floorMod(h >>> 20, 2L * field.wide() - 1) - (field.wide() - 1);
		return field.at(along, across);
	}

	/** How many have a part in the places given back: {who look after them, who go there}. For the tests. */
	static int[] count(Census census, CivicData.Confiscation c) {
		int[] n = {0, 0};
		people(census, c, Uso.of(c.use()), Map.of()).values().forEach(p -> n[p.works ? 0 : 1]++);
		return n;
	}

	static boolean open(String use, long day, double hour) {
		return Uso.of(use).open(day, hour);
	}
}
