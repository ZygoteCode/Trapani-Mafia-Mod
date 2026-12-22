package it.trapanimafia.realestate.compra;

import it.trapanimafia.TrapaniMafiaMod;
import it.trapanimafia.realestate.RealEstateService;
import it.trapanimafia.realestate.compra.Immobile.Raggiro;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.city.CityFeatures.Building;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.guide.Facciate;
import it.trapanimafia.world.guide.Facciate.Colonna;
import it.trapanimafia.world.guide.Facciate.Fronte;
import it.trapanimafia.world.live.Pieces;
import it.trapanimafia.world.live.SetUps;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.Util;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The boards beside the doors of the homes for sale in the city (phase 21 [CI-1]): the printed one of the agencies, the piece of cardboard of who sells by themselves. They change every week, and
 * the phone shows first the homes that have one. In the towns the shut houses have theirs already.
 */
public final class Vendesi {
	/** How many doors in a thousand have a board. */
	static final int SU_MILLE = 22;
	private static final Map<Long, List<Fronte>> TROVATE = new ConcurrentHashMap<>();
	private static final Set<Long> CHIESTE = ConcurrentHashMap.newKeySet();
	private static volatile MinecraftServer server;

	private Vendesi() {
	}

	static void register() {
		ServerLifecycleEvents.SERVER_STARTED.register(s -> server = s);
		ServerLifecycleEvents.SERVER_STOPPED.register(s -> {
			server = null;
			TROVATE.clear();
			CHIESTE.clear();
		});
		SetUps.register(Vendesi::intorno);
	}

	/** Whether a home has a board on a day. */
	public static boolean cartello(String key, long day) {
		return Math.floorMod(CityHash.mix(key.hashCode() * 0x5BD1E995L ^ Math.floorDiv(day, (long) Immobile.DURATA) * 104_729L), 1000L) < SU_MILLE;
	}

	private static String chiave(Fronte f) {
		return "lot/" + f.id();
	}

	private static List<SetUps.SetUp> intorno(long day, int x0, int z0, int side) {
		CityRepository.Loaded city = CityRepository.get();
		if (city == null || server == null) {
			return null;
		}
		if (!city.data().inRegion(x0 + side / 2, z0 + side / 2)) {
			return List.of();
		}
		long square = CityHash.mix((long) x0 << 32 ^ z0 & 0xFFFFFFFFL) ^ Math.floorDiv(day, (long) Immobile.DURATA);
		List<Fronte> fronts = TROVATE.get(square);
		if (fronts == null) {
			if (CHIESTE.add(square)) {
				Util.backgroundExecutor().execute(() -> {
					List<Fronte> found = List.of();
					try {
						found = fronti(city, day, x0, z0, side);
					} catch (RuntimeException e) {
						TrapaniMafiaMod.LOGGER.warn("Case in vendita: {} {}", x0, z0, e);
					}
					TROVATE.put(square, found);
					CHIESTE.remove(square);
				});
			}
			return null;
		}
		List<SetUps.SetUp> out = new ArrayList<>();
		for (Fronte f : fronts) {
			if (RealEstateService.libera(server, chiave(f))) {
				out.add(cartello(city, f, day));
			}
		}
		return out;
	}

	/** The fronts of the homes for sale of a square of the city. Any thread. */
	public static List<Fronte> fronti(CityRepository.Loaded city, long day, int x0, int z0, int side) {
		List<Fronte> out = new ArrayList<>();
		for (int b : city.index().buildings(x0, z0, x0 + side, z0 + side)) {
			Building bd = city.data().buildings().get(b);
			for (int li = 0; li < bd.lots().size(); li++) {
				int x = bd.lots().get(li).doorX(), z = bd.lots().get(li).doorZ();
				if (x < x0 || z < z0 || x >= x0 + side || z >= z0 + side || !cartello("lot/" + bd.osmRef() + "/" + li, day)) {
					continue;
				}
				Fronte f = Facciate.di(city, (px, pz) -> "trapani", b, li);
				if (f != null && f.luogo() == null && f.accanto(1) >= 0) {
					out.add(f);
				}
			}
		}
		return List.copyOf(out);
	}

	/** The board beside the door, over a pot of geraniums or basil. */
	public static SetUps.SetUp cartello(CityRepository.Loaded city, Fronte f, long day) {
		Colonna at = f.colonne().get(f.accanto(1));
		Immobile home = Immobile.di(chiave(f), Math.max(30, f.metri()), 400_000, 1, false, day);
		String piece = home.agenzia().isEmpty() && home.raggiro() != Raggiro.FANTASMA ? "cartello_casa_vendo" : "cartello_casa_vendesi";
		return SetUps.SetUp.loose(SetUps.FAR + "vendesi/" + f.id(), at.x(), at.z(), 0, 24, () -> {
			int y = CityTerrain.streetY(at.x(), at.z()) + 1;
			return new Pieces().add(f.seme() % 3 == 0 ? "vaso_basilico" : "vaso_gerani", at.x(), y, at.z(), f.verso()).add(piece, at.x(), y + 1, at.z(), f.verso()).blocks();
		});
	}
}
