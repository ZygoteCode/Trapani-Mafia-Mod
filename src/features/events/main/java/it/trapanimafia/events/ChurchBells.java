package it.trapanimafia.events;

import it.trapanimafia.world.CityLocator;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.city.CityEnums.Landmark;
import it.trapanimafia.world.geo.TrapaniGrid;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * The bells of the real churches of the old town: at noon twelve strokes, in the evening (19:00) seven, slow and
 * deep, heard by the players nearby. A church whose bells are already ringing is not started again.
 */
public final class ChurchBells {
	static final Landmark[] CHURCHES = {Landmark.CATTEDRALE_SAN_LORENZO, Landmark.CHIESA_PURGATORIO, Landmark.CHIESA_COLLEGIO_GESUITI,
			Landmark.SANTUARIO_ANNUNZIATA, Landmark.CHIESA_SAN_FRANCESCO, Landmark.CHIESA_SANT_AGOSTINO, Landmark.CHIESA_SAN_DOMENICO};
	private static final int GAP_TICKS = 34;
	private static final double HEARD_FROM = 160;

	private record Ringing(BlockPos at, int strokesLeft, long nextTick) {
	}

	private static final List<Ringing> RINGING = new ArrayList<>();
	private static long lastHourRung = -1;

	private ChurchBells() {
	}

	/** Strokes for an hour of the day (noon 12, evening 7), or 0. */
	static int strokesAt(int hour) {
		return switch (hour) {
			case 12 -> 12;
			case 19 -> 7;
			default -> 0;
		};
	}

	/** Every tick: starts the bells on the hour, plays the strokes due. */
	static void tick(ServerLevel city, long day, double hour) {
		int h = (int) Math.floor(hour);
		long key = day * 24 + h;
		if (hour - h < 0.05 && key != lastHourRung && strokesAt(h) > 0) {
			if (h == 12 && it.trapanimafia.core.CityCalendar.holiday(day)) {
				lastHourRung = key;
				ring(city, 24); // a festive peal for the patron saint
				return;
			}
			lastHourRung = key;
			ring(city, strokesAt(h));
		}
		long now = city.getGameTime();
		Iterator<Ringing> it = RINGING.iterator();
		List<Ringing> next = new ArrayList<>();
		while (it.hasNext()) {
			Ringing r = it.next();
			if (now < r.nextTick()) {
				continue;
			}
			city.playSound(null, r.at(), SoundEvents.BELL_BLOCK, SoundSource.AMBIENT, 4.0f, 0.55f + city.getRandom().nextFloat() * 0.05f);
			it.remove();
			if (r.strokesLeft() > 1) {
				next.add(new Ringing(r.at(), r.strokesLeft() - 1, now + GAP_TICKS));
			}
		}
		RINGING.addAll(next);
	}

	/** Rings the churches that have a player within earshot. @return how many churches ring */
	public static int ring(ServerLevel city, int strokes) {
		CityRepository.Loaded loaded = CityRepository.get();
		if (loaded == null) {
			return 0;
		}
		int n = 0;
		for (Landmark church : CHURCHES) {
			int[] at = CityLocator.landmarkCentroid(loaded, church);
			if (at == null) {
				continue;
			}
			BlockPos pos = new BlockPos(at[0], it.trapanimafia.world.CityTerrain.groundY(at[0], at[1]) + 20, at[1]);
			boolean heard = false;
			for (ServerPlayer p : city.players()) {
				if (p.distanceToSqr(at[0], p.getY(), at[1]) < HEARD_FROM * HEARD_FROM) {
					heard = true;
					break;
				}
			}
			if (!heard || RINGING.stream().anyMatch(r -> r.at().equals(pos))) {
				continue;
			}
			RINGING.add(new Ringing(pos, strokes, city.getGameTime() + n * 7L));
			n++;
		}
		return n;
	}

	/** The bells of one church, so many strokes, a little quicker than those of the hours; not while they are ringing already. */
	public static void suona(ServerLevel city, BlockPos at, int strokes) {
		if (RINGING.stream().noneMatch(r -> r.at().equals(at))) {
			RINGING.add(new Ringing(at, strokes, city.getGameTime()));
		}
	}

	static int ringingNow() {
		return RINGING.size();
	}
}
