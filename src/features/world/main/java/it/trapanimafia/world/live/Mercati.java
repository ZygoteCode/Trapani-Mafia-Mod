package it.trapanimafia.world.live;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.HolyWeek;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.world.CityIndex;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.live.Fair.Stall;

import java.util.ArrayList;
import java.util.List;

/**
 * The weekly markets of the towns of the province (phase 20 [PV-24]): one morning a week, in a square or on a car park, two rows of stalls that look at each other. The traders go round:
 * three companies, each with a town for every working day, so that who sold cheese in Partanna on Monday sells it in Castelvetrano on Tuesday and is never in two places. Where the stalls
 * stand is found once on the map ({@link #trova}, MercatiTest writes comuni/mercati.json) and kept as data.
 * <p>
 * The day is the real one where it could be found (a public list of the weekly markets, 2021-2026), else one of the game: {@link Mercato#vero}.
 */
public final class Mercati {
	/** What each trader of a company sells, always the same; the third is the stall of the town itself, with what it is known for. */
	private static final String[] MERCI = {"frutta", "abiti", "tipico", "formaggi", "casalinghi", "verdura", "scarpe", "dolciumi", "pesce", "abiti", "stoffe", "olive", "frutta", "borse", "giocattoli", "abiti", "casalinghi",
			"verdura", "stoffe", "scarpe", "formaggi", "abiti", "dolciumi", "borse"};
	public static final int TIPICO = 2;
	/** From when to when they sell. */
	public static final double APRE = 7.4, CHIUDE = 13.2;

	/**
	 * One.
	 *
	 * @param giorno the day of the week, 0 on Monday
	 * @param giro   which company comes, from 0 to 2
	 * @param banchi the stalls: x, y, z, the side of the customers, the lane
	 * @param mio    the place that is let to whoever asks, the same way
	 */
	public record Mercato(String comune, int giorno, boolean vero, int giro, List<int[]> banchi, int[] mio, Fair fiera) {
		/** Whether it is held: its day of the week, but not at Easter nor on the feast of the patron of the town. */
		public boolean oggi(long day) {
			return tiene(comune, giorno, day);
		}

		/** What one of its stalls is made of. */
		public java.util.Map<net.minecraft.core.BlockPos, net.minecraft.world.level.block.state.BlockState> allestimento(Stall s) {
			return fiera.blocks(s);
		}

		/** The first day from one on when it is. */
		public long prossimo(long day) {
			for (long d = day; d < day + 28; d++) {
				if (oggi(d)) {
					return d;
				}
			}
			return day;
		}
	}

	private static volatile List<Mercato> all = List.of();

	private Mercati() {
	}

	static void register() {
		if (!all.isEmpty()) {
			return;
		}
		List<Mercato> out = new ArrayList<>();
		for (JsonElement e : Comuni.json("mercati").getAsJsonArray("mercati")) {
			JsonObject o = e.getAsJsonObject();
			String town = o.get("comune").getAsString();
			List<int[]> at = new ArrayList<>();
			for (JsonElement b : o.getAsJsonArray("banchi")) {
				at.add(numbers(b.getAsJsonArray()));
			}
			int day = o.get("giorno").getAsInt();
			Fair f = new Fair("mercato_" + town, town, d -> tiene(town, day, d), APRE, CHIUDE, (fair, data, index) -> banchi(fair, at), Fairs::stall);
			out.add(new Mercato(town, day, o.get("vero").getAsBoolean(), o.get("giro").getAsInt(), List.copyOf(at), numbers(o.getAsJsonArray("mio")), f));
		}
		all = List.copyOf(out);
		SetUps.register((SetUps.Around) (day, x0, z0, side) -> {
			List<SetUps.SetUp> here = new ArrayList<>();
			for (Mercato m : all) {
				if (m.oggi(day)) {
					for (SetUps.SetUp s : m.fiera.allestimenti(day)) {
						if (s.x() >= x0 && s.x() < x0 + side && s.z() >= z0 && s.z() < z0 + side) {
							here.add(s);
						}
					}
				}
			}
			return here;
		});
	}

	private static boolean tiene(String town, int weekday, long day) {
		return CityCalendar.weekday(day) == weekday && HolyWeek.of(day) != HolyWeek.Phase.EASTER && CityCalendar.cycleDay(day) != Comuni.of(town).patrono().ciclo();
	}

	private static int[] numbers(JsonArray a) {
		int[] out = new int[a.size()];
		for (int k = 0; k < out.length; k++) {
			out[k] = a.get(k).getAsInt();
		}
		return out;
	}

