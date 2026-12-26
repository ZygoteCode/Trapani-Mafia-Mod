package it.trapanimafia.armi;

import it.trapanimafia.armi.Pratiche.Pratica;
import it.trapanimafia.armi.Pratiche.Stato;
import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.realestate.RealEstateService;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Abito;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.sanita.Custodi;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.live.OpenGround;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Before the Questore signs, the Carabinieri ask who one is (phase 29 [AR-10]): on the days of a request for a licence, in the morning or in the late afternoon, one of them talks with a neighbour near the home of who has asked; and the
 * neighbours know about it. Server thread.
 */
final class Accertamenti {
	/** Where they stand near a home: the column of the one who asks, that of the neighbour, the level, which way the first looks. */
	private record Posto(int x, int z, int nx, int nz, int y, int way) {
	}

	private static final Map<Long, Posto> POSTI = new HashMap<>();
	private static final Set<UUID> IN_CORSO = new HashSet<>();
	private static final int[] DX = {0, 1, 0, -1}, DZ = {-1, 0, 1, 0};

	private Accertamenti() {
	}

	static void clear() {
		POSTI.clear();
		IN_CORSO.clear();
	}

	/** Whether they are asking about somebody these days. */
	static boolean suDi(ServerPlayer p) {
		return IN_CORSO.contains(p.getUUID());
	}

	private static boolean ora(double hour) {
		return hour >= 10 && hour < 12.5 || hour >= 16.5 && hour < 18.5;
	}

	private static Posto posto(int x, int z) {
		return POSTI.computeIfAbsent((long) x << 32 | z & 0xFFFFFFFFL, k -> {
			CityRepository.Loaded city = CityRepository.at(x, z);
			for (int far = 5; city != null && far < 26; far++) {
				for (int way = 0; way < 4; way++) {
					for (int side = -far; side <= far; side++) {
						int ax = x + DX[way] * far + DX[way + 1 & 3] * side, az = z + DZ[way] * far + DZ[way + 1 & 3] * side, look = Math.floorMod(ax * 31 + az, 4), bx = ax + DX[look], bz = az + DZ[look];
						if (OpenGround.free(city.data(), city.index(), ax, az, OpenGround.Where.PEOPLE) && OpenGround.free(city.data(), city.index(), bx, bz, OpenGround.Where.PEOPLE) && CityTerrain.standY(ax, az) == CityTerrain.standY(bx, bz)) {
							return new Posto(ax, az, bx, bz, CityTerrain.standY(ax, az), look);
						}
					}
				}
			}
			return new Posto(0, 0, 0, 0, Integer.MIN_VALUE, 0);
		});
	}

	/** Every second, for each player. */
	static void tick(ServerLevel city, ServerPlayer p, long day, double hour) {
		boolean asked = false;
		for (Pratica q : Carte.pratiche(p).aperte()) {
			asked |= q.cosa().licenza() && q.stato() == Stato.ACCERTAMENTI && day > q.aperta();
		}
		if (!asked) {
			IN_CORSO.remove(p.getUUID());
			return;
		}
		IN_CORSO.add(p.getUUID());
		int[] home = RealEstateService.portaInCitta(p.level().getServer(), p.getUUID());
		if (home == null || !ora(hour) || Math.hypot(p.getX() - home[0], p.getZ() - home[1]) > 60) {
			return;
		}
		Posto at = posto(home[0], home[1]);
		if (at.y == Integer.MIN_VALUE) {
			return;
		}
		String key = "accertamenti/" + p.getUUID();
		CittadinoEntity e = Custodi.tiene(city, key, 6_000, r -> r.alive && r.profession() == Profession.CARABINIERE, at.x, at.y, at.z, at.way, Abito.CARABINIERI, Accessorio.BERRETTO_CARABINIERE, Accessorio.TACCUINO, Gesto.SCRIVE);
		if (e != null) {
			Custodi.tiene(city, "vicino_di_casa/" + p.getUUID(), 160, Custodi.ADULTI, at.nx, at.y, at.nz, at.way + 2 & 3, null, null, null, Gesto.MANO_A_CARCIOFO);
		}
	}

	/** Whether somebody lives near the home of a player. */
	static boolean vicino(ServerPlayer p, Resident r) {
		int[] home = RealEstateService.portaInCitta(p.level().getServer(), p.getUUID());
		return home != null && Math.hypot(r.home().doorX() - home[0], r.home().doorZ() - home[1]) < 90;
	}
}
