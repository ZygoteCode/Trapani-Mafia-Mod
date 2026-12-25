package it.trapanimafia.residents.sim;

import it.trapanimafia.TrapaniMafiaMod;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.gen.CensusGenerator;
import it.trapanimafia.residents.gen.Luogo;
import it.trapanimafia.residents.model.Census;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.city.CityEnums;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Util;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The people of the towns of the province (phase 20 [PV-2, PV-43]). Trapani has its census, saved with the world; for the rest there are the four hundred thousand of the
 * registers, as numbers ({@link Comuni}), and out of them, where somebody arrives, one in so many becomes a person: with a house among the real ones, a family, a job in a
 * shop, a school, a field of the place, their own bar and their own church. They are made aside, a square at a time, the same every time in the same world, and nobody
 * saves them; what is saved is whom each player has got to know ({@link ResidentsFeature#LEGAMI}).
 * <p>
 * Round Trapani the towns that share its dataset, Erice, Paceco, Valderice, Casa Santa, are a square of their own ({@link #HINTERLAND}).
 */
public final class Paesani {
	/** The people of a square and their places. */
	public record Gente(long key, Census census, PlaceBook places) {
	}

	/** One person for so many flats, and how many at most in a square: a town must be alive, not counted. */
	private static final int FLATS = 11, MOST = 2600;
	/** How near to a player what somebody does has to be for them to be planned, in blocks; how near the side of a square for the next one to be made ready. */
	private static final double ROUND = 460, SIDE = 380;
	/** How many squares keep their people. */
	private static final int KEPT = 9;
	static final long HINTERLAND = Long.MIN_VALUE;

	private static final Map<Long, Gente> MADE = new LinkedHashMap<>(16, 0.75f, true);
	private static final Set<Long> ASKED = ConcurrentHashMap.newKeySet();
	private static final java.util.concurrent.ConcurrentLinkedQueue<Gente> READY = new java.util.concurrent.ConcurrentLinkedQueue<>();
	private static final Map<UUID, Gente> WHERE = new HashMap<>();
	private static final Map<UUID, String> TOWNS = new ConcurrentHashMap<>();
	private static List<Resident> close = List.of();
	private static long looked = Long.MIN_VALUE;
	private static MinecraftServer server;

	private Paesani() {
	}

	public static void register() {
		FrescoPaesi.register();
		ServerLifecycleEvents.SERVER_STARTED.register(s -> server = s);
		ServerLifecycleEvents.SERVER_STOPPING.register(s -> save());
		ServerLifecycleEvents.SERVER_STOPPED.register(s -> {
			server = null;
			MADE.clear();
			WHERE.clear();
			TOWNS.clear();
			ASKED.clear();
			READY.clear();
			close = List.of();
			looked = Long.MIN_VALUE;
			Villeggianti.clear();
			Ambulanti.clear();
		});
	}

	// ------------------------------------------------------------------ who they are

	/** Of what is done where: a town of the wine has its vintners, one of the sea its fishermen. By the trades of its profile. */
	static Luogo.Vita life(Comuni.Profilo town) {
		Map<Profession, Integer> trades = new EnumMap<>(Profession.class);
		trades.put(Profession.OPERAIO, 14);
		trades.put(Profession.MURATORE, 14);
		trades.put(Profession.AUTISTA, 8);
		trades.put(Profession.IMPIEGATO, 14);
		trades.put(Profession.COMMERCIANTE, 8);
		for (String trade : town.filiere()) {
			switch (trade) {
				case "vino", "olio", "grano", "melone", "ortaggi", "agrumi", "aglio", "capperi", "formaggio" -> trades.merge(Profession.CONTADINO, 11, Integer::sum);
				case "pesce" -> trades.merge(Profession.PESCATORE, town.id().equals("mazara_del_vallo") ? 34 : 16, Integer::sum);
				case "marmo", "ceramica" -> trades.merge(Profession.OPERAIO, 16, Integer::sum);
				case "sale" -> trades.merge(Profession.SALINARO, 7, Integer::sum);
				case "turismo" -> trades.merge(Profession.COMMERCIANTE, 9, Integer::sum);
				default -> {
				}
			}
		}
		// the hill towns that lose their young have more old people and more shut houses; in the seaside ones many houses open only in summer
		boolean leaving = town.problema(Comuni.Problema.SPOPOLAMENTO) >= 2, summer = town.problema(Comuni.Problema.TURISMO) >= 2;
		return new Luogo.Vita(leaving ? 66 : summer ? 58 : 84, leaving ? new int[] {28, 20, 20, 5, 9, 18} : new int[] {21, 22, 30, 6, 10, 11}, leaving ? 0.88 : 0.96, trades, leaving);
	}

	private static final Map<String, Luogo.Vita> LIVES = new ConcurrentHashMap<>();

	/** The houses of a square nobody may live in, by their numbers: asked where the people are made, aside. */
	public static volatile java.util.function.Function<CityRepository.Loaded, Set<Long>> riservate = square -> Set.of();

	/** The group somebody of the towns belongs to, or nothing: from who they are and from nothing else, never from where they live. */
	public static volatile java.util.function.Function<Resident, String> affiliato = r -> "";

	/** The part of the province a key stands for: a square without what the city's own dataset covers, or that dataset without the comune of Trapani. */
	private static Luogo place(long key, CityRepository.Loaded data) {
		CityRepository.Loaded city = CityRepository.get();
		Set<Long> kept = riservate.apply(data);
		return new Luogo() {
			@Override
			public boolean vuota(long seme) {
				return kept.contains(seme);
			}

			@Override
			public boolean here(int flags, double x, double z) {
				return key == HINTERLAND ? (flags & CityEnums.FLAG_IN_COMUNE) == 0 : city == null || !city.data().inRegion((int) x, (int) z);
			}

			@Override
			public Vita life(int x, int z) {
				Comuni.Profilo town = Comuni.at(x, z);
				Comuni.Profilo known = town == null ? Comuni.of("misiliscemi") : town;
				return LIVES.computeIfAbsent(known.id(), k -> Paesani.life(known));
			}

			@Override
			public int[] heart(int x, int z) {
				Comuni.Profilo town = Comuni.at(x, z);
				var middle = town == null ? null : it.trapanimafia.core.provincia.Mappa.get().confini(town.istat());
				return middle == null ? null : new int[] {middle.x(), middle.z()};
			}
		};
	}

	/** Makes the people of a square. Pure, but for the data it reads: any thread. */
	static Gente make(long key, long seed) {
		CityRepository.Loaded data = key == HINTERLAND ? CityRepository.get() : CityRepository.square((int) (key >> 32), (int) key);
		if (data == null) {
			return new Gente(key, new Census(Census.VERSION, seed, "", List.of()), new PlaceBook(emptyOf(), Luogo.TRAPANI));
		}
		long t0 = System.nanoTime();
		Luogo where = place(key, data);
		PlaceBook places = new PlaceBook(data.data(), where);
		Census census = CensusGenerator.generate(data.data(), places, seed, where, "paese:" + key + ":", FLATS, MOST);
		for (Resident r : census.residents()) {
			String group = affiliato.apply(r);
			if (!group.isEmpty()) {
				r.faction = group;
			}
		}
		TrapaniMafiaMod.LOGGER.info("Gente della provincia, riquadro {}: {} persone in {} ms", key == HINTERLAND ? "attorno a Trapani" : (int) (key >> 32) + " " + (int) key, census.size(), (System.nanoTime() - t0) / 1_000_000);
		return new Gente(key, census, places);
	}

	private static it.trapanimafia.world.city.CityData emptyOf() {
		return new it.trapanimafia.world.city.CityData("", "", 0, 0, 33, 0, 0, 0, 0, new String[0], null, null, List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of());
	}

	/** The people of the squares round a place, made here and now: for the previews and the tests, never for the game. */
	public static List<Gente> around(double x, double z, long seed) {
		return keys(x, z).stream().map(k -> make(k, seed)).toList();
	}

	// ------------------------------------------------------------------ who is about

	/** The keys of the squares a place is in or near the side of. */
	private static Set<Long> keys(double x, double z) {
		Set<Long> out = new LinkedHashSet<>();
		CityRepository.Loaded city = CityRepository.get();
		for (double[] o : new double[][] {{0, 0}, {-SIDE, 0}, {SIDE, 0}, {0, -SIDE}, {0, SIDE}}) {
			int px = (int) Math.floor(x + o[0]), pz = (int) Math.floor(z + o[1]);
			if (city != null && city.data().inRegion(px, pz)) {
				out.add(HINTERLAND);
			} else {
				out.add((long) Math.floorDiv(px, CityRepository.SIDE) << 32 | Math.floorDiv(pz, CityRepository.SIDE) & 0xFFFFFFFFL);
			}
		}
		return out;
	}

	/** Those who may be met by the players there are now: made the first time somebody comes near, chosen again every ten seconds. Server thread. */
	static List<Resident> near(ServerLevel level) {
		for (Gente g = READY.poll(); g != null; g = READY.poll()) {
			keep(g);
		}
		long now = level.getGameTime();
		if (now - looked < 200 && now >= looked) {
			return close;
		}
		looked = now;
		Set<Resident> out = new LinkedHashSet<>();
		long day = it.trapanimafia.core.CityCalendar.day(level.getOverworldClockTime());
		for (ServerPlayer p : level.players()) {
			for (long key : keys(p.getX(), p.getZ())) {
				Gente g = MADE.get(key);
				if (g == null) {
					if (ASKED.add(key)) {
						long seed = level.getServer().overworld().getSeed();
						Util.backgroundExecutor().execute(() -> {
							try {
								READY.add(make(key, seed));
							} catch (RuntimeException e) {
								ASKED.remove(key); // asked again the next time somebody comes near
								TrapaniMafiaMod.LOGGER.error("Gente della provincia: riquadro {}", key, e);
							}
						});
					}
					continue;
				}
				for (Resident r : g.census().residents()) {
					if (out.contains(r)) {
						continue;
					}
					if (within(r.home().doorX(), r.home().doorZ(), p) || r.work().hasPlace() && within(r.work().x(), r.work().z(), p) || within(r.habits().barX(), r.habits().barZ(), p)
							|| within(r.habits().strollX(), r.habits().strollZ(), p) || within(r.targetX, r.targetZ, p)) {
						String town = town(r.id());
						if (town == null || !lontani.via(r, town, day)) {
							out.add(r);
						}
					}
				}
			}
			out.addAll(Villeggianti.near(p.getX(), p.getZ(), day));
			out.addAll(Ambulanti.near(p.getX(), p.getZ(), day));
		}
		close = List.copyOf(out);
		return close;
	}

	/** Who of the towns is not there on a day (phase 20 [PV-16]): those who work or study elsewhere, and come back for the holidays. */
	@FunctionalInterface
	public interface Lontani {
		boolean via(Resident r, String town, long day);
	}

	public static volatile Lontani lontani = (r, town, day) -> false;

	private static boolean within(double x, double z, ServerPlayer p) {
		return Math.abs(x - p.getX()) < ROUND && Math.abs(z - p.getZ()) < ROUND;
	}

	private static void keep(Gente g) {
		ASKED.remove(g.key());
		if (server != null && g.census().seed != server.overworld().getSeed()) {
			return; // made for a world that has been closed meanwhile
		}
		MADE.put(g.key(), g);
		Map<String, Map<String, Resident.Relation>> known = server == null ? null : server.overworld().getAttached(ResidentsFeature.LEGAMI);
		for (Resident r : g.census().residents()) {
			WHERE.put(r.id(), g);
			Map<String, Resident.Relation> friends = known == null ? null : known.get(r.id().toString());
			if (friends != null) {
				friends.forEach((player, relation) -> r.know(UUID.fromString(player), relation));
			}
		}
		looked = Long.MIN_VALUE;
		if (MADE.size() > KEPT) {
			save();
			Long eldest = MADE.keySet().iterator().next();
			MADE.remove(eldest).census().residents().forEach(r -> WHERE.remove(r.id()));
		}
	}

	/** Gives back to some people what the players have been to them. */
	static void ricorda(List<Resident> who) {
		Map<String, Map<String, Resident.Relation>> known = server == null ? null : server.overworld().getAttached(ResidentsFeature.LEGAMI);
		for (Resident r : known == null ? List.<Resident>of() : who) {
			known.getOrDefault(r.id().toString(), Map.of()).forEach((player, relation) -> r.know(UUID.fromString(player), relation));
		}
	}

	/** Writes down whom the players know in the towns: at the end, when a square is let go, and with the world. */
	static void save() {
		if (server == null) {
			return;
		}
		Map<String, Map<String, Resident.Relation>> all = new HashMap<>();
		Map<String, Map<String, Resident.Relation>> before = server.overworld().getAttached(ResidentsFeature.LEGAMI);
		if (before != null) {
			all.putAll(before);
		}
		int found = 0;
		for (Gente g : MADE.values()) {
			for (Resident r : g.census().residents()) {
				if (r.relationCount() > 0) {
					all.put(r.id().toString(), r.relationsByString());
					found++;
				}
			}
		}
		for (Resident r : Ambulanti.conosciuti()) {
			all.put(r.id().toString(), r.relationsByString());
			found++;
		}
		if (found > 0) {
			server.overworld().setAttached(ResidentsFeature.LEGAMI, all);
		}
	}

	private static final List<Programme.Asking> ASKING = new java.util.concurrent.CopyOnWriteArrayList<>();

	/** A feature that gives some people of the towns something to do: asked after the feast of the patron saint. */
	public static void register(Programme.Asking feature) {
		ASKING.add(feature);
	}

	/** What the day asks of somebody of the towns. */
	static Programme.Duty duty(Resident r, long clock) {
		Programme.Duty feast = feast(r, clock);
		if (feast != null) {
			return feast;
		}
		for (Programme.Asking a : ASKING) {
			Programme.Duty asked = a.of(r, it.trapanimafia.core.CityCalendar.day(clock), it.trapanimafia.core.CityCalendar.hour(clock));
			if (asked != null) {
				return asked;
			}
		}
		Gente g = WHERE.get(r.id());
		long day = it.trapanimafia.core.CityCalendar.day(clock);
		double hour = it.trapanimafia.core.CityCalendar.hour(clock);
		Programme.Duty market = Ambulanti.compra(r, day, hour);
		if (market != null) {
			return market;
		}
		Programme.Duty sea = Bathers.paesano(g, r, day, hour);
		return sea != null ? sea : FrescoPaesi.duty(g, r, day, hour);
	}

	/** What the day asks of somebody of the towns: today the feast of the patron saint, when in the evening the whole town is in the square before the church. */
	private static Programme.Duty feast(Resident r, long clock) {
		long day = it.trapanimafia.core.CityCalendar.day(clock);
		double hour = it.trapanimafia.core.CityCalendar.hour(clock);
		if (hour < 18.5 || hour >= 23.2 || r.identity().age() < 3) {
			return null;
		}
		String town = town(r.id());
		Comuni.Profilo c = town == null ? null : Comuni.of(town);
		if (c == null || it.trapanimafia.core.CityCalendar.cycleDay(day) != c.patrono().ciclo()) {
			return null;
		}
		int h = Math.floorMod(r.id().hashCode() ^ (int) day, 100);
		return h < 36 ? new Programme.Duty(it.trapanimafia.residents.model.Activity.PASSEGGIATA, r.habits().churchX(), r.habits().churchZ()) : null;
	}

	// ------------------------------------------------------------------ questions

	/** One of those made now, or null. */
	public static Resident get(UUID id) {
		Gente g = WHERE.get(id);
		return g == null ? null : g.census().get(id);
	}

	/** The people of the square of a place, or null when they are not made yet. */
	static Gente qui(int x, int z) {
		CityRepository.Loaded city = CityRepository.get();
		return MADE.get(city != null && city.data().inRegion(x, z) ? HINTERLAND : (long) Math.floorDiv(x, CityRepository.SIDE) << 32 | Math.floorDiv(z, CityRepository.SIDE) & 0xFFFFFFFFL);
	}

	/** The people and the places somebody of the towns belongs to, or null for whoever is not one of them. */
	public static Gente of(UUID id) {
		return WHERE.get(id);
	}

	/** Who of those who are about does a job nearest to a place, not farther than so much, of those that will do; null when there is none. */
	public static Resident nearest(Profession job, double x, double z, double within, java.util.function.Predicate<Resident> fit) {
		Resident best = null;
		double least = within;
		for (Gente g : MADE.values()) {
			for (Resident r : g.census().residents()) {
				if (r.profession() != job || !r.alive) {
					continue;
				}
				double d = Math.hypot(r.home().doorX() - x, r.home().doorZ() - z);
				if (d < least && fit.test(r)) {
					least = d;
					best = r;
				}
			}
		}
		return best;
	}

	/** Those of the city and of the towns about who live nearest to a place, of those that will do, the nearest first: at most so many. */
	public static List<Resident> neighbours(double x, double z, double within, java.util.function.Predicate<Resident> fit, int most) {
		List<Resident> out = new ArrayList<>();
		java.util.function.Consumer<Census> from = c -> {
			for (Resident r : c.residents()) {
				if (r.alive && r.home() != null && Math.abs(r.home().doorX() - x) < within && Math.abs(r.home().doorZ() - z) < within && fit.test(r)) {
					out.add(r);
				}
			}
		};
		Census city = it.trapanimafia.residents.ResidentsFeature.census();
		if (city != null) {
			from.accept(city);
		}
		MADE.values().forEach(g -> from.accept(g.census()));
		out.sort(java.util.Comparator.comparingDouble(r -> Math.hypot(r.home().doorX() - x, r.home().doorZ() - z)));
		return out.size() > most ? new ArrayList<>(out.subList(0, most)) : out;
	}

	/** The comune somebody of the towns lives in, or null for whoever is not one of them. */
	public static String town(UUID id) {
		Resident r = get(id);
		return r == null ? null : TOWNS.computeIfAbsent(id, k -> {
			Comuni.Profilo c = Comuni.at(r.home().doorX(), r.home().doorZ());
			return c == null ? "" : c.id();
		}).transform(t -> t.isEmpty() ? null : t);
	}

	/** The family of a door, by its storey and its place on it, among those made now; null when there is none. */
	static List<Resident> family(int doorX, int doorZ, int storey, int nth) {
		for (Gente g : MADE.values()) {
			Map<Long, List<List<Resident>>> homes = HOMES.computeIfAbsent(g, Paesani::homes);
			List<List<Resident>> there = homes.get(door(doorX, doorZ, storey));
			if (there != null) {
				return nth < there.size() ? there.get(nth) : null;
			}
		}
		return null;
	}

	private static final Map<Gente, Map<Long, List<List<Resident>>>> HOMES = new java.util.WeakHashMap<>();

	private static long door(int x, int z, int storey) {
		return ((long) (x & 0xFFFFFFF) << 36) | ((long) (z & 0xFFFFFFF) << 8) | storey & 0xFF;
	}

	private static Map<Long, List<List<Resident>>> homes(Gente g) {
		Map<Long, Map<Integer, List<Resident>>> found = new HashMap<>();
		for (Resident r : g.census().residents()) {
			found.computeIfAbsent(door(r.home().doorX(), r.home().doorZ(), r.home().floor()), k -> new java.util.TreeMap<>()).computeIfAbsent(r.home().household(), k -> new ArrayList<>()).add(r);
		}
		Map<Long, List<List<Resident>>> out = new HashMap<>();
		found.forEach((k, v) -> out.put(k, new ArrayList<>(v.values())));
		return out;
	}
}
