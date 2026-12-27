package it.trapanimafia.forze;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.forze.ParcoMezzi.Esito;
import it.trapanimafia.forze.ParcoMezzi.Fermo;
import it.trapanimafia.forze.ParcoMezzi.Mezzo;
import it.trapanimafia.forze.ParcoMezzi.Patentino;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.realestate.compra.PagineScritte;
import it.trapanimafia.vehicles.Guida;
import it.trapanimafia.vehicles.VehicleType;
import it.trapanimafia.world.CityLocator;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.city.ZoneMilitari;
import it.trapanimafia.world.city.ZoneMilitari.Zona;
import it.trapanimafia.world.gen.monument.CampoManovra;
import it.trapanimafia.world.gen.monument.Column;
import it.trapanimafia.world.gen.monument.ZonaMilitare;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.util.Mth;
import org.junit.jupiter.api.Test;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The vehicles of the regiment, where they stand, who may have them, the trial, the workshop, the column of the week (phase 28 [FA-41…FA-44, FA-50]). */
class MezziTest {
	private static final long LUNEDI = 28 * 3 + 14;

	/** Whether a piece of the plan is in the way of something as high as a vehicle: what one steps over, and the paint, are not. */
	private static boolean ingombra(Column c, int from) {
		for (int y = from; y <= from + 2; y++) {
			String s = c.get(y);
			if (s != null && !s.equals(Column.AIR) && !s.contains("riga_") && !s.contains("light[") && !s.contains("grass") && !s.contains("poppy") && !s.contains("bluet")) {
				return true;
			}
		}
		return false;
	}

	private static void sgombro(String what, Zona zone, double[] at, double half, java.util.function.BiFunction<Integer, Integer, Column> plan) {
		double a = Math.toRadians(at[3]), fx = -Math.sin(a), fz = Math.cos(a);
		for (double l = -half; l <= half; l += 0.5) {
			for (double s = -1.25; s <= 1.25; s += 0.5) {
				int x = (int) Math.floor(at[0] + fx * l - fz * s), z = (int) Math.floor(at[2] + fz * l + fx * s);
				Column c = plan.apply(x, z);
				assertFalse(ingombra(c, 1), what + ": something stands at " + zone.u(x, z) + "," + zone.v(x, z) + ": " + c.get(1) + " " + c.get(2) + " " + c.get(3));
			}
		}
	}

	private static double lungo(VehicleType kind) {
		return kind == VehicleType.CAMION_TELONATO ? 3.7 : kind == VehicleType.FUORISTRADA_TELONATO ? 2.7 : 3.4;
	}

	/** A bay each, room to stand in it and to drive out; by rank and by what one has learned. */
	@Test
	void theShed() {
		CampoManovra field = CampoManovra.di(Terrequiete.zona());
		assertNotNull(field);
		Set<Integer> bays = new HashSet<>();
		for (Mezzo m : ParcoMezzi.parco()) {
			assertTrue(bays.add(m.baia()), m.id());
			double[] at = ParcoMezzi.posto(m);
			sgombro(m.id(), Terrequiete.zona(), at, lungo(m.tipo()), (x, z) -> field.plan(x, z, new Column()));
			for (double out = 0; out < 14; out += 1) { // straight out on to the open ground
				double v = CampoManovra.BAIA_V + out;
				sgombro(m.id() + " driving out", Terrequiete.zona(), new double[] {Terrequiete.x(CampoManovra.BAIE[m.baia()] - 0.5, v), 0, Terrequiete.z(CampoManovra.BAIE[m.baia()] - 0.5, v), at[3]}, lungo(m.tipo()), (x, z) -> field.plan(x, z, new Column()));
			}
			assertTrue(m.tipo().servizio());
		}
		Mezzo lorry = ParcoMezzi.di("camion"), wheels = ParcoMezzi.di("ruote"), tracks = ParcoMezzi.di("cingoli"), school = ParcoMezzi.di("ruote_scuola");
		assertEquals(Esito.SI, ParcoMezzi.puo(lorry, 0, 0));
		assertEquals(Esito.GRADO, ParcoMezzi.puo(wheels, 0, 1));
		assertEquals(Esito.PATENTINO, ParcoMezzi.puo(wheels, 3, 0));
		assertEquals(Esito.SI, ParcoMezzi.puo(wheels, 1, 1));
		assertEquals(Esito.PATENTINO, ParcoMezzi.puo(tracks, 9, 1));
		assertEquals(Esito.SCUOLA, ParcoMezzi.puo(school, 9, 3), "that of the school is for the trial only");
		assertEquals(Esito.GRADO, ParcoMezzi.prova(Patentino.RUOTE, 0, 0));
		assertEquals(Esito.SI, ParcoMezzi.prova(Patentino.RUOTE, 1, 0));
		assertEquals(Esito.PATENTINO, ParcoMezzi.prova(Patentino.CINGOLI, 2, 0));
		assertEquals(Esito.SI, ParcoMezzi.prova(Patentino.CINGOLI, 2, 1));
		assertEquals(Esito.SCUOLA, ParcoMezzi.prova(Patentino.CINGOLI, 2, 3));
	}

