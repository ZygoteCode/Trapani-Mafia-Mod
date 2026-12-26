package it.trapanimafia.provincia.client.fuoco;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import it.trapanimafia.arredi.GameBlocks;
import it.trapanimafia.provincia.client.Tela;
import it.trapanimafia.provincia.fuoco.Evacuazione;
import it.trapanimafia.provincia.fuoco.Incendio;
import it.trapanimafia.provincia.fuoco.PianoDrone;
import it.trapanimafia.provincia.fuoco.PianoDrone.Fase;
import it.trapanimafia.provincia.fuoco.PilotaDrone;
import it.trapanimafia.provincia.fuoco.PilotaDrone.Bersaglio;
import it.trapanimafia.realestate.compra.PagineScritte;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The remote control of the drone [VF-48], drawn along a flight over the wood of Scorace for tools/preview_drone.py; and that what it writes stays inside it. */
class DroneScreenTest {
	/** How wide the letters of the game are, when the tool has written it down; else about so. */
	private static JsonObject larghe;

	@BeforeAll
	static void load() throws Exception {
		GameBlocks.containers();
		Files.createDirectories(VistaDroneTest.OUT);
		Path p = VistaDroneTest.OUT.resolve("larghezze.json");
		larghe = Files.exists(p) ? JsonParser.parseString(Files.readString(p)).getAsJsonObject() : null;
	}

	/** Writes down what is drawn, and keeps an eye on the edges. */
	private static final class Scritta implements Tela {
		final JsonArray all = new JsonArray();

		private JsonObject add(String what, int... v) {
			JsonObject o = new JsonObject();
			o.addProperty("che", what);
			JsonArray a = new JsonArray();
			for (int n : v) {
				a.add(n);
			}
			o.add("dove", a);
			all.add(o);
			return o;
		}

		@Override
		public void fill(int x0, int y0, int x1, int y1, int colour) {
			assertTrue(x0 >= 0 && y0 >= 0 && x1 <= DroneScreen.W && y1 <= DroneScreen.H, x0 + " " + y0 + " " + x1 + " " + y1);
			add("fill", x0, y0, x1, y1).addProperty("colore", Integer.toHexString(colour));
		}

		@Override
		public void text(Component text, int x, int y, int colour) {
			String words = PagineScritte.testo(text);
			assertTrue(x >= 1 && x + width(text) <= DroneScreen.W && y >= 1 && y + 8 <= DroneScreen.H, words + " at " + x + " " + y);
			JsonObject o = add("testo", x, y);
			o.addProperty("parole", words);
			o.addProperty("colore", Integer.toHexString(colour));
		}

		@Override
		public int width(Component text) {
			String words = PagineScritte.testo(text);
			int n = 0;
			for (int k = 0; k < words.length(); k++) {
				String c = words.substring(k, k + 1);
				n += larghe != null && larghe.has(c) ? larghe.get(c).getAsInt() : larga(c);
			}
			return n;
		}

		/** As wide as in the font of the game, for where nobody has drawn the widths before. */
		private static int larga(String c) {
			return "i!',.:;|·".contains(c) ? 2 : "l`ì".contains(c) ? 3 : " tI[]()\"{}*".contains(c) ? 4 : "fk<>°".contains(c) ? 5 : 6;
		}

		@Override
		public void figura(String name, int x, int y, int w, int h) {
			add(name, x, y, w, h);
		}
	}

