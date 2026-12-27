package it.trapanimafia.arredi;

import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.provincia.Piazze;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.live.SetUps;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

/**
 * All that the parts of the mod put up in the streets, on each of the twenty-eight days and round the middle of every town, tried on the ground as the generator builds it: a lamp, a tree, a step, and in the game there would be
 * nothing. Runs in the process of {@link Avvio}, where the whole mod has started; says, kind by kind, how many find their room.
 */
final class TuttoCiSta {
	/** No more than so many of a kind are tried. */
	private static final int CAMPIONE = 120;
	private static final long[] GIORNI = {1, 5, 11, 16, 17, 19, 22, 25};

	private TuttoCiSta() {
	}

	private static List<?> registrati(String field) throws Exception {
		Field f = SetUps.class.getDeclaredField(field);
		f.setAccessible(true);
		return (List<?>) f.get(null);
	}

	/** What kind of thing it is, by its name: without the numbers and the towns. */
	static String genere(String id) {
		String s = id.replace(SetUps.FAR, "");
		for (String c : Comuni.IDS) {
			s = s.replaceAll("(?<![a-z_])" + c + "(?![a-z_])", "COMUNE");
		}
		return s.replaceAll("-?\\d+", "#");
	}

	/** Two things of the city in the same column, on the same day, at the same hour: whichever comes second finds it taken. Only for those whose names one asks for, {@code TRAPANI_SCONTRI=camper/,passo/}; with them, what stands within a few steps. */
	private static void scontri() throws Exception {
		String asked = System.getenv("TRAPANI_SCONTRI");
		if (asked == null) {
			return;
		}
		List<String> names = List.of(asked.split(","));
		Map<String, java.util.Set<Long>> found = new TreeMap<>();
		java.util.Set<Object> asleep = new java.util.HashSet<>(); // who needs a game that is going on
		for (long day = 0; day < 28; day++) {
			List<SetUps.SetUp> today = new ArrayList<>();
			for (Object o : registrati("PROVIDERS")) {
				try {
					List<SetUps.SetUp> some = ((SetUps.Provider) o).of(day);
					today.addAll(some == null ? List.of() : some);
				} catch (Throwable t) {
					// it needs a game that is going on: said below
				}
			}
			java.util.Set<Long> squares = new java.util.TreeSet<>();
			for (SetUps.SetUp s : today) {
				for (int k = 0; k < 4 && names.stream().anyMatch(s.id()::startsWith); k++) {
					squares.add((long) Math.floorDiv(s.x() + (k % 2 * 2 - 1) * 40, 128) << 32 | Math.floorDiv(s.z() + (k / 2 * 2 - 1) * 40, 128) & 0xFFFFFFFFL);
				}
			}
			for (Object o : registrati("AROUND")) { // the markets, the feasts, the works of the towns about them
				for (long square : asleep.contains(o) ? java.util.Set.<Long>of() : squares) {
					try {
						List<SetUps.SetUp> some = null;
						for (int t = 0; t < 40 && some == null; t++) {
							some = ((SetUps.Around) o).of(day, (int) (square >> 32) * 128, (int) square * 128, 128);
							if (some == null) {
								Thread.sleep(25);
							}
						}
						if (some == null) {
							asleep.add(o);
							break;
						}
						today.addAll(some);
					} catch (InterruptedException e) {
						throw e;
					} catch (Throwable t) {
						asleep.add(o);
						break;
					}
				}
			}
			for (SetUps.SetUp s : today) {
				if (names.stream().noneMatch(s.id()::startsWith)) {
					continue;
				}
				java.util.Set<Long> mine = colonne(s);
				for (SetUps.SetUp t : today) {
					if (t == s || t.id().equals(s.id()) || Math.hypot(t.x() - s.x(), t.z() - s.z()) > 40 || t.from() >= s.to() || s.from() >= t.to()) {
						continue;
					}
					java.util.Set<Long> theirs = colonne(t);
					boolean on = theirs.stream().anyMatch(mine::contains), near = !on && theirs.stream().anyMatch(c -> mine.stream().anyMatch(m -> Math.abs(BlockPos.getX(m) - BlockPos.getX(c)) <= 4 && Math.abs(BlockPos.getZ(m) - BlockPos.getZ(c)) <= 4));
					if (on || near && names.stream().noneMatch(t.id()::startsWith)) {
						found.computeIfAbsent((on ? "SCONTRO " : "accanto ") + s.id() + " ~ " + t.id(), k -> new java.util.TreeSet<>()).add(day);
					}
				}
			}
		}
		found.forEach((what, days) -> System.out.println("CISTA " + what + " nei giorni " + days));
		System.out.println("CISTA scontri: " + found.size() + ", senza partita non dicono niente " + asleep.stream().map(TuttoCiSta::nome).sorted().toList());
	}

