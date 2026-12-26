package it.trapanimafia.sanita;

import it.trapanimafia.core.ModLang;
import it.trapanimafia.core.Scelte;
import it.trapanimafia.core.provincia.Tempo;
import it.trapanimafia.personaggi.CitizenAccessories;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.Paesani;
import it.trapanimafia.vehicles.Soste;
import it.trapanimafia.vehicles.VehicleEntity;
import it.trapanimafia.vehicles.VehicleType;
import it.trapanimafia.vehicles.VehiclesFeature;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.gen.CityHash;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * A shift at the wheel (phase 27 [OS-40, OS-41]): the ambulance of a post of the 118, or the car of the doctor. The centre calls, one drives there with the siren and with care; who drives the ambulance brings somebody to the emergency
 * room, who is a doctor looks, listens and decides: the hospital, or bed and a cup of something warm. What to decide is told by how somebody speaks, never by medicine. Server thread.
 */
final class TurnoMezzo {
	private enum Passo {
		VAI, SCENA, OSPEDALE, CONSEGNA, RIENTRO
	}

	private static final class Turno {
		final Mestiere mestiere;
		final double[] posto;
		final UUID mezzo;
		Passo passo = Passo.VAI;
		int fatti, somma, urti, detto, giudizio;
		Resident chi;
		Condizione cosa;
		Presidio verso;
		int[] porta;
		long da, prossima, attesi;
		double prima;
		BarellaEntity letto;
		boolean chiede;

		Turno(Mestiere m, double[] home, UUID vehicle, long next) {
			mestiere = m;
			posto = home;
			mezzo = vehicle;
			prossima = next;
		}

		boolean medico() {
			return mestiere.id().equals(Mestiere.MEDICO);
		}
	}

	private static final Map<UUID, Turno> TURNI = new HashMap<>();
	private static final double PORTA = 17, FERMO = 0.05, SCOSSA = 0.17;
	/** How long the crew is with somebody before they are aboard; how long the triage takes to sign. */
	private static final int CARICO = 150, FIRMA = 70;
	/** What one is called for, the lightest last: for the doctor there are more of the last. */
	private static final String[] GRAVI = {"dolore_al_petto", "frattura", "svenimento", "ictus", "ferita_seria"}, LIEVI = {"febbre", "mal_di_pancia", "botta", "debolezza"};
	/** How many ways there are of telling how somebody is. */
	static final int SEGNI = 3;

	private TurnoMezzo() {
	}

	static void clear() {
		TURNI.clear();
	}

	static boolean di(UUID who) {
		return TURNI.containsKey(who);
	}

	/** Whether an ambulance of a post is out with a player: it is not by its cabin. */
	static boolean fuori(double x, double z) {
		return TURNI.values().stream().anyMatch(t -> !t.medico() && Math.hypot(t.posto[0] - x, t.posto[1] - z) < 1);
	}

	static void inizia(ServerPlayer p, ServerLevel city, Mestiere m) {
		Postazione post = Postazione.tutte().stream().min(Comparator.comparingDouble(o -> o.km(p.getX(), p.getZ()))).orElseThrow();
		double[] s = post.sosta().clone();
		boolean doctor = m.id().equals(Mestiere.MEDICO);
		VehicleEntity v = doctor ? null : Soste.prendi(VehicleType.AMBULANZA, s[0], s[1]);
		if (v == null) {
			if (doctor) { // behind the ambulance, along the same kerb
				double a = Math.toRadians(s[2]);
				s[0] += Math.sin(a) * 7.5;
				s[1] -= Math.cos(a) * 7.5;
			}
			v = VehiclesFeature.type(doctor ? VehicleType.AUTOMEDICA : VehicleType.AMBULANZA).create(city, EntitySpawnReason.EVENT);
			if (v != null) {
				v.snapTo(s[0], CityTerrain.surfaceY(city, s[0], s[1]), s[1], (float) s[2], 0f);
				v.setYBodyRot((float) s[2]);
				v.setYHeadRot((float) s[2]);
				v = city.addFreshEntity(v) ? v : null;
			}
		}
		if (v == null) {
			Carriere.dice(p, ChatFormatting.GRAY, "no.mezzo");
			return;
		}
		v.setParked(false);
		VehiclesFeature.affida(v, p.getUUID());
		TURNI.put(p.getUUID(), new Turno(m, post.sosta(), v.getUUID(), city.getGameTime() + 100));
		Carriere.dice(p, ChatFormatting.AQUA, doctor ? "medico.inizio" : "mezzo.inizio", post.nome());
	}

