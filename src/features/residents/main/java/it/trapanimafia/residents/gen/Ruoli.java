package it.trapanimafia.residents.gen;

import it.trapanimafia.residents.model.Census;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityEnums;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import it.trapanimafia.world.city.CityFeatures.Poi;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * What a census must have before one uses it, new or read from a world saved by an older version: each police force at its own station, and the people who have a part in the
 * story, who live in the census like the others. Pure function of the census and of the map.
 */
public final class Ruoli {
	/** Maresciallo Lo Cascio, who commands the Carabinieri of the Compagnia: the one who writes to the phone of who works for the State. */
	public static final String MARESCIALLO = "maresciallo";
	/** Mimma, who has kept somebody's books for twelve years and has had enough (leftover of the fifth phase): a mother on her own, between thirty and forty-six. */
	public static final String MIMMA = "mimma";
	private static final String FIRST = "Calogero", LAST = "Lo Cascio";
	/** One officer of the Polizia Municipale for each crossing without lights, and one at the office. */
	private static final int OFFICERS = 5;

	private Ruoli() {
	}

	/** The same census when nothing is missing, else another one put right. */
	public static Census settle(Census c, CityData data) {
		return militari(ragioniera(maresciallo(c, data)));
	}

	/** Gives the town its Mimma: somebody no player knows, without a husband, with a child of school age at home. She keeps her surname, that is her child's too, and her home. */
	private static Census ragioniera(Census c) {
		if (c.role(MIMMA) != null) {
			return c;
		}
		Resident who = c.residents().stream().filter(r -> r.alive && r.identity().female() && r.identity().age() >= 28 && r.identity().age() <= 48 && r.faction.isEmpty() && r.family().spouse() == null && !c.roles().containsValue(r.id()))
				.min(Comparator.comparingInt((Resident r) -> (r.relationCount() > 0 ? 8 : 0) + (figlio(c, r) == null ? 16 : 0) + (r.identity().age() < 32 || r.identity().age() > 44 ? 2 : 0) + (r.home().doorX() > 3_000 ? 1 : 0))
						.thenComparing(Resident::id)).orElse(null);
		if (who == null || figlio(c, who) == null) {
			return c;
		}
		Resident.Identity i = who.identity();
		Resident.Work work = who.profession().works() ? who.work() : new Resident.Work(Profession.IMPIEGATO.name(), Resident.Work.NONE, Resident.Work.NONE, 0, "");
		List<Resident> all = new ArrayList<>(c.residents());
		all.set(all.indexOf(who), who.as(new Resident.Identity(i.id(), i.index(), "Mimma", i.lastName(), "", true, i.age(), i.appearance(), i.scale(), List.of("TESTARDO", "IRONICO", "RISERVATO")), work));
		Map<String, UUID> roles = new HashMap<>(c.roles());
		roles.put(MIMMA, who.id());
		return new Census(c.version(), c.seed, c.cityDataStamp, all, roles);
	}

	/** Who serves (phase 28 [FA-6]), about one grown-up in seventy: {the zone, how many, from which age, up to which}. The first of a zone commands it. */
	private static final Object[][] SERVONO = {{"giannettino", 1, 46, 57}, {"giannettino", 3, 36, 55}, {"giannettino", 6, 27, 46}, {"giannettino", 21, 19, 33}, {"birgi", 1, 42, 56}, {"birgi", 3, 29, 49}, {"birgi", 7, 20, 36}};

	/** Gives the barracks and the airport their people: neighbours without a shop or an office of their own, whom no player knows; the same ones for the same town, also in the worlds saved before. */
	private static Census militari(Census c) {
		if (c.residents().stream().anyMatch(r -> r.alive && r.profession() == Profession.MILITARE)) {
			return c;
		}
		List<Resident> free = new ArrayList<>(c.residents().stream().filter(r -> r.alive && r.faction.isEmpty() && r.relationCount() == 0 && !c.roles().containsValue(r.id())
				&& (r.profession() == Profession.OPERAIO || r.profession() == Profession.DISOCCUPATO || r.profession() == Profession.MURATORE || r.profession().works() && !r.work().hasPlace() && r.profession() != Profession.PESCATORE && r.profession() != Profession.SALINARO))
				.sorted(Comparator.comparingLong((Resident r) -> it.trapanimafia.world.gen.CityHash.mix(r.id().getLeastSignificantBits() ^ 0x28A6L))).toList());
		for (Object[] who : SERVONO) {
			it.trapanimafia.world.city.ZoneMilitari.Zona zone = it.trapanimafia.world.city.ZoneMilitari.di((String) who[0]);
			for (int k = 0; zone != null && k < (int) who[1]; k++) {
				Resident r = free.stream().filter(o -> o.identity().age() >= (int) who[2] && o.identity().age() <= (int) who[3]).findFirst().orElse(null);
				if (r == null) {
					break;
				}
				free.remove(r);
				r.setWork(new Resident.Work(Profession.MILITARE.name(), zone.x(0, 20), zone.z(0, 20), 0, zone.nome() == null ? "Aeroporto militare" : zone.nome()));
			}
		}
		return c;
	}

	/** Her child: of school age, at home with her. */
	public static Resident figlio(Census c, Resident mother) {
		for (UUID id : mother.family().children()) {
			Resident k = c.get(id);
			if (k != null && k.alive && k.identity().age() >= 5 && k.identity().age() <= 13 && k.home().household() == mother.home().household()) {
				return k;
			}
		}
		return null;
	}

