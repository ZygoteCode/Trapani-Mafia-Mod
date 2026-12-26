package it.trapanimafia.forze;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.Oggi;
import it.trapanimafia.core.TalkOfTheTown;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.forze.Residuato.Attesa;
import it.trapanimafia.forze.Residuato.Regole;
import it.trapanimafia.forze.Residuato.Varco;
import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.phone.Agenda;
import it.trapanimafia.phone.NewsDesk;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Abito;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Census;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.Programme;
import it.trapanimafia.sanita.Custodi;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.live.SetUps;
import it.trapanimafia.world.route.Closures;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * The Sunday a quarter leaves its homes (phase 28 [FA-35]; {@link Residuato} says when and where): the streets shut and the buses that go round, who lives there on the chairs before the nearest churches, somebody at every barrier; whoever plays
 * and is inside is asked out, and may take the water round to who waits. At three one goes home. Server thread.
 */
final class Sgombero implements DialogueOptions.Provider {
	private static final String K = "trapani_mafia.forze.residuato.";
	private static final int PAZIENZA = 500;
	private static final Oggi AVVISO = new Oggi("residuato_avviso"), CHIUSO = new Oggi("residuato_chiuso"), LONTANO = new Oggi("residuato_lontano"), APERTO = new Oggi("residuato_aperto"), ACQUA = new Oggi("residuato_acqua");

	private static long giorno = Long.MIN_VALUE;
	private static Residuato.Sgombero oggi;
	private static List<Varco> varchi = List.of();
	private static List<Attesa> attese = List.of();
	/** Who lives inside, and where each of them waits. */
	private static volatile Map<UUID, Integer> fuori = Map.of();
	private static Set<Long> strade = Set.of();
	private static final Map<UUID, Long> DENTRO = new HashMap<>();

	private Sgombero() {
	}

	static void clear() {
		giorno = Long.MIN_VALUE;
		oggi = null;
		varchi = List.of();
		attese = List.of();
		fuori = Map.of();
		strade = Set.of();
		DENTRO.clear();
	}

	/** Reads the day once. */
	private static synchronized Residuato.Sgombero leggi(long day) {
		if (giorno != day) {
			Residuato.Sgombero s = Sistema.EMERGENZE.acceso() ? Residuato.di(day) : null;
			CityRepository.Loaded city = CityRepository.get();
			Census census = ResidentsFeature.census();
			if (s != null && (city == null || census == null)) {
				return null;
			}
			giorno = day;
			oggi = s;
			varchi = s == null ? List.of() : Residuato.varchi(city, s);
			attese = s == null ? List.of() : Residuato.attese(city, s);
			strade = s == null ? Set.of() : Closures.intorno(city, s.x(), s.z(), Residuato.regole().raggio());
			fuori = s == null || attese.isEmpty() ? Map.of() : chiEsce(census, s, attese.size());
		}
		return oggi;
	}

	/** Everybody who lives inside, by household: a family waits together. Pure. */
	static Map<UUID, Integer> chiEsce(Census census, Residuato.Sgombero s, int places) {
		Map<UUID, Integer> out = new HashMap<>();
		for (Resident r : census.residents()) {
			if (r.alive && r.home() != null && s.dentro(r.home().doorX(), r.home().doorZ())) {
				out.put(r.id(), (int) Math.floorMod(CityHash.mix(r.home().household() * 31L + s.day()), (long) places));
			}
		}
		return Map.copyOf(out);
	}

	static void register() {
		DialogueOptions.register(new Sgombero());
		SetUps.register((long day) -> {
			CityRepository.Loaded city = CityRepository.get();
			Residuato.Sgombero s = Sistema.EMERGENZE.acceso() ? Residuato.di(day) : null;
			return s == null || city == null ? List.of() : Residuato.cose(city, s);
		});
		Programme.register((r, day, hour) -> {
			Regole q = Residuato.regole();
			Integer place = giorno == day && oggi != null ? fuori.get(r.id()) : null;
			if (place == null || place >= attese.size()) {
				return null;
			}
			long h = CityHash.mix(r.home().household() * 77L);
			double late = Math.floorMod(h, 50L) / 60.0;
			if (hour < q.esce() + late || hour >= q.riapre() + late * 0.6) {
				return null;
			}
			Attesa a = attese.get(place);
			long mine = CityHash.mix(r.id().getLeastSignificantBits() ^ (long) (hour / 1.5));
			return new Programme.Duty(Activity.PASSEGGIATA, a.x((int) Math.floorMod(mine, 11L) - 5, (int) Math.floorMod(mine >>> 9, 6L) + 1), a.z((int) Math.floorMod(mine, 11L) - 5, (int) Math.floorMod(mine >>> 9, 6L) + 1));
		});
		NewsDesk.addSpecial(day -> !Sistema.EMERGENZE.acceso() ? null : Residuato.di(day) != null ? "trapani_mafia.news.special.residuato_oggi" : Residuato.annunciato(day) != null ? "trapani_mafia.news.special.residuato" : Residuato.di(day - 1) != null ? "trapani_mafia.news.special.residuato_dopo" : null);
		TalkOfTheTown.register(day -> Sistema.EMERGENZE.acceso() && (Residuato.annunciato(day) != null || Residuato.di(day) != null) ? "forze_residuato" : null);
	}

