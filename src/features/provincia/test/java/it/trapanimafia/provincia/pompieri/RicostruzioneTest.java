package it.trapanimafia.provincia.pompieri;

import it.trapanimafia.arredi.GameBlocks;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.provincia.Officine;
import it.trapanimafia.provincia.Piazze;
import it.trapanimafia.provincia.pompieri.ProvaScuola.Luogo;
import it.trapanimafia.provincia.pompieri.Ricostruzione.Fase;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.realestate.compra.PagineScritte;
import it.trapanimafia.world.CityLocator;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.live.OpenGround;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The burnt shed that is built again, and the drill of the schools (phase 26 [VF-44, VF-47]). */
class RicostruzioneTest {
	private static final List<String> PAESI = List.of("marsala", "alcamo", "castelvetrano", "mazara_del_vallo", "paceco", "partanna", "salemi", "castellammare_del_golfo", "valderice", "campobello_di_mazara");

	@BeforeAll
	static void load() throws Exception {
		GameBlocks.containers();
	}

	/** Level free ground off the streets, with one before it, and not where a garage of the towns stands. */
	private static boolean libero(CityRepository.Loaded data, Capannone c) {
		int[] r = c.tra(0, -4, Capannone.FRONTE - 1, Capannone.FONDO - 1);
		if (OpenGround.level(data.data(), data.index(), r[0] - 1, r[1] - 1, r[2] + 1, r[3] + 1, OpenGround.Where.ANYWHERE) == Integer.MIN_VALUE) {
			return false;
		}
		for (int a : data.index().areas(r[0], r[1], r[2], r[3])) {
			var kind = data.data().areas().get(a).kind();
			if ((kind == it.trapanimafia.world.city.CityEnums.AreaKind.PEDESTRIAN || kind == it.trapanimafia.world.city.CityEnums.AreaKind.PIER || kind == it.trapanimafia.world.city.CityEnums.AreaKind.HARBOUR) && data.data().areas().get(a).shape().containsBlock(c.x(), c.z())) {
				return false;
			}
		}
		for (int x = r[0]; x <= r[2]; x += 3) {
			for (int z = r[1]; z <= r[3]; z += 3) {
				CityLocator.StreetHit near = CityLocator.nearestStreet(data, x, z, 24);
				if (near != null && near.distance() < near.road().widthDm() / 20.0 + 1.5) {
					return false;
				}
			}
		}
		for (int x = r[0]; x <= r[2]; x++) { // nor on a street, not even one without a name
			for (int z = r[1]; z <= r[3]; z++) {
				int road = it.trapanimafia.world.StreetLevels.pick(data.data(), data.index(), x, z, true).road();
				if (road >= 0 && it.trapanimafia.world.StreetLevels.carriageway(data.data().roads().get(road))) {
					return false;
				}
			}
		}
		Officine.Officina o = Officine.di(c.comune());
		if (o != null && Math.hypot(o.x() - c.x(), o.z() - c.z()) < 40 || Sedi.con(Presidi.tutti()).stream().anyMatch(s -> Math.hypot(s.x() - c.x(), s.z() - c.z()) < 60)) {
			return false;
		}
		int[] before = c.punto(5, -8);
		return CityLocator.nearestStreet(data, before[0], before[1], 20) != null;
	}

	/** Among the works, or where at the most three houses are near, and none of an old town. */
	private static boolean adatto(CityRepository.Loaded data, int x, int z, boolean works) {
		if (works) {
			for (int a : data.index().areas(x, z, x, z)) {
				var area = data.data().areas().get(a);
				if (area.kind() == it.trapanimafia.world.city.CityEnums.AreaKind.INDUSTRIAL && area.shape().containsBlock(x, z)) {
					return true;
				}
			}
			return false;
		}
		int near = 0;
		for (int ignored : data.index().buildings(x - 32, z - 32, x + 32, z + 32)) {
			near++;
		}
		return near <= 3;
	}

