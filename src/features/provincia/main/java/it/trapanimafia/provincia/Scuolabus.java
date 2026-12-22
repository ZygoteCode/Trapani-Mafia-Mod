package it.trapanimafia.provincia;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.DailyEvents;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.core.provincia.Comuni.Problema;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.economy.Money;
import it.trapanimafia.events.autisti.Autisti;
import it.trapanimafia.factions.FactionsFeature;
import it.trapanimafia.factions.Profile;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.provincia.ScuolaPlan.Fermata;
import it.trapanimafia.provincia.ScuolaPlan.Giro;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.Paesani;
import it.trapanimafia.vehicles.Autoscuola;
import it.trapanimafia.vehicles.Soste;
import it.trapanimafia.vehicles.VehicleEntity;
import it.trapanimafia.vehicles.VehicleType;
import it.trapanimafia.vehicles.VehiclesFeature;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.TrapaniWorld;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * The school bus of a town (phase 20 [PV-29]): on the mornings of school, before half past seven, a player with the licence may take it from the page of the comune; at the four
 * corners of the round the children wait with their bags, get on, chatter, and at a quarter past eight at the latest they have to be at the gate. When nobody asks for it the driver of
 * the comune does it, and the yellow bus is before the school when it opens and when it shuts.
 */
public final class Scuolabus {
	private static final String KEY = "trapani_mafia.scuolabus.";
	/** From when to when one can take it, when the bell rings, how near a stop counts as there, how slow is standing still. */
	public static final double DALLE = 6.3, ALLE = 7.6, CAMPANA = 8.25;
	private static final double QUI = 8, STILL = 0.06, ASPETTANO = 95;
	private static final long PAGA = 1_800, BIMBO = 150;