	/** Every second. */
	static void tick(ServerLevel city, long day, double hour) {
		Residuato.Sgombero soon = Sistema.EMERGENZE.acceso() ? Residuato.annunciato(day) : null;
		if (soon != null && hour >= 17 && soon.day() - day == 3) {
			for (ServerPlayer p : city.players()) {
				if (AVVISO.getOrDefault(p.getUUID(), -1L) != day) {
					AVVISO.put(p.getUUID(), day);
					sms(p, "avviso", Agenda.data(soon.day()));
					Agenda.segna(p, soon.day(), Residuato.regole().chiude(), K + "agenda");
				}
			}
		}
		Residuato.Sgombero s = leggi(day);
		if (s == null) {
			Closures.passing("residuato", Set.of());
			return;
		}
		Regole r = Residuato.regole();
		boolean shut = Residuato.chiuso(hour);
		Closures.passing("residuato", shut ? strade : Set.of());
		for (ServerPlayer p : List.copyOf(city.players())) {
			giocatore(city, p, s, day, hour, shut);
		}
		if (hour >= r.esce() && hour < r.riapre() + 0.3) {
			for (int k = 0; k < varchi.size(); k++) {
				varco(city, k, varchi.get(k));
			}
			for (int k = 0; k < attese.size(); k++) {
				attesa(city, k, attese.get(k));
			}
		}
	}

	private static void sms(ServerPlayer p, String key, Object... args) {
		PhoneService.notify(p, Component.translatable("trapani_mafia.allerta.mittente"), "comune", Component.translatable(K + "sms." + key, args));
	}