	/** In the yards they stand in their bays, and nobody who works there is inside one. */
	@Test
	void theYards() {
		for (Zona z : ParcoMezzi.cortili()) {
			ZonaMilitare yard = ZonaMilitare.di(z);
			assertNotNull(yard);
			for (Fermo f : ParcoMezzi.cortile(z.id())) {
				double[] at = ParcoMezzi.posto(z, f);
				sgombro(z.id() + "/" + f.baia(), z, at, lungo(f.tipo()), (x, zz) -> yard.plan(x, zz, new Column()));
				double v0 = ZonaMilitare.BAIE[f.baia()] + ParcoMezzi.CORTILE_V;
				for (double hour = 7; hour < 17; hour += 0.1) {
					for (Posti.Posto p : Posti.tutti(28, LUNEDI, hour)) {
						assertFalse(p.piano() == 0 && Math.abs(p.u() - ParcoMezzi.CORTILE_U) < lungo(f.tipo()) + 0.2 && Math.abs(p.v() - v0) < 1.5, "somebody in the " + f.tipo() + " of " + z.id() + " at " + p.u() + "," + p.v());
					}
				}
			}
		}
	}

	/** A line through some points, rounded, a point every block and a half. */
	private static List<double[]> filo(List<double[]> through) {
		List<double[]> out = new ArrayList<>();
		for (int i = 0; i + 1 < through.size(); i++) {
			double[] p0 = through.get(Math.max(0, i - 1)), p1 = through.get(i), p2 = through.get(i + 1), p3 = through.get(Math.min(through.size() - 1, i + 2));
			int n = Math.max(1, (int) (Math.hypot(p2[0] - p1[0], p2[1] - p1[1]) / 1.5));
			for (int k = 0; k < n; k++) {
				double t = k / (double) n, t2 = t * t, t3 = t2 * t;
				double[] at = new double[2];
				for (int c = 0; c < 2; c++) {
					at[c] = 0.5 * (2 * p1[c] + (p2[c] - p0[c]) * t + (2 * p0[c] - 5 * p1[c] + 4 * p2[c] - p3[c]) * t2 + (3 * p1[c] - p0[c] - 3 * p2[c] + p3[c]) * t3);
				}
				out.add(at);
			}
		}
		out.add(through.getLast());
		return out;
	}

	/** The way a good hand takes: out of the shed, by the ring or over the earth, through every station. */
	private static List<double[]> via(Patentino what, List<ProvaGuida.Stazione> all) {
		List<double[]> key = new ArrayList<>(List.of(new double[] {-49.5, 14}, new double[] {-50, 24}, new double[] {-51, 36}));
		if (what == Patentino.RUOTE) {
			key.add(new double[] {-54, 48});
			key.add(new double[] {-61, 54.6});
			for (double s = 17; s < Giri.anello() - 12; s += 7) {
				double[] p = Giri.sull_anello(s);
				if (!(p[1] > 125 && p[0] > -86 && p[0] < -18)) {
					key.add(new double[] {p[0], p[1]});
				} else if (key.getLast()[1] < 125 || key.getLast()[0] < -80) {
					all.subList(1, 1 + ProvaGuida.CONI).forEach(q -> key.add(new double[] {q.u(), q.v()}));
				}
			}
			key.add(new double[] {-44, 54.4});
			key.add(new double[] {-51, 48});
		} else {
			key.add(new double[] {-54, 50});
			all.subList(0, all.size() - 1).forEach(q -> key.add(new double[] {q.u(), q.v()}));
			key.add(new double[] {-44, 64});
			key.add(new double[] {-51, 50});
		}
		key.add(new double[] {-52, 28});
		return filo(key);
	}

