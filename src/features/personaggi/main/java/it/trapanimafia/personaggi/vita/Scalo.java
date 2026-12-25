package it.trapanimafia.personaggi.vita;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.provincia.Tempo;
import it.trapanimafia.phone.NewsDesk;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.Programme;
import it.trapanimafia.world.CityIndex;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.live.OpenGround;
import it.trapanimafia.world.live.Pieces;
import it.trapanimafia.world.live.SetUps;
import it.trapanimafia.world.signals.Premises;
import it.trapanimafia.world.signals.Premises.Spot;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * The yard of the gozzi (phase 16 [NC-40]): a corner of a quay where one old shipwright still makes the wooden boats of the small fishing. On the stocks there is always one, and it grows: keel and ribs, then the
 * planks, then the paint; every sixteen days it goes into the water and the paper says so. He works in the morning and in the afternoon when it does not rain, and takes on whoever wants to learn
 * (usi.Mestieri).
 */
public final class Scalo {
	/** How long a boat takes, in days. */
	static final int GIORNI = 16;
	/** The ground it needs, across the boat and along it: from, to. */
	private static final int A0 = -4, A1 = 5, F0 = -1, F1 = 6;

	public enum Fase {
		ORDINATE("scafo_ordinate"), FASCIAME("scafo_fasciame"), DIPINTO("scafo_dipinto"), VUOTO(null);

		public final String pezzo;

		Fase(String pezzo) {
			this.pezzo = pezzo;
		}
	}

	/** Where the yard is: the cell of the stern on its left, the way the bow looks (0 north, 1 east, 2 south, 3 west), towards the water. */
	public record Posto(int x, int y, int z, int way) {
		/** A cell so many blocks across, to the right of who looks at the water, and so many towards it. */
		public int[] cella(int across, int ahead) {
			int fx = way == 1 ? 1 : way == 3 ? -1 : 0, fz = way == 2 ? 1 : way == 0 ? -1 : 0;
			return new int[] {x - fz * across + fx * ahead, z + fx * across + fz * ahead};
		}
	}

	/** What stands on the stocks on a day of paint, or on that of the launch, when somebody has ordered the boat (phase 25 [IT-46]); null for the usual one. */
	public static volatile java.util.function.LongFunction<String> ordinato = day -> null;

	private static CityData of;
	private static Posto posto;
	private static Object census;
	private static UUID mastro;

	private Scalo() {
	}

	static void register() {
		SetUps.register(Scalo::setUps);
		Premises.open((x, z) -> {
			Posto p = posto();
			Spot s = p == null ? null : banco(p);
			return s != null && s.x() == x && s.z() == z ? new Premises.Place(0, List.of(s), List.of()) : null;
		});
		Programme.register(Scalo::duty);
		NewsDesk.addSpecial(day -> fase(day) == Fase.VUOTO && fase(day - 1) == Fase.DIPINTO && !CityCalendar.quiet(day) ? "trapani_mafia.news.special.varo_gozzo" : null);
	}

	/** Which boat is on the stocks on a day, one after the other; and the first day of one of them. */
	public static long turno(long day) {
		return Math.floorDiv(day + 3, (long) GIORNI);
	}

	public static long inizio(long turn) {
		return turn * GIORNI - 3;
	}

	/** How far the boat is on a day. */
	public static Fase fase(long day) {
		int d = (int) Math.floorMod(day + 3, (long) GIORNI);
		return d < 6 ? Fase.ORDINATE : d < 12 ? Fase.FASCIAME : d < 15 ? Fase.DIPINTO : Fase.VUOTO;
	}

	/** Whether he is at work at that hour. */
	public static boolean hours(long day, double hour) {
		return CityCalendar.weekday(day) != 6 && !CityCalendar.holiday(day) && !CityCalendar.quiet(day) && Tempo.di(day).pioggia() == 0 && (hour >= 8 && hour < 12.5 || hour >= 15.2 && hour < 18.5);
	}