	private static List<Bersaglio> bersagli(VistaDroneTest.Scena s, List<Evacuazione.Casa> houses, int[] fronts, int[] seen) {
		List<Bersaglio> out = new ArrayList<>();
		for (int k = 0; k < s.fuochi().size(); k++) {
			double[] h = s.fuochi().get(k).testa();
			out.add(new Bersaglio(PilotaDrone.FRONTE, (byte) (k + 1), (float) h[0], CityTerrain.terrainY((int) h[0], (int) h[1]) + 3, (float) h[1], (byte) fronts[k], (byte) (fronts[k] == PilotaDrone.LETTO ? 4 : 0), (short) (fronts[k] == PilotaDrone.LETTO ? 212 : -1)));
		}
		for (int k = 0; k < houses.size(); k++) {
			var c = houses.get(k);
			out.add(new Bersaglio(PilotaDrone.CASA, (byte) (k + 1), c.x() + c.wx() + 0.5f, CityTerrain.standY(c.x() + c.wx(), c.z() + c.wz()), c.z() + c.wz() + 0.5f, (byte) seen[k], (byte) (k % 3 == 2 ? 0 : 1), (short) -1));
		}
		out.add(new Bersaglio(PilotaDrone.GAZEBO, (byte) 0, s.campo().x() + 0.5f, CityTerrain.standY(s.campo().x(), s.campo().z()), s.campo().z() + 0.5f, (byte) 0, (byte) 0, (short) -1));
		for (double[] m : s.campo().mezzi()) {
			out.add(new Bersaglio(PilotaDrone.MEZZO, (byte) 0, (float) m[0], CityTerrain.standY((int) Math.floor(m[0]), (int) Math.floor(m[1])), (float) m[1], (byte) 0, (byte) 0, (short) -1));
		}
		return out;
	}

	private static List<DroneScreen.Segno> segni(List<Bersaglio> all, PianoDrone d, double yaw, VistaDrone v) {
		List<DroneScreen.Segno> out = new ArrayList<>();
		for (Bersaglio b : all) {
			if (b.che() != PilotaDrone.MEZZO && b.che() != PilotaDrone.GAZEBO) {
				double[] at = v.punto(b.x(), b.y() + (b.che() == PilotaDrone.CASA ? 5 : 9), b.z());
				boolean in = at[2] > 3 && at[0] > 4 && at[1] > 14 && at[0] < DroneScreen.VW - 4 && at[1] < DroneScreen.VH - 14;
				out.add(new DroneScreen.Segno(b, Mth.wrapDegrees(Math.toDegrees(Math.atan2(-(b.x() - d.x), b.z() - d.z)) - yaw), (int) Math.hypot(b.x() - d.x, b.z() - d.z), in ? at : null));
			}
		}
		return out;
	}

