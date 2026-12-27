package it.trapanimafia.ombre;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.city.CityEnums.AreaKind;
import it.trapanimafia.world.city.CityEnums.BuildingKind;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import it.trapanimafia.world.gen.CityHash;

import java.util.EnumSet;
import java.util.Set;
import java.util.UUID;

/**
 * An evening on which somebody offers something (phase 30 [DD-7]): when, how often, who, and where never. On a Friday or a Saturday, late, with others; hardly ever. Whoever has said yes is looked for again, more and more; every no halves it, and
 * after three nobody comes any more. Pure, but for the map.
 */
final class Serata {
	/** Out of a hundred: on an evening like any other; at the most; how much more for every time of the last two weeks. */
	static final int OTTO = 8, MASSIMO = 70, ALTRE = 13;
	/** After so many noes in a row nobody looks for one any more. */
	static final int BASTA = 3;
	static final double FINE = 24;

	/** Three ways of saying it. All of them are right. */
	enum No {
		SECCO, IRONICO, SINCERO;

		String id() {
			return name().toLowerCase(java.util.Locale.ROOT);
		}
	}

	/** What has gone on: who offered last, on which day, how many noes in a row since the last yes, how many in all; how the last one was said, until the morning after. */
	record Offerte(String chi, long ultima, int no, int detti, String come) {
		static final Offerte NESSUNA = new Offerte("", Long.MIN_VALUE / 2, 0, 0, "");
		static final Codec<Offerte> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.STRING.optionalFieldOf("chi", "").forGetter(Offerte::chi), Codec.LONG.optionalFieldOf("ultima", Long.MIN_VALUE / 2).forGetter(Offerte::ultima),
				Codec.INT.optionalFieldOf("no", 0).forGetter(Offerte::no), Codec.INT.optionalFieldOf("detti", 0).forGetter(Offerte::detti),
				Codec.STRING.optionalFieldOf("come", "").forGetter(Offerte::come)).apply(i, Offerte::new));

		Offerte offre(String who, long day) {
			return new Offerte(who, day, no, detti, "");
		}

		Offerte dettoNo(No how) {
			return new Offerte(chi, ultima, no + 1, detti + 1, how.id());
		}

		Offerte dettoSi() {
			return new Offerte(chi, ultima, 0, detti, "");
		}

		/** The morning after has been. */
		Offerte passata() {
			return new Offerte(chi, ultima, no, detti, "");
		}

		/** Whether whoever offered has thought it over: only after somebody who said that they were afraid, one time in three. */
		boolean ciHaPensato(long day) {
			return day > ultima && come.equals(No.SINCERO.id()) && Math.floorMod(CityHash.mix(chi.hashCode() * 31L + ultima), 3L) == 0;
		}
	}

	private Serata() {
	}

	/** Whether somebody who has said yes is being looked for. */
	static boolean cercato(Offerte o, Stato s, long day) {
		return s.volteIn(day, 14) > 0 && o.no < BASTA;
	}

	/** Whether it is one of those evenings at all: late on a Friday or a Saturday; for who is looked for, any evening from nine. Never on a day that is of something else. */
	static boolean ora(long day, double hour, boolean wanted) {
		int week = CityCalendar.weekday(day);
		return !CityCalendar.solemn(day) && !CityCalendar.quiet(day) && CityCalendar.cycleDay(day) != CityCalendar.MORTI_DAY && (wanted ? hour >= 21 : (week == 4 || week == 5) && hour >= 22) && hour < FINE;
	}

	/** How likely it is on an evening, out of a hundred. */
	static int quanto(Offerte o, Stato s, long day) {
		return cercato(o, s, day) ? Math.min(MASSIMO, OTTO + ALTRE * s.volteIn(day, 14)) >> o.no : OTTO;
	}

	static boolean tocca(UUID who, long day, int chance) {
		return Math.floorMod(CityHash.mix(who.getLeastSignificantBits() ^ day * 0x0FFE27AL), 100L) < chance;
	}

	/** At which hour, when it is so. */
	static double quando(UUID who, long day, boolean wanted) {
		double from = wanted ? 21 : 22;
		return from + 0.1 + Math.floorMod(CityHash.mix(who.getMostSignificantBits() ^ day * 31), 100L) / 100.0 * (FINE - from - 0.7);
	}

	/** Who could be the one: a grown-up of about that age, of no family and no force. Whatever they do for a living. */
	static boolean adatto(Resident r) {
		return r.alive && r.faction.isEmpty() && r.identity().age() >= 19 && r.identity().age() <= 42 && !r.profession().lawEnforcement() && r.profession() != Profession.PRETE;
	}

	// ------------------------------------------------------------------ where never

	private static final Set<BuildingKind> MAI = EnumSet.of(BuildingKind.CHURCH, BuildingKind.CHAPEL, BuildingKind.CATHEDRAL, BuildingKind.MONASTERY, BuildingKind.SCHOOL, BuildingKind.HOSPITAL);
	/** How far from the door of a church; from a school, a playground, a place where the sick or the dead are. */
	static final double CHIESA = 12, SCUOLA = 40;

	/** Not in a church nor before it, not near a school, nor where children play, nor where somebody is ill or at rest. */
	static boolean vietato(CityRepository.Loaded l, double x, double z) {
		if (l == null) {
			return true;
		}
		int bx = (int) Math.floor(x), bz = (int) Math.floor(z), r = (int) SCUOLA;
		for (int b : l.index().buildings(bx - r, bz - r, bx + r, bz + r)) {
			var house = l.data().buildings().get(b);
			if (MAI.contains(house.kind())) {
				double far = house.shape().containsBlock(bx, bz) ? 0 : house.shape().distanceToEdge(bx * 10 + 5, bz * 10 + 5) / 10;
				if (far < (house.kind() == BuildingKind.SCHOOL || house.kind() == BuildingKind.HOSPITAL ? SCUOLA : CHIESA)) {
					return true;
				}
			}
		}
		for (int a : l.index().areas(bx - r, bz - r, bx + r, bz + r)) {
			var area = l.data().areas().get(a);
			if ((area.kind() == AreaKind.PLAYGROUND || area.kind() == AreaKind.CEMETERY) && (area.shape().containsBlock(bx, bz) || area.shape().distanceToEdge(bx * 10 + 5, bz * 10 + 5) / 10 < SCUOLA)) {
				return true;
			}
		}
		return l.data().pois().stream().anyMatch(p -> {
			double far = Math.hypot(p.blockX() - x, p.blockZ() - z);
			if (p.kind() == PoiKind.SCHOOL || p.kind() == PoiKind.KINDERGARTEN) {
				return far < SCUOLA;
			}
			if (p.kind() != PoiKind.PLACE_OF_WORSHIP || far > 70) {
				return false;
			}
			int[] before = it.trapanimafia.events.chiesa.Parrocchie.di(l, p).sagrato(); // some churches are not marked as such on the map: their door is known all the same
			return far < CHIESA || Math.hypot(before[0] + 0.5 - x, before[1] + 0.5 - z) < CHIESA;
		});
	}
}
