package it.trapanimafia.sanita;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.mojang.serialization.Codec;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.DelMondo;
import it.trapanimafia.core.Oggi;
import it.trapanimafia.core.Scelte;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.economy.Money;
import it.trapanimafia.factions.FactionsFeature;
import it.trapanimafia.factions.Profile;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.residents.model.Abito;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.Paesani;
import it.trapanimafia.sanita.Libretto.Vento;
import it.trapanimafia.vehicles.Autoscuola;
import it.trapanimafia.vehicles.Soste;
import it.trapanimafia.vehicles.VehicleEntity;
import it.trapanimafia.vehicles.VehicleType;
import it.trapanimafia.vehicles.VehiclesFeature;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.live.Pieces;
import it.trapanimafia.world.live.SetUps;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * «Vento Amico» (phase 27 [OS-38]): volunteers who take to the hospital, and home again, whoever has nobody to do it. An invented association with a cabin near the hospital, a white van with a green band, a box for the offerings. One
 * asks to join, answers three questions of good sense, and does a shift: three people to fetch and to take, going gently. There is no pay: there are people who say good morning. Server thread.
 */
final class VentoAmico {
	private static final String K = "trapani_mafia.vento.";
	/** What has been put in the box, in cents, since the last van was bought; how many times it has been full. */
	private static final DelMondo<Long> CASSA = new DelMondo<>("sanita_vento_cassa", Codec.LONG, 0L);
	private static final Oggi FATTO = new Oggi("vento_turno"), OFFERTO = new Oggi("vento_offerta");
	/** The right answers to the questions of the course. */
	private static final int[] GIUSTE = {1, 2, 0};

	/** Somebody on a shift. */
	static final class Turno {
		final UUID mezzo;
		final List<Resident> chi;
		int k, scosse, portati;
		boolean rientro;
		long prossimo;

		Turno(UUID van, List<Resident> who, long next) {
			mezzo = van;
			chi = who;
			prossimo = next;
		}
	}

	private static final Map<UUID, Turno> TURNI = new HashMap<>();

	private VentoAmico() {
	}

	static void clear() {
		TURNI.clear();
	}

	private static JsonObject dati() {
		return Territorio.di("vento");
	}

	static String nome() {
		return dati().get("nome").getAsString();
	}

	static int[] porta() {
		return new int[] {dati().get("x").getAsInt(), dati().get("z").getAsInt()};
	}

	private static int way() {
		return dati().get("way").getAsInt();
	}

	private static double[] sosta() {
		JsonArray a = dati().getAsJsonArray("sosta");
		return new double[] {a.get(0).getAsDouble(), a.get(1).getAsDouble(), a.get(2).getAsDouble()};
	}

	private static Component t(String key, Object... args) {
		return Component.translatable(K + key, args);
	}

	static boolean aperta(double hour) {
		return hour >= dati().getAsJsonArray("ore").get(0).getAsDouble() && hour < dati().getAsJsonArray("ore").get(1).getAsDouble();
	}

	// ------------------------------------------------------------------ the seat

	static List<SetUps.SetUp> sede(long day) {
		int[] at = porta();
		int[] box = Cabina118.punto(at[0], at[1], way(), 0, -1);
		return List.of(new SetUps.SetUp("118/vento", at[0], at[1], 0, 24, () -> Cabina118.blocchi(at[0], at[1], way(), Cabina118.Casa.VENTO)),
				SetUps.SetUp.loose("118/vento/cassetta", box[0], box[1], 0, 24, () -> new Pieces().add("cassetta_pulmino", box[0], CityTerrain.standY(box[0], box[1]), box[1], way()).blocks()));
	}

	/** Their van waits by the kerb, unless somebody is out with it. */
	static List<Soste.Sosta> parcheggio(long day) {
		double[] s = sosta();
		return TURNI.isEmpty() ? List.of(new Soste.Sosta(VehicleType.AMBULANZA, 2, s[0], s[1], (float) s[2], false, "", 0, 24)) : List.of();
	}

