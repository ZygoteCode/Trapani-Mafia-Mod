package it.trapanimafia.civic;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.trapanimafia.arredi.Tocco;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.DelMondo;
import it.trapanimafia.core.Scelte;
import it.trapanimafia.economy.Money;
import it.trapanimafia.phone.NewsDesk;
import it.trapanimafia.vehicles.Patente;
import it.trapanimafia.vehicles.TrafficDirector;
import it.trapanimafia.vehicles.VehicleEntity;
import it.trapanimafia.world.CityIndex;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.RoadWalk;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityFeatures.Road;
import it.trapanimafia.world.live.OpenGround;
import it.trapanimafia.world.live.Pieces;
import it.trapanimafia.world.live.SetUps;
import it.trapanimafia.world.signals.Sensi;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * First the panel, then the speed camera (phase 19 [NC3-125]). In four stretches near the schools the limit is thirty: seventy-five metres before the camera, on each side, there are the sign that says so and the limit, then the panel
 * with one's own speed; the panel never fines. The camera does, from the second cycle on or when the council wants it (PianoTraffico): five kilometres an hour are forgiven, one ticket every twenty seconds at most,
 * and a truck of the fire brigade with its siren on is not photographed. If the council does without it, the camera gets a bag over its head. What it takes is in the budget with what it is spent on; who touches
 * it can sign for it or against it, and the council reads the signatures. The places are made up, and say so.
 */
final class Velocita {
	/** A stretch with its camera: where it is along the street and which way that goes. */
	record Postazione(String id, String via, int limite, Road road, double x, double z, double hx, double hz) {
	}

	record Multa(double oltre, long cent) {
	}

	record Tratto(String id, long osm, double a, int limite) {
	}

	record Dati(int tolleranza, int pausa, double preavviso, int dal, List<Multa> multe, List<Tratto> tratti, List<Sensi.Nuovo> sensi) {
	}

	/** What the cameras have taken in a cycle, and with how many tickets; who has signed for them (true) or against. */
	record Conto(long ciclo, int verbali, long incasso, Map<UUID, Boolean> firme) {
		static final Conto NIENTE = new Conto(Long.MIN_VALUE, 0, 0, Map.of());
		static final Codec<Conto> CODEC = RecordCodecBuilder.create(i -> i.group(
				Codec.LONG.fieldOf("ciclo").forGetter(Conto::ciclo), Codec.INT.optionalFieldOf("verbali", 0).forGetter(Conto::verbali), Codec.LONG.optionalFieldOf("incasso", 0L).forGetter(Conto::incasso),
				Codec.unboundedMap(UUIDUtil.STRING_CODEC, Codec.BOOL).optionalFieldOf("firme", Map.of()).forGetter(Conto::firme)).apply(i, Conto::new));

		Conto nel(long cycle) {
			return cycle == ciclo ? this : new Conto(cycle, 0, 0, Map.of());
		}
	}

	private static Dati dati;
	private static CityData of;
	private static List<Postazione> postazioni = List.of();
	private static DelMondo<Conto> conto;
	private static final Map<UUID, Long> ULTIMA = new HashMap<>();
	/** On which side of each camera somebody was a moment ago. */
	private static final Map<UUID, double[]> PRIMA = new HashMap<>();

	private Velocita() {
	}