	/** Looks for the ground of each, and writes them; only when asked. */
	@Test
	void theSheds() throws IOException {
		if (System.getenv("TRAPANI_CAPANNONI") == null) {
			return;
		}
		List<String> out = PAESI.parallelStream().map(id -> {
			it.trapanimafia.arredi.Town town = new it.trapanimafia.arredi.Town(Map.of());
			int[] m = Piazze.centro(id);
			Capannone best = null;
			for (boolean works : new boolean[] {true, false}) { // where the map has works, or else at the edge of the town, where there are few houses
				for (int reach = 200; best == null && reach < (works ? 2_600 : 1_800); reach += 20) {
					for (int a = 0; a < reach * 2 && best == null; a++) {
						double t = Math.PI * 2 * a / (reach * 2) + 2;
						int x = m[0] + (int) (Math.cos(t) * (reach + a % 20)), z = m[1] + (int) (Math.sin(t) * (reach + a % 20));
						if (!Objects.equals(Comuni.at(x, z), Comuni.of(id))) {
							continue;
						}
						CityRepository.Loaded data = CityRepository.at(x, z);
						if (data == null || !adatto(data, x, z, works)) {
							continue;
						}
						for (int way = 0; way < 4 && best == null; way++) {
							Capannone c = new Capannone(id, x, z, way);
							best = libero(data, c) && town.ciSta(data, c.blocchi(Fase.INTERO, 0)) && town.ciSta(data, c.blocchi(Fase.BRUCIATO, 0)) && town.ciSta(data, c.blocchi(Fase.CANTIERE, 3)) ? c : null;
						}
					}
				}
			}
			System.out.println("CAPANNONE " + id + " " + (best == null ? "-" : best + " a " + Math.round(Math.hypot(best.x() - m[0], best.z() - m[1]))));
			return best == null ? null : String.format(java.util.Locale.ROOT, "\t[\"%s\", %d, %d, %d]", id, best.x(), best.z(), best.way());
		}).filter(Objects::nonNull).sorted().toList();
		Files.writeString(Path.of("src/features/provincia/main/resources/data/trapani_mafia/pompieri/capannoni.json"), "[\n" + String.join(",\n", out) + "\n]\n");
	}

	private static int pieni(Map<BlockPos, BlockState> blocks) {
		return (int) blocks.values().stream().filter(b -> !b.isAir()).count();
	}

	@Test
	void eachStandsAndIsBuiltAgain() {
		List<Capannone> all = Capannoni.tutti();
		assertTrue(all.size() >= 7, "" + all.size());
		for (Capannone c : all) {
			CityRepository.Loaded data = CityRepository.over(c.x() - 50, c.z() - 50, c.x() + 50, c.z() + 50);
			assertTrue(libero(data, c), c.comune());
			int whole = pieni(c.blocchi(Fase.INTERO, 0)), burnt = pieni(c.blocchi(Fase.BRUCIATO, 0)), last = 0;
			assertTrue(burnt < whole * 0.75, c.comune() + " " + burnt + " " + whole);
			for (int step = 0; step <= 3; step++) {
				Map<BlockPos, BlockState> now = c.blocchi(Fase.CANTIERE, step);
				assertTrue(pieni(now) > last, "the works go on");
				last = pieni(now);
			}
			// one goes in through the door in each of them
			for (Fase f : new Fase[] {Fase.INTERO, Fase.BRUCIATO, Fase.CANTIERE}) {
				Map<BlockPos, BlockState> now = c.blocchi(f, 2);
				int y = CityTerrain.streetY(c.x(), c.z()) + 1;
				for (int u = Capannone.PORTA_DA; u <= Capannone.PORTA_A; u++) {
					for (int v = -3; v <= 2; v++) { // and up to where the mason works, but for the tape
						int[] at = c.punto(u, v);
						for (int k = 0; k < 2 && (v >= 0 || f != Fase.BRUCIATO); k++) {
							BlockState b = now.get(new BlockPos(at[0], y + k, at[1]));
							boolean free = b == null || b.getCollisionShape(net.minecraft.world.level.EmptyBlockGetter.INSTANCE, BlockPos.ZERO).isEmpty()
									|| k == 0 && b.getCollisionShape(net.minecraft.world.level.EmptyBlockGetter.INSTANCE, BlockPos.ZERO).max(net.minecraft.core.Direction.Axis.Y) < 0.2;
							assertTrue(free, c.comune() + " " + f + " " + u + "," + v + " " + b);
						}
					}
				}
			}
			for (int k = 0; k < Ricostruzione.SCATTI; k++) { // each of the three things can be found, by one block of it at least
				int which = k;
				assertTrue(c.blocchi(Fase.BRUCIATO, 0).entrySet().stream().anyMatch(e -> java.util.Set.of("fascine_bruciate", "trave_caduta", "lamiere_cadute").contains(net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(e.getValue().getBlock()).getPath())
						&& c.mucchio(e.getKey()) == which), c.comune() + " " + k);
			}
		}
		Set<Integer> seen = new HashSet<>();
		for (int year = 0; year < all.size(); year++) {
			seen.add(Ricostruzione.quale(year * (long) CityCalendar.CYCLE, all.size()));
		}
		assertEquals(all.size(), seen.size(), "each of them before the first comes round again: " + seen);
	}

