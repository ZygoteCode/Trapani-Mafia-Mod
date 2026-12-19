package it.trapanimafia.world.gen.interior;

import java.util.ArrayList;
import java.util.List;

/**
 * What changes with the hours inside of a house (LotLife), and the washing on its terrace. First what gives light: the lamps of the ceilings, the televisions, the lamps by the beds, the mirrors of the bathrooms.
 * In the dwellings they are all off in the plan, and the families turn them on when it is their time (LotLife); on the stairs, in
 * the shops and in the offices they are on, as whoever works there leaves them.
 */
final class Lights {
	static final int CEILING = 0, SCREEN = 1, BEDSIDE = 2, MIRROR = 3, WASHING = 4;

	private Lights() {
	}

	/** Which light a block is, or -1. */
	private static int kind(String name) {
		if (name == null || !name.startsWith("trapani_mafia:") && !name.equals("@roof_lamp")) {
			return -1;
		}
		if (name.equals("@roof_lamp") || name.contains("luce=true") || name.startsWith("trapani_mafia:lampadario[") || name.startsWith("trapani_mafia:plafoniera")) {
			return CEILING;
		}
		return name.startsWith("trapani_mafia:televisore[") || name.startsWith("trapani_mafia:tv_tubo[") ? SCREEN : name.startsWith("trapani_mafia:comodino_") ? BEDSIDE
				: name.startsWith("trapani_mafia:specchio_bagno[") ? MIRROR : name.startsWith("trapani_mafia:stenditoio_terrazza[") && name.contains("part=0") ? WASHING : -1;
	}

	private static String off(String name) {
		return name.equals("@roof_lamp") ? "@roof_thin" : name.contains("luce=true") ? name.replace("luce=true", "luce=false") : name.contains("lit=") ? name.replace("lit=true", "lit=false")
				: name.substring(0, name.length() - 1) + ",lit=false]";
	}

	/** Every one of them in a wing, {column, row, kind, number of the room}, the lights of the dwellings turned off. */
	static List<int[]> gather(Interior in, Voxels blocks) {
		List<int[]> out = new ArrayList<>();
		Plot p = in.plot;
		List<String> names = blocks.names();
		int[] kinds = new int[names.size()];
		boolean any = false;
		for (int n = 0; n < kinds.length; n++) {
			kinds[n] = kind(names.get(n));
			any |= kinds[n] >= 0;
		}
		if (!any) {
			return List.of();
		}
		for (int y = 0; y <= blocks.top; y++) {
			int storey = in.storeyAt(y);
			for (int i = 0; i < p.kind.length; i++) {
				int id = blocks.id(i, y);
				int kind = id < kinds.length ? kinds[id] : -1;
				if (kind < 0) {
					continue;
				}
				int room = storey < 0 ? 0 : Math.max(0, in.rooms[storey][i]);
				Space s = room == 0 ? null : in.spaces.get(room - 1);
				if (s != null && s.use.home()) {
					blocks.set(i, y, off(names.get(id)));
				}
				out.add(new int[] {i, y, kind, room});
			}
		}
		return List.copyOf(out);
	}
}
