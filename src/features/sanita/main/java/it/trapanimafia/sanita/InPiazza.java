package it.trapanimafia.sanita;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.Codec;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.DelMondo;
import it.trapanimafia.core.Oggi;
import it.trapanimafia.core.SanSilvestro;
import it.trapanimafia.factions.FactionsFeature;
import it.trapanimafia.factions.Profile;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.residents.model.Abito;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.sanita.GeneratoreCasi.Caso;
import it.trapanimafia.sanita.Voce.Maxi;
import it.trapanimafia.vehicles.Soste;
import it.trapanimafia.vehicles.VehicleType;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.live.Pieces;
import it.trapanimafia.world.live.SetUps;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * The health service out of its walls (phase 27 [OS-43, OS-47, OS-48]): the morning on which who works there stands before the hospital with a banner and asks for signatures; the gazebo and the ambulance of the great feasts; the
 * afternoon on which so many arrive that there are beds outside, and the town lends a hand. Server thread, but for what is said to be pure.
 */
final class InPiazza {
	private static final String K = "trapani_mafia.voce.";
	/** The signatures since the last time they were enough; the day on which what was asked for has been obtained. */
	private static final DelMondo<Long> FIRME = new DelMondo<>("sanita_firme", Codec.LONG, 0L), BANDO = new DelMondo<>("sanita_bando", Codec.LONG, Long.MIN_VALUE / 4);
	private static final Oggi FIRMATO = new Oggi("sanita_firma"), CONTATE = new Oggi("sanita_firme_giorno"), APPELLO = new Oggi("sanita_appello"), AIUTATI = new Oggi("sanita_aiuto"),
			SCRITTO = new Oggi("sanita_scritto"), LETTERA = new Oggi("sanita_lettera");

	private InPiazza() {
	}

	private static Component t(String key, Object... args) {
		return Component.translatable(K + key, args);
	}

	/** A piece near a place: where there is room, among those about. */
	private static SetUps.SetUp pezzo(String id, String piece, int x, int z, int way, double from, double to) {
		List<Supplier<Map<BlockPos, BlockState>>> others = new ArrayList<>();
		for (int r = 1; r <= 7; r++) {
			for (int[] d : new int[][] {{r, 0}, {-r, 0}, {0, r}, {0, -r}, {r, r}, {-r, -r}, {r, -r}, {-r, r}}) {
				others.add(() -> new Pieces().add(piece, x + d[0], CityTerrain.standY(x + d[0], z + d[1]), z + d[1], way).blocks());
			}
		}
		return new SetUps.SetUp(id, x, z, from, to, () -> new Pieces().add(piece, x, CityTerrain.standY(x, z), z, way).blocks(), List.copyOf(others));
	}

	private static double[] sosta(JsonArray a) {
		return new double[] {a.get(0).getAsDouble(), a.get(1).getAsDouble(), a.get(2).getAsDouble()};
	}

	// ------------------------------------------------------------------ who works there and are too few

	/** What the town has obtained, in points of a hundred, on a day. */
	static int ottenuto(MinecraftServer server, long day) {
		long since = BANDO.di(server);
		JsonObject o = Voce.di("presidio");
		return day >= since && day < since + o.get("dura").getAsLong() ? o.get("effetto").getAsInt() : 0;
	}

	static long firme(MinecraftServer server) {
		return FIRME.di(server);
	}

	static long meta() {
		return Voce.di("presidio").get("meta").getAsLong();
	}

	/** One signs: once a year. @return whether it was the first time */
	static boolean firma(ServerPlayer p) {
		long day = Cure.giorno(p);
		if (day - FIRMATO.getOrDefault(p.getUUID(), Long.MIN_VALUE / 4) < CityCalendar.CYCLE / 2) {
			return false;
		}
		FIRMATO.put(p.getUUID(), day);
		FactionsFeature.setProfile(p, FactionsFeature.profile(p).withReputation(Profile.CITY, 1));
		conta(p.level().getServer(), 1, day);
		return true;
	}

	/** Once a year one can write to the newspaper about it. */
	static boolean puoScrivere(ServerPlayer p) {
		return Cure.giorno(p) - SCRITTO.getOrDefault(p.getUUID(), Long.MIN_VALUE / 4) >= CityCalendar.CYCLE / 2;
	}

