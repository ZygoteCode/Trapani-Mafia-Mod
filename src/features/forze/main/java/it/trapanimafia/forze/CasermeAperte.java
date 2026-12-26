package it.trapanimafia.forze;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.Oggi;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.forze.Posti.Cosa;
import it.trapanimafia.forze.Posti.Posto;
import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Abito;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.sanita.Custodi;
import it.trapanimafia.usi.Usi;
import it.trapanimafia.vehicles.Soste;
import it.trapanimafia.vehicles.VehicleEntity;
import it.trapanimafia.vehicles.VehicleType;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.city.ZoneMilitari;
import it.trapanimafia.world.city.ZoneMilitari.Zona;
import it.trapanimafia.world.live.Pieces;
import it.trapanimafia.world.live.SetUps;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * The 4th of November from nine to five the yard of the barracks is open (phase 28 [FA-14]): the square and nothing else, never the inside. A desk with the two calls side by side, the photographs and the coffee of the Circolo dei Congedati «La
 * Branda», which does not exist, two bunks on which one can learn the «cube»; some fifty people in the course of the day, with the children. The columns are those of the yard: to the right of the gate and in. Server thread, the plan is pure.
 */
public final class CasermeAperte {
	private static final String K = "trapani_mafia.forze.aperta.";
	public static final String ZONA = "giannettino";
	static final double DALLE = 9, ALLE = 17, AVVISA = 16.7;
	/** How far in one may go, and how far to the sides. */
	static final int FONDO = 35, LATO = 18;
	/** How many come in a day, how long they stay at least and at most, how long at each thing. */
	static final int VISITE = 52;
	private static final double RESTA = 1.1, DI_PIU = 0.9, TAPPA = 0.22;
	private static final int NUOVI = 4;

	/** Where one can stand to look: {u, v, the way}. */
	static final int[][] TAPPE = {{-13, 17, 3}, {13, 16, 1}, {-13, 24, 3}, {12, 22, 1}, {-2, 27, 0}, {-3, 14, 0}, {-13, 19, 3}, {13, 15, 1}, {-13, 25, 3}, {12, 25, 1}, {1, 26, 0}, {2, 15, 0}, {-12, 18, 3}, {12, 17, 1}, {-12, 23, 3}, {11, 23, 1}, {4, 27, 0}, {5, 21, 3}, {-6, 20, 1},
			{7, 25, 2}, {-4, 29, 3}, {4, 17, 2}, {-4, 31, 3}, {9, 30, 1}};
	/** The two that have been put there for who comes, with their doors open and nobody at the wheel [FA-14]: {right of the gate, in}, looking at it. */
	static final double[] RUOTE = {12.6, 30.5}, CINGOLI = {-8, 29.8};
	/** Those of the barracks who are there for who comes: at the desk, at the photographs, at the bunks, along the way in, by the pole. */
	private static final int[][] SERVIZIO = {{2, 24, 2}, {-16, 19, 1}, {15, 19, 3}, {-5, 9, 1}, {5, 11, 3}};

	private static final Oggi CAFFE = new Oggi("caffe_branda");
	private static final Map<UUID, Integer> TAPPA_DI = new HashMap<>();

	/** Somebody who is making the cube. */
	private static final class Cubo {
		final BlockPos dove;
		int mosse, punti;
		long da;

		Cubo(BlockPos dove, long da) {
			this.dove = dove;
			this.da = da;
		}
	}

	private static final Map<UUID, Cubo> CUBI = new HashMap<>();
	/** When a bunk that has been made is unmade for the next one. */
	private static final Map<BlockPos, Long> FATTE = new HashMap<>();
	/** How long the mark takes to go and come, at each of the four moves. */
	static final int[] GIRI = {44, 38, 32, 27};

	private CasermeAperte() {
	}

	static void clear() {
		TAPPA_DI.clear();
		CUBI.clear();
		FATTE.clear();
	}

	public static boolean giorno(long day) {
		return Ricorrenze.oggi("caserma_aperta", day);
	}

	public static boolean aperto(long day, double hour) {
		return giorno(day) && hour >= DALLE && hour < ALLE && Sistema.CERIMONIE.acceso() && Sistema.ZONE.acceso();
	}

	/** The square and the way to it. */
	static boolean visitabile(int u, int v) {
		return v < FONDO + 1 && Math.abs(u) <= LATO;
	}

