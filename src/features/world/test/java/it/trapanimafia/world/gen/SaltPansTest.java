package it.trapanimafia.world.gen;

import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityDataIO;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The salt pans (TF-22) on the real dataset and terrain; build/saline.csv is a map of them, one column in four each way. */
class SaltPansTest {
	private static CityData data;
	private static SaltPans pans;
	private static int banks, basins, sea;

	@BeforeAll
	static void load() throws Exception {
		try (InputStream in = SaltPansTest.class.getResourceAsStream("/data/trapani_mafia/city/trapani_city.tpcd")) {
			assertNotNull(in, "bundled city data missing");
			data = CityDataIO.read(in);
		}
		pans = SaltPans.of(data);
		List<String> rows = new ArrayList<>();
		for (int z = 850; z < 4200; z += 4) {
			for (int x = -1800; x < 2300; x += 4) {
				SaltPans.Cell c = pans.at(x, z);
				if (c == null) {
					continue;
				}
				banks += c.bank() ? 1 : 0;
				basins += c.bank() ? 0 : 1;
				sea += !CityTerrain.land(data, x, z) ? 1 : 0;
				rows.add(x + ";" + z + ";" + (c.bank() ? "BANK" : c.pan().kind()) + ";" + (CityTerrain.land(data, x, z) ? 1 : 0));
			}
		}
		Files.createDirectories(Path.of("build"));
		Files.write(Path.of("build/saline.csv"), rows);
		System.out.println("saline: " + banks + " bank columns, " + basins + " in the basins, " + sea + " where the coast says sea");
	}

	@Test
	void theBasinsAreTheOnesOfTheMap() {
		Map<SaltPans.Basin, Integer> count = new EnumMap<>(SaltPans.Basin.class);
		int whole = 0;
		for (SaltPans.Pan p : pans.all()) {
			whole += p.whole() ? 1 : 0;
			if (!p.whole()) {
				count.merge(p.kind(), 1, Integer::sum);
			}
		}
		assertTrue(whole >= 14, "saline with a name: " + whole);
		assertTrue(pans.all().size() - whole >= 150, "basins one by one: " + (pans.all().size() - whole));
		for (SaltPans.Basin b : SaltPans.Basin.values()) {
			assertTrue(count.getOrDefault(b, 0) >= 3, "basins of every kind: " + count);
		}
	}

	/** The great sheets are water cut by embankments, not the open sea, and not dry land either. */
	@Test
	void embankmentsCutTheWater() {
		double part = banks / (double) (banks + basins);
		assertTrue(part > 0.06 && part < 0.3, "part of the saline that is embankment: " + part);
	}

	/** From every basin the brine goes on to the next one: the channel starts in one, ends in another, and its gate is in the bank. */
	@Test
	void theSluicesJoinTwoBasins() {
		SaltWorks works = pans.works(data);
		int wanted = 0;
		for (SaltPans.Pan p : pans.all()) {
			wanted += !p.whole() && p.size() >= 400 && p.kind() != SaltPans.Basin.DRY ? 1 : 0;
		}
		System.out.println("chiuse: " + works.sluices().size() + " for " + wanted + " basins; cumuli: " + works.heaps().size());
		assertTrue(works.sluices().size() >= wanted / 3, works.sluices().size() + " sluices for " + wanted + " basins");
		for (SaltWorks.Sluice s : works.sluices()) {
			SaltPans.Cell before = pans.at(s.x() - s.dx(), s.z() - s.dz()), after = pans.at(s.x() + s.length() * s.dx(), s.z() + s.length() * s.dz());
			assertTrue(before != null && !before.bank() && after != null && !after.bank() && before.pan() != after.pan(), "the ends of " + s);
			for (int k = 0; k < s.length(); k++) {
				int x = s.x() + k * s.dx(), z = s.z() + k * s.dz();
				assertTrue((pans.at(x, z) == null || pans.at(x, z).bank()) && works.channel(x, z) == s && s.step(x, z) == k, "the bank of " + s);
			}
			assertTrue(s.gate() >= 0 && s.gate() < s.length(), "the gate of " + s);
		}
	}

	/** The heaps stand on dry ground with room to walk round them, one away from the other; the piles only on the crust. */
	@Test
	void theSaltIsHeapedOnDryGround() {
		SaltWorks works = pans.works(data);
		assertTrue(works.heaps().size() >= 20, "heaps: " + works.heaps().size());
		int covered = 0;
		List<String> rows = new ArrayList<>();
		for (SaltWorks.Heap h : works.heaps()) {
			covered += h.covered() ? 1 : 0;
			rows.add(h.x() + ";" + h.z() + ";" + h.alongX() + ";" + h.half() + ";" + h.covered());
			for (int u = -h.half() - 1; u <= h.half() + 1; u++) {
				for (int v = -3; v <= 3; v++) {
					int x = h.x() + (h.alongX() ? u : v), z = h.z() + (h.alongX() ? v : u);
					SaltPans.Cell c = pans.at(x, z);
					assertTrue((c == null || c.bank()) && works.channel(x, z) == null, "the ground of " + h);
				}
			}
			for (SaltWorks.Heap o : works.heaps()) {
				assertTrue(o == h || Math.hypot(o.x() - h.x(), o.z() - h.z()) >= 15, h + " and " + o);
			}
		}
		assertTrue(covered > works.heaps().size() / 4 && covered < works.heaps().size(), "under their tiles: " + covered);
		int piles = 0;
		for (int z = 850; z < 4200; z++) {
			for (int x = -1800; x < 2300; x++) {
				SaltPans.Pan p = pans.basin(x, z);
				if (p != null && p.kind() == SaltPans.Basin.CRUST && works.pile(p, x, z, 0.75)) {
					piles++;
					assertTrue(!pans.at(x, z).bank(), "a pile on the bank at " + x + "," + z);
				}
			}
		}
		System.out.println("mucchietti: " + piles + ", cumuli coperti " + covered);
		assertTrue(piles > 300, "little piles in the basins: " + piles);
		try {
			Files.write(Path.of("build/cumuli.csv"), rows);
			Files.write(Path.of("build/chiuse.csv"), works.sluices().stream().map(s -> s.x() + ";" + s.z() + ";" + s.dx() + ";" + s.dz() + ";" + s.length()).toList());
		} catch (java.io.IOException e) {
			throw new java.io.UncheckedIOException(e);
		}
	}

	/** Along an embankment between two mapped basins one walks dry: the saline Ronciglio and Giacomazzo. */
	@Test
	void everyMappedBasinHasItsRim() {
		int rims = 0, dry = 0;
		for (SaltPans.Pan p : pans.all()) {
			if (p.whole() || p.size() < 1500) {
				continue;
			}
			int[] xs = p.shape().ringX(0), zs = p.shape().ringZ(0);
			double[] middle = p.shape().centroid();
			for (int k = 0; k < xs.length; k++) {
				int n = (k + 1) % xs.length;
				double mx = (xs[k] + xs[n]) / 20.0, mz = (zs[k] + zs[n]) / 20.0, dx = mx - middle[0] / 10, dz = mz - middle[1] / 10, len = Math.hypot(dx, dz);
				boolean found = false;
				for (double d = -2; d <= 4 && !found; d += 0.5) {
					SaltPans.Cell c = pans.at((int) Math.floor(mx + dx / len * d), (int) Math.floor(mz + dz / len * d));
					found = c == null || c.bank();
				}
				rims++;
				dry += found ? 1 : 0;
			}
		}
		assertTrue(dry >= rims * 0.95, "sides of the basins with an embankment: " + dry + " of " + rims);
	}
}
