package it.trapanimafia.events;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.ModLang;
import it.trapanimafia.core.TrapaniConfig;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.events.traslochi.FurgoneEntity;
import it.trapanimafia.factions.FactionsFeature;
import it.trapanimafia.phone.NewsDesk;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.gen.Origini;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Appearance;
import it.trapanimafia.residents.model.Census;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.residents.model.Origine;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.Programme;
import it.trapanimafia.world.CityLocator;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.city.CityFeatures;
import it.trapanimafia.world.city.Polyline2;
import it.trapanimafia.world.gen.CityHash;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.SplittableRandom;
import java.util.UUID;

/**
 * Who comes to live in Trapani and who leaves it (phase 16 [NC-28]: «chi si trasferisce e chi arriva, e i nomi e le origini della Trapani di oggi»).
 * Twice a cycle a household arrives: from the rest of Sicily, back from years in Germany or the North, from the rest of Italy, or from abroad, as the town
 * of today is (Origine); it takes a flat in a building where others live, its grown-ups find work where others of their trade work. Twice a cycle a young
 * one of the town leaves, for a job or a university in the North or abroad, as so many do. The morning of each move the removal van parks by the front
 * door from nine to one with its doors open, the boxes wait on the pavement, who moves goes from the van to the door with a box in the arms; whoever passes
 * can give a hand, carrying three boxes; at one the van leaves along the street. Who arrived says where they come from, who leaves why; the parents of
 * those who left say how they are doing. Nobody's origin says what they do or what they believe.
 */
final class Traslochi implements DialogueOptions.Provider {
	/** The days of the cycle: who arrives, who leaves. */
	static final int[] ARRIVE = {9, 24}, LEAVE = {13, 27};
	/** The morning of the move: the census changes at seven, the van comes at nine and leaves at one. */
	static final double WRITE = 7, START = 9, END = 13;
	/** How long the van takes to go out of sight, in hours of the game, and how fast it goes, in blocks per hour. */
	static final double DRIVE = 0.2, SPEED = 220;
	/** The boxes on the pavement (tools/gen_traslochi.py), in the order they are put down. */
	static final List<String> BOXES = List.of("pila_scatoloni", "scatolone", "scatolone_aperto");
	/** The boxes one carries for whoever moves; the young who have left that their parents talk about. */
	static final int HELP = 3, KEEP_GONE = 60;
	/** Why the young leave, and where to (the reasons of {@link #REASONS}). */
	static final List<List<String>> REASONS = List.of(
			List.of("Milano", "Torino", "Bologna", "Berlino", "Dublino"),
			List.of("Bologna", "Pisa", "Padova", "Milano", "Roma", "Torino"),
			List.of("Milano", "Brescia", "Bergamo", "Varese", "Torino"),
			List.of("Milano", "Verona", "Londra", "Monaco di Baviera"),
			List.of("Stoccarda", "Londra", "Monaco di Baviera", "Bruxelles"),
			List.of("Bologna", "Barcellona", "Amsterdam", "Padova"),
			List.of("Milano", "Torino", "Parma", "Berlino"),
			List.of("Roma", "Milano", "Bologna", "Parigi"));
	/** The trades of who arrives, as common as they are among those who move for work; the uniforms only for who is transferred from Italy. */
	private static final List<Profession> TRADES = List.of(Profession.OPERAIO, Profession.MURATORE, Profession.COMMERCIANTE, Profession.BARISTA, Profession.RISTORATORE,
			Profession.IMPIEGATO, Profession.INSEGNANTE, Profession.INFERMIERE, Profession.MEDICO, Profession.PESCATORE, Profession.ARTIGIANO, Profession.MECCANICO,
			Profession.PARRUCCHIERE, Profession.PORTUALE, Profession.AUTISTA, Profession.CASALINGO, Profession.OPERAIO, Profession.IMPIEGATO, Profession.COMMERCIANTE);
	private static final List<Profession> TRANSFERRED = List.of(Profession.CARABINIERE, Profession.POLIZIOTTO, Profession.FINANZIERE, Profession.INSEGNANTE, Profession.MEDICO);
	private static final Set<Profession> STAYS = Set.of(Profession.MAGISTRATO, Profession.PRETE, Profession.POLIZIOTTO, Profession.CARABINIERE, Profession.FINANZIERE,
			Profession.VIGILE, Profession.GUARDIA_COSTIERA);

	/** One who left: who, when, where to, why. */
	record Partito(String id, long day, String city, int reason) {
		static final Codec<Partito> CODEC = RecordCodecBuilder.create(i -> i.group(
				Codec.STRING.fieldOf("id").forGetter(Partito::id),
				Codec.LONG.fieldOf("day").forGetter(Partito::day),
				Codec.STRING.fieldOf("city").forGetter(Partito::city),
				Codec.INT.fieldOf("reason").forGetter(Partito::reason)
		).apply(i, Partito::new));
	}