	private static java.util.Set<Long> colonne(SetUps.SetUp s) {
		java.util.Set<Long> out = new java.util.HashSet<>();
		try {
			s.blocks().get().keySet().forEach(p -> out.add(BlockPos.asLong(p.getX(), 0, p.getZ())));
		} catch (Throwable e) {
			// it needs a game that is going on
		}
		return out;
	}

	static void prova() throws Exception {
		GameBlocks.containers();
		Map<String, SetUps.SetUp> all = new ConcurrentHashMap<>();
		List<String> stops = java.util.Collections.synchronizedList(new ArrayList<>());
		for (Object o : registrati("PROVIDERS")) {
			SetUps.Provider p = (SetUps.Provider) o;
			try {
				for (long day = 0; day < 28; day++) {
					List<SetUps.SetUp> today = p.of(day);
					for (SetUps.SetUp s : today == null ? List.<SetUps.SetUp>of() : today) {
						all.putIfAbsent(s.id() + "@" + s.x() + "," + s.z(), s);
					}
				}
			} catch (Throwable t) {
				stops.add(nome(o) + ": " + t + " " + (t.getStackTrace().length > 0 ? t.getStackTrace()[0] : ""));
			}
		}
		if (System.getenv("TRAPANI_SCONTRI") != null) { // the next three years too, for what one has asked for: some places have their turn once in a while
			List<String> names = List.of(System.getenv("TRAPANI_SCONTRI").split(","));
			for (Object o : registrati("PROVIDERS")) {
				try {
					for (long day = 28; day < 112; day++) {
						for (SetUps.SetUp s : ((SetUps.Provider) o).of(day)) {
							if (names.stream().anyMatch(s.id()::startsWith)) {
								all.putIfAbsent(s.id() + "@" + s.x() + "," + s.z(), s);
							}
						}
					}
				} catch (Throwable t) {
					// said above
				}
			}
		}
		int daily = all.size();
		System.out.println("CISTA ogni giorno: " + daily);
		scontri();
		java.util.Set<String> dormono = ConcurrentHashMap.newKeySet();
		List<?> around = registrati("AROUND");
		Comuni.all().parallelStream().forEach(c -> {
			int[] mid = Piazze.centro(c.id());
			CityRepository.at(mid[0], mid[1]);
			for (Object o : around) {
				SetUps.Around a = (SetUps.Around) o;
				try {
					boolean awake = false;
					for (int n = 0; n < GIORNI.length * 9; n++) {
						int k = n % 9, x0 = Math.floorDiv(mid[0], 128) * 128 + (k % 3 - 1) * 128, z0 = Math.floorDiv(mid[1], 128) * 128 + (k / 3 - 1) * 128;
						List<SetUps.SetUp> there = null;
						for (int t = 0; t < (awake ? 4 : 40) && there == null; t++) { // null: still looking for it aside, or it needs a game that is going on
							there = a.of(GIORNI[n / 9], x0, z0, 128);
							if (there == null) {
								Thread.sleep(25);
							}
						}
						if (there == null && !awake) {
							dormono.add(nome(o));
							break;
						}
						awake = true;
						for (SetUps.SetUp s : there == null ? List.<SetUps.SetUp>of() : there) {
							all.putIfAbsent(s.id() + "@" + s.x() + "," + s.z(), s);
						}
					}
				} catch (Throwable t) {
					stops.add(nome(o) + " " + c.id() + ": " + t + " " + (t.getStackTrace().length > 0 ? t.getStackTrace()[0] : ""));
				}
			}
		});
		System.out.println("CISTA cose " + all.size() + ", di cui " + daily + " della citta; si fermano senza partita: " + stops.size());
		stops.stream().map(s -> s.replaceAll(" [a-z_]+: ", ": ")).distinct().limit(40).forEach(s -> System.out.println("CISTA   ferma " + s));
		System.out.println("CISTA   aspettano una partita: " + new java.util.TreeSet<>(dormono));
		Map<String, List<SetUps.SetUp>> kinds = new TreeMap<>();
		all.values().forEach(s -> kinds.computeIfAbsent(genere(s.id()), k -> new ArrayList<>()).add(s));
		kinds.entrySet().parallelStream().forEach(e -> {
			List<SetUps.SetUp> some = new ArrayList<>(e.getValue());
			some.sort(Comparator.comparing((SetUps.SetUp s) -> s.id() + s.x() + s.z()).thenComparingInt(SetUps.SetUp::x));
			if (some.size() > CAMPIONE) {
				java.util.Collections.shuffle(some, new java.util.Random(7));
				some = some.subList(0, CAMPIONE);
			}
			System.out.println(dice(e.getKey(), some, e.getValue().size()));
		});
	}

