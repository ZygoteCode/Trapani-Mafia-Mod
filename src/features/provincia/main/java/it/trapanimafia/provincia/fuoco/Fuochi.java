package it.trapanimafia.provincia.fuoco;

import com.mojang.serialization.Codec;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.Numeri;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.core.provincia.Allerte;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.core.provincia.Comuni.Problema;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.provincia.ProvinciaServer;
import it.trapanimafia.provincia.StatoProvincia;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.TrapaniWorld;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Util;

import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.SplittableRandom;
import java.util.UUID;
import java.util.function.Function;

/**
 * The fires of the summer in the world (phase 20 [PV-15]): on the dangerous days one begins somewhere in the open country, away from the houses; somebody sees the smoke and
 * calls, the volunteers and the foresters come with their pick-ups, over the largest the helicopter and the plane; it always ends, and the ground stays black for two weeks and then
 * grows again. They are events of the world: no player can light one, and nobody is told how it was done. No block is changed: the fire is laid over the country, and what is burnt is
 * drawn burnt.
 */
public final class Fuochi {
	private static final String KEY = "trapani_mafia.fuoco.";
	static final AttachmentType<String> CICATRICI = AttachmentRegistry.create(TrapaniIds.id("terre_bruciate"), b -> b.persistent(Codec.STRING));

	/** For how many days the black is seen; how many fires at once; how far one is told of its cells, and that there is one. */
	public static final int GIORNI = 14;
	private static final int INSIEME = 2;
	private static final double CELLE = 900, NEAR = 6_000;