	/** Somebody who drives with care: eyes a little ahead along that way, slower the more there is to turn. */
	private static int[] guida(Patentino what) {
		VehicleType kind = ProvaGuida.tipo(what);
		List<ProvaGuida.Stazione> all = ProvaGuida.stazioni(what);
		List<double[]> way = via(what, all);
		double u = way.getFirst()[0], v = way.getFirst()[1], speed = 0, yaw = 90, turned = 0; // of the plan: 90 looks in, 0 to the right
		int done = 0, ticks = 0, faults = 0, still = 0, off = 0, at = 0;
		Set<Integer> cones = new HashSet<>();
		while (done < all.size() && ticks < 7_000) {
			while (at + 1 < way.size() && Math.hypot(way.get(at)[0] - u, way.get(at)[1] - v) > Math.hypot(way.get(at + 1)[0] - u, way.get(at + 1)[1] - v) - 1e-9) {
				at++;
			}
			double[] eyes = way.get(Math.min(way.size() - 1, at + 4));
			ProvaGuida.Stazione next = all.get(done);
			double wrong = Mth.wrapDegrees(Math.toDegrees(Math.atan2(eyes[1] - v, eyes[0] - u)) - yaw), here = Math.hypot(next.u() - u, next.v() - v);
			boolean halt = next.tipo() == ProvaGuida.Tipo.FERMA && here < next.raggio() * 0.8, spin = next.tipo() == ProvaGuida.Tipo.GIRA && here < next.raggio() * 0.7;
			double wish = halt || spin ? 0 : Math.abs(wrong) > 50 && kind.cingoli() ? 0 : Math.abs(wrong) > 20 ? 0.07 : Math.abs(wrong) > 8 ? 0.11 : 0.16;
			speed = Guida.spinta(kind, (float) speed, speed < wish - 0.004 ? 1 : speed > wish + 0.015 ? -1 : 0, kind.maxSpeed());
			float turn = Guida.sterza(kind, (float) speed, spin ? 1 : (float) Math.clamp(wrong / 5, -1, 1));
			yaw += turn;
			u += Math.cos(Math.toRadians(yaw)) * speed * Guida.PASSO;
			v += Math.sin(Math.toRadians(yaw)) * speed * Guida.PASSO;
			ticks++;
			if (what == Patentino.RUOTE) {
				for (int k = 0; k < ProvaGuida.CONI; k++) {
					double[] c = ProvaGuida.cono(k);
					faults += Math.hypot(u - c[0], v - c[1]) < ProvaGuida.TOCCA && cones.add(k) ? 1 : 0;
				}
				boolean out = done > 0 && done < all.size() - 1 && Math.abs(CampoManovra.anello(u, v)) > CampoManovra.ANELLO_META + 1.2;
				off = out ? off + 1 : 0;
				faults += off == 20 ? 1 : 0;
			}
			if (Math.hypot(next.u() - u, next.v() - v) < next.raggio()) {
				still = speed < 0.006 ? still + 1 : 0;
				turned += turn;
				if (next.tipo() == ProvaGuida.Tipo.PASSA || next.tipo() == ProvaGuida.Tipo.FERMA && still >= ProvaGuida.FERMO || next.tipo() == ProvaGuida.Tipo.GIRA && Math.abs(turned) >= ProvaGuida.GIRO) {
					done++;
					turned = 0;
					still = 0;
				}
			}
		}
		if (done < all.size()) {
			System.out.println("fermo a " + u + "," + v + " verso " + all.get(done));
		}
		return new int[] {done, ticks, faults};
	}

	/** Both trials can be passed well by who is careful, and there is room to do them badly. */
	@Test
	void theTrials() {
		for (Patentino p : Patentino.values()) {
			int[] how = guida(p);
			System.out.println("prova " + p.id() + ": " + how[0] + "/" + ProvaGuida.stazioni(p).size() + " stazioni, " + how[1] / 20 + " s, " + how[2] + " errori");
			assertEquals(ProvaGuida.stazioni(p).size(), how[0], p.id());
			assertEquals(2, ProvaGuida.voto(p, how[2], how[1]), p.id() + ": " + how[1] + " ticks, " + how[2] + " faults");
		}
		assertEquals(0, ProvaGuida.voto(Patentino.RUOTE, 4, 100));
		assertEquals(1, ProvaGuida.voto(Patentino.RUOTE, 2, 100));
		assertEquals(1, ProvaGuida.voto(Patentino.RUOTE, 0, 5_000));
		// the cones of the trial are those of the plan
		CampoManovra field = CampoManovra.di(Terrequiete.zona());
		for (int k = 0; k < ProvaGuida.CONI; k++) {
			double[] c = ProvaGuida.cono(k);
			int x = Terrequiete.zona().x((int) c[0], (int) c[1]), z = Terrequiete.zona().z((int) c[0], (int) c[1]);
			assertTrue(String.valueOf(field.plan(x, z, new Column()).get(1)).contains("cono_stradale"), "cone " + k);
		}
	}

