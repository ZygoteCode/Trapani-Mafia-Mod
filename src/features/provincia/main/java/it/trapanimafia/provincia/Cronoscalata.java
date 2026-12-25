package it.trapanimafia.provincia;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.provincia.giornate.Giornate;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.residents.gen.NameBank;
import it.trapanimafia.vehicles.TrafficDirector;
import it.trapanimafia.vehicles.VehicleEntity;
import it.trapanimafia.vehicles.VehicleType;
import it.trapanimafia.vehicles.VehiclesFeature;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.live.Pieces;
import it.trapanimafia.world.live.SetUps;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntitySpawnReason;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.SplittableRandom;
import java.util.UUID;

/**
 * The hill climb of Monte Erice (phase 12 [AE 26]): in the first half of September the regional road from Valderice up to the walls is closed, 5,730 metres with all its hairpins, and the cars go up one at
 * a time against the clock. Where each is depends on the clock alone, so whoever stands at a bend sees them go by in order, and there is a car in the world only near somebody. The day after it is the turn of
 * whoever wants to try, on the last stretch, with the vehicle they have: against those who came with one like theirs. A cup for the first three, nothing to bet on.
 */
public final class Cronoscalata {
	/** The day of the race and that of the amateurs, in the year. */
	public static final int GARA = 19, AMATORI = 20;
	/** From when to when the road is closed, on each of the two. */
	static final double CHIUDE = 8, RIAPRE = 19.6, RIAPRE_AMATORI = 16;
	/** When the first one starts, how many they are, how long after one the next one starts: a game hour is a thousand ticks. */
	static final int PRIMA = 9_000, AUTO = 18, OGNI = 230;
	/** The stretch of the amateurs, in blocks before the finish. */
	public static final double TRATTO = 1_600;
	private static final double PASSO = 2, VISTA = 120, SPARISCE = 150;
	private static final String K = "trapani_mafia.cronoscalata.";

	/** The way up, a point every two blocks, and after how many ticks who drives at the pace of one goes by each. */
	public record Salita(double[] x, double[] z, double[] quando) {
		public double lunga() {
			return (x.length - 1) * PASSO;
		}

		public double tempo() {
			return quando[quando.length - 1];
		}

		/** {x, z, yaw} so far up. */
		public double[] a(double way) {
			double s = Math.clamp(way / PASSO, 0, x.length - 1.001);
			int i = (int) s;
			double t = s - i;
			int before = Math.max(0, i - 1), after = Math.min(x.length - 1, i + 2);
			return new double[] {x[i] + (x[i + 1] - x[i]) * t, z[i] + (z[i + 1] - z[i]) * t, Math.toDegrees(Math.atan2(-(x[after] - x[before]), z[after] - z[before]))};
		}

		/** How far up one is after so many ticks. */
		public double dove(double ticks) {
			int lo = 0, hi = quando.length - 1;
			if (ticks >= quando[hi]) {
				return lunga();
			}
			while (hi - lo > 1) {
				int mid = lo + hi >>> 1;
				if (quando[mid] <= ticks) {
					lo = mid;
				} else {
					hi = mid;
				}
			}
			return (lo + Math.max(0, ticks - quando[lo]) / Math.max(1e-6, quando[hi] - quando[lo])) * PASSO;
		}
	}

	/** Who is entered: the number on the door, a name that is nobody's, the colour of the car, the pace. */
	public record Pilota(int numero, String nome, int colore, double passo) {
	}

	/** Somebody of ours who is going up now. */
	private static final class Prova {
		final long da;
		final VehicleType con;
		double fatto;
		int fuori;

		Prova(long da, VehicleType con) {
			this.da = da;
			this.con = con;
		}
	}

	private static Salita salita;
	private static Set<Long> vicino;
	private static final Map<Integer, VehicleEntity> IN_PISTA = new HashMap<>();
	private static final int[] RITARDI = new int[AUTO];
	private static final Map<UUID, Prova> PROVE = new HashMap<>();
	private static volatile boolean chiusa, ultima;
	private static long giorno = Long.MIN_VALUE;

	private Cronoscalata() {
	}