	/** Server -> client: a fire, or the ground it has left. Without cells for who is far: only the smoke. {@code day} -1: gone. */
	public record Vista(int id, int x0, int z0, long day, boolean arde, int accese, float hx, float hz, float wx, float wz, byte[] celle) implements CustomPacketPayload {
		public static final Type<Vista> TYPE = new Type<>(TrapaniIds.id("fuoco_vista"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Vista> CODEC = StreamCodec.of((buf, v) -> {
			buf.writeVarInt(v.id);
			buf.writeInt(v.x0);
			buf.writeInt(v.z0);
			buf.writeVarLong(v.day + 1);
			buf.writeBoolean(v.arde);
			buf.writeVarInt(v.accese);
			buf.writeFloat(v.hx);
			buf.writeFloat(v.hz);
			buf.writeFloat(v.wx);
			buf.writeFloat(v.wz);
			buf.writeByteArray(v.celle);
		}, buf -> new Vista(buf.readVarInt(), buf.readInt(), buf.readInt(), buf.readVarLong() - 1, buf.readBoolean(), buf.readVarInt(), buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readByteArray(8_192)));

		@Override
		public Type<Vista> type() {
			return TYPE;
		}
	}

	/** Server -> client: an aircraft begins its run. */
	public record InVolo(Volo volo) implements CustomPacketPayload {
		public static final Type<InVolo> TYPE = new Type<>(TrapaniIds.id("fuoco_volo"));
		public static final StreamCodec<RegistryFriendlyByteBuf, InVolo> CODEC = StreamCodec.of((buf, p) -> {
			Volo v = p.volo;
			buf.writeVarInt(v.incendio());
			buf.writeBoolean(v.plane());
			buf.writeBoolean(v.militare());
			buf.writeLong(v.start());
			for (double d : new double[] {v.x(), v.y(), v.z(), v.fromX(), v.fromZ(), v.toX(), v.toZ()}) {
				buf.writeDouble(d);
			}
		}, buf -> new InVolo(new Volo(buf.readVarInt(), buf.readBoolean(), buf.readBoolean(), buf.readLong(), buf.readDouble(), buf.readDouble(), buf.readDouble(), buf.readDouble(), buf.readDouble(), buf.readDouble(), buf.readDouble())));

		@Override
		public Type<InVolo> type() {
			return TYPE;
		}
	}

	/** A fire that burns, with all that goes with it. */
	static final class Rogo {
		final Incendio fuoco;
		final long day;
		/** The step somebody called at, or -1; who has already been told; what each player has put out. */
		int allarme = -1;
		final Set<UUID> detto = new HashSet<>();
		final Map<UUID, Integer> spente = new HashMap<>();
		Volo elicottero, aereo, militare;
		boolean cadutaE, cadutaA, cadutaM;
		/** The great fire it is a front of, or null. */
		GrandeEvento.Evento evento;
		final long seed;

		Rogo(Incendio fuoco, long day, long seed) {
			this.fuoco = fuoco;
			this.day = day;
			this.seed = seed;
		}
	}

	/** The ground a fire has left. */
	record Cicatrice(int id, String comune, int x0, int z0, long day, byte[] celle, double ettari) {
	}

	static final List<Rogo> ATTIVI = new ArrayList<>();
	private static final List<Cicatrice> TERRE = new ArrayList<>();
	private static boolean letto;
	private static long deciso = Long.MIN_VALUE;
	/** Those that will begin today: the comune and the hour. */
	private static final List<Map.Entry<String, Double>> OGGI = new ArrayList<>();
	private static int preparing, next = 1;

	private Fuochi() {
	}

	public static void register() {
		PayloadTypeRegistry.clientboundPlay().register(Vista.TYPE, Vista.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(InVolo.TYPE, InVolo.CODEC);
		ServerTickEvents.END_LEVEL_TICK.register(level -> {
			if (level.dimension() == TrapaniWorld.LEVEL) {
				tick(level);
			}
		});
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> server.execute(() -> tutto(server, handler.player)));
		ServerLifecycleEvents.SERVER_STOPPING.register(Fuochi::spegni);
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			ATTIVI.clear();
			TERRE.clear();
			OGGI.clear();
			letto = false;
			deciso = Long.MIN_VALUE;
		});
		// who sees the smoke calls the 112: they answer about the fire, else about whatever it was
		Function<ServerPlayer, String> before = Numeri.CALLS.get(Numeri.EMERGENZA);
		Numeri.CALLS.put(Numeri.EMERGENZA, p -> {
			String fire = chiamata(p);
			return fire != null ? fire : before == null ? "trapani_mafia.numeri.112.risposta" : before.apply(p);
		});
		Squadre.register();
		Margini.register();
		GrandeEvento.register();
		DopoIncendio.register();
		it.trapanimafia.core.TrapaniCommands.contribute((root, context) -> root.then(net.minecraft.commands.Commands.literal("incendio").requires(it.trapanimafia.core.TrapaniCommands.ADMIN).executes(c -> {
			ServerPlayer p = c.getSource().getPlayerOrException();
			boolean begun = p.level() instanceof ServerLevel city && city.dimension() == TrapaniWorld.LEVEL && prova(city, p.getX(), p.getZ());
			c.getSource().sendSuccess(() -> Component.translatable(KEY + (begun ? "prova" : "prova_no")), false);
			return begun ? 1 : 0;
		}).then(net.minecraft.commands.Commands.literal("spegni").executes(c -> {
			ATTIVI.forEach(r -> r.fuoco.bagna(r.fuoco.x0 + Incendio.EXTENT / 2.0, r.fuoco.z0 + Incendio.EXTENT / 2.0, Incendio.EXTENT, 60));
			return 1;
		}))));
	}

	// ------------------------------------------------------------------ what is kept

	private static void leggi(MinecraftServer server) {
		if (letto) {
			return;
		}
		letto = true;
		String text = server.overworld().getAttached(CICATRICI);
		for (String line : text == null || text.isEmpty() ? new String[0] : text.split("\n")) {
			String[] v = line.split(";");
			try {
				TERRE.add(new Cicatrice(next++, v[0], Integer.parseInt(v[1]), Integer.parseInt(v[2]), Long.parseLong(v[3]), Base64.getDecoder().decode(v[5]), Double.parseDouble(v[4])));
			} catch (RuntimeException e) {
				it.trapanimafia.TrapaniMafiaMod.LOGGER.warn("Terra bruciata illeggibile: {}", line.length());
			}
		}
	}

