package it.trapanimafia.provincia;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.core.provincia.Comuni.Problema;
import it.trapanimafia.core.provincia.Folla;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.economy.Money;
import it.trapanimafia.factions.FactionsFeature;
import it.trapanimafia.factions.Profile;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.provincia.NavettaPlan.Linea;
import it.trapanimafia.provincia.ScuolaPlan.Fermata;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.Paesani;
import it.trapanimafia.residents.sim.Villeggianti;
import it.trapanimafia.vehicles.Autoscuola;
import it.trapanimafia.vehicles.Soste;
import it.trapanimafia.vehicles.VehicleEntity;
import it.trapanimafia.vehicles.VehicleType;
import it.trapanimafia.vehicles.VehiclesFeature;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.live.Pieces;
import it.trapanimafia.world.live.SetUps;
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
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * The shuttle of the summer (phase 20 [PV-18]): where the mayor has set it up a small red bus takes who has left the car outside the town to the square and to the beach, from nine to seven.
 * A player with the licence may drive it, from the page of the comune: three times down to the sea and back, with those who wait at the stops; when nobody does it the bus of the comune
 * stands at the car park.
 */
public final class Navetta {
	private static final String KEY = "trapani_mafia.navetta.";
	public static final double DALLE = 9, ALLE = 18.5;
	/** How many times down to the beach, what a round is paid, and every passenger. */
	static final int GIRI = 3;
	private static final long PAGA = 900, PASSEGGERO = 90;