	static synchronized Dati dati() {
		if (dati == null) {
			try (InputStream in = Velocita.class.getResourceAsStream("/data/trapani_mafia/servizi/velocita.json")) {
				JsonObject all = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
				List<Multa> fines = new ArrayList<>();
				List<Tratto> where = new ArrayList<>();
				List<Sensi.Nuovo> ways = new ArrayList<>();
				for (JsonElement e : all.getAsJsonArray("multe")) {
					fines.add(new Multa(e.getAsJsonObject().get("oltre").getAsDouble(), e.getAsJsonObject().get("cent").getAsLong()));
				}
				for (JsonElement e : all.getAsJsonArray("postazioni")) {
					JsonObject o = e.getAsJsonObject();
					where.add(new Tratto(o.get("id").getAsString(), o.get("osm").getAsLong(), o.get("a").getAsDouble(), o.get("limite").getAsInt()));
				}
				for (JsonElement e : all.getAsJsonArray("sensi_unici")) {
					JsonArray way = e.getAsJsonObject().getAsJsonArray("verso");
					ways.add(new Sensi.Nuovo(e.getAsJsonObject().get("via").getAsString(), way.get(0).getAsDouble(), way.get(1).getAsDouble()));
				}
				dati = new Dati(all.get("tolleranza").getAsInt(), all.get("pausa_secondi").getAsInt(), all.get("preavviso").getAsDouble(), all.get("dal_giorno").getAsInt(), List.copyOf(fines), List.copyOf(where),
						List.copyOf(ways));
			} catch (IOException e) {
				throw new UncheckedIOException(e);
			}
		}
		return dati;
	}

	/** The stretches with a camera, on the streets of the map. */
	static synchronized List<Postazione> postazioni(CityData data) {
		if (of != data) {
			of = data;
			List<Postazione> out = new ArrayList<>();
			for (Tratto t : dati().tratti) {
				for (Road r : data.roads()) {
					if (r.osmRef() != t.osm) {
						continue;
					}
					double whole = 0;
					for (int k = 1; k < r.line().size(); k++) {
						whole += Math.hypot(r.line().x(k) - r.line().x(k - 1), r.line().z(k) - r.line().z(k - 1)) / 10;
					}
					double left = whole * t.a;
					for (int k = 1; k < r.line().size(); k++) {
						double ax = r.line().x(k - 1) / 10.0, az = r.line().z(k - 1) / 10.0, dx = r.line().x(k) / 10.0 - ax, dz = r.line().z(k) / 10.0 - az, len = Math.hypot(dx, dz);
						if (left <= len) {
							out.add(new Postazione(t.id, data.string(r.name()), t.limite, r, ax + dx / len * left, az + dz / len * left, dx / len, dz / len));
							break;
						}
						left -= len;
					}
					break;
				}
			}
			postazioni = List.copyOf(out);
		}
		return postazioni;
	}

	private static List<Postazione> postazioni() {
		CityRepository.Loaded city = CityRepository.get();
		return city == null ? List.of() : postazioni(city.data());
	}

	/** What a speed costs where the limit is that, in cents; 0 when it is forgiven. Pure. */
	static long multa(double kmh, int limit) {
		if (kmh <= limit + dati().tolleranza) {
			return 0;
		}
		long out = 0;
		for (Multa m : dati().multe) {
			if (kmh - dati().tolleranza - limit > m.oltre) {
				out = m.cent;
			}
		}
		return out;
	}

	/** Whether the cameras are on: when the council has a plan it is the plan that says; without one, from the second cycle: first come the panels. Pure. */
	static boolean accesi(int plan, boolean wanted, long day) {
		return plan == 0 ? day >= dati().dal : wanted;
	}

	static boolean accesi(long day) {
		return accesi(PianoComune.current(), PianoComune.has(PianoTraffico.Misura.AUTOVELOX), day);
	}

	/** What the money of the tickets goes to: the thing the plan spends most on; without a plan, the holes in the streets, they say. */
	static String destinazione(Set<PianoTraffico.Misura> plan) {
		return plan.contains(PianoTraffico.Misura.NAVETTA) ? "navetta" : plan.contains(PianoTraffico.Misura.CICLABILE) ? "pista" : plan.contains(PianoTraffico.Misura.SCUOLE) ? "scuole" : "buche";
	}

	/** The limit where a panel stands: that of the camera it is before, or fifty. */
	static int limite(double x, double z) {
		for (Postazione s : postazioni()) {
			if (Math.hypot(s.x - x, s.z - z) < dati().preavviso + 30) {
				return s.limite;
			}
		}
		return 50;
	}

	/** Everybody brakes before the camera and picks up again just after: how fast the traffic goes there, of what it would. */
	static float freno(double x, double z) {
		for (Postazione s : postazioni()) {
			double d = Math.hypot(s.x - x, s.z - z);
			if (d < 40) {
				return 0.72f;
			}
		}
		return 1;
	}

