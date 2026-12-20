package it.trapanimafia.vehicles;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The licence of phase 19 [UL-22]: who may drive what, the theory exam, the permit, the route of the practical exam and what the examiner counts. */
class PatenteTest {
	@Test
	void whichLicenceForWhichVehicle() {
		assertEquals(Patente.Categoria.AM, Patente.needed(VehicleType.MOTORINO));
		assertEquals(Patente.Categoria.AM, Patente.needed(VehicleType.MOTOCARRO));
		assertEquals(Patente.Categoria.B, Patente.needed(VehicleType.UTILITARIA));
		assertNull(Patente.needed(VehicleType.AUTOBUS), "players do not drive the buses of the city");
		assertFalse(Patente.covers(Set.of(), VehicleType.MOTORINO));
		assertTrue(Patente.covers(EnumSet.of(Patente.Categoria.AM), VehicleType.MOTORINO));
		assertFalse(Patente.covers(EnumSet.of(Patente.Categoria.AM), VehicleType.UTILITARIA), "the moped licence is not for the car");
		assertTrue(Patente.covers(EnumSet.of(Patente.Categoria.B), VehicleType.MOTORINO), "the car licence covers the moped, as the true one");
		assertTrue(Patente.oldEnough(Patente.Categoria.AM, 14) && !Patente.oldEnough(Patente.Categoria.AM, 13));
		assertTrue(Patente.oldEnough(Patente.Categoria.B, 18) && !Patente.oldEnough(Patente.Categoria.B, 17));
	}

	@Test
	void theTheoryExam() {
		assertTrue(Patente.BANK.size() >= 2 * Patente.QUESTIONS, "enough questions that two exams differ");
		long right = Patente.BANK.stream().filter(Patente.Domanda::vero).count();
		assertTrue(right > Patente.BANK.size() / 3 && right < Patente.BANK.size() * 2 / 3, "not all true, not all false");
		int[] one = Patente.draw(42), again = Patente.draw(42), other = Patente.draw(43);
		assertEquals(Patente.QUESTIONS, one.length);
		assertEquals(Patente.QUESTIONS, new HashSet<>(java.util.Arrays.stream(one).boxed().toList()).size(), "no question twice");
		assertTrue(java.util.Arrays.equals(one, again), "the same seed, the same exam");
		assertFalse(java.util.Arrays.equals(one, other));
		assertTrue(Patente.passed(Patente.MISTAKES) && !Patente.passed(Patente.MISTAKES + 1));
		for (Patente.Domanda d : Patente.BANK) {
			assertFalse(d.it().isBlank() || d.en().isBlank() || d.why().isBlank() || d.whyEn().isBlank(), d.it());
		}
	}

	@Test
	void thePermitAndTheAttempts() {
		assertTrue(Patente.permitHolds(10, 10 + Patente.PERMIT_DAYS));
		assertFalse(Patente.permitHolds(10, 11 + Patente.PERMIT_DAYS), "the learner permit lapses");
		assertFalse(Patente.permitHolds(-1, 3), "no permit without the theory");
		int lessons = Patente.rule(Patente.Categoria.B).lessons();
		assertFalse(Patente.mayTakeExam(Patente.Categoria.B, 5, 6, lessons - 1, 0), "the lessons first");
		assertTrue(Patente.mayTakeExam(Patente.Categoria.B, 5, 6, lessons, 0));
		assertFalse(Patente.mayTakeExam(Patente.Categoria.B, 5, 6, lessons, Patente.ATTEMPTS), "no attempts left");
	}

	/** A grid of streets around the school, every eight blocks, as the town has. */
	private static List<Patente.Punto> grid() {
		List<Patente.Punto> out = new ArrayList<>();
		for (int x = -80; x <= 80; x += 4) {
			for (int k = -80; k <= 80; k += 40) {
				out.add(new Patente.Punto(x, k, "Via " + k));
				out.add(new Patente.Punto(k, x, "Viale " + k));
			}
		}
		return out;
	}

	@Test
	void theRouteGoesRoundAndComesBack() {
		for (long seed = 0; seed < 20; seed++) {
			List<Patente.Tappa> route = Patente.route(grid(), 0, 0, "Via 0", seed);
			assertNotNull(route, "seed " + seed);
			assertTrue(route.size() >= 3 && route.size() <= Patente.STOPS + 1);
			Patente.Tappa last = route.getLast();
			assertTrue(last.last() && last.x() == 0 && last.z() == 0, "back at the school");
			assertTrue(route.get(1).stop(), "the second is the STOP");
			assertEquals(1, route.stream().filter(Patente.Tappa::stop).count());
			double previous = Double.NEGATIVE_INFINITY;
			for (Patente.Tappa t : route.subList(0, route.size() - 1)) {
				double d = Math.hypot(t.x(), t.z());
				assertTrue(d >= Patente.NEAR && d <= Patente.FAR, "between near and far: " + d);
				assertFalse(t.last());
			}
			// round: each stop a quarter of the compass further than the one before
			for (int k = 1; k < route.size() - 1; k++) {
				double a = Math.toDegrees(Math.atan2(route.get(k - 1).z(), route.get(k - 1).x())), b = Math.toDegrees(Math.atan2(route.get(k).z(), route.get(k).x()));
				double turn = Math.floorMod(Math.round(b - a), 360L);
				assertTrue(turn > 0 && turn < 200, "goes round, not back and forth: " + turn);
			}
			assertEquals(route, Patente.route(grid(), 0, 0, "Via 0", seed), "the same seed, the same route");
		}
		assertNull(Patente.route(List.of(new Patente.Punto(40, 0, "Via sola")), 0, 0, "Via 0", 1), "one street does not make a round");
	}

	@Test
	void theExaminerCounts() {
		List<Patente.Tappa> route = List.of(new Patente.Tappa(30, 0, "Via A", false, false), new Patente.Tappa(0, 30, "Via B", true, false),
				new Patente.Tappa(0, 0, "Via C", false, true));
		Patente.Prova clean = new Patente.Prova(route, true);
		clean.fault(Patente.Errore.STRISCE);
		clean.reached();
		clean.reached();
		assertFalse(clean.over());
		clean.reached();
		assertTrue(clean.over() && clean.passed(), "a small fault does not fail");
		Patente.Prova sloppy = new Patente.Prova(route, true);
		sloppy.fault(Patente.Errore.MARCIAPIEDE);
		sloppy.fault(Patente.Errore.URTO);
		assertTrue(sloppy.failed() && sloppy.over() && !sloppy.passed(), "two faults of two points fail at " + Patente.FAIL_AT);
		Patente.Prova person = new Patente.Prova(route, true);
		person.fault(Patente.Errore.PEDONE);
		assertTrue(person.failed(), "running into somebody ends the exam");
		Patente.Prova lesson = new Patente.Prova(route, false);
		lesson.fault(Patente.Errore.MARCIAPIEDE);
		lesson.fault(Patente.Errore.URTO);
		lesson.fault(Patente.Errore.STOP);
		assertFalse(lesson.failed(), "a lesson counts nothing, it says what went wrong");
		lesson.fault(Patente.Errore.SCESO);
		assertTrue(lesson.failed(), "getting out ends a lesson too");
		assertEquals(45, Math.round(Patente.kmh(0.625)), "blocks a tick to km/h");
	}
}
