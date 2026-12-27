package it.trapanimafia.quotidiano.giochi;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.Scelte;
import it.trapanimafia.events.TeleDrepano;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.provincia.giornate.Giornate;
import it.trapanimafia.provincia.giornate.Momento;
import it.trapanimafia.quotidiano.Corpo;
import it.trapanimafia.quotidiano.Vita;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.vehicles.Soste;
import it.trapanimafia.vehicles.VehicleEntity;
import it.trapanimafia.vehicles.VehicleType;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * What one meets in the street and has only to answer (phase 32): the reporter of Tele Drepano with the question of the day [AD-67], that goes on air the same evening; the cars of another time and their owners [AD-76]; the four pensioners at
 * the barrier of the building site [NC3-128].
 */
final class InStrada {
	/** How many questions there are, and the answers to each. */
	static final int DOMANDE = 8, RISPOSTE = 3;
	/** The hour of the news. */
	private static final double TG = 19.5;

	/** What somebody has said, waiting for the evening. */
	private record Detto(long giorno, int domanda, int risposta) {
	}

	private static final Map<UUID, Detto> DETTI = new HashMap<>();
	/** The last interview gone on air: its day and which it was, for whoever watches. */
	private static volatile long onda = -1;
	private static volatile int quale;
	/** Who is at the barrier with the others, until when. */
	private static final Map<UUID, Long> GUARDANO = new HashMap<>();

	private InStrada() {
	}

	static void register() {
		TeleDrepano.SPOT.add(day -> day == onda ? "trapani_mafia.giochi.intervista.tv." + quale : null);
		Soste.register(InStrada::auto);
	}

	/** The question of a day. Pure. */
	static int domanda(long day) {
		return (int) Math.floorMod(it.trapanimafia.world.gen.CityHash.mix(day * 577), (long) DOMANDE);
	}

	static void intervista(ServerPlayer p, Momento m) {
		long day = Vita.giorno(p);
		String k = "trapani_mafia.giochi.intervista.";
		if (DETTI.containsKey(p.getUUID()) && DETTI.get(p.getUUID()).giorno == day) {
			Vita.sotto(p, ChatFormatting.GRAY, "giochi.intervista.gia");
			return;
		}
		int q = domanda(day);
		List<Scelte.Opzione> options = new ArrayList<>();
		for (int a = 0; a < RISPOSTE; a++) {
			int answer = a;
			options.add(new Scelte.Opzione(Component.translatable(k + q + "." + a), who -> {
				DETTI.put(who.getUUID(), new Detto(day, q, answer));
				Corpo.fa(who, Gesto.CHIACCHIERA);
				Vita.scrive(who, ChatFormatting.AQUA, "giochi.intervista.registrata");
				Giornate.compiuta(who, m.id(), day);
			}));
		}
		Scelte.chiedi(p, Component.translatable(m.chiave("nome")), Component.translatable(k + q), options);
	}

	/** At half past seven, on air: whoever has spoken is told, and whoever saw them has something to say. */
	static void secondo(ServerLevel city, long day, double hour) {
		for (Map.Entry<UUID, Detto> e : Map.copyOf(DETTI).entrySet()) {
			Detto d = e.getValue();
			if (d.giorno < day) {
				DETTI.remove(e.getKey());
			} else if (hour >= TG && onda != day && city.getServer().getPlayerList().getPlayer(e.getKey()) instanceof ServerPlayer p) {
				onda = day;
				quale = d.domanda;
				PhoneService.notify(p, Component.translatable("trapani_mafia.giochi.intervista.canale"), "tele", Component.translatable("trapani_mafia.giochi.intervista.in_onda." + d.risposta));
				List<CittadinoEntity> near = city.getEntitiesOfClass(CittadinoEntity.class, p.getBoundingBox().inflate(9, 3, 9), c -> c.resident() != null && c.resident().identity().age() > 15);
				if (!near.isEmpty()) {
					Vita.dice(near.getFirst(), "giochi.intervista.visto." + p.getRandom().nextInt(3));
				}
			}
		}
		for (Map.Entry<UUID, Long> e : Map.copyOf(GUARDANO).entrySet()) {
			if (city.getPlayerByUUID(e.getKey()) instanceof ServerPlayer p && city.getGameTime() < e.getValue() && p.getDeltaMovement().horizontalDistanceSqr() < 0.004) {
				Corpo.tiene(p, Gesto.MANI_DIETRO);
			} else {
				GUARDANO.remove(e.getKey());
				if (city.getPlayerByUUID(e.getKey()) instanceof ServerPlayer p) {
					Corpo.tiene(p, null);
				}
			}
		}
	}