	/** Those who go round by themselves keep to the ring, and to the earth; the ground under them never jumps more than a block, which they climb. */
	@Test
	void theRounds() {
		int worst = 0;
		double before = Double.NaN;
		for (double s = 0; s < Giri.anello(); s += 0.5) {
			double[] p = Giri.sull_anello(s);
			assertTrue(CampoManovra.pista((int) Math.round(p[0]), (int) Math.round(p[1])), "off the ring at " + s + ": " + p[0] + "," + p[1]);
		}
		for (double s = 0; s < Giri.dossi(); s += 0.25) {
			double[] p = Giri.sui_dossi(s), at = Giri.dossi(s);
			assertTrue(CampoManovra.sterrato((int) Math.round(p[0]), (int) Math.round(p[1])), "off the earth at " + p[0] + "," + p[1]);
			if (!Double.isNaN(before)) {
				worst = Math.max(worst, (int) Math.abs(at[1] - before));
			}
			before = at[1];
		}
		assertTrue(worst == 1, "steps of " + worst);
		double[] a = Giri.sull_anello(0), b = Giri.sull_anello(Giri.anello() - 0.001);
		assertTrue(Math.hypot(a[0] - b[0], a[1] - b[1]) < 0.1, "the ring closes");
		assertTrue(InCampo.giri(LUNEDI + 1, 10) && !InCampo.giri(LUNEDI, 10) && !InCampo.giri(LUNEDI + 1, 13) && !InCampo.giri(LUNEDI + 5, 10));
	}

	/** Round the vehicle in the workshop, or before the shed of a yard, there is room for who looks after it; what one pours is judged by where one stops. */
	@Test
	void theWorkshop() {
		CampoManovra field = CampoManovra.di(Terrequiete.zona());
		for (Zona z : List.of(Terrequiete.zona(), ZoneMilitari.di("giannettino"), ZoneMilitari.di("deposito"))) {
			ZonaMilitare yard = ZonaMilitare.di(z);
			double[] at = Manutenzione.dove(z);
			double a = Math.toRadians(at[3]), fx = -Math.sin(a), fz = Math.cos(a);
			for (double[] d : Manutenzione.DOVE) {
				int x = (int) Math.floor(at[0] + fx * d[0] - fz * d[1]), zz = (int) Math.floor(at[2] + fz * d[0] + fx * d[1]);
				Column c = yard != null ? yard.plan(x, zz, new Column()) : field.plan(x, zz, new Column());
				assertTrue(c.solid(0) && !ingombra(c, 1), z.id() + ": one cannot stand at " + z.u(x, zz) + "," + z.v(x, zz) + " " + c.get(0) + " " + c.get(1));
			}
			for (long seed = 0; seed < 3; seed++) {
				VehicleType kind = Manutenzione.tipo(z, seed);
				if (yard != null) {
					sgombro(z.id(), z, at, lungo(kind), (x, zz) -> yard.plan(x, zz, new Column()));
				} else {
					sgombro(z.id(), z, at, lungo(kind), (x, zz) -> field.plan(x, zz, new Column()));
				}
			}
		}
		assertEquals(0, Manutenzione.livello(0));
		assertEquals(Barra.LARGA - 1, Manutenzione.livello(500), "it does not come back: one has poured too much");
		assertEquals(2, Barra.voto(Manutenzione.livello(Manutenzione.VERSA / 2)));
		assertEquals(0, Barra.voto(Manutenzione.livello(500)));
		assertEquals(2, Manutenzione.voto(8, 8));
		assertEquals(1, Manutenzione.voto(6, 12));
		assertEquals(0, Manutenzione.voto(4, 12));
	}

