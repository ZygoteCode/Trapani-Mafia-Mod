package it.trapanimafia.world.city;

import it.trapanimafia.world.city.CityEnums.Epoch;

import java.util.Map;

/**
 * What the photographs of Wikimedia Commons say of single houses that the data cannot know: the years of their front, where the height
 * alone would make a block of flats of a palace of the eighteen hundreds; the colour of their walls; that all the doors of a long
 * front belong to one palace. A house is here only when a photograph shows it.
 */
public final class CaseViste {
	/**
	 * @param epoch  the grammar of its fronts; null to leave the one the data gives
	 * @param wall   the block of its walls; null to leave one of those of the epoch
	 * @param one    whether all its lots are one palace, alike from end to end
	 * @param walls  the walls of some of its lots, by their number, where the photograph shows more than one colour
	 * @param marina whether it is one of the houses before the harbour: a balcony at every window over the first floor, red awnings on the shops
	 * @param tower  the room on its roof: the lot it stands on, its first and last column, its first and last row; null for none
	 */
	public record Casa(Epoch epoch, String wall, boolean one, Map<Integer, String> walls, boolean marina, int[] tower) {
		Casa(Epoch epoch, String wall, boolean one) {
			this(epoch, wall, one, Map.of(), false, null);
		}

		/** The walls of a lot, or null. */
		public String wall(int lot) {
			return walls.getOrDefault(lot, wall);
		}
	}

	private static final Map<Long, Casa> HOUSES = Map.ofEntries(
			// Viale Regina Elena: the long yellow one with the green shutters
			Map.entry(105139569L, new Casa(Epoch.BAROQUE, "intonaco_paglierino", true)),
			// Via Ammiraglio Staiti: four storeys before the harbour, one half ochre and the other straw, a room on the roof over the western corner
			Map.entry(249632054L, new Casa(Epoch.NINETEENTH, null, false, Map.of(4, "intonaco_ocra", 3, "intonaco_paglierino"), true, new int[] {4, -27, -22, 437, 444})),
			// Palazzo Staiti on Via Garibaldi, in the classical style of the eighteen hundreds: one palace, though the map cuts it in three lots (the page of the Comune, not a photograph)
			Map.entry(-20289569L, new Casa(Epoch.NINETEENTH, "intonaco_crema", true)),
			// Via Osorio, on Piazza Umberto I: five storeys of klinker over a white ground floor
			Map.entry(436309094L, new Casa(Epoch.POSTWAR, "klinker", true)),
			// behind the ferry terminal: ten storeys, sand-coloured, balconies all along
			Map.entry(153881416L, new Casa(Epoch.POSTWAR, "graffiato_avana", true)));

	private CaseViste() {
	}

	/** What is known of a building, or null. */
	public static Casa of(long osmRef) {
		return HOUSES.get(osmRef);
	}

	/** The style of a lot: the same all along a front that is one palace. */
	public static int style(CityFeatures.Building b, int lot) {
		Casa seen = of(b.osmRef());
		return lot < 0 || lot >= b.lots().size() ? 0 : seen != null && seen.one() ? 1 : b.lots().get(lot).style();
	}
}