	/** Client -> server: from the page of a comune, «I drive the school bus». */
	public record Prendi(String comune) implements CustomPacketPayload {
		public static final Type<Prendi> TYPE = new Type<>(TrapaniIds.id("scuolabus_prendi"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Prendi> CODEC = StreamCodec.composite(ByteBufCodecs.STRING_UTF8, Prendi::comune, Prendi::new);

		@Override
		public Type<Prendi> type() {
			return TYPE;
		}
	}

	/** A round going on. */
	private static final class Corsa {
		final UUID bus;
		final Giro giro;
		final long day;
		int next, saliti;
		/** The children who wait at the next corner, and those already on the bus. */
		final List<UUID> attesa = new ArrayList<>();
		final Set<UUID> presi = new HashSet<>();
		int ready = -1;

		Corsa(UUID bus, Giro giro, long day) {
			this.bus = bus;
			this.giro = giro;
			this.day = day;
		}
	}

	private static final Map<UUID, Corsa> CORSE = new HashMap<>();
	/** The towns whose bus a player has taken today. */
	private static final Map<String, Long> FATTI = new HashMap<>();

	private Scuolabus() {
	}

	static void register() {
		PayloadTypeRegistry.serverboundPlay().register(Prendi.TYPE, Prendi.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Prendi.TYPE, (c, context) -> prendi(context.player(), c.comune()));
		ServerTickEvents.END_LEVEL_TICK.register(level -> {
			if (level.dimension() == TrapaniWorld.LEVEL && level.getGameTime() % 10 == 6 && !CORSE.isEmpty()) {
				tick(level);
			}
		});
		// that of the comune, at the gate
		Soste.register(day -> {
			List<Soste.Sosta> out = new ArrayList<>();
			for (Comuni.Profilo c : DailyEvents.school(day) && CityCalendar.weekday(day) < 5 && !CityCalendar.holiday(day) ? Comuni.all() : List.<Comuni.Profilo>of()) {
				Giro g = c.id().equals("trapani") || c.abitanti() > 13_000 ? null : ScuolaPlan.di(c.id());
				if (g != null) {
					boolean mine = FATTI.getOrDefault(c.id(), Long.MIN_VALUE) == day;
					if (!mine) {
						out.add(new Soste.Sosta(VehicleType.MINIBUS, 2, g.scuola().x(), g.scuola().z(), g.scuola().yaw(), false, "Scuola", 7.8, 8.6));
					}
					out.add(new Soste.Sosta(VehicleType.MINIBUS, 2, g.scuola().x(), g.scuola().z(), g.scuola().yaw(), false, "Scuola", 13.1, 13.9));
				}
			}
			return out;
		});
	}

	static void clear() {
		CORSE.clear();
		FATTI.clear();
	}

	/** Whether there is a round to do in a town at an hour of a day. Both sides. */
	public static boolean serve(String comune, long day, double hour) {
		return DailyEvents.school(day) && CityCalendar.weekday(day) < 5 && !CityCalendar.holiday(day) && hour >= DALLE && hour < ALLE && !comune.equals("trapani") && ScuolaPlan.di(comune) != null;
	}

	private static void prendi(ServerPlayer p, String comune) {
		if (!(p.level() instanceof ServerLevel city) || city.dimension() != TrapaniWorld.LEVEL || !Comuni.IDS.contains(comune)) {
			return;
		}
		long clock = city.getOverworldClockTime(), day = CityCalendar.day(clock);
		Giro g = ScuolaPlan.di(comune);
		String why = g == null || !serve(comune, day, CityCalendar.hour(clock)) ? "non_ora" : FATTI.getOrDefault(comune, Long.MIN_VALUE) == day ? "gia_fatto" : CORSE.containsKey(p.getUUID()) ? "gia" : !Autoscuola.licensed(p, VehicleType.MINIBUS) ? "patente"
				: Math.hypot(p.getX() - g.scuola().x(), p.getZ() - g.scuola().z()) > 120 ? "alla_scuola" : null;
		VehicleEntity bus = why != null ? null : VehiclesFeature.type(VehicleType.MINIBUS).create(city, EntitySpawnReason.EVENT);
		if (bus == null) {
			p.sendSystemMessage(Component.translatable(KEY + (why == null ? "non_ora" : why), Comuni.of(comune).nome()).withStyle(ChatFormatting.GRAY));
			return;
		}
		Fermata f = g.scuola();
		bus.snapTo(f.x(), CityTerrain.surfaceY(city, f.x(), f.z()), f.z(), f.yaw(), 0f);
		bus.setYBodyRot(f.yaw());
		bus.setYHeadRot(f.yaw());
		bus.setColor(2);
		bus.setSign("Scuola");
		bus.setOwner(p.getUUID());
		bus.setDuty(true);
		if (!city.addFreshEntity(bus)) {
			return;
		}
		FATTI.put(comune, day);
		Corsa c = new Corsa(bus.getUUID(), g, day);
		CORSE.put(p.getUUID(), c);
		meta(p, c);
		PhoneService.notify(p, Component.translatable(KEY + "mittente", Comuni.of(comune).nome()), "comune", Component.translatable(KEY + "partenza", g.fermate().size(), g.fermate().getFirst().via(), CityCalendar.clock(CAMPANA)));
	}

	private static void meta(ServerPlayer p, Corsa c) {
		if (ServerPlayNetworking.canSend(p, Autisti.Meta.TYPE)) {
			Fermata f = c == null ? null : c.next < c.giro.fermate().size() ? c.giro.fermate().get(c.next) : c.giro.scuola();
			ServerPlayNetworking.send(p, f == null ? new Autisti.Meta(0, 0, "", 0) : new Autisti.Meta((int) Math.floor(f.x()), (int) Math.floor(f.z()), f == c.giro.scuola() ? "trapani_mafia.scuolabus.scuola" : f.via(), 0xFFE0A800));
		}
	}

	private static void tick(ServerLevel city) {
		long clock = city.getOverworldClockTime(), day = CityCalendar.day(clock);
		double hour = CityCalendar.hour(clock);
		for (Iterator<Map.Entry<UUID, Corsa>> i = CORSE.entrySet().iterator(); i.hasNext(); ) {
			Map.Entry<UUID, Corsa> e = i.next();
			Corsa c = e.getValue();
			ServerPlayer p = city.getServer().getPlayerList().getPlayer(e.getKey());
			Entity found = city.getEntity(c.bus);
			if (p == null || c.day != day || hour > 10 || found == null && hour > CAMPANA) {
				if (p != null) {
					meta(p, null);
					p.sendSystemMessage(Component.translatable(KEY + "perso").withStyle(ChatFormatting.GRAY));
				}
				VehiclesFeature.RECALLED.add(c.bus);
				i.remove();
				continue;
			}
			if (!(found instanceof VehicleEntity bus) || p.getVehicle() != bus) {
				continue;
			}
			boolean still = bus.getDeltaMovement().horizontalDistance() < STILL;
			if (c.next < c.giro.fermate().size()) {
				Fermata f = c.giro.fermate().get(c.next);
				double far = Math.hypot(bus.getX() - f.x(), bus.getZ() - f.z());
				if (far < ASPETTANO && c.ready != c.next) {
					c.ready = c.next;
					aspettano(city, c, f);
				}
				if (still && far <= QUI) {
					salgono(city, p, bus, c, f);
				}
			} else if (still && Math.hypot(bus.getX() - c.giro.scuola().x(), bus.getZ() - c.giro.scuola().z()) <= QUI + 3) {
				arriva(city, p, bus, c, hour);
				i.remove();
			}
		}
	}

	/** The children of the corner come out with their bags. */
	private static void aspettano(ServerLevel city, Corsa c, Fermata f) {
		c.attesa.clear();
		List<Resident> near = Paesani.neighbours(f.x(), f.z(), 700, r -> r.identity().age() >= 5 && r.identity().age() <= 11 && !c.presi.contains(r.id()), 2 + (int) Math.floorMod((long) f.x(), 2L));
		double side = Math.toRadians(f.yaw());
		int k = 0;
		for (Resident r : near) {
			// on the pavement, on the right of the bus
			int x = (int) Math.floor(f.x() - Math.cos(side) * 2.4 - Math.sin(side) * (k - 1)), z = (int) Math.floor(f.z() - Math.sin(side) * 2.4 + Math.cos(side) * (k - 1));
			CittadinoEntity e = ResidentsFeature.director().materializeAt(city, r, new BlockPos(x, CityTerrain.standY(x, z), z), 2_400);
			if (e != null) {
				e.setTarget(x, z, Activity.SCHOOL, 1);
				c.attesa.add(r.id());
				k++;
			}
		}
	}

	private static void salgono(ServerLevel city, ServerPlayer p, VehicleEntity bus, Corsa c, Fermata f) {
		city.playSound(null, bus.getX(), bus.getY() + 1, bus.getZ(), Autisti.PORTE, SoundSource.NEUTRAL, 1f, 1.05f);
		List<String> names = new ArrayList<>();
		for (UUID id : c.attesa) {
			CittadinoEntity e = ResidentsFeature.director().entityOf(id);
			Resident r = Paesani.get(id);
			if (e != null && r != null) {
				e.pinnedUntil = city.getGameTime() + 6_000;
				e.startRiding(bus, true, true);
				names.add(r.identity().firstName());
				c.presi.add(id);
			}
		}
		c.saliti += Math.max(names.size(), 1);
		c.attesa.clear();
		c.next++;
		Fermata next = c.next < c.giro.fermate().size() ? c.giro.fermate().get(c.next) : null;
		Component who = names.isEmpty() ? Component.translatable(KEY + "sale_uno") : Component.translatable(names.size() == 1 ? KEY + "sale" : KEY + "salgono", String.join(", ", names));
		p.sendSystemMessage(Component.empty().append(who).append(" ").append(next == null ? Component.translatable(KEY + "ora_scuola", CityCalendar.clock(CAMPANA)) : Component.translatable(KEY + "prossima", next.via())).withStyle(ChatFormatting.YELLOW));
		meta(p, c);
	}

	private static void arriva(ServerLevel city, ServerPlayer p, VehicleEntity bus, Corsa c, double hour) {
		city.playSound(null, bus.getX(), bus.getY() + 1, bus.getZ(), Autisti.PORTE, SoundSource.NEUTRAL, 1f, 1f);
		for (Entity e : List.copyOf(bus.getPassengers())) {
			if (e instanceof CittadinoEntity kid) {
				kid.stopRiding();
				kid.setTarget(c.giro.scuolaX(), c.giro.scuolaZ(), Activity.SCHOOL, 2);
				kid.pinnedUntil = city.getGameTime() + 400;
			}
		}
		meta(p, null);
		boolean early = hour <= CAMPANA;
		long pay = (PAGA + BIMBO * c.saliti) * (early ? 1 : 2) / (early ? 1 : 3);
		Comuni.Profilo town = Comuni.of(c.giro.comune());
		EconomyService.earn(p, pay, true, "trapani_mafia.ledger.scuolabus", town.nome());
		FactionsFeature.setProfile(p, FactionsFeature.profile(p).withReputation(Profile.CITY, early ? 2 : 1));
		ProvinciaServer.today(city.getServer()).muovi(town.id(), Problema.SPOPOLAMENTO, early ? 0.5 : 0.2);
		ProvinciaServer.save(city.getServer());
		p.sendSystemMessage(Component.translatable(KEY + (early ? "puntuale" : "tardi"), c.saliti, Money.format(pay)).withStyle(early ? ChatFormatting.GREEN : ChatFormatting.GOLD));
		VehiclesFeature.RECALLED.add(bus.getUUID());
	}
}
