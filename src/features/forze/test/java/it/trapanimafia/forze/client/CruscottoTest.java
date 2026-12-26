package it.trapanimafia.forze.client;

import com.google.gson.Gson;
import it.trapanimafia.forze.Mira;
import it.trapanimafia.forze.Pilotaggio;
import it.trapanimafia.forze.Pilotaggio.Assetto;
import it.trapanimafia.forze.Porte;
import it.trapanimafia.forze.Porte.Percorso;
import it.trapanimafia.forze.Porte.Porta;
import it.trapanimafia.forze.client.SimulatoreScreen.Stato;
import it.trapanimafia.provincia.client.Tela;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** What who flies sees: the glass of the jet and the green screen of the simulator (phase 28 [FA-45, FA-49]); written to build/anteprime-sala for the pictures. */
class CruscottoTest {
	static final class Scritta implements Tela {
		final List<Map<String, Object>> ops = new ArrayList<>();
		final int w, h;
		int out;

		Scritta(int w, int h) {
			this.w = w;
			this.h = h;
		}

		@Override
		public void fill(int x0, int y0, int x1, int y1, int colour) {
			assertTrue(x1 >= x0 && y1 >= y0, x0 + " " + y0 + " " + x1 + " " + y1);
			out += x0 < 0 || y0 < 0 || x1 > w || y1 > h ? 1 : 0;
			Map<String, Object> o = new LinkedHashMap<>();
			o.put("che", "fill");
			o.put("dove", new int[] {Math.clamp(x0, 0, w), Math.clamp(y0, 0, h), Math.clamp(x1, 0, w), Math.clamp(y1, 0, h)});
			o.put("colore", Integer.toHexString(colour));
			ops.add(o);
		}

		private static String parole(Component c) {
			if (!(c.getContents() instanceof TranslatableContents t)) {
				return c.getString();
			}
			Object[] a = t.getArgs();
			return switch (t.getKey().substring(t.getKey().lastIndexOf('.') + 1)) {
				case "motore" -> "MOTORE " + a[0];
				case "quota" -> "QUOTA " + a[0];
				case "distanza" -> a[0] + " m";
				case "anelli" -> "Anello " + a[0] + " di " + a[1] + " · presi " + a[2] + " · " + a[3] + " s";
				case "tieni" -> "Davanti al muso: " + a[0] + " s · tempo " + a[1] + " s";
				case "come" -> "Mouse: la barra · avanti e indietro: il motore";
				case "bordo" -> "SPAZIO RISERVATO: si torna indietro";
				default -> t.getKey();
			};
		}

		@Override
		public void text(Component text, int x, int y, int colour) {
			Map<String, Object> o = new LinkedHashMap<>();
			o.put("che", "testo");
			o.put("dove", new int[] {x, y});
			o.put("colore", Integer.toHexString(colour));
			o.put("parole", parole(text));
			ops.add(o);
		}

		@Override
		public int width(Component text) {
			return parole(text).length() * 5 + 2;
		}

		@Override
		public void figura(String name, int x, int y, int w, int h) {
		}

		void scrive(String name) throws Exception {
			Path file = Path.of("build", "anteprime-sala", name + ".json");
			Files.createDirectories(file.getParent());
			Files.writeString(file, new Gson().toJson(ops));
		}
	}

	/** Somebody who has the stick always towards the next ring gets through the round, and the screen stays inside its frame. */
	@Test
	void theSimulator() throws Exception {
		Percorso course = Porte.di("primo");
		Stato s = SimulatoreScreen.inizio(course);
		int drawn = 0;
		while (!s.finito()) {
			Porta p = course.porte().get(s.porta());
			Assetto a = s.assetto();
			double turn = Cruscotto.verso(a.x(), a.z(), a.yaw(), p.x(), p.z()), up = Math.toDegrees(Math.atan2(p.y() - a.y(), Math.hypot(p.x() - a.x(), p.z() - a.z())));
			s = SimulatoreScreen.dopo(s, course, Math.clamp(turn / 62, -1, 1), Math.clamp((a.pitch() * 0.55 - up) / 34, -1, 1), 0);
			if (s.tick() == 330 || s.tick() == 20) {
				Scritta t = new Scritta(SimulatoreScreen.W, SimulatoreScreen.H);
				SimulatoreScreen.disegna(t, course, s, 0);
				assertTrue(t.ops.size() > 200 && t.ops.size() < 6_000, t.ops.size() + " pieces");
				assertEquals(0, t.out, "something is drawn beyond the frame");
				t.scrive(s.tick() == 330 ? "simulatore" : "simulatore_inizio");
				drawn++;
			}
		}
		assertEquals(2, drawn);
		assertTrue(s.prese() >= course.porte().size() - 1, s.prese() + " rings in " + s.tick());
		assertEquals(s, SimulatoreScreen.dopo(s, course, 1, 1, 1), "when it is over it is over");
	}

