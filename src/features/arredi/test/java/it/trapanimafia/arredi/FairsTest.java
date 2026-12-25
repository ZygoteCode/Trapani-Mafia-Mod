package it.trapanimafia.arredi;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.CityWeather;
import it.trapanimafia.core.DailyEvents;
import it.trapanimafia.residents.gen.CensusGenerator;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Census;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.PlaceBook;
import it.trapanimafia.residents.sim.Programme;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.live.Fair;
import it.trapanimafia.world.live.Fairs;
import it.trapanimafia.world.live.Fresco;
import it.trapanimafia.world.live.Lidi;
import it.trapanimafia.world.live.Mastelli;
import it.trapanimafia.world.live.SetUps;
import it.trapanimafia.world.signals.Premises;
import net.minecraft.core.BlockPos;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** What comes and goes in the streets (NC-16, NC-17): the stalls find their room on the real ground, and people to sell and to buy. */
class FairsTest {
	private static CityRepository.Loaded city;
	private static Census census;

	@BeforeAll
	static void register() throws Exception {
		GameBlocks.containers();
		city = CityRepository.get();
		assertNotNull(city, "city data");
		census = CensusGenerator.generate(city.data(), PlaceBook.get(), 42L, 2000);
		Programme.census(() -> census);
		Fairs.register();
		Fresco.register();
		it.trapanimafia.world.live.Crates.register();
		it.trapanimafia.world.live.Mastelli.register();
		it.trapanimafia.world.live.Lidi.register();
		Programme.register();
	}

	/** Clock of a day and an hour: the day begins at six. */
	private static long clock(long day, double hour) {
		long c = Math.round((day * 24 + hour - 6) * 1000);
		assertEquals(day, CityCalendar.day(c));
		assertEquals(hour, CityCalendar.hour(c), 0.01);
		return c;
	}

	private static long first(java.util.function.LongPredicate day) {
		for (long d = 1; d < 400; d++) {
			if (day.test(d)) {
				return d;
			}
		}
		throw new AssertionError("no such day");
	}

	@Test
	void theStallsFindTheirRoom() throws Exception {
		for (Fair f : Fair.all().stream().filter(q -> q.paese == null).toList()) { // those of the towns: MercatiTest
			List<Fair.Stall> stalls = f.stalls();
			int x0 = stalls.stream().mapToInt(Fair.Stall::x).min().orElseThrow(), x1 = stalls.stream().mapToInt(Fair.Stall::x).max().orElseThrow();
			int z0 = stalls.stream().mapToInt(Fair.Stall::z).min().orElseThrow(), z1 = stalls.stream().mapToInt(Fair.Stall::z).max().orElseThrow();
			Town town = new Town(x0 - 4, z0 - 4, x1 + 4, z1 + 4);
			long day = first(f::on);
			int up = 0, asked = 0;
			Set<BlockPos> taken = new HashSet<>();
			StringBuilder refused = new StringBuilder();
			for (SetUps.SetUp s : SetUps.of(day)) {
				if (s.id().startsWith(f.id + "/")) {
					asked++;
					assertTrue(s.from() < f.opens && s.to() > f.closes - 0.01 && s.to() <= 24, s + " is there when it sells");
					for (BlockPos p : s.blocks().get().keySet()) {
						assertTrue(taken.add(p), s.id() + " stands on another one at " + p);
					}
					if (town.raise(s)) {
						up++;
					} else {
						refused.append(' ').append(s.id()).append('@').append(s.x()).append(',').append(s.z());
						s.blocks().get().keySet().stream().filter(p -> !town.getBlockState(p).canBeReplaced() || !town.getBlockState(p.below()).isFaceSturdy(town, p.below(), net.minecraft.core.Direction.UP) && !s.blocks().get().containsKey(p.below())).limit(3)
								.forEach(p -> refused.append(" [").append(p.toShortString()).append(' ').append(town.getBlockState(p)).append(" su ").append(town.getBlockState(p.below())).append(']'));
					}
				}
			}
			int free = 0;
			for (Fair.Stall s : stalls) {
				Premises.Spot seller = s.seller();
				BlockPos at = new BlockPos(seller.x(), seller.y(), seller.z());
				// a piece of the slope of a pavement is no obstacle: one stands on it
				free += s.hut() || town.getBlockState(at).getCollisionShape(town, at).isEmpty() || it.trapanimafia.world.StradaBlock.slope(town.getBlockState(at)) ? 1 : 0;
			}
			System.out.println(f.id + ": " + stalls.size() + " stalls, " + asked + " asked for, " + up + " up, " + free + " with room for who sells, lanes " + f.lanes() + "; refused" + refused);
			assertTrue(up >= asked * 0.85 && up >= 4, f.id + ": " + up + " of " + asked);
			assertTrue(free >= stalls.size() * 0.95, f.id + ": sellers without room");
		}
	}