	/** The moves: the last arrival and its household, the one leaving today, those who left, the boxes on the pavement. */
	record Data(long arrival, List<String> arrived, long departure, String leaving, String city, int reason, List<Partito> gone, List<Long> boxes) {
		static final Data NONE = new Data(Long.MIN_VALUE, List.of(), Long.MIN_VALUE, "", "", 0, List.of(), List.of());
		static final Codec<Data> CODEC = RecordCodecBuilder.create(i -> i.group(
				Codec.LONG.optionalFieldOf("arrival", Long.MIN_VALUE).forGetter(Data::arrival),
				Codec.STRING.listOf().optionalFieldOf("arrived", List.of()).forGetter(Data::arrived),
				Codec.LONG.optionalFieldOf("departure", Long.MIN_VALUE).forGetter(Data::departure),
				Codec.STRING.optionalFieldOf("leaving", "").forGetter(Data::leaving),
				Codec.STRING.optionalFieldOf("city", "").forGetter(Data::city),
				Codec.INT.optionalFieldOf("reason", 0).forGetter(Data::reason),
				Partito.CODEC.listOf().optionalFieldOf("gone", List.of()).forGetter(Data::gone),
				Codec.LONG.listOf().optionalFieldOf("boxes", List.of()).forGetter(Data::boxes)
		).apply(i, Data::new));

		Data withArrival(long day, List<String> household) {
			return new Data(day, household, departure, leaving, city, reason, gone, boxes);
		}

		Data withDeparture(long day, String who, String to, int why) {
			return new Data(arrival, arrived, day, who, to, why, gone, boxes);
		}

		Data withBoxes(List<Long> at) {
			return new Data(arrival, arrived, departure, leaving, city, reason, gone, List.copyOf(at));
		}

		Data left(Partito p) {
			List<Partito> all = new ArrayList<>(gone);
			all.add(p);
			while (all.size() > KEEP_GONE) {
				all.removeFirst();
			}
			return new Data(arrival, arrived, departure, "", city, reason, List.copyOf(all), boxes);
		}
	}

	/** Where the van stands and which way it faces; the rear, where the boxes go in and out. */
	record Parking(double x, double z, float yaw, double hx, double hz) {
		double rearX() {
			return x - hx * 3.9;
		}

		double rearZ() {
			return z - hz * 3.9;
		}
	}

	/** The scene of today, as the duties and the dialogues see it: whose home, who carries boxes, where the van is. */
	private record Scene(long day, boolean arrival, int doorX, int doorZ, Set<UUID> movers, Set<UUID> parents, Parking van) {
	}

	private static volatile Data now = Data.NONE;
	private static volatile Scene scene;
	private static FurgoneEntity van;
	private static CityFeatures.Road road;
	private static boolean waved;
	/** Who carries a box of today's move now, and how many each one has carried. */
	private static final Set<UUID> CARRYING = new HashSet<>();
	private static final Map<UUID, Integer> CARRIED = new HashMap<>();
	private static long helpedDay = Long.MIN_VALUE;

	private Traslochi() {
	}

	static void register() {
		DialogueOptions.register(new Traslochi());
		NewsDesk.addSpecial(day -> CityCalendar.cycleDay(day) == 28 ? "trapani_mafia.news.special.citta_cambia" : null);
		Programme.register(Traslochi::duty);
		FurgoneEntity.use = Traslochi::useVan;
		ServerTickEvents.END_LEVEL_TICK.register(level -> {
			if (level.dimension() != it.trapanimafia.world.TrapaniWorld.LEVEL) {
				return;
			}
			if (level.getGameTime() % 100 == 37) {
				census(level);
			}
			if (van != null || level.getGameTime() % 20 == 9) {
				scene(level);
			}
		});
	}

	static boolean arrivalDay(long day) {
		int c = CityCalendar.cycleDay(day);
		return c == ARRIVE[0] || c == ARRIVE[1];
	}

	static boolean departureDay(long day) {
		int c = CityCalendar.cycleDay(day);
		return c == LEAVE[0] || c == LEAVE[1];
	}

	// ------------------------------------------------------------------ who arrives