	/** Once a week, in the morning, by streets that are always the same: on the carriageway from the gate to the last houses, through no wall; somebody at each crossing, and children who wave. */
	@Test
	void theColumn() {
		CityRepository.Loaded city = CityRepository.get();
		Colonna c = Colonna.di(city);
		assertNotNull(c);
		for (long week = 0; week < 60; week++) {
			int days = 0;
			for (long day = week * 7; day < week * 7 + 7; day++) {
				if (Colonna.giorno(day)) {
					days++;
					assertTrue(CityCalendar.weekday(day) >= 1 && CityCalendar.weekday(day) <= 4, "by the week");
					assertFalse(CityCalendar.solemn(day) || CityCalendar.quiet(day) || CityCalendar.holiday(day));
				}
			}
			assertEquals(1, days, "one a week: week " + week % 4);
		}
		double off = 0;
		for (double w = 0; w < c.length(); w += 1) {
			double[] p = c.dove(w);
			int x = (int) Math.floor(p[0]), z = (int) Math.floor(p[1]);
			assertTrue(CityLocator.buildingAt(city, x, z) < 0, "through a wall at " + x + "," + z);
			if (w > c.cortile() && w < c.strade()) {
				double least = 99;
				for (int ri : city.index().roads(x - 12, z - 12, x + 12, z + 12)) {
					var r = city.data().roads().get(ri);
					if (r.kind().carriesCars()) {
						least = Math.min(least, r.line().distance(p[0] * 10, p[1] * 10) / 10 - r.widthDm() / 20.0);
					}
				}
				off = Math.max(off, least);
			}
			if (w > 4 && w < c.length() - 4) {
				assertTrue(Math.abs(Mth.wrapDegrees(c.yaw(w + 1) - c.yaw(w))) < 40, "it jerks at " + p[0] + "," + p[1] + " by " + Mth.wrapDegrees(c.yaw(w + 1) - c.yaw(w)));
			}
		}
		assertTrue(off < 1.5, "off the carriageway by " + off);
		double out = c.finisce();
		System.out.println(String.format(java.util.Locale.ROOT, "colonna: %.0f blocchi, dalle %s alle %s, %d vigili, %d che salutano", c.length(), CityCalendar.clock(ParcoMezzi.settimana().parte()), CityCalendar.clock(out), c.vigili().size(), c.salutano().size()));
		assertTrue(out > 13 && out < 16, "there by " + out);
		assertEquals(6, c.vigili().size());
		assertTrue(c.salutano().size() >= 25, c.salutano().size() + " wave");
		// between the first place and the last there is room for all of them in the yard and in the gate
		assertTrue(c.inizio() < c.cortile());
		Set<Long> feet = new HashSet<>();
		for (int[] s : c.salutano()) {
			assertTrue(feet.add((long) s[0] << 32 ^ s[1] & 0xffffffffL) && CityLocator.buildingAt(city, s[0], s[1]) < 0);
			assertTrue(Math.abs(CityTerrain.standY(s[0], s[1]) - CityTerrain.standY(c.punto(c.vicino(s[0], s[1], 0, c.length()), 0)[0], c.punto(c.vicino(s[0], s[1], 0, c.length()), 0)[1])) <= 1);
		}
		assertTrue(Colonna.lontano("giannettino", 0, dayOf(), 10) && !Colonna.lontano("giannettino", 3, dayOf(), 10) && !Colonna.lontano("birgi", 0, dayOf(), 10) && !Colonna.lontano("giannettino", 0, dayOf(), 7.5));
		assertEquals(0, InColonna.InCoda.giudica(12));
		assertEquals(-1, InColonna.InCoda.giudica(1));
		assertEquals(1, InColonna.InCoda.giudica(40));
		assertEquals(2, InColonna.InCoda.voto(80, 100));
		assertEquals(0, InColonna.InCoda.voto(10, 100));
		assertTrue(InColonna.AlPassaggio.guarda(100, 0, true) && !InColonna.AlPassaggio.guarda(100, 0, false) && InColonna.AlPassaggio.guarda(-80, 0, false));
	}

	private static long dayOf() {
		for (long day = 28; ; day++) {
			if (Colonna.giorno(day)) {
				return day;
			}
		}
	}

