package it.trapanimafia.residents.gen;

import it.trapanimafia.residents.model.Appearance;
import it.trapanimafia.residents.model.Census;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.model.Trait;
import it.trapanimafia.residents.sim.PlaceBook;
import it.trapanimafia.residents.sim.PlaceBook.Place;
import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityEnums;
import it.trapanimafia.world.city.CityEnums.BuildingKind;
import it.trapanimafia.world.city.CityFeatures.Building;
import it.trapanimafia.world.city.CityFeatures.Lot;
import it.trapanimafia.world.city.CityFeatures.Poi;
import it.trapanimafia.world.gen.monument.Monument;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.SplittableRandom;
import java.util.UUID;

/**
 * Builds the census deterministically from (world seed, city data): the same world always gets the same
 * citizens. Households live in the real lots of the city, each quarter with its own people ({@link Quartiere}); workers are employed by the
 * real shops, offices and services mapped in OpenStreetMap, where there is somebody in each before there are two in one.
 */
public final class CensusGenerator {
	private record Flat(int doorX, int doorZ, int floor, long buildingRef, String street, String number, Luogo.Vita life) {
	}

	private record WorkSlot(Profession job, Poi poi) {
	}

	private final CityData data;
	private final PlaceBook places;
	/** The fields of the towns of the province that have hands already, and how many. */
	private final Map<Place, Integer> farms = new java.util.LinkedHashMap<>();
	private final SplittableRandom rng;
	private final long seed;
	private final Luogo where;
	/** What the names of the people are made from beside the seed: nothing for the city, whose people are the same since the first world. */
	private final String mark;
	private final List<Resident> residents = new ArrayList<>();
	private final List<Flat> flats = new ArrayList<>();
	private final List<WorkSlot> slots = new ArrayList<>();
	private int nextFlat;
	private int nextSlot;
	private int household;

	private CensusGenerator(CityData data, PlaceBook places, long seed, Luogo where, String mark) {
		this.data = data;
		this.places = places;
		this.seed = seed;
		this.where = where;
		this.mark = mark;
		this.rng = new SplittableRandom(seed ^ 0x7472617061_6E69L);
	}

	public static Census generate(CityData data, PlaceBook places, long seed, int target) {
		CensusGenerator g = new CensusGenerator(data, places, seed, Luogo.TRAPANI, "");
		g.collectFlats();
		g.collectWorkplaces();
		while (g.residents.size() < target && !g.flats.isEmpty()) {
			g.household();
		}
		g.friends();
		return Ruoli.settle(new Census(Census.VERSION, seed, data.osmTimestamp(), g.residents), data);
	}

	/**
	 * The people of the towns of a square of the province (phase 20 [PV-2]): one for so many flats, never more than {@code most}. They have no part in the story of the city
	 * and are not saved: the same world makes the same people every time.
	 */
	public static Census generate(CityData data, PlaceBook places, long seed, Luogo where, String mark, int flatsEach, int most) {
		CensusGenerator g = new CensusGenerator(data, places, seed ^ CityHashes.mix(mark.hashCode()), where, mark);
		g.collectFlats();
		g.collectWorkplaces();
		int target = Math.clamp(g.flats.size() / flatsEach, Math.min(40, g.flats.size()), most);
		while (g.residents.size() < target && !g.flats.isEmpty()) {
			g.household();
		}
		g.friends();
		return Ruoli.inPaese(new Census(Census.VERSION, seed, data.osmTimestamp(), g.residents));
	}

	private static final class CityHashes {
		static long mix(long v) {
			return it.trapanimafia.world.gen.CityHash.mix(v);
		}
	}

	// ------------------------------------------------------------------ inputs