	/** With the papers it begins sooner; with the shifts it is over sooner; and every cent of the claim is somebody's. */
	@Test
	void theTotalsAddUp() throws Exception {
		Ricostruzione alone = new Ricostruzione(), helped = new Ricostruzione();
		alone.anno(56);
		helped.anno(56);
		long fire = alone.fuoco();
		assertEquals(Fase.INTERO, alone.fase(fire - 1));
		assertEquals(Fase.BRUCIATO, alone.fase(fire));
		assertFalse(helped.carta(Ricostruzione.RAPPORTO, "a", fire));
		assertFalse(helped.scatta(0, "a", fire));
		assertFalse(helped.scatta(0, "a", fire), "the same picture twice is one picture");
		helped.scatta(1, "a", fire);
		assertTrue(helped.scatta(2, "b", fire));
		assertTrue(helped.carta(Ricostruzione.PERIZIA, "a", fire + 1));
		for (int k = 0; k < 3; k++) {
			helped.turno("c");
		}
		System.out.println("capannone: da solo riapre dopo " + (alone.riapre() - fire) + " giorni, con una mano dopo " + (helped.riapre() - fire) + "; danni " + Ricostruzione.totale(2) / 100 + " euro");
		assertTrue(helped.riapre() <= alone.riapre() - 7);
		assertEquals(3, helped.aiutanti.size());
		assertTrue(CityCalendar.cycleDay(alone.riapre()) > Ricostruzione.GIORNO, "the same year");
		Set<Fase> seen = new HashSet<>();
		for (long d = fire; d <= alone.riapre() + 1; d++) {
			seen.add(alone.fase(d));
			assertTrue(alone.avanti(d) >= 0 && alone.avanti(d) <= 1);
		}
		assertEquals(4, seen.size());
		for (long year = 0; year < 60; year++) {
			long all = Ricostruzione.totale(year);
			assertEquals(all, Ricostruzione.franchigia(year) + Ricostruzione.acconto(year) + Ricostruzione.saldo(year));
			int right = 0;
			for (long t : Ricostruzione.totali(year)) {
				right += t == all ? 1 : 0;
			}
			assertEquals(1, right);
		}
		Map<String, Pagina> out = new LinkedHashMap<>();
		out.put("bruciato", PaginaCapannone.di(alone, "salemi", fire + 1, true));
		out.put("carte", PaginaCapannone.di(helped, "salemi", fire + 2, true));
		Ricostruzione works = new Ricostruzione();
		works.anno(56);
		works.carte = 7;
		works.carteFatte = fire;
		out.put("cantiere", PaginaCapannone.di(works, "salemi", works.comincia() + 2, true));
		out.put("scuola_via", InScuola.pagina("alcamo", ProvaScuola.Fase.ATTESA, 0, 3));
		out.put("scuola_conta", InScuola.pagina("alcamo", ProvaScuola.Fase.APPELLO, 9, 3));
		out.put("scuola_manca", InScuola.pagina("alcamo", ProvaScuola.Fase.MANCA, 9, 3));
		out.values().forEach(p -> p.voci().forEach(v -> {
			PagineScritte.testo(v.testo());
			PagineScritte.testo(v.valore());
			assertTrue(v.azione().length() <= 64);
		}));
		PagineScritte.scrive("vvf_capannone", out);
	}