	/** On the open day the two that stand in the yard are where nothing and nobody is. */
	@Test
	void theOpenYard() {
		Zona z = ZoneMilitari.di(CasermeAperte.ZONA);
		ZonaMilitare yard = ZonaMilitare.di(z);
		for (double[] m : new double[][] {CasermeAperte.RUOTE, CasermeAperte.CINGOLI}) {
			sgombro("open day", z, CasermeAperte.mostra(m), 3.4, (x, zz) -> yard.plan(x, zz, new Column()));
			for (int[] t : CasermeAperte.TAPPE) {
				assertFalse(Math.abs(t[0] - m[0]) < 1.7 && Math.abs(t[1] - m[1]) < 3.6, "somebody inside at " + t[0] + "," + t[1]);
			}
		}
		assertFalse(Terrequiete.dentro(0, -10) || Terrequiete.dentro(60, 40) || Terrequiete.dentro(-20, 240));
		assertTrue(Terrequiete.dentro(0, 0) && Terrequiete.dentro(-50, 100));
		for (double[] uv : new double[][] {{0, 0}, {-30, 77}, {12.5, 3.25}}) {
			double x = Terrequiete.x(uv[0], uv[1]), zz = Terrequiete.z(uv[0], uv[1]);
			assertEquals(uv[0], Terrequiete.u(x, zz), 1e-9);
			assertEquals(uv[1], Terrequiete.v(x, zz), 1e-9);
		}
	}

	private static void chiavi(Component c, Set<String> out) {
		if (c.getContents() instanceof TranslatableContents t) {
			out.add(t.getKey());
			for (Object a : t.getArgs()) {
				if (a instanceof Component inner) {
					chiavi(inner, out);
				}
			}
		}
		c.getSiblings().forEach(s -> chiavi(s, out));
	}

	/** The sheet of the shed, for who has just come and for who knows everything; every word of it exists in the three languages. */
	@Test
	void theSheet() throws Exception {
		Map<String, Pagina> all = new LinkedHashMap<>();
		all.put("nuovo", PaginaCampo.prima(new PaginaCampo.Stato(LUNEDI, 9, 0, 0, 2, false, Set.of(), null, -1, false, LUNEDI + 1, false)));
		all.put("caporale", PaginaCampo.prima(new PaginaCampo.Stato(LUNEDI, 9, 1, 0, 2, false, Set.of("camion"), null, -1, false, LUNEDI + 1, false)));
		all.put("esperto", PaginaCampo.prima(new PaginaCampo.Stato(LUNEDI, 9, 3, 3, 0, false, Set.of(), null, -1, false, LUNEDI + 1, false)));
		all.put("fuori", PaginaCampo.prima(new PaginaCampo.Stato(LUNEDI, 9, 3, 3, 0, false, Set.of("ruote"), "ruote", 3_000, false, LUNEDI + 1, false)));
		all.put("notte", PaginaCampo.prima(new PaginaCampo.Stato(LUNEDI, 22, 3, 3, 0, false, Set.of(), null, -1, false, LUNEDI + 1, false)));
		all.put("occupato", PaginaCampo.prima(new PaginaCampo.Stato(LUNEDI, 9, 3, 3, 1, true, Set.of(), null, -1, false, LUNEDI + 1, false)));
		PagineScritte.scrive("campo_manovra", all);
		Set<String> keys = new HashSet<>();
		all.values().forEach(p -> p.voci().forEach(v -> chiavi(v.testo(), keys)));
		for (String lang : List.of("it_it", "en_us", "scn_it")) {
			JsonObject words = JsonParser.parseReader(new InputStreamReader(Files.newInputStream(Path.of("src/features/forze/main/lang/" + lang + ".json")), StandardCharsets.UTF_8)).getAsJsonObject();
			for (String k : keys) {
				assertTrue(words.has(k), lang + ": " + k);
			}
			for (Mezzo m : ParcoMezzi.parco()) {
				assertTrue(words.has(PaginaCampo.K + "mezzo." + m.id()));
			}
		}
		assertTrue(all.get("nuovo").voci().stream().anyMatch(v -> v.azione().equals("campo:prendi_camion")) && all.get("nuovo").voci().stream().noneMatch(v -> v.azione().startsWith("campo:prova")));
		assertTrue(all.get("caporale").voci().stream().anyMatch(v -> v.azione().equals("campo:prova_ruote")) && all.get("caporale").voci().stream().noneMatch(v -> v.azione().equals("campo:prendi_camion")));
		assertNull(ParcoMezzi.di("carrozza"));
	}
}
