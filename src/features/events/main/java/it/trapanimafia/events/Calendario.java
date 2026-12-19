package it.trapanimafia.events;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.DailyEvents;
import it.trapanimafia.events.processioni.Gruppo;
import it.trapanimafia.events.processioni.Percorso;
import it.trapanimafia.events.processioni.Rito;
import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.personaggi.CitizenAccessories;
import it.trapanimafia.phone.NewsDesk;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Census;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.Programme;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.city.CityEnums.AreaKind;
import it.trapanimafia.world.city.CityFeatures.Area;
import it.trapanimafia.world.city.Polygon2;
import it.trapanimafia.world.gen.CityHash;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/**
 * The rest of the year in the cycle of 28 days (phase 11 [1, 13, 15, 18, 19]; docs/studi/CULTURA_SICILIANA.md, 1 and 7):
 * <ul>
 * <li>day 1, Carnival: the children in masks in the afternoon, the confetti in the old town (the client), cassatelle at the bar;</li>
 * <li>day 2, a Friday of Lent: the «scinnuta» of one of the twenty groups of the Misteri, who go down into the church for the mass while outside the drums
 * beat, muffled, and the people of its guild wait at the door;</li>
 * <li>day 3, San Giuseppe: who made a vow goes from door to door with a branch of laurel asking for the offerings («San Giusippuzzu, ci dati nenti?»);</li>
 * <li>day 17, the 15th of August at dawn: the pilgrimage on foot from the Cathedral to the Sanctuary of the Annunziata, along the way of the carro of
 * Sant'Alberto, backwards;</li>
 * <li>day 23, the Dead: the children with the basket the dead brought them in the night, the grown-ups to the cemetery with the chrysanthemums;</li>
 * <li>Christmas: two bagpipers walk the old town in the late afternoon playing a pastoral tune of our own.</li>
 * </ul>
 */
final class Calendario {
	static final double SCINNUTA_FROM = 18.5, SCINNUTA_TO = 20, QUESTUA_FROM = 9, QUESTUA_TO = 13, PILGRIMS_FROM = 5, PILGRIMS_TO = 9, MORTI_FROM = 8, MORTI_TO = 11.6,
			BAGPIPES_FROM = 16, BAGPIPES_TO = 19.5;
	/** How fast the pilgrims walk, in blocks an hour, and how many of them in ten residents of the old town go. */
	static final double PILGRIM_PACE = 2300;
	/** A pastoral tune of our own for the bagpipes, note-block pitches (0-24), -1 a rest. */
	private static final int[] PASTORALE = {12, 14, 16, 16, 14, 12, 11, 12, 14, -1, 12, 11, 9, 11, 12, 12, 14, 16, 17, 16, 14, 12, -1, -1};

	private Calendario() {
	}

	static void register() {
		Programme.register(Calendario::duty);
		NewsDesk.addSpecial(day -> switch (CityCalendar.festa(day)) {
			case "carnevale" -> "trapani_mafia.news.special.carnevale";
			case "scinnuta" -> "trapani_mafia.news.special.scinnuta." + group(day).key();
			case "san_giuseppe" -> "trapani_mafia.news.special.san_giuseppe";
			case "morti" -> "trapani_mafia.news.special.morti";
			default -> CityCalendar.cycleDay(day) == CityCalendar.FESTA_DAY ? "trapani_mafia.news.special.pellegrinaggio"
					: CityCalendar.cycleDay(day) == DailyEvents.CHRISTMAS_FROM ? "trapani_mafia.news.special.zampognari" : null;
		});
		ServerTickEvents.END_LEVEL_TICK.register(level -> {
			if (level.dimension() == it.trapanimafia.world.TrapaniWorld.LEVEL) {
				tick(level);
			}
		});
	}

	/** The group of the Misteri whose «scinnuta» it is: a different one each cycle. */
	static Gruppo group(long day) {
		return Gruppo.MISTERI.get((int) Math.floorMod(Math.floorDiv(day, (long) CityCalendar.CYCLE), (long) Gruppo.MISTERI.size()));
	}

