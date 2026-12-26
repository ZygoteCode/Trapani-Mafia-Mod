package it.trapanimafia.forze;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.CityWeather;
import it.trapanimafia.core.Oggi;
import it.trapanimafia.core.TalkOfTheTown;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.core.provincia.Allerte;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.forze.Acrobazia.Figura;
import it.trapanimafia.forze.VoliMilitari.Giornata;
import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.phone.Agenda;
import it.trapanimafia.phone.NewsDesk;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Abito;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.Programme;
import it.trapanimafia.sanita.Custodi;
import it.trapanimafia.usi.Usi;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.city.CityFeatures.Road;
import it.trapanimafia.world.city.Polyline2;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.live.OpenGround;
import it.trapanimafia.world.live.Pieces;
import it.trapanimafia.world.live.SetUps;
import it.trapanimafia.world.route.Closures;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * The day of the air (phase 28 [FA-38]): once in four years, an afternoon at the end of August, the seafront is shut and the seven of an invented team, the «Rondoni di Sale», draw over the sea for three minutes. Who draws them is the screen
 * ({@link Acrobazia}); here is the town that looks up: the people along the wall, the voice, the table of the paper aeroplanes. When it blows, or when there is an alert, it is put off, and that is all. Server thread; when and where are pure.
 */
public final class GiornataAria implements DialogueOptions.Provider {
	private static final String K = "trapani_mafia.forze.aria.";
	/** How many stand in front, and how far apart. */
	static final int DAVANTI = 16;
	private static final double PASSO = 5.4, PARAPETTO = 7.4;
	private static final Oggi AVVISO = new Oggi("aria_avviso"), CARTA = new Oggi("aria_carta");
	private static Set<Long> strada;
	private static List<int[]> posti;
	private static int detta = -1, applauso = -1;

	private GiornataAria() {
	}

	static void clear() {
		strada = null;
		posti = null;
		detta = applauso = -1;
	}

	private static Giornata g() {
		return VoliMilitari.regole().giornata();
	}

	/** Whether it is the day, whatever the weather. */
	public static boolean giorno(long day) {
		return CityCalendar.cycleDay(day) == g().giorno() && Math.floorMod(Math.floorDiv(day, (long) CityCalendar.CYCLE), (long) g().ogni()) == 0;
	}

	/** Whether they can fly: not in the maestrale, not with an alert for the rain. */
	public static boolean tempo(long day) {
		Allerte.Allerta a = Allerte.di(day);
		return CityWeather.of(day) != CityWeather.Wind.MAESTRALE && !(a.motivo() == Allerte.Motivo.PIOGGIA && a.almeno(Allerte.Livello.GIALLA));
	}

	public static boolean siFa(long day) {
		return Sistema.VOLI.acceso() && giorno(day) && tempo(day);
	}

	/** How many ticks have gone since the first figure began, at a moment of the clock of the town; less than nothing, or more than {@link Acrobazia#durata}, when nothing is in the sky. */
	public static double istante(double clock) {
		long day = (long) Math.floor((clock + 6000) / 24000);
		return siFa(day) ? clock - it.trapanimafia.world.live.mare.Navigazione.clock(day, g().comincia()) : -1;
	}

	/** A place seen by who stands there, {x, z}: so far to the right along the coast, so far out to sea. */
	public static double[] mondo(double u, double v) {
		double[] sea = g().mare();
		return new double[] {g().gente()[0] - sea[1] * u + sea[0] * v, g().gente()[1] + sea[0] * u + sea[1] * v};
	}

	/** The way of the plans in which the sea is. */
	static int verso() {
		return Residuato.verso(g().mare()[0], g().mare()[1]);
	}

	// ------------------------------------------------------------------ what is shut, what is put up

