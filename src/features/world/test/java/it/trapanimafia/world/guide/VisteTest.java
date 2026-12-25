package it.trapanimafia.world.guide;

import it.trapanimafia.world.CityLocator;
import it.trapanimafia.world.CityRepository;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertTrue;

/** The points of view of the photographs [TF-1]: outside, on the ground, with something before the eyes; written for tools/fedelta.py. */
class VisteTest {
	@Test
	void whereThePhotographsWereTaken() throws Exception {
		Set<String> ids = new HashSet<>();
		StringBuilder out = new StringBuilder("[\n");
		Set<String> inside = new HashSet<>();
		for (Viste.Vista v : Viste.tutte()) {
			assertTrue(ids.add(v.id()), v.id() + " twice");
			CityRepository.Loaded d = CityRepository.at((int) v.x(), (int) v.z());
			for (int b : d.index().buildings((int) Math.floor(v.x()), (int) Math.floor(v.z()), (int) Math.floor(v.x()), (int) Math.floor(v.z()))) {
				if (d.data().buildings().get(b).shape().containsBlock((int) Math.floor(v.x()), (int) Math.floor(v.z()))) {
					var out2 = CityLocator.nearestStreet(d, (int) v.x(), (int) v.z(), 60);
					inside.add(v.id() + " " + (out2 == null ? "" : out2.x() + "," + out2.z()));
				}
			}
			var near = CityLocator.nearestStreet(d, (int) v.x(), (int) v.z(), 60);
			assertTrue(near != null, v.id() + ": no street near");
			assertTrue(v.link().toString().startsWith("https://commons.wikimedia.org/wiki/File:"), v.link().toString());
			assertTrue(Math.abs(v.pitch()) < 40, v.id() + " " + v.pitch());
			out.append(out.length() > 2 ? ",\n" : "").append(String.format(java.util.Locale.ROOT, "{\"id\":\"%s\",\"nome\":\"%s\",\"foto\":\"%s\",\"link\":\"%s\",\"x\":%.2f,\"y\":%.2f,\"z\":%.2f,\"yaw\":%.1f,\"pitch\":%.1f}", v.id(), v.nome(), v.foto(), v.link(), v.x(), v.y(), v.z(), v.yaw(), v.pitch()));
		}
		assertTrue(inside.isEmpty(), "inside a building: " + inside);
		assertTrue(ids.size() >= 25 && ids.size() <= 30, "" + ids.size());
		Files.createDirectories(Path.of("build/fedelta"));
		Files.writeString(Path.of("build/fedelta/viste.json"), out.append("\n]\n").toString());
		System.out.println("  punti di vista: " + ids.size());
	}
}