	// ------------------------------------------------------------------ who does what

	private static Programme.Duty duty(Resident r, long day, double hour) {
		return switch (CityCalendar.festa(day)) {
			case "scinnuta" -> scinnuta(r, day, hour);
			case "san_giuseppe" -> questua(r, day, hour);
			case "morti" -> morti(r, day, hour);
			case "natale" -> bagpipes(r, day, hour);
			default -> CityCalendar.cycleDay(day) == CityCalendar.FESTA_DAY ? pilgrim(r, day, hour) : null;
		};
	}

	/** The church of the Misteri this year, and its door. */
	private static double[] church() {
		CityRepository.Loaded city = CityRepository.get();
		Percorso way = city == null ? null : Percorso.of(city, Rito.MISTERI.itinerary());
		return way == null ? null : way.point(0, 0);
	}

	private static List<UUID> crowd = List.of();
	private static long crowdDay = Long.MIN_VALUE;

	/** Who waits at the church door: two dozen of the guild of the group, the first two with the drums. */
	static synchronized List<UUID> crowd(long day) {
		Census census = ResidentsFeature.census();
		if (census == null) {
			return List.of();
		}
		if (crowdDay != day) {
			crowdDay = day;
			List<Profession> guild = group(day).ceto;
			crowd = census.residents().stream().filter(r -> r.alive && guild.contains(r.profession()) && r.identity().age() >= 16)
					.sorted(Comparator.comparingLong(r -> CityHash.mix(r.id().getLeastSignificantBits() ^ day)))
					.limit(24).map(Resident::id).toList();
		}
		return crowd;
	}

	private static Programme.Duty scinnuta(Resident r, long day, double hour) {
		if (hour < SCINNUTA_FROM - 0.3 || hour >= SCINNUTA_TO) {
			return null;
		}
		int at = crowd(day).indexOf(r.id());
		double[] door = at < 0 ? null : church();
		if (door == null) {
			return null;
		}
		if (at < 2) {
			return new Programme.Duty(Activity.WORK, (int) Math.floor(door[0]) + (at == 0 ? -2 : 2), (int) Math.floor(door[1]) + 2);
		}
		double angle = Math.PI * (at - 1.5) / 22;
		return new Programme.Duty(Activity.CHURCH, (int) Math.floor(door[0] + Math.cos(angle) * 5), (int) Math.floor(door[1] + 2 + Math.sin(angle) * 4));
	}

	/** Who made a vow to San Giuseppe: women of forty and over, one in sixty, from door to door of their street, a door every quarter of an hour. */
	private static Programme.Duty questua(Resident r, long day, double hour) {
		if (hour < QUESTUA_FROM || hour >= QUESTUA_TO || !r.identity().female() || r.identity().age() < 40
				|| Math.floorMod(CityHash.mix(r.id().getMostSignificantBits() ^ 0x5A61L), 60L) != 0) {
			return null;
		}
		int step = (int) ((hour - QUESTUA_FROM) * 4);
		int side = step % 2 == 0 ? 1 : -1;
		Resident.Home h = r.home();
		return new Programme.Duty(Activity.VISIT, h.doorX() + side * (2 + step * 3 % 23), h.doorZ() + (step % 3) - 1);
	}

	private static Polygon2 cemetery;
	private static Object cemeteryOf;

	/** The cemetery of the town: the largest one on the map. */
	static synchronized Polygon2 cemetery() {
		CityRepository.Loaded city = CityRepository.get();
		if (city == null || cemeteryOf == city.data()) {
			return cemetery;
		}
		cemeteryOf = city.data();
		cemetery = null;
		double best = 0;
		for (Area a : city.data().areas()) {
			if (a.kind() == AreaKind.CEMETERY && a.shape().areaSquareMetres() > best) {
				best = a.shape().areaSquareMetres();
				cemetery = a.shape();
			}
		}
		return cemetery;
	}

