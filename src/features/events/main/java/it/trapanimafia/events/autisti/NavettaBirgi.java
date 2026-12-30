package it.trapanimafia.events.autisti;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.DailyEvents;
import it.trapanimafia.core.ModLang;
import it.trapanimafia.core.Riparo;
import it.trapanimafia.core.TrapaniScheduler;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.economy.Money;
import it.trapanimafia.events.birgi.Birgi;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.vehicles.Autoscuola;
import it.trapanimafia.vehicles.VehicleEntity;
import it.trapanimafia.vehicles.VehicleType;
import it.trapanimafia.vehicles.VehiclesFeature;
import it.trapanimafia.world.Arrivo;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.live.cielo.Voli;
import it.trapanimafia.world.signals.Linee;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * The shuttle of the airport with the player at the wheel (phase 19 [UL-41]): the dispatcher of the terminal gives the run of the next flight on a coach. One drives it through the town as far as the end of via Libica; the
 * seventeen kilometres of the provincial road are a declared jump, and one is at the wheel again on the way in to the airport; at the stop before the terminal they get off with their suitcases, and who has just landed gets on; then back. Paid for each
 * way, more when who has a flight to catch is there in time. Figures of the game.
 */
public final class NavettaBirgi implements DialogueOptions.Provider {
	/** The end of the town on the road to the airport, where the jump is; where one comes out of it at the airport, and the stop there; where one leaves it. {x, z, yaw}. */
	static final double[] CONFINE = {1861.0, 2245, 5}, INGRESSO = {-1632, 13025.5, 125}, FERMATA = {-1892, 12854, 0}, USCITA = {-1762, 13002, 0}, RIENTRO = {1856.4, 2340, 185};
	/** Cents: for the way there, what being in time adds, for the way back; the minutes of the calendar the road takes. */
	static final long ANDATA = 3_000, PUNTUALE = 900, RITORNO = 2_400;
	static final int STRADA = 35;
	private static final double QUI = 13, STILL = 0.06;
	private static final int AWAY = 2400;

	private enum Tappa {
		CITTA, AEROPORTO, SBARCO, USCITA, CASA, FINE
	}

	private static final class Corsa {
		final UUID coach;
		/** The minute of the day it leaves the terminal, and how many go and come back. */
		final int leaves, going, coming;
		Tappa tappa = Tappa.CITTA;
		long seen, pay;
		boolean jumping;

		Corsa(UUID coach, int leaves, int going, int coming, long now) {
			this.coach = coach;
			this.leaves = leaves;
			this.going = going;
			this.coming = coming;
			this.seen = now;
		}
	}

	private static final Map<UUID, Corsa> CORSE = new HashMap<>();

	private NavettaBirgi() {
	}

	public static void register() {
		DialogueOptions.register(new NavettaBirgi());
		net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STOPPED.register(s -> CORSE.clear());
		Riparo.server(server -> {
			if (server.getTickCount() % 10 == 8 && !CORSE.isEmpty()) {
				tick(server);
			}
		});
	}

	/** The minute of the day the next shuttle leaves the terminal, when that is between five and fifty minutes from now; -1 when there is none. Pure. */
	static int prossima(double[] departures, int now) {
		int best = -1;
		for (double d : departures) {
			int leaves = (int) Math.round(Birgi.leavesTerminal(d) * 60);
			if (leaves - now >= TurnoAutista.LEAD_MIN && leaves - now <= TurnoAutista.LEAD_MAX && (best < 0 || leaves < best)) {
				best = leaves;
			}
		}
		return best;
	}

	/** What the way there is worth when one gets to the airport so many minutes late. Pure. */
	static long paga(int late) {
		return late <= 5 ? ANDATA + PUNTUALE : late <= 25 ? ANDATA : ANDATA / 2;
	}

	private static String hhmm(int minutes) {
		return String.format(Locale.ROOT, "%d:%02d", Math.floorMod(minutes / 60, 24), Math.floorMod(minutes, 60));
	}