	private static List<Stall> banchi(Fair fair, List<int[]> at) {
		List<Stall> out = new ArrayList<>();
		for (int[] b : at) {
			int n = out.size();
			String goods = MERCI[n % MERCI.length];
			out.add(new Stall(fair, n, n == TIPICO ? goods + "_" + fair.paese : goods, b[0], b[1], b[2], b[3], b[4], false));
		}
		return out;
	}

	public static List<Mercato> tutti() {
		return all;
	}

	/** That of a town, or null: the smallest have none. */
	public static Mercato di(String comune) {
		return all.stream().filter(m -> m.comune.equals(comune)).findFirst().orElse(null);
	}

	/** Where a company is on a day, or null: on a Sunday and on the holidays it rests, and it has a day off when a town is missing. */
	public static Mercato giro(int giro, long day) {
		return all.stream().filter(m -> m.giro == giro && m.oggi(day)).findFirst().orElse(null);
	}

	/** Whether a car park has to be left free now, because the stalls of a town come up on it: from the evening before. */
	public static boolean sgombera(it.trapanimafia.world.city.CityFeatures.Area lot, long day, double hour) {
		for (Mercato m : all) {
			if ((m.oggi(day) && hour < 15 || m.oggi(day + 1) && hour >= 21) && !m.banchi.isEmpty()) {
				int[] first = m.banchi.getFirst(), last = m.banchi.getLast();
				if (lot.shape().containsBlock(first[0], first[2]) || lot.shape().containsBlock(last[0], last[2])) {
					return true;
				}
			}
		}
		return false;
	}

	// ------------------------------------------------------------------ looking for the place

	private static final int LARGO = 460, FILA = 3, PASSO = 4;

	/**
	 * The best place near the middle of a town for so many stalls: along a lane, a row on each side, on ground for people where every stall has its level cells with one behind and two before;
	 * the most stalls, then the nearest. The last of the list is the one to let. Any thread; some seconds.
	 */
	public static List<int[]> trova(CityRepository.Loaded city, int mx, int mz, int most) {
		CityData data = city.data();
		CityIndex index = city.index();
		int side = 2 * LARGO + 1;
		short[] level = new short[side * side];
		for (int k = 0; k < level.length; k++) {
			int x = mx - LARGO + k % side, z = mz - LARGO + k / side;
			level[k] = OpenGround.free(data, index, x, z, OpenGround.Where.PEOPLE) ? (short) CityTerrain.streetY(x, z) : Short.MIN_VALUE;
		}
		List<int[]> best = List.of();
		double worth = 0;
		for (int along = 0; along < 2; along++) { // a lane that goes north and south, or east and west
			for (int cz = -LARGO + 40; cz <= LARGO - 40; cz += 2) {
				for (int cx = -LARGO + 40; cx <= LARGO - 40; cx += 2) {
					if (level[(cz + LARGO) * side + cx + LARGO] == Short.MIN_VALUE) {
						continue;
					}
					List<int[]> here = new ArrayList<>();
					int half = (most / 2 + 1) / 2 * PASSO;
					for (int t = -half; t <= half; t += PASSO) {
						for (int row = 0; row < 2; row++) {
							int way = along == 0 ? row == 0 ? 1 : 3 : row == 0 ? 2 : 0, r = Fair.right(way);
							int x = cx + (along == 0 ? row == 0 ? -FILA : FILA : t + (row == 0 ? 1 : 0)), z = cz + (along == 0 ? t + (row == 0 ? 0 : 1) : row == 0 ? -FILA : FILA);
							int y = Integer.MIN_VALUE;
							boolean fits = true;
							for (int a = 0; a < 2 && fits; a++) {
								for (int b = -1; b <= 2 && fits; b++) {
									int px = x + a * Fair.dx(r) + b * Fair.dx(way) + LARGO, pz = z + a * Fair.dz(r) + b * Fair.dz(way) + LARGO;
									int l = px < 0 || pz < 0 || px >= side || pz >= side ? Short.MIN_VALUE : level[pz * side + px];
									fits = l != Short.MIN_VALUE && (y == Integer.MIN_VALUE || y == l);
									y = l;
								}
							}
							if (fits) {
								here.add(new int[] {mx + x, y, mz + z, way, t < 0 ? 0 : 1});
							}
						}
					}
					double w = Math.min(here.size(), most + 1) - Math.hypot(cx, cz) / 60;
					if (here.size() > 6 && w > worth) {
						worth = w;
						best = here;
					}
				}
			}
		}
		// the nearest to the middle of the lane first, so that a short market is not one half of a long one
		return best.size() <= most + 1 ? best : List.copyOf(best.subList(0, most + 1));
	}
}
