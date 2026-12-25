package it.trapanimafia.world.gen;

import it.trapanimafia.arredi.GameBlocks;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CuneoBlock;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The askew walls are one plane (TF-6): each wedge begins where the one before it ends. */
class CuneiTest {
	@BeforeAll
	static void load() throws Exception {
		GameBlocks.containers();
	}

	/** How far out the face of the wall is at the lower and at the higher end of a column, from the coordinate of its wall cell, or null where there is no wedge. */
	private static double[] faccia(Fronts.Front f, int c) {
		Fronts.Front.Cuneo k = f.cuneo(c);
		if (k == null) {
			return null;
		}
		double inner = (double) k.quale() / k.lungo(), outer = (double) (k.quale() + 1) / k.lungo();
		boolean up = k.specchio() != (f.side == Fronts.Side.NORTH || f.side == Fronts.Side.EAST); // deeper towards the higher columns
		double out = ((f.side.alongX() ? f.z(c) : f.x(c)) * (f.side.dx + f.side.dz));
		return new double[] {out + (up ? inner : outer), out + (up ? outer : inner)};
	}

	@Test
	void oneFaceFromStepToStep() {
		int[][] boxes = {{-900, 50, 200, 420}, {6200, -2300, 6800, -1850}, {-7300, 23000, -6700, 23700}};
		int wedges = 0, joints = 0, fronts = 0;
		for (int[] q : boxes) {
			CityRepository.Loaded d = CityRepository.at(q[0], q[1]);
			for (int b : d.index().buildings(q[0], q[1], q[2], q[3])) {
				House h = Houses.of(d.data(), d.index(), b);
				if (h == null) {
					continue;
				}
				for (Fronts.Front f : h.fronts.all) {
					double[] last = null;
					boolean any = false;
					for (int c = 0; c < f.length(); c++) {
						double[] here = faccia(f, c);
						if (here != null) {
							wedges++;
							any = true;
							assertTrue(Math.abs(here[1] - here[0]) >= 1.0 / CuneoBlock.LUNGO - 1e-9 && Math.abs(here[1] - here[0]) <= 1 + 1e-9);
							if (last != null) {
								joints++;
								assertEquals(last[1], here[0], 1e-9, "a step in the wall at " + f.x(c) + "," + f.z(c));
							}
						}
						last = here;
					}
					fronts += any ? 1 : 0;
				}
			}
		}
		System.out.println("  fronti sbiechi " + fronts + ", colonne con il cuneo " + wedges + ", giunti " + joints);
		assertTrue(wedges > 10_000, "" + wedges);
	}

	@Test
	void theShapes() {
		int n = 0;
		for (int l = 1; l <= CuneoBlock.LUNGO; l++) {
			for (int i = 0; i < l; i++) {
				assertEquals(n++, CuneoBlock.forma(l, i));
			}
		}
		assertEquals(15, n);
	}
}