	/** One writes: it is printed the day after, and is worth some signatures. */
	static void scrive(ServerPlayer p) {
		if (!puoScrivere(p)) {
			return;
		}
		long day = Cure.giorno(p);
		SCRITTO.put(p.getUUID(), day);
		LETTERA.put("gazzetta", day + 1);
		int worth = Voce.di("presidio").get("lettera").getAsInt();
		conta(p.level().getServer(), worth, day);
		p.sendSystemMessage(t("lettera", worth).copy().withStyle(net.minecraft.ChatFormatting.AQUA));
	}

	private static void conta(MinecraftServer server, long more, long day) {
		long now = FIRME.di(server) + more;
		if (now >= meta()) {
			now -= meta();
			BANDO.salva(server, day + 2);
			server.getPlayerList().getPlayers().forEach(q -> PhoneService.notify(q, Component.literal("Camici Stanchi"), "comune", t("firme.bastano", meta())));
		}
		FIRME.salva(server, now);
	}

	/** How many have signed by themselves on a morning. Pure. */
	static long alGiorno(long day) {
		JsonArray a = Voce.di("presidio").getAsJsonArray("firme");
		return a.get(0).getAsLong() + Math.floorMod(CityHash.mix(day * 13L), a.get(1).getAsLong() - a.get(0).getAsLong() + 1);
	}

	// ------------------------------------------------------------------ the feasts

	/** How the names of the posts of the last night of the year begin. */
	private static final String SILVESTRO = "silvestro";

	/** A post of a feast: from when to when on the days of the cycle. */
	record Festa(String id, List<double[]> finestre, int x, int z, int way, double[] sosta, int casi) {
		/** From when to when on a day, {from, to}, or null. */
		double[] oggi(long day) {
			if (id.startsWith(SILVESTRO)) { // that one goes by its own calendar, that may be the real one (phase 31 [CB-31])
				return SanSilvestro.vigilia(day) ? new double[] {21, 24} : SanSilvestro.primeOre(day) ? new double[] {0, 3} : null;
			}
			for (double[] w : finestre) {
				if ((int) w[0] == CityCalendar.cycleDay(day)) {
					return new double[] {w[1], w[2]};
				}
			}
			return null;
		}
	}

	/** Pure. */
	static List<Festa> feste() {
		List<Festa> out = new ArrayList<>();
		for (JsonElement e : Voce.lista("feste")) {
			JsonObject o = e.getAsJsonObject();
			List<double[]> when = new ArrayList<>();
			o.getAsJsonArray("finestre").forEach(w -> when.add(sosta(w.getAsJsonArray())));
			out.add(new Festa(o.get("id").getAsString(), List.copyOf(when), o.get("x").getAsInt(), o.get("z").getAsInt(), o.get("way").getAsInt(), sosta(o.getAsJsonArray("sosta")), o.get("casi").getAsInt()));
		}
		return out;
	}

	/** Who feels faint after hours on their feet, near the post of a feast: never anything grave. Pure. */
	static List<Caso> casi(long day) {
		List<Caso> out = new ArrayList<>();
		if (it.trapanimafia.core.TrapaniConfig.get().health.casesPercent == 0) {
			return out;
		}
		for (Festa f : feste()) {
			double[] w = f.oggi(day);
			for (int k = 0; w != null && k < f.casi; k++) {
				long h = CityHash.mix(day * 0x9E3779B9L + f.id.hashCode() * 31L + k);
				double hour = w[0] + (w[1] - w[0]) * (0.25 + 0.5 * (k + Math.floorMod(h, 100L) / 100.0) / f.casi);
				boolean fell = Math.floorMod(h >>> 8, 3L) == 0;
				out.add(new Caso("festa/" + f.id + "/" + day + "/" + k, day, hour, fell ? "caduta" : "malore", fell ? "botta" : "debolezza", "trapani", f.x + (int) Math.floorMod(h >>> 13, 15L) - 7, f.z + (int) Math.floorMod(h >>> 21, 15L) - 7, fell ? 25 : 40, fell ? 55 : 84,
						Math.floorMod(h >>> 29, 2L) == 0, "strada", false, h));
			}
		}
		return out;
	}

	// ------------------------------------------------------------------ what stands there

