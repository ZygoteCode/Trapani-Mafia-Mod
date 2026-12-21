package it.trapanimafia.provincia;

import it.trapanimafia.core.ModLang;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.core.provincia.Comuni.Problema;
import it.trapanimafia.core.provincia.Tempo;
import it.trapanimafia.factions.FactionsFeature;
import it.trapanimafia.factions.Profile;
import it.trapanimafia.provincia.CaseAntiche.Vecchia;
import it.trapanimafia.provincia.Rinascita.Casa;
import it.trapanimafia.provincia.Rinascita.Fase;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.Paesani;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.live.Pieces;
import it.trapanimafia.world.live.SetUps;
import it.trapanimafia.world.signals.Premises;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The dinner with the neighbours (phase 20 [PV-17]): the first dry evening after an old house is finished they carry three tables into the street before its door, with checked cloths,
 * busiate and couscous, and keep a chair for who has come to live there. Whoever sits down with them, or stays about for a while, is of the town from then on.
 */
public final class CenaVicini {
	static final double DALLE = 19.3, ALLE = 23.2;
	/** The places at the table; one is kept free. How long one has to stay, in seconds. */
	private static final int POSTI = 6, BASTA = 35;

	/** A table laid for an evening: where, which way it goes, who is there and since how long the guest is. */
	private static final class Tavola {
		final long day;
		final Map<BlockPos, BlockState> blocks;
		final List<Premises.Spot> chairs;
		final List<UUID> who = new ArrayList<>();
		int stayed, said;

		Tavola(long day, Map<BlockPos, BlockState> blocks, List<Premises.Spot> chairs) {
			this.day = day;
			this.blocks = blocks;
			this.chairs = chairs;
		}
	}

	private static final Map<String, Tavola> TAVOLE = new HashMap<>();
	/** The evenings on which no room was found for a table: the dinner is then taken as done, so that nobody waits for ever. */
	private static final Map<String, Long> SENZA = new HashMap<>();

	private CenaVicini() {
	}

	static void clear() {
		TAVOLE.clear();
		SENZA.clear();
	}

	/** Every second, for a house near a player. */
	static void tick(ServerLevel city, StatoProvincia s, Comuni.Profilo c, Vecchia v, Casa h, long day, double hour) {
		Tavola t = TAVOLE.get(v.chiave());
		if (h.fase != Fase.FINITA || h.nuovi() || h.cena && t == null) {
			return;
		}
		ServerPlayer guest = city.getServer().getPlayerList().getPlayer(UUID.fromString(h.chi));
		boolean evening = day > h.dal && hour >= DALLE && hour < ALLE && Tempo.di(day).pioggia() == 0;
		if (!evening || t != null && t.day != day) {
			if (t != null) {
				congeda(t);
				TAVOLE.remove(v.chiave());
			}
			return;
		}
		if (guest == null || guest.level() != city || Math.hypot(guest.getX() - v.x(), guest.getZ() - v.z()) > 80) {
			return;
		}
		if (t == null) {
			t = apparecchia(city, v, day);
			if (t == null) {
				if (SENZA.merge(v.chiave(), 1L, Long::sum) > 40) {
					h.cena = true;
					ProvinciaServer.save(city.getServer());
				}
				return;
			}
			TAVOLE.put(v.chiave(), t);
			Tavola laid = t;
			BlockPos first = t.blocks.keySet().iterator().next();
			SetUps.add(new SetUps.SetUp("cena/" + v.chiave() + "/" + day, first.getX(), first.getZ(), DALLE - 0.1, ALLE, () -> laid.blocks));
			CantieriEuro.sms(guest, c, "sms.cena", v.via());
		}
		siedono(city, v, t);
		// who has come sits down, or stands about with a glass
		boolean there = t.chairs.stream().anyMatch(q -> guest.distanceToSqr(q.x() + 0.5, q.y(), q.z() + 0.5) < 20) && seduti(t) >= 2;
		if (there && !h.cena) {
			if (t.stayed % 7 == 2) {
				parla(city, t, h);
			}
			if (++t.stayed >= BASTA) {
				h.cena = true;
				s.muovi(c.id(), Problema.SPOPOLAMENTO, 1.5);
				ProvinciaServer.save(city.getServer());
				FactionsFeature.setProfile(guest, FactionsFeature.profile(guest).withReputation(Profile.CITY, 3));
				for (UUID id : t.who) {
					Resident r = Paesani.get(id);
					if (r != null) {
						r.relation(guest.getUUID()).changeAffinity(12);
						r.relation(guest.getUUID()).remember("cena_vicini");
					}
				}
				guest.sendSystemMessage(net.minecraft.network.chat.Component.translatable(CantieriEuro.KEY + "cena_fatta", c.nome()).withStyle(net.minecraft.ChatFormatting.GREEN));
			}
		}
	}

	private static Tavola apparecchia(ServerLevel city, Vecchia v, long day) {
		List<Premises.Spot> chairs = new ArrayList<>();
		Map<BlockPos, BlockState> blocks = posto(city, m -> m.keySet().stream().allMatch(p -> city.getChunkSource().getChunkNow(p.getX() >> 4, p.getZ() >> 4) != null), v, chairs);
		return blocks == null ? null : new Tavola(day, blocks, List.copyOf(chairs));
	}