	private void collectFlats() {
		for (int index = 0; index < data.buildings().size(); index++) {
			Building b = data.buildings().get(index);
			if (where == Luogo.TRAPANI && !b.hasFlag(CityEnums.FLAG_IN_COMUNE)) {
				continue;
			}
			if (where != Luogo.TRAPANI) {
				double[] c = b.shape().centroid();
				if (!where.here(b.flags(), c[0] / 10, c[1] / 10)) {
					continue;
				}
			}
			boolean housing = switch (b.kind()) {
				case GENERIC, RESIDENTIAL, APARTMENTS, HOUSE, TERRACE -> true;
				case COMMERCIAL, RETAIL -> b.levels() > 1;
				default -> false;
			};
			if (!housing) {
				continue;
			}
			double lotArea = b.shape().areaSquareMetres() / Math.max(1, b.lots().size());
			boolean historic = b.hasFlag(CityEnums.FLAG_HISTORIC_CENTRE);
			Monument drawn = Monument.ofBuilding(data, index);
			if (drawn != null && !drawn.abitato()) {
				continue;
			}
			for (Lot lot : b.lots()) {
				if (drawn != null && lot != b.lots().getFirst() && !drawn.keepsDoor(lot.doorX(), lot.doorZ())) {
					continue; // a building drawn by hand has kept only some of its doors
				}
				int levels = Math.max(1, b.levels() + lot.levelsDelta());
				int count = (int) Math.clamp(Math.round(lotArea * levels / 85.0), 1, 30);
				if (historic) {
					count *= 2; // the old town is where players start: denser life
				}
				String street = data.string(lot.street());
				String number = data.string(lot.houseNumber());
				if (!lot.conPorta()) {
					continue; // walled in: nobody goes in or out
				}
				if (where != Luogo.TRAPANI && where.vuota(it.trapanimafia.world.live.LotLife.seme(b, b.lots().indexOf(lot)))) {
					continue; // one of the old houses the town gives away
				}
				Luogo.Vita life = where.life(lot.doorX(), lot.doorZ());
				for (int k = 0; k < count; k++) {
					if (rng.nextInt(100) >= life.lived()) {
						continue; // a room to let, or a house that is shut
					}
					int floor = b.kind() == BuildingKind.COMMERCIAL || b.kind() == BuildingKind.RETAIL ? 1 + k % Math.max(1, levels - 1) : k % levels;
					flats.add(new Flat(lot.doorX(), lot.doorZ(), floor, b.osmRef(), street == null ? "" : street, number == null ? "" : number, life));
				}
			}
		}
		shuffle(flats);
	}

	/** The jobs of the town, in rounds: first one for every place, then the second of each, and so on, so that with few people at work no shop stays shut. */
	private void collectWorkplaces() {
		List<List<WorkSlot>> rounds = new ArrayList<>();
		for (Poi p : data.pois()) {
			if (!where.here(p.flags(), p.blockX(), p.blockZ())) {
				continue;
			}
			Profession job = Profession.forPoi(p.kind());
			if (job == null) {
				continue;
			}
			int staff = Math.max(1, job.staffPerWorkplace());
			if (p.kind() == CityEnums.PoiKind.POLICE) {
				job = Profession.corps(data.string(p.name()));
			}
			int together = together(job);
			for (int i = 0; i < staff; i++) {
				while (rounds.size() <= i / together) {
					rounds.add(new ArrayList<>());
				}
				rounds.get(i / together).add(new WorkSlot(job, p));
			}
		}
		for (List<WorkSlot> round : rounds) {
			shuffle(round);
			slots.addAll(round);
		}
	}

	/** How many a place needs to do what it is for: a police station is not one man. */
	private static int together(Profession job) {
		return job.lawEnforcement() ? 5 : switch (job) {
			case MEDICO, INFERMIERE, MAGISTRATO -> 3;
			case INSEGNANTE, RISTORATORE, BARISTA -> 2;
			default -> 1;
		};
	}

	private <T> void shuffle(List<T> list) {
		for (int i = list.size() - 1; i > 0; i--) {
			int j = rng.nextInt(i + 1);
			T t = list.get(i);
			list.set(i, list.get(j));
			list.set(j, t);
		}
	}

	// ------------------------------------------------------------------ households