	/** On the Dead: the children about their homes with the basket, one grown-up in four of thirty-five and over to the cemetery with the flowers. */
	private static Programme.Duty morti(Resident r, long day, double hour) {
		if (hour < MORTI_FROM || hour >= MORTI_TO) {
			return null;
		}
		int age = r.identity().age();
		long h = CityHash.mix(r.id().getLeastSignificantBits() ^ 0x2D11L);
		if (age >= 4 && age < 12) {
			return new Programme.Duty(Activity.PASSEGGIATA, r.home().doorX() + (int) Math.floorMod(h, 9L) - 4, r.home().doorZ() + (int) Math.floorMod(h >>> 8, 9L) - 4);
		}
		Polygon2 c = age >= 35 && Math.floorMod(h, 4L) == 0 ? cemetery() : null;
		if (c == null) {
			return null;
		}
		// a place among the graves, inside the walls
		double[] mid = c.centroid();
		for (int k = 0; k < 8; k++) {
			long g = CityHash.mix(h + k * 0x9E37L);
			double x = mid[0] + (Math.floorMod(g, 1201L) - 600), z = mid[1] + (Math.floorMod(g >>> 16, 1201L) - 600);
			if (c.contains(x, z)) {
				return new Programme.Duty(Activity.VISIT, (int) Math.floor(x / 10), (int) Math.floor(z / 10));
			}
		}
		return new Programme.Duty(Activity.VISIT, (int) Math.floor(mid[0] / 10), (int) Math.floor(mid[1] / 10));
	}

	private static List<UUID> pipers = List.of();
	private static Object pipersOf;

	/** The two bagpipers: men of the country between fifty and seventy-five, the same every year. */
	static synchronized List<UUID> pipers() {
		Census census = ResidentsFeature.census();
		if (census == null) {
			return List.of();
		}
		if (pipersOf != census) {
			pipersOf = census;
			pipers = census.residents().stream().filter(r -> r.alive && !r.identity().female() && r.identity().age() >= 50 && r.identity().age() <= 75
							&& (r.profession() == Profession.PENSIONATO || r.profession() == Profession.ARTIGIANO))
					.sorted(Comparator.comparingLong(r -> CityHash.mix(r.id().getMostSignificantBits() ^ 0xC1A2L))).limit(2).map(Resident::id).toList();
		}
		return pipers;
	}

	/** Where the bagpipers are: slowly along the way of the Madonna through the old town, back and forth. */
	static double[] bagpipesAt(double hour) {
		CityRepository.Loaded city = CityRepository.get();
		Percorso way = city == null ? null : Percorso.of(city, Rito.MADONNA.itinerary());
		if (way == null) {
			return null;
		}
		double walked = Math.max(0, hour - BAGPIPES_FROM) * 600, length = way.length();
		double s = walked % (2 * length);
		return way.point(s <= length ? s : 2 * length - s, 0);
	}

	private static Programme.Duty bagpipes(Resident r, long day, double hour) {
		int at = pipers().indexOf(r.id());
		if (at < 0 || hour < BAGPIPES_FROM || hour >= BAGPIPES_TO || CityCalendar.cycleDay(day) == CityCalendar.FESTA_DAY) {
			return null;
		}
		double[] p = bagpipesAt(hour);
		return p == null ? null : new Programme.Duty(Activity.WORK, (int) Math.floor(p[0]) + at * 2, (int) Math.floor(p[1]));
	}

	/** Whether somebody walks to the Madonna at dawn: four women in a hundred between eighteen and seventy-five, two men. */
	static boolean pilgrim(Resident r) {
		int age = r.identity().age();
		long h = Math.floorMod(CityHash.mix(r.id().getLeastSignificantBits() ^ 0x0815L), 100L);
		return age >= 18 && age <= 75 && h < (r.identity().female() ? 4 : 2);
	}