	private static void giocatore(ServerLevel city, ServerPlayer p, Residuato.Sgombero s, long day, double hour, boolean shut) {
		Regole r = Residuato.regole();
		if (shut && CHIUSO.getOrDefault(p.getUUID(), -1L) != day) {
			CHIUSO.put(p.getUUID(), day);
			sms(p, "chiuso");
			if (Math.hypot(p.getX() - s.x(), p.getZ() - s.z()) < 900) {
				city.playSound(null, p.blockPosition().offset(40, 20, 40), ForzeSuoni.SIRENA, SoundSource.RECORDS, 0.8f, 1f);
			}
		}
		if (hour >= r.lontano() && shut && LONTANO.getOrDefault(p.getUUID(), -1L) != day) {
			LONTANO.put(p.getUUID(), day);
			city.playSound(null, p.blockPosition().offset(90, 0, 90), ForzeSuoni.LONTANO, SoundSource.AMBIENT, 1.2f, 1f);
		}
		if (hour >= r.riapre() && hour < 20 && APERTO.getOrDefault(p.getUUID(), -1L) != day) {
			APERTO.put(p.getUUID(), day);
			sms(p, "aperto");
		}
		boolean inside = shut && s.dentro(p.getX(), p.getZ()) && !p.isCreative() && !p.isSpectator() && Math.abs(p.getY() - CityTerrain.terrainY(p.getBlockX(), p.getBlockZ())) < 40;
		if (!inside) {
			DENTRO.remove(p.getUUID());
			return;
		}
		long now = city.getGameTime(), since = DENTRO.computeIfAbsent(p.getUUID(), k -> now);
		if ((now - since) / 20 % 6 == 0) {
			p.sendOverlayMessage(Component.translatable(K + "fuori").withStyle(ChatFormatting.YELLOW));
		}
		if (now - since > PAZIENZA) { // somebody comes and walks one out, to the nearest barrier
			DENTRO.remove(p.getUUID());
			Varco v = varchi.stream().min(java.util.Comparator.comparingDouble(q -> Math.hypot(q.x() - p.getX(), q.z() - p.getZ()))).orElse(null);
			if (v != null) {
				double x = v.x() + v.ux() * 5, z = v.z() + v.uz() * 5;
				if (p.getVehicle() != null) {
					p.stopRiding();
				}
				p.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 40, 0, true, false));
				p.teleportTo(city, x, CityTerrain.surfaceY(city, x, z), z, Set.of(), (float) Math.toDegrees(Math.atan2(-v.ux(), v.uz())), 0, false);
				p.sendSystemMessage(Component.translatable(K + "accompagnato").withStyle(ChatFormatting.GRAY));
			}
		}
	}

	/** Somebody at a barrier, when a player is near enough to see: one of the municipal police, or of the regiment, or a volunteer. */
	private static void varco(ServerLevel city, int k, Varco v) {
		if (city.players().stream().noneMatch(p -> Math.hypot(p.getX() - v.x(), p.getZ() - v.z()) < 46)) {
			return;
		}
		int x = (int) Math.floor(v.x() + v.ux() * 1.8 + v.uz() * 1.2), z = (int) Math.floor(v.z() + v.uz() * 1.8 - v.ux() * 1.2), way = Residuato.verso(v.ux(), v.uz());
		String key = "residuato/varco/" + k;
		double y = CityTerrain.streetStandY(x, z);
		switch (k % 3) {
			case 0 -> Custodi.tiene(city, key, 9_000, r -> r.profession() == Profession.VIGILE, x, y, z, way, Abito.VIGILE, null, null, Gesto.MANI_DIETRO);
			case 1 -> Custodi.tiene(city, key, 9_000, r -> r.profession() == Profession.MILITARE && r.identity().age() < 46, x, y, z, way, Abito.MIMETICA, Accessorio.BERRETTO_MIMETICO, null, Gesto.MANI_DIETRO);
			default -> Custodi.tiene(city, key, 3_000, Custodi.ADULTI, x, y, z, way, Abito.PROTEZIONE_CIVILE, Accessorio.CAPPELLINO_BLU, null, null);
		}
	}

	/** On the chairs before a church: the oldest of those who have come, and two at the table. */
	private static void attesa(ServerLevel city, int here, Attesa a) {
		if (city.players().stream().noneMatch(p -> Math.hypot(p.getX() - a.x(), p.getZ() - a.z()) < 60)) {
			return;
		}
		int y = CityTerrain.standY(a.x(), a.z());
		for (int k = 0; k < Residuato.SEDIE; k++) {
			int[] at = a.sedia(k);
			boolean old = k % 5 != 2;
			Custodi.tiene(city, "residuato/sedia/" + here + "/" + k, 2_000, r -> fuori.getOrDefault(r.id(), -1) == here && r.faction.isEmpty() && (old ? r.identity().age() >= 60 : r.identity().age() <= 14 && r.identity().age() >= 5), at[0], y, at[1], a.way(), null, null, null, k % 3 == 0 ? Gesto.CHIACCHIERA : null);
		}
		for (int k = 0; k < 2; k++) {
			Custodi.tiene(city, "residuato/tavolo/" + here + "/" + k, 4_000, Custodi.ADULTI, a.x(-k, 4), y, a.z(-k, 4), a.way() + 2 & 3, Abito.PROTEZIONE_CIVILE, null, null, null);
		}
	}

	// ------------------------------------------------------------------ talking

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		String key = Custodi.chiave(r.id());
		if (key != null && key.startsWith("residuato/")) {
			out.add(new DialogueOptions.Option("residuato_parla", Component.translatable(K + (key.startsWith("residuato/sedia") ? "chiedi.attesa" : "chiedi.quando")), 1));
			if (key.startsWith("residuato/tavolo/") && !InCorso.occupato(p) && ACQUA.getOrDefault(p.getUUID(), -1L) != CityCalendar.day(p.level().getServer().overworld().getOverworldClockTime())) {
				out.add(new DialogueOptions.Option("residuato_acqua", Component.translatable(K + "chiedi.acqua"), 0));
			}
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		String key = id.startsWith("residuato_") ? Custodi.chiave(r.id()) : null;
		if (key == null) {
			return null;
		}
		long day = CityCalendar.day(p.level().getServer().overworld().getOverworldClockTime()), who = CityHash.mix(r.id().getLeastSignificantBits() ^ day);
		if (id.equals("residuato_acqua")) {
			if (!InCorso.occupato(p) && key.startsWith("residuato/tavolo/")) {
				String here = "residuato/sedia/" + key.split("/")[2] + "/";
				Set<Integer> five = new HashSet<>();
				for (int k = 0; five.size() < 5; k++) {
					five.add((int) Math.floorMod(who + k * 3L, (long) Residuato.SEDIE));
				}
				ACQUA.put(p.getUUID(), day);
				InCorso.comincia(p, new Fuori.Acqua(p, five.stream().map(k -> here + k).toList()), (q, city, w, vote, points) -> ProtezioneCivile.aiutato(q, vote));
			}
			return new DialogueOptions.Reply(null, true);
		}
		boolean child = r.identity().age() < 15;
		return DialogueOptions.Reply.of(Spoken.key(K + (key.startsWith("residuato/sedia") ? child ? "bimbo." + Math.floorMod(who, 3L) : "attesa." + Math.floorMod(who, 7L) : "varco." + Math.floorMod(who, 4L))));
	}
}