	/** The glass over the sea: a mark on the ring, an arrow when it is out of sight. */
	@Test
	void theGlass() throws Exception {
		double[] w = Porte.di("primo").inizio();
		Assetto a = new Assetto(w[0] + 40, w[1] + 10, w[2], (float) w[3] - 14, 4, 31, 2.1);
		Porta p = Porte.di("primo").porte().getFirst();
		double yaw = a.yaw() + 9, fov = Math.toRadians(70);
		double[] n = a.verso(), nose = Mira.schermo(new double[] {a.x() + n[0] * 200, a.y() + n[1] * 200, a.z() + n[2] * 200}, a.x(), a.y(), a.z(), yaw, -3, fov, 427, 240), goal = Mira.schermo(new double[] {p.x(), p.y(), p.z()}, a.x(), a.y(), a.z(), yaw, -3, fov, 427, 240);
		Scritta t = new Scritta(427, 240);
		Component under = Component.translatable("trapani_mafia.forze.volo.anelli", 1, 8, 0, 71);
		Cruscotto.disegna(t, 427, 240, new Cruscotto.Quadro(a, nose, goal, Cruscotto.verso(a.x(), a.z(), yaw, p.x(), p.z()), 334, under, -1, Pilotaggio.bordo(a)));
		assertEquals(0, t.out);
		t.scrive("cruscotto");
		Scritta lost = new Scritta(427, 240);
		Cruscotto.disegna(lost, 427, 240, new Cruscotto.Quadro(a, nose, null, 120, 334, under, 0.4, true));
		assertTrue(lost.ops.size() > t.ops.size(), "an arrow, a bar, a warning");
		System.out.printf(java.util.Locale.ROOT, "GLASS %.1f %.1f %.1f yaw %.1f pitch -3 jet %.1f %.1f %.1f%n", a.x(), a.y(), a.z(), yaw, a.yaw(), a.pitch(), a.roll());
		assertEquals(90, Cruscotto.verso(0, 0, 0, -10, 0), 1e-6, "west is on the right of who looks south");
	}

	private static List<Object> facce(Porta p, int colour, double beat) {
		List<Object> out = new ArrayList<>();
		for (Anelli.Pezzo f : Anelli.pezzi(p, colour, beat)) {
			out.add(List.of(f.punti(), String.format("#%06x", f.colore())));
		}
		return out;
	}