	/** Along the way of the carro of Sant'Alberto, backwards: from the Cathedral to the Sanctuary, in groups that leave a few minutes apart. */
	private static Programme.Duty pilgrim(Resident r, long day, double hour) {
		if (hour < PILGRIMS_FROM || hour >= PILGRIMS_TO || !pilgrim(r)) {
			return null;
		}
		CityRepository.Loaded city = CityRepository.get();
		Percorso way = city == null ? null : Percorso.of(city, Rito.ALBERTO.itinerary());
		if (way == null) {
			return null;
		}
		long h = CityHash.mix(r.id().getMostSignificantBits() ^ 0x1508L);
		double start = PILGRIMS_FROM + Math.floorMod(h, 12L) * 0.06;
		double s = way.length() - Math.max(0, hour - start) * PILGRIM_PACE;
		double[] p = way.point(Math.max(0, s), Math.floorMod(h >>> 8, 5L) - 2);
		return new Programme.Duty(s <= 0 ? Activity.CHURCH : Activity.PASSEGGIATA, (int) Math.floor(p[0]), (int) Math.floor(p[1]));
	}

	// ------------------------------------------------------------------ what is heard and held

	private static void tick(ServerLevel city) {
		long clock = city.getOverworldClockTime(), day = CityCalendar.day(clock), now = city.getGameTime();
		double hour = CityCalendar.hour(clock);
		String festa = CityCalendar.festa(day);
		if (festa.equals("scinnuta") && hour >= SCINNUTA_FROM && hour < SCINNUTA_TO - 0.5) {
			List<UUID> who = crowd(day);
			for (int k = 0; k < Math.min(2, who.size()); k++) {
				CittadinoEntity e = ResidentsFeature.director().entityOf(who.get(k));
				if (e != null && e.arrived()) {
					if (now % 100 == 0) {
						CitizenAccessories.part(e, null, null, Accessorio.BACCHETTA, Accessorio.TAMBURO, Gesto.TAMBURO);
					}
					// a slow stroke, muffled, and a roll now and then
					int beat = (int) (now % 120);
					if (k == 0 && beat % 30 == 0) {
						city.playSound(null, e.getX(), e.getY() + 1, e.getZ(), beat == 0 ? EventsFeature.RULLO : EventsFeature.TAMBURO, SoundSource.RECORDS, 1.4f, 0.96f);
					}
				}
			}
		}
		if (festa.equals("natale") && hour >= BAGPIPES_FROM && hour < BAGPIPES_TO) {
			for (UUID id : pipers()) {
				CittadinoEntity e = ResidentsFeature.director().entityOf(id);
				if (e == null) {
					continue;
				}
				if (now % 100 == 7) {
					CitizenAccessories.part(e, null, Accessorio.BERRETTO_LANA, Accessorio.CIARAMEDDA, null, null);
				}
				if (id.equals(pipers().getFirst()) && now % 6 == 0) {
					int beat = (int) ((now / 6) % PASTORALE.length);
					if (PASTORALE[beat] >= 0) {
						city.playSound(null, e.getX(), e.getY() + 1.4, e.getZ(), SoundEvents.NOTE_BLOCK_FLUTE.value(), SoundSource.RECORDS, 1.3f, (float) Math.pow(2.0, (PASTORALE[beat] - 12) / 12.0));
					}
					if (beat % 8 == 0) {
						// the drone of the bag
						city.playSound(null, e.getX(), e.getY() + 1.4, e.getZ(), SoundEvents.NOTE_BLOCK_DIDGERIDOO.value(), SoundSource.RECORDS, 0.9f, 0.5f);
					}
				}
			}
		}
	}

	/** Whether the schools are shut for the Dead (the 2nd of November). */
	static boolean noSchool(long day) {
		return CityCalendar.cycleDay(day) == CityCalendar.MORTI_DAY;
	}

	static {
		// on the Dead the children are at home with their presents
		java.util.function.LongPredicate before = DailyEvents.schoolShut;
		DailyEvents.schoolShut = d -> noSchool(d) || before.test(d);
	}
}