	/** The household that arrives on a day: new citizens with their names, their origin, a flat, work. Pure but for the census, which it only reads. */
	static List<Resident> arrivals(Census census, long day) {
		SplittableRandom rng = new SplittableRandom(CityHash.mix(day * 0xA77E5L + 0x7A5L));
		Origine o = Origini.ofArrival(CityHash.mix(day ^ 0xA21L));
		Resident neighbour = neighbour(census, rng);
		if (neighbour == null) {
			return List.of();
		}
		int household = 0;
		for (Resident r : census.residents()) {
			household = Math.max(household, r.home().household());
		}
		Resident.Home n = neighbour.home();
		Resident.Home home = new Resident.Home(n.doorX(), n.doorZ(), n.floor(), n.buildingRef(), n.street(), n.number(), household + 1);
		int kind = rng.nextInt(10);
		boolean old = (o == Origine.RIENTRO || o == Origine.EUROPA) && rng.nextInt(3) == 0;
		String family = Origini.surname(o, rng);
		List<Resident> out = new ArrayList<>();
		if (kind < 4) { // one alone: often a student, or who comes for a job
			boolean female = rng.nextBoolean();
			int age = old ? 62 + rng.nextInt(10) : (o == Origine.SICILIA || o == Origine.ITALIA) && rng.nextBoolean() ? 19 + rng.nextInt(6) : 23 + rng.nextInt(30);
			out.add(person(census, day, 0, o, female, age, family, home, neighbour, rng));
		} else { // a couple, with children one time in two
			int age = old ? 62 + rng.nextInt(10) : 27 + rng.nextInt(25);
			Resident husband = person(census, day, 0, o, false, age, family, home, neighbour, rng);
			Resident wife = person(census, day, 1, o, true, Math.max(22, age - 4 + rng.nextInt(7)), Origini.surname(o, rng), home,
					neighbour, rng);
			out.add(husband);
			out.add(wife);
			int kids = !old && kind >= 7 ? 1 + rng.nextInt(2) : 0;
			for (int k = 0; k < kids; k++) {
				out.add(person(census, day, 2 + k, o, rng.nextBoolean(), Math.max(0, age - 26 - rng.nextInt(14)), family, home, neighbour, rng));
			}
			link(out);
		}
		return out;
	}

	/** Somebody of the town whose building has room for one more flat: grown up, of no organisation, chosen by the numbers of the day. */
	private static Resident neighbour(Census census, SplittableRandom rng) {
		List<Resident> all = census.residents();
		for (int tries = 0; tries < 200 && !all.isEmpty(); tries++) {
			Resident r = all.get(rng.nextInt(all.size()));
			if (r.alive && r.faction.isEmpty() && r.home() != null && r.identity().age() >= 18 && r.home().buildingRef() != 0 && !r.home().street().isEmpty()) {
				return r;
			}
		}
		return null;
	}

	private static Resident person(Census census, long day, int k, Origine o, boolean female, int age, String surname, Resident.Home home, Resident neighbour,
								   SplittableRandom rng) {
		Profession job = age < 6 ? Profession.BAMBINO : age < 19 ? Profession.STUDENTE : age >= 62 ? Profession.PENSIONATO : age <= 24 && rng.nextBoolean() ? Profession.STUDENTE
				: o == Origine.ITALIA && rng.nextInt(4) == 0 ? TRANSFERRED.get(rng.nextInt(TRANSFERRED.size())) : TRADES.get(rng.nextInt(TRADES.size()));
		Resident.Work work = workLike(census, job, age, rng);
		String first = Origini.firstName(o, female, age, rng);
		// born here to parents from abroad: often a name of the town as well
		if (o.foreign() && age < 12 && rng.nextInt(3) == 0) {
			first = it.trapanimafia.residents.gen.NameBank.firstName(female, age, rng);
		}
		UUID id = new UUID(CityHash.mix(day * 0xA1L + k * 0x51ED27L) ^ 0x7A5L << 48, CityHash.mix(day ^ (k + 1) * 0x9E3779B97F4A7C15L));
		float scale = age < 12 ? 0.6f + age * 0.025f : age < 16 ? 0.9f : (female ? 0.93f : 0.98f) + rng.nextInt(7) * 0.01f;
		Resident.Identity identity = new Resident.Identity(id, census.size() + k, first, surname, "", female, age, Appearance.pick(job, female, age, rng), scale,
				o == Origine.TRAPANI ? List.of() : List.of(o.trait()));
		return new Resident(identity, home, work, neighbour.habits(), new Resident.Family(List.of(), List.of(), List.of(), null), job.monthlyIncomeCents() * 2L + 30_000L,
				"", 0, Map.of(), true);
	}

	/** Work where others of the same trade work (a pupil at the school of the pupils of that age); none when nobody of the town does it. */
	private static Resident.Work workLike(Census census, Profession job, int age, SplittableRandom rng) {
		List<Resident> same = new ArrayList<>();
		for (Resident r : census.residents()) {
			if (r.alive && r.profession() == job && r.work().hasPlace() && (job != Profession.STUDENTE || Math.abs(r.identity().age() - age) <= 2)) {
				same.add(r);
			}
		}
		if (same.isEmpty()) {
			return new Resident.Work(job.name(), Resident.Work.NONE, Resident.Work.NONE, 0, "");
		}
		Resident.Work w = same.get(rng.nextInt(same.size())).work();
		return new Resident.Work(job.name(), w.x(), w.z(), w.poiRef(), w.placeName());
	}

