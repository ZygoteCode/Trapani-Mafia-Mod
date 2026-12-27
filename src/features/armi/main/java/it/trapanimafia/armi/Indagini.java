package it.trapanimafia.armi;

import it.trapanimafia.arredi.ArrediInterni;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.investigation.CaseGenerator;
import it.trapanimafia.investigation.InvestigationCase;
import it.trapanimafia.investigation.InvestigationService;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.live.SetUps;
import it.trapanimafia.world.live.SetUps.SetUp;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Two kinds of case for who investigates (phase 29 [AR-30]): shots out of season in the country round the town, with shells and feathers in the grass; somebody who has tried the shutter of a gunsmith, and gone away with two orange waistcoats because the
 * cabinets have held. One culprit, as always, and nothing on how it is done. Server thread; the places are pure.
 */
final class Indagini {
	/** Where there are traces to look at now: only as long as somebody has the case. */
	private static final List<int[]> TRACCE = new CopyOnWriteArrayList<>();

	private Indagini() {
	}

	static void clear() {
		TRACCE.clear();
	}

	/** Open country some way out of the town, as near as there is any: by the seed. Pure. */
	static CaseGenerator.Scena campagna(long seed) {
		for (int k = 0; k < 320; k++) {
			long h = CityHash.mix(seed + k * 0x9E3779B97F4A7C15L);
			double a = Math.floorMod(h, 6283L) / 1000.0, r = 2_500 + k * 18 + Math.floorMod(h >>> 20, 900L);
			int x = (int) (r * Math.cos(a)), z = (int) (r * Math.sin(a));
			Comuni.Profilo town = Comuni.at(x, z);
			if (town != null && Habitat.di(x, z) != null && Zone.di(x, z).che() != Zone.Che.ABITATO && Zone.di(x, z).che() != Zone.Che.ACQUA) {
				return new CaseGenerator.Scena(town.nome(), x, z);
			}
		}
		return null;
	}

	/** The gunsmith's in the town. */
	private static CaseGenerator.Scena armeria(long seed) {
		return Armerie.TUTTE.stream().min(java.util.Comparator.comparingDouble(b -> Math.hypot(b.x(), b.z()))).map(b -> {
			int[] at = Armerie.fuori(b);
			return at == null ? null : new CaseGenerator.Scena(b.nome(), at[0], at[1]);
		}).orElse(null);
	}

	static void register() {
		CaseGenerator.aggiungi(new CaseGenerator.Altro("bracconaggio", Parte.CACCIA::acceso, Indagini::campagna));
		CaseGenerator.aggiungi(new CaseGenerator.Altro("armeria", Parte.ARMERIE::acceso, Indagini::armeria));
		SetUps.register((day, x0, z0, side) -> {
			List<SetUp> out = new ArrayList<>();
			for (int[] t : TRACCE) {
				if (t[0] >= x0 && t[0] < x0 + side && t[1] >= z0 && t[1] < z0 + side) {
					Block b = ArrediInterni.all().get("tracce_frodo");
					if (b != null) {
						out.add(new SetUp("tracce/" + t[0] + "/" + t[1], t[0], t[1], 0, 24, () -> Map.of(new BlockPos(t[0], CityTerrain.standY(t[0], t[1]), t[1]), b.defaultBlockState())).vicino(3));
					}
				}
			}
			return out;
		});
	}

	/** Every five seconds: which cases of these are open. */
	static void tick(MinecraftServer server) {
		List<int[]> now = new ArrayList<>();
		for (ServerPlayer p : server.getPlayerList().getPlayers()) {
			InvestigationCase c = InvestigationService.data(p).active().orElse(null);
			if (c != null && c.kind().equals("bracconaggio")) {
				now.add(new int[] {c.sceneX() + 2, c.sceneZ() + 2});
			}
		}
		if (now.size() != TRACCE.size() || !now.stream().allMatch(a -> TRACCE.stream().anyMatch(b -> a[0] == b[0] && a[1] == b[1]))) {
			TRACCE.clear();
			TRACCE.addAll(now);
		}
	}
}
