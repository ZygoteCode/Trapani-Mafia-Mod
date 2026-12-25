package it.trapanimafia.arredi.client;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The blocks of free faces (FacceModel): the files the game will read, face by face. */
class FacceModelTest {
	private static final Path MODELS = Path.of("src/features/arredi/main/resources/assets/trapani_mafia/models/block/arredi");
	private static final Path PICTURES = Path.of("src/features/arredi/main/resources/assets/trapani_mafia/textures/block/arredi");

	@Test
	void everyFaceIsAFace() throws Exception {
		TreeMap<String, Integer> many = new TreeMap<>();
		int empty = 0;
		List<String> wrong = new ArrayList<>();
		try (var files = Files.list(MODELS)) {
			for (Path p : files.sorted().toList()) {
				JsonObject m = JsonParser.parseString(Files.readString(p)).getAsJsonObject();
				if (!m.has("fabric:type")) {
					continue;
				}
				String name = p.getFileName().toString().replace(".json", "");
				assertEquals(FacceModel.TYPE.toString(), m.get("fabric:type").getAsString());
				String picture = m.getAsJsonObject("textures").get("facce").getAsString();
				assertTrue(Files.exists(PICTURES.resolve(picture.substring(picture.lastIndexOf('/') + 1) + ".png")), name + ": no picture " + picture);
				List<FacceModel.Faccia> faces = FacceModel.faces(m.getAsJsonArray("facce"));
				empty += faces.isEmpty() ? 1 : 0;
				many.put(name, faces.size());
				for (FacceModel.Faccia f : faces) {
					Vector3fc[] at = new Vector3fc[4];
					for (int k = 0; k < 4; k++) {
						at[k] = new Vector3f(f.corners()[3 * k], f.corners()[3 * k + 1], f.corners()[3 * k + 2]);
						if (at[k].get(at[k].maxComponent()) > 3.1f || at[k].get(at[k].minComponent()) < -2.1f) {
							wrong.add(name + ": a corner at " + at[k]);
						}
						for (int q = 0; q < 2; q++) {
							if (f.places()[2 * k + q] < 0 || f.places()[2 * k + q] > 1) {
								wrong.add(name + ": outside its picture");
							}
						}
					}
					Vector3f n = at[2].sub(at[0], new Vector3f()).cross(at[3].sub(at[1], new Vector3f()));
					if (n.length() < 1e-7f) {
						wrong.add(name + ": a face with no size " + java.util.Arrays.toString(f.corners()));
					}
					if (f.light() < 0 || f.light() > 15) {
						wrong.add(name + ": light " + f.light());
					}
					FacceModel.side(at);
				}
			}
		}
		System.out.println("modelli a facce: " + many.size() + ", facce " + many.values().stream().mapToInt(i -> i).sum() + ", il piu' grosso " + many.entrySet().stream().max(java.util.Map.Entry.comparingByValue()).orElseThrow() + ", parti vuote " + empty);
		assertTrue(wrong.isEmpty(), wrong.size() + " wrong, " + wrong.stream().limit(5).toList());
		assertTrue(many.size() > 50);
		// what stands on nearly every roof and in every house has to be light
		for (String common : new String[] {"serbatoio_tetto", "lavabo", "wc", "vaso_basilico"}) {
			assertTrue(many.get(common) < 360, common + ": " + many.get(common) + " faces");
		}
	}
}