	@Test
	void aFlight() throws IOException {
		VistaDroneTest.Scena s = VistaDroneTest.scena("scorace", 60);
		CityRepository.Loaded data = CityRepository.at(s.bosco().x(), s.bosco().z());
		long day = 0;
		List<Evacuazione.Casa> houses = Evacuazione.di(data, s.bosco().x(), s.bosco().z(), s.fuochi().getFirst().wx(), s.fuochi().getFirst().wz(), 9);
		Rilievo ground = new Rilievo(8, Runnable::run);
		int[] pad = {s.campo().x() + 1, s.campo().z() - 3};
		ground.intorno(pad[0], pad[1]);
		PianoDrone d = new PianoDrone(pad[0] + 0.5, CityTerrain.standY(pad[0], pad[1]), pad[1] + 0.5, ground::alto);
		int[] fronts = {1, 1, 1}, seen = new int[houses.size()];
		VistaDrone v = new VistaDrone();
		int t = 0, held = 0, at = 0, shots = 0;
		double yaw = 0;
		boolean arrived = false;
		while (d.fase != Fase.A_TERRA && t < PianoDrone.BATTERIA) {
			double[] h = at < s.fuochi().size() ? s.fuochi().get(at).testa() : new double[] {pad[0], pad[1]};
			double far = Math.hypot(h[0] - d.x, h[1] - d.z), want = Math.toDegrees(Math.atan2(-(h[0] - d.x), h[1] - d.z));
			yaw = Mth.wrapDegrees(yaw + Math.clamp(Mth.wrapDegrees(want - yaw), -4.6, 4.6));
			double top = CityTerrain.terrainY((int) h[0], (int) h[1]) + 4, pitch = Math.toDegrees(Math.atan2(d.y - top, Math.max(1, far)));
			boolean near = at < fronts.length && PianoDrone.inquadra(d.x, d.y, d.z, yaw, pitch, h[0], top, h[1]);
			held = near && far < 130 ? held + 1 : 0;
			boolean off = t == 60, way = d.lontano() > 260 && !arrived, over = held == PianoDrone.FERMO / 2 && at == 0;
			if (off || way || over) { // three moments of it are kept
				arrived |= way;
				for (int k = 0; k < 2; k++) {
					ground.intorno(d.x, d.z);
				}
				boolean warm = over;
				List<Bersaglio> all = bersagli(s, houses, fronts, seen);
				double down = off ? 8 : way ? 20 : pitch;
				v.guarda(d.x, d.y + 0.4, d.z, yaw, down, ground.intorno(d.x, d.z), s, DroneScreen.cose(all, List.of(), t), warm ? List.of() : FumoDrone.sbuffi(s.fuochi(), 5_000 + t), warm, t);
				String name = off ? "decollo" : way ? "volo" : "termica";
				VistaDroneTest.scrivi("schermo_" + name, v.px, VistaDrone.W, VistaDrone.H);
				Scritta w = new Scritta();
				DroneScreen.disegna(w, new DroneScreen.Stato(d.fase, d.batteria / (double) PianoDrone.BATTERIA, d.serve() / (double) PianoDrone.BATTERIA, (int) d.quota(), (int) d.lontano(), (int) (Math.hypot(d.vx, d.vz) * 72), yaw, warm, d.ostacolo, d.limite, over ? 0 : -1, over ? 0.5 : 0,
						segni(all, d, yaw, v), off ? Component.translatable("trapani_mafia.drone.detto.tuo") : Component.empty(), new double[] {0, 1, way ? 0.4 : 0, d.quota() < 60 ? 1 : 0}, true, t / 20));
				Files.writeString(VistaDroneTest.OUT.resolve(name + ".json"), w.all.toString());
				shots++;
			}
			if (held >= PianoDrone.FERMO) {
				fronts[at] = PilotaDrone.LETTO;
				at++;
				held = 0;
				if (at == s.fuochi().size()) {
					d.torna();
				}
			}
			if (t % 20 == 0) {
				ground.intorno(d.x, d.z);
			}
			d.passo(at < s.fuochi().size() && far > 105 ? 1 : 0, 0, d.quota() < 60 ? 1 : 0, yaw);
			t++;
		}
		System.out.printf("  drone: %d fronti letti in %d s, avanza batteria per %d s%n", at, t / 20, d.batteria / 20);
		assertEquals(3, shots);
		assertEquals(s.fuochi().size(), at);
		assertEquals(Fase.A_TERRA, d.fase);
	}