	/** For the pictures: the first rings of the first flight with the jet before them, as one sees it from behind and from its seat; the first buoys with the boat. */
	@Test
	void thePictures() throws Exception {
		Path folder = Path.of("build", "anteprime-gente");
		Files.createDirectories(folder);
		List<Porta> rings = Porte.di("primo").porte(), buoys = Porte.di("uscita").porte();
		List<Object> sky = new ArrayList<>(), sea = new ArrayList<>();
		for (int k = 0; k < 3; k++) {
			Porta r = rings.get(k), b = buoys.get(k);
			sky.add(Map.of("at", new double[] {r.x(), r.y(), r.z()}, "drappo", facce(r, k == 0 ? Anelli.PROSSIMA : Anelli.POI, k == 0 ? 0.5 : 0)));
			sea.add(Map.of("at", new double[] {b.x(), b.y(), b.z()}, "drappo", facce(b, k == 0 ? Anelli.PROSSIMA : Anelli.POI, 0)));
		}
		Porta p = rings.getFirst();
		double a = Math.toRadians(p.yaw()), back = 46;
		double[] at = {p.x() + Math.sin(a) * back - Math.cos(a) * 5, p.y() - 3, p.z() - Math.cos(a) * back - Math.sin(a) * 5};
		Map<String, Object> jet = new LinkedHashMap<>(Map.of("model", "mezzi/caccia", "texture", "caccia_2", "at", at, "yaw", (double) p.yaw() - 6, "hide", List.of("carrello"), "turn", Map.of("body", new double[] {3, 0, -18})));
		sky.add(jet);
		Files.writeString(folder.resolve("volo-fuori.json"), new Gson().toJson(sky));
		jet.put("hide", List.of("carrello", "pilota"));
		Files.writeString(folder.resolve("volo-dentro.json"), new Gson().toJson(sky));
		sea.add(Map.of("model", "mezzi/battello", "texture", "battello_0", "at", new double[] {-957, 62.56, 421.4}, "yaw", (double) buoys.getFirst().yaw(), "hide", List.of("pilota", "soccorritore", "lampo_destro", "lampo_sinistro")));
		sea.add(Map.of("model", "mezzi/battello", "texture", "battello_0", "at", new double[] {-945, 62.56, 349.9}, "yaw", 90, "hide", List.of("pilota", "soccorritore", "lampo_destro", "lampo_sinistro")));
		Files.writeString(folder.resolve("volo-barca.json"), new Gson().toJson(sea));
		// what one sees from its seat, with the glass over it: the eyes are where CacciaEntity puts them
		double w = Math.toRadians(p.yaw() - 6);
		double[] eye = {at[0] - Math.sin(w) * 3.02, at[1] + 0.84, at[2] + Math.cos(w) * 3.02};
		Scritta glass = new Scritta(427, 240);
		Assetto now = new Assetto(at[0], at[1], at[2], p.yaw() - 6, 3, 0, 2.05);
		double[] n = now.verso();
		Cruscotto.disegna(glass, 427, 240, new Cruscotto.Quadro(now, Mira.schermo(new double[] {at[0] + n[0] * 200, at[1] + n[1] * 200, at[2] + n[2] * 200}, eye[0], eye[1], eye[2], p.yaw() - 5, 2, Math.toRadians(70), 427, 240),
				Mira.schermo(new double[] {p.x(), p.y(), p.z()}, eye[0], eye[1], eye[2], p.yaw() - 5, 2, Math.toRadians(70), 427, 240), Cruscotto.verso(at[0], at[2], p.yaw() - 5, p.x(), p.z()), 46, Component.translatable("trapani_mafia.forze.volo.anelli", 1, 8, 0, 96), -1, false));
		glass.scrive("cruscotto_volo");
		System.out.printf(java.util.Locale.ROOT, "EYE %.2f %.2f %.2f yaw %.1f%n", eye[0], eye[1], eye[2], p.yaw() - 5);
		System.out.printf(java.util.Locale.ROOT, "JET %.2f %.2f %.2f yaw %.1f%n", at[0], at[1], at[2], p.yaw() - 6);
	}

	/** The rings are as wide as what counts, the buoys stand on each side. */
	@Test
	void theGates() {
		Porta ring = Porte.di("primo").porte().get(2), buoys = Porte.di("uscita").porte().get(2);
		for (Anelli.Pezzo f : Anelli.pezzi(ring, 0xFFFFFF, 0.5)) {
			for (double[] q : f.punti()) {
				double r = Math.sqrt(Math.pow(q[0] - ring.x(), 2) + Math.pow(q[1] - ring.y(), 2) + Math.pow(q[2] - ring.z(), 2));
				assertTrue(r > ring.raggio() - 1 && r < ring.raggio() + 1.2, "at " + r);
			}
		}
		double low = 99;
		for (Anelli.Pezzo f : Anelli.pezzi(buoys, 0xFFFFFF, 0)) {
			for (double[] q : f.punti()) {
				double r = Math.hypot(q[0] - buoys.x(), q[2] - buoys.z());
				assertTrue(r > buoys.raggio() - 0.9 && r < buoys.raggio() + 1.7, "at " + r);
				low = Math.min(low, q[1]);
			}
		}
		assertTrue(low < 63 && low > 62, "they float: " + low);
	}
}