	private static void scrivi(MinecraftServer server) {
		StringBuilder out = new StringBuilder();
		for (Cicatrice c : TERRE) {
			out.append(out.isEmpty() ? "" : "\n").append(c.comune()).append(';').append(c.x0()).append(';').append(c.z0()).append(';').append(c.day()).append(';').append(c.ettari()).append(';').append(Base64.getEncoder().encodeToString(c.celle()));
		}
		server.overworld().setAttached(CICATRICI, out.toString());
	}

	/** The server stops: what burns is taken as put out, its ground is kept. */
	private static void spegni(MinecraftServer server) {
		for (Rogo r : ATTIVI) {
			TERRE.add(terra(r));
		}
		ATTIVI.clear();
		if (letto) {
			scrivi(server);
		}
	}

	private static Cicatrice terra(Rogo r) {
		Incendio f = r.fuoco;
		for (int i = 0; i < f.state.length; i++) {
			f.state[i] = f.state[i] == Incendio.ACCESA ? Incendio.BRUCIATA : f.state[i] == Incendio.BAGNATA ? Incendio.SANA : f.state[i];
		}
		return new Cicatrice(f.id, f.comune, f.x0, f.z0, r.day, f.scrivi(), f.ettari());
	}

	// ------------------------------------------------------------------ day by day

	private static void tick(ServerLevel city) {
		MinecraftServer server = city.getServer();
		leggi(server);
		long clock = city.getOverworldClockTime(), day = CityCalendar.day(clock);
		double hour = CityCalendar.hour(clock);
		if (deciso != day) {
			decide(server, day);
		}
		if (city.getGameTime() % 40 == 17) {
			for (var i = OGGI.iterator(); i.hasNext(); ) {
				var e = i.next();
				if (hour >= e.getValue()) {
					i.remove();
					if (hour < e.getValue() + 2 && ATTIVI.size() + preparing < INSIEME && GrandeEvento.ora == null) {
						comincia(city, Comuni.of(e.getKey()), day, 0, 0, false);
					}
				}
			}
		}
		if (city.getGameTime() % 20 == 3) {
			GrandeEvento.tick(city, day, hour);
		}
		for (Rogo r : List.copyOf(ATTIVI)) {
			voli(city, r, clock, hour);
			if (city.getGameTime() % Incendio.PASSO == Math.floorMod(r.fuoco.id * 23, Incendio.PASSO)) {
				passo(city, r, day, hour);
			}
		}
	}

	/** What the day has in store: the danger of each comune, its chance, the hour; and the black that has grown green again. */
	private static void decide(MinecraftServer server, long day) {
		deciso = day;
		OGGI.clear();
		if (TERRE.removeIf(c -> day - c.day() >= GIORNI || c.day() > day)) {
			scrivi(server);
		}
		for (ServerPlayer p : server.getPlayerList().getPlayers()) {
			tutto(server, p);
		}
		StatoProvincia s = ProvinciaServer.today(server);
		SplittableRandom rng = new SplittableRandom(day * 0x9E3779B97F4A7C15L ^ server.overworld().getSeed() ^ 0xF0C0L);
		for (Comuni.Profilo c : Comuni.all()) {
			double danger = Rischio.di(day, c, s.paesi.get(c.id()).indice(Problema.INCENDI)) / 100.0;
			if (Allerte.piove(day, 14) == 0 && rng.nextDouble() < Math.pow(Math.max(0, danger - 0.3), 1.6) * 0.13) {
				OGGI.add(Map.entry(c.id(), 10.5 + rng.nextDouble() * 7.5));
			}
		}
	}