	/** Over the four sides of a search: the rabbits are seen, small and warm. */
	@Test
	void aSearch() throws IOException {
		VistaDroneTest.Scena s = VistaDroneTest.scena("scorace", 1);
		int bx = s.campo().x(), bz = s.campo().z();
		Rilievo ground = new Rilievo(4, Runnable::run);
		for (int k = 0; k < 2; k++) {
			ground.intorno(bx, bz);
		}
		List<Bersaglio> all = new ArrayList<>();
		int[][] sides = {{0, -1}, {1, 0}, {0, 1}, {-1, 0}};
		for (int k = 0; k < 4; k++) {
			int x = bx + sides[k][0] * 88, z = bz + sides[k][1] * 88;
			all.add(new Bersaglio(PilotaDrone.ZONA, (byte) (k + 1), x + 0.5f, CityTerrain.standY(x, z), z + 0.5f, k == 3 ? PilotaDrone.VUOTA : PilotaDrone.IGNOTA, (byte) (k == 1 ? 0 : 1), (short) -1));
		}
		PianoDrone d = new PianoDrone(bx + 0.5, CityTerrain.standY(bx, bz), bz + 0.5, ground::alto);
		VistaDrone v = new VistaDrone();
		int seen = 0;
		for (int k = 0; k < 4; k++) {
			Bersaglio b = all.get(k);
			d.x = bx + sides[k][0] * 40;
			d.z = bz + sides[k][1] * 40;
			d.y = b.y() + 40;
			d.fase = Fase.LIBERO;
			double yaw = Math.toDegrees(Math.atan2(-(b.x() - d.x), b.z() - d.z)), pitch = Math.toDegrees(Math.atan2(d.y - b.y(), 48));
			assertTrue(PianoDrone.inquadra(d.x, d.y, d.z, yaw, pitch, b.x(), b.y() + 1, b.z()));
			List<VistaDrone.Cosa> things = DroneScreen.cose(all, List.of(), 500);
			assertEquals(9, things.size(), "three rabbits a side, but one");
			v.guarda(d.x, d.y + 0.4, d.z, yaw, pitch, ground.intorno(d.x, d.z), s, things, List.of(), true, 500);
			int warm = 0;
			for (int p : v.px) {
				warm += (p >> 16 & 255) > 238 ? 1 : 0;
			}
			seen += warm > 3 ? 1 : 0;
			if (k == 0 || k == 2) {
				String name = "conigli_" + k;
				if (k == 2) {
					v.guarda(d.x, d.y + 0.4, d.z, yaw, pitch, ground.intorno(d.x, d.z), s, things, List.of(), false, 500);
				}
				VistaDroneTest.scrivi("schermo_" + name, v.px, VistaDrone.W, VistaDrone.H);
				Scritta w = new Scritta();
				DroneScreen.disegna(w, new DroneScreen.Stato(d.fase, 0.71, 0.09, 40, 40, k == 0 ? 0 : 22, yaw, k == 0, false, false, k, k == 0 ? 0.6 : 0, segni(all, d, yaw, v), Component.empty(), new double[] {0, 0, 0, 0}, true, 38));
				Files.writeString(VistaDroneTest.OUT.resolve(name + ".json"), w.all.toString());
			}
		}
		System.out.println("  drone: conigli visti su " + seen + " lati di 3");
		assertTrue(seen >= 1 && seen <= 3);
	}

	/** Every state it can be in is drawn inside its edges, in three languages of any length. */
	@Test
	void everyState() throws IOException {
		List<Component> said = new ArrayList<>();
		for (String k : new String[] {"tuo", "torna", "batteria", "gente", "vuota", "fine"}) {
			said.add(Component.translatable("trapani_mafia.drone.detto." + k));
		}
		said.add(Component.translatable("trapani_mafia.drone.detto.fronte", 3, 5, 1_240));
		said.add(Component.translatable("trapani_mafia.drone.detto.fronte_solo", 3, 5));
		for (int k = 1; k <= 4; k++) {
			said.add(Component.translatable("trapani_mafia.drone.detto.zona_" + (k % 2 == 0 ? "bosco" : "conigli"), Component.translatable("trapani_mafia.drone.zona." + k)));
		}
		List<DroneScreen.Segno> marks = new ArrayList<>();
		for (byte k = 0; k < 3; k++) {
			marks.add(new DroneScreen.Segno(new Bersaglio(PilotaDrone.FRONTE, (byte) (k + 1), 0, 0, 0, k, (byte) 4, (short) 40), k * 80 - 90, 100, new double[] {k * 170 + 6, k * 90 + 15, 50}));
			marks.add(new DroneScreen.Segno(new Bersaglio(PilotaDrone.CASA, (byte) (k + 1), 0, 0, 0, k, (byte) 1, (short) -1), k * 40 - 20, 100, new double[] {k * 100 + 20, 190 - k * 60, 50}));
			marks.add(new DroneScreen.Segno(new Bersaglio(PilotaDrone.ZONA, (byte) (k + 1), 0, 0, 0, k, (byte) 1, (short) -1), k * 60 - 50, 100, new double[] {k * 140 + 40, 120 + k * 30, 50}));
		}
		for (Fase f : Fase.values()) {
			for (int k = 0; k < 8 * said.size(); k++) {
				DroneScreen.disegna(new Scritta(), new DroneScreen.Stato(f, k % 2 == 0 ? 1 : 0.03, 0.06 + k % 3 * 0.3, 95, 1_620, 94, k * 45, (k & 1) == 1, (k & 2) == 2, (k & 4) == 4, k % 3 - 1, k / 20.0 % 1, marks, said.get(k % said.size()), new double[] {-1, 1, 1, -1}, k % 9 != 0, 170));
			}
		}
	}
}
