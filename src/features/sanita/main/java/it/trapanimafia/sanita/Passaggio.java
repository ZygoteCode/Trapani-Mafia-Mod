package it.trapanimafia.sanita;

import it.trapanimafia.core.ModLang;
import it.trapanimafia.events.autisti.Autisti;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.vehicles.VehicleEntity;
import it.trapanimafia.world.CityTerrain;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import java.util.function.BiConsumer;

/**
 * Somebody who cannot drive is taken to the hospital, or home (phase 27 [OS-37, OS-38]), by a player at the wheel: one stops at the door, they come out and get in beside; on the way they talk, and say so when one brakes too hard; at the
 * end they get off and thank. No money. Server thread.
 */
final class Passaggio {
	enum Passo {
		VAI, SALE, STRADA
	}

	private static final String K = "trapani_mafia.vento.";
	/** By who drives: one at a time. */
	private static final Map<UUID, Passaggio> IN_CORSO = new HashMap<>();
	/** How near the door one must stop; how slow is standing still; how much slower in half a second is a jolt. */
	private static final double PORTA = 15, FERMO = 0.05, SCOSSA = 0.13;
	/** How many things they talk about. */
	static final int CHIACCHIERE = 10;

	final UUID guida, chi;
	/** From where to where, {x, z}; whether the end is a hospital. */
	final int[] da, a;
	final boolean ospedale;
	/** The vehicle it must be, or null for whichever one drives. */
	final UUID mezzo;
	private final BiConsumer<ServerPlayer, Integer> dopo;
	Passo passo = Passo.VAI;
	private long quando;
	private int scosse, detto;
	private double prima;
	private UUID sopra;

	private Passaggio(UUID driver, UUID who, int[] from, int[] to, boolean hospital, UUID vehicle, BiConsumer<ServerPlayer, Integer> then) {
		guida = driver;
		chi = who;
		da = from;
		a = to;
		ospedale = hospital;
		mezzo = vehicle;
		dopo = then;
	}

	static void clear() {
		IN_CORSO.clear();
	}

	static Passaggio di(UUID driver) {
		return IN_CORSO.get(driver);
	}

	/** Whether somebody is being taken somewhere now. */
	static boolean porta(UUID who) {
		return IN_CORSO.values().stream().anyMatch(p -> p.chi.equals(who));
	}

	/** @param then what to do at the end, with how many jolts there have been; -1 when it has come to nothing */
	static void comincia(ServerPlayer driver, Resident who, int[] from, int[] to, boolean hospital, UUID vehicle, BiConsumer<ServerPlayer, Integer> then) {
		Passaggio p = new Passaggio(driver.getUUID(), who.id(), from, to, hospital, vehicle, then);
		IN_CORSO.put(driver.getUUID(), p);
		meta(driver, from, "meta.prendi");
	}

	/** It comes to nothing: whoever is aboard gets off. */
	static void annulla(ServerLevel city, UUID driver) {
		Passaggio p = IN_CORSO.remove(driver);
		if (p != null) {
			p.scende();
			ServerPlayer q = city.getServer().getPlayerList().getPlayer(driver);
			if (q != null) {
				meta(q, new int[] {0, 0}, "");
			}
		}
	}

	private void scende() {
		CittadinoEntity e = ResidentsFeature.director().entityOf(chi);
		if (e != null) {
			e.stopRiding();
			e.pinnedUntil = e.level().getGameTime() + 160;
		}
	}

	static void meta(ServerPlayer p, int[] at, String key) {
		if (ServerPlayNetworking.canSend(p, Autisti.Meta.TYPE)) {
			ServerPlayNetworking.send(p, new Autisti.Meta(at[0], at[1], key.isEmpty() ? "" : K + key, 0xFF2F7FA8));
		}
	}

	/** Every half a second. */
	static void tick(ServerLevel city) {
		for (Iterator<Map.Entry<UUID, Passaggio>> i = Map.copyOf(IN_CORSO).entrySet().iterator(); i.hasNext(); ) {
			Passaggio g = i.next().getValue();
			ServerPlayer p = city.getServer().getPlayerList().getPlayer(g.guida);
			if (p == null || p.level() != city) {
				g.scende();
				IN_CORSO.remove(g.guida);
			} else {
				g.passo(city, p);
			}
		}
	}

