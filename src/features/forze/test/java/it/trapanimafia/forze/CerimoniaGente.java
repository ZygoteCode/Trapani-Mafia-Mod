package it.trapanimafia.forze;

import com.google.gson.Gson;
import it.trapanimafia.core.CityWeather;
import it.trapanimafia.justice.PatrolDirector;
import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.provincia.Allagamenti;
import it.trapanimafia.provincia.Allagamenti.Pozza;
import it.trapanimafia.residents.model.Abito;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.city.ZoneMilitari;
import it.trapanimafia.world.city.ZoneMilitari.Zona;
import it.trapanimafia.world.gen.monument.CampoManovra;
import it.trapanimafia.world.live.SetUps;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Who is at a ceremony, runs in the band or visits the open yard at an hour, for the pictures without the game: TRAPANI_CERIMONIA="piazza", "fanfara" or "aperta" in GenteAnteprimaTest. */
public final class CerimoniaGente {
	/** Somebody: where, the way they look in degrees, what they wear, have and do, and between which ages they are. */
	public record Uno(double x, double y, double z, double yaw, Abito abito, Accessorio testa, Accessorio destra, Accessorio sinistra, Gesto gesto, int da, int a, boolean corre) {
	}

	private CerimoniaGente() {
	}

	/** What is put up on a day, for CityPreviewTest. */
	public static List<SetUps.SetUp> cose(long day) {
		List<SetUps.SetUp> out = new ArrayList<>(InPiazza.cose(day));
		out.addAll(CasermeAperte.cose(day));
		out.addAll(Civili.cose(day));
		out.addAll(ProtezioneCivile.cose(day));
		out.addAll(Cancelli.cose(day));
		String asked = System.getenv("TRAPANI_CERIMONIA");
		for (String what : asked == null ? new String[0] : asked.split(";")) {
			if (what.startsWith("pioggia@")) {
				Pozza p = pozza(what, day);
				out.addAll(Pioggia.cose(day, Math.floorDiv(p.x(), 128) * 128, Math.floorDiv(p.z(), 128) * 128, 128));
			}
			if (what.startsWith("lumini@")) {
				String[] at = what.substring(7).split(",");
				out.addAll(Pioggia.cose(day, Math.floorDiv(Integer.parseInt(at[0]), 128) * 128, Math.floorDiv(Integer.parseInt(at[1]), 128) * 128, 128));
			}
			if (what.startsWith("residuato@")) {
				out.addAll(Residuato.cose(CityRepository.get(), sgombero(what, day)));
			}
			if (what.equals("poligono")) {
				out.addAll(LineaDiTiro.cose(java.util.Set.of("1/1", "0/0")));
			}
			if (what.equals("vernice")) {
				out.removeIf(s -> s.id().equals("vernice/tavola/1") || s.id().equals("vernice/tavola/2"));
				List<SetUps.SetUp> field = new ArrayList<>(AllaVernice.campo());
				field.removeIf(s -> s.id().equals("vernice/tavola/1") || s.id().equals("vernice/tavola/2"));
				out.addAll(field);
				out.add(AllaVernice.dipinta(1));
				out.add(AllaVernice.dipinta(2));
			}
			if (what.equals("corso")) {
				out.add(Corsi.simulatore());
			}
			if (what.startsWith("ventomuto")) {
				out.addAll(Esercitazione.cose(day));
			}
			if (what.equals("lungomare")) {
				out.addAll(GiornataAria.cose(CityRepository.get()));
			}
		}
		if ("giuramento".equals(System.getenv("TRAPANI_CERIMONIA"))) {
			Zona z = ZoneMilitari.di(CasermeAperte.ZONA);
			out.addAll(Giuramento.cose(z, CityTerrain.standY(z.varco()[0], z.varco()[1])));
		}
		return out;
	}

	private static Pozza pozza(String what, long day) {
		String[] at = what.substring(8).split(",");
		Allagamenti.attesa = true;
		return Allagamenti.oggi(Integer.parseInt(at[0]), Integer.parseInt(at[1]), day);
	}

	private static Residuato.Sgombero sgombero(String what, long day) {
		int[] at = Residuato.regole().cantieri().get(Integer.parseInt(what.substring(10)));
		return new Residuato.Sgombero(day, at[0], at[1]);
	}

