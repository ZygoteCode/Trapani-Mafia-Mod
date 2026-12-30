package it.trapanimafia.quotidiano.mare;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.core.Scelte;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.events.Regata;
import it.trapanimafia.events.regata.Corsa;
import it.trapanimafia.events.regata.GozzoRegataEntity;
import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.quotidiano.QuotidianoSuoni;
import it.trapanimafia.quotidiano.Vita;
import it.trapanimafia.quotidiano.ritmo.AlTempo;
import it.trapanimafia.quotidiano.ritmo.Ritmo;
import it.trapanimafia.quotidiano.sport.Tempismo;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.gen.Quartiere;
import it.trapanimafia.residents.model.Abito;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.sanita.Custodi;
import it.trapanimafia.world.CityTerrain;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * An oar in the regatta of the quarters (phase 32 [NC3-111]): in the afternoon of the race an old helmsman on the quay looks for somebody for the last thwart. The voice gives the stroke, one pulls with the other three; whoever is out of time
 * hears the gozzo brake. One counts for one oar in four: the boat can win for it, it cannot fly. The evening before one may try, with nobody against.
 */
public final class Remo implements DialogueOptions.Provider {
	/** A stroke of the crew, in ticks; the last stretch, where the time is narrower. */
	static final int PALATA = 43;
	/** The most one's strokes can add to the boat, and take from it, in blocks over the whole course. */
	static final double PIU = 3.0;
	private static final String CAPO = "regata/capovoga";

	/** Somebody who sits at an oar. */
	private static final class Seduto {
		final int corsia;
		final boolean prova;
		boolean voga;

		Seduto(int lane, boolean trial) {
			corsia = lane;
			prova = trial;
		}
	}

	private static final Map<UUID, Seduto> SEDUTI = new HashMap<>();

	private Remo() {
	}

	static void register() {
		DialogueOptions.register(new Remo());
		Custodi.veduta("regata", 60, 10);
	}

	static void clear() {
		SEDUTI.clear();
	}

	/** How much a stroke moves the boat more, or less, than that of who sat there: from how right it is. Pure. */
	static double spinta(double how) {
		int strokes = (int) Math.round(Corsa.LENGTH / Corsa.passo() / PALATA);
		return (how - 0.5) * 2 * PIU / strokes;
	}

	/** The day of the race, or the evening before it, when one may try. */
	private static boolean prova(long day) {
		return CityCalendar.cycleDay(day) == Regata.DAY - 1 && Regata.tempoBuono(day);
	}

	static void secondo(ServerLevel city, long day, double hour) {
		boolean race = Regata.held(day) && hour >= 16.5 && hour < Corsa.START, trial = prova(day) && hour >= 17 && hour < 19.4;
		int[] quay = race || trial ? Regata.banchina() : null;
		if (quay != null) {
			Custodi.tiene(city, CAPO, 2_500, r -> Custodi.ADULTI.test(r) && r.identity().age() >= 50, quay[0], CityTerrain.standY(quay[0], quay[1]), quay[1], 0, Abito.PESCATORE, Accessorio.COPPOLA, null, Gesto.MANI_DIETRO);
		}
	}

	static void tick(ServerLevel city, long now) {
		if (SEDUTI.isEmpty()) {
			return;
		}
		long clock = city.getOverworldClockTime(), day = CityCalendar.day(clock);
		double hour = CityCalendar.hour(clock);
		for (Map.Entry<UUID, Seduto> e : Map.copyOf(SEDUTI).entrySet()) {
			Seduto s = e.getValue();
			if (!(city.getPlayerByUUID(e.getKey()) instanceof ServerPlayer p) || !p.isAlive()) {
				SEDUTI.remove(e.getKey());
				Regata.finitaProva(s.corsia);
				continue;
			}
			GozzoRegataEntity boat = Regata.barca(s.corsia);
			if (boat == null) {
				if (hour > Corsa.START + 0.2 && !s.prova) {
					scende(p, s);
				}
				continue;
			}
			if (p.getVehicle() != boat) {
				if (s.voga || !p.startRiding(boat, true, false)) { // one has got up: overboard, as it were
					scende(p, s);
					continue;
				}
			}
			long start = Regata.partenza(s.corsia, now, hour);
			if (!s.voga && start >= 0 && start - now < 60) {
				s.voga = true;
				voga(p, s, start);
			}
			if (s.voga && Regata.arrivata(s.corsia)) {
				if (now % 20 == 0 && Regata.ferma(s.corsia)) {
					scende(p, s);
				}
			}
		}
	}

