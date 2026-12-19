package it.trapanimafia.world.gen.monument;

import it.trapanimafia.world.TerrainModel;
import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.gen.Built;

import java.util.List;

/**
 * Who is in port (TF-21). The berths are the real ones: the ferry along the Molo della Sanità, opened again in 2026, with the Banchina Garibaldi on the other side
 * of it left to the cruise ships (live/mare/Navigazione); the hydrofoils between the
 * fingers of the Stazione Marittima, the trawlers in the fishing harbour under the Colombaia road, the ships up in the
 * floating dock; the machines and the lights stand where OSM has them, the containers on the yard of the terminal. Which
 * ships they are is ours, names and all: the names of the islands in the ancient books, and the ones fishermen give.
 */
final class Porto {
	private static final String[] TRAWLERS = {"Nuova Santa Rita", "Due Fratelli", "Stella di Levanzo", "San Vito", "Madre Concetta", "Speranza", "Nonno Turi", "Sant'Alberto",
			"Rosa dei Venti", "Maria Ausiliatrice"};

	private Porto() {
	}

	static void add(CityData data, List<Monument> list) {
		list.add(new Traghetto(-597, 398, "south", "Drepanum"));
		list.add(new Aliscafo(-202, 474, "south", 0, 0, "Phorbantia"));
		list.add(new Aliscafo(-183, 476, "south", 0, 1, "Aegusa"));
		list.add(new Aliscafo(-160, 477, "south", 0, 2, "Hiera"));
		int n = 0;
		// alongside the pier of the fishing harbour, on both its sides, and along the quay of Via Carolina
		for (int k = 0; k < 3; k++) {
			list.add(new Peschereccio(-1324, 362 + 22 * k, "south", 0, n, TRAWLERS[n++]));
		}
		for (int k = 0; k < 3; k++) {
			list.add(new Peschereccio(-1307, 382 + 22 * k, "north", 0, n, TRAWLERS[n++]));
		}
		for (int k = 0; k < 4; k++) {
			list.add(new Peschereccio(-1241, 214 + 23 * k, "south", 0, n, TRAWLERS[n++]));
		}
		list.add(new Schifazzo(-656, 377, "east", "Santa Liberata"));
		// up on the blocks of the floating dock, three metres over the water
		list.add(new Aliscafo(462, 848, "east", 4, 3, "Maretimo"));
		list.add(new Peschereccio(512, 852, "east", 4, 10, "Sacro Cuore"));
		list.add(new Peschereccio(528, 927, "east", 4, 11, "San Liberale"));
		n = 0;
		for (int[] lift : new int[][] {{687, 405, 1}, {766, 449, 0}, {698, 552, 1}, {673, 552, 1}, {383, 412, 1}}) {
			list.add(new Impianto(Impianto.Kind.TRAVEL_LIFT, lift[0], lift[1], lift[2] == 1 ? "north" : "west", ++n));
		}
		list.add(new Impianto(Impianto.Kind.CRANE, 520, 592, "north", 1));
		list.add(new Impianto(Impianto.Kind.CRANE, 578, 900, "west", 2));
		list.add(new Impianto(Impianto.Kind.RED_LIGHT, -1208, 462, "west", 1));
		list.add(new Impianto(Impianto.Kind.RED_LIGHT, -547, 494, "south", 2));
		list.add(new Impianto(Impianto.Kind.RED_LIGHT, -1438, 1350, "west", 3));
		list.add(new Impianto(Impianto.Kind.GREEN_LIGHT, -702, 701, "west", 1));
		list.add(new Impianto(Impianto.Kind.GREEN_LIGHT, -1128, 1362, "west", 2));
		list.add(new Impianto(Impianto.Kind.SOUTH_BUOY, -1012, 551, "south", 1));
		list.add(new Scivolo(data, -1146, 303, "south", 22, 1));
		list.add(new Scivolo(data, -1064, 326, "south", 14, 2));
		list.add(new Scivolo(data, 423, 444, "south", 26, 3));
		for (Object[] quay : new Object[][] {{-505, 404, "south", "Molo della Sanità"}, {-318, 462, "north", "Banchina Garibaldi"}, {-150, 468, "south", "Stazione Marittima"},
				{30, 482, "north", "Banchina Marinella"}, {-344, 868, "north", "Molo Ronciglio"}, {-1230, 236, "east", "Porto peschereccio"}, {500, 592, "north", "Banchina Isolella"}}) {
			list.add(new Cippo((int) quay[0], (int) quay[1], (String) quay[2], (String) quay[3]));
		}
		containers(data, list);
	}

	/** The stacks on the yard of the terminal: rows two by two with room for the lorries between them, where nothing else is built. */
	private static void containers(CityData data, List<Monument> list) {
		Built built = new Built(data, (x0, z0, x1, z1) -> x1 > 420 && x0 < 720 && z1 > 520 && z0 < 680);
		int n = 0;
		for (int[] yard : new int[][] {{450, 612, 560, 646}, {592, 546, 690, 572}}) {
			for (int z = yard[1]; z + 2 <= yard[3]; z += (z - yard[1]) % 9 == 0 ? 2 : 7) {
				for (int x = yard[0]; x + 6 <= yard[2]; x += 7) {
					int high = Monument.hash(x, z, 61) % 5 - 1;
					boolean free = high > 0;
					int ground = TerrainModel.groundBlock(x + 3.5, z + 2.5);
					for (int dz = 0; dz < 2 && free; dz++) {
						for (int dx = 0; dx < 6 && free; dx++) {
							free = data.landMask().isLand(x + dx, z + dz) && !built.at(x + dx, z + dz, 1.5) && TerrainModel.groundBlock(x + dx + 0.5, z + dz + 0.5) == ground;
						}
					}
					if (free) {
						list.add(new Container(x, z, high, ++n));
					}
				}
			}
		}
	}
}
