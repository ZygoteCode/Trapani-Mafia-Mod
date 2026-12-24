package it.trapanimafia.provincia.fuoco;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.trapanimafia.core.CityCalendar;

import java.util.ArrayList;
import java.util.List;

/**
 * The register of the ground a fire has been over (phase 26 [VF-16], law 353 of 2000, article 10): each comune keeps one, and for years what is written in it cannot become anything else. A year is a cycle of the calendar, as everywhere
 * in the game. Pure: what is kept of it is in {@link DopoIncendio}.
 */
public final class Catasto {
	/** For how many years the use of the ground stays what it was; nothing is built, no beasts and no hunting; no planting is paid with public money. */
	public static final int USO = 15, COSTRUIRE = 10, PASCOLO = 10, FONDI = 5;
	/** From how many hectares on an area is written down; how many are kept. */
	public static final double MINIMO = 0.8;
	static final int TANTE = 60;

	/**
	 * An area.
	 *
	 * @param x, z   its middle; {@code raggio} about how far it goes; {@code px, pz} where one comes to it from the road; {@code ox, oz} where it began
	 * @param seme   the number of the fire: what the inquiry finds comes from it
	 * @param bosco  whether it was a wood, that is planted again
	 */
	public record Area(int id, String comune, String contrada, int x, int z, int raggio, int px, int pz, int way, int ox, int oz, long giorno, double ora, double ettari, long seme, boolean bosco) {
		public static final Codec<Area> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.INT.fieldOf("id").forGetter(Area::id), Codec.STRING.fieldOf("comune").forGetter(Area::comune), Codec.STRING.fieldOf("contrada").forGetter(Area::contrada),
				Codec.INT.fieldOf("x").forGetter(Area::x), Codec.INT.fieldOf("z").forGetter(Area::z), Codec.INT.fieldOf("raggio").forGetter(Area::raggio), Codec.INT.fieldOf("px").forGetter(Area::px), Codec.INT.fieldOf("pz").forGetter(Area::pz),
				Codec.INT.fieldOf("way").forGetter(Area::way), Codec.INT.fieldOf("ox").forGetter(Area::ox), Codec.INT.fieldOf("oz").forGetter(Area::oz), Codec.LONG.fieldOf("giorno").forGetter(Area::giorno), Codec.DOUBLE.fieldOf("ora").forGetter(Area::ora), Codec.DOUBLE.fieldOf("ettari").forGetter(Area::ettari), Codec.LONG.fieldOf("seme").forGetter(Area::seme),
				Codec.BOOL.fieldOf("bosco").forGetter(Area::bosco)).apply(i, Area::new));

		/** How many years a constraint still has on a day, 0 when it is over. */
		public int restano(int years, long day) {
			long left = giorno + (long) years * CityCalendar.CYCLE - day;
			return left <= 0 ? 0 : (int) ((left + CityCalendar.CYCLE - 1) / CityCalendar.CYCLE);
		}

		/** Whether somebody inquires into it: into those of the woods always, into the others in two cases of five. */
		public boolean indagine() {
			return bosco || Math.floorMod(seme >> 9, 100L) < 40;
		}

		/** Whether the cards are on the ground: from an hour and a half after it was out until the evening of the second day. */
		public boolean cartellini(long day, double hour) {
			double gone = (day - giorno) * 24 + hour - ora;
			return indagine() && gone >= 1.5 && day <= giorno + 2 && hour >= 7 && hour < 19.5;
		}

		public boolean tocca(double ax, double az, double within) {
			return Math.hypot(ax - x, az - z) < raggio + within;
		}
	}

	private Catasto() {
	}

	/** Those that still count on a day. */
	public static List<Area> valide(List<Area> all, long day) {
		return all.stream().filter(a -> a.restano(USO, day) > 0).toList();
	}

	/** One more: the oldest make room. */
	public static List<Area> scrivi(List<Area> all, Area a, long day) {
		List<Area> out = new ArrayList<>(valide(all, day));
		out.add(a);
		while (out.size() > TANTE) {
			out.removeFirst();
		}
		return List.copyOf(out);
	}

	/** The area a piece of ground is in, the last one that has burnt; null for none. */
	public static Area su(List<Area> all, double x, double z, double within, long day) {
		Area best = null;
		for (Area a : all) {
			if (a.restano(USO, day) > 0 && a.tocca(x, z, within) && (best == null || a.giorno > best.giorno)) {
				best = a;
			}
		}
		return best;
	}
}