	private void household() {
		Flat flat = flats.get(nextFlat++ % flats.size());
		int id = household++;
		int roll = rng.nextInt(100);
		// which of the six households, as common as it is in this quarter
		int[] shares = flat.life().households();
		int kind = 0;
		for (int left = roll; kind < shares.length - 1 && left >= shares[kind]; kind++) {
			left -= shares[kind];
		}
		boolean old = flat.life().old();
		String fatherName = NameBank.surname(rng);
		String motherName = NameBank.surname(rng);
		List<Resident> members = new ArrayList<>();
		if (kind == 0) { // single person, often elderly
			boolean female = rng.nextBoolean();
			int age = rng.nextInt(6) < (old ? 4 : 2) ? 65 + rng.nextInt(25) : 24 + rng.nextInt(40);
			members.add(person(female, age, female ? motherName : fatherName, flat, id));
		} else if (kind == 1) { // couple
			int age = (old ? 34 : 25) + rng.nextInt(old ? 48 : 52);
			members.add(person(false, age, fatherName, flat, id));
			members.add(person(true, Math.max(20, age - 4 + rng.nextInt(7)), motherName, flat, id));
		} else if (kind == 2) { // couple with children
			int age = 28 + rng.nextInt(28);
			Resident father = person(false, age, fatherName, flat, id);
			Resident mother = person(true, Math.max(22, age - 5 + rng.nextInt(7)), motherName, flat, id);
			members.add(father);
			members.add(mother);
			int kids = 1 + rng.nextInt(3);
			for (int k = 0; k < kids; k++) {
				members.add(person(rng.nextBoolean(), Math.max(0, age - 24 - rng.nextInt(16)), fatherName, flat, id));
			}
		} else if (kind == 3) { // single parent
			int age = 30 + rng.nextInt(22);
			members.add(person(true, age, motherName, flat, id));
			String kidsName = NameBank.surname(rng);
			int kids = 1 + rng.nextInt(2);
			for (int k = 0; k < kids; k++) {
				members.add(person(rng.nextBoolean(), Math.max(0, age - 22 - rng.nextInt(14)), kidsName, flat, id));
			}
		} else if (kind == 4) { // three generations under one roof
			int age = 35 + rng.nextInt(20);
			members.add(person(false, age, fatherName, flat, id));
			members.add(person(true, Math.max(25, age - 4 + rng.nextInt(6)), motherName, flat, id));
			members.add(person(rng.nextBoolean(), Math.max(0, age - 26 - rng.nextInt(12)), fatherName, flat, id));
			boolean grandmother = rng.nextInt(3) != 0;
			members.add(person(grandmother, age + 26 + rng.nextInt(10), grandmother ? NameBank.surname(rng) : fatherName, flat, id));
		} else { // elderly couple
			int age = 66 + rng.nextInt(20);
			members.add(person(false, age, fatherName, flat, id));
			members.add(person(true, age - 3 + rng.nextInt(5), motherName, flat, id));
		}
		link(members);
		// where the household comes from, with numbers of its own: the rest of the census draws what it always drew (phase 16)
		residents.addAll(Origini.household(members, seed, id));
	}

	/** Spouses (first two adults of different sex), parents and children inside one household. */
	private void link(List<Resident> members) {
		Resident a = null, b = null;
		for (Resident r : members) {
			if (r.identity().age() >= 20) {
				if (a == null) {
					a = r;
				} else if (b == null && r.identity().female() != a.identity().female()
						&& Math.abs(r.identity().age() - a.identity().age()) < 15) {
					b = r;
				}
			}
		}
		List<java.util.UUID> parentIds = new ArrayList<>();
		if (a != null) {
			parentIds.add(a.id());
		}
		if (b != null) {
			parentIds.add(b.id());
		}
		List<java.util.UUID> childIds = new ArrayList<>();
		for (Resident r : members) {
			if (a != null && r != a && r != b && r.identity().age() < a.identity().age() - 16) {
				childIds.add(r.id());
			}
		}
		for (Resident r : members) {
			List<java.util.UUID> parents = childIds.contains(r.id()) ? List.copyOf(parentIds) : List.of();
			List<java.util.UUID> children = parentIds.contains(r.id()) ? List.copyOf(childIds) : List.of();
			java.util.UUID spouse = r == a && b != null ? b.id() : r == b ? a.id() : null;
			r.setFamily(new Resident.Family(parents, children, List.of(), spouse));
		}
	}