	/**
	 * What the team of the day of the air has drawn by a moment, for who looks from a place: "aria@ticks,x,y,z,name" writes build/anteprime-gente/name-aria.json, with the smoke as cloth and the aeroplanes that fly level.
	 */
	private static List<Uno> aria(String what) {
		String[] v = what.substring(5).split(",");
		double t = Double.parseDouble(v[0]);
		double[] eye = {Double.parseDouble(v[1]), 0, Double.parseDouble(v[3])};
		eye[1] = v[2].equals("s") ? CityTerrain.standY((int) Math.floor(eye[0]), (int) Math.floor(eye[2])) + 1.7 : Double.parseDouble(v[2]);
		System.out.println("ARIA " + v[4] + " eye " + eye[0] + " " + eye[1] + " " + eye[2]);
		List<Object> all = new ArrayList<>(), faces = new ArrayList<>();
		for (int k = 0; k < Acrobazia.AEREI; k++) {
			double[] before = null;
			for (double at = Math.floor(t); at > Math.max(0, t - 480); at -= 4) {
				int colour = Acrobazia.fumo(k, at);
				Acrobazia.Punto p = colour < 0 ? null : Acrobazia.punto(k, at);
				if (p == null || Acrobazia.figura(at) != Acrobazia.figura(at + 4)) {
					before = null;
					continue;
				}
				double[] w = GiornataAria.mondo(p.u(), p.v()), here = {w[0], 62.9 + p.h(), w[1]};
				double age = t - at, wide = 1 + 6.5 * (1 - Math.exp(-age / 260));
				if (before != null) { // drawn nearer and as much smaller, as the screen does: so the haze does not take the colours
					double[] a = {here[0] - before[0], here[1] - before[1], here[2] - before[2]}, l = {here[0] - eye[0], here[1] - eye[1], here[2] - eye[2]};
					double far = Math.sqrt(l[0] * l[0] + l[1] * l[1] + l[2] * l[2]), small = Math.min(1, 90 / far);
					double[] n = {a[1] * l[2] - a[2] * l[1], a[2] * l[0] - a[0] * l[2], a[0] * l[1] - a[1] * l[0]};
					double len = Math.max(1e-6, Math.sqrt(n[0] * n[0] + n[1] * n[1] + n[2] * n[2])), alpha = 0.88 * Math.pow(1 - age / 480, 1.15);
					double[][] four = new double[4][3];
					for (int m = 0; m < 3; m++) {
						double side = n[m] / len * wide, from = before[m] - a[m] * 0.12, to = here[m] + a[m] * 0.12;
						four[0][m] = eye[m] + (from + side - eye[m]) * small;
						four[1][m] = eye[m] + (to + side - eye[m]) * small;
						four[2][m] = eye[m] + (to - side - eye[m]) * small;
						four[3][m] = eye[m] + (from - side - eye[m]) * small;
					}
					int[] sky = {0x9C, 0xC2, 0xEC}, ink = {colour >> 16 & 255, colour >> 8 & 255, colour & 255};
					faces.add(List.of(four, String.format("#%02x%02x%02x", (int) (sky[0] + (ink[0] - sky[0]) * alpha), (int) (sky[1] + (ink[1] - sky[1]) * alpha), (int) (sky[2] + (ink[2] - sky[2]) * alpha))));
				}
				before = here;
			}
			Acrobazia.Punto p = Acrobazia.punto(k, t);
			double[][] way = Acrobazia.assetto(k, t);
			if (p != null && way != null && Acrobazia.visibile(k, t) > 0.3) {
				double[] w = GiornataAria.mondo(p.u(), p.v()), o = GiornataAria.mondo(0, 0), d = GiornataAria.mondo(way[0][0], way[0][2]);
				all.add(Map.of("model", "mezzi/caccia", "texture", "caccia_1", "at", new double[] {w[0], 62.9 + p.h(), w[1]}, "yaw", Math.toDegrees(Math.atan2(-(d[0] - o[0]), d[1] - o[1])), "hide", List.of("carrello")));
			}
		}
		all.add(Map.of("at", new double[] {eye[0], 200, eye[2]}, "drappo", faces));
		try {
			Path out = Path.of("build", "anteprime-gente", v[4] + "-aria.json");
			Files.createDirectories(out.getParent());
			Files.writeString(out, new Gson().toJson(all));
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
		return List.of();
	}

	/** The quay of the coast guard with the launch back: "molo@0" (which case, as in GuardiaCostiera.Caso). */
	private static List<Uno> molo(String what) {
		int which = Integer.parseInt(what.substring(5));
		List<Uno> out = new ArrayList<>();
		for (int k = 0; k < 2; k++) {
			int[] at = InMare.banchina(k == 0 ? 5 : -3, 1.6);
			out.add(new Uno(at[0] + 0.5, CityTerrain.standY(at[0], at[1]), at[1] + 0.5, k == 0 ? 0 : 90, Abito.GUARDIA_COSTIERA, null, null, null, k == 0 ? Gesto.MANI_DIETRO : Gesto.CHIACCHIERA, 26, 45, false));
		}
		for (int k = 0; k < 3 && which == 0; k++) {
			int[] at = InMare.banchina(-6 - 1.6 * k, 1.4 + k % 2);
			out.add(new Uno(at[0] + 0.5, CityTerrain.standY(at[0], at[1]), at[1] + 0.5, k == 0 ? -90 : 180, null, null, null, null, k == 0 ? Gesto.CHIACCHIERA : null, k == 2 ? 8 : 26, k == 2 ? 13 : 48, false));
		}
		GuardiaCostiera.Stato s = new GuardiaCostiera.Stato(which, 3, 100_000, 100_400);
		double t = GuardiaCostiera.tempi(s)[3] + 20;
		var boat = GuardiaCostiera.barca(s, t);
		double[] who = GuardiaCostiera.chi(s, t);
		List<Object> all = new ArrayList<>(List.of(Map.of("model", "mezzi/motovedetta", "texture", "motovedetta_0", "at", new double[] {boat.x(), 62.89, boat.z()}, "yaw", boat.yaw())));
		if (who != null) {
			String mesh = s.quale().mesh;
			all.add(Map.of("model", "mezzi/" + mesh, "texture", mesh + "_0", "at", new double[] {who[0], 62.89, who[1]}, "yaw", who[2]));
		}
		try {
			Path file = Path.of("build", "anteprime-gente", "molo-barche.json");
			Files.createDirectories(file.getParent());
			Files.writeString(file, new Gson().toJson(all));
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
		System.out.printf("MOLO boat %.1f %.1f yaw %.0f%n", boat.x(), boat.z(), boat.yaw());
		return out;
	}

	/** The crew, who looks round aboard, the queue on the quay. */
	private static List<Uno> nave() {
		List<Uno> out = new ArrayList<>();
		for (VisitaNave.Marinaio m : VisitaNave.EQUIPAGGIO) {
			var at = Bordo.piedi(m.destra(), m.avanti(), m.h());
			out.add(new Uno(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, yaw(Bordo.verso(m.verso())), m.id().equals("cuoco") ? Abito.CUOCO : Abito.MARINAIO, null, null, null, m.gesto(), m.da(), m.a(), false));
		}
		for (int k = 0; k < VisitaNave.CODA; k++) {
			double[] at = VisitaNave.coda(k);
			int x = (int) Math.floor(at[0]), z = (int) Math.floor(at[1]);
			out.add(new Uno(x + 0.5, CityTerrain.standY(x, z), z + 0.5, yaw(Bordo.verso(k < 5 ? 0 : 2)), null, null, null, null, k % 4 == 1 ? Gesto.CHIACCHIERA : k % 4 == 3 ? Gesto.INDICA : null, k % 3 == 0 ? 6 : 26, k % 3 == 0 ? 12 : 78, false));
		}
		for (int k = 0; k < VisitaNave.PASSEGGIO.length; k += 2) {
			double[] p = VisitaNave.PASSEGGIO[k];
			var at = Bordo.piedi(p[0], p[1], (int) p[2]);
			out.add(new Uno(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, k * 53 % 360, null, null, null, null, k % 3 == 0 ? Gesto.INDICA : null, k % 4 == 0 ? 6 : 26, k % 4 == 0 ? 12 : 78, false));
		}
		double[] g = Bordo.passerella(), foot = Bordo.punto(g[2] - 1, g[0] + 1.6);
		out.add(new Uno(foot[0], CityTerrain.standY((int) Math.floor(foot[0]), (int) Math.floor(foot[1])), foot[1], yaw(Bordo.verso(3)), Abito.MARINAIO, null, Accessorio.TACCUINO, null, null, 32, 50, false));
		return out;
	}

	/** Those along the wall of the seafront, looking up. */
	private static List<Uno> lungomare() {
		List<Uno> out = new ArrayList<>();
		CityRepository.Loaded city = CityRepository.get();
		int n = 0;
		double sea = yaw(GiornataAria.verso());
		for (int[] at : GiornataAria.posti(city)) {
			int k = n++;
			out.add(new Uno(at[0] + 0.5, CityTerrain.standY(at[0], at[1]), at[1] + 0.5, sea + (k * 37 % 50 - 25), null, null, null, null, k % 4 == 0 ? Gesto.INDICA : k % 4 == 2 ? Gesto.FOTOGRAFA : null, k % 5 == 3 ? 6 : 20, k % 5 == 3 ? 12 : 80, false));
		}
		for (int k = 0; k < 26; k++) {
			double[] at = GiornataAria.mondo((k * 47 % 170) - 85, 7 - k % 5);
			int x = (int) Math.floor(at[0]), z = (int) Math.floor(at[1]);
			out.add(new Uno(x + 0.5, CityTerrain.standY(x, z), z + 0.5, sea + (k * 53 % 80 - 40), null, null, null, null, k % 6 == 0 ? Gesto.INDICA : null, k % 6 == 3 ? 6 : 18, k % 6 == 3 ? 12 : 82, false));
		}
		return out;
	}

	private static final List<String> FASI = List.of("cinghia_dx_1", "cinghia_dx_2", "cinghia_dx_3", "cinghia_sx_1", "cinghia_sx_2", "cinghia_sx_3");

	/** One of the vehicles for the pictures: with its driver or without, one of the four drawings of its tracks. */
	private static Map<String, Object> mezzo(it.trapanimafia.vehicles.VehicleType kind, int livery, double x, double y, double z, double yaw, double nose, boolean driven) {
		List<String> hide = new ArrayList<>(kind.cingoli() ? FASI : List.of());
		if (!driven) {
			hide.add("driver");
		}
		return Map.of("model", "mezzi/" + kind.id(), "texture", kind.id() + "_" + livery, "at", new double[] {x, y, z}, "yaw", yaw, "hide", hide, "turn", Map.of("body", new double[] {nose, 0, 0}));
	}

	private static void mezzi(String name, List<Object> all) {
		try {
			Path file = Path.of("build", "anteprime-gente", name + "-mezzi.json");
			Files.createDirectories(file.getParent());
			Files.writeString(file, new Gson().toJson(all));
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	/** The column when its first one is so far along: "colonna@850". The vehicles go in colonna-mezzi.json. */
	private static List<Uno> colonna(String what) {
		double head = Double.parseDouble(what.substring(8));
		Colonna c = Colonna.di(CityRepository.get());
		var week = ParcoMezzi.settimana();
		List<Object> all = new ArrayList<>();
		for (int k = 0; k < week.mezzi().size(); k++) {
			double w = head - week.distanza() * k;
			double[] at = c.dove(w);
			all.add(mezzo(week.mezzi().get(k).tipo(), week.mezzi().get(k).livrea(), at[0], CityTerrain.streetStandY(at[0], at[1]) - 0.125, at[1], c.yaw(w), 0, true));
			System.out.printf("COLONNA %d: %.1f %.1f yaw %.0f%n", k, at[0], at[1], c.yaw(w));
		}
		mezzi("colonna", all);
		List<Uno> out = new ArrayList<>();
		for (double[] v : c.vigili()) {
			if (Math.abs(v[2] - head) < 70) {
				double[] mid = c.punto(v[2], 0);
				out.add(new Uno(v[0] + 0.5, CityTerrain.standY((int) v[0], (int) v[1]), v[1] + 0.5, Math.toDegrees(Math.atan2(-(mid[0] - v[0]), mid[1] - v[1])), Abito.VIGILE, Accessorio.BERRETTO_VIGILE, Accessorio.PALETTA_VIGILE, null, Gesto.ALT, 28, 55, false));
				System.out.printf("VIGILE %.0f %.0f all'incrocio %.1f %.1f%n", v[0], v[1], mid[0], mid[1]);
			}
		}
		int n = 0;
		for (int[] s : c.salutano()) {
			int k = n++;
			double w = c.vicino(s[0], s[1], 0, c.length());
			if (Math.abs(w - head) < 60) {
				double[] mid = c.punto(w + 6, 0);
				out.add(new Uno(s[0] + 0.5, CityTerrain.standY(s[0], s[1]), s[1] + 0.5, Math.toDegrees(Math.atan2(-(mid[0] - s[0]), mid[1] - s[1])), null, null, null, null, k % 5 == 0 ? Gesto.APPLAUDE : Gesto.AGITA, k % 5 == 0 ? 30 : 6, k % 5 == 0 ? 60 : 11, false));
			}
		}
		return out;
	}

	/** The training ground on a morning: who works there, what stands in the bays, the two that go round, one over the pit. The vehicles go in terrequiete-mezzi.json. */
	private static List<Uno> terrequiete() {
		List<Object> all = new ArrayList<>();
		for (ParcoMezzi.Mezzo m : ParcoMezzi.parco()) {
			if (!m.id().equals("ruote") && !m.id().equals("cingoli")) {
				double[] at = ParcoMezzi.posto(m);
				all.add(mezzo(m.tipo(), m.livrea(), at[0], at[1], at[2], at[3], 0, false));
			}
		}
		double[] a = Giri.anello(30), p = Giri.sui_dossi(23), b = Giri.dossi(23);
		all.add(mezzo(ParcoMezzi.di("ruote").tipo(), 3, a[0], a[1], a[2], a[3], 0, true));
		double ahead = Terrequiete.suolo(p[0] + p[2] * 2.1, p[1] + p[3] * 2.1), behind = Terrequiete.suolo(p[0] - p[2] * 2.1, p[1] - p[3] * 2.1);
		all.add(mezzo(ParcoMezzi.di("cingoli").tipo(), 0, b[0], (ahead + behind) / 2, b[2], b[3], Math.toDegrees(Math.atan2(ahead - behind, 4.2)), true));
		double[] pit = Manutenzione.dove(Terrequiete.zona());
		all.add(mezzo(it.trapanimafia.vehicles.VehicleType.BLINDATO, 1, pit[0], pit[1], pit[2], pit[3], 0, false));
		mezzi("terrequiete", all);
		System.out.printf("ANELLO %.1f %.1f %.0f DOSSI %.1f %.1f %.1f %.0f OFFICINA %.1f %.1f%n", a[0], a[2], a[3], b[0], b[1], b[2], b[3], pit[0], pit[2]);
		List<Uno> out = new ArrayList<>();
		double y = Terrequiete.livello();
		for (Object[] w : new Object[][] {{-15.0, 21.0, 0, Gesto.MANI_DIETRO}, {-44.0, 49.0, 0, null}, {13.0, 19.0, 0, Gesto.BRACCIA_CONSERTE}, {-78.0, 15.0, 3, Gesto.LAVORA_AL_BANCO}, {-70.4, 19.8, 2, Gesto.INDICA}}) {
			double u = (double) w[0], v = (double) w[1];
			boolean shop = u < -62;
			out.add(new Uno(Terrequiete.x(u, v), y, Terrequiete.z(u, v), yaw(Terrequiete.zona().way((int) w[2])), shop && v < 16 ? Abito.MECCANICO : Abito.MIMETICA, Accessorio.BERRETTO_MIMETICO, u == -44.0 ? Accessorio.TACCUINO : null, null, (Gesto) w[3], 26, 50, false));
		}
		drappo("terrequiete", Terrequiete.zona().x(0, 30), y, Terrequiete.zona().z(0, 30), 1);
		return out;
	}

	/** The two ranges in use: three of the regiment at the first benches, who plays at the fifth, who runs it, the red flag; the tracked one on its place, the turret to a silhouette. In poligono-mezzi.json and poligono-bandiera.json. */
	private static List<Uno> poligono() {
		List<Uno> out = new ArrayList<>();
		double y = Terrequiete.livello();
		for (int lane : new int[] {0, 1, 2, 4}) {
			double[] p = Tiro.posto(lane), c = Tiro.centro(lane, lane == 4);
			out.add(new Uno(Terrequiete.x(p[0], p[1]), y, Terrequiete.z(p[0], p[1]), Terrequiete.yaw(c[0] - p[0], c[1] - p[1]), lane == 4 ? null : Abito.MIMETICA, Accessorio.CUFFIE_ANTIRUMORE, Accessorio.FUCILE_SCUOLA, null, Gesto.MIRA, 20, 34, false));
		}
		out.add(new Uno(Terrequiete.x(26, 56), y, Terrequiete.z(26, 56), yaw(Terrequiete.zona().way(0)), Abito.MIMETICA, Accessorio.BERRETTO_MIMETICO, Accessorio.TACCUINO, null, null, 36, 54, false));
		out.add(new Uno(Terrequiete.x(20, 55), y, Terrequiete.z(20, 55), yaw(Terrequiete.zona().way(0)), Abito.MIMETICA, Accessorio.BERRETTO_MIMETICO, null, null, Gesto.BRACCIA_CONSERTE, 20, 34, false));
		Bersagli.Bersaglio b = Bersagli.di(1).get(3);
		double u = CampoManovra.PIAZZOLE[1], v = 141.5, du = b.mezzo() - u, dv = b.v() - v;
		java.util.Map<String, Object> one = new java.util.HashMap<>(mezzo(it.trapanimafia.vehicles.VehicleType.CINGOLATO, 0, Terrequiete.x(u, v), y, Terrequiete.z(u, v), Terrequiete.yaw(0, 1), 0, true));
		one.put("turn", Map.of("torre", new double[] {0, Math.toDegrees(Math.atan2(du, dv)), 0}, "canna", new double[] {-Bersagli.alzo(Math.hypot(du, dv)), 0, 0}));
		mezzi("poligono", List.of(one));
		System.out.printf("PIAZZOLA %.1f %.1f bersaglio %.1f %.1f, giro %.1f alzo %.1f%n", Terrequiete.x(u, v), Terrequiete.z(u, v), Terrequiete.x(b.mezzo(), b.v()), Terrequiete.z(b.mezzo(), b.v()), Math.toDegrees(Math.atan2(du, dv)), Bersagli.alzo(Math.hypot(du, dv)));
		MiraProva.main(new String[0]);
		drappo("poligono", Terrequiete.zona().x(CampoManovra.BANDIERA_U, CampoManovra.BANDIERA_V), y, Terrequiete.zona().z(CampoManovra.BANDIERA_U, CampoManovra.BANDIERA_V), 1, Drappo.ROSSA);
		return out;
	}

	/** The exercise with paint (phase 29 [AR-39]): the three of the other squad, one of them already caught; the friend, who runs it; who plays, behind the boards in the middle of the field. */
	private static List<Uno> vernice() {
		List<Uno> out = new ArrayList<>();
		double y = Terrequiete.livello();
		double[] me = {24, 78.8};
		for (int k = 0; k < Vernice.ALTRI.length; k++) {
			int[] a = Vernice.ALTRI[k];
			out.add(new Uno(Terrequiete.x(a[0], a[1]), y, Terrequiete.z(a[0], a[1]), Terrequiete.yaw(me[0] - a[0], me[1] - a[1]), k == 0 ? Abito.ESERCITAZIONE_MACCHIATA : Abito.ESERCITAZIONE, Accessorio.ELMETTO_ESERCITAZIONE, Accessorio.MARCATORE_VERNICE, null, k == 0 ? Gesto.BRACCIA_CONSERTE : Gesto.MIRA, 19, 34, false));
		}
		out.add(new Uno(Terrequiete.x(Vernice.COMPAGNO[0], Vernice.COMPAGNO[1]), y, Terrequiete.z(Vernice.COMPAGNO[0], Vernice.COMPAGNO[1]), yaw(Terrequiete.zona().way(0)), Abito.ESERCITAZIONE_ARANCIO, Accessorio.ELMETTO_ESERCITAZIONE, Accessorio.MARCATORE_VERNICE, null, Gesto.MIRA, 19, 34, false));
		out.add(new Uno(Terrequiete.x(me[0], me[1]), y, Terrequiete.z(me[0], me[1]), Terrequiete.yaw(0.5, 1), Abito.ESERCITAZIONE_ARANCIO, Accessorio.ELMETTO_ESERCITAZIONE, Accessorio.MARCATORE_VERNICE, null, Gesto.MIRA, 20, 34, false));
		out.add(new Uno(Terrequiete.x(15, 65), y, Terrequiete.z(15, 65), yaw(Terrequiete.zona().way(0)), Abito.MIMETICA, Accessorio.BERRETTO_MIMETICO, Accessorio.TACCUINO, null, null, 36, 54, false));
		return out;
	}

	/** The pit (phase 29 [AR-38]): who throws, who waits. */
	private static List<Uno> lancio() {
		double y = Terrequiete.livello(), u = CampoManovra.LANCIO_U, v = CampoManovra.LANCIO_V;
		return List.of(new Uno(Terrequiete.x(u, v), y, Terrequiete.z(u, v), yaw(Terrequiete.zona().way(0)), Abito.MIMETICA, Accessorio.ELMETTO_ESERCITAZIONE, Accessorio.SIMULACRO_LANCIO, null, Gesto.INDICA, 19, 30, false),
				new Uno(Terrequiete.x(u + 3, v - 1), y, Terrequiete.z(u + 3, v - 1), yaw(Terrequiete.zona().way(0)), Abito.MIMETICA, Accessorio.BERRETTO_MIMETICO, null, null, Gesto.BRACCIA_CONSERTE, 19, 30, false));
	}

	/** The exercise at an hour of one of its days: who is at the gate, at the table, at the tents, on the terrace; the tractors, the station and the model aeroplane in ventomuto-mezzi.json. */
	private static List<Uno> ventomuto(long day, double hour) {
		List<Uno> out = new ArrayList<>();
		double y = Terrequiete.livello();
		List<Object> all = new ArrayList<>();
		for (it.trapanimafia.vehicles.Soste.Sosta s : Esercitazione.mezzi(day)) {
			if (hour >= s.from() && hour < s.to()) {
				all.add(mezzo(s.kind(), s.colour(), s.x(), s.y(), s.z(), s.yaw(), 0, false));
			}
		}
		for (Esercitazione.Chi c : Esercitazione.chi(day, hour)) {
			out.add(new Uno(c.x() + 0.5, c.y(), c.z() + 0.5, yaw(c.way()), c.abito(), c.testa(), c.mano(), null, c.gesto(), c.da(), c.a(), false));
		}
		double high = Ventomuto.vola(day, hour);
		if (high > 0) {
			double[] p = Inseguimento.posto(), at = Aeromodello.dove(740, high);
			double dx = at[0] - p[0], dy = at[1] - p[1] - Inseguimento.ASSE, dz = at[2] - p[2], turn = Math.toDegrees(Math.atan2(-dx, dz)) - p[3], rise = Math.toDegrees(Math.atan2(dy, Math.hypot(dx, dz)));
			all.add(Map.of("model", "mezzi/stazione", "texture", "stazione_0", "at", new double[] {p[0], p[1], p[2]}, "yaw", p[3], "turn", Map.of("torre", new double[] {0, turn, 0}, "tubo", new double[] {-rise, 0, 0})));
			all.add(Map.of("model", "mezzi/aeromodello", "texture", "aeromodello_0", "at", new double[] {at[0], at[1], at[2]}, "yaw", at[3], "turn", Map.of("body", new double[] {-at[4], 0, at[5]})));
			System.out.printf(java.util.Locale.ROOT, "STAZIONE %.2f %.2f %.2f giro %.1f alzo %.1f aereo %.1f %.1f %.1f%n", p[0], p[1], p[2], turn, rise, at[0], at[1], at[2]);
		}
		mezzi("ventomuto", all);
		return out;
	}

	/** One of the police and two of the regiment on their street, and somebody who has stopped them: "ronda@centro,3" (the place, and how far along the way). */
	private static List<Uno> ronda(String what) {
		String[] v = what.substring(6).split(",");
		StradeSicure.Luogo l = StradeSicure.luoghi().stream().filter(o -> o.id().equals(v[0])).findFirst().orElseThrow();
		int[] at = l.centro();
		List<double[]> way = PatrolDirector.giro(CityRepository.at(at[0], at[1]), at[0], at[1]);
		int k = Math.min(way.size() - 2, Integer.parseInt(v[1]));
		double[] a = way.get(k), b = way.get(k + 1);
		double part = v.length > 2 ? Double.parseDouble(v[2]) : 0.5, len = Math.hypot(b[0] - a[0], b[1] - a[1]), ux = (b[0] - a[0]) / len, uz = (b[1] - a[1]) / len, x = a[0] + (b[0] - a[0]) * part, z = a[1] + (b[1] - a[1]) * part;
		double y = CityTerrain.streetStandY((int) Math.floor(x), (int) Math.floor(z)), yaw = Math.toDegrees(Math.atan2(-ux, uz));
		System.out.printf("RONDA %s: %.1f %.1f %.1f yaw %.0f, %d points%n", v[0], x, y, z, yaw, way.size());
		List<Uno> out = new ArrayList<>();
		out.add(new Uno(x, y, z, yaw, Abito.VIGILE, null, null, null, Gesto.CHIACCHIERA, 30, 55, false));
		out.add(new Uno(x - ux * 1.5 - uz * 0.9, y, z - uz * 1.5 + ux * 0.9, yaw, Abito.MIMETICA, Accessorio.BERRETTO_MIMETICO, null, null, Gesto.MANI_DIETRO, 20, 35, false));
		out.add(new Uno(x - ux * 1.7 + uz * 0.7, y, z - uz * 1.7 - ux * 0.7, yaw, Abito.MIMETICA, Accessorio.BERRETTO_MIMETICO, null, null, Gesto.MANI_DIETRO, 20, 35, false));
		out.add(new Uno(x + ux * 1.9, y, z + uz * 1.9, yaw + 180, null, null, null, null, Gesto.INDICA, 25, 60, false));
		return out;
	}

	/** In a street with water: who passes the bags, who sees to the pump. */
	private static List<Uno> pioggia(String what, long day) {
		Pozza p = pozza(what, day);
		CityRepository.Loaded city = CityRepository.at(p.x(), p.z());
		List<Uno> out = new ArrayList<>();
		System.out.printf("POZZA %d %d half %.1f along %.2f %.2f end %.1f%n", p.x(), p.z(), p.half(), p.ux(), p.uz(), Allagamenti.fin(day));
		for (int k = 0; k < 4; k++) {
			int[] at = Pioggia.catena(city, p, day, k);
			out.add(new Uno(at[0] + 0.5, CityTerrain.streetStandY(at[0], at[1]), at[1] + 0.5, Math.toDegrees(Math.atan2(p.ux(), -p.uz())), Abito.MIMETICA, Accessorio.BERRETTO_MIMETICO, k == 0 ? Accessorio.BADILE : null, null, k == 0 ? Gesto.SPALA : Gesto.PORTA, 20, 40, false));
		}
		int[] at = Pioggia.pompiere(p, day);
		out.add(new Uno(at[0] + 0.5, CityTerrain.streetStandY(at[0], at[1]), at[1] + 0.5, Math.toDegrees(Math.atan2(-p.ux(), p.uz())), Abito.PROTEZIONE_CIVILE, Accessorio.CAPPELLINO_BLU, null, null, Gesto.CHIACCHIERA, 25, 60, false));
		int[] lorry = p.cell(Allagamenti.fin(day) + 16, 0);
		double[] park = it.trapanimafia.provincia.pompieri.Posto.accosto(city, lorry[0], lorry[1], 24, 40);
		System.out.println("CAMION " + (park == null ? "none" : park[0] + " " + park[1] + " " + park[2]));
		int[] pump = Pioggia.pompa(p, day);
		System.out.println("POMPA " + pump[0] + " " + pump[1]);
		return out;
	}

	/** Those who wait before the churches on the Sunday of the relic, and who is at the barriers. */
	private static List<Uno> residuato(String what, long day) {
		CityRepository.Loaded city = CityRepository.get();
		Residuato.Sgombero s = sgombero(what, day);
		List<Uno> out = new ArrayList<>();
		int n = 0;
		for (Residuato.Varco v : Residuato.varchi(city, s)) {
			int x = (int) Math.floor(v.x() + v.ux() * 1.8 + v.uz() * 1.2), z = (int) Math.floor(v.z() + v.uz() * 1.8 - v.ux() * 1.2), k = n++;
			System.out.printf("VARCO %d %.0f %.0f out %.2f %.2f half %.1f%n", k, v.x(), v.z(), v.ux(), v.uz(), v.half());
			out.add(new Uno(x + 0.5, CityTerrain.streetStandY(x, z), z + 0.5, yaw(Residuato.verso(v.ux(), v.uz())), k % 3 == 0 ? Abito.VIGILE : k % 3 == 1 ? Abito.MIMETICA : Abito.PROTEZIONE_CIVILE, k % 3 == 1 ? Accessorio.BERRETTO_MIMETICO : null, null, null, Gesto.MANI_DIETRO, 25, 45, false));
		}
		for (Residuato.Attesa a : Residuato.attese(city, s)) {
			int y = CityTerrain.standY(a.x(), a.z());
			System.out.println("ATTESA " + a);
			for (int k = 0; k < Residuato.SEDIE; k++) {
				int[] at = a.sedia(k);
				out.add(new Uno(at[0] + 0.5, y, at[1] + 0.5, yaw(a.way()), null, null, null, null, k % 3 == 0 ? Gesto.CHIACCHIERA : null, k % 5 != 2 ? 60 : 6, k % 5 != 2 ? 88 : 13, false));
			}
			for (int k = 0; k < 2; k++) {
				out.add(new Uno(a.x(-k, 4) + 0.5, y, a.z(-k, 4) + 0.5, yaw(a.way() + 2 & 3), Abito.PROTEZIONE_CIVILE, null, null, null, null, 25, 60, false));
			}
			for (int k = 0; k < 8; k++) { // who stands about
				int x = a.x((k * 5) % 11 - 5, 1 + (k * 3) % 6), z = a.z((k * 5) % 11 - 5, 1 + (k * 3) % 6);
				out.add(new Uno(x + 0.5, y, z + 0.5, k * 67 % 360, null, null, null, null, k % 2 == 0 ? Gesto.CHIACCHIERA : null, 18, 70, false));
			}
		}
		return out;
	}

	public static List<Uno> di(String what, long day, double hour) {
		if (what.contains(";")) {
			List<Uno> all = new ArrayList<>();
			for (String one : what.split(";")) {
				all.addAll(di(one, day, hour));
			}
			return all;
		}
		if (what.startsWith("colonna@")) {
			return colonna(what);
		}
		if (what.equals("terrequiete")) {
			return terrequiete();
		}
		if (what.equals("poligono")) {
			return poligono();
		}
		if (what.equals("vernice")) {
			return vernice();
		}
		if (what.equals("lancio")) {
			return lancio();
		}
		if (what.startsWith("ventomuto")) {
			return ventomuto(day, hour);
		}
		if (what.equals("corso")) { // who teaches to fly by the simulator, the bosun on the quay
			return List.of(new Uno(Terrequiete.x(12, 42), Terrequiete.livello(), Terrequiete.z(12, 42), yaw(Terrequiete.zona().way(2)), Abito.MIMETICA, Accessorio.BUSTINA_AVIERE, null, null, Gesto.BRACCIA_CONSERTE, 32, 52, false),
					new Uno(Corsi.NOSTROMO[0] + 0.5, CityTerrain.standY(Corsi.NOSTROMO[0], Corsi.NOSTROMO[1]), Corsi.NOSTROMO[1] + 0.5, 180, Abito.MARINAIO, Accessorio.BERRETTO_MARINAIO, null, null, Gesto.MANI_DIETRO, 40, 62, false));
		}
		if (what.startsWith("ronda@")) {
			return ronda(what);
		}
		if (what.startsWith("pioggia@")) {
			return pioggia(what, day);
		}
		if (what.startsWith("residuato@")) {
			return residuato(what, day);
		}
		if (what.startsWith("lumini@")) {
			return List.of();
		}
		if (what.startsWith("aria@")) {
			return aria(what);
		}
		if (what.equals("lungomare")) {
			return lungomare();
		}
		if (what.equals("nave")) {
			return nave();
		}
		if (what.startsWith("molo@")) {
			return molo(what);
		}
		return what.equals("piazza") ? piazza(day, hour) : what.equals("fanfara") ? fanfara(hour) : what.equals("giuramento") ? giuramento() : what.equals("partenza") ? partenza(day, hour) : what.equals("civile") ? civile(hour) : what.equals("campo") ? campo(day) : aperta(hour);
	}

	/** In the two camps of the volunteers. */
	private static List<Uno> campo(long day) {
		List<Uno> out = new ArrayList<>();
		for (CampoMobile c : List.of(ProtezioneCivile.prova(), ProtezioneCivile.accoglienza())) {
			List<CampoMobile.Ruolo> all = new ArrayList<>(CampoMobile.GENTE);
			if (c == ProtezioneCivile.prova()) {
				all.addAll(CampoMobile.STAZIONI);
			}
			for (CampoMobile.Ruolo r : all) {
				int x = c.x(r.destra(), r.avanti()), z = c.z(r.destra(), r.avanti());
				boolean tent = r.id().startsWith("tenda");
				out.add(new Uno(x + 0.5, CityTerrain.standY(x, z), z + 0.5, yaw(c.way(r.verso())), Abito.PROTEZIONE_CIVILE, null, tent ? Accessorio.MARTELLETTO : r.id().equals("segreteria") ? Accessorio.TACCUINO : null, null, tent ? Gesto.BATTE_FILTRO : r.id().equals("capo") ? Gesto.MANI_DIETRO : null, 20, 62,
						false));
			}
		}
		return out;
	}

	/** At the eight desks of the civil service. */
	private static List<Uno> civile(double hour) {
		List<Uno> out = new ArrayList<>();
		for (Enti.Ente e : Enti.tutti()) {
			double y = e.y();
			out.add(new Uno(e.x(0, -1) + 0.5, y, e.z(0, -1) + 0.5, yaw(e.way()), null, null, null, null, null, 38, 60, false));
			for (int k = 0; k < Civili.GIOVANI; k++) {
				int[] at = Civili.giovane(e, k);
				out.add(new Uno(at[0] + 0.5, y, at[1] + 0.5, yaw(at[2]), Abito.SERVIZIO_CIVILE, null, null, null, null, 18, 27, false));
			}
			if (e.numero() == 1) {
				out.add(new Uno(e.x(-3, 0) + 0.5, y, e.z(-3, 0) + 0.5, yaw(e.way()), null, null, null, null, null, 76, 88, false));
			} else if (e.numero() == 5 && hour >= 15.5) {
				out.add(new Uno(e.x(-3, 1) + 0.5, y, e.z(-3, 1) + 0.5, yaw(e.way(2)), null, null, null, null, null, 7, 11, false));
				out.add(new Uno(e.x(-1, 2) + 0.5, y, e.z(-1, 2) + 0.5, yaw(e.way(2)), null, null, null, null, null, 7, 11, false));
			}
		}
		return out;
	}

	private static double yaw(int way) {
		return (way * 90 + 180) % 360;
	}

	private static List<Uno> piazza(long day, double hour) {
		List<Uno> out = new ArrayList<>();
		Cerimonia.Quale q = Cerimonia.quale(day);
		Cerimonia.Momento m = Cerimonia.momento(day, hour);
		for (Cerimonia.Parte p : Cerimonia.Parte.values()) {
			for (int k = 0; k < p.di(q); k++) {
				Cerimonia.Posto at = Cerimonia.posto(q, m, hour, p, k);
				Accessorio[] hands = Cerimonia.mani(q, m, hour, p, k);
				int[] ages = switch (p) {
					case CLASSE -> new int[] {7, 12};
					case LETTORI -> new int[] {17, 20};
					case CONGEDATI -> new int[] {60, 84};
					case AUTORITA -> new int[] {46, 66};
					case PICCHETTO, PORTATORI -> new int[] {20, 34};
					case MAESTRA -> new int[] {32, 60};
					default -> new int[] {24, 74};
				};
				out.add(new Uno(at.x() + 0.5, CityTerrain.standY(at.x(), at.z()), at.z() + 0.5, yaw(at.verso()), Cerimonia.abito(p, k), Cerimonia.testa(p, k), hands[0], hands[1], Cerimonia.gesto(q, m, hour, p, k), ages[0], ages[1], false));
			}
		}
		drappo("piazza", Cerimonia.ASTA[0], CityTerrain.standY(Cerimonia.ASTA[0], Cerimonia.ASTA[1]), Cerimonia.ASTA[1], Cerimonia.bandiera(day, hour));
		return out;
	}

	private static List<Uno> fanfara(double hour) {
		List<Uno> out = new ArrayList<>();
		Fanfara f = Fanfara.di(CityRepository.get());
		for (int k = 0; k < Fanfara.PERSONE; k++) {
			double[] at = f.fila(hour, k / Fanfara.PER_FILA);
			double right = (k % Fanfara.PER_FILA - 1) * Schiera.ACCANTO, a = Math.toRadians(at[2]);
			double x = at[0] - Math.cos(a) * right, z = at[1] - Math.sin(a) * right;
			out.add(new Uno(x, CityTerrain.standY(x, z), z, at[2], Abito.BERSAGLIERE, Accessorio.CAPPELLO_PIUMATO, Fanfara.strumento(k), null, Fanfara.gesto(k), 20, 36, f.corre(hour)));
		}
		double[] band = f.fila(hour, 0);
		for (int k = 0; k < f.pubblico().size(); k++) {
			int[] at = f.pubblico().get(k);
			double[] road = f.via().point(f.via().nearest(at[0], at[1], f.via().length() * (k + 0.5) / f.pubblico().size()), 0);
			boolean near = Math.hypot(band[0] - at[0], band[1] - at[1]) < 17, child = k % 5 == 2, flag = child || k % 3 != 1;
			double[] to = near ? band : road;
			out.add(new Uno(at[0] + 0.5, CityTerrain.standY(at[0], at[1]), at[1] + 0.5, Math.toDegrees(Math.atan2(-(to[0] - at[0] - 0.5), to[1] - at[1] - 0.5)), null, null, flag ? Accessorio.BANDIERINA_CARTA : null, null, near ? flag ? Gesto.AGITA : Gesto.APPLAUDE : null, child ? 5 : 16,
					child ? 12 : 82, false));
		}
		return out;
	}

	private static List<Uno> giuramento() {
		List<Uno> out = new ArrayList<>();
		Zona z = ZoneMilitari.di(CasermeAperte.ZONA);
		double y = CityTerrain.standY(z.varco()[0], z.varco()[1]);
		for (int k = 0; k <= Giuramento.RECLUTE; k++) {
			int[] at = k == Giuramento.RECLUTE ? Giuramento.MIO : Giuramento.recluta(k);
			out.add(uno(z, y, at[0], at[1], 0, Abito.MIMETICA, Accessorio.FEZ_BERSAGLIERE, Gesto.SULL_ATTENTI, 18, 25));
		}
		for (int k = 0; k < Giuramento.SEDIE; k++) {
			int[] at = Giuramento.sedia(k);
			Uno u = uno(z, y, at[0], at[1], 3, null, null, k % 2 == 0 ? Gesto.APPLAUDE : null, k % 6 == 4 ? 5 : 40, k % 6 == 4 ? 12 : 80);
			out.add(u);
		}
		out.add(uno(z, y, Giuramento.COMANDA[0], Giuramento.COMANDA[1], 2, Abito.BERSAGLIERE, Accessorio.CAPPELLO_PIUMATO, null, 48, 60));
		drappo("giuramento", z.x(0, 30), y, z.z(0, 30), 1);
		return out;
	}

	private static List<Uno> partenza(long day, double hour) {
		List<Uno> out = new ArrayList<>();
		int m = Partenze.momento(day, hour);
		for (int k = 0; k < Partenze.QUANTI; k++) {
			int[] at = Partenze.soldato(k, day, hour);
			if (at != null) {
				out.add(new Uno(at[0] + 0.5, CityTerrain.streetStandY(at[0], at[1]), at[1] + 0.5, yaw(at == Partenze.PORTA ? 3 : 1), Abito.MIMETICA, Accessorio.BERRETTO_MIMETICO, Accessorio.SACCO_MARINARO, null, m == 4 ? Gesto.CHIACCHIERA : null, 21, 44, false));
			}
		}
		for (int k = 0; k < Partenze.FAMIGLIE; k++) {
			int[] at = Partenze.famiglia(k);
			boolean child = k % 5 == 3;
			out.add(new Uno(at[0] + 0.5, CityTerrain.streetStandY(at[0], at[1]) + 1, at[1] + 0.5, yaw(3), null, null, k == 3 ? Accessorio.CARTELLO_TORNA : null, null, k == 3 ? Gesto.STENDARDO : m == 1 && k % 2 == 0 ? Gesto.AGITA : null, child ? 6 : 24, child ? 11 : 74, false));
		}
		for (int k = 0; k < Partenze.BANDA; k++) {
			int[] at = Partenze.banda(k);
			out.add(new Uno(at[0] + 0.5, CityTerrain.streetStandY(at[0], at[1]), at[1] + 0.5, yaw(1), Abito.BANDISTA, Accessorio.BERRETTO_BANDA, k == 0 ? Accessorio.TROMBA : k == 1 ? Accessorio.CLARINETTO : k == 2 ? Accessorio.FLICORNO_BASSO : Accessorio.BACCHETTA, k == 3 ? Accessorio.TAMBURO : null,
					k == 0 ? Gesto.TROMBA : k == 1 ? Gesto.CLARINETTO : k == 2 ? Gesto.FLICORNO : Gesto.TAMBURO, 24, 66, false));
		}
		return out;
	}

	private static List<Uno> aperta(double hour) {
		List<Uno> out = new ArrayList<>();
		Zona z = ZoneMilitari.di(CasermeAperte.ZONA);
		double y = CityTerrain.standY(z.varco()[0], z.varco()[1]);
		for (int k = 0; k < 6; k++) {
			Posti.Posto p = CasermeAperte.servizio(k);
			if (p != null) {
				out.add(uno(z, y, p.u(), p.v(), p.verso(), Abito.MIMETICA, Accessorio.FEZ_BERSAGLIERE, Gesto.MANI_DIETRO, 22, 50));
			}
		}
		out.add(uno(z, y, 5, 2, 2, Abito.MIMETICA, Accessorio.FEZ_BERSAGLIERE, Gesto.MANI_DIETRO, 20, 34));
		int[][] club = {{-16, 23}, {-16, 24}, {-16, 25}, {16, 24}};
		for (int k = 0; k < club.length; k++) {
			out.add(uno(z, y, club[k][0], club[k][1], k == 3 ? 3 : 1, null, k == 2 ? null : Accessorio.COPPOLA, k == 3 ? Gesto.MANI_DIETRO : Gesto.CHIACCHIERA, 60, 84));
		}
		out.add(uno(z, y, -16, 17, 1, Abito.SERVIZIO_CIVILE, null, null, 18, 27));
		for (int k = 0; k < CasermeAperte.VISITE; k++) {
			int[] at = CasermeAperte.visita(k, hour);
			if (at != null) {
				out.add(uno(z, y, at[0], at[1], at[2], null, null, k % 4 == 0 ? Gesto.CHIACCHIERA : k % 4 == 2 ? Gesto.BRACCIA_CONSERTE : null, k % 3 == 1 ? 5 : 26, k % 3 == 1 ? 12 : 80));
			}
		}
		drappo("aperta", z.x(0, 30), y, z.z(0, 30), 1);
		return out;
	}

	private static Uno uno(Zona z, double y, int u, int v, int turn, Abito dress, Accessorio head, Gesto habit, int from, int to) {
		return new Uno(z.x(u, v) + 0.5, y, z.z(u, v) + 0.5, yaw(z.way(turn)), dress, head, null, null, habit, from, to, false);
	}

	private static void drappo(String name, int px, double y, int pz, double high) {
		drappo(name, px, y, pz, high, null);
	}

	private static void drappo(String name, int px, double y, int pz, double high, int[] colours) {
		List<Object> faces = new ArrayList<>();
		if (high > 0) {
			for (Drappo.Faccia f : colours == null ? Drappo.disegno(px + 0.5, y, pz + 0.5, high, 31.7, CityWeather.Wind.MAESTRALE) : Drappo.disegno(px + 0.5, y, pz + 0.5, high, 31.7, CityWeather.Wind.MAESTRALE, colours)) {
				faces.add(List.of(f.punti(), String.format("#%06x", f.colore())));
			}
		}
		try {
			Path out = Path.of("build", "anteprime-gente", name + "-bandiera.json");
			Files.createDirectories(out.getParent());
			Files.writeString(out, new Gson().toJson(List.of(Map.of("at", new double[] {px + 0.5, y + 5, pz + 0.5}, "drappo", faces))));
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}
}