	/** The flat corner of a quay, free enough, with the water before it; the same one always. Null when there is none. */
	public static synchronized Posto cerca(CityData data, CityIndex index) {
		if (of == data) {
			return posto;
		}
		List<Spot> taken = new ArrayList<>(Reti.spots(data, index));
		taken.addAll(Lenze.spots(data, index));
		Posto best = null;
		int first = Integer.MAX_VALUE;
		for (int[] box : new int[][] {{-1500, 170, -1100, 560}, {200, 280, 900, 640}, {-700, 330, 200, 520}}) {
			for (int z = box[1]; z < box[3]; z += 3) {
				for (int x = box[0]; x < box[2]; x += 3) {
					int order = CityHash.at(x, z, 0x5CA1);
					if (order >= first || !data.landMask().isLand(x, z)) {
						continue;
					}
					for (int way = 0; way < 4; way++) {
						Posto p = new Posto(x, 0, z, way);
						int[] far = p.cella(0, F1 + 5), farther = p.cella(1, F1 + 10), a = p.cella(A0, F0), b = p.cella(A1, F1);
						if (data.landMask().isLand(far[0], far[1]) || data.landMask().isLand(farther[0], farther[1]) || !data.landMask().isLand(a[0], a[1]) || !data.landMask().isLand(b[0], b[1])
								|| taken.stream().anyMatch(s -> Math.hypot(s.x() - far[0], s.z() - far[1]) < 16)) {
							continue;
						}
						int y = OpenGround.level(data, index, a[0], a[1], b[0], b[1], OpenGround.Where.PEOPLE);
						if (y != Integer.MIN_VALUE) {
							best = new Posto(x, y + 1, z, way);
							first = order;
							break;
						}
					}
				}
			}
		}
		of = data;
		posto = best;
		return best;
	}

	/** Where it is, or null. */
	public static Posto posto() {
		CityRepository.Loaded city = CityRepository.get();
		return city == null ? null : cerca(city.data(), city.index());
	}

	/** Where he stands: between the bench and the boat, looking at the boat. */
	public static Spot banco(Posto p) {
		int[] at = p.cella(3, 2);
		return new Spot(at[0], p.y, at[1], p.way + 3 & 3, false);
	}

	static List<SetUps.SetUp> setUps(long day) {
		Posto p = posto();
		if (p == null) {
			return List.of();
		}
		List<SetUps.SetUp> out = new ArrayList<>();
		Fase f = fase(day);
		String own = f == Fase.DIPINTO || f == Fase.VUOTO ? ordinato.apply(day) : null, there = own == null ? f.pezzo : own;
		if (there != null) {
			out.add(new SetUps.SetUp("scalo/" + there, p.x, p.z, 0, 24, () -> new Pieces().add(there, p.x, p.y, p.z, p.way).blocks()));
		}
		int[] bench = p.cella(4, 1), pot = p.cella(4, 4), pile = p.cella(-3, 4);
		out.add(new SetUps.SetUp("scalo/banco", bench[0], bench[1], 0, 24, () -> new Pieces().add("banco_ascia", bench[0], p.y, bench[1], p.way + 3 & 3).blocks()));
		out.add(new SetUps.SetUp("scalo/tavole", pile[0], pile[1], 0, 24, () -> new Pieces().add("catasta_tavole", pile[0], p.y, pile[1], p.way + 1 & 3).blocks()));
		if (f != Fase.ORDINATE && hours(day, 10)) {
			out.add(new SetUps.SetUp("scalo/pece", pot[0], pot[1], 7.8, 18.6, () -> new Pieces().add("pentola_pece", pot[0], p.y, pot[1], p.way + 3 & 3).blocks()));
		}
		return out;
	}

	/** Who he is: a man past fifty, the same one as long as he lives. */
	public static UUID mastro() {
		var now = ResidentsFeature.census();
		if (census != now || now != null && (mastro == null || now.get(mastro) == null || !now.get(mastro).alive)) {
			census = now;
			mastro = null;
			long first = Long.MAX_VALUE;
			for (Resident r : now == null ? List.<Resident>of() : now.residents()) {
				long order = CityHash.mix(r.id().getMostSignificantBits() ^ 0x5CA10L);
				if (r.alive && !r.identity().female() && r.identity().age() >= 52 && r.identity().age() < 78 && (r.profession() == Profession.OPERAIO || r.profession() == Profession.PENSIONATO) && order < first) {
					first = order;
					mastro = r.id();
				}
			}
		}
		return mastro;
	}

	/** Whether somebody is the shipwright, at his bench at this hour. */
	public static boolean lavora(Resident r, long day, double hour) {
		return r.id().equals(mastro()) && hours(day, hour) && posto() != null;
	}

	private static Programme.Duty duty(Resident r, long day, double hour) {
		if (r.identity().female() || !hours(day, hour) || !lavora(r, day, hour)) {
			return null;
		}
		Spot s = banco(posto());
		return new Programme.Duty(Activity.WORK, s.x(), s.z());
	}
}