	/**
	 * Where the table finds room: along the front, else a little farther in the street, one way or the other; null where there is none. The street keeps a way through on one side.
	 *
	 * @param chairs filled with the places, two by two
	 */
	public static Map<BlockPos, BlockState> posto(BlockGetter world, java.util.function.Predicate<Map<BlockPos, BlockState>> loaded, Vecchia v, List<Premises.Spot> chairs) {
		int alongX = v.fronte().dx() == 0 ? 1 : 0, alongZ = 1 - alongX;
		for (int far = 2; far <= 11; far++) {
			for (int k = 0; k < 21; k++) {
				int step = (k + 1) / 2 * (k % 2 == 0 ? 1 : -1) - 1;
				int x = v.x() + v.fronte().dx() * far + alongX * step, z = v.z() + v.fronte().dz() * far + alongZ * step;
				for (boolean way : new boolean[] {alongX == 1, alongX != 1}) {
					chairs.clear();
					Map<BlockPos, BlockState> blocks = tavola(x, z, way, chairs);
					if (loaded.test(blocks) && SetUps.fits(world, blocks)) {
						return blocks;
					}
				}
			}
		}
		chairs.clear();
		return null;
	}

	/** Three tables in a row with their dishes, three chairs on each side; the middle of the first at a column. The places are told in {@code chairs}. */
	public static Map<BlockPos, BlockState> tavola(int x, int z, boolean alongX, List<Premises.Spot> chairs) {
		Pieces p = new Pieces();
		int y = CityTerrain.streetY(x, z) + 1;
		String[] dishes = {"coperto_busiate", "coperto_cuscus", "coperto_pomodoro"};
		for (int k = 0; k < 3; k++) {
			int tx = alongX ? x + k : x, tz = alongX ? z : z + k;
			p.add("tavolo_quadri", tx, y, tz, 0);
			p.add(dishes[k], tx, y + 1, tz, alongX ? 0 : 1);
			for (int side = -1; side <= 1; side += 2) {
				int cx = alongX ? tx : tx + side, cz = alongX ? tz + side : tz, way = alongX ? side < 0 ? 2 : 0 : side < 0 ? 1 : 3; // they look at the table
				p.add(Pieces.chair().defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Pieces.way(way)), cx, y, cz);
				chairs.add(new Premises.Spot(cx, y, cz, way, true));
			}
		}
		return p.blocks();
	}

	/** The neighbours come out and sit down, one chair each; the last is for the guest. */
	private static void siedono(ServerLevel city, Vecchia v, Tavola t) {
		if (t.who.isEmpty()) {
			List<Resident> near = Paesani.neighbours(v.x(), v.z(), 220, r -> r.faction.isEmpty() && r.identity().age() >= 18 && !r.profession().lawEnforcement() && v.fronte().paese().equals(Paesani.town(r.id()))
					&& !Volontari.inTurno(r.id()), 14);
			near.sort(Comparator.comparingLong(r -> CityHash.mix(r.id().getLeastSignificantBits() ^ t.day)));
			near.stream().limit(POSTI - 1).forEach(r -> t.who.add(r.id()));
		}
		for (int k = 0; k < t.who.size() && k < t.chairs.size() - 1; k++) {
			Resident r = Paesani.get(t.who.get(k));
			Premises.Spot chair = t.chairs.get(k);
			if (r == null || !SetUps.up("cena/" + v.chiave() + "/" + t.day)) {
				continue;
			}
			CittadinoEntity e = ResidentsFeature.director().entityOf(r.id());
			if (e == null || e.distanceToSqr(chair.x(), chair.y(), chair.z()) > 400) {
				e = ResidentsFeature.director().materializeAt(city, r, new BlockPos(chair.x(), chair.y(), chair.z()), 400);
			}
			if (e != null) {
				e.pinnedUntil = Math.max(e.pinnedUntil, city.getGameTime() + 200);
				if (!chair.equals(e.place())) {
					e.settle(chair);
				}
			}
		}
	}

	private static int seduti(Tavola t) {
		return (int) t.who.stream().map(id -> ResidentsFeature.director().entityOf(id)).filter(e -> e != null && e.seated()).count();
	}

	/** One of them says something, now one and now another. */
	private static void parla(ServerLevel city, Tavola t, Casa h) {
		List<CittadinoEntity> here = t.who.stream().map(id -> ResidentsFeature.director().entityOf(id)).filter(e -> e != null && e.seated()).toList();
		if (here.isEmpty()) {
			return;
		}
		String key = CantieriEuro.KEY + "tavola." + t.said % 6;
		here.get(t.said++ % here.size()).say(ModLang.text(ModLang.SICILIAN, key, h.nome), ModLang.text(ModLang.ITALIAN, key, h.nome), ModLang.text(ModLang.ENGLISH, key, h.nome), 110);
	}

	private static void congeda(Tavola t) {
		for (UUID id : t.who) {
			CittadinoEntity e = ResidentsFeature.director().entityOf(id);
			if (e != null) {
				e.pinnedUntil = Long.MIN_VALUE;
			}
		}
	}
}