	static List<SetUps.SetUp> pezzi(long day) {
		List<SetUps.SetUp> out = new ArrayList<>();
		if (Voce.presidio(day)) {
			JsonObject o = Voce.di("presidio");
			double[] h = sosta2(o.getAsJsonArray("ore"));
			out.add(pezzo("sanita/striscione", "striscione_sanita", o.get("x").getAsInt(), o.get("z").getAsInt(), o.get("way").getAsInt(), h[0] - 0.5, h[1] + 0.5));
		}
		for (Festa f : feste()) {
			double[] w = f.oggi(day);
			if (w != null) {
				out.add(pezzo("sanita/festa/" + f.id, "gazebo_soccorso", f.x, f.z, f.way, Math.max(0, w[0] - 1), Math.min(24, w[1] + 0.5)));
			}
		}
		Maxi m = Voce.maxi(day);
		if (m != null) {
			JsonObject o = Voce.di("maxi");
			int x = o.get("x").getAsInt(), z = o.get("z").getAsInt(), way = o.get("way").getAsInt();
			double to = Math.min(24, m.ora() + o.get("dura").getAsDouble());
			out.add(pezzo("sanita/maxi/gazebo", "gazebo_soccorso", x, z, way, m.ora(), to));
			for (int k = 0; k < 2 + m.livello(); k++) {
				out.add(pezzo("sanita/maxi/letto/" + k, "brandina", x - 3 + 3 * (k % 2), z + 4 + 2 * (k / 2), way, m.ora(), to)); // in two rows, on the lawn
			}
		}
		return out;
	}

	private static double[] sosta2(JsonArray a) {
		return new double[] {a.get(0).getAsDouble(), a.get(1).getAsDouble()};
	}

	static List<Soste.Sosta> mezzi(long day) {
		List<Soste.Sosta> out = new ArrayList<>();
		for (Festa f : feste()) {
			double[] w = f.oggi(day);
			if (w != null) {
				out.add(new Soste.Sosta(VehicleType.AMBULANZA, 0, f.sosta[0], f.sosta[1], (float) f.sosta[2], false, "", w[0], w[1]));
			}
		}
		Maxi m = Voce.maxi(day);
		if (m != null) {
			int k = 0;
			for (JsonElement e : Voce.di("maxi").getAsJsonArray("soste")) {
				double[] at = sosta(e.getAsJsonArray());
				out.add(new Soste.Sosta(VehicleType.AMBULANZA, k++ % 2 == 0 ? 0 : 2, at[0], at[1], (float) at[2], false, "", m.ora() + 0.2, m.ora() + Voce.di("maxi").get("dura").getAsDouble()));
			}
		}
		return out;
	}

	// ------------------------------------------------------------------ who is there

	private static void sta(ServerLevel city, String key, int x, int z, int way, int dx, int dz, Abito dress, Gesto habit) {
		int right = way + 1 & 3;
		int[] ax = {0, 1, 0, -1}, az = {-1, 0, 1, 0};
		int px = x + ax[right] * dx + ax[way] * dz, pz = z + az[right] * dx + az[way] * dz;
		Custodi.tiene(city, key, 3_500, Custodi.ADULTI, px, CityTerrain.standY(px, pz), pz, way, dress, null, null, habit);
	}

	/** Every two seconds. */
	static void tick(ServerLevel city, long day, double hour) {
		if (Voce.presidio(day)) {
			JsonObject o = Voce.di("presidio");
			double[] h = sosta2(o.getAsJsonArray("ore"));
			int x = o.get("x").getAsInt(), z = o.get("z").getAsInt(), way = o.get("way").getAsInt();
			if (hour >= h[0] && hour < h[1]) {
				Gesto[] what = {Gesto.ABBANNIA, Gesto.BRACCIA_CONSERTE, Gesto.APPLAUDE, Gesto.CHIACCHIERA, Gesto.MOSTRA, Gesto.APPLAUDE};
				Abito[] dress = {Abito.INFERMIERE, Abito.MEDICO, Abito.OSS, Abito.SOCCORRITORE, Abito.INFERMIERE, null};
				JsonArray where = o.getAsJsonArray("gente"); // on the paved ground before the doors, not in the street
				for (int k = 0; k < what.length; k++) {
					JsonArray at = where.get(k).getAsJsonArray();
					sta(city, "camici/" + k, x, z, way, at.get(0).getAsInt(), at.get(1).getAsInt(), dress[k], what[k]);
				}
			} else if (hour >= h[1] && CONTATE.getOrDefault("firme", Long.MIN_VALUE) < day) {
				CONTATE.put("firme", day);
				conta(city.getServer(), alGiorno(day), day);
			}
		}
		for (Festa f : feste()) {
			double[] w = f.oggi(day);
			if (w != null && hour >= w[0] && hour < w[1]) {
				sta(city, "festa/" + f.id + "/0", f.x, f.z, f.way, 0, 1, Abito.SOCCORRITORE, Gesto.BRACCIA_CONSERTE);
				sta(city, "festa/" + f.id + "/1", f.x, f.z, f.way, 2, 1, Abito.SOCCORRITORE, Gesto.CHIACCHIERA);
				sta(city, "festa/" + f.id + "/2", f.x, f.z, f.way, -2, 2, Abito.VOLONTARIO_COOPERATIVA, Gesto.MANI_DIETRO);
			}
		}
		maxi(city, day, hour);
	}

