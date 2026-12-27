package it.trapanimafia.personaggi;

import com.google.gson.GsonBuilder;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.NameDays;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Aspetto;
import it.trapanimafia.residents.model.Parte;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.model.Vestire;
import it.trapanimafia.residents.sim.Paesani;
import it.trapanimafia.residents.sim.RoutinePlanner;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Writes who is about in a place of the province at a day and an hour, for the previews without the game (tools/preview_gente.py): the people the game itself would put there,
 * with the look, the things in the hands and the gestures it would give them. {@code TRAPANI_GENTE="name:x0,z0,x1,z1@day:hour;..."}, into build/anteprime-gente.
 */
class GenteAnteprimaTest {
	private static final Path OUT = Path.of(System.getProperty("user.dir")).resolve(Path.of("build", "anteprime-gente"));

	@Test
	void writesWhoIsAbout() throws Exception {
		it.trapanimafia.provincia.Allagamenti.attesa = true;
		String asked = System.getenv("TRAPANI_GENTE");
		for (String one : (asked == null || asked.isBlank() ? "salemi:-14000,0,-13000,1000@8:19" : asked).split(";")) {
			String[] parts = one.trim().split("[:@,]");
			int x0 = Integer.parseInt(parts[1]), z0 = Integer.parseInt(parts[2]), x1 = Integer.parseInt(parts[3]), z1 = Integer.parseInt(parts[4]);
			long clock = Math.round((Integer.parseInt(parts[5]) * 24 + Double.parseDouble(parts[6]) - 6) * 1000);
			it.trapanimafia.world.Colture.day(Integer.parseInt(parts[5])); // the work of the fields in its month
			if (System.getenv("TRAPANI_PIOGGIA") != null) { // so many millimetres of rain that day
				it.trapanimafia.core.provincia.Tempo.forza(Long.parseLong(parts[5]), Integer.parseInt(System.getenv("TRAPANI_PIOGGIA")));
			}
			List<Map<String, Object>> people = people(x0, z0, x1, z1, clock);
			Files.createDirectories(OUT);
			Files.writeString(OUT.resolve(parts[0] + ".json"), new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create().toJson(people));
			System.out.println("gente a " + parts[0] + ": " + people.size());
			assertTrue(asked == null || !people.isEmpty(), "nobody at " + parts[0]);
		}
	}

