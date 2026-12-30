package it.trapanimafia.events.processioni;

import it.trapanimafia.personaggi.CitizenAccessories;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Abito;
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
 * Who lives along the way of a procession and is at home comes out on the balcony as a vara goes by, and goes back in when it has passed. The balconies are
 * those of the plan of each house ({@link Balconi}), looked up aside. Server thread only.
 */
final class Affacciati {
	private static final double NEAR = 24, GONE = 40;
	private static final int AT_MOST = 8;

	private static final Map<UUID, CompletableFuture<List<Spot>>> BALCONIES = new HashMap<>();
	private static final Map<UUID, Spot> OUT = new HashMap<>();

	private Affacciati() {
	}

	static void clear() {
		BALCONIES.clear();
		OUT.clear();
	}

	private static List<Spot> balconies(CityRepository.Loaded city, Resident r) {
		CompletableFuture<List<Spot>> found = BALCONIES.computeIfAbsent(r.id(), k -> CompletableFuture.supplyAsync(() -> {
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

	private static double nearest(List<VaraEntity> vare, double x, double z) {
		double best = Double.MAX_VALUE;
		for (VaraEntity v : vare) {
			best = Math.min(best, Math.hypot(v.getX() - x, v.getZ() - z));
		}
		return best;
	}

	/** Once a second: the vare that are in sight of somebody. */
	static void tick(ServerLevel level, List<VaraEntity> vare) {
		for (UUID id : List.copyOf(OUT.keySet())) {
			CittadinoEntity e = ResidentsFeature.director().entityOf(id);
			Spot s = OUT.get(id);
			if (e == null || nearest(vare, s.x(), s.z()) > GONE) {
				OUT.remove(id);
				if (e != null) {
					CitizenAccessories.release(e);
					e.discard(); // back in through the window
				}
			} else {
				e.pinnedUntil = level.getGameTime() + 200;
			}
		}
		Census census = ResidentsFeature.census();
		CityRepository.Loaded city = CityRepository.get();
		if (vare.isEmpty() || census == null || city == null || OUT.size() >= AT_MOST) {
			return;
		}
		Set<Spot> taken = new HashSet<>(OUT.values());
		List<Resident> home = new ArrayList<>();
		for (Resident r : census.residents()) {
			if (r.alive && r.home().floor() >= 1 && r.activity == Activity.HOME && r.identity().age() >= 8 && !OUT.containsKey(r.id()) && nearest(vare, r.home().doorX(), r.home().doorZ()) < NEAR + 10
					&& ResidentsFeature.director().entityOf(r.id()) == null) {
				home.add(r);
			}
		}
		for (Resident r : home) {
			List<Spot> spots = balconies(city, r);
			if (spots == null) {
				continue;
			}
			for (Spot s : spots) {
				BlockPos feet = new BlockPos(s.x(), s.y(), s.z());
				if (taken.contains(s) || nearest(vare, s.x(), s.z()) > NEAR || !it.trapanimafia.world.Arrivo.ce(level, feet) || level.getBlockState(feet.below()).isAir() || !level.getBlockState(feet.above()).getCollisionShape(level, feet.above()).isEmpty()) {
					continue;
				}
				CittadinoEntity e = ResidentsFeature.director().placeAt(level, r, s, 400);
				if (e != null) {
					CitizenAccessories.part(e, Abito.CIVILE, null, null, null, r.identity().age() > 60 ? Gesto.BRACCIA_CONSERTE : null);
					OUT.put(r.id(), s);
					return; // one a second: they come out one after the other
				}
			}
		}
	}

	static int out() {
		return OUT.size();
	}
}
