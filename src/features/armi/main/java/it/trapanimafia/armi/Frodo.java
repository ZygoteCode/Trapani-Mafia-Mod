package it.trapanimafia.armi;

import it.trapanimafia.arredi.ArrediInterni;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.factions.FactionsFeature;
import it.trapanimafia.factions.Profile;
import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.residents.model.Abito;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.sanita.Custodi;
import it.trapanimafia.usi.Usi;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.live.SetUps;
import it.trapanimafia.world.live.SetUps.SetUp;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.SplittableRandom;
import java.util.UUID;

/**
 * Poaching, seen from outside (phase 29 [AR-29]): on some nights of autumn, in the dark, a box in the stubble says what a quail says, over and over, and somebody sits by it who has always known a shorter way. One does not join them: one calls the 1515, and
 * keeps away. Whoever walks up to it finds the box and hears somebody run. Server thread; which nights and where is pure.
 */
final class Frodo {
	private static final String T = "trapani_mafia.armi.frodo.";
	static final int CELLA = 560;
	/** Between which hours of a night. */
	static final double DALLE = 20.6, ALLE = 4.8;
	private static final double SENTE = 105, SCAPPA = 13;

	/** Somebody's place for a night: always at the edge of something one may not enter, or in the middle of the stubble. */
	record Notte(int x, int z, long seme) {
	}

	private static final Notte NESSUNA = new Notte(0, 0, 0);
	/** Those of the night that is on, by square; those that have been switched off, those who have run; when the wardens come, for whom. */
	private static volatile Map<Long, Notte> TROVATE = new java.util.concurrent.ConcurrentHashMap<>();
	private static final Set<Long> SPENTE = new HashSet<>(), SCAPPATI = new HashSet<>();
	private static final Map<Long, Long> CHIAMATE = new HashMap<>();
	private static final Map<Long, UUID> DA = new HashMap<>();
	/** The box somebody has their hand on. */
	private static final Map<UUID, Long> DAVANTI = new HashMap<>();
	private static long notte = Long.MIN_VALUE;

	private Frodo() {
	}

	static void clear() {
		TROVATE = new java.util.concurrent.ConcurrentHashMap<>(); // another one: what is still being looked for belongs to the night before
		SPENTE.clear();
		SCAPPATI.clear();
		CHIAMATE.clear();
		DA.clear();
		DAVANTI.clear();
		notte = Long.MIN_VALUE;
	}

	/** The night an hour belongs to, by the day it began on; -1 by day. */
	static long notte(long day, double hour) {
		return hour >= DALLE ? day : hour < ALLE ? day - 1 : -1;
	}

	/** Who is in a square on the night of a day: from August to the end of the season, one square out of seven. Pure. */
	static Notte posto(int cx, int cz, long night, Altri.Terreno land) {
		int c = CityCalendar.cycleDay(night);
		if (c < 17 || Ricordi.chiuso(night) || CityCalendar.solemn(night)) {
			return null;
		}
		SplittableRandom rng = new SplittableRandom(CityHash.mix(CityHash.at(cx, cz, 0xF20D0) ^ night * 0x9E3779B9L));
		if (rng.nextInt(7) != 0) {
			return null;
		}
		for (int k = 0; k < 10; k++) {
			int x = cx * CELLA + 20 + rng.nextInt(CELLA - 40), z = cz * CELLA + 20 + rng.nextInt(CELLA - 40);
			if (land.buono(x, z)) {
				return new Notte(x, z, rng.nextLong());
			}
		}
		return null;
	}

	/** Open ground, away from houses: stubble, grass, the edge of the water. */
	private static boolean aperta(int x, int z) {
		String here = Habitat.di(x, z);
		return here != null && !here.equals("bosco") && Zone.di(x, z).che() != Zone.Che.CASE && Zone.di(x, z).che() != Zone.Che.ABITATO;
	}

	private static long chiave(int cx, int cz) {
		return (long) cx << 32 | cz & 0xFFFFFFFFL;
	}