	private static Census maresciallo(Census c, CityData data) {
		boolean forces = c.version() < 2;
		if (forces) {
			for (Resident r : c.residents()) {
				Resident.Work w = r.work();
				if ((r.profession() == Profession.POLIZIOTTO || r.profession() == Profession.CARABINIERE) && !w.placeName().isEmpty()) {
					r.setWork(new Resident.Work(Profession.corps(w.placeName()).name(), w.x(), w.z(), w.poiRef(), w.placeName()));
				}
			}
		}
		if (forces || c.role(MARESCIALLO) == null) {
			swap(c);
			hire(c, data);
		}
		Resident who = c.role(MARESCIALLO) == null ? choose(c) : null;
		if (who == null) {
			return forces ? new Census(Census.VERSION, c.seed, c.cityDataStamp, c.residents(), c.roles()) : c;
		}
		List<Resident> all = new ArrayList<>(c.residents());
		all.set(all.indexOf(who), promoted(who, data));
		Map<String, UUID> roles = new HashMap<>(c.roles());
		roles.put(MARESCIALLO, who.id());
		return new Census(Census.VERSION, c.seed, c.cityDataStamp, all, roles);
	}

	/** Whether a job is for somebody, by their age and by what the job asks; never by where they come from. */
	public static boolean suits(Resident r, Profession job) {
		return job.suits(r.identity().female(), r.identity().age());
	}

	/** The people of a town of the province: the jobs that are not for who has them change hands, as in the city. */
	static Census inPaese(Census c) {
		swap(c);
		return c;
	}

	/** Who has a job that is not for them (a doctor of twenty) changes it with somebody who can do it; whom a player knows keeps it. */
	private static void swap(Census c) {
		List<Resident> all = c.residents().stream().filter(r -> r.alive && r.faction.isEmpty() && r.relationCount() == 0 && r.profession().works()).sorted(Comparator.comparing(Resident::id)).toList();
		for (Resident r : all) {
			if (suits(r, r.profession())) {
				continue;
			}
			for (Resident other : all) {
				if (other != r && other.profession() != r.profession() && suits(other, r.profession()) && suits(r, other.profession()) && suits(other, other.profession())) {
					Resident.Work his = r.work();
					r.setWork(other.work());
					other.setWork(his);
					break;
				}
			}
		}
	}

	/** The Polizia Municipale is never too few for its crossings: some clerks and workmen whom no player knows join it. */
	private static void hire(Census c, CityData data) {
		Poi office = null;
		for (Poi p : data == null ? List.<Poi>of() : data.pois()) {
			if (p.kind() == PoiKind.POLICE && (p.flags() & CityEnums.FLAG_IN_COMUNE) != 0 && Profession.corps(data.string(p.name())) == Profession.VIGILE) {
				office = p;
			}
		}
		long have = c.residents().stream().filter(r -> r.alive && r.profession() == Profession.VIGILE).count();
		if (office == null || have >= OFFICERS) {
			return;
		}
		Resident.Work work = new Resident.Work(Profession.VIGILE.name(), office.blockX(), office.blockZ(), office.osmRef(), data.string(office.name()));
		c.residents().stream().filter(r -> r.alive && r.faction.isEmpty() && r.relationCount() == 0 && r.identity().age() >= 24 && r.identity().age() < 60
						&& suits(r, Profession.VIGILE) && (r.profession() == Profession.IMPIEGATO || r.profession() == Profession.OPERAIO))
				.sorted(Comparator.comparing(Resident::id)).limit(OFFICERS - have).forEach(r -> r.setWork(work));
	}

	/** A carabiniere no longer young, whom no player knows by another name, without children who would have it too. */
	private static Resident choose(Census c) {
		return c.residents().stream().filter(r -> r.alive && r.profession() == Profession.CARABINIERE && r.faction.isEmpty())
				.min(Comparator.comparingInt(Ruoli::unfit).thenComparing(Resident::id)).orElse(null);
	}

	private static int unfit(Resident r) {
		int age = r.identity().age();
		return (r.identity().female() ? 64 : 0) + (r.relationCount() > 0 ? 32 : 0) + (age < 40 || age > 62 ? 16 : 0) + (r.family().children().isEmpty() ? 0 : 8) + (r.family().parents().isEmpty() ? 0 : 4)
				+ (company(r.work().placeName()) ? 0 : 1);
	}

	private static boolean company(String place) {
		return place != null && place.toLowerCase(Locale.ROOT).contains("compagnia carabinieri");
	}

	private static Resident promoted(Resident r, CityData data) {
		Resident.Identity i = r.identity();
		Resident.Identity his = new Resident.Identity(i.id(), i.index(), FIRST, LAST, "", false, Math.clamp(i.age(), 46, 60), i.appearance(), Math.max(i.scale(), 0.99f), List.of("ONESTO", "IRONICO", "TESTARDO"));
		Resident.Work work = r.work();
		for (Poi p : data == null ? List.<Poi>of() : data.pois()) {
			if (p.kind() == PoiKind.POLICE && (p.flags() & CityEnums.FLAG_IN_COMUNE) != 0 && company(data.string(p.name()))) {
				work = new Resident.Work(Profession.CARABINIERE.name(), p.blockX(), p.blockZ(), p.osmRef(), data.string(p.name()));
			}
		}
		return r.as(his, work);
	}
}