	private Resident person(boolean female, int age, String surname, Flat flat, int householdId) {
		int index = personCounter++;
		UUID id = UUID.nameUUIDFromBytes(("trapani_mafia:resident:" + mark + seed + ":" + index).getBytes(StandardCharsets.UTF_8));
		Profession job = profession(female, age, flat.life());
		Resident.Work work = workFor(job, flat);
		job = work.job();
		List<String> traits = new ArrayList<>();
		EnumSet<Trait> chosen = EnumSet.noneOf(Trait.class);
		int count = 2 + rng.nextInt(2);
		Trait[] all = Trait.values();
		for (int attempts = 0; chosen.size() < count && attempts < 20; attempts++) {
			Trait t = all[rng.nextInt(all.length)];
			boolean ok = true;
			for (Trait c : chosen) {
				if (c.conflictsWith(t)) {
					ok = false;
					break;
				}
			}
			if (ok && chosen.add(t)) {
				traits.add(t.name());
			}
		}
		int appearance = Appearance.pick(job, female, age, rng);
		float scale = age < 12 ? 0.6f + age * 0.025f : age < 16 ? 0.9f : (female ? 0.93f : 0.98f) + rng.nextInt(7) * 0.01f
				- (age > 75 ? 0.03f : 0f);
		String first = NameBank.firstName(female, age, rng);
		String nick = NameBank.nickname(job, female, age, rng);
		long money = job.monthlyIncomeCents() * (1 + rng.nextInt(8)) + rng.nextInt(50_000);
		Place bar = PlaceBook.nearAmong(places.bars, flat.doorX(), flat.doorZ(), 3, rng.nextInt(3));
		Place stroll = PlaceBook.nearAmong(places.strollSpots, flat.doorX(), flat.doorZ(), 12, rng.nextInt(12));
		int[] heart = where.heart(flat.doorX(), flat.doorZ());
		if (heart != null && Math.hypot(heart[0] - flat.doorX(), heart[1] - flat.doorZ()) < 1_600 && rng.nextInt(100) < 64) {
			// a town has one corso, and one goes there also from the other end
			stroll = PlaceBook.nearAmong(places.strollSpots, heart[0], heart[1], 26, rng.nextInt(26));
		}
		Place church = PlaceBook.nearest(places.churches, flat.doorX(), flat.doorZ());
		Resident.Habits habits = new Resident.Habits(
				bar == null ? flat.doorX() : bar.x(), bar == null ? flat.doorZ() : bar.z(),
				stroll == null ? flat.doorX() : stroll.x(), stroll == null ? flat.doorZ() : stroll.z(),
				church == null ? flat.doorX() : church.x(), church == null ? flat.doorZ() : church.z(),
				rng.nextInt(81) - 40);
		Resident.Identity identity = new Resident.Identity(id, index, first, surname, nick, female, age, appearance, scale, traits);
		Resident.Home home = new Resident.Home(flat.doorX(), flat.doorZ(), flat.floor(), flat.buildingRef(), flat.street(), flat.number(), householdId);
		return new Resident(identity, home, work, habits, new Resident.Family(List.of(), List.of(), List.of(), null), money, "", 0,
				Map.of(), true);
	}

	private int personCounter;

	private Profession profession(boolean female, int age, Luogo.Vita life) {
		if (age < 6) {
			return Profession.BAMBINO;
		}
		if (age < 19) {
			return Profession.STUDENTE;
		}
		if (age >= 67) {
			return Profession.PENSIONATO;
		}
		if (rng.nextInt(100) < Quartiere.employed(female, age) * life.work()) {
			return Profession.IMPIEGATO; // placeholder: replaced by a real workplace in workFor()
		}
		// who has none: the young study or look for it, the others look for it, keep house, have stopped early
		int roll = rng.nextInt(100);
		if (age < 26) {
			return roll < 62 ? Profession.STUDENTE : Profession.DISOCCUPATO;
		}
		if (age >= 60 && roll < 60) {
			return Profession.PENSIONATO;
		}
		return roll < (female ? age < 35 ? 38 : 66 : 8) ? Profession.CASALINGO : Profession.DISOCCUPATO;
	}

	private Resident.Work workFor(Profession wanted, Flat flat) {
		if (!wanted.works()) {
			return new Resident.Work(wanted.name(), Resident.Work.NONE, Resident.Work.NONE, 0, "");
		}
		// most workers fill the jobs of the real businesses mapped in OSM; about one in seven does a job without a
		// mapped workplace (fishermen, builders, office clerks, journalists, lawyers, salt workers, drivers...)
		// in the towns of the province nearly half: the fields, the boats, the building sites
		if (nextSlot < slots.size() && rng.nextInt(100) >= (where == Luogo.TRAPANI ? 15 : 46)) {
			if (where != Luogo.TRAPANI) {
				// a square has more than one town in it: the job nearest to home among the next ones, and none at all beyond an hour's walk
				int best = -1;
				double least = 2_600.0 * 2_600;
				for (int k = nextSlot; k < Math.min(slots.size(), nextSlot + 240); k++) {
					double dx = slots.get(k).poi().blockX() - flat.doorX(), dz = slots.get(k).poi().blockZ() - flat.doorZ(), d = dx * dx + dz * dz;
					if (d < least) {
						least = d;
						best = k;
					}
				}
				if (best < 0) {
					return trade(flat);
				}
				java.util.Collections.swap(slots, nextSlot, best);
			}
			WorkSlot slot = slots.get(nextSlot++);
			Poi poi = slot.poi();
			String name = data.string(poi.name());
			return new Resident.Work(slot.job().name(), poi.blockX(), poi.blockZ(), poi.osmRef(), name == null ? "" : name);
		}
		return trade(flat);
	}