	private static Spoken say(String key, Object... args) {
		return new Spoken(ModLang.text(ModLang.SICILIAN, key, args), ModLang.text(ModLang.ITALIAN, key, args), ModLang.text(ModLang.ENGLISH, key, args), "comune");
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		if (!r.id().equals(Autisti.dispatcher()) || r.activity != Activity.WORK || CORSE.containsKey(p.getUUID()) || Autisti.busy(p.getUUID())) {
			return;
		}
		long clock = p.level().getOverworldClockTime(), day = CityCalendar.day(clock);
		int next = Linee.sciopero(day) ? -1 : prossima(Voli.departures(day), (int) (CityCalendar.hour(clock) * 60));
		if (next >= 0) {
			out.add(new DialogueOptions.Option("navetta_birgi", Component.translatable("trapani_mafia.navetta.guida.opzione", hhmm(next)), 9));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		if (!id.equals("navetta_birgi") || !r.id().equals(Autisti.dispatcher()) || !(p.level() instanceof ServerLevel city)) {
			return null;
		}
		if (!Autoscuola.licensed(p, VehicleType.UTILITARIA)) {
			return DialogueOptions.Reply.of(say("trapani_mafia.autisti.dice.patente"));
		}
		long clock = city.getOverworldClockTime(), day = CityCalendar.day(clock);
		int leaves = prossima(Voli.departures(day), (int) (CityCalendar.hour(clock) * 60));
		double[] bay = Linee.BAYS[1];
		VehicleEntity coach = leaves < 0 ? null : VehiclesFeature.type(VehicleType.CORRIERA).create(city, EntitySpawnReason.EVENT);
		if (coach == null) {
			return DialogueOptions.Reply.of(say("trapani_mafia.autisti.dice.niente"));
		}
		coach.snapTo(bay[0], CityTerrain.surfaceY(city, bay[0], bay[1]), bay[1], 180f, 0f);
		coach.setYBodyRot(180f);
		coach.setYHeadRot(180f);
		VehiclesFeature.affida(coach, p.getUUID());
		coach.setDuty(true);
		coach.setSign("BIRGI AEROPORTO");
		if (!city.addFreshEntity(coach)) {
			return null;
		}
		Birgi.Domanda d = Birgi.domanda(Birgi.passengers(DailyEvents.summer(day)));
		// a coach has fifty seats: who does not find one takes the next
		Corsa c = new Corsa(coach.getUUID(), leaves, Math.min(50, d.shuttle()), Math.min(50, d.shuttle() * 4 / 5), city.getGameTime());
		CORSE.put(p.getUUID(), c);
		Arrivo.prepara(city, INGRESSO[0], INGRESSO[1]); // the airport, while one drives through the town
		pin(p, c);
		return DialogueOptions.Reply.of(say("trapani_mafia.navetta.guida.dice", hhmm(leaves), Integer.toString(c.going)));
	}

	private static void pin(ServerPlayer p, Corsa c) {
		double[] at = switch (c == null ? Tappa.FINE : c.tappa) {
			case CITTA -> CONFINE;
			case AEROPORTO, SBARCO -> FERMATA;
			case USCITA -> USCITA;
			case CASA -> new double[] {Linee.TERMINAL_X, Linee.TERMINAL_Z};
			case FINE -> null;
		};
		if (ServerPlayNetworking.canSend(p, Autisti.Meta.TYPE)) {
			ServerPlayNetworking.send(p, at == null ? new Autisti.Meta(0, 0, "", 0) : new Autisti.Meta((int) at[0], (int) at[1], "trapani_mafia.navetta.guida.tappa." + c.tappa.name().toLowerCase(Locale.ROOT), 0xFF1E88E5));
		}
	}

	private static void tick(MinecraftServer server) {
		ServerLevel city = TrapaniWorld.level(server);
		if (city == null) {
			return;
		}
		long clock = city.getOverworldClockTime(), now = city.getGameTime();
		int minute = (int) (CityCalendar.hour(clock) * 60);
		for (var it = CORSE.entrySet().iterator(); it.hasNext(); ) {
			var e = it.next();
			ServerPlayer p = server.getPlayerList().getPlayer(e.getKey());
			Corsa c = e.getValue();
			if (p != null && c.jumping) {
				c.seen = now;
				continue;
			}
			Entity found = city.getEntity(c.coach);
			boolean aboard = p != null && found instanceof VehicleEntity && p.getVehicle() == found;
			c.seen = aboard ? now : c.seen;
			if (p == null || !(found instanceof VehicleEntity v) || v.isRemoved() || now - c.seen > AWAY || c.tappa == Tappa.FINE && !aboard) {
				VehiclesFeature.ritira(c.coach);
				it.remove();
				if (p != null) {
					pin(p, null);
				}
				continue;
			}
			if (!aboard || c.tappa == Tappa.FINE) {
				continue;
			}
			double x = v.getX(), z = v.getZ();
			switch (c.tappa) {
				case CITTA -> {
					if (minute < c.leaves && Math.hypot(x - Linee.TERMINAL_X, z - Linee.TERMINAL_Z) > 60 && now % 100 < 10) {
						p.sendOverlayMessage(Component.translatable("trapani_mafia.navetta.guida.presto").withStyle(ChatFormatting.RED));
					}
					if (Math.hypot(x - CONFINE[0], z - CONFINE[1]) < QUI) {
						int late = minute - c.leaves - 25;
						long pay = paga(late);
						c.pay += pay;
						c.tappa = Tappa.AEROPORTO;
						salta(city, p, v, c, INGRESSO);
						p.sendSystemMessage(Component.translatable("trapani_mafia.navetta.guida.strada").withStyle(ChatFormatting.GRAY));
					}
				}
				case AEROPORTO -> {
					if (v.passo() < STILL && Math.hypot(x - FERMATA[0], z - FERMATA[1]) < QUI + 6) {
						city.playSound(null, x, v.getY() + 1, z, Autisti.PORTE, SoundSource.NEUTRAL, 1f, 1f);
						p.sendSystemMessage(Component.translatable("trapani_mafia.navetta.guida.scendono", c.going).withStyle(ChatFormatting.YELLOW));
						c.tappa = Tappa.SBARCO;
						Arrivo.prepara(city, RIENTRO[0], RIENTRO[1]);
						c.seen = now;
						UUID who = p.getUUID();
						TrapaniScheduler.later(160, s -> {
							ServerPlayer q = s.getPlayerList().getPlayer(who);
							if (q != null && CORSE.get(who) == c && c.tappa == Tappa.SBARCO) {
								q.sendSystemMessage(Component.translatable("trapani_mafia.navetta.guida.salgono", c.coming).withStyle(ChatFormatting.YELLOW));
								c.tappa = Tappa.USCITA;
								pin(q, c);
							}
						});
						pin(p, c);
					}
				}
				case USCITA -> {
					if (Math.hypot(x - USCITA[0], z - USCITA[1]) < QUI + 3) {
						c.tappa = Tappa.CASA;
						salta(city, p, v, c, RIENTRO);
						p.sendSystemMessage(Component.translatable("trapani_mafia.navetta.guida.strada_ritorno").withStyle(ChatFormatting.GRAY));
					}
				}
				case CASA -> {
					if (v.passo() < STILL && Math.hypot(x - Linee.TERMINAL_X, z - Linee.TERMINAL_Z) < 26) {
						city.playSound(null, x, v.getY() + 1, z, Autisti.PORTE, SoundSource.NEUTRAL, 1f, 1f);
						c.pay += RITORNO;
						EconomyService.earn(p, c.pay, true, "trapani_mafia.ledger.corsa_autobus", Autisti.DITTA);
						PhoneService.notify(p, Component.literal(Autisti.DITTA), "comune", Component.translatable("trapani_mafia.navetta.guida.finita", c.going, c.coming, Money.format(c.pay)));
						c.tappa = Tappa.FINE;
						pin(p, c);
					}
				}
				default -> {
				}
			}
		}
	}

	/** The road one does not drive: the coach and who drives it come out of it farther on; the clock goes on with it for who plays alone. */
	private static void salta(ServerLevel city, ServerPlayer p, VehicleEntity v, Corsa c, double[] to) {
		c.jumping = true;
		p.stopRiding();
		for (int dx = -1; dx <= 1; dx++) {
			for (int dz = -1; dz <= 1; dz++) {
				city.getChunk(((int) to[0] >> 4) + dx, ((int) to[1] >> 4) + dz);
			}
		}
		double y = CityTerrain.surfaceY(city, to[0], to[1]);
		p.teleportTo(city, to[0], y, to[1], Set.of(), (float) to[2], 0f, true);
		v.snapTo(to[0], y, to[1], (float) to[2], 0f);
		v.setYBodyRot((float) to[2]);
		v.setYHeadRot((float) to[2]);
		if (city.getServer().getPlayerList().getPlayerCount() == 1) {
			city.getServer().getCommands().performPrefixedCommand(city.getServer().createCommandSourceStack().withSuppressedOutput(), "time add " + STRADA * 1000 / 60);
		}
		UUID who = p.getUUID();
		TrapaniScheduler.later(10, s -> {
			ServerPlayer q = s.getPlayerList().getPlayer(who);
			Entity coach = city.getEntity(c.coach);
			if (q != null && coach != null) {
				q.startRiding(coach, true, true);
			}
			c.jumping = false;
			if (q != null) {
				pin(q, c);
			}
		});
	}
}