	/** Looks for the place aside, and lights it: near a player if one is about, so that the smoke is seen. */
	static void comincia(ServerLevel city, Comuni.Profilo c, long day, double x, double z, boolean here) {
		preparing++;
		int id = next++;
		long seed = city.getRandom().nextLong();
		double px = x, pz = z, within = here ? 500 : 0;
		if (!here && city.getRandom().nextInt(100) < 60) {
			for (ServerPlayer p : city.players()) {
				Comuni.Profilo there = Comuni.at(p.getX(), p.getZ());
				if (there == c) {
					px = p.getX();
					pz = p.getZ();
					within = 2_400;
				}
			}
		}
		double fx = px, fz = pz, fw = within;
		Util.backgroundExecutor().execute(() -> {
			Incendio made = null;
			try {
				SplittableRandom rng = new SplittableRandom(seed);
				int[] at = Terreno.luogo(c, rng, fx, fz, fw);
				at = at == null && fw > 0 && !here ? Terreno.luogo(c, rng, 0, 0, 0) : at;
				made = at == null ? null : Terreno.prepara(id, c.id(), at[0], at[1], day, seed);
				if (made != null) {
					made.accendi(made.cell(at[0], at[1]));
				}
			} catch (RuntimeException e) {
				it.trapanimafia.TrapaniMafiaMod.LOGGER.warn("Incendio a {}", c.nome(), e);
			}
			Incendio f = made;
			city.getServer().execute(() -> {
				preparing--;
				if (f != null && !f.finito()) {
					ATTIVI.add(new Rogo(f, day, seed));
				}
			});
		});
	}

	// ------------------------------------------------------------------ step by step

	private static void passo(ServerLevel city, Rogo r, long day, double hour) {
		Incendio f = r.fuoco;
		f.passo(hour >= 20.5 || hour < 6);
		double[] head = f.cuore();
		if (r.allarme < 0 && f.passi >= (r.evento != null ? 3 : 9 + Math.floorMod(r.seed, 9L))) {
			allarme(city, r, null, day);
		}
		if (r.allarme >= 0) {
			Squadre.lavorano(city, r);
		}
		if (f.finito()) {
			fine(city, r, day, hour);
			return;
		}
		avvisa(city, r, head);
		Vista whole = vista(r, true), smoke = vista(r, false);
		for (ServerPlayer p : city.players()) {
			double far = Math.hypot(p.getX() - head[0], p.getZ() - head[1]);
			if (far < CELLE || dalDrone(p, r)) {
				ServerPlayNetworking.send(p, whole);
			} else if (f.passi % 3 == 0) {
				ServerPlayNetworking.send(p, smoke);
			}
		}
	}

	/** Tells at once who is near: a patch has just been put out. */
	static void subito(ServerLevel city, Rogo r) {
		Vista whole = vista(r, true);
		for (ServerPlayer p : city.players()) {
			if (Math.hypot(p.getX() - whole.hx(), p.getZ() - whole.hz()) < CELLE || dalDrone(p, r)) {
				ServerPlayNetworking.send(p, whole);
			}
		}
	}

	/** Whether somebody looks at a fire through the camera of the drone. */
	private static boolean dalDrone(ServerPlayer p, Rogo r) {
		return r.evento != null && PilotaDrone.guarda(p.getUUID(), r.evento);
	}

	static void mostra(ServerPlayer p, Rogo r) {
		if (ServerPlayNetworking.canSend(p, Vista.TYPE)) {
			ServerPlayNetworking.send(p, vista(r, true));
		}
	}

	private static Vista vista(Rogo r, boolean cells) {
		Incendio f = r.fuoco;
		double[] h = f.cuore();
		return new Vista(f.id, f.x0, f.z0, r.day, true, f.accese(), (float) h[0], (float) h[1], (float) f.wx(), (float) f.wz(), cells ? f.scrivi() : new byte[0]);
	}

	private static Vista vista(Cicatrice c) {
		return new Vista(c.id(), c.x0(), c.z0(), c.day(), false, 0, c.x0() + Incendio.EXTENT / 2f, c.z0() + Incendio.EXTENT / 2f, 0, 0, c.celle());
	}