	static void smette(ServerPlayer p, ServerLevel city) {
		Turno t = TURNI.get(p.getUUID());
		if (t != null) {
			finisce(city, p, t);
		}
	}

	// ------------------------------------------------------------------ a call

	/** What somebody is ill with, for a call: grave for the ambulance more often than not, the other way round for the doctor. Pure. */
	static String cosa(boolean doctor, long seed, long day) {
		int roll = (int) Math.floorMod(CityHash.mix(seed), 100L);
		boolean grave = doctor ? roll < 45 : roll < 70;
		int month = Tempo.mese(day);
		if (grave && month >= 6 && month <= 9 && roll % 3 == 0) {
			return "colpo_di_calore";
		}
		String[] from = grave ? GRAVI : LIEVI;
		return from[(int) Math.floorMod(CityHash.mix(seed * 31 + 7), (long) from.length)];
	}

	private static void chiama(ServerLevel city, ServerPlayer p, Turno t) {
		long seed = CityHash.mix(city.getGameTime() ^ p.getUUID().getLeastSignificantBits()), day = Cure.giorno(p);
		String what = cosa(t.medico(), seed, day);
		int low = what.equals("ictus") || what.equals("dolore_al_petto") ? 55 : 18;
		Resident r = Paesani.neighbours(t.posto[0], t.posto[1], 1_300, o -> o.alive && o.faction.isEmpty() && o.identity().age() >= low && Ricoveri.di(o.id()) == null && Math.hypot(o.home().doorX() - t.posto[0], o.home().doorZ() - t.posto[1]) > 200, 240).stream()
				.min(Comparator.comparingLong(o -> CityHash.mix(o.id().getLeastSignificantBits() ^ seed))).orElse(null);
		if (r == null) {
			t.prossima = city.getGameTime() + 200;
			return;
		}
		t.chi = r;
		t.cosa = Condizione.di(what);
		t.porta = new int[] {r.home().doorX(), r.home().doorZ()};
		t.passo = Passo.VAI;
		t.da = city.getGameTime();
		t.urti = t.detto = 0;
		VehicleEntity v = city.getEntity(t.mezzo) instanceof VehicleEntity o ? o : null;
		t.attesi = tempo(v == null ? t.posto[0] : v.getX(), v == null ? t.posto[1] : v.getZ(), t.porta[0], t.porta[1]);
		PhoneService.notify(p, Component.literal("118"), Telefonata.NUMERO, Carriere.t(t.cosa.livello() <= 2 ? "mezzo.chiamata.rosso" : "mezzo.chiamata.giallo", r.home().street(), r.home().number(), Component.translatable(t.medico() ? K_VOCE + t.cosa.voce().name().toLowerCase(java.util.Locale.ROOT) : t.cosa.key())));
		Passaggio.meta(p, t.porta, "meta.prendi");
	}

	private static final String K_VOCE = Carriere.K + "voce.";

	/** How long a way takes to who drives with care, in ticks. */
	static long tempo(double x, double z, double tx, double tz) {
		return Math.round((Math.abs(tx - x) + Math.abs(tz - z)) * 1.1 / 0.3) + 260;
	}

	/** The marks of a run, from 0 to 100. Pure. */
	static int voto(long ticks, long expected, int jolts) {
		return (int) Math.clamp(Math.round(100 - Math.max(0, ticks / (double) Math.max(1, expected) - 1) * 70 - jolts * 5), 15, 100);
	}

	/** What a decision is worth: 0 the hospital, 1 at home, 2 the ambulance at once. To be too careful costs little; to send home who is ill costs much. Pure. */
	static int giudizio(int level, int choice) {
		int right = level <= 2 ? 2 : level == 3 ? 0 : 1;
		return choice == right ? 100 : right == 1 ? choice == 0 ? 65 : 45 : choice == 1 ? 10 : 75;
	}

	/** Every half a second. */
	static void tick(ServerLevel city) {
		long now = city.getGameTime();
		for (Map.Entry<UUID, Turno> e : List.copyOf(TURNI.entrySet())) {
			ServerPlayer p = city.getServer().getPlayerList().getPlayer(e.getKey());
			Turno t = e.getValue();
			VehicleEntity v = city.getEntity(t.mezzo) instanceof VehicleEntity o ? o : null;
			if (p == null || p.level() != city || v != null && v.brokenDown()) {
				if (p != null) {
					finisce(city, p, t);
				} else {
					posa(t);
					TURNI.remove(e.getKey());
					VehiclesFeature.ritira(t.mezzo);
				}
				continue;
			}
			if (t.chi == null && t.passo != Passo.RIENTRO) {
				if (now >= t.prossima) {
					chiama(city, p, t);
				}
				continue;
			}
			if (v == null) {
				continue; // far from where they are: it is still there
			}
			double pace = v.passo();
			if (p.getVehicle() == v && t.prima - pace > SCOSSA) {
				t.urti++;
				if (t.passo == Passo.OSPEDALE) {
					Carriere.dice(p, ChatFormatting.YELLOW, "mezzo.piano." + t.urti % 3);
				}
			}
			t.prima = pace;
			passo(city, p, t, v, now, pace < FERMO);
		}
	}