	private static String nome(Object provider) {
		return provider.getClass().getName().replace("it.trapanimafia.", "").replaceAll("/0x.*", "");
	}

	private static String dice(String kind, List<SetUps.SetUp> some, int of) {
		int up = 0, empty = 0;
		Map<String, Integer> why = new TreeMap<>();
		List<String> where = new ArrayList<>();
		some.sort(Comparator.comparingInt((SetUps.SetUp s) -> s.x() >> 8).thenComparingInt(s -> s.z() >> 8));
		long cell = Long.MIN_VALUE;
		Town town = new Town(Map.of());
		for (SetUps.SetUp s : some) {
			long here = (long) (s.x() >> 8) << 32 | s.z() >> 8 & 0xFFFFFFFFL;
			if (here != cell) { // the ground behind is let go
				cell = here;
				town = new Town(Map.of());
			}
			try {
				CityRepository.Loaded city = CityRepository.at(s.x(), s.z());
				Map<BlockPos, BlockState> first = s.blocks().get();
				List<Supplier<Map<BlockPos, BlockState>>> places = new ArrayList<>(List.of(s.blocks()));
				places.addAll(s.others());
				boolean ok = false, any = false;
				for (Supplier<Map<BlockPos, BlockState>> one : places) {
					Map<BlockPos, BlockState> blocks = one.get();
					if (blocks.isEmpty()) {
						continue;
					}
					any = true;
					town.prepara(city, blocks.keySet());
					if (s.loose() ? s.fitting(town, m -> true) != null : SetUps.fits(town, blocks)) {
						ok = true;
						break;
					}
				}
				if (ok) {
					up++;
				} else if (!any) {
					empty++;
				} else {
					why.merge(PompieriInPaeseTest.ferma(town, first), 1, Integer::sum);
					where.add(s.id() + " a " + s.x() + "," + s.z());
				}
			} catch (Throwable t) {
				why.merge(t.toString(), 1, Integer::sum);
				where.add(s.id() + " a " + s.x() + "," + s.z());
			}
		}
		StringBuilder out = new StringBuilder("CISTA " + (up == 0 && empty < some.size() ? "MAI " : up + empty < some.size() * 0.8 ? "POCO " : "bene ") + kind + ": " + up + " su " + some.size() + (of > some.size() ? " (di " + of + ")" : "") + (empty > 0 ? ", vuote " + empty : ""));
		if (up + empty < some.size() * 0.97) {
			why.entrySet().stream().sorted(Map.Entry.<String, Integer>comparingByValue().reversed()).limit(3).forEach(w -> out.append("\nCISTA      ").append(w.getValue()).append(" x ").append(w.getKey().length() > 200 ? w.getKey().substring(0, 200) : w.getKey()));
			where.stream().limit(3).forEach(w -> out.append("\nCISTA      ").append(w));
		}
		return out.toString();
	}
}