	/** Husband and wife, and their children, as the census generator links them. */
	private static void link(List<Resident> household) {
		Resident husband = household.get(0), wife = household.get(1);
		List<UUID> kids = household.stream().skip(2).map(Resident::id).toList();
		husband.setFamily(new Resident.Family(List.of(), kids, List.of(), wife.id()));
		wife.setFamily(new Resident.Family(List.of(), kids, List.of(), husband.id()));
		for (Resident child : household.subList(2, household.size())) {
			child.setFamily(new Resident.Family(List.of(wife.id(), husband.id()), List.of(), List.of(), null));
		}
	}

	// ------------------------------------------------------------------ who leaves

	/**
	 * The young one who leaves on a day: between 19 and 34, without husband or wife or children, of no organisation, with no part of their own in the
	 * town (the roles of the census, the uniforms, the families of the players). Pure.
	 */
	static Resident leaver(Census census, long day, Set<UUID> kept) {
		Set<UUID> roles = new HashSet<>(census.roles().values());
		Resident best = null;
		long bestHash = Long.MAX_VALUE;
		for (Resident r : census.residents()) {
			int age = r.identity().age();
			if (!r.alive || age < 19 || age > 34 || !r.faction.isEmpty() || r.family().spouse() != null || !r.family().children().isEmpty() || r.home() == null
					|| roles.contains(r.id()) || kept.contains(r.id()) || STAYS.contains(r.profession())) {
				continue;
			}
			long h = CityHash.mix(r.id().getLeastSignificantBits() ^ day * 0x1EA7EL);
			if (h < bestHash) {
				bestHash = h;
				best = r;
			}
		}
		return best;
	}

	/** Why one leaves, and where to: always the same for a day. Pure. */
	static int reason(long day) {
		return (int) Math.floorMod(CityHash.mix(day * 0xE1L + 3), (long) REASONS.size());
	}

	static String city(long day, int reason) {
		List<String> cities = REASONS.get(reason);
		return cities.get((int) Math.floorMod(CityHash.mix(day * 0xC17L + 11), (long) cities.size()));
	}

	// ------------------------------------------------------------------ the census, once in a while

	private static Data data(ServerLevel city) {
		return city.getServer().overworld().getAttachedOrElse(EventsFeature.TRASLOCHI, Data.NONE);
	}

	private static void save(ServerLevel city, Data d) {
		city.getServer().overworld().setAttached(EventsFeature.TRASLOCHI, d);
		now = d;
	}

	private static void census(ServerLevel city) {
		long clock = city.getOverworldClockTime(), day = CityCalendar.day(clock);
		double hour = CityCalendar.hour(clock);
		Data d = data(city);
		now = d;
		Census census = ResidentsFeature.census();
		if (census == null || census.size() < 400) {
			return;
		}
		if (arrivalDay(day) && hour >= WRITE && d.arrival() != day) {
			List<Resident> household = arrivals(census, day);
			for (Resident r : household) {
				census.add(r);
			}
			ResidentsFeature.markDirty();
			save(city, d = d.withArrival(day, household.stream().map(r -> r.id().toString()).toList()));
			if (!household.isEmpty()) {
				tellMothers(city, household.getFirst());
			}
		}
		if (departureDay(day) && hour >= WRITE && d.departure() != day) {
			Set<UUID> kept = new HashSet<>();
			for (ServerPlayer p : city.getServer().getPlayerList().getPlayers()) {
				kept.addAll(FactionsFeature.profile(p).family());
			}
			Resident r = leaver(census, day, kept);
			int why = reason(day);
			save(city, d = d.withDeparture(day, r == null ? "" : r.id().toString(), city(day, why), why));
		}
		// at one the van leaves, and who was moving away goes with it
		if (d.departure() == day && hour >= END && !d.leaving().isEmpty()) {
			Resident r = ResidentsFeature.resident(UUID.fromString(d.leaving()));
			if (r != null) {
				r.alive = false;
				ResidentsFeature.markDirty();
			}
			save(city, d.left(new Partito(d.leaving(), day, d.city(), d.reason())));
		}
	}

	/** The mothers of the players who live near a household that has just arrived tell them, as mothers do. */
	private static void tellMothers(ServerLevel city, Resident first) {
		for (ServerPlayer p : city.getServer().getPlayerList().getPlayers()) {
			Resident mother = Mamma.mother(p);
			if (mother == null || mother.home() == null || Math.hypot(mother.home().doorX() - first.home().doorX(), mother.home().doorZ() - first.home().doorZ()) > 90) {
				continue;
			}
			String from = Origine.of(first.identity()).place(first.id().getLeastSignificantBits()), where = first.home().street() + " " + first.home().number();
			PhoneService.message(p, PhoneService.inLanguageOf(p, Component.translatable("trapani_mafia.family.mother", mother.identity().firstName())), "famiglia",
					String.format("Arrivaru vicini novi, %s, vennu di %s. Passa a salutalli, ca su' suli.", where, from),
					String.format("Sono arrivati vicini nuovi, %s, vengono da %s. Passa a salutarli, che sono soli.", where, from));
		}
	}