	private static List<Map<String, Object>> people(int x0, int z0, int x1, int z1, long clock) {
		List<Map<String, Object>> out = new ArrayList<>();
		long day = CityCalendar.day(clock);
		char weather = Aspetto.weather(NameDays.dayOfYear(CityCalendar.cycleDay(day)));
		List<Paesani.Gente> all = new ArrayList<>(Paesani.around((x0 + x1) / 2, (z0 + z1) / 2, 42));
		var city = it.trapanimafia.world.CityRepository.get();
		if (city.data().inRegion(x0, z0) && city.data().inRegion(x1, z1)) { // the people of the city too
			var places = it.trapanimafia.residents.sim.PlaceBook.get();
			all.add(new Paesani.Gente(0L, it.trapanimafia.residents.gen.CensusGenerator.generate(city.data(), places, 42L, 2000), places));
		}
		for (Paesani.Gente g : all) {
			for (Resident r : g.census().residents()) {
				Activity doing = RoutinePlanner.activity(r, clock);
				int[] at = RoutinePlanner.target(r, doing, g.places(), g.census());
				if (at[0] < x0 || at[0] >= x1 || at[1] < z0 || at[1] >= z1 || !doing.outdoors() || (System.getenv("TRAPANI_FORZE") != null || System.getenv("TRAPANI_CERIMONIA") != null) && r.profession() == it.trapanimafia.residents.model.Profession.MILITARE) {
					continue;
				}
				Resident.Identity who = r.identity();
				Abitudini.Abitudine habit = Abitudini.of(new Abitudini.Momento(r.profession(), doing, who.female(), who.age(), who.index(), false, true, weather, CityCalendar.weekday(day) == 6,
						CityCalendar.hour(clock), clock / 600, CityCalendar.festa(day), it.trapanimafia.core.provincia.Allerte.piove(day, CityCalendar.hour(clock)) > 0));
				out.add(person(r, doing.name(), at, Aspetto.of(Vestire.look(r, Vestire.per(r.profession(), doing, who.female(), who.age(), who.index()), day)), habit.head(), habit.hand(), habit.other(),
						habit.habit() == null ? habit.act() : habit.habit()));
			}
		}
		// the volunteers by the streets under water, before the water and in it
		for (int x = Math.floorDiv(x0, 128) * 128; x < x1; x += 128) {
			for (int z = Math.floorDiv(z0, 128) * 128; z < z1; z += 128) {
				var pool = it.trapanimafia.provincia.Allagamenti.oggi(x + 64, z + 64, day);
				int[] heap = pool == null || !it.trapanimafia.provincia.Allagamenti.lavorano(day, CityCalendar.hour(clock)) ? null : it.trapanimafia.provincia.Allagamenti.mucchio(pool, day);
				if (heap == null) {
					continue;
				}
				List<Resident> near = all.stream().flatMap(g -> g.census().residents().stream()).filter(r -> r.identity().age() >= 19 && r.identity().age() <= 66)
						.sorted(java.util.Comparator.comparingDouble(r -> Math.hypot(r.home().doorX() - heap[0], r.home().doorZ() - heap[1]))).limit(3).toList();
				for (int k = 0; k < near.size(); k++) {
					Resident r = near.get(k);
					out.add(person(r, "WORK", new int[] {heap[0] + k - 1, heap[1] + (k == 1 ? 2 : -1)}, Aspetto.of(Vestire.look(r, it.trapanimafia.residents.model.Abito.PROTEZIONE_CIVILE, day)),
							k == 1 ? null : Accessorio.CAPPELLINO_BLU, k == 0 ? Accessorio.BADILE : k == 1 ? null : Accessorio.TACCUINO, null,
							k == 0 ? it.trapanimafia.residents.model.Gesto.SPALA : k == 1 ? it.trapanimafia.residents.model.Gesto.PORTA : it.trapanimafia.residents.model.Gesto.INDICA));
				}
			}
		}
		// a team of the volunteers at a fire: TRAPANI_SQUADRA="x,z,yaw;..."
		String teams = System.getenv("TRAPANI_SQUADRA");
		for (String one : teams == null || teams.isBlank() ? new String[0] : teams.split(";")) {
			String[] v = one.split(",");
			double sx = Double.parseDouble(v[0]), sz = Double.parseDouble(v[1]);
			if (sx < x0 || sx >= x1 || sz < z0 || sz >= z1) {
				continue;
			}
			List<Resident> near = all.stream().flatMap(g -> g.census().residents().stream()).filter(r -> r.identity().age() >= 19 && r.identity().age() <= 60)
					.sorted(java.util.Comparator.comparingLong(r -> Math.floorMod(r.id().getLeastSignificantBits() ^ (long) sx, 1_000_003L))).limit(3).toList();
			for (int k = 0; k < near.size(); k++) {
				Resident r = near.get(k);
				Map<String, Object> o = person(r, "WORK", new int[] {0, 0}, Aspetto.of(Vestire.look(r, it.trapanimafia.residents.model.Abito.PROTEZIONE_CIVILE, day)), Accessorio.ELMETTO_CANTIERE, k == 2 ? null : Accessorio.FLABELLO, null,
						k == 2 ? it.trapanimafia.residents.model.Gesto.INDICA : it.trapanimafia.residents.model.Gesto.SPALA);
				o.put("x", sx + k * 2.1 - 2);
				o.put("z", sz + (k == 1 ? 1.4 : 0));
				o.put("fisso", Double.parseDouble(v[2]) + k * 14 - 14);
				out.add(o);
			}
		}
		// the visitors of the summer, each on a sunbed, on a towel or in the water of the beach they have chosen: TRAPANI_ESTATE, any value
		if (System.getenv("TRAPANI_ESTATE") != null) {
			Map<Long, java.util.ArrayDeque<it.trapanimafia.world.signals.Premises.Spot>> free = new java.util.HashMap<>();
			var data = it.trapanimafia.world.CityRepository.at((x0 + x1) / 2, (z0 + z1) / 2);
			for (var s : it.trapanimafia.world.live.Lidi.all(data.data(), data.index())) {
				free.put((long) s.x << 32 | s.z & 0xFFFFFFFFL, new java.util.ArrayDeque<>(s.posti()));
			}
			for (var e : it.trapanimafia.residents.sim.Villeggianti.intorno((x0 + x1) / 2.0, (z0 + z1) / 2.0, day, CityCalendar.hour(clock)).entrySet()) {
				Resident r = e.getKey();
				Activity doing = e.getValue().activity();
				var places = doing == Activity.MARE ? free.get((long) e.getValue().x() << 32 | e.getValue().z() & 0xFFFFFFFFL) : null;
				var spot = places == null ? null : places.poll();
				int px = spot == null ? e.getValue().x() : spot.x(), pz = spot == null ? e.getValue().z() : spot.z();
				if (!doing.outdoors() || px < x0 || px >= x1 || pz < z0 || pz >= z1 || doing == Activity.MARE && spot == null) {
					continue;
				}
				Resident.Identity who = r.identity();
				Abitudini.Abitudine habit = Abitudini.of(new Abitudini.Momento(r.profession(), doing, who.female(), who.age(), who.index(), spot != null && spot.seat(), true, weather, false, CityCalendar.hour(clock), clock / 600, null, false));
				Map<String, Object> o = person(r, doing.name(), new int[] {px, pz}, Aspetto.of(Vestire.look(r, Vestire.per(r.profession(), doing, who.female(), who.age(), who.index()), day)), habit.head(), habit.hand(), habit.other(), habit.habit() == null ? habit.act() : habit.habit());
				if (spot != null) {
					o.put("x", px + 0.5);
					o.put("z", pz + 0.5);
					o.put("y", spot.y());
					o.put("fisso", (spot.way() * 90 + 180) % 360);
					o.put("siede", spot.seat());
				}
				out.add(o);
			}
		}
		// the market of a town: the traders behind their stalls, and who buys before them: TRAPANI_MERCATO, any value
		if (System.getenv("TRAPANI_MERCATO") != null) {
			it.trapanimafia.world.live.Fairs.register();
			List<Resident> buyers = new java.util.ArrayList<>(all.stream().flatMap(g -> g.census().residents().stream()).filter(r -> r.identity().age() >= 25).sorted(java.util.Comparator.comparingLong(r -> Math.floorMod(r.id().getLeastSignificantBits() * 31, 1_000_003L))).limit(80).toList());
			for (var m : it.trapanimafia.world.live.Mercati.tutti()) {
				int[] first = m.banchi().getFirst();
				if (!m.oggi(day) || first[0] < x0 || first[0] >= x1 || first[2] < z0 || first[2] >= z1) {
					continue;
				}
				Map<Resident, it.trapanimafia.world.signals.Premises.Spot> where = new java.util.LinkedHashMap<>();
				for (Resident r : it.trapanimafia.residents.sim.Ambulanti.intorno(first[0], first[2], day, clock).keySet()) {
					var duty = it.trapanimafia.residents.sim.Ambulanti.intorno(first[0], first[2], day, clock).get(r);
					m.fiera().stalls().stream().filter(s -> s.seller().x() == duty.x() && s.seller().z() == duty.z()).findFirst().ifPresent(s -> where.put(r, s.seller()));
				}
				for (var s : m.fiera().stalls()) {
					for (int k = 0; k < 2; k++) {
						if ((s.number() * 7 + k * 5) % 9 < 6 && !buyers.isEmpty()) {
							where.put(buyers.removeFirst(), s.customers().get(k));
						}
					}
				}
				for (var e : where.entrySet()) {
					Resident r = e.getKey();
					Activity doing = it.trapanimafia.residents.sim.Ambulanti.casa(r.id()) != null ? Activity.WORK : Activity.MARKET;
					Resident.Identity who = r.identity();
					Abitudini.Abitudine habit = Abitudini.of(new Abitudini.Momento(r.profession(), doing, who.female(), who.age(), who.index(), false, true, weather, false, CityCalendar.hour(clock), clock / 600, null, false));
					Map<String, Object> o = person(r, doing.name(), new int[] {0, 0}, Aspetto.of(Vestire.look(r, Vestire.per(r.profession(), doing, who.female(), who.age(), who.index()), day)), habit.head(), habit.hand(), habit.other(), habit.habit() == null ? habit.act() : habit.habit());
					o.put("x", e.getValue().x() + 0.5);
					o.put("z", e.getValue().z() + 0.5);
					o.put("y", e.getValue().y());
					o.put("fisso", (e.getValue().way() * 90 + 180) % 360);
					out.add(o);
				}
			}
		}
		// two teams on the pitch of a town, the ball at so much along and across: TRAPANI_PARTITA="marsala,6,-3"
		String match = System.getenv("TRAPANI_PARTITA");
		if (match != null && !match.isBlank()) {
			String[] v = match.split(",");
			int[] middle = it.trapanimafia.provincia.Piazze.centro(v[0]);
			var pitch = it.trapanimafia.provincia.Partita.campo(v[0], it.trapanimafia.world.CityRepository.at(middle[0], middle[1]));
			if (pitch.x() >= x0 && pitch.x() < x1 && pitch.z() >= z0 && pitch.z() < z1) {
				List<Resident> eleven = all.stream().flatMap(g -> g.census().residents().stream()).filter(r -> r.identity().age() >= 17 && r.identity().age() <= 38).sorted(java.util.Comparator.comparingLong(r -> Math.floorMod(r.id().getLeastSignificantBits() * 17, 1_000_003L))).limit(12).toList();
				double bx = Double.parseDouble(v[1]), bz = Double.parseDouble(v[2]);
				double[][] places = {{-0.95, 0}, {-0.55, -0.5}, {-0.55, 0.5}, {-0.1, -0.6}, {-0.1, 0.6}, {0.45, 0}};
				for (int k = 0; k < eleven.size(); k++) {
					Resident r = eleven.get(k);
					int way = k % 2 == 0 ? 1 : -1, n = k / 2;
					double pull = n == 0 ? 0 : n == 5 || n == 3 ? 0.65 : 0.35, along = places[n][0] * pitch.half() * way, across = places[n][1] * pitch.wide() * way;
					along += (bx - along) * pull + (n == 0 ? 0 : way * -0.8);
					across += (bz - across) * pull;
					int[] zero = pitch.at(0, 0), one = pitch.at(1, 0), side = pitch.at(0, 1);
					Map<String, Object> o = person(r, "PASSEGGIATA", new int[] {0, 0}, Aspetto.of(Vestire.look(r, k % 2 == 0 ? it.trapanimafia.residents.model.Abito.CALCIATORE_CASA : it.trapanimafia.residents.model.Abito.CALCIATORE_OSPITI, day)), null, null, null, null);
					o.put("x", zero[0] + 0.5 + (one[0] - zero[0]) * along + (side[0] - zero[0]) * across);
					o.put("z", zero[1] + 0.5 + (one[1] - zero[1]) * along + (side[1] - zero[1]) * across);
					double tx = (one[0] - zero[0]) * (bx - along) + (side[0] - zero[0]) * (bz - across), tz = (one[1] - zero[1]) * (bx - along) + (side[1] - zero[1]) * (bz - across);
					o.put("fisso", Math.toDegrees(Math.atan2(-tx, tz)));
					out.add(o);
				}
			}
		}
		// who works and who waits in a hospital: TRAPANI_OSPEDALE="sant_antonio_abate" (phase 27)
		String hospital = System.getenv("TRAPANI_OSPEDALE"), barracks = System.getenv("TRAPANI_FORZE"); // or in a military zone: TRAPANI_FORZE="giannettino" (phase 28)
		if (hospital != null && !hospital.isBlank() || barracks != null && !barracks.isBlank()) {
			java.util.Set<java.util.UUID> taken = new java.util.HashSet<>();
			for (var u : barracks != null && !barracks.isBlank() ? it.trapanimafia.forze.CasermaGente.di(barracks, day, CityCalendar.hour(clock)) : it.trapanimafia.sanita.OspedaleGente.di(hospital, day, CityCalendar.hour(clock))) {
				if (u.x() < x0 || u.x() >= x1 || u.z() < z0 || u.z() >= z1) {
					continue;
				}
				Resident r = all.stream().flatMap(g -> g.census().residents().stream()).filter(q -> q.identity().age() >= u.da() && q.identity().age() <= u.a() && !taken.contains(q.id()))
						.min(java.util.Comparator.comparingLong(q -> Math.floorMod(q.id().getLeastSignificantBits() ^ (long) (u.x() * 31 + u.z()), 1_000_003L))).orElse(null);
				if (r == null) {
					continue;
				}
				taken.add(r.id());
				Resident.Identity who = r.identity();
				var dress = u.abito() != null ? u.abito() : Vestire.per(r.profession(), Activity.PASSEGGIATA, who.female(), who.age(), who.index());
				Map<String, Object> o = person(r, "WORK", new int[] {0, 0}, Aspetto.of(Vestire.look(r, dress, day)), u.testa(), null, null, u.gesto());
				o.put("x", u.x());
				o.put("y", u.y());
				o.put("z", u.z());
				o.put("fisso", (u.way() * 90 + 180) % 360);
				o.put("siede", u.siede());
				out.add(o);
			}
		}
		// a ceremony, the band that runs, the open yard: TRAPANI_CERIMONIA="piazza", "fanfara", "aperta" (phase 28)
		String feast = System.getenv("TRAPANI_CERIMONIA");
		if (feast != null && !feast.isBlank()) {
			java.util.Set<java.util.UUID> taken = new java.util.HashSet<>();
			List<it.trapanimafia.forze.CerimoniaGente.Uno> there = new ArrayList<>(it.trapanimafia.forze.CerimoniaGente.di(feast, day, CityCalendar.hour(clock)));
			there.addAll(it.trapanimafia.armi.ArmiGente.di(feast, day, CityCalendar.hour(clock)));
			for (var u : there) {
				if (u.x() < x0 || u.x() >= x1 || u.z() < z0 || u.z() >= z1) {
					continue;
				}
				Resident r = all.stream().flatMap(g -> g.census().residents().stream()).filter(q -> q.identity().age() >= u.da() && q.identity().age() <= u.a() && !taken.contains(q.id()))
						.min(java.util.Comparator.comparingLong(q -> Math.floorMod(q.id().getLeastSignificantBits() ^ (long) (u.x() * 31 + u.z()), 1_000_003L))).orElse(null);
				if (r == null) {
					continue;
				}
				taken.add(r.id());
				Resident.Identity who = r.identity();
				var dress = u.abito() != null ? u.abito() : Vestire.per(r.profession(), Activity.PASSEGGIATA, who.female(), who.age(), who.index());
				Map<String, Object> o = person(r, u.corre() ? "CORRE" : "WORK", new int[] {0, 0}, Aspetto.of(Vestire.look(r, dress, day)), u.testa(), u.destra(), u.sinistra(), u.gesto());
				o.put("x", u.x());
				o.put("y", u.y());
				o.put("z", u.z());
				o.put("fisso", u.yaw());
				if (it.trapanimafia.armi.ArmiGente.SEDUTI.contains(u)) {
					o.put("siede", true);
				}
				out.add(o);
			}
		}
		// some people one wants to see standing somewhere, by age and by what they do: TRAPANI_GRUPPO="x,z,yaw,from,to,how many,SCHOOL;...", and at the end if wanted an outfit and what is in the hand: ",ABITO_SCURO,FASCICOLO"
		String groups = System.getenv("TRAPANI_GRUPPO");
		for (String one : groups == null || groups.isBlank() ? new String[0] : groups.split(";")) {
			String[] v = one.split(",");
			if (v[0].equals("giornata")) { // those of one of the days of the province, each at their place: giornata,<id>
				var m = it.trapanimafia.provincia.giornate.Momento.di(v[1]);
				var p = m.posto();
				if (p.x() < x0 || p.x() >= x1 || p.z() < z0 || p.z() >= z1) {
					continue;
				}
				java.util.Set<java.util.UUID> taken = new java.util.HashSet<>();
				for (var g : m.gente()) {
					int low = g.chi().equals("bimbo") ? 6 : g.chi().equals("anziano") ? 66 : 20, high = g.chi().equals("bimbo") ? 13 : g.chi().equals("anziano") ? 92 : 64;
					Resident r = all.stream().flatMap(q -> q.census().residents().stream()).filter(q -> q.identity().age() >= low && q.identity().age() <= high && !taken.contains(q.id())
							&& (!g.chi().equals("donna") || q.identity().female()) && (!g.chi().equals("uomo") || !q.identity().female())).min(java.util.Comparator.comparingLong(q -> Math.floorMod(q.id().getLeastSignificantBits() ^ m.id().hashCode(), 1_000_003L))).orElse(null);
					if (r == null) {
						continue;
					}
					taken.add(r.id());
					Resident.Identity who = r.identity();
					Map<String, Object> o = person(r, "WORK", new int[] {0, 0}, Aspetto.of(Vestire.look(r, g.abito() != null ? g.abito() : Vestire.per(r.profession(), Activity.PASSEGGIATA, who.female(), who.age(), who.index()), day)), g.testa(), g.mano(), g.altra(), g.gesto());
					boolean walks = m.fare().tipo().equals("cammina");
					double[] at = walks ? new double[] {p.linea().get(1)[0] + g.u(), p.linea().get(1)[1] + g.v()} : p.punto(g.u(), g.v()), to = walks ? p.linea().get(2) : p.punto(g.gu(), g.gv());
					o.put("x", at[0]);
					o.put("z", at[1]);
					o.put("fisso", Math.toDegrees(Math.atan2(at[0] - to[0], to[1] - at[1])));
					out.add(o);
				}
				continue;
			}
			double gx = Double.parseDouble(v[0]), gz = Double.parseDouble(v[1]), yaw = Double.parseDouble(v[2]), side = Math.toRadians(yaw);
			if (gx < x0 || gx >= x1 || gz < z0 || gz >= z1) {
				continue;
			}
			int from = Integer.parseInt(v[3]), to = Integer.parseInt(v[4]), many = Integer.parseInt(v[5]);
			Activity doing = Activity.valueOf(v[6]);
			List<Resident> near = all.stream().flatMap(g -> g.census().residents().stream()).filter(r -> r.identity().age() >= from && r.identity().age() <= to)
					.sorted(java.util.Comparator.comparingLong(r -> it.trapanimafia.world.gen.CityHash.mix(r.id().getLeastSignificantBits() ^ Math.round(gx * 2) * 0x9E3779B97F4A7C15L ^ Math.round(gz * 2) * 0x51ED27L))).limit(many).toList();
			for (int n = 0; n < near.size(); n++) {
				Resident r = near.get(n);
				Resident.Identity who = r.identity();
				Abitudini.Abitudine habit = Abitudini.of(new Abitudini.Momento(r.profession(), doing, who.female(), who.age(), who.index(), false, true, weather, false, CityCalendar.hour(clock), clock / 600, null, false));
				Map<String, Object> o = person(r, doing.name(), new int[] {0, 0}, Aspetto.of(Vestire.look(r, v.length > 7 ? it.trapanimafia.residents.model.Abito.valueOf(v[7]) : Vestire.per(r.profession(), doing, who.female(), who.age(), who.index()), day)), v.length > 7 ? null : habit.head(), v.length > 8 ? Accessorio.valueOf(v[8]) : habit.hand(), habit.other(), habit.habit() == null ? habit.act() : habit.habit());
				double along = (n - (near.size() - 1) / 2.0) * 1.15, back = n % 2 * 0.8 + n % 3 * 0.25;
				o.put("x", gx + Math.cos(side) * along + Math.sin(side) * back);
				o.put("z", gz + Math.sin(side) * along - Math.cos(side) * back);
				o.put("fisso", yaw + (n * 37 % 5 - 2) * 14);
				if (doing == Activity.FRESCO) { // on a chair, turned as it is
					o.put("siede", true);
					o.put("fisso", yaw);
				}
				out.add(o);
			}
		}
		// the weddings and the first communions of the day, when they come out: TRAPANI_CERIMONIE, any value (phase 23)
		if (System.getenv("TRAPANI_CERIMONIE") != null) {
			var people = it.trapanimafia.residents.gen.CensusGenerator.generate(it.trapanimafia.world.CityRepository.get().data(), it.trapanimafia.residents.sim.PlaceBook.get(), 42L, 2500);
			for (var f : it.trapanimafia.events.chiesa.Cerimonie.di(people, it.trapanimafia.world.CityRepository.get(), day)) {
				int[] s = f.chiesa().sagrato();
				if (s[0] < x0 || s[0] >= x1 || s[1] < z0 || s[1] >= z1) {
					continue;
				}
				System.out.println("cerimonia " + f.che() + " " + f.chiesa().nome() + " " + s[0] + "," + s[1]);
				for (var id : java.util.stream.Stream.concat(f.festeggiati().stream(), f.invitati().stream()).toList()) {
					Resident r = people.get(id);
					if (r == null) {
						continue;
					}
					var dress = it.trapanimafia.events.chiesa.Cerimonie.abito(f, r);
					boolean bride = dress == it.trapanimafia.residents.model.Abito.SPOSA;
					int[] at = it.trapanimafia.events.chiesa.Cerimonie.posto(f, id, true);
					Map<String, Object> o = person(r, "CHURCH", new int[] {0, 0}, Aspetto.of(Vestire.look(r, dress == null ? it.trapanimafia.residents.model.Abito.CIVILE : dress, day)), bride ? Accessorio.VELO_SPOSA : null, bride ? Accessorio.BOUQUET : null, null,
							dress == null ? it.trapanimafia.residents.model.Gesto.values()[Math.floorMod(id.hashCode(), 2) * 5] : null);
					o.put("x", at[0] + 0.5);
					o.put("z", at[1] + 0.5);
					// the guests look at the middle, those of the feast look at the guests
					double mx = 0, mz = 0;
					for (var g : f.invitati()) {
						int[] q = it.trapanimafia.events.chiesa.Cerimonie.posto(f, g, true);
						mx += q[0] / (double) f.invitati().size();
						mz += q[1] / (double) f.invitati().size();
					}
					boolean mine = f.festeggiati().contains(id);
					double tx = mine ? mx + (mx - s[0]) * 3 : s[0], tz = mine ? mz + (mz - s[1]) * 3 : s[1];
					o.put("fisso", Math.toDegrees(Math.atan2(-(tx - at[0]), tz - at[1])));
					out.add(o);
				}
			}
		}
		// the feast of a quarter in the evening: the band and those who listen: TRAPANI_RIONE, any value (phase 23)
		for (var q : System.getenv("TRAPANI_RIONE") == null ? List.<it.trapanimafia.world.city.CityFeatures.Poi>of() : it.trapanimafia.world.CityRepository.get().data().pois()) {
			var c = q.kind() != it.trapanimafia.world.city.CityEnums.PoiKind.PLACE_OF_WORSHIP ? null : it.trapanimafia.events.chiesa.Parrocchie.di(it.trapanimafia.world.CityRepository.get(), q);
			if (c == null || it.trapanimafia.events.chiesa.Rione.prossima(c, day) != day || c.sagrato()[0] < x0 || c.sagrato()[0] >= x1 || c.sagrato()[1] < z0 || c.sagrato()[1] >= z1) {
				continue;
			}
			List<Resident> near = all.stream().flatMap(g -> g.census().residents().stream()).filter(r -> r.identity().age() >= 8).sorted(java.util.Comparator.comparingDouble(r -> Math.hypot(r.home().doorX() - c.x(), r.home().doorZ() - c.z()))).limit(42).toList();
			int players = it.trapanimafia.events.chiesa.Rione.BANDISTI, k = 0;
			for (Resident r : near) {
				boolean plays = k < players && r.identity().age() >= 18;
				if (!plays && k < players) {
					continue;
				}
				long h = it.trapanimafia.world.gen.CityHash.mix(r.id().getLeastSignificantBits() ^ c.ref());
				int[] at = plays ? it.trapanimafia.events.chiesa.Rione.banda(c, k) : it.trapanimafia.events.chiesa.Rione.posto(c, h);
				boolean trumpet = k % 3 == 1, drum = k == 3, big = k == 5;
				Map<String, Object> o = person(r, "CHURCH", new int[] {0, 0}, Aspetto.of(Vestire.look(r, plays ? it.trapanimafia.residents.model.Abito.BANDISTA : it.trapanimafia.residents.model.Abito.CIVILE, day)), plays ? Accessorio.BERRETTO_BANDA : null,
						!plays ? null : big ? Accessorio.MAZZA : drum ? Accessorio.BACCHETTA : trumpet ? Accessorio.TROMBA : Accessorio.CLARINETTO, !plays ? null : big ? Accessorio.GRANCASSA : drum ? Accessorio.TAMBURO : null,
						!plays ? h % 3 == 0 ? it.trapanimafia.residents.model.Gesto.APPLAUDE : null : big ? it.trapanimafia.residents.model.Gesto.GRANCASSA : drum ? it.trapanimafia.residents.model.Gesto.TAMBURO : trumpet ? it.trapanimafia.residents.model.Gesto.TROMBA : it.trapanimafia.residents.model.Gesto.CLARINETTO);
				o.put("x", at[0] + 0.5);
				o.put("z", at[1] + 0.5);
				o.put("fisso", plays ? new double[] {180, -90, 0, 90}[c.verso()] : Math.toDegrees(Math.atan2(-(c.sagrato()[0] - at[0]), c.sagrato()[1] - at[1])));
				out.add(o);
				k++;
			}
		}
		// the queue behind the tanker of the towns: TRAPANI_CODA, any value
		for (var c : System.getenv("TRAPANI_CODA") == null ? List.<it.trapanimafia.core.provincia.Comuni.Profilo>of() : it.trapanimafia.core.provincia.Comuni.all()) {
			var middle = it.trapanimafia.core.provincia.Mappa.get().confini(c.istat());
			if (Math.abs(middle.x() - (x0 + x1) / 2) > 3000 || Math.abs(middle.z() - (z0 + z1) / 2) > 3000) {
				continue;
			}
			var l = it.trapanimafia.provincia.Piazze.trova(c.id());
			if (l == null || l.x() < x0 || l.x() >= x1 || l.z() < z0 || l.z() >= z1) {
				continue;
			}
			double[] k = l.accosto();
			System.out.printf("autobotte a %.1f,%.1f verso %.0f%n", k[0], k[1], l.yaw());
			List<Resident> line = all.stream().flatMap(g -> g.census().residents().stream()).filter(r -> r.identity().age() >= 16)
					.sorted(java.util.Comparator.comparingDouble(r -> Math.hypot(r.home().doorX() - l.x(), r.home().doorZ() - l.z()))).limit(9).toList();
			for (int n = 0; n < line.size(); n++) {
				Resident r = line.get(n);
				double back = 6 + 1.3 * n;
				Resident.Identity who = r.identity();
				Map<String, Object> o = person(r, "ACQUA", new int[] {0, 0}, Aspetto.of(Vestire.look(r, Vestire.per(r.profession(), Activity.ACQUA, who.female(), who.age(), who.index()), day)), null, Accessorio.TANICA, null, null);
				o.put("x", k[0] - l.ux() * back - l.uz() * 2.2);
				o.put("z", k[1] - l.uz() * back + l.ux() * 2.2);
				o.put("fisso", l.yaw());
				out.add(o);
			}
		}
		return out;
	}

	private static Map<String, Object> person(Resident r, String doing, int[] at, Aspetto look, Accessorio head, Accessorio hand, Accessorio other, it.trapanimafia.residents.model.Gesto gesture) {
		Resident.Identity who = r.identity();
		Map<String, Object> o = new LinkedHashMap<>();
		o.put("nome", who.firstName() + " " + who.lastName());
		o.put("eta", who.age());
		o.put("donna", who.female());
		o.put("mestiere", r.profession().name());
		o.put("fa", doing);
		o.put("x", at[0]);
		o.put("z", at[1]);
		o.put("strati", look.layers().stream().map(l -> List.of(l.name(), l.a(), l.b())).toList());
		o.put("tinte", Map.of("skin", look.skin(), "hair", look.hair(), "eyes", look.eyes(), "lips", look.lips()));
		o.put("parti", look.parts().stream().map(Parte::bones).flatMap(List::stream).toList());
		o.put("largo", look.breadth());
		o.put("testa", head == null ? null : head.id());
		o.put("mano", hand == null ? null : hand.id());
		o.put("altra", other == null ? null : other.id());
		o.put("gesto", gesture == null ? null : gesture.name());
		return o;
	}
}