	static void register() {
		Custodi.veduta("frodo", 60, 30);
		SetUps.register((day, x0, z0, side) -> {
			List<SetUp> out = new ArrayList<>();
			if (!Parte.CACCIA.acceso()) {
				return out;
			}
			for (int part = 0; part < 2; part++) {
				long night = part == 0 ? day : day - 1;
				for (int cx = Math.floorDiv(x0, CELLA); cx <= Math.floorDiv(x0 + side - 1, CELLA); cx++) {
					for (int cz = Math.floorDiv(z0, CELLA); cz <= Math.floorDiv(z0 + side - 1, CELLA); cz++) {
						if (!Altri.letta(cx * CELLA, cz * CELLA, CELLA)) {
							return null;
						}
						Notte n = posto(cx, cz, night, Frodo::aperta);
						if (n != null && n.x >= x0 && n.x < x0 + side && n.z >= z0 && n.z < z0 + side) {
							out.add(new SetUp("frodo/" + night + "/" + cx + "/" + cz, n.x, n.z, part == 0 ? DALLE : 0, part == 0 ? 24 : ALLE, () -> scatola(n)).vicino(2));
						}
					}
				}
			}
			return out;
		});
		Usi.on((p, level, pos, state) -> {
			long night = notte(Carte.giorno(p), Carte.ora(p));
			int cx = Math.floorDiv(pos.getX(), CELLA), cz = Math.floorDiv(pos.getZ(), CELLA);
			if (night < 0) {
				return false;
			}
			DAVANTI.put(p.getUUID(), chiave(cx, cz));
			Pagine.mostra(p, "guardia:richiamo");
			return true;
		}, "richiamo_elettronico");
	}

	private static Map<BlockPos, net.minecraft.world.level.block.state.BlockState> scatola(Notte n) {
		Block b = ArrediInterni.all().get("richiamo_elettronico");
		return b == null ? Map.of() : Map.of(new BlockPos(n.x, CityTerrain.standY(n.x, n.z), n.z), b.defaultBlockState());
	}

	/** The box goes: whoever has it switched off, or taken. */
	private static void via(ServerLevel city, long key) {
		SPENTE.add(key);
		Notte n = TROVATE.get(key);
		if (n == null) {
			return;
		}
		Block box = ArrediInterni.all().get("richiamo_elettronico");
		BlockPos foot = new BlockPos(n.x, CityTerrain.standY(n.x, n.z), n.z);
		for (BlockPos at : BlockPos.betweenClosed(foot.offset(-3, -2, -3), foot.offset(3, 2, 3))) {
			if (city.getBlockState(at).is(box)) {
				city.removeBlock(at, false);
			}
		}
	}

	static void tasto(ServerPlayer p, String action) {
		Long key = DAVANTI.get(p.getUUID());
		if (key == null || SPENTE.contains(key)) {
			return;
		}
		ServerLevel city = p.level();
		if (action.equals("spegni")) {
			SPENTE.add(key);
			chiama(p, key, city.getGameTime());
			Pagine.chiudi(p);
			p.sendSystemMessage(Component.translatable(T + "spento").withStyle(ChatFormatting.GRAY));
		} else if (action.equals("prendi")) {
			via(city, key);
			InMano.rende(p, new ItemStack(Vigilanza.cosa(Vigilanza.RICHIAMO)));
			Pagine.chiudi(p);
			p.sendSystemMessage(Component.translatable(T + "preso").withStyle(ChatFormatting.YELLOW));
		}
	}

	private static void chiama(ServerPlayer p, long key, long now) {
		if (CHIAMATE.putIfAbsent(key, now + 600 + p.getRandom().nextInt(400)) == null) {
			DA.put(key, p.getUUID());
		}
	}

	/** Somebody calls the 1515 from where they hear it. @return whether there is anything to come for */
	static boolean segnala(ServerPlayer p) {
		if (!Parte.CACCIA.acceso()) {
			return false;
		}
		for (Map.Entry<Long, Notte> e : TROVATE.entrySet()) {
			Notte n = e.getValue();
			if (n != NESSUNA && !SPENTE.contains(e.getKey()) && Math.hypot(p.getX() - n.x, p.getZ() - n.z) < SENTE + 40) {
				chiama(p, e.getKey(), p.level().getGameTime());
				return true;
			}
		}
		return false;
	}