	/** Every two seconds: who is at the desk, who waits outside for a turn. */
	static void presenza(ServerLevel city, double hour) {
		if (!aperta(hour)) {
			return;
		}
		int[] at = porta(), desk = Cabina118.punto(at[0], at[1], way(), 3, 2), out = Cabina118.punto(at[0], at[1], way(), 4, -2);
		double y = CityTerrain.standY(at[0], at[1]);
		Custodi.tiene(city, "vento/sede", 4_000, r -> Custodi.ADULTI.test(r) && r.identity().age() >= 40, desk[0], y, desk[1], way() + 1 & 3, Abito.VOLONTARIO_COOPERATIVA, null, null, Gesto.SCRIVE);
		if (hour < 12) {
			Custodi.tiene(city, "vento/fuori", 4_000, r -> Custodi.ADULTI.test(r) && r.identity().age() < 45, out[0], CityTerrain.standY(out[0], out[1]), out[1], way(), Abito.VOLONTARIO_COOPERATIVA, null, null, Gesto.CHIACCHIERA);
		}
	}

	// ------------------------------------------------------------------ joining, giving

	/** The questions, one after the other: a wrong answer, and one comes back tomorrow. */
	static void corso(ServerPlayer p) {
		Vento v = Cure.di(p).vento();
		long day = Cure.giorno(p);
		if (!v.iscritto()) {
			v = new Vento(0, -1, 0, 0);
			Cure.metti(p, Cure.di(p).conVento(v));
		}
		if (v.pronto() || v.ultima() == day) {
			return;
		}
		int k = Math.min(v.lezioni(), GIUSTE.length - 1);
		List<Scelte.Opzione> out = new ArrayList<>();
		for (int a = 0; a < 3; a++) {
			int answer = a;
			out.add(new Scelte.Opzione(t("domanda." + k + "." + a), q -> {
				Vento now = Cure.di(q).vento();
				if (now.lezioni() != k) {
					return;
				}
				boolean right = GIUSTE[k] == answer;
				Vento next = new Vento(now.lezioni() + (right ? 1 : 0), right ? -1 : Cure.giorno(q), now.turni(), now.persone());
				Cure.metti(q, Cure.di(q).conVento(next));
				q.sendSystemMessage(t(right ? "giusta." + k : "sbagliata").copy().withStyle(right ? ChatFormatting.GREEN : ChatFormatting.YELLOW));
				if (next.pronto()) {
					q.sendSystemMessage(t("pronto").copy().withStyle(ChatFormatting.GOLD));
				} else if (right) {
					corso(q);
				}
			}));
		}
		Scelte.chiedi(p, t("corso", k + 1, GIUSTE.length), t("domanda." + k), out);
	}

	static int domande() {
		return GIUSTE.length;
	}

	static long cassa(net.minecraft.server.MinecraftServer server) {
		return CASSA.di(server);
	}

	static long meta() {
		return dati().get("meta").getAsLong();
	}

	/** What the town puts in by itself on a day, in cents. */
	static long alGiorno(long day) {
		return 1_500 + 100 * Math.floorMod(CityHash.mix(day * 11L), 26L);
	}

	/** Something in the box. @return whether one had it */
	static boolean offre(ServerPlayer p, long cents) {
		if (!EconomyService.pay(p, cents, "trapani_mafia.ledger.offerta_vento", nome())) {
			return false;
		}
		var server = p.level().getServer();
		aggiunge(server, cents);
		long day = Cure.giorno(p);
		if (OFFERTO.getOrDefault(p.getUUID(), Long.MIN_VALUE) != day) {
			OFFERTO.put(p.getUUID(), day);
			FactionsFeature.setProfile(p, FactionsFeature.profile(p).withReputation(Profile.CITY, 1));
		}
		return true;
	}

	private static void aggiunge(net.minecraft.server.MinecraftServer server, long cents) {
		long now = CASSA.di(server) + cents;
		if (now >= meta()) {
			now -= meta();
			server.getPlayerList().getPlayers().forEach(q -> PhoneService.notify(q, Component.literal(nome()), "comune", t("cassa.piena", Money.format(meta()))));
		}
		CASSA.salva(server, now);
	}