	private static void tutto(MinecraftServer server, ServerPlayer p) {
		if (!ServerPlayNetworking.canSend(p, Vista.TYPE)) {
			return;
		}
		ServerPlayNetworking.send(p, new Vista(0, 0, 0, -1, false, 0, 0, 0, 0, 0, new byte[0])); // everything anew
		TERRE.forEach(c -> ServerPlayNetworking.send(p, vista(c)));
		ATTIVI.forEach(r -> ServerPlayNetworking.send(p, vista(r, true)));
	}

	/** The smoke is seen: who is within a few kilometres reads it on the phone, once. */
	private static void avvisa(ServerLevel city, Rogo r, double[] at) {
		if (r.allarme < 0 || r.fuoco.passi < r.allarme + 2 || r.evento != null) { // of a great fire everybody has been told
			return;
		}
		for (ServerPlayer p : city.players()) {
			if (Math.hypot(p.getX() - at[0], p.getZ() - at[1]) < NEAR && r.detto.add(p.getUUID())) {
				PhoneService.notify(p, Component.translatable("trapani_mafia.allerta.mittente"), "comune", Component.translatable(KEY + "avviso", Comuni.of(r.fuoco.comune).nome(), contrada(at)));
			}
		}
	}

	/** The name of the country round a point, or of the comune. */
	static String contrada(double[] at) {
		var near = it.trapanimafia.core.provincia.Mappa.get().localita.stream().min(java.util.Comparator.comparingDouble(l -> Math.hypot(l.x() - at[0], l.z() - at[1]))).orElse(null);
		return near != null && Math.hypot(near.x() - at[0], near.z() - at[1]) < 5_000 ? near.nome() : Comuni.at(at[0], at[1]) == null ? "" : Comuni.at(at[0], at[1]).nome();
	}

	/** Somebody has called: a passer-by, or a player. */
	private static void allarme(ServerLevel city, Rogo r, ServerPlayer who, long day) {
		r.allarme = r.fuoco.passi;
		StatoProvincia s = ProvinciaServer.today(city.getServer());
		s.nota(day, r.fuoco.comune, "incendio", contrada(r.fuoco.cuore()));
		ProvinciaServer.save(city.getServer());
		if (who != null) {
			var profile = it.trapanimafia.factions.FactionsFeature.profile(who);
			it.trapanimafia.factions.FactionsFeature.setProfile(who, profile.withReputation(it.trapanimafia.factions.Profile.CITY, 2));
		}
	}

	/** A call to the 112 from near a fire. @return what the operator says, or null when there is none about */
	private static String chiamata(ServerPlayer p) {
		if (!(p.level() instanceof ServerLevel city) || city.dimension() != TrapaniWorld.LEVEL) {
			return null;
		}
		for (Rogo r : ATTIVI) {
			double[] at = r.fuoco.cuore();
			if (Math.hypot(at[0] - p.getX(), at[1] - p.getZ()) < 2_500) {
				if (r.allarme >= 0) {
					return KEY + "112.gia";
				}
				allarme(city, r, p, CityCalendar.day(city.getOverworldClockTime()));
				return KEY + "112";
			}
		}
		return null;
	}

