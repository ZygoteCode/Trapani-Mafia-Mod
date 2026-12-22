package it.trapanimafia.vehicles;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * On the server the movement of a vehicle that a player drives is always nothing: the client moves it and sends where it is. Whoever asks there whether it stands still, or how fast it
 * goes, must use {@link VehicleEntity#passo()}; and whoever lends one for a shift must say so ({@link VehiclesFeature#affida}), or it stays with the player for good [NC2-1, NC2-3].
 */
class PassoTest {
	private static final Path FEATURES = Path.of(System.getProperty("user.dir")).resolve(Path.of("src", "features"));

	private static List<Path> sources() throws IOException {
		try (Stream<Path> all = Files.walk(FEATURES)) {
			return all.filter(p -> p.toString().endsWith(".java") && p.toString().replace('\\', '/').contains("/main/java/")).toList();
		}
	}

	@Test
	void nobodyAsksTheServerForTheMovementOfAVehicle() throws IOException {
		List<String> wrong = new ArrayList<>();
		for (Path p : sources()) {
			List<String> lines = Files.readAllLines(p);
			for (int i = 0; i < lines.size(); i++) {
				// the boats of the fishermen and the pedestrians pushed aside move on the server
				if (lines.get(i).matches(".*(v|bus|truck|car|lorry|found|van)\\.getDeltaMovement\\(\\).*")) {
					wrong.add(p.getFileName() + ":" + (i + 1));
				}
			}
		}
		assertEquals(List.of(), wrong);
	}

	@Test
	void whatIsLentGoesBack() throws IOException {
		List<String> wrong = new ArrayList<>();
		int lent = 0;
		for (Path p : sources()) {
			String text = Files.readString(p);
			String name = p.getFileName().toString();
			boolean lends = text.contains("VehiclesFeature.affida(");
			lent += lends ? 1 : 0;
			// the helper of the rounds lends for the school bus and for the shuttle, that take it back themselves
			if (lends && !name.equals("Giri.java") && !text.contains("VehiclesFeature.ritira(") && !text.contains("VehiclesFeature::ritira")) {
				wrong.add(name + " lends and never takes back");
			}
			if (text.contains("setDuty(true)") && !lends) {
				wrong.add(name + " gives a vehicle for a shift without lending it");
			}
		}
		assertEquals(List.of(), wrong);
		assertTrue(lent >= 5, "the shifts at the wheel: " + lent);
	}
}