	private static final Oggi CONTATA = new Oggi("vento_cassa_giorno");

	// ------------------------------------------------------------------ the shift

	static boolean inTurno(ServerPlayer p) {
		return TURNI.containsKey(p.getUUID());
	}

	/** Why one cannot begin now, as the end of a key; null when one can. */
	static String perche(ServerPlayer p) {
		long day = Cure.giorno(p);
		double hour = Cure.ora(p);
		return !Cure.di(p).vento().pronto() ? "corso" : inTurno(p) ? "in_corso" : FATTO.getOrDefault(p.getUUID(), Long.MIN_VALUE) == day ? "gia" : hour < Territorio.numero("vento", "dalle") || hour >= Territorio.numero("vento", "fino") ? "ora"
				: !Autoscuola.licensed(p, VehicleType.UTILITARIA) ? "patente" : !TURNI.isEmpty() ? "fuori" : null;
	}

	/** Who needs a lift today: who has a treatment this morning first, then the old who have a visit. */
	private static List<Resident> chi(long day, double hour, UUID who) {
		int many = (int) Territorio.numero("vento", "viaggi");
		int[] at = porta();
		double reach = Territorio.numero("vento", "attorno");
		List<Resident> out = new ArrayList<>();
		if (hour < 8.5) {
			for (Resident r : Poltrone.oggi(Presidio.di(Presidio.TRAPANI), day)) {
				if (out.size() < many - 1 && Math.hypot(r.home().doorX() - at[0], r.home().doorZ() - at[1]) < reach * 1.5) {
					out.add(r);
				}
			}
		}
		Paesani.neighbours(at[0], at[1], reach, r -> r.alive && r.identity().age() >= 66 && !out.contains(r) && Ricoveri.di(r.id()) == null && Math.hypot(r.home().doorX() - at[0], r.home().doorZ() - at[1]) > 160, 120).stream()
				.sorted(Comparator.comparingLong(r -> CityHash.mix(r.id().getLeastSignificantBits() ^ day * 53L ^ who.hashCode()))).limit(many - out.size()).forEach(out::add);
		return out;
	}

	static void inizia(ServerPlayer p, ServerLevel city) {
		String why = perche(p);
		if (why != null) {
			p.sendSystemMessage(t("no." + why).copy().withStyle(ChatFormatting.GRAY));
			return;
		}
		List<Resident> who = chi(Cure.giorno(p), Cure.ora(p), p.getUUID());
		double[] s = sosta();
		VehicleEntity van = who.isEmpty() ? null : Soste.prendi(VehicleType.AMBULANZA, s[0], s[1]);
		if (van == null && !who.isEmpty()) {
			van = VehiclesFeature.type(VehicleType.AMBULANZA).create(city, EntitySpawnReason.EVENT);
			if (van != null) {
				van.snapTo(s[0], CityTerrain.surfaceY(city, s[0], s[1]), s[1], (float) s[2], 0f);
				van.setYBodyRot((float) s[2]);
				van.setYHeadRot((float) s[2]);
				van.setColor(2);
				van = city.addFreshEntity(van) ? van : null;
			}
		}
		if (van == null) {
			p.sendSystemMessage(t("no.mezzo").copy().withStyle(ChatFormatting.GRAY));
			return;
		}
		van.setParked(false);
		VehiclesFeature.affida(van, p.getUUID());
		FATTO.put(p.getUUID(), Cure.giorno(p));
		TURNI.put(p.getUUID(), new Turno(van.getUUID(), who, city.getGameTime() + 60));
		p.sendSystemMessage(t("inizio", who.size()).copy().withStyle(ChatFormatting.AQUA));
	}

