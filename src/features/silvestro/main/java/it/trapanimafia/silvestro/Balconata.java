package it.trapanimafia.silvestro;

import it.trapanimafia.core.SanSilvestro;
import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.personaggi.CitizenAccessories;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Census;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.city.CityFeatures.Building;
import it.trapanimafia.world.signals.Balconi;
import it.trapanimafia.world.signals.Premises.Spot;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Util;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Who comes out on the balcony towards midnight (phase 31 [CB-19, CB-21]): with a sparkler, with a glass, or with a shawl and an opinion. Those who live there, on the balconies their houses really have. Server thread.
 */
final class Balconata {
	private static final double NEAR = 34, GONE = 56;
	private static final int AT_MOST = 9;
	private static final Map<UUID, CompletableFuture<List<Spot>>> BALCONI = new HashMap<>();
	private static final Map<UUID, Spot> FUORI = new HashMap<>();
	private static final Map<UUID, Long> DETTO = new HashMap<>();

	private Balconata() {
	}

	static void clear() {
		BALCONI.clear();
		FUORI.clear();
		DETTO.clear();
	}

	/** Whether people are at their railings, {@code h} hours from midnight. */
	static boolean ora(double h) {
		return h > -0.5 && h < 1.1;
	}

	private static List<Spot> balconi(CityRepository.Loaded city, Resident r) {
		CompletableFuture<List<Spot>> found = BALCONI.computeIfAbsent(r.id(), k -> CompletableFuture.supplyAsync(() -> {
			for (int b : city.index().buildings(r.home().doorX() - 1, r.home().doorZ() - 1, r.home().doorX() + 1, r.home().doorZ() + 1)) {
				Building bd = city.data().buildings().get(b);
				for (int li = 0; li < bd.lots().size(); li++) {
					if (bd.lots().get(li).doorX() == r.home().doorX() && bd.lots().get(li).doorZ() == r.home().doorZ()) {
						return Balconi.of(city.data(), city.index(), b, li);
					}
				}
			}
			return List.<Spot>of();
		}, Util.backgroundExecutor()).exceptionally(error -> List.of()));
		return found.isDone() ? found.join() : null;
	}

	private static double lontano(ServerLevel city, double x, double z) {
		return city.players().stream().mapToDouble(p -> Math.hypot(p.getX() - x, p.getZ() - z)).min().orElse(Double.MAX_VALUE);
	}

	/** Every second. */
	static void tick(ServerLevel city, long day, double hour) {
		double h = SanSilvestro.daMezzanotte(day, hour);
		for (UUID id : List.copyOf(FUORI.keySet())) {
			CittadinoEntity e = ResidentsFeature.director().entityOf(id);
			Spot s = FUORI.get(id);
			if (e == null || !ora(h) || lontano(city, s.x(), s.z()) > GONE) {
				FUORI.remove(id);
				if (e != null) {
					CitizenAccessories.release(e);
					e.discard(); // in again, and the window shut
				}
			} else {
				e.pinnedUntil = city.getGameTime() + 200;
			}
		}
		Census census = ResidentsFeature.census();
		if (!ora(h) || census == null || FUORI.size() >= AT_MOST || city.players().isEmpty()) {
			return;
		}
		Set<Spot> taken = new HashSet<>(FUORI.values());
		List<Resident> home = new ArrayList<>();
		for (Resident r : census.residents()) {
			if (r.alive && r.home().floor() >= 1 && (r.activity == Activity.HOME || r.activity == Activity.SLEEP) && r.identity().age() >= 8 && !FUORI.containsKey(r.id()) && lontano(city, r.home().doorX(), r.home().doorZ()) < NEAR + 10
					&& ResidentsFeature.director().entityOf(r.id()) == null) {
				home.add(r);
			}
		}
		for (Resident r : home) {
			CityRepository.Loaded data = CityRepository.ready(r.home().doorX(), r.home().doorZ());
			List<Spot> spots = data == null ? null : balconi(data, r);
			if (spots == null) {
				continue;
			}
			for (Spot s : spots) {
				BlockPos feet = new BlockPos(s.x(), s.y(), s.z());
				if (taken.contains(s) || lontano(city, s.x(), s.z()) > NEAR || !it.trapanimafia.world.Arrivo.ce(city, feet) || city.getBlockState(feet.below()).isAir() || !city.getBlockState(feet.above()).getCollisionShape(city, feet.above()).isEmpty()) {
					continue;
				}
				CittadinoEntity e = ResidentsFeature.director().placeAt(city, r, s, 400);
				if (e != null) {
					FUORI.put(r.id(), s);
					vestito(e, r, h);
					return; // one a second: they come out one after the other
				}
			}
		}
	}

	/** What they have in their hands: a child has a light only where a grown-up of the house is out too. */
	private static void vestito(CittadinoEntity e, Resident r, double h) {
		int age = r.identity().age(), k = (int) Math.floorMod(r.id().getLeastSignificantBits(), 10L);
		boolean with = age >= 14 || FUORI.keySet().stream().anyMatch(id -> r.family().parents().contains(id));
		if (age > 66) {
			CitizenAccessories.part(e, null, null, null, null, Gesto.BRACCIA_CONSERTE);
		} else if (with && k < 5) {
			CitizenAccessories.part(e, null, null, Accessorio.STELLINA, null, Gesto.CERCHIO_LUCE);
		} else if (age >= 18 && k < 8) {
			CitizenAccessories.part(e, null, null, Accessorio.CALICE, null, null);
			e.gesture(Gesto.BRINDA);
		} else {
			CitizenAccessories.part(e, null, null, null, null, h > 0 ? Gesto.APPLAUDE : null);
		}
	}

	/** Something has banged below: the oldest of those who are out has something to say. @return whether somebody did */
	static boolean lamento(ServerLevel city, double x, double z, int loud) {
		if (loud < 3) {
			return false;
		}
		for (Map.Entry<UUID, Spot> one : FUORI.entrySet()) {
			CittadinoEntity e = ResidentsFeature.director().entityOf(one.getKey());
			if (e != null && e.resident() != null && e.resident().identity().age() > 66 && Math.hypot(one.getValue().x() - x, one.getValue().z() - z) < 60 && city.getGameTime() - DETTO.getOrDefault(one.getKey(), -9_999L) > 500) {
				DETTO.put(one.getKey(), city.getGameTime());
				Mezzanotte.dice(e, "lamento." + (int) Math.floorMod(city.getGameTime() / 500 + one.getKey().getLeastSignificantBits(), 6L));
				e.gesture(Gesto.MANO_A_CARCIOFO);
				return true;
			}
		}
		return false;
	}

	/** Whether that one is at a railing now. */
	static boolean fuori(UUID who) {
		return FUORI.containsKey(who);
	}

	static List<ServerPlayer> sotto(ServerLevel city, UUID who) {
		Spot s = FUORI.get(who);
		return s == null ? List.of() : city.players().stream().filter(p -> Math.hypot(p.getX() - s.x(), p.getZ() - s.z()) < 24).toList();
	}
}