	private void dice(ServerPlayer p, CittadinoEntity e, String key) {
		String k = K + key;
		if (e != null) {
			e.say(ModLang.text(ModLang.SICILIAN, k), ModLang.text(ModLang.ITALIAN, k), ModLang.text(ModLang.ENGLISH, k), 90);
		}
		Resident r = it.trapanimafia.residents.sim.Paesani.get(chi);
		p.sendSystemMessage(Component.translatable("trapani_mafia.ospedale.dice", Component.literal(r == null ? "" : r.identity().firstName()), Component.translatable(k)).withStyle(ChatFormatting.WHITE));
	}

	private void passo(ServerLevel city, ServerPlayer p) {
		long now = city.getGameTime();
		VehicleEntity v = p.getVehicle() instanceof VehicleEntity o && (mezzo == null || o.getUUID().equals(mezzo)) ? o : null;
		CittadinoEntity e = ResidentsFeature.director().entityOf(chi);
		switch (passo) {
			case VAI -> {
				if (v == null || v.passo() > FERMO || Math.hypot(v.getX() - da[0], v.getZ() - da[1]) > PORTA) {
					return;
				}
				if (v.kind().seatCount() < 2 || v.getPassengers().size() > 1) {
					if (now % 100 < 10) {
						p.sendOverlayMessage(Component.translatable(K + "posto"));
					}
					return;
				}
				Resident r = it.trapanimafia.residents.sim.Paesani.get(chi);
				if (e == null && r != null) {
					e = ResidentsFeature.director().materializeAt(city, r, new BlockPos(da[0], CityTerrain.standY(da[0], da[1]), da[1]), 900);
				}
				if (e == null) {
					fine(p, -1);
					p.sendSystemMessage(Component.translatable(K + "nessuno").withStyle(ChatFormatting.GRAY));
					return;
				}
				sopra = v.getUUID();
				passo = Passo.SALE;
				quando = now;
				dice(p, e, "sale." + Math.floorMod(chi.hashCode(), 3));
			}
			case SALE -> {
				if (v == null || !v.getUUID().equals(sopra) || e == null || v.passo() > 0.2 && now - quando > 40) { // one has driven off without them
					passo = Passo.VAI;
					return;
				}
				e.pinnedUntil = now + 600;
				e.setTarget(v.getBlockX(), v.getBlockZ(), e.resident().activity, 1);
				if (e.distanceTo(v) < 4.2 || now - quando > 200) {
					e.stopRiding();
					if (e.startRiding(v, true, true)) {
						passo = Passo.STRADA;
						quando = now;
						prima = 0;
						meta(p, a, ospedale ? "meta.ospedale" : "meta.casa");
						p.sendSystemMessage(Component.translatable(K + (ospedale ? "verso.ospedale" : "verso.casa")).withStyle(ChatFormatting.AQUA));
					}
				}
			}
			case STRADA -> {
				if (e == null || e.getVehicle() == null) { // they have got off by themselves, or are nowhere: it is over all the same
					fine(p, -1);
					return;
				}
				e.pinnedUntil = now + 600;
				if (!(e.getVehicle() instanceof VehicleEntity under)) {
					return;
				}
				double pace = under.passo();
				if (prima - pace > SCOSSA) {
					scosse++;
					dice(p, e, "piano." + scosse % 3);
				} else if (now - quando > 260 + 320L * detto && detto < 4 && pace > 0.05) {
					dice(p, e, "parla." + Math.floorMod(chi.hashCode() / 7 + detto, CHIACCHIERE));
					detto++;
				}
				prima = pace;
				if (pace < FERMO && Math.hypot(under.getX() - a[0], under.getZ() - a[1]) < PORTA + 3) {
					e.stopRiding();
					e.snapTo(a[0] + 0.5, CityTerrain.standY(a[0], a[1]), a[1] + 0.5, e.getYRot(), 0);
					e.pinnedUntil = now + 220;
					dice(p, e, scosse == 0 ? "grazie.liscio" : scosse <= 2 ? "grazie.bene" : "grazie.scosso");
					e.resident().relation(p.getUUID()).changeAffinity(scosse <= 2 ? 8 : 4);
					e.resident().relation(p.getUUID()).remember("passaggio");
					fine(p, scosse);
				}
			}
		}
	}

	private void fine(ServerPlayer p, int jolts) {
		IN_CORSO.remove(guida);
		meta(p, new int[] {0, 0}, "");
		dopo.accept(p, jolts);
	}
}