	static void register() {
		conto = new DelMondo<>("velocita", Conto.CODEC, Conto.NIENTE);
		SetUps.register(Velocita::setUps);
		TrafficDirector.Passo before = TrafficDirector.passo;
		TrafficDirector.passo = (x, z, day, hour) -> before.at(x, z, day, hour) * freno(x, z);
		Tocco.on(Velocita::tocca, "autovelox", "autovelox_coperto");
		NewsDesk.addSpecial(day -> day == dati().dal && accesi(day) ? "trapani_mafia.news.special.autovelox" : null);
		ServerTickEvents.END_LEVEL_TICK.register(level -> {
			if (level.dimension() == TrapaniWorld.LEVEL && level.getGameTime() % 2 == 1) {
				tick(level);
			}
		});
	}

	// ------------------------------------------------------------------ what stands along the street

	/** A free cell at the right hand of who goes (hx, hz), past the kerb: {x, y, z}; null when there is none. */
	static int[] bordo(CityData data, CityIndex index, double x, double z, double hx, double hz, double half) {
		for (double off : new double[] {1.2, 1.9, 2.6, 3.4}) {
			for (double along : new double[] {0, -1.3, 1.3, -2.6, 2.6, -4, 4}) {
				int cx = (int) Math.floor(x - hz * (half + off) + hx * along), cz = (int) Math.floor(z + hx * (half + off) + hz * along);
				if (OpenGround.free(data, index, cx, cz, OpenGround.Where.PEOPLE)) {
					return new int[] {cx, CityTerrain.standY(cx, cz), cz};
				}
			}
		}
		return null;
	}

	private static int way(double dx, double dz) {
		return Math.abs(dx) > Math.abs(dz) ? dx > 0 ? 1 : 3 : dz > 0 ? 2 : 0;
	}

	private static void metti(List<SetUps.SetUp> out, String id, String piece, double x, double z, double hx, double hz, double half) {
		CityRepository.Loaded city = CityRepository.get();
		int[] first = bordo(city.data(), city.index(), x, z, hx, hz, half);
		if (first == null) {
			return;
		}
		List<Supplier<Map<BlockPos, net.minecraft.world.level.block.state.BlockState>>> others = new ArrayList<>();
		for (double d : new double[] {3, -3, 6}) {
			int[] c = bordo(city.data(), city.index(), x + hx * d, z + hz * d, hx, hz, half);
			if (c != null) {
				others.add(() -> new Pieces().add(piece, c[0], c[1], c[2], way(-hx, -hz)).blocks());
			}
		}
		out.add(new SetUps.SetUp(id, first[0], first[2], 0, 24, () -> new Pieces().add(piece, first[0], first[1], first[2], way(-hx, -hz)).blocks(), others));
	}

	static List<SetUps.SetUp> setUps(long day) {
		List<SetUps.SetUp> out = new ArrayList<>();
		if (CityRepository.get() == null) {
			return out;
		}
		boolean on = accesi(day);
		for (Postazione s : postazioni()) {
			double half = s.road.widthDm() / 20.0;
			if (on || day >= dati().dal) {
				metti(out, "velocita/" + s.id + "/" + (on ? "cassa" : "sacco"), on ? "autovelox" : "autovelox_coperto", s.x, s.z, s.hx, s.hz, half);
			}
			for (int side : new int[] {1, -1}) {
				String id = "velocita/" + s.id + "/" + side;
				if (on) {
					avanti(out, id + "/avviso", "cartello_autovelox", s, side, dati().preavviso, half);
				}
				avanti(out, id + "/limite", "cartello_limite_" + s.limite, s, side, dati().preavviso - 7, half);
				avanti(out, id + "/pannello", "pannello_velocita", s, side, dati().preavviso - 24, half);
			}
		}
		if (!Sensi.nuovi.isEmpty()) {
			sensi(out);
		}
		return out;
	}