	/** It is out: the ground stays, the comune counts, who helped is thanked. */
	private static void fine(ServerLevel city, Rogo r, long day, double hour) {
		ATTIVI.remove(r);
		Squadre.via(r);
		Cicatrice c = terra(r);
		DopoIncendio.spento(city, r.fuoco, r.seed, r.evento != null, day, hour);
		MinecraftServer server = city.getServer();
		if (r.fuoco.bruciate() > 3) {
			TERRE.add(c);
			scrivi(server);
			StatoProvincia s = ProvinciaServer.today(server);
			s.nota(day, c.comune(), "incendio_spento", String.format(java.util.Locale.ROOT, "%.1f", c.ettari()));
			if (Math.floorMod(r.seed >> 9, 100L) < 40) { // the foresters have found where it began: a matter for who inquires, no more is said
				s.nota(day, c.comune(), "incendio_indagine");
			}
			s.muovi(c.comune(), Problema.INCENDI, -Math.min(9, 1.5 + c.ettari() * 0.7));
			s.muovi(c.comune(), Problema.TURISMO, -Math.min(5, c.ettari() * 0.4));
			ProvinciaServer.save(server);
		}
		for (ServerPlayer p : city.players()) {
			ServerPlayNetworking.send(p, r.fuoco.bruciate() > 3 ? vista(c) : new Vista(c.id(), 0, 0, -1, false, 0, 0, 0, 0, 0, new byte[0]));
		}
		r.spente.forEach((id, n) -> {
			ServerPlayer p = server.getPlayerList().getPlayer(id);
			if (p != null && n >= 6) {
				var profile = it.trapanimafia.factions.FactionsFeature.profile(p);
				it.trapanimafia.factions.FactionsFeature.setProfile(p, profile.withReputation(it.trapanimafia.factions.Profile.CITY, Math.min(6, 1 + n / 14)));
				PhoneService.notify(p, Component.translatable("trapani_mafia.allerta.mittente"), "comune", Component.translatable(KEY + "grazie", Comuni.of(c.comune()).nome(), String.format(java.util.Locale.ITALY, "%.1f", c.ettari()), n * Incendio.CELL * Incendio.CELL));
			}
		});
	}

	// ------------------------------------------------------------------ from the air

	/** The helicopter from some steps after the call, the plane when the fire is a large one; by daylight only. */
	private static void voli(ServerLevel city, Rogo r, long clock, double hour) {
		Incendio f = r.fuoco;
		boolean light = hour >= 6.5 && hour < 19.6 && (r.evento == null || r.evento.aria == r); // at a great fire they go where they are sent
		int since = r.allarme < 0 ? -1 : f.passi - r.allarme, size = f.accese() + f.bruciate();
		if (r.elicottero != null && !r.cadutaE && clock >= r.elicottero.start() + r.elicottero.alLancio()) {
			r.cadutaE = true;
			f.bagna(r.elicottero.x(), r.elicottero.z(), 11, 34);
		}
		if (r.aereo != null && !r.cadutaA && clock >= r.aereo.start() + r.aereo.alLancio()) {
			r.cadutaA = true;
			// a long strip along the way it flies
			for (int k = -7; k <= 7; k++) {
				f.bagna(r.aereo.x() + r.aereo.toX() * k * 5, r.aereo.z() + r.aereo.toZ() * k * 5, 8, 46);
			}
		}
		boolean free = r.elicottero == null || clock > r.elicottero.start() + r.elicottero.lungo() || clock < r.elicottero.start();
		if (light && since >= 12 && size >= 40 && free && f.accese() > 6) {
			r.elicottero = parte(city, r, clock, false);
			r.cadutaE = false;
		}
		free = r.aereo == null || clock > r.aereo.start() + r.aereo.lungo() + 200 || clock < r.aereo.start();
		if (light && since >= 22 && size >= 260 && free && f.accese() > 30) {
			r.aereo = parte(city, r, clock, true);
			r.cadutaA = false;
		}
		// for the worst of them, the helicopter of the base of Birgi: it did so in the summer of 2017 (phase 28 [FA-34])
		if (r.militare != null && !r.cadutaM && clock >= r.militare.start() + r.militare.alLancio()) {
			r.cadutaM = true;
			f.bagna(r.militare.x(), r.militare.z(), 13, 40);
		}
		free = r.militare == null || clock > r.militare.start() + r.militare.lungo() + 300 || clock < r.militare.start();
		if (light && militare.getAsBoolean() && since >= 18 && grave(r) && free && f.accese() > 20) {
			boolean first = r.militare == null;
			r.militare = parte(city, r, clock, false, true);
			r.cadutaM = false;
			for (ServerPlayer p : first ? city.players() : List.<ServerPlayer>of()) {
				if (Math.hypot(p.getX() - r.militare.x(), p.getZ() - r.militare.z()) < 900) {
					p.sendSystemMessage(net.minecraft.network.chat.Component.translatable("trapani_mafia.incendio.birgi").withStyle(net.minecraft.ChatFormatting.AQUA));
				}
			}
		}
	}