	/** Client -> server: from the page of a comune, «I drive the shuttle». */
	public record Prendi(String comune) implements CustomPacketPayload {
		public static final Type<Prendi> TYPE = new Type<>(TrapaniIds.id("navetta_prendi"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Prendi> CODEC = StreamCodec.composite(ByteBufCodecs.stringUtf8(40), Prendi::comune, Prendi::new);

		@Override
		public Type<Prendi> type() {
			return TYPE;
		}
	}

	private static final class Corsa {
		final UUID bus;
		final Linea linea;
		final long day;
		/** Down to the sea or back, how many times, at which stop. */
		boolean scende = true;
		int giro, next, portati;
		final List<UUID> attesa = new ArrayList<>();
		int ready = -1;

		Corsa(UUID bus, Linea linea, long day) {
			this.bus = bus;
			this.linea = linea;
			this.day = day;
		}

		/** The stops of this way, from the first one where people get on to the last one where they get off. */
		List<Fermata> fermate() {
			return scende ? linea.fermate() : linea.fermate().reversed();
		}

		Fermata qui() {
			return fermate().get(next);
		}
	}

	private static final Map<UUID, Corsa> CORSE = new HashMap<>();

	private Navetta() {
	}

	static void register() {
		PayloadTypeRegistry.serverboundPlay().register(Prendi.TYPE, Prendi.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Prendi.TYPE, (c, context) -> prendi(context.player(), c.comune()));
		ServerTickEvents.END_LEVEL_TICK.register(level -> {
			if (level.dimension() == TrapaniWorld.LEVEL && level.getGameTime() % 10 == 3 && !CORSE.isEmpty()) {
				tick(level);
			}
		});
		SetUps.register((SetUps.Around) (day, x0, z0, side) -> cartelli(ProvinciaServer.seen, day, x0, z0, side));
		Soste.register(day -> {
			List<Soste.Sosta> out = new ArrayList<>();
			StatoProvincia s = ProvinciaServer.seen;
			for (String town : s == null ? List.<String>of() : s.turismo.misure.keySet()) {
				Linea l = gira(s, town, day) ? NavettaPlan.di(town) : null;
				if (l != null && CORSE.values().stream().noneMatch(c -> c.linea == l)) {
					// half an hour here and half an hour there
					for (double h = DALLE; h < ALLE; h += 1) {
						out.add(new Soste.Sosta(VehicleType.MINIBUS, 3, l.parcheggio().x(), l.parcheggio().z(), l.parcheggio().yaw(), false, "Mare", h, h + 0.45));
						out.add(new Soste.Sosta(VehicleType.MINIBUS, 3, l.spiaggia().x(), l.spiaggia().z(), l.spiaggia().yaw(), false, "Parcheggio", h + 0.5, h + 0.95));
					}
				}
			}
			return out;
		});
	}

	static void clear() {
		CORSE.clear();
	}

	/** Whether the shuttle of a town runs on a day: when it has been set up, and there is somebody to take. */
	static boolean gira(StatoProvincia s, String comune, long day) {
		return Turismo.navetta(s, comune) && Folla.di(Comuni.of(comune), day) >= 50;
	}

	/** Whether somebody may drive it now. Both sides. */
	public static boolean serve(StatoProvincia s, String comune, long day, double hour) {
		return s != null && gira(s, comune, day) && hour >= DALLE && hour < ALLE - 1 && NavettaPlan.di(comune) != null;
	}

	/** The boards of the stops in a square of the world: on the pavement, beside where the bus stands. */
	public static List<SetUps.SetUp> cartelli(StatoProvincia s, long day, int x0, int z0, int side) {
		List<SetUps.SetUp> out = new ArrayList<>();
		for (String town : s == null ? List.<String>of() : s.turismo.misure.keySet()) {
			if (!gira(s, town, day)) {
				continue;
			}
			Linea l = NavettaPlan.di(town);
			if (l == null) {
				continue;
			}
			int n = 0;
			for (Fermata f : l.fermate()) {
				if (f.x() >= x0 && f.x() < x0 + side && f.z() >= z0 && f.z() < z0 + side) {
					out.add(cartello("navetta/" + town + "/" + n, "cartello_navetta", f, 0, 24));
				}
				n++;
			}
		}
		return out;
	}

	/** A board on the right of a stop, in the first place with room; it looks at who comes along the road. */
	public static SetUps.SetUp cartello(String id, String piece, Fermata f, double from, double to) {
		double a = Math.toRadians(f.yaw());
		int way = Math.floorMod(Math.round(f.yaw() / 90f) + 2 + 2, 4);
		List<Supplier<Map<BlockPos, BlockState>>> places = new ArrayList<>();
		for (double back : new double[] {-3, -4, 3.4, -5, 4.4, 0}) {
			for (double right : new double[] {2.3, 3.2, 4.2, 5.4}) {
				int x = (int) Math.floor(f.x() - Math.cos(a) * right - Math.sin(a) * -back), z = (int) Math.floor(f.z() - Math.sin(a) * right + Math.cos(a) * -back);
				places.add(() -> new Pieces().add(piece, x, CityTerrain.streetY(x, z) + 1, z, way).blocks());
			}
		}
		return new SetUps.SetUp(SetUps.FAR + id, (int) f.x(), (int) f.z(), from, to, places.getFirst(), places.subList(1, places.size()));
	}

	private static void prendi(ServerPlayer p, String comune) {
		if (!(p.level() instanceof ServerLevel city) || city.dimension() != TrapaniWorld.LEVEL || !Comuni.IDS.contains(comune)) {
			return;
		}
		long clock = city.getOverworldClockTime(), day = CityCalendar.day(clock);
		StatoProvincia s = ProvinciaServer.today(city.getServer());
		Linea l = serve(s, comune, day, CityCalendar.hour(clock)) ? NavettaPlan.di(comune) : null;
		String why = l == null ? "non_ora" : CORSE.containsKey(p.getUUID()) ? "gia" : !Autoscuola.licensed(p, VehicleType.MINIBUS) ? "patente" : Math.hypot(p.getX() - l.parcheggio().x(), p.getZ() - l.parcheggio().z()) > 120 ? "al_parcheggio" : null;
		VehicleEntity bus = why != null ? null : Giri.parte(city, p, l.parcheggio(), 3, "Mare");
		if (bus == null) {
			p.sendSystemMessage(Component.translatable(KEY + (why == null ? "non_ora" : why), Comuni.of(comune).nome(), l == null ? "" : l.parcheggio().via()).withStyle(ChatFormatting.GRAY));
			return;
		}
		Corsa c = new Corsa(bus.getUUID(), l, day);
		CORSE.put(p.getUUID(), c);
		meta(p, c);
		PhoneService.notify(p, Component.translatable(KEY + "mittente", Comuni.of(comune).nome()), "comune", Component.translatable(KEY + "partenza", GIRI, l.parcheggio().via(), l.spiaggia().via()));
	}

	private static void meta(ServerPlayer p, Corsa c) {
		Fermata f = c == null ? null : c.qui();
		Giri.meta(p, f, f == null ? "" : nome(c, f));
	}

	private static String nome(Corsa c, Fermata f) {
		return KEY + (f == c.linea.parcheggio() ? "parcheggio" : f == c.linea.spiaggia() ? "spiaggia" : "centro");
	}

	private static void tick(ServerLevel city) {
		long clock = city.getOverworldClockTime(), day = CityCalendar.day(clock);
		for (Iterator<Map.Entry<UUID, Corsa>> i = CORSE.entrySet().iterator(); i.hasNext(); ) {
			Map.Entry<UUID, Corsa> e = i.next();
			Corsa c = e.getValue();
			ServerPlayer p = city.getServer().getPlayerList().getPlayer(e.getKey());
			Entity found = city.getEntity(c.bus);
			if (p == null || c.day != day || CityCalendar.hour(clock) > 21) {
				if (p != null) {
					fine(city, p, c, false);
				}
				VehiclesFeature.ritira(c.bus);
				i.remove();
				continue;
			}
			if (!(found instanceof VehicleEntity bus) || p.getVehicle() != bus) {
				continue;
			}
			Fermata f = c.qui();
			double far = Giri.lontano(bus, f);
			boolean last = c.next == c.fermate().size() - 1;
			if (far < Giri.ASPETTANO && c.ready != c.next && !last) {
				c.ready = c.next;
				c.attesa.clear();
				c.attesa.addAll(Giri.aspettano(city, f, viaggiatori(c, f), Activity.PASSEGGIATA));
			}
			if (far > Giri.QUI || !Giri.ferma(bus)) {
				continue;
			}
			if (!last) {
				List<String> names = Giri.salgono(city, bus, c.attesa);
				c.portati += Math.max(1, names.size());
				c.attesa.clear();
				c.next++;
				p.sendSystemMessage(Component.translatable(KEY + (names.size() <= 1 ? "sale" : "salgono"), Math.max(1, names.size()), Component.translatable(nome(c, c.qui()))).withStyle(ChatFormatting.YELLOW));
			} else {
				Giri.scendono(city, bus, c.scende ? c.linea.mareX() : (int) f.x(), c.scende ? c.linea.mareZ() : (int) f.z(), c.scende ? Activity.MARE : Activity.PASSEGGIATA);
				c.giro += c.scende ? 0 : 1;
				if (c.giro >= GIRI) {
					fine(city, p, c, true);
					VehiclesFeature.ritira(c.bus);
					i.remove();
					continue;
				}
				p.sendSystemMessage(Component.translatable(KEY + (c.scende ? "al_mare" : "al_parcheggio_di_nuovo"), c.giro, GIRI).withStyle(ChatFormatting.YELLOW));
				c.scende = !c.scende;
				c.next = 0;
				c.ready = -1;
				bus.setSign(c.scende ? "Mare" : "Parcheggio");
			}
			meta(p, c);
		}
	}

	/** Who takes it from a stop: the visitors of the town first, who are not on the sand already; then who lives near. */
	private static List<Resident> viaggiatori(Corsa c, Fermata f) {
		int many = 2 + Math.floorMod(c.giro * 7 + c.next * 3 + (c.scende ? 0 : 5), 3);
		List<Resident> out = new ArrayList<>(Villeggianti.di(c.linea.comune(), r -> ResidentsFeature.director().entityOf(r.id()) == null && r.identity().age() >= 8, c.giro * 31L + c.next + (c.scende ? 0 : 17), many));
		if (out.size() < many) {
			out.addAll(Paesani.neighbours(f.x(), f.z(), 700, r -> r.identity().age() >= 16 && r.identity().age() <= 75 && ResidentsFeature.director().entityOf(r.id()) == null, many - out.size()));
		}
		return out;
	}

	private static void fine(ServerLevel city, ServerPlayer p, Corsa c, boolean whole) {
		Giri.meta(p, null, "");
		if (c.portati == 0) {
			p.sendSystemMessage(Component.translatable(KEY + "vuota").withStyle(ChatFormatting.GRAY));
			return;
		}
		String town = Comuni.of(c.linea.comune()).nome();
		long pay = PAGA * c.giro + PASSEGGERO * c.portati;
		EconomyService.earn(p, pay, true, "trapani_mafia.ledger.navetta", town);
		ProvinciaServer.today(city.getServer()).muovi(c.linea.comune(), Problema.TURISMO, whole ? 1 : 0.3);
		ProvinciaServer.save(city.getServer());
		if (whole) {
			FactionsFeature.setProfile(p, FactionsFeature.profile(p).withReputation(Profile.CITY, 2));
		}
		p.sendSystemMessage(Component.translatable(KEY + (whole ? "finita" : "interrotta"), c.portati, town, Money.format(pay)).withStyle(whole ? ChatFormatting.GREEN : ChatFormatting.GOLD));
	}
}
