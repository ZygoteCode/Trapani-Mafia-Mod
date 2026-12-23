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

	/** Two words of the player in one tick and none in the next are not twice the pace [NC3-310]. */
	@org.junit.jupiter.api.Test
	void thePaceDoesNotDouble() {
		java.util.Random rng = new java.util.Random(4);
		Andatura a = new Andatura();
		double step = 0.21;
		int waiting = 0;
		for (long tick = 100; tick < 4_000; tick++) {
			waiting++;
			if (rng.nextInt(100) >= 8) { // now and then nothing comes, and the tick after there are two
				for (; waiting > 0; waiting--) {
					a.segna(step, tick);
				}
			}
			if (tick > 110) {
				org.junit.jupiter.api.Assertions.assertEquals(step, a.blocchi(tick), 1e-9);
			}
		}
		for (int k = 0; k < 5; k++) {
			a.segna(0, 4_000 + k);
		}
		org.junit.jupiter.api.Assertions.assertEquals(0, a.blocchi(4_005), "who has stopped has stopped");
		org.junit.jupiter.api.Assertions.assertFalse(a.viva(4_020));
	}

	/** At full speed on a line that stutters nobody runs into anything; who does run into a wall is still found out, once. */
	@org.junit.jupiter.api.Test
	void aStutterIsNotACrash() {
		float max = VehicleType.UTILITARIA.maxSpeed();
		java.util.Random rng = new java.util.Random(9);
		Andatura a = new Andatura();
		double before = 0;
		int waiting = 0, knocks = 0;
		for (long tick = 0; tick < 6_000; tick++) {
			waiting++;
			if (rng.nextInt(100) >= 10) {
				for (; waiting > 0; waiting--) {
					a.segna(max * 0.95, tick);
				}
			}
			double now = a.blocchi(tick);
			knocks += Danni.knock(before, now, max) > 0 ? 1 : 0;
			before = now;
		}
		org.junit.jupiter.api.Assertions.assertEquals(0, knocks);
		for (long tick = 6_000; tick < 6_020; tick++) {
			a.segna(0, tick);
			double now = a.blocchi(tick);
			knocks += Danni.knock(before, now, max) > 0 ? 1 : 0;
			before = now;
		}
		org.junit.jupiter.api.Assertions.assertEquals(1, knocks, "the wall is there");
	}

	/** The province has its petrol stations too, each with a name of its own: the pumps are put up by it [NC3-122]. */
	@org.junit.jupiter.api.Test
	void thereIsPetrolInTheTowns() {
		java.util.Set<Long> known = new java.util.HashSet<>();
		int stations = 0;
		for (int[] q : new int[][] {{-1, 2}, {-1, 3}, {0, 2}, {4, 0}, {4, 1}, {2, 4}}) {
			var data = it.trapanimafia.world.CityRepository.square(q[0], q[1]);
			if (data == null) {
				continue;
			}
			for (var poi : data.data().pois()) {
				if (poi.kind() == it.trapanimafia.world.city.CityEnums.PoiKind.FUEL) {
					stations++;
					known.add(poi.osmRef());
				}
			}
		}
		System.out.println("  distributori in sei riquadri della provincia: " + stations + ", con nome proprio " + known.size());
		org.junit.jupiter.api.Assertions.assertTrue(stations > 0 && !known.contains(0L));
	}
}