	/** Every second. */
	static void tick(ServerLevel city, long day, double hour) {
		long night = notte(day, hour);
		if (night < 0 || !Parte.CACCIA.acceso()) {
			if (notte >= 0) {
				clear();
			}
			return;
		}
		if (night != notte) {
			clear();
			notte = night;
		}
		long now = city.getGameTime();
		int asked = 0;
		for (ServerPlayer p : city.players()) {
			int px = Math.floorDiv(p.getBlockX(), CELLA), pz = Math.floorDiv(p.getBlockZ(), CELLA);
			for (int dx = -1; dx <= 1; dx++) {
				for (int dz = -1; dz <= 1; dz++) {
					long key = chiave(px + dx, pz + dz);
					if (!TROVATE.containsKey(key) && Altri.letta((px + dx) * CELLA, (pz + dz) * CELLA, CELLA) && asked++ == 0) {
						int cx = px + dx, cz = pz + dz;
						it.trapanimafia.world.Preparativi.aparte(TROVATE, key, k -> {
							Notte n = posto(cx, cz, night, Frodo::aperta);
							return n == null ? NESSUNA : n;
						});
					}
				}
			}
		}
		for (Map.Entry<Long, Notte> e : Map.copyOf(TROVATE).entrySet()) {
			if (e.getValue() != NESSUNA) {
				vive(city, e.getKey(), e.getValue(), now);
			}
		}
	}

	private static void vive(ServerLevel city, long key, Notte n, long now) {
		double y = CityTerrain.standY(n.x, n.z), near = Double.MAX_VALUE;
		for (ServerPlayer p : city.players()) {
			near = Math.min(near, Math.hypot(p.getX() - n.x, p.getZ() - n.z));
		}
		if (!SPENTE.contains(key) && near < SENTE + 20 && now / 20 % 5 == Math.floorMod(n.seme, 5L)) {
			city.playSound(null, n.x + 0.5, y + 0.3, n.z + 0.5, ArmiSuoni.RICHIAMO, SoundSource.NEUTRAL, 1, 1);
		}
		Long when = CHIAMATE.get(key);
		boolean here = when != null && now >= when;
		String who = "frodo/" + n.x + "_" + n.z;
		if (!SCAPPATI.contains(key) && !here) {
			if (near < SCAPPA) {
				SCAPPATI.add(key);
				Custodi.lascia(who);
				city.playSound(null, n.x + 4, y, n.z + 3, ArmiSuoni.FRUSCIO, SoundSource.NEUTRAL, 1.2f, 0.8f);
				for (ServerPlayer p : city.players()) {
					if (Math.hypot(p.getX() - n.x, p.getZ() - n.z) < 30) {
						p.sendSystemMessage(Component.translatable(T + "scappa").withStyle(ChatFormatting.GRAY));
					}
				}
			} else {
				Custodi.tiene(city, who, 14_000, r -> Altri.anni(22, 62).test(r) && r.identity().traits().contains("OPPORTUNISTA"), n.x + 4, CityTerrain.standY(n.x + 4, n.z + 3), n.z + 3, 3, null, Accessorio.BERRETTO_LANA, null, Gesto.BRACCIA_CONSERTE);
			}
		}
		if (here && now < when + 900) {
			boolean caught = !SCAPPATI.contains(key);
			for (int k = 0; k < 2; k++) {
				Custodi.tiene(city, "guardia/" + n.x + k, 14_000, Altri.anni(28, 58), n.x - 2 + k, CityTerrain.standY(n.x - 2 + k, n.z + 2), n.z + 2, 1, Abito.FORESTALE, null, k == 0 ? Accessorio.TACCUINO : null, k == 0 ? Gesto.SCRIVE : null);
			}
			if (DA.containsKey(key)) {
				UUID by = DA.remove(key);
				ServerPlayer p = city.getServer().getPlayerList().getPlayer(by);
				via(city, key);
				if (p != null) {
					Carte.salva(p, Carte.vigile(p).segnala());
					FactionsFeature.setProfile(p, FactionsFeature.profile(p).withReputation(Profile.CITY, caught ? 3 : 1));
					PhoneService.notify(p, Component.translatable(Vigilanza.T + "1515"), "caccia", Component.translatable(T + (caught ? "identificato" : "solo_scatola"), Vigilanza.luogo(p)));
				}
			}
		}
	}
}