	/** A job without a shop or an office of the map: by what is done in the quarter, or in the town. */
	private Resident.Work trade(Flat flat) {
		Profession job = Profession.OPERAIO;
		int left = rng.nextInt(flat.life().trades().values().stream().mapToInt(Integer::intValue).sum());
		for (Map.Entry<Profession, Integer> t : flat.life().trades().entrySet()) {
			if (left < t.getValue()) {
				job = t.getKey();
				break;
			}
			left -= t.getValue();
		}
		if (job == Profession.CONTADINO) {
			// three in four work with others, on a farm that already has hands and is not too far; the rest on their own land, a field one can walk to from home
			Place field = null;
			if (rng.nextInt(100) < 76) {
				double least = 2_200.0 * 2_200;
				for (Map.Entry<Place, Integer> farm : farms.entrySet()) {
					double d = farm.getKey().distanceSq(flat.doorX(), flat.doorZ());
					if (farm.getValue() < 9 && d < least) {
						least = d;
						field = farm.getKey();
					}
				}
			}
			for (int k = 0; k < 40 && field == null && !places.fields.isEmpty(); k++) {
				Place f = places.fields.get(rng.nextInt(places.fields.size()));
				field = f.distanceSq(flat.doorX(), flat.doorZ()) < 1500.0 * 1500 ? f : null;
			}
			field = field == null ? PlaceBook.nearest(places.fields, flat.doorX(), flat.doorZ()) : field;
			if (field != null) {
				farms.merge(field, 1, Integer::sum);
			}
			return field == null ? new Resident.Work(job.name(), Resident.Work.NONE, Resident.Work.NONE, 0, "") : new Resident.Work(job.name(), field.x(), field.z(), field.ref(), "");
		}
		List<Place> pool = switch (job) {
			case PESCATORE, PORTUALE -> places.harbour;
			case SALINARO -> places.saltPans;
			case OPERAIO, MURATORE -> places.industry;
			default -> places.offices;
		};
		Place p = pool.isEmpty() ? null : where == Luogo.TRAPANI ? pool.get(rng.nextInt(pool.size())) : PlaceBook.nearAmong(pool, flat.doorX(), flat.doorZ(), 6, rng.nextInt(6));
		if (p != null && where != Luogo.TRAPANI && p.distanceSq(flat.doorX(), flat.doorZ()) > 4_000.0 * 4_000) {
			p = null; // the harbour of another town
		}
		if (p == null) {
			return new Resident.Work(job.name(), Resident.Work.NONE, Resident.Work.NONE, 0, "");
		}
		return new Resident.Work(job.name(), p.x(), p.z(), p.ref(), p.name() == null ? "" : p.name());
	}

	/** Two or three friends of similar age living nearby (grid of 128 m cells). */
	private void friends() {
		Map<Long, List<Resident>> grid = new HashMap<>();
		for (Resident r : residents) {
			grid.computeIfAbsent(cell(r.home().doorX(), r.home().doorZ()), k -> new ArrayList<>()).add(r);
		}
		for (Resident r : residents) {
			if (r.identity().age() < 12) {
				continue;
			}
			List<UUID> friends = new ArrayList<>();
			int cx = Math.floorDiv(r.home().doorX(), 128), cz = Math.floorDiv(r.home().doorZ(), 128);
			List<Resident> candidates = new ArrayList<>();
			for (int dz = -2; dz <= 2; dz++) {
				for (int dx = -2; dx <= 2; dx++) {
					List<Resident> list = grid.get(key(cx + dx, cz + dz));
					if (list != null) {
						for (Resident o : list) {
							if (o != r && Math.abs(o.identity().age() - r.identity().age()) <= 8 && o.home().household() != r.home().household()) {
								candidates.add(o);
							}
						}
					}
				}
			}
			int wanted = 2 + rng.nextInt(2);
			for (int i = 0; i < wanted && !candidates.isEmpty(); i++) {
				friends.add(candidates.remove(rng.nextInt(candidates.size())).id());
			}
			Resident.Family f = r.family();
			r.setFamily(new Resident.Family(f.parents(), f.children(), List.copyOf(friends), f.spouse()));
		}
	}

	private static long cell(int x, int z) {
		return key(Math.floorDiv(x, 128), Math.floorDiv(z, 128));
	}

	private static long key(int cx, int cz) {
		return ((long) cx << 32) ^ (cz & 0xFFFFFFFFL);
	}
}