	/** Where one of the two stands: {x, y, z, yaw}. */
	static double[] mostra(double[] at) {
		Zona z = ZoneMilitari.di(ZONA);
		return new double[] {z.x(0, 0) + 0.5 + (z.x(1, 0) - z.x(0, 0)) * at[0] + (z.x(0, 1) - z.x(0, 0)) * at[1], CityTerrain.standY(z.varco()[0], z.varco()[1]), z.z(0, 0) + 0.5 + (z.z(1, 0) - z.z(0, 0)) * at[0] + (z.z(0, 1) - z.z(0, 0)) * at[1], z.yaw(2)};
	}

	/** The vehicles of the open day, that stand there to be looked at and to be sat in. */
	static List<Soste.Sosta> soste(long day) {
		if (!giorno(day) || !Sistema.CERIMONIE.acceso() || !Sistema.ZONE.acceso() || !Sistema.MEZZI.acceso()) {
			return List.of();
		}
		double[] a = mostra(RUOTE), b = mostra(CINGOLI);
		return List.of(new Soste.Sosta(VehicleType.BLINDATO, 0, a[0], a[2], (float) a[3], false, VehicleEntity.IN_MOSTRA, 7, ALLE + 0.6, a[1]), new Soste.Sosta(VehicleType.CINGOLATO, 1, b[0], b[2], (float) b[3], false, VehicleEntity.IN_MOSTRA, 7, ALLE + 0.6, b[1]));
	}

	static void register() {
		Soste.register(CasermeAperte::soste);
		Ingresso.passa((p, zone, day, hour) -> zone != null && zone.id().equals(ZONA) && aperto(day, hour) && visitabile(zone.u(p.getBlockX(), p.getBlockZ()), zone.v(p.getBlockX(), p.getBlockZ())));
		SetUps.register((long day) -> cose(day));
		Usi.on((p, city, pos, state) -> {
			p.sendSystemMessage(Component.translatable(K + "banco").withStyle(ChatFormatting.GRAY));
			return true;
		}, "banco_bandi");
		Usi.on((p, city, pos, state) -> {
			p.sendOverlayMessage(Component.translatable(K + "mostra." + Math.floorMod(p.level().getGameTime() / 60, 3L)));
			return true;
		}, "mostra_caserma");
		Usi.on((p, city, pos, state) -> caffe(p), "tavolo_congedati");
		Usi.on((p, city, pos, state) -> cubo(p, city, pos, state), "branda_sfatta");
		Usi.on((p, city, pos, state) -> {
			p.sendOverlayMessage(Component.translatable(K + "cubo.fatto"));
			return true;
		}, "branda_cubo");
	}

	// ------------------------------------------------------------------ what is put up

	private static SetUps.SetUp cosa(Zona z, String id, String piece, int u, int v, int turn) {
		int x = z.x(u, v), zz = z.z(u, v);
		return new SetUps.SetUp("caserma_aperta/" + id, x, zz, DALLE - 0.6, ALLE + 0.3, () -> new Pieces().add(piece, x, CityTerrain.standY(z.varco()[0], z.varco()[1]), zz, z.way(turn)).blocks());
	}

	static List<SetUps.SetUp> cose(long day) {
		if (!giorno(day) || !Sistema.CERIMONIE.acceso() || !Sistema.ZONE.acceso()) {
			return List.of();
		}
		Zona z = ZoneMilitari.di(ZONA);
		return List.of(cosa(z, "cartello", "cartello_aperto", -6, 6, 2), cosa(z, "banco", "banco_bandi", -15, 19, 1), cosa(z, "circolo", "tavolo_congedati", -15, 25, 1), cosa(z, "mostra", "mostra_caserma", 15, 15, 3),
				cosa(z, "branda/a", "branda_sfatta", 14, 22, 3), cosa(z, "branda/b", "branda_cubo", 14, 25, 3));
	}

	// ------------------------------------------------------------------ who is there

	/** Where one of the barracks is while the yard is open, or null for who has the day off. */
	static Posto servizio(int k) {
		return k < SERVIZIO.length ? new Posto(SERVIZIO[k][0], 0, SERVIZIO[k][1], SERVIZIO[k][2], Cosa.PAUSA, false) : null;
	}

	/** When the k-th of the day comes, and when they go. */
	static double arriva(int k) {
		return DALLE + 0.1 + (ALLE - DALLE - 1.6) * k / (VISITE - 1.0);
	}

