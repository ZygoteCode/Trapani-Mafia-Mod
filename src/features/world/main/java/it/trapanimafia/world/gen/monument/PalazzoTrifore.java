package it.trapanimafia.world.gen.monument;

import it.trapanimafia.world.city.CityFeatures.Building;

import java.util.List;

/**
 * The palace with the three-light windows at the beginning of Via Garibaldi, from its photographs, one of them a postcard with the tram: a great portal under a toothed arch, smaller arches and narrow lights
 * in the tufa of the ground floor over a long seat of stone; above, two floors of three-light windows in pale stone, eight to a floor, a moulding between one and the other. It was built for a bank and a bank
 * it still is: behind the portal the hall with its windows.
 */
final class PalazzoTrifore extends PalazzoObliquo {
	static final long OSM = -19971656L;
	private static final int[] ARCHES = {6, 14}, LIGHTS = {4, 8, 10, 12, 16};

	PalazzoTrifore(List<Building> buildings, int index) {
		super(buildings, index, -294, 95, -293, -260, true, new Storeys(new int[] {6, 12, 18}, PIETRA, TUFO, 5, PIETRA));
		halls.add(new Sala(-291, 79, -274, 99, "trapani_mafia:marmo", NEON, -282, 79));
		for (int k = 0; k < 4; k++) {
			mobilia.window(-277 - 3 * k, 83, "south").block(-279 - 3 * k, 1, 83, PIETRA).block(-279 - 3 * k, 2, 83, VETRO);
			mobilia.seat("sedia_moderna", -279 - 2 * k, 87 + k, "north");
		}
		mobilia.put("eliminacode", -288, 88, "north").put("bancomat", -290, 89, "east").put("schedario", -277, 80, "south").put("schedario", -278, 80, "south").put("pianta_salotto", -290, 80, "south");
	}

	@Override
	public String title() {
		return "Palazzo delle Trifore";
	}

	@Override
	protected int portal() {
		return 1;
	}

	/** Only the portal comes forward: over it the wall goes on by its steps. */
	@Override
	protected int foot() {
		return 6;
	}

	@Override
	public Plaque plaque() {
		return new Plaque(x0 + 7, 3, row(3, 1) + 1, out());
	}

	@Override
	protected void face(int x, Column c) {
		c.own().set(0, TUFO).set(1, one("zoccolo_rua")).fill(2, 5, TUFO).set(6, one("marcapiano_rua")).fill(7, 11, PIETRA).set(12, one("marcapiano_rua")).fill(13, 18, PIETRA).set(19, cap());
		piece(c, x, portal(), 4, 1, 6, "portale_rua");
		for (int arch : ARCHES) {
			piece(c, x, arch, 2, 1, 5, "arco_rua");
		}
		for (int light : LIGHTS) {
			piece(c, x, light, 1, 2, 3, "monofora_rua");
		}
		for (int window = 1; window <= 15; window += 2) {
			piece(c, x, window, 2, 7, 5, "trifora_rua");
			piece(c, x, window, 2, 13, 5, "trifora_rua");
		}
		leaves(x, c);
	}
}
