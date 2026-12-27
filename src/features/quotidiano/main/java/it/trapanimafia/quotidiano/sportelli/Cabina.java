package it.trapanimafia.quotidiano.sportelli;

import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.core.TrapaniScheduler;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.quotidiano.QuotidianoSuoni;
import it.trapanimafia.quotidiano.Vita;
import it.trapanimafia.usi.Usi;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import it.trapanimafia.world.city.CityFeatures.Poi;
import it.trapanimafia.world.live.Pieces;
import it.trapanimafia.world.live.SetUps;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * The booth of the photographs (phase 32 [AD-9, NC3-236]), a few steps from the door of every town hall: five euros, three flashes, four copies. It says «smile» and then that one may not. Whoever wants to come out better goes to the
 * photographer. Server thread.
 */
final class Cabina {
	static final long PREZZO = 500;
	private static final Set<UUID> DENTRO = new HashSet<>();

	private Cabina() {
	}

	static void register() {
		SetUps.register(Cabina::intorno);
		Usi.on((p, level, pos, state) -> {
			scatta(p);
			return true;
		}, "cabina_fototessere");
	}

	private static List<SetUps.SetUp> intorno(long day, int x0, int z0, int side) {
		CityRepository.Loaded l = CityRepository.ready(x0 + side / 2, z0 + side / 2);
		if (l == null) {
			return CityRepository.at(x0 + side / 2, z0 + side / 2) == null ? List.of() : null;
		}
		List<SetUps.SetUp> out = new ArrayList<>();
		for (int k : l.index().pois(x0 - 40, z0 - 40, x0 + side + 40, z0 + side + 40)) {
			Poi p = l.data().pois().get(k);
			if (p.kind() != PoiKind.TOWNHALL) {
				continue;
			}
			int[] door = it.trapanimafia.armi.Largo.soglia(l, p);
			int dx = door[2] == 1 ? 1 : door[2] == 3 ? -1 : 0, dz = door[2] == 2 ? 1 : door[2] == 0 ? -1 : 0;
			int x = door[0] + dz * 4, z = door[1] - dx * 4, way = door[2];
			if (x >= x0 && x < x0 + side && z >= z0 && z < z0 + side) {
				out.add(new SetUps.SetUp("cabina/" + p.osmRef(), x, z, 0, 24, () -> new Pieces().add("cabina_fototessere", x, CityTerrain.standY(x, z), z, way).blocks()).vicino(8));
			}
		}
		return out;
	}

	private static void scatta(ServerPlayer p) {
		if (DENTRO.contains(p.getUUID())) {
			return;
		}
		if (EconomyService.wallet(p).total() < PREZZO) {
			Vita.sotto(p, ChatFormatting.YELLOW, "cabina.soldi");
			return;
		}
		DENTRO.add(p.getUUID());
		Vita.sotto(p, ChatFormatting.WHITE, "cabina.0");
		for (int k = 1; k <= 3; k++) {
			int n = k;
			TrapaniScheduler.later(30 * k, server -> {
				if (!p.hasDisconnected()) {
					Vita.suona(p, QuotidianoSuoni.SCATTO, 0.8f, 1);
					Vita.sotto(p, ChatFormatting.WHITE, "cabina." + n);
				}
			});
		}
		TrapaniScheduler.later(130, server -> {
			DENTRO.remove(p.getUUID());
			if (p.hasDisconnected()) {
				return;
			}
			if (!EconomyService.pay(p, PREZZO, "trapani_mafia.ledger.fototessere", "")) { // paid when they come out
				Vita.sotto(p, ChatFormatting.YELLOW, "cabina.soldi");
				return;
			}
			ItemStack photos = new ItemStack(BuiltInRegistries.ITEM.getValue(TrapaniIds.id("foto_tessera")));
			if (!p.getInventory().add(photos)) {
				p.drop(photos, false, net.minecraft.util.Prediction.SERVER_ONLY);
			}
			Vita.scrive(p, ChatFormatting.GREEN, "cabina.fatto." + p.getRandom().nextInt(4));
		});
	}
}