	/** Something so many blocks before a camera, for who comes from one of the two sides. */
	private static void avanti(List<SetUps.SetUp> out, String id, String piece, Postazione s, int side, double before, double half) {
		double[] at = RoadWalk.along(s.road, s.x, s.z, -side * s.hx, -side * s.hz, before);
		double yaw = Math.toRadians(at[2] + 180);
		metti(out, id, piece, at[0], at[1], -Math.sin(yaw), Math.cos(yaw), half);
	}

	/** At one end of each street that has become for one way the sign that says so, at the other the one that lets nobody in. */
	private static void sensi(List<SetUps.SetUp> out) {
		CityData data = CityRepository.get().data();
		for (Sensi.Nuovo n : Sensi.nuovi) {
			double[] first = null, last = null;
			double half = 3;
			for (Road r : data.roads()) {
				if (r.name() < 0 || !n.via().equals(data.string(r.name()))) {
					continue;
				}
				half = r.widthDm() / 20.0;
				for (int k = 0; k < r.line().size(); k++) {
					double x = r.line().x(k) / 10.0, z = r.line().z(k) / 10.0, d = x * n.hx() + z * n.hz();
					int near = k == 0 ? 1 : k - 1;
					double nx = r.line().x(near) / 10.0 - x, nz = r.line().z(near) / 10.0 - z, len = Math.max(1e-6, Math.hypot(nx, nz)), sign = nx * n.hx() + nz * n.hz() >= 0 ? 1 : -1;
					double[] here = {x, z, sign * nx / len, sign * nz / len, d};
					first = first == null || d < first[4] ? here : first;
					last = last == null || d > last[4] ? here : last;
				}
			}
			if (first != null) {
				metti(out, "sensi/" + n.via() + "/entra", "cartello_senso_unico", first[0] + first[2] * 9, first[1] + first[3] * 9, first[2], first[3], half);
				metti(out, "sensi/" + n.via() + "/vietato", "cartello_divieto_accesso", last[0] - last[2] * 8, last[1] - last[3] * 8, -last[2], -last[3], half);
			}
		}
	}

	// ------------------------------------------------------------------ who drives by

	private static void tick(ServerLevel city) {
		List<Postazione> all = postazioni();
		if (all.isEmpty()) {
			return;
		}
		long day = CityCalendar.day(city.getOverworldClockTime());
		boolean on = accesi(day);
		for (ServerPlayer p : city.players()) {
			if (!(p.getVehicle() instanceof VehicleEntity v) || v.getControllingPassenger() != p) {
				PRIMA.remove(p.getUUID());
				continue;
			}
			double[] was = PRIMA.put(p.getUUID(), new double[] {v.getX(), v.getZ()});
			if (was == null || !on) {
				continue;
			}
			for (Postazione s : all) {
				if (passa(s, was[0], was[1], v.getX(), v.getZ())) {
					scatta(city, p, v, s);
				}
			}
		}
	}

	/** Whether between two moments somebody has gone past a camera, on its street. Pure. */
	static boolean passa(Postazione s, double x0, double z0, double x1, double z1) {
		double a = (x0 - s.x) * s.hx + (z0 - s.z) * s.hz, b = (x1 - s.x) * s.hx + (z1 - s.z) * s.hz;
		double across = Math.abs(-(x1 - s.x) * s.hz + (z1 - s.z) * s.hx);
		return Math.abs(b - a) < 8 && (a < 0) != (b < 0) && across < s.road.widthDm() / 20.0 + 1;
	}

	private static void scatta(ServerLevel city, ServerPlayer p, VehicleEntity v, Postazione s) {
		double kmh = Patente.kmh(v.passo());
		long cost = multa(kmh, s.limite), now = city.getGameTime();
		if (cost == 0 || v.siren() > 0 || now - ULTIMA.getOrDefault(p.getUUID(), Long.MIN_VALUE / 2) < dati().pausa * 20L) {
			return;
		}
		ULTIMA.put(p.getUUID(), now);
		CityRepository.Loaded data = CityRepository.get();
		int[] at = bordo(data.data(), data.index(), s.x, s.z, s.hx, s.hz, s.road.widthDm() / 20.0);
		if (at != null) {
			city.sendParticles(ParticleTypes.END_ROD, at[0] + 0.5, at[1] + 1.65, at[2] + 0.5, 14, 0.25, 0.15, 0.25, 0.12);
			city.playSound(null, at[0], at[1] + 1, at[2], SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.NEUTRAL, 1.4f, 1.9f);
		}
		p.sendOverlayMessage(Component.translatable("trapani_mafia.velocita.lampo", Math.round(kmh), s.limite).withStyle(ChatFormatting.GOLD));
		Verbali.issue(p, "velocita", s.via, cost);
	}