	@Test
	void somebodySellsAndSomebodyBuys() {
		long day = first(d -> DailyEvents.market(d) && DailyEvents.of(d) == DailyEvents.Event.NONE && DailyEvents.of(d + 1) == DailyEvents.Event.NONE);
		assertEquals(3, CityCalendar.weekday(day), "the market is on Thursday");
		Map<Activity, Integer> doing = new HashMap<>();
		Set<Long> behind = new HashSet<>();
		for (Resident r : census.residents()) {
			Programme.Duty d = Programme.of(r, clock(day, 10));
			Fair.Stall s = d != null && d.activity() == Activity.WORK ? Fair.stall(d.x(), d.z()) : null;
			if (d != null && (s == null || s.fair() == Fairs.MARKET)) { // the others are on the quay, selling what the boats have brought
				doing.merge(d.activity(), 1, Integer::sum);
				if (d.activity() == Activity.WORK) {
					assertNotNull(s, "who works today is behind a stall");
					assertTrue(behind.add(s.ref()), "one person a stall");
				}
			}
			for (long later : new long[] {clock(day, 15), clock(day + 1, 10)}) {
				Programme.Duty then = Programme.of(r, later);
				Fair.Stall still = then == null ? null : Fair.stall(then.x(), then.z());
				assertTrue(then == null || then.activity() != Activity.MARKET && (still == null || still.fair() != Fairs.MARKET), "the market is over, and is not on Friday");
			}
		}
		System.out.println("Thursday at ten: " + doing + "; " + Programme.summary(day));
		int stalls = Fairs.MARKET.stalls().size();
		assertTrue(doing.get(Activity.WORK) <= stalls && doing.get(Activity.WORK) >= stalls * 0.95, "nearly every stall has somebody of its trade, the others stay at home: " + doing.get(Activity.WORK) + " of " + stalls);
		assertTrue(doing.get(Activity.MARKET) > 50, "people come to buy");
	}

	@Test
	void theCratesOfTheFish() throws Exception {
		CityWeather.force(1, CityWeather.Wind.CALMO);
		int asked = 0, up = 0;
		for (SetUps.SetUp s : SetUps.of(1)) {
			if (s.id().startsWith("cassette/")) {
				asked++;
				up += new Town(s.x() - 1, s.z() - 1, s.x() + 1, s.z() + 1).raise(s) ? 1 : 0;
			}
		}
		System.out.println("Empty crates: " + asked + " heaps, " + up + " find room");
		assertTrue(up >= 10 && up >= asked * 0.7, up + " heaps of " + asked);
	}

	/** The beaches in summer (E-59…E-63): the lidi of San Giuliano and the one under the Mura, the free sand, and who lies there. */
	@Test
	void theBeachesFillUpInSummer() throws Exception {
		List<Lidi.Stretch> all = Lidi.all();
		long lidi = all.stream().filter(s -> s.lido).count();
		int rows = all.stream().filter(s -> s.lido).mapToInt(Lidi.Stretch::umbrellas).sum(), free = all.stream().filter(s -> !s.lido).mapToInt(Lidi.Stretch::umbrellas).sum();
		assertTrue(lidi == 6 && rows > 180 && free > 50, lidi + " lidi with " + rows + " umbrellas, " + free + " on the free beach");
		assertTrue(SetUps.of(3).stream().noneMatch(s -> s.id().startsWith("spiaggia/")), "only sand in winter");
		long calm = 14, blown = 10;
		assertTrue(Lidi.bathing(calm) && !Lidi.bathing(blown) && it.trapanimafia.core.DailyEvents.bathing(blown), "day 14 is calm, on day 10 the maestrale blows");
		assertTrue(SetUps.of(blown).stream().noneMatch(s -> s.id().startsWith("spiaggia/") && s.id().contains("giorno/")), "with the maestrale the umbrellas stay shut");
		Lidi.Stretch lido = all.stream().filter(s -> s.lido && s.z < -2000).findFirst().orElseThrow();
		Town town = new Town(lido.x - 60, lido.z - 60, lido.x + 40, lido.z + 40);
		int wanted = 0, up = 0;
		StringBuilder down = new StringBuilder();
		for (SetUps.SetUp s : SetUps.of(calm)) {
			if (s.id().startsWith("spiaggia/" + lido.number + "/") && s.from() <= 12 && s.to() > 12) {
				wanted++;
				if (town.raise(s)) {
					up++;
				} else {
					down.append(s.id()).append(' ');
				}
			}
		}
		int[] people = new int[24], at = new int[2];
		for (int hour = 9; hour < 20; hour++) {
			for (var r : census.residents()) {
				var duty = Programme.of(r, clock(calm, hour + 0.5));
				if (duty != null && duty.activity() == Activity.MARE) {
					people[hour]++;
					at[all.stream().anyMatch(s -> s.lido && s.x == duty.x() && s.z == duty.z()) ? 0 : 1]++;
				}
			}
		}
		System.out.println("beaches: " + lidi + " lidi, " + rows + " umbrellas in rows, " + free + " free; " + up + " of " + wanted + " things up (" + down + "); bathers by hour " + java.util.Arrays.toString(people)
				+ ", lidi " + at[0] + ", free beach " + at[1]);
		assertTrue(up >= wanted * 0.9, up + " of " + wanted + ": " + down);
		assertTrue(people[11] > 60 && people[17] > 40 && people[14] < people[11] / 2, "morning and afternoon, not the controra: " + java.util.Arrays.toString(people));
	}