	private static void passo(ServerLevel city, ServerPlayer p, Turno t, VehicleEntity v, long now, boolean still) {
		switch (t.passo) {
			case VAI -> {
				if (still && Math.hypot(v.getX() - t.porta[0], v.getZ() - t.porta[1]) < PORTA) {
					t.somma += voto(now - t.da, t.attesi, t.urti) / (t.medico() ? 3 : 2);
					t.passo = Passo.SCENA;
					t.da = now;
					t.detto = 0;
					CittadinoEntity e = ResidentsFeature.director().entityOf(t.chi.id());
					if (e == null) {
						e = ResidentsFeature.director().materializeAt(city, t.chi, new BlockPos(t.porta[0], CityTerrain.standY(t.porta[0], t.porta[1]), t.porta[1]), 1_600);
					}
					if (e != null) {
						CitizenAccessories.part(e, null, null, null, null, Gesto.GINOCCHIA);
					}
					Carriere.dice(p, ChatFormatting.AQUA, t.medico() ? "medico.scendi" : "mezzo.sul_posto");
				}
			}
			case SCENA -> {
				CittadinoEntity e = ResidentsFeature.director().entityOf(t.chi.id());
				if (e != null) {
					e.pinnedUntil = now + 300;
				}
				if (t.medico()) {
					visita(p, t, e, now);
				} else {
					carico(city, p, t, v, e, now);
				}
			}
			case OSPEDALE -> {
				if (t.letto != null) {
					t.letto.resta();
				}
				if (still && Math.hypot(v.getX() - t.verso.ps()[0], v.getZ() - t.verso.ps()[1]) < PORTA + 3) {
					t.somma += voto(now - t.da, t.attesi, t.urti) / 2;
					t.passo = Passo.CONSEGNA;
					t.da = now;
					Carriere.dice(p, ChatFormatting.AQUA, "mezzo.triage");
				}
			}
			case CONSEGNA -> {
				if (now - t.da < FIRMA) {
					p.sendOverlayMessage(Carriere.t("mezzo.firma"));
					return;
				}
				posa(t);
				Ricoveri.entra(city.getServer(), t.chi.id(), t.cosa.id(), t.verso.id(), p.getUUID());
				Carriere.dice(p, ChatFormatting.GREEN, "mezzo.consegnato." + t.fatti % 3);
				prossimo(p, t, now);
			}
			case RIENTRO -> {
				if (still && Math.hypot(v.getX() - t.posto[0], v.getZ() - t.posto[1]) < 22) {
					finisce(city, p, t);
				}
			}
		}
	}

	private static void prossimo(ServerPlayer p, Turno t, long now) {
		t.fatti++;
		t.chi = null;
		if (t.fatti >= t.mestiere.quanti()) {
			t.passo = Passo.RIENTRO;
			Passaggio.meta(p, new int[] {(int) t.posto[0], (int) t.posto[1]}, "meta.sede");
			Carriere.dice(p, ChatFormatting.GRAY, "mezzo.rientro");
		} else {
			Passaggio.meta(p, new int[] {0, 0}, "");
			t.prossima = now + 220;
		}
	}

	/** The crew gets somebody aboard: the colleague does what is to be done, who drives holds the door. */
	private static void carico(ServerLevel city, ServerPlayer p, Turno t, VehicleEntity v, CittadinoEntity e, long now) {
		long gone = now - t.da;
		int line = (int) (gone * 3 / CARICO);
		if (line >= t.detto && t.detto < 3) {
			Carriere.dice(p, ChatFormatting.WHITE, "mezzo.collega." + t.detto);
			t.detto++;
		}
		p.sendOverlayMessage(Carriere.t("mezzo.carico", Math.min(100, gone * 100 / CARICO)));
		if (gone < CARICO) {
			return;
		}
		t.letto = BarellaEntity.TIPO.create(city, EntitySpawnReason.EVENT);
		if (t.letto != null) {
			t.letto.snapTo(v.getX(), v.getY(), v.getZ(), v.getYRot(), 0);
			t.letto.come(BarellaEntity.Come.BASSA);
			t.letto.copri(true);
			t.letto.resta();
			city.addFreshEntity(t.letto);
			t.letto.startRiding(v, true, true);
			if (e != null) {
				e.stopRiding();
				CitizenAccessories.release(e);
				e.startRiding(t.letto, true, true);
				e.pinnedUntil = now + 6_000;
			}
		}
		t.verso = Destinazione.scegli(t.cosa, v.getX(), v.getZ(), Cure.giorno(p)).verso();
		t.passo = Passo.OSPEDALE;
		t.da = now;
		t.urti = 0;
		t.attesi = tempo(v.getX(), v.getZ(), t.verso.ps()[0], t.verso.ps()[1]);
		Passaggio.meta(p, new int[] {t.verso.ps()[0], t.verso.ps()[1]}, "meta.ospedale");
		Carriere.dice(p, ChatFormatting.AQUA, "mezzo.verso", t.verso.nome());
	}

