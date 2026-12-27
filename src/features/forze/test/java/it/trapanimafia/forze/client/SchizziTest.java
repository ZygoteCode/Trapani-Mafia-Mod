package it.trapanimafia.forze.client;

import com.google.gson.GsonBuilder;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Paint on the goggles (phase 29 [AR-39]): a heart, fingers all round it, some drops; the same seed always the same splash, never one as large as the screen. In build/anteprime-vernice/schizzo.json for tools/preview_schizzo.py. */
class SchizziTest {
	@Test
	void aSplash() throws IOException {
		for (long seed = 0; seed < 60; seed++) {
			List<Schizzi.Goccia> s = Schizzi.forma(seed);
			assertEquals(s, Schizzi.forma(seed));
			assertTrue(s.size() >= 12 && s.size() <= 18, "" + s.size());
			assertTrue(s.stream().filter(Schizzi.Goccia::cola).count() >= 3, "some of it runs down");
			for (Schizzi.Goccia d : s) {
				assertTrue(Math.hypot(d.x(), d.y()) + d.r() < 30, "it does not cover the view");
			}
			for (double y = -30; y < 40; y += 0.7) { // the colour is laid once
				int last = Integer.MIN_VALUE;
				for (int[] row : Schizzi.righe(s, y, 2.4, 0.4)) {
					assertTrue(row[0] > last && row[1] > row[0], "two strips one over the other");
					last = row[1];
				}
			}
		}
		Path out = Path.of("build", "anteprime-vernice", "schizzo.json");
		Files.createDirectories(out.getParent());
		Files.writeString(out, new GsonBuilder().create().toJson(List.of(Schizzi.forma(11), Schizzi.forma(29))));
	}
}
