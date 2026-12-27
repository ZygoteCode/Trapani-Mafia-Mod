package it.trapanimafia.events.autisti;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.ModLang;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.core.TrapaniSounds;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.economy.Money;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Census;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.Programme;
import it.trapanimafia.vehicles.Autoscuola;
import it.trapanimafia.vehicles.VehicleEntity;
import it.trapanimafia.vehicles.VehicleType;
import it.trapanimafia.vehicles.VehiclesFeature;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.signals.Linee;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The player at the wheel (phase 19 [UL-41], TurnoAutista): at the terminal the dispatcher of the invented «Trasporti Drepano» gives a run of a line, on the
 * bus or on the small electric pollicino, a few minutes before it leaves; the stops of the timetable one after the other, the doors that hiss open when the
 * bus stands at one, who gets on and off, the points of punctuality; the pay of the run at the end. Or a shift in a white taxi with its sign: calls on the
 * phone, the client picked up at the door, the meter running, the fare at the arrival. On strike days the buses stay at the terminal, the player's too.
 */
public final class Autisti implements DialogueOptions.Provider {
	public static final SoundEvent PORTE = TrapaniSounds.register("porte_autobus");
	public static final String DITTA = "Trasporti Drepano";
	/** Blocks from a stop or a door to count as there; how slow is standing; ticks off the wheel before the shift is lost; ticks between two taxi calls. */
	static final double AT_STOP = 7, AT_DOOR = 7, STILL = 0.06;
	static final int AWAY = 2400, NEXT_CALL = 900;

	/** Server -> client: where the shift goes next, a pin on the map; its label is the name of a stop or a key, translated by who reads it; empty when nowhere. */
	public record Meta(int x, int z, String label, int colour) implements CustomPacketPayload {
		public static final Type<Meta> TYPE = new Type<>(TrapaniIds.id("autisti_meta"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Meta> CODEC = StreamCodec.of((buf, m) -> {
			buf.writeVarInt(m.x);
			buf.writeVarInt(m.z);
			buf.writeUtf(m.label);
			buf.writeInt(m.colour);
		}, buf -> new Meta(buf.readVarInt(), buf.readVarInt(), buf.readUtf(), buf.readInt()));

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	/** A shift going on. */
	static final class Servizio {
		final String kind;
		final UUID vehicle;
		TurnoAutista.Corsa corsa;
		int next, points, stops;
		long seen;
		boolean done;
		// the taxi
		int[] pickup, drop;
		String dropStreet = "";
		boolean aboard;
		double metres, lastX, lastZ;
		long callAt;
		long fares;
		int rides;

		Servizio(String kind, UUID vehicle, long now) {
			this.kind = kind;
			this.vehicle = vehicle;
			this.seen = now;
			this.callAt = now + 200;
		}
	}

	private static final Map<UUID, Servizio> SHIFTS = new HashMap<>();
	private static UUID dispatcher;
	private static Object dispatcherOf;

	private Autisti() {
	}

	public static void register() {
		PayloadTypeRegistry.clientboundPlay().register(Meta.TYPE, Meta.CODEC);
		DialogueOptions.register(new Autisti());
		Programme.register(Autisti::duty);
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % 10 == 4) {
				tick(server);
			}
		});
	}

	static synchronized UUID dispatcher() {
		Census census = ResidentsFeature.census();
		if (census == null) {
			return null;
		}
		if (dispatcherOf != census) {
			dispatcherOf = census;
			dispatcher = census.residents().stream().filter(r -> r.alive && r.faction.isEmpty() && r.profession() == Profession.AUTISTA && r.identity().age() >= 35)
					.min(Comparator.comparingLong(r -> CityHash.mix(r.id().getLeastSignificantBits() ^ 0xD15AL))).map(Resident::id).orElse(null);
		}
		return dispatcher;
	}

	/** Whether somebody has a shift at the wheel already. */
	static boolean busy(UUID player) {
		return SHIFTS.containsKey(player);
	}

	private static Programme.Duty duty(Resident r, long day, double hour) {
		return r.id().equals(dispatcher()) && hour >= 6 && hour < 21 ? new Programme.Duty(Activity.WORK, Linee.TERMINAL_X + 6, Linee.TERMINAL_Z - 2) : null;
	}

	private static Spoken say(String key, Object... args) {
		return new Spoken(ModLang.text(ModLang.SICILIAN, key, args), ModLang.text(ModLang.ITALIAN, key, args), ModLang.text(ModLang.ENGLISH, key, args), "comune");
	}