	// ------------------------------------------------------------------ the morning of the move

	/** Whose move is this morning: the household that arrived, or the young one who leaves. */
	private static Scene today(long day, Data d) {
		if (d.arrival() == day && !d.arrived().isEmpty()) {
			Set<UUID> movers = new HashSet<>();
			Resident first = null;
			for (String s : d.arrived()) {
				Resident r = ResidentsFeature.resident(UUID.fromString(s));
				if (r != null && r.alive) {
					first = first == null ? r : first;
					if (r.identity().age() >= 16) {
						movers.add(r.id());
					}
				}
			}
			return first == null ? null : new Scene(day, true, first.home().doorX(), first.home().doorZ(), movers, Set.of(), null);
		}
		if (d.departure() == day && !d.leaving().isEmpty()) {
			Resident r = ResidentsFeature.resident(UUID.fromString(d.leaving()));
			if (r == null || !r.alive) {
				return null;
			}
			Set<UUID> parents = new HashSet<>(r.family().parents());
			return new Scene(day, false, r.home().doorX(), r.home().doorZ(), Set.of(r.id()), parents, null);
		}
		return null;
	}

	/** Where the van parks for a door: on the right side of the nearest street, facing along it. Null when there is no street near. */
	static Parking park(CityFeatures.Road road, int doorX, int doorZ) {
		Polyline2 l = road.line();
		double px = doorX * 10.0 + 5, pz = doorZ * 10.0 + 5;
		double best = Double.MAX_VALUE, qx = 0, qz = 0, dx = 0, dz = 1;
		for (int s = 1; s < l.size(); s++) {
			double ax = l.x(s - 1), az = l.z(s - 1), bx = l.x(s), bz = l.z(s);
			double sx = bx - ax, sz = bz - az, len2 = sx * sx + sz * sz;
			if (len2 == 0) {
				continue;
			}
			double t = Math.max(0, Math.min(1, ((px - ax) * sx + (pz - az) * sz) / len2));
			double cx = ax + t * sx, cz = az + t * sz, dist = Math.hypot(px - cx, pz - cz);
			if (dist < best) {
				best = dist;
				qx = cx;
				qz = cz;
				double len = Math.sqrt(len2);
				dx = sx / len;
				dz = sz / len;
			}
		}
		if (best == Double.MAX_VALUE) {
			return null;
		}
		// the side of the door, and the heading that has it on the right (in Minecraft the right of who faces +z is -x)
		double nx = px - qx, nz = pz - qz, n = Math.hypot(nx, nz);
		nx = n == 0 ? -dz : nx / n;
		nz = n == 0 ? dx : nz / n;
		if (-dz * nx + dx * nz < 0) {
			dx = -dx;
			dz = -dz;
		}
		double half = Math.max(2.2, road.widthDm() / 20.0);
		double off = Math.max(0, half - 1.4);
		double x = qx / 10.0 + nx * off, z = qz / 10.0 + nz * off;
		float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
		return new Parking(x, z, yaw, dx, dz);
	}

	private static void scene(ServerLevel city) {
		long clock = city.getOverworldClockTime(), day = CityCalendar.day(clock);
		double hour = CityCalendar.hour(clock);
		Data d = now;
		Scene s = scene;
		if (s == null || s.day() != day) {
			s = today(day, d);
			if (s != null) {
				CityLocator.StreetHit hit = CityLocator.nearestStreet(CityRepository.get(), s.doorX(), s.doorZ(), 30);
				road = hit == null ? null : hit.road();
				s = new Scene(s.day(), s.arrival(), s.doorX(), s.doorZ(), s.movers(), s.parents(), road == null ? null : park(road, s.doorX(), s.doorZ()));
				waved = false;
			}
			scene = s;
		}
		boolean on = s != null && hour >= START - 0.05 && hour < END + DRIVE;
		if (!on) {
			if (van != null) {
				van.discard();
				van = null;
			}
			clearBoxes(city, d);
			return;
		}
		boxes(city, s, hour);
		Parking p = s.van();
		if (p == null) {
			return;
		}
		double x = p.x(), z = p.z();
		float yaw = p.yaw();
		if (hour >= END) {
			// off along the street, as far as it goes
			double[] at = along(road, x, z, p.hx(), p.hz(), (hour - END) * SPEED);
			x = at[0];
			z = at[1];
			yaw = (float) at[2];
		}
		if (van == null || van.isRemoved()) {
			if (city.getChunkSource().getChunkNow((int) Math.floor(x) >> 4, (int) Math.floor(z) >> 4) == null || city.getNearestPlayer(x, 64, z, 128, false) == null) {
				return;
			}
			van = EventsFeature.FURGONE.create(city, EntitySpawnReason.EVENT);
			if (van == null) {
				return;
			}
			van.keep(x, CityTerrain.standY(x, z), z, yaw);
			city.addFreshEntity(van);
		}
		van.keep(x, CityTerrain.standY(x, z), z, yaw);
		van.open(hour >= START + 0.08 && hour < END - 0.06);
		// the parents say goodbye at the door, once
		if (!s.arrival() && !waved && hour >= END - 0.1) {
			waved = true;
			for (UUID parent : s.parents()) {
				CittadinoEntity e = ResidentsFeature.director() == null ? null : ResidentsFeature.director().entityOf(parent);
				if (e != null) {
					e.gesture(Gesto.SALUTA);
				}
			}
		}
	}