	/** Every half a second. */
	static void tick(ServerLevel city) {
		long now = city.getGameTime();
		for (Iterator<Map.Entry<UUID, Turno>> i = Map.copyOf(TURNI).entrySet().iterator(); i.hasNext(); ) {
			Map.Entry<UUID, Turno> e = i.next();
			Turno s = e.getValue();
			ServerPlayer p = city.getServer().getPlayerList().getPlayer(e.getKey());
			VehicleEntity van = city.getEntity(s.mezzo) instanceof VehicleEntity v ? v : null;
			if (p == null || p.level() != city) {
				finisce(city, p, e.getKey(), s, "");
				continue;
			}
			if (van != null && van.brokenDown()) {
				finisce(city, p, e.getKey(), s, "guasto");
				continue;
			}
			if (s.rientro) {
				double[] home = sosta();
				if (van != null && Math.hypot(van.getX() - home[0], van.getZ() - home[1]) < 18 && van.passo() < 0.05) {
					finisce(city, p, e.getKey(), s, "fine");
				}
			} else if (Passaggio.di(p.getUUID()) == null && now >= s.prossimo) {
				prossimo(p, s);
			}
		}
		if (now % 200 < 10) {
			long day = CityCalendar.day(city.getServer().overworld().getOverworldClockTime());
			if (CONTATA.getOrDefault("cassa", Long.MIN_VALUE) < day) { // the coins of who goes by
				CONTATA.put("cassa", day);
				aggiunge(city.getServer(), alGiorno(day));
			}
		}
	}

	/** The next one: from home to the hospital, or, every other time, from the hospital home. */
	private static void prossimo(ServerPlayer p, Turno s) {
		if (s.k >= s.chi.size()) {
			s.rientro = true;
			double[] home = sosta();
			Passaggio.meta(p, new int[] {(int) home[0], (int) home[1]}, "meta.sede");
			p.sendSystemMessage(t("rientro").copy().withStyle(ChatFormatting.GRAY));
			return;
		}
		Resident r = s.chi.get(s.k++);
		boolean there = s.k % 2 == 1;
		int[] door = {r.home().doorX(), r.home().doorZ()}, hospital = Presidio.di(Presidio.TRAPANI).ingresso();
		int[] gate = {hospital[0], hospital[1]};
		PhoneService.notify(p, Component.literal(nome()), "comune", t(there ? "chiama.andata" : "chiama.ritorno", r.fullName(), r.home().street(), r.home().number()));
		Passaggio.comincia(p, r, there ? door : gate, there ? gate : door, there, s.mezzo, (q, jolts) -> {
			Turno now = TURNI.get(q.getUUID());
			if (now == null) {
				return;
			}
			now.prossimo = q.level().getGameTime() + 120;
			if (jolts >= 0) {
				now.portati++;
				now.scosse += jolts;
				PhoneService.addContact(q, r.id().toString(), r.fullName(), r.profession().key());
			}
		});
	}

	static void smette(ServerPlayer p, ServerLevel city) {
		Turno s = TURNI.get(p.getUUID());
		if (s != null) {
			finisce(city, p, p.getUUID(), s, "fine");
		}
	}

	private static void finisce(ServerLevel city, ServerPlayer p, UUID who, Turno s, String how) {
		TURNI.remove(who);
		Passaggio.annulla(city, who);
		VehiclesFeature.ritira(s.mezzo);
		if (p == null || how.isEmpty()) {
			return;
		}
		Passaggio.meta(p, new int[] {0, 0}, "");
		Vento v = Cure.di(p).vento(), next = new Vento(v.lezioni(), v.ultima(), v.turni() + (s.portati > 0 ? 1 : 0), v.persone() + s.portati);
		Cure.metti(p, Cure.di(p).conVento(next));
		p.sendSystemMessage(t("fine." + (s.portati == 0 ? "niente" : s.scosse <= 2 ? "bene" : "scosso"), s.portati).copy().withStyle(ChatFormatting.GREEN));
		if (s.portati > 0) {
			FactionsFeature.setProfile(p, FactionsFeature.profile(p).withReputation(Profile.CITY, 2));
			JsonArray thanks = dati().getAsJsonArray("turni_grazie");
			for (int k = 0; k < thanks.size(); k++) {
				if (thanks.get(k).getAsInt() == next.turni()) {
					PhoneService.notify(p, Component.literal(nome()), "comune", t("grazie." + k));
				}
			}
		}
	}
}
