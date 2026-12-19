package it.trapanimafia.world.city;

import it.trapanimafia.world.city.CityEnums.BuildingKind;
import it.trapanimafia.world.city.CityEnums.Epoch;

/**
 * The storeys of a house from how high it is (TF-3, docs/studi/TRAPANI_FEDELTA_VISIVA.md): the palazzi of the old town have
 * floors of four or five metres, the blocks of flats of the second half of the twentieth century of three and a half, the
 * ground floor with its shops included. Set on the houses of Trapani whose storeys OpenStreetMap gives and whose height the
 * laser has measured: 13.1 metres for three old storeys, 16.8 for four, 17.8 for five new ones, 25.5 for seven.
 * <p>
 * Pure arithmetic, shared by the importer and the generator.
 */
public final class Storeys {
	/** Nobody lives in less: a slab and two metres and a half. */
	public static final int LOWEST = 3;

	private Storeys() {
	}

	/** How many storeys a building has that is {@code height} metres high up to its terrace or its eaves. */
	public static int count(Epoch epoch, BuildingKind kind, int height) {
		double storeys = switch (kind) {
			case CHURCH, CHAPEL, CATHEDRAL, GARAGE, SHED, KIOSK, ROOF, RUINS, GREENHOUSE, SERVICE, SPORTS, STADIUM -> 1;
			case INDUSTRIAL, WAREHOUSE -> works(height);
			case COMMERCIAL, RETAIL -> height / 4.6;
			default -> switch (epoch) {
				case MEDIEVAL, BAROQUE, NINETEENTH -> (height - 1) / 3.95;
				case TWENTIETH -> (height - 0.8) / 3.8;
				case POSTWAR, COUNCIL -> (height - 0.3) / 3.5;
				case VILLAGE -> (height - 0.5) / 3.9;
				case ERICE, COUNTRY -> (height - 0.5) / 3.6;
				case WORKS -> works(height);
			};
		};
		int count = Math.max(1, (int) Math.round(storeys));
		if (count == 1 && height >= 2 * LOWEST && kind != BuildingKind.INDUSTRIAL && dwelling(kind)) {
			count = 2;
		}
		return Math.max(1, Math.min(count, height / LOWEST));
	}

	/** A shed is one great room; only the tall ones have floors. */
	private static double works(int height) {
		return height <= 9 ? 1 : height / 5.0;
	}

	private static boolean dwelling(BuildingKind kind) {
		return switch (kind) {
			case GENERIC, RESIDENTIAL, HOUSE, APARTMENTS, TERRACE, OFFICE, HOTEL, FARM -> true;
			default -> false;
		};
	}

	/**
	 * How high over the street the floors are: the ground floor at 0, the paving of every storey above it, the terrace or the
	 * eaves last. The lower storeys are the higher ones, as the shops and the piano nobile want.
	 */
	public static int[] floors(int count, int height) {
		int n = Math.max(1, Math.min(count, Math.max(1, height / LOWEST)));
		int[] floors = new int[n + 1];
		int each = height / n, more = height % n;
		for (int k = 0; k < n; k++) {
			floors[k + 1] = floors[k] + each + (k < more ? 1 : 0);
		}
		return floors;
	}
}