	private static void maxi(ServerLevel city, long day, double hour) {
		Maxi m = Voce.maxi(day);
		if (m == null || !m.attiva(hour)) {
			return;
		}
		JsonObject o = Voce.di("maxi");
		int x = o.get("x").getAsInt(), z = o.get("z").getAsInt(), way = o.get("way").getAsInt();
		sta(city, "maxi/volontario", x, z, way, -1, 2, Abito.VOLONTARIO_COOPERATIVA, Gesto.INDICA);
		sta(city, "maxi/infermiere", x, z, way, 1, 1, Abito.INFERMIERE, Gesto.SCRIVE);
		for (int k = 0; k < 3; k++) {
			sta(city, "cerca/" + k, x, z, way, 1 - 2 * k, 5 + k % 2, null, k == 1 ? Gesto.TELEFONO : Gesto.GUARDA_OROLOGIO);
		}
		for (ServerPlayer p : city.players()) { // whoever can lend a hand is told, once
			if (Math.hypot(p.getX() - x, p.getZ() - z) < 6_000 && APPELLO.getOrDefault(p.getUUID(), Long.MIN_VALUE) != day && hour > m.ora() + 0.3) {
				APPELLO.put(p.getUUID(), day);
				PhoneService.notify(p, Component.literal("ASP di Trapani"), "asp", t("maxi.appello." + m.tipo().key(), m.feriti()));
			}
		}
	}

	/** Whether the plan for the great emergencies is on, at a hospital. */
	static Maxi attiva(String presidio, long day, double hour) {
		Maxi m = presidio.equals(Presidio.TRAPANI) ? Voce.maxi(day) : null;
		return m != null && m.attiva(hour) ? m : null;
	}

	/** How long one waits, in minutes, when the plan is on: whoever can wait, waits longer. Pure. */
	static int minuti(String presidio, long day, double hour, int code, int minutes) {
		return code >= 4 && attiva(presidio, day, hour) != null ? minutes * 2 + 10 : minutes;
	}

	/** One has told somebody where to look. @return how many of them today; three are enough for a thank-you */
	static int aiuta(ServerPlayer p, java.util.UUID who) {
		long day = Cure.giorno(p);
		String mine = p.getUUID() + "/";
		int had = 0;
		for (int k = 0; k < 3; k++) {
			had += AIUTATI.getOrDefault(mine + k, Long.MIN_VALUE) == day ? 1 : 0;
		}
		if (had >= 3 || AIUTATI.getOrDefault(mine + who, Long.MIN_VALUE) == day) {
			return had;
		}
		AIUTATI.put(mine + who, day);
		AIUTATI.put(mine + had, day);
		if (++had == 3) {
			FactionsFeature.setProfile(p, FactionsFeature.profile(p).withReputation(Profile.CITY, 2));
			PhoneService.notify(p, Component.literal("ASP di Trapani"), "asp", t("maxi.grazie"));
		}
		return had;
	}

	/** What the newspaper says of it, or null. Pure but for what has been obtained. */
	static String notizia(long day) {
		if (Voce.presidio(day - 1)) {
			return "presidio";
		}
		Maxi m = Voce.maxi(day - 1);
		return m != null ? "maxi." + m.tipo().key() : BANDO.noto() != null && BANDO.noto() == day ? "bando" : LETTERA.getOrDefault("gazzetta", Long.MIN_VALUE) == day ? "lettera" : null;
	}
}