	/** The doctor is before somebody: how they are is told in words, and one decides. */
	private static void visita(ServerPlayer p, Turno t, CittadinoEntity e, long now) {
		if (t.chiede && now - t.da < 900) {
			return;
		}
		if (p.isPassenger() || Math.hypot(p.getX() - t.porta[0], p.getZ() - t.porta[1]) > 9) {
			if (now % 40 < 10) {
				p.sendOverlayMessage(Carriere.t("medico.vicino", t.chi.fullName()));
			}
			return;
		}
		t.chiede = true;
		t.da = now;
		int level = t.cosa.livello(), how = Math.floorMod(t.chi.id().hashCode() + t.fatti, SEGNI);
		String sign = "medico.segno." + (level <= 2 ? "grave" : level == 3 ? "serio" : "lieve") + "." + how;
		if (e != null) {
			e.face(p, 200);
			String k = Carriere.K + "medico.dice." + (level <= 2 ? "grave" : level == 3 ? "serio" : "lieve") + "." + how;
			e.say(ModLang.text(ModLang.SICILIAN, k), ModLang.text(ModLang.ITALIAN, k), ModLang.text(ModLang.ENGLISH, k), 160);
			p.sendSystemMessage(Component.translatable("trapani_mafia.ospedale.dice", Component.literal(t.chi.identity().firstName()), Component.translatable(k)));
		}
		List<Scelte.Opzione> out = new ArrayList<>();
		for (int c = 0; c < 3; c++) {
			int choice = c;
			out.add(new Scelte.Opzione(Carriere.t("medico.scelta." + c), w -> {
				Turno mine = TURNI.get(w.getUUID());
				if (mine != t || !t.chiede || t.passo != Passo.SCENA) {
					return;
				}
				t.chiede = false;
				int worth = giudizio(level, choice);
				t.somma += worth * 2 / 3;
				Carriere.dice(w, worth >= 100 ? ChatFormatting.GREEN : worth >= 45 ? ChatFormatting.YELLOW : ChatFormatting.RED, "medico.esito." + (worth >= 100 ? "giusto." + choice : worth >= 45 ? "prudente" : "leggero"));
				CittadinoEntity who = ResidentsFeature.director().entityOf(t.chi.id());
				if (who != null) {
					CitizenAccessories.release(who);
				}
				if (choice != 1 || level <= 3) { // whatever has been said, whoever needs it is taken care of
					Presidio to = Destinazione.scegli(t.cosa, w.getX(), w.getZ(), Cure.giorno(w)).verso();
					Ricoveri.entra(w.level().getServer(), t.chi.id(), t.cosa.id(), to.id(), w.getUUID());
				} else {
					t.chi.relation(w.getUUID()).changeAffinity(6);
				}
				prossimo(w, t, w.level().getGameTime());
			}));
		}
		Scelte.chiedi(p, Component.literal(t.chi.fullName()), Carriere.t(sign), out);
	}

	private static void posa(Turno t) {
		if (t.letto != null) {
			for (var e : List.copyOf(t.letto.getPassengers())) {
				e.stopRiding();
				e.discard();
			}
			t.letto.discard();
			t.letto = null;
		}
	}

	private static void finisce(ServerLevel city, ServerPlayer p, Turno t) {
		posa(t);
		TURNI.remove(p.getUUID());
		if (p.getVehicle() != null && p.getVehicle().getUUID().equals(t.mezzo)) {
			p.stopRiding();
		}
		VehiclesFeature.ritira(t.mezzo);
		Passaggio.meta(p, new int[] {0, 0}, "");
		if (t.fatti == 0) {
			Carriere.dice(p, ChatFormatting.GRAY, "corsia.niente");
			return;
		}
		Carriere.smonta(p, t.mestiere, Math.min(100, t.somma / t.mestiere.quanti()));
	}
}
