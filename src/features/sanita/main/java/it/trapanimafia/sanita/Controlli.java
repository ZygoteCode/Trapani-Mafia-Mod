package it.trapanimafia.sanita;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.personaggi.CitizenAccessories;
import it.trapanimafia.realestate.InServizio;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Abito;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.live.Lidi;
import it.trapanimafia.world.live.Pieces;
import it.trapanimafia.world.live.SetUps;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * The inspections of the health service (phase 27 [OS-29]): on some days of the summer the cart of a beach has its refrigerator off, somebody with a notebook comes in the morning, a board says it opens
 * again tomorrow, and it does. Only carts the game has made up: no real shop is ever told about like this. The choice of the days is pure.
 */
public final class Controlli {
	/** One cart in so many, every day; when who inspects is there. */
	private static final int UNO_SU = 38;
	private static final double DALLE = 9.3, ALLE = 11.4;
	private static final Set<String> DETTO = new HashSet<>();

	private Controlli() {
	}

	static void clear() {
		DETTO.clear();
	}

	/** Whether the cart of a stretch of beach is shut on a day. */
	public static boolean fermo(int x, int z, long day) {
		return Lidi.bathing(day) && Math.floorMod(CityHash.mix(x * 73_856_093L ^ z * 19_349_663L ^ day * 83_492_791L), (long) UNO_SU) == 0;
	}

	/** Whether the cart one stands at is shut today. */
	static boolean chiuso(int x, int z, long day) {
		List<Lidi.Stretch> all = Lidi.note(x, z);
		return all != null && all.stream().anyMatch(s -> s.carretto != null && Math.hypot(s.carretto.x() - x, s.carretto.z() - z) < 5 && fermo(s.x, s.z, day));
	}

	static List<SetUps.SetUp> cartelli(long day, int x0, int z0, int side) {
		if (!Lidi.bathing(day)) {
			return List.of();
		}
		List<Lidi.Stretch> all = Lidi.note(x0 + side / 2, z0 + side / 2);
		if (all == null) {
			return null;
		}
		List<SetUps.SetUp> out = new ArrayList<>();
		for (Lidi.Stretch s : all) {
			if (s.carretto == null || s.carretto.x() < x0 || s.carretto.x() >= x0 + side || s.carretto.z() < z0 || s.carretto.z() >= z0 + side || !fermo(s.x, s.z, day)) {
				continue;
			}
			int way = s.carretto.way(), x = s.carretto.x() + s.carretto.dx() * 3, z = s.carretto.z() + s.carretto.dz() * 3;
			out.add(new SetUps.SetUp(SetUps.FAR + "casi/controllo/" + s.x + "/" + s.z, x, z, DALLE + 0.6, 24, () -> new Pieces().add("cartello_sanificazione", x, CityTerrain.standY(x, z), z, way).blocks()).vicino(2));
		}
		return out;
	}

	/** Every two seconds: who inspects, beside the cart, writes. */
	static void tick(ServerLevel city) {
		long clock = city.getServer().overworld().getOverworldClockTime(), day = CityCalendar.day(clock);
		double hour = CityCalendar.hour(clock);
		if (hour < DALLE || hour >= ALLE || !Lidi.bathing(day)) {
			return;
		}
		for (ServerPlayer p : city.players()) {
			List<Lidi.Stretch> all = Lidi.note(p.getBlockX(), p.getBlockZ());
			for (Lidi.Stretch s : all == null ? List.<Lidi.Stretch>of() : all) {
				if (s.carretto == null || Math.hypot(s.carretto.x() - p.getX(), s.carretto.z() - p.getZ()) > 60 || !fermo(s.x, s.z, day)) {
					continue;
				}
				int x = s.carretto.x() + s.carretto.dx() * 2 + s.carretto.dz(), z = s.carretto.z() + s.carretto.dz() * 2 + s.carretto.dx();
				CittadinoEntity e = InServizio.tiene(city, "sanita/controllo/" + s.x + "/" + s.z, x, z, Abito.ABITO_SCURO, Accessorio.TACCUINO);
				if (e != null) {
					CitizenAccessories.part(e, Abito.ABITO_SCURO, null, Accessorio.TACCUINO, null, Gesto.SCRIVE);
					if (e.distanceTo(p) < 9 && DETTO.add(day + "/" + s.x + "/" + p.getUUID())) {
						Emergenze.dice(e, "trapani_mafia.casi.controllo." + Math.floorMod(day + s.x, 3L));
					}
				}
			}
		}
	}
}