	/** The legs of the seafront that are shut. */
	static Set<Long> strada(CityRepository.Loaded city) {
		Set<Long> out = new HashSet<>();
		int[] at = g().gente();
		int r = (int) g().lungo() + 40;
		for (int k : city.index().roads(at[0] - r, at[1] - r, at[0] + r, at[1] + r)) {
			Road road = city.data().roads().get(k);
			if (road.name() < 0 || !g().via().equals(city.data().string(road.name()))) {
				continue;
			}
			Polyline2 l = road.line();
			for (int i = 1; i < l.size(); i++) {
				if (Math.hypot((l.x(i) + l.x(i - 1)) / 20.0 - at[0], (l.z(i) + l.z(i - 1)) / 20.0 - at[1]) < g().lungo()) {
					out.add(Closures.key(k, i));
				}
			}
		}
		return out;
	}

	/** Where those in front stand, along the wall: as near to their place as there is room. */
	static List<int[]> posti(CityRepository.Loaded city) {
		List<int[]> out = new ArrayList<>();
		for (int k = 0; k < DAVANTI; k++) {
			for (double v : new double[] {PARAPETTO, PARAPETTO + 1, PARAPETTO - 1, PARAPETTO + 2, PARAPETTO - 2}) {
				double[] at = mondo((k - (DAVANTI - 1) / 2.0) * PASSO, v);
				int x = (int) Math.floor(at[0]), z = (int) Math.floor(at[1]);
				if (OpenGround.free(city.data(), city.index(), x, z, OpenGround.Where.ANYWHERE)) {
					out.add(new int[] {x, z});
					break;
				}
			}
		}
		return List.copyOf(out);
	}

	private static SetUps.SetUp cosa(String id, String piece, double u, double v, int way) {
		double[] at = mondo(u, v);
		int x = (int) Math.floor(at[0]), z = (int) Math.floor(at[1]);
		return new SetUps.SetUp("aria/" + id, x, z, g().chiude() - 0.8, g().riapre(), () -> new Pieces().add(piece, x, CityTerrain.streetStandY(x, z), z, way).blocks()).vicino(4);
	}

	static List<SetUps.SetUp> cose(CityRepository.Loaded city) {
		int sea = verso(), town = sea + 2 & 3;
		List<SetUps.SetUp> out = new ArrayList<>(List.of(cosa("banco", "banco_aria", -14, -1, sea), cosa("aeroplanini", "tavolo_aeroplanini", -4, -1, sea), cosa("bandi", "banco_bandi", 8, -1, sea), cosa("cassa/a", "cassa_palco", -30, 1, town), cosa("cassa/b", "cassa_palco", 30, 1, town)));
		Set<String> once = new HashSet<>();
		int n = 0;
		for (Residuato.Varco w : Residuato.varchi(city, g().gente()[0], g().gente()[1], g().lungo(), r -> r.name() >= 0 && g().via().equals(city.data().string(r.name())))) {
			int many = Math.max(1, (int) Math.round(w.half())), way = Residuato.verso(w.ux(), w.uz());
			for (int k = 0; k < many; k++) {
				double across = (k - (many - 1) / 2.0) * 2;
				int x = (int) Math.floor(w.x() - w.uz() * across), z = (int) Math.floor(w.z() + w.ux() * across);
				if (once.add(x + "," + z)) {
					out.add(new SetUps.SetUp("aria/transenna/" + n++, x, z, g().chiude(), g().riapre(), () -> new Pieces().add("transenna", x, CityTerrain.streetStandY(x, z), z, way).blocks()).vicino(1));
				}
			}
		}
		return out;
	}