	/** In most towns there is a school with a way out and room for a class before it; on two mornings a year, never at a feast. */
	@Test
	void aClassComesOut() {
		int with = 0, doors = 0;
		List<String> without = new ArrayList<>();
		for (Comuni.Profilo c : Comuni.all()) {
			int days = 0;
			for (long d = 0; d < 28; d++) {
				days += ProvaScuola.oggi(c, d) ? 1 : 0;
			}
			assertEquals(ProvaScuola.SENZA.contains(c.id()) ? 0 : 2, days, c.id());
			Luogo l = ProvaScuola.trova(c.id());
			if (l == null) {
				int[] m = Piazze.centro(c.id());
				var all = CityRepository.at(m[0], m[1]);
				without.add(c.id() + " " + java.util.stream.IntStream.of(2_600, 6_000).mapToObj(r -> it.trapanimafia.world.guide.Luoghi.vicini(all, m[0], m[1], r, k -> k == it.trapanimafia.world.city.CityEnums.PoiKind.SCHOOL).stream()
						.filter(p -> c.equals(Comuni.at(p.blockX(), p.blockZ()))).count() + "").collect(java.util.stream.Collectors.joining("/")));
				continue;
			}
			CityRepository.Loaded data = CityRepository.at(l.mx(), l.mz());
			assertEquals(c, Comuni.at(l.mx(), l.mz()));
			System.out.println("SCUOLA " + l.comune() + " " + l.x() + "," + l.z() + " cartello " + l.mx() + "," + l.mz() + " verso " + l.verso() + " uscita " + l.uscita() + ", " + Math.round(l.lungo()) + " blocchi in " + (l.via().size() - 1) + " tratti");
			doors += l.uscita() < 0 ? 1 : 0;
			with++;
			assertTrue(l.lungo() >= 9 && l.lungo() < 70, c.id() + " " + l.lungo());
			for (int k = 2; k < l.via().size(); k++) { // but for the first steps, before the door
				assertTrue(ProvaScuola.dritto(data, l.via().get(k - 1), l.via().get(k)) || Math.hypot(l.via().get(k)[0] - l.via().get(k - 1)[0], l.via().get(k)[1] - l.via().get(k - 1)[1]) < 1.5, c.id() + " " + k);
			}
			double[] last = l.fila(0, 0);
			for (int t = 1; t <= l.tutti(); t++) { // nobody jumps
				double[] now = l.fila(0, t);
				assertTrue(Math.hypot(now[0] - last[0], now[1] - last[1]) < ProvaScuola.PASSO * 1.6, c.id() + " " + t);
				last = now;
			}
			for (int k = 0; k <= ProvaScuola.CLASSE; k++) {
				double[] first = l.fila(k, 0), end = l.fila(k, 100_000);
				assertEquals(l.x() + 0.5, first[0], 1e-6);
				assertTrue(Math.hypot(end[0] - l.mx(), end[1] - l.mz()) < 6, "they end by the sign");
				assertTrue(ProvaScuola.passa(data, (int) Math.floor(end[0]), (int) Math.floor(end[1])), c.id() + " " + k);
			}
		}
		System.out.println("scuole con la prova: " + with + " su " + Comuni.all().size() + " (" + doors + " dalla porta vera), senza: " + without);
		assertEquals(ProvaScuola.SENZA, without.stream().map(w -> w.split(" ")[0]).collect(java.util.stream.Collectors.toSet()));
		for (long seed = 0; seed < 9; seed++) {
			int right = 0;
			for (int n : ProvaScuola.quanti(9, seed)) {
				right += n == 9 ? 1 : 0;
			}
			assertEquals(1, right);
		}
	}
}