	/** A ticket of the cameras has been paid: it goes in the account of the cycle. */
	static void incassa(MinecraftServer server, long day, long cents) {
		Conto c = conto.di(server).nel(Math.floorDiv(day, (long) CityCalendar.CYCLE));
		conto.salva(server, new Conto(c.ciclo, c.verbali + 1, c.incasso + cents, c.firme));
	}

	static Conto conto(MinecraftServer server, long day) {
		return conto.di(server).nel(Math.floorDiv(day, (long) CityCalendar.CYCLE));
	}

	// ------------------------------------------------------------------ the signatures

	/** How many of the town have signed by a day of the cycle, for and against: more against it the more tickets there are. Pure. */
	static int[] firme(int cycleDay, int tickets, int pro, int contro) {
		return new int[] {6 + cycleDay * 3 + pro, 9 + cycleDay * 2 + tickets * 4 + contro};
	}

	/** What the signatures move in the council, in votes: at most two either way. Pure. */
	static int umore(int pro, int contro) {
		return Math.clamp((pro - contro) / 12, -2, 2);
	}

	static int umore(MinecraftServer server, long day) {
		int[] f = firme(server, day);
		return umore(f[0], f[1]);
	}

	private static int[] firme(MinecraftServer server, long day) {
		Conto c = conto(server, day);
		int pro = (int) c.firme.values().stream().filter(b -> b).count();
		return firme(CityCalendar.cycleDay(day), c.verbali, pro, c.firme.size() - pro);
	}

	private static boolean tocca(ServerPlayer p, ServerLevel city, BlockPos pos, net.minecraft.world.level.block.state.BlockState state) {
		MinecraftServer server = city.getServer();
		long day = CityCalendar.day(city.getOverworldClockTime());
		Conto c = conto(server, day);
		int[] f = firme(server, day);
		Component body = Component.translatable("trapani_mafia.velocita.conto", c.verbali, Money.format(c.incasso), Component.translatable("trapani_mafia.velocita.per." + destinazione(PianoTraffico.decode(PianoComune.current()))),
				f[0], f[1]);
		if (c.firme.containsKey(p.getUUID())) {
			Scelte.chiedi(p, Component.translatable("trapani_mafia.velocita.titolo"), body, List.of(new Scelte.Opzione(Component.translatable("trapani_mafia.velocita.firmato"), q -> {
			})));
			return true;
		}
		Scelte.chiedi(p, Component.translatable("trapani_mafia.velocita.titolo"), body, List.of(new Scelte.Opzione(Component.translatable("trapani_mafia.velocita.firma_si"), q -> firma(q, true)),
				new Scelte.Opzione(Component.translatable("trapani_mafia.velocita.firma_no"), q -> firma(q, false)), new Scelte.Opzione(Component.translatable("trapani_mafia.velocita.non_firmo"), q -> {
				})));
		return true;
	}

	private static void firma(ServerPlayer p, boolean yes) {
		MinecraftServer server = p.level().getServer();
		Conto c = conto(server, CityCalendar.day(p.level().getOverworldClockTime()));
		Map<UUID, Boolean> signed = new HashMap<>(c.firme);
		signed.put(p.getUUID(), yes);
		conto.salva(server, new Conto(c.ciclo, c.verbali, c.incasso, Map.copyOf(signed)));
		p.sendOverlayMessage(Component.translatable(yes ? "trapani_mafia.velocita.grazie_si" : "trapani_mafia.velocita.grazie_no").withStyle(ChatFormatting.GREEN));
	}
}