	private static String hhmm(int minutes) {
		return String.format(java.util.Locale.ROOT, "%d:%02d", Math.floorMod(minutes / 60, 24), Math.floorMod(minutes, 60));
	}

	// ------------------------------------------------------------------ the dispatcher

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		if (!r.id().equals(dispatcher()) || r.activity != Activity.WORK) {
			return;
		}
		if (SHIFTS.containsKey(p.getUUID())) {
			out.add(new DialogueOptions.Option("autista_fine", Component.translatable("trapani_mafia.autisti.opzione.fine"), 10));
			return;
		}
		long clock = p.level().getOverworldClockTime(), day = CityCalendar.day(clock);
		int now = (int) (CityCalendar.hour(clock) * 60);
		if (!Linee.sciopero(day)) {
			TurnoAutista.Corsa bus = TurnoAutista.next(Linee.all(), day, now, false);
			if (bus != null) {
				out.add(new DialogueOptions.Option("autista_bus", Component.translatable("trapani_mafia.autisti.opzione.bus", bus.line().label, hhmm(bus.departure())), 10));
			}
			TurnoAutista.Corsa small = TurnoAutista.next(Linee.all(), day, now, true);
			if (small != null) {
				out.add(new DialogueOptions.Option("autista_pollicino", Component.translatable("trapani_mafia.autisti.opzione.pollicino", small.line().label, hhmm(small.departure())), 11));
			}
		}
		out.add(new DialogueOptions.Option("autista_taxi", Component.translatable("trapani_mafia.autisti.opzione.taxi"), 12));
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		if (!id.startsWith("autista_") || !r.id().equals(dispatcher()) || !(p.level() instanceof ServerLevel city)) {
			return null;
		}
		if (id.equals("autista_fine")) {
			end(city, p, SHIFTS.remove(p.getUUID()));
			return DialogueOptions.Reply.of(say("trapani_mafia.autisti.dice.fine"));
		}
		if (!Autoscuola.licensed(p, VehicleType.UTILITARIA)) {
			return DialogueOptions.Reply.of(say("trapani_mafia.autisti.dice.patente"));
		}
		if (it.trapanimafia.core.Lucidita.ferma(p)) {
			return null;
		}
		long clock = city.getOverworldClockTime(), day = CityCalendar.day(clock);
		int now = (int) (CityCalendar.hour(clock) * 60);
		if (id.equals("autista_taxi")) {
			VehicleEntity taxi = spawn(city, VehicleType.UTILITARIA, 1215.5, 446.5, 90f, p);
			if (taxi == null) {
				return null;
			}
			taxi.setColor(1);
			SHIFTS.put(p.getUUID(), new Servizio("taxi", taxi.getUUID(), city.getGameTime()));
			return DialogueOptions.Reply.of(say("trapani_mafia.autisti.dice.taxi"));
		}
		boolean small = id.equals("autista_pollicino");
		TurnoAutista.Corsa corsa = Linee.sciopero(day) ? null : TurnoAutista.next(Linee.all(), day, now, small);
		if (corsa == null) {
			return DialogueOptions.Reply.of(say("trapani_mafia.autisti.dice.niente"));
		}
		double[] bay = Linee.BAYS[small ? 0 : Linee.BAYS.length - 1];
		VehicleEntity bus = spawn(city, small ? VehicleType.MINIBUS : VehicleType.AUTOBUS, bay[0], bay[1], 180f, p);
		if (bus == null) {
			return null;
		}
		bus.setSign(corsa.line().label + " " + corsa.line().to);
		Servizio s = new Servizio(small ? "pollicino" : "bus", bus.getUUID(), city.getGameTime());
		s.corsa = corsa;
		// the first stops are those of the terminal itself: the run counts from the first one out of it
		while (s.next < corsa.line().stops.size() && corsa.line().stops.get(s.next).way() < 30) {
			s.next++;
		}
		s.stops = corsa.line().stops.size() - s.next;
		SHIFTS.put(p.getUUID(), s);
		meta(p, s);
		return DialogueOptions.Reply.of(say("trapani_mafia.autisti.dice.corsa", corsa.line().label, hhmm(corsa.departure()), corsa.line().to));
	}

	private static VehicleEntity spawn(ServerLevel city, VehicleType kind, double x, double z, float yaw, ServerPlayer p) {
		VehicleEntity v = VehiclesFeature.type(kind).create(city, EntitySpawnReason.EVENT);
		if (v == null) {
			return null;
		}
		v.snapTo(x, CityTerrain.surfaceY(city, x, z), z, yaw, 0f);
		v.setYBodyRot(yaw);
		v.setYHeadRot(yaw);
		VehiclesFeature.affida(v, p.getUUID());
		v.setDuty(true);
		return city.addFreshEntity(v) ? v : null;
	}

	private static void meta(ServerPlayer p, Servizio s) {
		Meta m = new Meta(0, 0, "", 0);
		if (s != null && s.corsa != null && s.next < s.corsa.line().stops.size()) {
			Linee.Fermata f = s.corsa.line().stops.get(s.next);
			m = new Meta(f.x(), f.z(), f.name(), 0xFF1E88E5);
		} else if (s != null && s.pickup != null) {
			int[] at = s.aboard ? s.drop : s.pickup;
			m = new Meta(at[0], at[1], s.aboard ? "trapani_mafia.autisti.meta.arrivo" : "trapani_mafia.autisti.meta.cliente", 0xFFF6C21C);
		}
		if (ServerPlayNetworking.canSend(p, Meta.TYPE)) {
			ServerPlayNetworking.send(p, m);
		}
	}

	// ------------------------------------------------------------------ the shifts

	private static void tick(MinecraftServer server) {
		ServerLevel city = TrapaniWorld.level(server);
		if (city == null) {
			return;
		}
		long clock = city.getOverworldClockTime(), day = CityCalendar.day(clock), now = city.getGameTime();
		double hour = CityCalendar.hour(clock);
		for (var it = SHIFTS.entrySet().iterator(); it.hasNext(); ) {
			var e = it.next();
			ServerPlayer p = server.getPlayerList().getPlayer(e.getKey());
			Servizio s = e.getValue();
			Entity found = city.getEntity(s.vehicle);
			if (p == null || !(found instanceof VehicleEntity v) || v.isRemoved()) {
				end(city, p, s);
				it.remove();
				continue;
			}
			if (p.getVehicle() == v) {
				s.seen = now;
			} else if (now - s.seen > AWAY || s.done) {
				end(city, p, s);
				it.remove();
				continue;
			}
			boolean still = v.passo() < STILL;
			if (s.corsa != null) {
				run(city, p, v, s, still, (int) (hour * 60));
			} else {
				taxi(city, p, v, s, still, now, day, hour);
			}
		}
	}

	private static void run(ServerLevel city, ServerPlayer p, VehicleEntity v, Servizio s, boolean still, int minute) {
		if (s.done || s.next >= s.corsa.line().stops.size() || !still || p.getVehicle() != v) {
			return;
		}
		Linee.Fermata f = s.corsa.line().stops.get(s.next);
		if (Math.hypot(v.getX() - f.x(), v.getZ() - f.z()) > AT_STOP) {
			return;
		}
		city.playSound(null, v.getX(), v.getY() + 1, v.getZ(), PORTE, SoundSource.NEUTRAL, 1f, 1f);
		int late = minute - TurnoAutista.due(s.corsa, f);
		int points = TurnoAutista.points(late);
		s.points += points;
		long seed = CityHash.mix(s.corsa.departure() * 131L + s.next);
		int on = (int) Math.floorMod(seed, 6L), off = (int) Math.floorMod(seed >> 8, 5L);
		String how = late < -1 ? "anticipo" : points == 3 ? "orario" : points >= 1 ? "ritardo_poco" : "ritardo";
		p.sendSystemMessage(Component.translatable("trapani_mafia.autisti.fermata", f.name(), on, off).withStyle(ChatFormatting.GRAY));
		p.sendOverlayMessage(Component.translatable("trapani_mafia.autisti.puntualita." + how, Math.abs(late)));
		s.next++;
		if (s.next >= s.corsa.line().stops.size()) {
			boolean small = s.kind.equals("pollicino");
			long pay = TurnoAutista.pay(small, s.points, s.stops);
			EconomyService.earn(p, pay, true, "trapani_mafia.ledger.corsa_autobus", DITTA);
			PhoneService.notify(p, Component.literal(DITTA), "comune", Component.translatable("trapani_mafia.autisti.corsa_finita", s.corsa.line().label, s.points, 3 * s.stops, Money.format(pay)));
			s.done = true;
		}
		meta(p, s);
	}

	private static void taxi(ServerLevel city, ServerPlayer p, VehicleEntity v, Servizio s, boolean still, long now, long day, double hour) {
		if (p.getVehicle() != v) {
			return;
		}
		if (s.pickup == null) {
			if (now < s.callAt) {
				return;
			}
			Census census = ResidentsFeature.census();
			if (census == null || census.residents().isEmpty()) {
				return;
			}
			// a call: a door of the town not too far, and where the client goes
			List<Resident> all = census.residents();
			long seed = CityHash.mix(now ^ p.getUUID().getLeastSignificantBits());
			Resident from = null, to = null;
			for (int k = 0; k < 60 && (from == null || to == null); k++) {
				Resident r = all.get((int) Math.floorMod(CityHash.mix(seed + k), (long) all.size()));
				double d = Math.hypot(r.home().doorX() - v.getX(), r.home().doorZ() - v.getZ());
				if (from == null && d >= 150 && d <= 700) {
					from = r;
				} else if (from != null && to == null) {
					double far = Math.hypot(r.home().doorX() - from.home().doorX(), r.home().doorZ() - from.home().doorZ());
					if (far >= 400 && far <= 1800) {
						to = r;
					}
				}
			}
			if (from == null || to == null) {
				s.callAt = now + 200;
				return;
			}
			s.pickup = new int[] {from.home().doorX(), from.home().doorZ()};
			s.drop = new int[] {to.home().doorX(), to.home().doorZ()};
			s.dropStreet = to.home().street() + " " + to.home().number();
			s.aboard = false;
			PhoneService.notify(p, Component.translatable("trapani_mafia.autisti.taxi"), "comune",
					Component.translatable("trapani_mafia.autisti.chiamata", from.home().street(), from.home().number(), to.home().street()));
			meta(p, s);
			return;
		}
		if (!s.aboard) {
			if (still && Math.hypot(v.getX() - s.pickup[0], v.getZ() - s.pickup[1]) <= AT_DOOR) {
				s.aboard = true;
				s.metres = 0;
				s.lastX = v.getX();
				s.lastZ = v.getZ();
				city.playSound(null, v.getX(), v.getY() + 1, v.getZ(), SoundEvents.IRON_DOOR_CLOSE, SoundSource.NEUTRAL, 0.6f, 1.4f);
				p.sendSystemMessage(Component.translatable("trapani_mafia.autisti.sale", s.dropStreet).withStyle(ChatFormatting.YELLOW));
				meta(p, s);
			}
			return;
		}
		s.metres += Math.hypot(v.getX() - s.lastX, v.getZ() - s.lastZ);
		s.lastX = v.getX();
		s.lastZ = v.getZ();
		if (still && Math.hypot(v.getX() - s.drop[0], v.getZ() - s.drop[1]) <= AT_DOOR + 1) {
			long fare = TurnoAutista.tassametro(s.metres, 0, TurnoAutista.night(hour) || CityCalendar.holiday(day));
			EconomyService.earn(p, fare, false, "trapani_mafia.ledger.corsa_taxi", "trapani_mafia.autisti.cliente");
			s.fares += fare;
			s.rides++;
			city.playSound(null, v.getX(), v.getY() + 1, v.getZ(), SoundEvents.IRON_DOOR_OPEN, SoundSource.NEUTRAL, 0.6f, 1.4f);
			p.sendSystemMessage(Component.translatable("trapani_mafia.autisti.paga", Money.format(fare), String.format(java.util.Locale.ROOT, "%.1f", s.metres / 1000)).withStyle(ChatFormatting.GREEN));
			s.pickup = null;
			s.drop = null;
			s.aboard = false;
			s.callAt = now + NEXT_CALL;
			meta(p, s);
		}
	}

	/** The end of a shift: the vehicle back to the company, the pin off the map, the count of a taxi shift. */
	private static void end(ServerLevel city, ServerPlayer p, Servizio s) {
		if (s == null) {
			return;
		}
		VehiclesFeature.ritira(s.vehicle); // also when it was left where nothing is loaded now
		if (p != null) {
			meta(p, null);
			if (s.corsa == null && s.rides > 0) {
				PhoneService.notify(p, Component.translatable("trapani_mafia.autisti.taxi"), "comune", Component.translatable("trapani_mafia.autisti.taxi_fine", s.rides, Money.format(s.fares)));
			}
		}
	}
}