	/** The bins of the collection (E-16): in the evening the one of the next morning, nothing before a Sunday. */
	@Test
	void theBinsArePutOutInTheEvening() throws Exception {
		int wanted = 0, up = 0, seen = 0;
		Town old = new Town(-560, 120, -440, 220), low = new Town(2600, -700, 2720, -580);
		java.util.Set<String> paints = new java.util.TreeSet<>();
		for (long day = 21; day < 35; day++) {
			String tomorrow = Mastelli.collected(day + 1);
			List<SetUps.SetUp> bins = SetUps.of(day).stream().filter(s -> s.id().startsWith("mastello/")).toList();
			assertEquals(tomorrow != null, bins.stream().anyMatch(s -> s.id().endsWith("/sera")), "the evening of day " + day);
			if (tomorrow != null) {
				paints.add(tomorrow);
			}
			if (day != 21) {
				continue;
			}
			seen = bins.size();
			for (SetUps.SetUp s : bins) {
				if (s.id().endsWith("/sera") && (old.has(s.x(), s.z()) || low.has(s.x(), s.z()))) {
					wanted++;
					up += old.raise(s) || low.raise(s) ? 1 : 0;
				}
			}
		}
		System.out.println("bins: " + seen + " on a day, " + up + " of " + wanted + " find their place, paints " + paints);
		assertTrue(seen > 2000 && wanted > 10 && up >= wanted * 0.7, up + " of " + wanted);
		assertEquals(5, paints.size(), "five bins");
	}

	@Test
	void theOldPeopleSitOut() throws Exception {
		for (long d = 1; d < 60; d++) {
			CityWeather.force(d, CityWeather.Wind.CALMO);
		}
		CityWeather.force(14, CityWeather.Wind.CALMO);
		assertFalse(Fresco.evening(2), "not in winter");
		assertTrue(Fresco.evening(14), "an evening of summer");
		Map<Long, Integer> sitting = new HashMap<>();
		for (Resident r : census.residents()) {
			Programme.Duty d = Programme.of(r, clock(14, 21));
			if (d != null && d.activity() == Activity.FRESCO) {
				assertTrue(r.identity().age() >= 60);
				sitting.merge((long) d.x() << 32 | d.z() & 0xFFFFFFFFL, 1, Integer::sum);
			}
		}
		Map<String, Boolean> up = new HashMap<>();
		int chairs = 0, stand = 0;
		for (SetUps.SetUp s : SetUps.of(14)) {
			if (s.id().startsWith("fresco/")) {
				chairs++;
				stand += new Town(s.x() - 1, s.z() - 1, s.x() + 1, s.z() + 1).raise(s) ? 1 : 0;
			}
		}
		System.out.println("Summer evening: " + sitting.size() + " doors, " + sitting.values().stream().mapToInt(i -> i).sum() + " people, " + chairs + " chairs of which " + stand + " find room; " + Programme.summary(14));
		assertTrue(sitting.size() >= 8, "doors with somebody before them: " + sitting.size());
		assertTrue(stand >= chairs * 0.8, stand + " chairs of " + chairs);
	}
}
