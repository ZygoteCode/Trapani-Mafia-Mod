package it.trapanimafia.provincia.pompieri;

import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.city.CityEnums.BuildingKind;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.live.SetUps;

import java.util.ArrayList;
import java.util.List;

/**
 * An old house that nobody may sleep in for some days (phase 26 [VF-27]): the order of the Comune on the door, the shores against the wall, and for each household a bed somewhere else, always. Nothing comes down, and
 * nothing that is protected is ever touched. Pure.
 */
public final class Dissesto {
	/** How many days the works last; how far away the beds are looked for, in blocks. */
	public static final int GIORNI = 10;
	static final int VICINO = 1_400;

	/** Where one sleeps in the meantime. */
	public enum Alloggio {
		ALBERGO, PARROCCHIA, PARENTI, COMUNE;

		public String id() {
			return name().toLowerCase(java.util.Locale.ROOT);
		}
	}

	/** A house that has been left: its door, the way out of it, the town and the street, since when; the door of where they sleep, or 0,0 when it is not on the map. Saved as its fields. */
	public static final class Casa {
		public int x, z, wx, wz, ax, az;
		public String comune = "", via = "";
		public long dal;

		public boolean attiva(long day) {
			return day >= dal && day < dal + GIORNI;
		}

		public String id() {
			return x + "_" + z;
		}
	}

	private Dissesto() {
	}

	/** What is never among them: only houses people live in, and nothing of what everybody comes to. */
	static boolean protetto(BuildingKind kind) {
		return switch (kind) {
			case GENERIC, RESIDENTIAL, HOUSE, APARTMENTS, TERRACE -> false;
			default -> true;
		};
	}

	/** Where a household goes: there is always a place. {@code hotel} whether there is one near. */
	public static Alloggio alloggio(long household, boolean hotel) {
		int pick = (int) Math.floorMod(CityHash.mix(household * 0x9E37L + 27), 100L);
		return pick < 30 ? Alloggio.PARENTI : pick < 45 ? Alloggio.PARROCCHIA : hotel && pick < 85 ? Alloggio.ALBERGO : Alloggio.COMUNE;
	}

	/** What stays before the house while they work: as the crew has left it. */
	static List<SetUps.SetUp> cose(Casa h) {
		Posto p = new Posto(Caso.CREPA, h.x, h.z, h.wx, h.wz, new double[] {0, 0, 0, 1}, 0, 0, 0, List.of(), List.of(), h.via, null);
		List<Scena.Cosa> all = new ArrayList<>(Scena.tutte(p).stream().filter(c -> c.via() > Scena.FINE && !c.pezzo().equals("valigie_sgombero")).toList());
		int x = h.x + 4 * h.wx, z = h.z + 4 * h.wz;
		all.add(new Scena.Cosa("nastro_vvf", x, CityTerrain.standY(x, z), z, Scena.verso(-h.wx, -h.wz), 0, Scena.RESTA));
		return Scena.cose("vvf/sgombero/" + h.id(), all);
	}
}