	static void register() {
		DialogueOptions.register(new GiornataAria());
		SetUps.register((long day) -> {
			CityRepository.Loaded city = CityRepository.get();
			return siFa(day) && city != null ? cose(city) : List.of();
		});
		Programme.register((r, day, hour) -> {
			if (hour < g().chiude() || hour >= g().riapre() || r.identity().age() < 5 || !siFa(day)) {
				return null;
			}
			long h = CityHash.mix(r.id().getLeastSignificantBits() ^ day * 0x4E6A7BL);
			if (Math.floorMod(h, 9L) != 0 || hour < g().chiude() + Math.floorMod(h >>> 30, 60L) / 60.0 || hour > g().riapre() - Math.floorMod(h >>> 36, 40L) / 60.0) {
				return null;
			}
			double[] at = mondo(Math.floorMod(h >>> 8, 230L) - 115, PARAPETTO - Math.floorMod(h >>> 20, 5L));
			return new Programme.Duty(Activity.PASSEGGIATA, (int) Math.floor(at[0]), (int) Math.floor(at[1]));
		});
		NewsDesk.addSpecial(day -> !Sistema.VOLI.acceso() ? null : giorno(day) ? "trapani_mafia.news.special." + (tempo(day) ? "aria_oggi" : "aria_vento") : giorno(day + 2) || giorno(day + 1) ? "trapani_mafia.news.special.aria"
				: giorno(day - 1) && tempo(day - 1) ? "trapani_mafia.news.special.aria_dopo" : VoliMilitari.esercitazione(day) && !VoliMilitari.silenzio(day) ? "trapani_mafia.news.special.voli_esercitazione" : null);
		TalkOfTheTown.register(day -> !Sistema.VOLI.acceso() ? null : giorno(day) || giorno(day - 1) || giorno(day + 1) ? "forze_aria" : VoliMilitari.esercitazione(day) ? "forze_voli" : null);
		Usi.on((p, city, pos, state) -> {
			p.sendSystemMessage(Component.translatable(K + "banco").withStyle(ChatFormatting.GRAY));
			return true;
		}, "banco_aria");
		Usi.on((p, city, pos, state) -> {
			long day = CityCalendar.day(city.getOverworldClockTime());
			if (CARTA.getOrDefault(p.getUUID(), -1L) == day) {
				p.sendOverlayMessage(Component.translatable(K + "carta.finita"));
				return true;
			}
			CARTA.put(p.getUUID(), day);
			ItemStack made = new ItemStack(BuiltInRegistries.ITEM.getValue(TrapaniIds.id("aeroplanino_carta")), 3);
			if (!p.getInventory().add(made)) {
				p.drop(made, false, net.minecraft.util.Prediction.SERVER_ONLY);
			}
			p.sendSystemMessage(Component.translatable(K + "carta").withStyle(ChatFormatting.GRAY));
			return true;
		}, "tavolo_aeroplanini");
	}

	// ------------------------------------------------------------------ the afternoon

	/** Every second. */
	static void tick(ServerLevel city, long day, double hour) {
		Giornata g = g();
		if (Sistema.VOLI.acceso() && giorno(day + 1) && hour >= 18) {
			for (ServerPlayer p : city.players()) {
				if (AVVISO.getOrDefault(p.getUUID(), -1L) != day) {
					AVVISO.put(p.getUUID(), day);
					PhoneService.notify(p, Component.translatable("trapani_mafia.allerta.mittente"), "comune", Component.translatable(K + "sms"));
					Agenda.segna(p, day + 1, g.comincia(), K + "agenda");
				}
			}
		}
		CityRepository.Loaded data = CityRepository.get();
		if (data == null || !siFa(day) || hour < g.chiude() - 1 || hour > g.riapre() + 0.5) {
			if (strada != null) {
				Closures.passing("giornata_aria", Set.of());
				strada = null;
			}
			return;
		}
		boolean shut = hour >= g.chiude() && hour < g.riapre();
		if (strada == null) {
			strada = strada(data);
			posti = posti(data);
		}
		Closures.passing("giornata_aria", shut ? strada : Set.of());
		if (!shut || city.players().stream().noneMatch(p -> Math.hypot(p.getX() - g.gente()[0], p.getZ() - g.gente()[1]) < 200)) {
			return;
		}
		double t = istante(city.getOverworldClockTime());
		Figura now = Acrobazia.figura(t);
		int last = -1;
		for (Figura f : Figura.values()) {
			last = t >= f.da() + f.ticks ? f.ordinal() : last;
		}
		if (t < 0) {
			detta = applauso = -1;
		}
		if (now != null && now.ordinal() != detta) {
			detta = now.ordinal();
			for (ServerPlayer p : city.players()) {
				if (Math.hypot(p.getX() - g.gente()[0], p.getZ() - g.gente()[1]) < 260) {
					p.sendSystemMessage(Component.translatable(K + "voce." + detta).withStyle(ChatFormatting.GOLD));
				}
			}
		}
		if (last > applauso && t < Acrobazia.durata() + 200) {
			applauso = last;
			double[] at = mondo(0, PARAPETTO);
			city.playSound(null, at[0], CityTerrain.streetStandY((int) at[0], (int) at[1]) + 1, at[1], ForzeSuoni.APPLAUSI, SoundSource.NEUTRAL, 1.8f, 1f);
		}
		boolean clap = now == null && t > 0 && last >= 0;
		for (int k = 0; k < posti.size(); k++) {
			int[] at = posti.get(k);
			int kind = k;
			Custodi.tiene(city, "aria/pubblico/" + k, 4_000, r -> r.faction.isEmpty() && (kind % 5 == 3 ? r.identity().age() >= 5 && r.identity().age() <= 12 : r.identity().age() >= 18 && r.identity().age() <= 84), at[0], CityTerrain.standY(at[0], at[1]), at[1], verso(), null, null,
					null, clap ? Gesto.APPLAUDE : now == null ? k % 3 == 0 ? Gesto.CHIACCHIERA : null : k % 4 == 0 ? Gesto.INDICA : k % 4 == 2 ? Gesto.FOTOGRAFA : null);
		}
		banco(city, "aria/banco", -14, Abito.TUTA_VOLO, r -> r.identity().age() >= 24 && r.identity().age() <= 48 && r.faction.isEmpty());
		banco(city, "aria/carta", -4, null, Custodi.ADULTI);
		banco(city, "aria/bandi", 8, Abito.SERVIZIO_CIVILE, r -> r.identity().age() >= 18 && r.identity().age() <= 28 && r.faction.isEmpty());
	}