	private static void voga(ServerPlayer p, Seduto s, long start) {
		int strokes = (int) Math.ceil(Corsa.LENGTH / Corsa.passo() * 1.08 / PALATA);
		AlTempo.comincia(p, Corsa.crews(Vita.giorno(p) + (s.prova ? 1 : 0)).get(s.corsia).key(), Ritmo.tutte(start + 12, PALATA, strokes, 8), Gesto.VOGA, 0, 0, 0, 0, new AlTempo.Ascolto() {
			@Override
			public void suona(ServerPlayer who, int beat, boolean pull) {
				who.level().playSound(null, who.blockPosition(), QuotidianoSuoni.VOGA, SoundSource.NEUTRAL, 1.1f, 0.96f + 0.02f * (beat % 4));
				if (Regata.arrivata(s.corsia)) {
					AlTempo.ferma(who);
				}
			}

			@Override
			public void mossa(ServerPlayer who, double how) {
				Regata.spinge(s.corsia, spinta(how));
				if (how < 0.2) {
					who.level().playSound(null, who.blockPosition(), net.minecraft.sounds.SoundEvents.BOAT_PADDLE_WATER, SoundSource.PLAYERS, 0.9f, 0.6f);
				}
			}

			@Override
			public void fine(ServerPlayer who, double how, boolean stayed) {
				if (stayed) {
					Vita.scrive(who, ChatFormatting.AQUA, how >= 0.75 ? "sport.voga.bene" : how >= 0.45 ? "sport.voga.cosi" : "sport.voga.male", Math.round(how * 100));
				}
			}
		});
	}

	/** Back on the quay, dry. */
	private static void scende(ServerPlayer p, Seduto s) {
		SEDUTI.remove(p.getUUID());
		Regata.finitaProva(s.corsia);
		if (AlTempo.tiene(p)) {
			AlTempo.ferma(p);
		}
		p.stopRiding();
		int[] quay = Regata.banchina();
		if (quay != null) {
			p.teleportTo(quay[0] + 0.5, CityTerrain.standY(quay[0], quay[1]) + 0.1, quay[1] + 1.5);
		}
		Vita.sotto(p, ChatFormatting.GRAY, "sport.voga.a_terra");
	}

	// ------------------------------------------------------------------ on the quay

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		if (r.id().equals(Custodi.chi(CAPO)) && !SEDUTI.containsKey(p.getUUID())) {
			out.add(new DialogueOptions.Option("remo", Component.translatable("trapani_mafia.sport.voga.chiedi"), 9));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		if (!id.equals("remo") || !r.id().equals(Custodi.chi(CAPO))) {
			return null;
		}
		long day = Vita.giorno(p);
		double hour = Vita.ora(p);
		boolean trial = prova(day);
		if (!trial && (hour >= Corsa.START || !Regata.held(day))) {
			return new DialogueOptions.Reply(Spoken.key("trapani_mafia.sport.voga.tardi"), true);
		}
		List<Quartiere> crews = Corsa.crews(trial ? day + 1 : day);
		List<Scelte.Opzione> options = new ArrayList<>();
		for (int k = 0; k < crews.size(); k++) {
			int lane = k;
			if (SEDUTI.values().stream().noneMatch(o -> o.corsia == lane)) {
				options.add(new Scelte.Opzione(Component.translatable(crews.get(k).key()), who -> siede(who, lane, trial)));
			}
		}
		options.add(Scelte.Opzione.esce(Component.translatable("trapani_mafia.sport.voga.no"), who -> {
		}));
		Scelte.chiedi(p, Component.translatable("trapani_mafia.sport.voga.titolo"), Component.translatable(trial ? "trapani_mafia.sport.voga.prova" : "trapani_mafia.sport.voga.gara"), options);
		return new DialogueOptions.Reply(Spoken.key("trapani_mafia.sport.voga.siediti"), true);
	}

	private static void siede(ServerPlayer p, int lane, boolean trial) {
		if (SEDUTI.values().stream().anyMatch(o -> o.corsia == lane) || p.isPassenger()) {
			return;
		}
		if (trial) {
			Regata.prova(lane, p.level().getGameTime() + 160);
		}
		SEDUTI.put(p.getUUID(), new Seduto(lane, trial));
		Vita.scrive(p, ChatFormatting.AQUA, trial ? "sport.voga.si_prova" : "sport.voga.ti_portano", CityCalendar.clock(Corsa.LINE_UP), Tempismo.largo() > 1 ? 1 : 0);
	}
}