	/**
	 * A point further along the road from the van, the way it faces, and the yaw there: from the van's place on the middle line of the street the walk
	 * follows the line, bend after bend, and the van keeps to its side, as far from the middle as it was parked. Where the street ends it goes straight on.
	 */
	static double[] along(CityFeatures.Road road, double x, double z, double hx, double hz, double distance) {
		if (road == null) {
			return new double[] {x + hx * distance, z + hz * distance, Math.toDegrees(Math.atan2(-hx, hz))};
		}
		Polyline2 l = road.line();
		int seg = -1;
		double best = Double.MAX_VALUE, qx = x, qz = z;
		for (int s = 1; s < l.size(); s++) {
			double ax = l.x(s - 1) / 10.0, az = l.z(s - 1) / 10.0, bx = l.x(s) / 10.0, bz = l.z(s) / 10.0;
			double sx = bx - ax, sz = bz - az, len2 = sx * sx + sz * sz;
			if (len2 == 0) {
				continue;
			}
			double t = Math.max(0, Math.min(1, ((x - ax) * sx + (z - az) * sz) / len2));
			double cx = ax + t * sx, cz = az + t * sz, d = Math.hypot(x - cx, z - cz);
			if (d < best) {
				best = d;
				seg = s;
				qx = cx;
				qz = cz;
			}
		}
		if (seg < 0) {
			return new double[] {x + hx * distance, z + hz * distance, Math.toDegrees(Math.atan2(-hx, hz))};
		}
		double sx = l.x(seg) / 10.0 - l.x(seg - 1) / 10.0, sz = l.z(seg) / 10.0 - l.z(seg - 1) / 10.0, sl = Math.hypot(sx, sz);
		boolean forward = sx * hx + sz * hz >= 0;
		double ox = forward ? sx / sl : -sx / sl, oz = forward ? sz / sl : -sz / sl;
		// how far from the middle, and on which hand of the way it faces
		double side = Math.signum(-oz * (x - qx) + ox * (z - qz)), off = best;
		double cx = qx, cz = qz, left = distance;
		int k = forward ? seg : seg - 1, step = forward ? 1 : -1;
		while (left > 0 && k >= 0 && k < l.size()) {
			double tx = l.x(k) / 10.0, tz = l.z(k) / 10.0, dx = tx - cx, dz = tz - cz, d = Math.hypot(dx, dz);
			if (d < 1e-6) {
				k += step;
				continue;
			}
			ox = dx / d;
			oz = dz / d;
			if (d >= left) {
				cx += ox * left;
				cz += oz * left;
				left = 0;
				break;
			}
			cx = tx;
			cz = tz;
			left -= d;
			k += step;
		}
		if (left > 0) {
			cx += ox * left;
			cz += oz * left;
		}
		return new double[] {cx - oz * off * side, cz + ox * off * side, Math.toDegrees(Math.atan2(-ox, oz))};
	}

	/** The boxes on the pavement by the door, from nine until the van has gone. */
	private static void boxes(ServerLevel city, Scene s, double hour) {
		Data d = now;
		if (!d.boxes().isEmpty() || hour >= END || city.getChunkSource().getChunkNow(s.doorX() >> 4, s.doorZ() >> 4) == null) {
			return;
		}
		String[] kinds = BOXES.toArray(String[]::new);
		List<Long> placed = new ArrayList<>();
		int y = CityTerrain.standY(s.doorX(), s.doorZ()) + 1, k = 0;
		for (int r = 1; r <= 3 && k < kinds.length; r++) {
			for (int dx = -r; dx <= r && k < kinds.length; dx++) {
				for (int dz = -r; dz <= r && k < kinds.length; dz++) {
					BlockPos cell = new BlockPos(s.doorX() + dx, y, s.doorZ() + dz);
					if (Math.max(Math.abs(dx), Math.abs(dz)) != r || !city.getBlockState(cell).isAir() || !city.getBlockState(cell.above()).isAir()
							|| !city.getBlockState(cell.below()).isFaceSturdy(city, cell.below(), net.minecraft.core.Direction.UP) || Math.abs(dx) + Math.abs(dz) < 2) {
						continue;
					}
					Block box = it.trapanimafia.arredi.ArrediInterni.all().get(kinds[k]);
					if (box == null) {
						return;
					}
					city.setBlock(cell, box.defaultBlockState(), Block.UPDATE_ALL);
					placed.add(cell.asLong());
					k++;
				}
			}
		}
		if (!placed.isEmpty()) {
			save(city, d.withBoxes(placed));
		}
	}