	static void register() {
		TrafficDirector.Ostacolo before = TrafficDirector.ostacoli;
		TrafficDirector.ostacoli = (x, z, fx, fz, second) -> chiusa && sulla(x + fx * 9, z + fz * 9, ultima) ? TrafficDirector.CHIUSO : before.at(x, z, fx, fz, second);
		SetUps.register((long day) -> CityCalendar.cycleDay(day) == GARA ? balle() : List.of());
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			ServerLevel city = server.getLevel(TrapaniWorld.LEVEL);
			if (city != null) {
				tick(city);
			}
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			IN_PISTA.clear();
			PROVE.clear();
			java.util.Arrays.fill(RITARDI, 0);
			chiusa = false;
			giorno = Long.MIN_VALUE;
		});
	}

	// ------------------------------------------------------------------ the way

	public static synchronized Salita salita() {
		if (salita == null) {
			List<double[]> line = new ArrayList<>();
			try (InputStream in = Cronoscalata.class.getResourceAsStream("/data/trapani_mafia/provincia/cronoscalata.json")) {
				for (JsonElement e : JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonArray()) {
					JsonArray v = e.getAsJsonArray();
					line.add(new double[] {v.get(0).getAsDouble(), v.get(1).getAsDouble()});
				}
			} catch (IOException e) {
				throw new UncheckedIOException(e);
			}
			salita = di(line);
		}
		return salita;
	}

	/** From the corners of the road to the way one drives: a point every two blocks, the bends rounded, slower where they are tight. Pure. */
	public static Salita di(List<double[]> line) {
		List<double[]> even = new ArrayList<>();
		double left = 0;
		even.add(line.getFirst());
		for (int k = 1; k < line.size(); k++) {
			double[] a = line.get(k - 1), b = line.get(k);
			double len = Math.hypot(b[0] - a[0], b[1] - a[1]);
			for (double s = PASSO - left; s <= len; s += PASSO) {
				even.add(new double[] {a[0] + (b[0] - a[0]) * s / len, a[1] + (b[1] - a[1]) * s / len});
				left = len - s;
			}
			if (PASSO - left > 0 && len < PASSO - left) {
				left += len;
			}
		}
		int n = even.size();
		double[] x = new double[n], z = new double[n];
		for (int i = 0; i < n; i++) {
			int r = Math.min(3, Math.min(i, n - 1 - i));
			for (int j = i - r; j <= i + r; j++) {
				x[i] += even.get(j)[0] / (2 * r + 1);
				z[i] += even.get(j)[1] / (2 * r + 1);
			}
		}
		// as fast as the bend lets one: then not faster than one can speed up from behind, nor brake before
		double[] v = new double[n];
		for (int i = 0; i < n; i++) {
			int a = Math.max(0, i - 3), b = Math.min(n - 1, i + 3);
			double in = Math.atan2(z[i] - z[a], x[i] - x[a]), out = Math.atan2(z[b] - z[i], x[b] - x[i]);
			double bend = i == a || i == b ? 0 : Math.abs(Math.IEEEremainder(out - in, 2 * Math.PI)) / (3 * PASSO);
			v[i] = Math.clamp(Math.sqrt(0.026 / Math.max(1e-4, bend)), 0.42, 1.25);
		}
		v[0] = 0.12;
		for (int i = 1; i < n; i++) {
			v[i] = Math.min(v[i], Math.sqrt(v[i - 1] * v[i - 1] + 2 * 0.011 * PASSO));
		}
		for (int i = n - 2; i >= 0; i--) {
			v[i] = Math.min(v[i], Math.sqrt(v[i + 1] * v[i + 1] + 2 * 0.02 * PASSO));
		}
		double[] when = new double[n];
		for (int i = 1; i < n; i++) {
			when[i] = when[i - 1] + 2 * PASSO / (v[i] + v[i - 1]);
		}
		return new Salita(x, z, when);
	}

	/** Where the tightest bends are, so far up. Pure. */
	static List<Integer> tornanti() {
		Salita s = salita();
		int n = s.x.length;
		double[] bend = new double[n];
		for (int i = 12; i < n - 12; i++) {
			double in = Math.atan2(s.z[i - 6] - s.z[i - 12], s.x[i - 6] - s.x[i - 12]), out = Math.atan2(s.z[i + 12] - s.z[i + 6], s.x[i + 12] - s.x[i + 6]);
			bend[i] = Math.IEEEremainder(out - in, 2 * Math.PI);
		}
		List<Integer> out = new ArrayList<>();
		for (int i = 12; i < n - 12; i++) {
			boolean top = Math.abs(bend[i]) > 2;
			for (int j = Math.max(0, i - 14); j <= Math.min(n - 1, i + 14) && top; j++) {
				top = Math.abs(bend[j]) < Math.abs(bend[i]) || Math.abs(bend[j]) == Math.abs(bend[i]) && j >= i;
			}
			if (top) {
				out.add(bend[i] > 0 ? i : -i);
			}
		}
		return out;
	}

	/** The straw along the outside of the tightest bends. */
	public static List<SetUps.SetUp> balle() {
		Salita s = salita();
		List<SetUps.SetUp> out = new ArrayList<>();
		for (int t : tornanti()) {
			int i = Math.abs(t);
			for (int k = -4; k <= 4; k++) {
				double[] p = s.a((i + k * 0.9) * PASSO);
				double yaw = Math.toRadians(p[2]), side = t > 0 ? 1 : -1; // turning right the outside is on the left
				int x = (int) Math.floor(p[0] + Math.cos(yaw) * side * 5.4), z = (int) Math.floor(p[1] + Math.sin(yaw) * side * 5.4);
				int way = Math.floorMod((int) Math.round(p[2] / 90) + 2, 4);
				out.add(new SetUps.SetUp(SetUps.FAR + "cronoscalata/" + i + "/" + k, x, z, 6, 21, () -> {
					Pieces b = new Pieces();
					b.add("balla_paglia", x, CityTerrain.standY(x, z), z, way);
					return b.blocks();
				}));
			}
		}
		return out;
	}

	/** Whether a place is on the road that is closed: all of it on the day of the race, its last stretch on that of the amateurs. */
	private static synchronized boolean sulla(double x, double z, boolean last) {
		Salita s = salita();
		if (vicino == null) {
			vicino = new HashSet<>();
			for (int i = 0; i < s.x.length; i++) {
				vicino.add(cella(s.x[i], s.z[i]));
			}
		}
		if (!vicino.contains(cella(x, z))) {
			return false;
		}
		for (int i = last ? (int) ((s.lunga() - TRATTO) / PASSO) : 0; i < s.x.length; i += 2) {
			if (Math.hypot(s.x[i] - x, s.z[i] - z) < 5) {
				return true;
			}
		}
		return false;
	}

	private static long cella(double x, double z) {
		return (long) Math.floorDiv((int) x, 16) << 32 | Math.floorDiv((int) z, 16) & 0xFFFFFFFFL;
	}

	// ------------------------------------------------------------------ the race

	/** Who runs in a year, in the order in which they start: the fastest last. Pure. */
	public static List<Pilota> iscritti(long day) {
		long year = Math.floorDiv(day, (long) CityCalendar.CYCLE);
		SplittableRandom rng = new SplittableRandom(CityHash.mix(year * 7_919L + 0xC20L));
		List<Pilota> out = new ArrayList<>();
		for (int k = 0; k < AUTO; k++) {
			boolean woman = rng.nextInt(4) == 0;
			String name = NameBank.firstName(woman, 22 + rng.nextInt(40), rng) + " " + NameBank.surname(rng);
			out.add(new Pilota(k + 1, name, rng.nextInt(VehicleType.COLORS), 0.86 + 0.012 * k + rng.nextDouble() * 0.05));
		}
		return out;
	}

	/** The times of a year, the best first: number, name, ticks. Pure. */
	public static List<Map.Entry<Pilota, Integer>> classifica(long day) {
		return iscritti(day).stream().map(p -> Map.entry(p, (int) Math.round(salita().tempo() / p.passo))).sorted(Map.Entry.comparingByValue()).toList();
	}

	/** Minutes, seconds and tenths of so many ticks. */
	public static String tempo(int ticks) {
		return String.format(java.util.Locale.ROOT, "%d'%02d\"%d", ticks / 1200, ticks / 20 % 60, ticks % 20 / 2);
	}

	/** The tick of the day, from midnight. */
	private static long oggi(long clock) {
		return Math.floorMod(clock + 6_000, 24_000L);
	}

	private static void tick(ServerLevel city) {
		long clock = city.getOverworldClockTime(), day = CityCalendar.day(clock);
		int cycle = CityCalendar.cycleDay(day);
		double hour = CityCalendar.hour(clock);
		ultima = cycle == AMATORI;
		chiusa = cycle == GARA && hour >= CHIUDE && hour < RIAPRE || cycle == AMATORI && hour >= CHIUDE && hour < RIAPRE_AMATORI;
		if (day != giorno) {
			giorno = day;
			java.util.Arrays.fill(RITARDI, 0);
		}
		if (cycle == GARA && chiusa) {
			corrono(city, day, oggi(clock));
		} else if (!IN_PISTA.isEmpty()) {
			IN_PISTA.values().forEach(VehicleEntity::discard);
			IN_PISTA.clear();
		}
		if (!PROVE.isEmpty()) {
			for (UUID id : List.copyOf(PROVE.keySet())) {
				ServerPlayer p = city.getServer().getPlayerList().getPlayer(id);
				if (p == null || p.level() != city) {
					PROVE.remove(id);
				} else {
					prova(city, p, PROVE.get(id), day);
				}
			}
		}
	}

	private static List<Pilota> oggiCorrono = List.of();
	private static long diGiorno = Long.MIN_VALUE;

	private static void corrono(ServerLevel city, long day, long now) {
		if (diGiorno != day) {
			diGiorno = day;
			oggiCorrono = iscritti(day);
		}
		Salita s = salita();
		for (int k = 0; k < AUTO; k++) {
			Pilota who = oggiCorrono.get(k);
			double ticks = (now - PRIMA - (long) k * OGNI - RITARDI[k]) * who.passo;
			VehicleEntity v = IN_PISTA.get(k);
			double way = ticks < 0 ? 0 : s.dove(ticks);
			if (ticks < -200 || ticks >= s.tempo()) {
				if (v != null) {
					if (ticks >= s.tempo()) {
						arrivato(city, v, day, who);
					}
					v.discard();
					IN_PISTA.remove(k);
				}
				continue;
			}
			double[] at = s.a(way);
			ServerPlayer near = null;
			double far = Double.MAX_VALUE;
			for (ServerPlayer p : city.players()) {
				double d = Math.hypot(p.getX() - at[0], p.getZ() - at[1]);
				if (d < far) {
					far = d;
					near = p;
				}
			}
			if (near == null || far > (v == null ? VISTA : SPARISCE) || city.getChunkSource().getChunkNow(Mth.floor(at[0]) >> 4, Mth.floor(at[1]) >> 4) == null) {
				if (v != null) {
					v.discard();
					IN_PISTA.remove(k);
				}
				continue;
			}
			double y = CityTerrain.surfaceY(city, at[0], at[1]);
			if (v == null || v.isRemoved()) {
				v = VehiclesFeature.type(VehicleType.UTILITARIA).create(city, EntitySpawnReason.EVENT);
				if (v == null) {
					continue;
				}
				v.setTraffic(true);
				v.setColor(who.colore);
				v.setSign(String.valueOf(who.numero));
				v.snapTo(at[0], y, at[1], (float) at[2], 0f);
				if (!city.addFreshEntity(v)) {
					continue;
				}
				IN_PISTA.put(k, v);
			}
			// the red flag: whoever is on the road ahead stops the one that is coming, and nobody is ever run over
			double[] ahead = s.a(way + 9), just = s.a(way + 4);
			boolean blocked = false;
			for (ServerPlayer p : city.players()) {
				blocked |= !p.isSpectator() && Math.abs(p.getY() - y) < 4 && (Math.hypot(p.getX() - ahead[0], p.getZ() - ahead[1]) < 4.6 || Math.hypot(p.getX() - just[0], p.getZ() - just[1]) < 3);
			}
			if (blocked && ticks > 0) {
				RITARDI[k]++;
				if (RITARDI[k] % 30 == 1) {
					city.playSound(null, v.blockPosition(), VehiclesFeature.CLACSON, SoundSource.NEUTRAL, 0.9f, 1.1f);
				}
				continue;
			}
			v.setPos(at[0], y, at[1]);
			float yaw = v.getYRot() + Mth.wrapDegrees((float) at[2] - v.getYRot()) * 0.45f;
			v.setYRot(yaw);
			v.setYBodyRot(yaw);
			v.setYHeadRot(yaw);
		}
	}

	private static void arrivato(ServerLevel city, VehicleEntity v, long day, Pilota who) {
		int time = (int) Math.round(salita().tempo() / who.passo);
		for (ServerPlayer p : city.players()) {
			if (p.distanceToSqr(v) < 60 * 60) {
				p.sendOverlayMessage(Component.translatable(K + "arrivato", who.numero, who.nome, tempo(time)).withStyle(ChatFormatting.GOLD));
			}
		}
	}

	// ------------------------------------------------------------------ whoever wants to try

	/** How long a vehicle of a kind takes for the last stretch if nobody makes a mistake, in ticks. */
	static double base(VehicleType kind) {
		return TRATTO / (kind.maxSpeed() * 2.2 * 0.9); // what one really makes is about 2.2 times it (VehicleType), and a hairpin costs
	}

	/** The others with a vehicle of the same kind: their times, the best first. Pure. */
	public static int[] rivali(VehicleType kind, long day) {
		long year = Math.floorDiv(day, (long) CityCalendar.CYCLE);
		SplittableRandom rng = new SplittableRandom(CityHash.mix(year * 131L + kind.ordinal() * 977L + 0xA2AL));
		int[] out = new int[7];
		for (int k = 0; k < out.length; k++) {
			out[k] = (int) (base(kind) * (1.06 + 0.055 * k + rng.nextDouble() * 0.04));
		}
		java.util.Arrays.sort(out);
		return out;
	}

	/** Where one who took so long comes among them, from 1. Pure. */
	static int posto(int ticks, int[] others) {
		int n = 1;
		for (int o : others) {
			n += o <= ticks ? 1 : 0;
		}
		return n;
	}

	/** Somebody at the line presses the button: they have to be at the wheel, near the start. */
	public static void parte(ServerPlayer p) {
		if (!(p.getVehicle() instanceof VehicleEntity v) || v.getControllingPassenger() != p) {
			p.sendOverlayMessage(Component.translatable(K + "senza_mezzo").withStyle(ChatFormatting.RED));
			return;
		}
		Salita s = salita();
		double[] line = s.a(s.lunga() - TRATTO);
		if (Math.hypot(p.getX() - line[0], p.getZ() - line[1]) > 26) {
			p.sendOverlayMessage(Component.translatable(K + "lontano").withStyle(ChatFormatting.RED));
			return;
		}
		PROVE.put(p.getUUID(), new Prova(p.level().getGameTime() + 100, v.kind()));
		p.sendSystemMessage(Component.translatable(K + "regole", (int) TRATTO).withStyle(ChatFormatting.YELLOW));
	}

	private static void prova(ServerLevel city, ServerPlayer p, Prova t, long day) {
		long now = city.getGameTime();
		if (now < t.da) {
			if ((t.da - now) % 20 == 0) {
				p.sendOverlayMessage(Component.translatable(K + "conto", (t.da - now) / 20).withStyle(ChatFormatting.GOLD));
				p.playSound(SoundEvents.NOTE_BLOCK_PLING.value(), 0.8f, 0.8f);
			}
			return;
		}
		Salita s = salita();
		double start = s.lunga() - TRATTO;
		if (now == t.da) {
			p.sendOverlayMessage(Component.translatable(K + "via").withStyle(ChatFormatting.GREEN));
			p.playSound(SoundEvents.NOTE_BLOCK_PLING.value(), 1f, 1.6f);
			t.fatto = start;
		}
		if (now % 5 != 0) {
			return;
		}
		// one goes on only along the road: whoever cuts a bend comes back to where they left it
		double best = Double.MAX_VALUE, where = t.fatto;
		for (double w = t.fatto - 8; w < Math.min(s.lunga(), t.fatto + 34); w += PASSO) {
			double[] at = s.a(w);
			double d = Math.hypot(p.getX() - at[0], p.getZ() - at[1]);
			if (d < best) {
				best = d;
				where = w;
			}
		}
		boolean riding = p.getVehicle() instanceof VehicleEntity v && v.kind() == t.con && v.getControllingPassenger() == p;
		if (best < 9 && riding) {
			t.fatto = Math.max(t.fatto, where);
			t.fuori = 0;
		} else if (++t.fuori > (riding ? 60 : 24)) {
			PROVE.remove(p.getUUID());
			p.sendSystemMessage(Component.translatable(K + "ritirato").withStyle(ChatFormatting.GRAY));
			return;
		}
		int ticks = (int) (now - t.da);
		if (t.fatto < s.lunga() - 5) {
			if (now % 20 == 0) {
				p.sendOverlayMessage(Component.translatable(t.fuori > 4 ? K + "fuori_strada" : K + "in_corsa", tempo(ticks), (int) (s.lunga() - t.fatto)).withStyle(t.fuori > 4 ? ChatFormatting.RED : ChatFormatting.YELLOW));
			}
			return;
		}
		PROVE.remove(p.getUUID());
		int[] others = rivali(t.con, day);
		int place = posto(ticks, others);
		city.playSound(null, p.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.8f, 1.1f);
		p.sendSystemMessage(Component.translatable(K + "arrivo", tempo(ticks), place, others.length + 1).withStyle(ChatFormatting.GOLD));
		String key = "tempo/" + t.con.id() + "/", old = Giornate.ricordo(p, key);
		if (old == null || Integer.parseInt(old) > ticks) {
			Giornate.ricorda(p, key, String.valueOf(ticks));
			p.sendSystemMessage(Component.translatable(K + "record", Component.translatable("entity.trapani_mafia." + t.con.id())).withStyle(ChatFormatting.AQUA));
		}
		String prize = "coppa/" + Math.floorDiv(day, (long) CityCalendar.CYCLE) + "/";
		if (place <= 3 && Giornate.ricordo(p, prize) == null) {
			Giornate.ricorda(p, prize, String.valueOf(place));
			Giornate.da(p, place == 1 ? "coppa_oro" : place == 2 ? "coppa_argento" : "coppa_bronzo");
		}
		Giornate.compiuta(p, "cronoscalata_amatori", day);
	}

	/** What the sheet says at the line: the times to beat with what one is driving, and one's own. */
	public static void foglio(Pagina.Penna w, ServerPlayer p, long day) {
		VehicleType kind = p != null && p.getVehicle() instanceof VehicleEntity v ? v.kind() : null;
		w.riga();
		if (kind == null) {
			w.testo(Component.translatable(K + "senza_mezzo"));
			return;
		}
		int[] others = rivali(kind, day);
		w.dato(Component.translatable(K + "categoria"), Component.translatable("entity.trapani_mafia." + kind.id()));
		for (int k = 0; k < 3; k++) {
			w.dato(Component.translatable(K + "posto", k + 1), Component.literal(tempo(others[k])));
		}
		String mine = Giornate.ricordo(p, "tempo/" + kind.id() + "/");
		if (mine != null) {
			w.dato(Component.translatable(K + "tuo"), Component.literal(tempo(Integer.parseInt(mine))));
		}
		w.tasto(Component.translatable(K + "parti"), "giornata:gara");
	}

	/** The ranking of the race, for the sheet by the finish: the first five. */
	public static void classifica(Pagina.Penna w, long day, double hour) {
		w.riga().titolo(Component.translatable(K + "classifica"));
		boolean over = CityCalendar.cycleDay(day) != GARA || hour >= RIAPRE;
		long last = CityCalendar.cycleDay(day) == GARA && over ? day : day - Math.floorMod(CityCalendar.cycleDay(day) - GARA, CityCalendar.CYCLE);
		if (!over) {
			w.testo(Component.translatable(K + "si_corre", AUTO));
			return;
		}
		int k = 1;
		for (Map.Entry<Pilota, Integer> e : classifica(last).stream().limit(5).toList()) {
			MutableComponent who = Component.literal(k++ + ". " + e.getKey().nome);
			w.dato(who, Component.literal(tempo(e.getValue())));
		}
	}

	/** The times of the best three, for the news: only names that are nobody's. */
	static String primo(long day) {
		return classifica(day).stream().min(Comparator.comparingInt(Map.Entry::getValue)).orElseThrow().getKey().nome;
	}
}