	static double vanno(int k) {
		return Math.min(ALLE - 0.05, arriva(k) + RESTA + DI_PIU * (k * 7 % 10) / 10);
	}

	/** Where the k-th is: at the gate as they come and as they go, meanwhile from one thing to the next; null when they are not there. */
	static int[] visita(int k, double hour) {
		double in = hour - arriva(k);
		if (in < 0 || hour >= vanno(k)) {
			return null;
		}
		if (in < 0.06 || vanno(k) - hour < 0.07) {
			return new int[] {4, in < 0.06 ? 1 : 2, in < 0.06 ? 0 : 2}; // on foot, beside the bar
		}
		return TAPPE[Math.floorMod(k * 5 + (int) (in / TAPPA) * 7, TAPPE.length)];
	}

	private static Predicate<Resident> adatto(int k) {
		return k % 3 == 1 ? r -> r.identity().age() >= 5 && r.identity().age() <= 12 : r -> r.faction.isEmpty() && !r.profession().lawEnforcement() && r.identity().age() >= 25 && r.identity().age() <= 82;
	}

	/** Whether somebody is one of the club at its table, or beside the bunks. */
	static boolean alTavolo(UUID who) {
		String key = Custodi.chiave(who);
		return key != null && key.startsWith("aperta/circolo");
	}

	/** Every second. */
	static void tick(ServerLevel city, long day, double hour) {
		if (!giorno(day)) {
			return;
		}
		Zona z = ZoneMilitari.di(ZONA);
		double y = CityTerrain.standY(z.varco()[0], z.varco()[1]);
		if (aperto(day, hour)) {
			int[][] club = {{-16, 23}, {-16, 24}, {-16, 25}, {16, 24}};
			for (int k = 0; k < club.length; k++) {
				tiene(city, z, y, "aperta/circolo/" + k, r -> Leva.di(r) == Leva.Come.SOLDATO && r.identity().age() >= 58 && r.identity().age() <= 84, club[k][0], club[k][1], k == 3 ? 3 : 1, null, k == 2 ? null : Accessorio.COPPOLA, k == 0 ? Gesto.SERVE : k == 3 ? Gesto.MANI_DIETRO : Gesto.CHIACCHIERA);
			}
			tiene(city, z, y, "aperta/servizio/0", r -> r.identity().age() >= 18 && r.identity().age() <= 28 && r.faction.isEmpty(), -16, 17, 1, Abito.SERVIZIO_CIVILE, null, null);
			int brought = 0;
			for (int k = 0; k < VISITE; k++) {
				String key = "aperta/visita/" + k;
				int[] at = visita(k, hour);
				boolean there = Custodi.chi(key) != null;
				if (at == null || !there && brought >= NUOVI) {
					if (at == null && there) {
						Custodi.lascia(key);
					}
					continue;
				}
				brought += there ? 0 : 1;
				tiene(city, z, y, key, adatto(k), at[0], at[1], at[2], null, null, k % 4 == 0 ? Gesto.CHIACCHIERA : k % 4 == 2 ? Gesto.BRACCIA_CONSERTE : null);
			}
		}
		for (ServerPlayer p : city.players()) {
			int u = z.u(p.getBlockX(), p.getBlockZ()), v = z.v(p.getBlockX(), p.getBlockZ());
			boolean in = v >= 0 && visitabile(u, v);
			int told = TAPPA_DI.getOrDefault(p.getUUID(), 0);
			if (in && aperto(day, hour) && told == 0) {
				TAPPA_DI.put(p.getUUID(), 1);
				p.sendSystemMessage(Component.translatable(K + "benvenuto").withStyle(ChatFormatting.GRAY));
			} else if (in && hour >= AVVISA && hour < ALLE && told < 2) {
				TAPPA_DI.put(p.getUUID(), 2);
				p.sendSystemMessage(Component.translatable(K + "chiude").withStyle(ChatFormatting.YELLOW));
			}
		}
	}

	private static void tiene(ServerLevel city, Zona z, double y, String key, Predicate<Resident> fit, int u, int v, int turn, Abito dress, Accessorio head, Gesto habit) {
		Custodi.tiene(city, key, 2_600, fit, z.x(u, v), y, z.z(u, v), z.way(turn), dress, head, null, habit);
	}

	// ------------------------------------------------------------------ what one does

