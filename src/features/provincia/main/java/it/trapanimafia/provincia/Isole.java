package it.trapanimafia.provincia;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.ModLang;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.core.provincia.Fermate;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.economy.EconomyFeature;
import it.trapanimafia.economy.shop.ShopStock;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.Paesani;
import it.trapanimafia.residents.sim.Programme;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import it.trapanimafia.world.city.CityFeatures.Poi;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.live.Pieces;
import it.trapanimafia.world.live.SetUps;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

/**
 * The islands that live on the boat (phase 20 [PV-36]): while the hydrofoil and the ferry stay in the harbour the shops of Favignana and of Pantelleria sell what they have, less every day,
 * all but the fish; on the morning it comes back half of the village is on the quay, among the crates.
 */
public final class Isole implements DialogueOptions.Provider {
	private static final String KEY = "trapani_mafia.isole.";
	/** The shops of the islands one has come near to, by their number on the map: on which island. */
	private static final Map<Long, String> BOTTEGHE = new ConcurrentHashMap<>();
	/** From when to when the village waits on the quay. */
	private static final double DALLE = 9, ALLE = 11.6;

	static void register() {
		var before = ShopStock.refill;
		ShopStock.refill = (shop, day) -> before.applyAsDouble(shop, day) * quota(shop, day);
		DialogueOptions.register(new Isole());
		Paesani.register(Isole::alMolo);
		SetUps.register(Isole::casse);
		ServerTickEvents.END_LEVEL_TICK.register(level -> {
			if (level.dimension() == TrapaniWorld.LEVEL && level.getGameTime() % 60 == 27) {
				for (ServerPlayer p : level.players()) {
					Comuni.Profilo c = Comuni.at(p.getX(), p.getZ());
					CityRepository.Loaded data = c == null || !c.isola() ? null : CityRepository.ready(p.getBlockX(), p.getBlockZ());
					if (data != null && data.data() != known) {
						known = data.data();
						for (Poi poi : data.data().pois()) {
							if (poi.kind() != PoiKind.FISHMONGER && poi.kind() != PoiKind.MARKETPLACE) {
								BOTTEGHE.put(poi.osmRef(), c.id());
							}
						}
					}
				}
			}
		});
	}

	private static Object known;

	/** How much of its goods a shop has got this morning, by how long the boat has not come; on the day it comes back the crates are opened in the evening, unless somebody has brought them early. */
	private static double quota(long shop, long day) {
		String island = BOTTEGHE.get(shop);
		StatoProvincia s = ProvinciaServer.seen;
		return island == null || s == null ? 1 : torna(s, island, day) && s.pane.containsKey(island) ? quota(2) : quota(Mari.scorte(s, island));
	}

	/** The crates are in the shops now: whoever opens one finds the shelves full. */
	static void riempi(MinecraftServer server, String island) {
		ShopStock shops = EconomyFeature.shops(server);
		BOTTEGHE.forEach((shop, where) -> {
			ShopStock.Shop state = where.equals(island) ? shops.peek(shop) : null;
			if (state != null) {
				state.day = Long.MIN_VALUE;
			}
		});
	}

	/** The share of the goods with so many days in the storeroom. */
	public static double quota(int days) {
		return new double[] {0.05, 0.2, 0.35, 0.5, 0.7, 1, 1}[Math.clamp(days, 0, Mari.PIENO)];
	}

	/** Whether the boat comes back to an island on a day after it has stayed away long enough for the bread to run out. */
	static boolean torna(StatoProvincia s, String island, long day) {
		return s.fatti.stream().anyMatch(f -> f.giorno() == day && f.comune().equals(island) && f.tipo().equals("isola_rifornita"));
	}

	private static Fermate.Fermata molo(String island) {
		return Fermate.all().stream().filter(f -> f.comune().equals(island) && f.mezzo() == Fermate.Mezzo.NAVE).findFirst().orElse(null);
	}

	private static Programme.Duty alMolo(Resident r, long day, double hour) {
		StatoProvincia s = ProvinciaServer.seen;
		if (s == null || hour < DALLE || hour >= ALLE || r.identity().age() < 8) {
			return null;
		}
		String town = Paesani.town(r.id());
		if (town == null || !Comuni.of(town).isola() || !torna(s, town, day) || Math.floorMod(CityHash.mix(r.id().getLeastSignificantBits() ^ day), 100L) >= 46) {
			return null;
		}
		Fermate.Fermata f = molo(town);
		return f == null ? null : new Programme.Duty(Activity.MARKET, f.x(), f.z());
	}

	/** The crates on the quay, on that morning. */
	private static List<SetUps.SetUp> casse(long day) {
		StatoProvincia s = ProvinciaServer.seen;
		List<SetUps.SetUp> out = new ArrayList<>();
		for (String island : s == null ? List.<String>of() : List.of("favignana", "pantelleria")) {
			Fermate.Fermata f = torna(s, island, day) ? molo(island) : null;
			if (f != null) {
				out.addAll(casse(island, f.x(), f.z()));
			}
		}
		return out;
	}

	/** Crates of bread and fruit, a pallet of water, round a place of a quay. */
	public static List<SetUps.SetUp> casse(String island, int x, int z) {
		List<SetUps.SetUp> out = new ArrayList<>();
		String[] what = {"cassa_legno", "cassetta_frutta_pomodori", "pallet", "cassetta_frutta_arance", "cassa_legno", "cassetta_frutta_limoni", "pallet"};
		for (int k = 0; k < what.length; k++) {
			int n = k;
			List<Supplier<Map<BlockPos, BlockState>>> places = new ArrayList<>();
			for (int t = 0; t < 14; t++) {
				int h = CityHash.at(x + n * 7, z + t, 0x150), px = x + h % 13 - 6, pz = z + (h >> 8) % 13 - 6;
				places.add(() -> new Pieces().add(what[n], px, CityTerrain.streetY(px, pz) + 1, pz, h >> 16 & 3).blocks());
			}
			out.add(new SetUps.SetUp("isola/" + island + "/" + k, x, z, DALLE - 0.3, ALLE + 0.6, places.getFirst(), places.subList(1, places.size())));
		}
		return out;
	}

	// ------------------------------------------------------------------ a word about it

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		String town = Paesani.town(r.id());
		if (town != null && Comuni.of(town).isola() && r.identity().age() >= 12 && npc.distanceTo(p) <= 8 && ProvinciaServer.seen != null) {
			out.add(new DialogueOptions.Option("paese_nave", Component.translatable(KEY + "opzione"), 34));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		String town = id.equals("paese_nave") ? Paesani.town(r.id()) : null;
		StatoProvincia s = ProvinciaServer.seen;
		if (town == null || s == null) {
			return null;
		}
		int days = Mari.scorte(s, town);
		long day = CityCalendar.day(p.level().getOverworldClockTime());
		String key = KEY + "voce." + (torna(s, town, day) ? "torna" : days >= 5 ? "bene" : days > 0 ? "poco" : "niente") + "." + r.identity().index() % 2;
		return DialogueOptions.Reply.of(Spoken.of(ModLang.text(ModLang.SICILIAN, key), ModLang.text(ModLang.ITALIAN, key), ModLang.text(ModLang.ENGLISH, key), "comune"));
	}
}