	// ------------------------------------------------------------------ the cars of another time

	private static final int[] TINTE = {0xB23A32, 0xE6DCC0, 0x2F6B7E, 0x3E6B4A, 0xD9A441};

	/** Five of them in a row on the day of the rally, before who looks at the scene. */
	static List<Soste.Sosta> auto(long day) {
		Momento m = Momento.di("raduno_epoca");
		if (m == null || m.posto() == null || !m.on(day)) {
			return List.of();
		}
		List<Soste.Sosta> out = new ArrayList<>();
		VehicleType[] kinds = {VehicleType.UTILITARIA, VehicleType.UTILITARIA, VehicleType.MOTOCARRO, VehicleType.UTILITARIA, VehicleType.MOTORINO};
		for (int k = 0; k < kinds.length; k++) {
			double[] at = m.posto().punto(-8 + 3.4 * k, -1.5);
			out.add(new Soste.Sosta(kinds[k], TINTE[k], at[0], at[1], m.posto().way() * 90f - 180f + 12 * (k % 2 == 0 ? 1 : -1), false, VehicleEntity.IN_MOSTRA, m.dalle() - 0.3, m.alle() + 0.3));
		}
		return out;
	}

	static void epoca(ServerPlayer p, Momento m) {
		String k = "trapani_mafia.giochi.epoca.";
		List<Scelte.Opzione> options = new ArrayList<>();
		for (int a = 0; a < 4; a++) {
			int choice = a;
			options.add(new Scelte.Opzione(Component.translatable(k + a), who -> {
				Vita.scrive(who, ChatFormatting.AQUA, "giochi.epoca.voto." + choice);
				Giornate.compiuta(who, m.id(), Vita.giorno(who));
			}));
		}
		Scelte.chiedi(p, Component.translatable(m.chiave("nome")), Component.translatable(k + "quale"), options);
	}

	// ------------------------------------------------------------------ at the barrier

	static void cantiere(ServerPlayer p, Momento m) {
		String k = "trapani_mafia.giochi.cantiere.";
		int q = p.getRandom().nextInt(4);
		List<Scelte.Opzione> options = new ArrayList<>();
		for (int a = 0; a < 3; a++) {
			boolean good = a == Math.floorMod(q * 2 + 1, 3);
			options.add(new Scelte.Opzione(Component.translatable(k + q + "." + a), who -> {
				ServerLevel city = (ServerLevel) who.level();
				List<CittadinoEntity> here = Giornate.chi(city, m);
				if (!here.isEmpty()) {
					CittadinoEntity e = here.get(who.getRandom().nextInt(here.size()));
					Vita.dice(e, "giochi.cantiere." + (good ? "si." : "no.") + who.getRandom().nextInt(2));
					e.gesture(good ? Gesto.APPLAUDE : Gesto.NZU);
					Vita.affetto(who, e.resident(), good ? 2 : 1);
				}
				GUARDANO.put(who.getUUID(), city.getGameTime() + 600);
				Giornate.compiuta(who, m.id(), Vita.giorno(who));
			}));
		}
		Scelte.chiedi(p, Component.translatable(m.chiave("nome")), Component.translatable(k + q), options);
	}

	static void clear() {
		DETTI.clear();
		GUARDANO.clear();
		onda = -1;
	}

	/** For the pages that say what is on: whether something of the street goes on air at an hour. */
	static boolean inOnda(long day, double hour) {
		return day == onda && hour >= TG && hour < TG + 0.5 && CityCalendar.weekday(day) < 7;
	}
}
