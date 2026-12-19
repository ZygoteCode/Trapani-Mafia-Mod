package it.trapanimafia.world.gen.monument;

import it.trapanimafia.world.city.CityFeatures.Building;

import java.util.List;

/**
 * Palazzo Milo on Via Garibaldi, of 1688, from its photographs: ochre plaster in bands below, arches with green doors; the portal of grey stone with a mask in its key, and over it the round-bellied balcony,
 * the window between two pilasters that curl, the arms in the broken gable; the other balconies of the noble floor on both sides, a toothed cornice over them all. The carriage way leads to the courtyard;
 * beside it the library of the province and the museum of printing, which are really there.
 */
final class PalazzoMilo extends PalazzoObliquo {
	static final long OSM = 740696947L;
	private static final int[] BAYS = {1, 4, 9, 12};

	PalazzoMilo(List<Building> buildings, int index) {
		super(buildings, index, -104, 11, -104, -77, false, new Storeys(new int[] {6, 13}, CREMA, "trapani_mafia:fasce_ocra", 5, CREMA));
		String lantern = LANTERNA;
		// the carriage way, and at its end the arch towards the courtyard
		halls.add(new Sala(-93, 0, -88, 15, LASTRE, lantern, -88, 12, -88, 13, -88, 14, -88, 7, -93, 9));
		halls.add(new Sala(-88, 11, -85, 15, LASTRE, lantern, -88, 12, -88, 13, -88, 14, -85, 12, -85, 13, -85, 14));
		// the library on the left of who comes in, the museum on the right
		halls.add(new Sala(-88, -4, -77, 10, "minecraft:spruce_planks", lantern, -88, 7));
		halls.add(new Sala(-103, 0, -93, 19, "trapani_mafia:pavimento_cotto", lantern, -93, 9));
		for (int k = 0; k < 4; k++) {
			mobilia.put("libreria_noce", -86 + 2 * k, 1, 9, "north", 1, 2).put("libreria_noce", -85 + 2 * k, 1, 9, "north", 1, 2);
		}
		mobilia.put("tavolo_noce", -82, 5, "north").put("tavolo_noce", -81, 5, "north").put("tavolo_libri", -79, 3, "north");
		mobilia.seat("sedia_impagliata", -82, 4, "south").seat("sedia_impagliata", -81, 6, "north").seat("sedia_impagliata", -80, 3, "east").desk(-85, 5, "west");
		mobilia.put("banco_lavoro", -99, 1, 13, "south", 2, 1).put("menabo", -96, 2, 17, "north", 2, 1).put("pila_giornali", -95, 13, "north").put("leggio", -96, 10, "north").put("banco_lavoro", -96, 1, 14, "south", 2, 1);
		mobilia.post(-99, 12, "south").waits(-95, 11, "south").waits(-97, 11, "west");
	}

	@Override
	public String title() {
		return "Palazzo Milo";
	}

	@Override
	protected int portal() {
		return 6;
	}

	@Override
	public Plaque plaque() {
		return new Plaque(x0 + 11, 2, row(5, 1) - 1, out());
	}

	@Override
	protected void face(int x, Column c) {
		c.own().set(0, LISCIA).fill(1, 5, storeys.base()).set(6, one("marcapiano_milo")).fill(7, 12, CREMA).set(13, PIETRA).set(14, cap());
		piece(c, x, portal(), 4, 1, 6, "portale_milo");
		piece(c, x, portal(), 4, 7, 6, "balcone_milo");
		for (int bay : BAYS) {
			piece(c, x, bay, 2, 1, 5, "arco_milo");
			piece(c, x, bay, 2, 6, 6, "finestra_milo");
		}
		leaves(x, c);
	}

	/** The two lanterns on their curled arms beside the portal. */
	@Override
	protected void over(int x, int z, Column c) {
		int step = step(x), k = Math.floorMod(x, 2);
		if ((step == 5 && k == 1 || step == 8 && k == 0) && across(x) && depth(x, z, 1) == -1) {
			c.set(5, "trapani_mafia:lanterna_braccio[facing=" + out() + "]");
		}
	}
}