	/** Whether the helicopter of the base may come: the last feature says so. */
	public static volatile java.util.function.BooleanSupplier militare = () -> false;

	/** Where the base is, that it comes from and goes back to: its gate on the map. */
	static int[] birgi() {
		return it.trapanimafia.world.city.ZoneMilitari.di("birgi").varco();
	}

	/** A fire that is too much for whoever is there: a front of the great one, or a very large one. Pure. */
	static boolean grave(Rogo r) {
		return r.evento != null || r.fuoco.accese() + r.fuoco.bruciate() >= 420;
	}

	private static Volo parte(ServerLevel city, Rogo r, long clock, boolean plane) {
		return parte(city, r, clock, plane, false);
	}

	/** An aircraft sets out: from the side of the sea, or of the nearest water, onto the head of the fire. */
	private static Volo parte(ServerLevel city, Rogo r, long clock, boolean plane, boolean base) {
		double[] at = r.fuoco.testa();
		int ticks = new Volo(0, plane, base, 0, 0, 0, 0, 1, 0, 0, 1).alLancio();
		// the head will have gone on a little by then
		double x = at[0] + r.fuoco.wx() * ticks * 0.004 * Incendio.CELL, z = at[1] + r.fuoco.wz() * ticks * 0.004 * Incendio.CELL;
		double far = Math.max(1, Math.hypot(birgi()[0] - x, birgi()[1] - z));
		double[] sea = base ? new double[] {(birgi()[0] - x) / far, (birgi()[1] - z) / far} : mare(x, z);
		double turn = plane ? 0.7 : 1.9, side = r.fuoco.passi % 2 == 0 ? 1 : -1, a = Math.atan2(sea[1], sea[0]) + Math.PI + turn * side;
		Volo v = new Volo(r.fuoco.id, plane, base, clock, x, CityTerrain.terrainY((int) x, (int) z), z, sea[0], sea[1], Math.cos(a), Math.sin(a));
		for (ServerPlayer p : city.players()) {
			if (Math.hypot(p.getX() - x, p.getZ() - z) < 2_600 && ServerPlayNetworking.canSend(p, InVolo.TYPE)) {
				ServerPlayNetworking.send(p, new InVolo(v));
			}
		}
		return v;
	}

	/** Which way the sea is from a point, as long as one block: towards the nearest of the shores round it. */
	static double[] mare(double x, double z) {
		for (int far = 1_000; far <= 24_000; far += 1_000) {
			for (int k = 0; k < 16; k++) {
				double a = k * Math.PI / 8;
				int px = (int) (x + Math.cos(a) * far), pz = (int) (z + Math.sin(a) * far);
				CityRepository.Loaded data = CityRepository.ready(px, pz);
				if (data != null && data.data().inRegion(px, pz) && !data.data().landMask().isLand(px, pz)) {
					return new double[] {Math.cos(a), Math.sin(a)};
				}
			}
		}
		return new double[] {0, -1};
	}

	/** So many new numbers for fires: the first of them. */
	static int numeri(int many) {
		int first = next;
		next += many;
		return first;
	}

	/** Whether a fire burns within so many blocks of a point. */
	public static boolean vicino(double x, double z, double within) {
		return ATTIVI.stream().anyMatch(r -> {
			double[] at = r.fuoco.cuore();
			return Math.hypot(at[0] - x, at[1] - z) < within;
		});
	}

	/** For who tries it out: a fire in the open country near a point. */
	public static boolean prova(ServerLevel city, double x, double z) {
		Comuni.Profilo c = Comuni.at(x, z);
		if (c == null || ATTIVI.size() + preparing >= INSIEME) {
			return false;
		}
		comincia(city, c, CityCalendar.day(city.getOverworldClockTime()), x, z, true);
		return true;
	}
}