	private static void banco(ServerLevel city, String key, double u, Abito dress, java.util.function.Predicate<Resident> fit) {
		net.minecraft.core.BlockPos table = SetUps.dove("aria/" + (key.endsWith("banco") ? "banco" : key.endsWith("carta") ? "aeroplanini" : "bandi"));
		if (table != null) { // on the side of the town, with the sea before them
			int way = verso(), dx = way == 1 ? -1 : way == 3 ? 1 : 0, dz = way == 0 ? 1 : way == 2 ? -1 : 0;
			Custodi.tiene(city, key, 9_000, fit, table.getX() + dx, table.getY(), table.getZ() + dz, way, dress, null, key.endsWith("carta") ? Accessorio.TACCUINO : null, null);
		}
	}

	// ------------------------------------------------------------------ talking

	/** Whether somebody lives where the jets take off. */
	static boolean sottoRotta(Resident r) {
		var gate = it.trapanimafia.world.city.ZoneMilitari.di("birgi").varco();
		return r.home() != null && Math.hypot(r.home().doorX() - gate[0], r.home().doorZ() - gate[1]) < 5_500;
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		if (!Sistema.VOLI.acceso()) {
			return;
		}
		String key = Custodi.chiave(r.id());
		if (key != null && key.startsWith("aria/")) {
			out.add(new DialogueOptions.Option("aria_parla", Component.translatable(K + "chiedi." + (key.startsWith("aria/pubblico") ? "pubblico" : key.equals("aria/banco") ? "pilota" : "banco")), 1));
		} else if (sottoRotta(r) && r.identity().age() >= 8) {
			out.add(new DialogueOptions.Option("aria_rotta", Component.translatable(K + "chiedi.rotta"), 5));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		if (!id.startsWith("aria_")) {
			return null;
		}
		long who = CityHash.mix(r.id().getLeastSignificantBits() ^ p.level().getGameTime() / 1_200);
		String key = Custodi.chiave(r.id());
		String line = id.equals("aria_rotta") ? "rotta." + Math.floorMod(who, 7L) : key == null ? null : key.startsWith("aria/pubblico") ? (r.identity().age() < 15 ? "bimbo." + Math.floorMod(who, 3L) : "pubblico." + Math.floorMod(who, 6L))
				: key.equals("aria/banco") ? "pilota." + Math.floorMod(who, 5L) : key.equals("aria/carta") ? "maestro." + Math.floorMod(who, 3L) : "civile." + Math.floorMod(who, 2L);
		return line == null ? null : DialogueOptions.Reply.of(Spoken.key(K + line));
	}
}