	private static void clearBoxes(ServerLevel city, Data d) {
		if (d.boxes().isEmpty()) {
			return;
		}
		List<Long> left = new ArrayList<>();
		for (long at : d.boxes()) {
			BlockPos pos = BlockPos.of(at);
			if (city.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4) == null) {
				left.add(at);
				continue;
			}
			String path = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(city.getBlockState(pos).getBlock()).getPath();
			if (BOXES.contains(path)) {
				city.removeBlock(pos, false);
			}
		}
		save(city, d.withBoxes(left));
	}

	/** Who moves goes from the van to the door and back, a box in the arms; the parents of who leaves wait at the door at the end. */
	private static Programme.Duty duty(Resident r, long day, double hour) {
		Scene s = scene;
		if (s == null || s.day() != day || hour < START || hour >= END) {
			return null;
		}
		if (s.movers().contains(r.id()) && s.van() != null) {
			boolean toVan = (Math.floorMod((long) Math.floor(hour * 12) + r.identity().index(), 2L)) == 0;
			return toVan ? new Programme.Duty(Activity.TRASLOCO, (int) Math.floor(s.van().rearX()), (int) Math.floor(s.van().rearZ()))
					: new Programme.Duty(Activity.TRASLOCO, s.doorX(), s.doorZ());
		}
		if (s.parents().contains(r.id()) && hour >= END - 0.4) {
			return new Programme.Duty(Activity.VISIT, s.doorX(), s.doorZ());
		}
		return null;
	}

	// ------------------------------------------------------------------ a hand with the boxes

	private static Item box() {
		Block b = it.trapanimafia.arredi.ArrediInterni.all().get("scatolone");
		return b == null ? null : b.asItem();
	}

	private static ItemStack carried(ServerPlayer p) {
		Item box = box();
		for (int i = 0; box != null && i < p.getInventory().getContainerSize(); i++) {
			ItemStack s = p.getInventory().getItem(i);
			if (s.is(box)) {
				return s;
			}
		}
		return ItemStack.EMPTY;
	}

	private static void freshDay(long day) {
		if (helpedDay != day) {
			helpedDay = day;
			CARRYING.clear();
			CARRIED.clear();
		}
	}

	/** The van used by a player: on the day of an arrival one takes a box from it; on the day of a departure one puts in it the box one carries. */
	private static boolean useVan(ServerPlayer p, FurgoneEntity used) {
		Scene s = scene;
		long day = CityCalendar.day(used.level().getOverworldClockTime());
		double hour = CityCalendar.hour(used.level().getOverworldClockTime());
		if (s == null || s.day() != day || hour < START || hour >= END - 0.06) {
			return false;
		}
		freshDay(day);
		if (s.arrival()) {
			if (CARRYING.contains(p.getUUID()) || CARRIED.getOrDefault(p.getUUID(), 0) >= HELP || box() == null) {
				return false;
			}
			CARRYING.add(p.getUUID());
			p.getInventory().add(new ItemStack(box()));
			p.sendOverlayMessage(Component.translatable("trapani_mafia.trasloco.preso").withStyle(ChatFormatting.GOLD));
			return true;
		}
		ItemStack s2 = carried(p);
		if (!CARRYING.contains(p.getUUID()) || s2.isEmpty()) {
			return false;
		}
		s2.shrink(1);
		CARRYING.remove(p.getUUID());
		delivered(p, s);
		return true;
	}

	/** A box brought where it had to go: after the third, the thanks of whoever is moving. */
	private static void delivered(ServerPlayer p, Scene s) {
		int n = CARRIED.merge(p.getUUID(), 1, Integer::sum);
		for (UUID id : s.movers()) {
			Resident r = ResidentsFeature.resident(id);
			if (r != null) {
				Resident.Relation rel = r.relation(p.getUUID());
				rel.changeAffinity(n >= HELP ? 8 : 2);
				if (n >= HELP) {
					rel.changeTrust(4);
					rel.remember("aiuto_trasloco");
				}
			}
		}
		ResidentsFeature.markDirty();
		p.sendOverlayMessage(Component.translatable(n >= HELP ? "trapani_mafia.trasloco.finito" : "trapani_mafia.trasloco.portato", n, HELP).withStyle(ChatFormatting.GOLD));
	}

	// ------------------------------------------------------------------ what they say

	/** One of the children of somebody who has left town, or null. */
	static Partito goneChild(Resident r) {
		for (Partito g : now.gone()) {
			if (r.family().children().contains(UUID.fromString(g.id()))) {
				return g;
			}
		}
		return null;
	}

	private static boolean arrivedLately(Resident r, long day) {
		Data d = now;
		return d.arrived().contains(r.id().toString()) && day - d.arrival() < 8 && r.identity().age() >= 16;
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		long day = CityCalendar.day(p.level().getOverworldClockTime());
		double hour = CityCalendar.hour(p.level().getOverworldClockTime());
		Scene s = scene;
		freshDay(day);
		boolean moving = s != null && s.day() == day && hour >= START && hour < END - 0.06 && s.movers().contains(r.id());
		if (arrivedLately(r, day) && !r.relation(p.getUUID()).memories.contains("benvenuto")) {
			out.add(new DialogueOptions.Option("trasloco_benvenuto", Component.translatable(r.identity().female() ? "trapani_mafia.trasloco.benvenuta" : "trapani_mafia.trasloco.benvenuto"), 80));
		}
		if (moving) {
			if (s.arrival() && CARRYING.contains(p.getUUID()) && !carried(p).isEmpty()) {
				out.add(new DialogueOptions.Option("trasloco_consegna", Component.translatable("trapani_mafia.trasloco.ecco"), 90));
			} else if (!s.arrival() && !CARRYING.contains(p.getUUID()) && CARRIED.getOrDefault(p.getUUID(), 0) < HELP) {
				out.add(new DialogueOptions.Option("trasloco_mano", Component.translatable("trapani_mafia.trasloco.mano"), 70));
			}
			if (!s.arrival()) {
				out.add(new DialogueOptions.Option("trasloco_viaggio", Component.translatable("trapani_mafia.trasloco.buon_viaggio"), 75));
			}
		}
		Partito child = goneChild(r);
		if (child != null) {
			Resident who = ResidentsFeature.resident(UUID.fromString(child.id()));
			if (who != null) {
				out.add(new DialogueOptions.Option("trasloco_figlio", Component.translatable("trapani_mafia.trasloco.come_sta", who.identity().firstName()), 40));
			}
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		if (!id.startsWith("trasloco_")) {
			return null;
		}
		Data d = now;
		Scene s = scene;
		switch (id) {
			case "trasloco_benvenuto" -> {
				Resident.Relation rel = r.relation(p.getUUID());
				rel.changeAffinity(5);
				rel.remember("benvenuto");
				ResidentsFeature.markDirty();
				Origine o = Origine.of(r.identity());
				return say("trapani_mafia.trasloco.da." + o.code(), o.place(r.id().getLeastSignificantBits()));
			}
			case "trasloco_consegna" -> {
				ItemStack box = carried(p);
				if (s == null || box.isEmpty() || !CARRYING.remove(p.getUUID())) {
					return null;
				}
				box.shrink(1);
				delivered(p, s);
				return say(CARRIED.getOrDefault(p.getUUID(), 0) >= HELP ? "trapani_mafia.trasloco.grazie_tutto" : "trapani_mafia.trasloco.grazie");
			}
			case "trasloco_mano" -> {
				if (box() == null) {
					return null;
				}
				CARRYING.add(p.getUUID());
				p.getInventory().add(new ItemStack(box()));
				return say("trapani_mafia.trasloco.porta_al_furgone");
			}
			case "trasloco_viaggio" -> {
				Resident.Relation rel = r.relation(p.getUUID());
				rel.changeAffinity(3);
				ResidentsFeature.markDirty();
				return say("trapani_mafia.trasloco.parto." + d.reason(), d.city());
			}
			case "trasloco_figlio" -> {
				Partito child = goneChild(r);
				Resident who = child == null ? null : ResidentsFeature.resident(UUID.fromString(child.id()));
				if (who == null) {
					return null;
				}
				return say("trapani_mafia.trasloco.figlio." + Math.floorMod(child.day() + r.identity().index(), 2), who.identity().firstName(), child.city());
			}
			default -> {
				return null;
			}
		}
	}

	/** A line in the three languages, the first in the language of the dialogues. */
	private static DialogueOptions.Reply say(String key, Object... args) {
		String ital = ModLang.text("it_it", key, args), eng = ModLang.text("en_us", key, args), sic = ModLang.text("scn_it", key, args);
		String main = switch (TrapaniConfig.get().dialogue.language) {
			case "it" -> ital;
			case "en" -> eng;
			default -> sic;
		};
		return DialogueOptions.Reply.of(new Spoken(main, ital, eng, "comune"));
	}
}