	private static long giornoDi(ServerPlayer p) {
		return CityCalendar.day(p.level().getServer().overworld().getOverworldClockTime());
	}

	private static CittadinoEntity socio(int k) {
		UUID who = Custodi.chi("aperta/circolo/" + k);
		return who == null ? null : ResidentsFeature.director().entityOf(who);
	}

	/** A coffee of the club: one each. */
	private static boolean caffe(ServerPlayer p) {
		long day = giornoDi(p);
		if (CAFFE.getOrDefault(p.getUUID(), Long.MIN_VALUE) == day) {
			p.sendOverlayMessage(Component.translatable(K + "caffe.gia"));
			return true;
		}
		CAFFE.put(p.getUUID(), day);
		InPiazza.da(p, new ItemStack(BuiltInRegistries.ITEM.getValue(TrapaniIds.id("caffe"))));
		CittadinoEntity who = socio(0);
		if (who != null) {
			who.face(p, 100);
			who.gesture(Gesto.SERVE);
			Spoken.key(K + "caffe").aloud(who, 90);
		}
		return true;
	}

	/** The cube: four moves, each to be stopped at the right moment. */
	private static boolean cubo(ServerPlayer p, ServerLevel city, BlockPos pos, BlockState state) {
		long now = city.getGameTime();
		Cubo c = CUBI.get(p.getUUID());
		if (c == null || c.dove.distManhattan(pos) > 2) {
			CUBI.put(p.getUUID(), new Cubo(pos.immutable(), now));
			CittadinoEntity old = socio(3);
			if (old != null) {
				old.face(p, 160);
				Spoken.key(K + "cubo.spiega").aloud(old, 110);
			}
			p.sendSystemMessage(Component.translatable(K + "cubo.come").withStyle(ChatFormatting.GRAY));
			return true;
		}
		if (now - c.da < 8) {
			return true;
		}
		int got = Barra.voto(Barra.posto(now - c.da, GIRI[c.mosse]));
		c.punti += got;
		p.sendSystemMessage(Component.translatable(K + "cubo.mossa." + c.mosse, Component.translatable(K + "cubo.voto." + got)).withStyle(got == 2 ? ChatFormatting.GREEN : got == 1 ? ChatFormatting.YELLOW : ChatFormatting.GRAY));
		c.mosse++;
		c.da = now;
		if (c.mosse < GIRI.length) {
			return true;
		}
		CUBI.remove(p.getUUID());
		int how = c.punti >= 7 ? 2 : c.punti >= 4 ? 1 : 0;
		CittadinoEntity old = socio(3);
		if (old != null) {
			old.face(p, 120);
			old.gesture(how == 2 ? Gesto.SALUTA_COPPOLA : how == 1 ? Gesto.MANO_A_CARCIOFO : Gesto.NZU);
			Spoken.key(K + "cubo.esito." + how).aloud(old, 110);
		} else {
			p.sendSystemMessage(Component.translatable(K + "cubo.esito." + how));
		}
		Ferme.cubo(p, how);
		if (how > 0) {
			rifa(city, pos, "branda_sfatta", "branda_cubo");
			FATTE.put(pos.immutable(), now + 500);
		}
		return true;
	}

	/** One bunk for another, both its cells. */
	private static void rifa(ServerLevel city, BlockPos pos, String from, String to) {
		for (BlockPos at : BlockPos.betweenClosed(pos.offset(-1, 0, -1), pos.offset(1, 0, 1))) {
			BlockState s = city.getBlockState(at);
			if (s.is(Pieces.block(from))) {
				SetUps.cambia(city, at.immutable(), SetUps.come(Pieces.block(to), s));
			}
		}
	}

	/** Every other tick: the bar of who is at it, and the bunks to be unmade. */
	static void mosse(ServerLevel city, long now) {
		CUBI.entrySet().removeIf(e -> {
			ServerPlayer p = city.getServer().getPlayerList().getPlayer(e.getKey());
			if (p == null || p.position().distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(e.getValue().dove)) > 25) {
				return true;
			}
			p.sendOverlayMessage(Barra.disegno(Barra.posto(now - e.getValue().da, GIRI[e.getValue().mosse])));
			return false;
		});
		FATTE.entrySet().removeIf(e -> {
			if (now < e.getValue()) {
				return false;
			}
			rifa(city, e.getKey(), "branda_cubo", "branda_sfatta");
			return true;
		});
	}
}
