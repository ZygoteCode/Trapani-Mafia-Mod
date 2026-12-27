package it.trapanimafia.sanita;

import it.trapanimafia.core.Scelte;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.economy.Money;
import it.trapanimafia.factions.FactionsFeature;
import it.trapanimafia.factions.Profile;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.vehicles.Autoscuola;
import it.trapanimafia.vehicles.VehicleType;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.List;

/** The players who work in the health service (phase 27 [OS-39…OS-42]): how they are hired, examined, sent to the ward, to the ambulance, to the theatre, to the helicopter, and paid. Server thread. */
public final class Carriere {
	static final String K = "trapani_mafia.mestiere.";
	private static AttachmentType<Curriculum> curriculum;

	/** Whoever has shifts of its own for one of the trades (phase 30 [DD-32]): where they are done, how they begin, whether one is at it. The pay stays here. */
	public interface Altrove {
		boolean luogo(ServerPlayer p);

		boolean inTurno(java.util.UUID who);

		void inizia(ServerPlayer p, ServerLevel city, Mestiere m);

		void smette(ServerPlayer p);
	}

	/** That of the public service; null while nobody has said it. */
	public static volatile Altrove servizio;
	/** How near the door of a hospital, a post of the 118 or the pad one must be to begin. */
	static final double OSPEDALE = 70, POSTAZIONE = 45, PISTA = 45;

	private Carriere() {
	}

	static void register() {
		curriculum = AttachmentRegistry.create(TrapaniIds.id("sanita_curriculum"), b -> b.persistent(Curriculum.CODEC).copyOnDeath());
	}

	/** What a player has done and studied so far. */
	public static Curriculum di(ServerPlayer p) {
		return curriculum == null ? Curriculum.VUOTO : p.getAttachedOrElse(curriculum, Curriculum.VUOTO);
	}

	static void metti(ServerPlayer p, Curriculum c) {
		if (curriculum != null) {
			p.setAttached(curriculum, c);
		}
	}

	static Component t(String key, Object... args) {
		return Component.translatable(K + key, args);
	}

	static void dice(ServerPlayer p, ChatFormatting colour, String key, Object... args) {
		p.sendSystemMessage(t(key, args).copy().withStyle(colour));
	}

	static List<String> manca(ServerPlayer p, Mestiere m) {
		return di(p).manca(m, Cure.di(p).fino() >= Cure.giorno(p), Autoscuola.licensed(p, VehicleType.UTILITARIA));
	}

	// ------------------------------------------------------------------ being hired

	/** One asks to be hired: what is missing is the next thing to do. */
	static void candida(ServerPlayer p, Mestiere m) {
		List<String> missing = manca(p, m);
		if (missing.isEmpty()) {
			metti(p, di(p).assunto(m.id()));
			dice(p, ChatFormatting.GOLD, "assunto", Component.translatable(m.key()));
			PhoneService.notify(p, t("mittente"), "asp", t("assunto.messaggio." + m.id()));
			return;
		}
		if (missing.equals(List.of("esame"))) {
			esame(p, m);
		} else if (missing.contains("lezioni") && !missing.contains("dopo")) {
			lezione(p, m);
		} else {
			dice(p, ChatFormatting.GRAY, "manca." + missing.getFirst(), Component.translatable(m.key()));
		}
	}

	/** The examination, a question after the other. */
	private static void esame(ServerPlayer p, Mestiere m) {
		Curriculum c = di(p);
		long day = Cure.giorno(p);
		if (day < c.prossimo()) {
			dice(p, ChatFormatting.GRAY, "esame.dopo", c.prossimo() - day);
			return;
		}
		if (!c.esame().equals(m.id())) {
			c = c.iscrive(m.id());
			metti(p, c);
		}
		int n = c.risposte(), q = EsameSanita.domanda(p.getUUID() + m.id(), day, n);
		List<Scelte.Opzione> out = new ArrayList<>();
		for (int a = 0; a < EsameSanita.RISPOSTE; a++) {
			int answer = a;
			out.add(new Scelte.Opzione(t("esame." + q + "." + a), w -> {
				Curriculum now = di(w);
				if (!now.esame().equals(m.id()) || now.risposte() != n) {
					return;
				}
				boolean right = EsameSanita.giusta(q, answer);
				Curriculum next = now.risponde(right, Cure.giorno(w));
				metti(w, next);
				dice(w, right ? ChatFormatting.GREEN : ChatFormatting.YELLOW, right ? "esame.giusta" : "esame.sbagliata");
				if (next.esame().equals(m.id())) {
					esame(w, m);
				} else if (next.idoneo().contains(m.id())) {
					dice(w, ChatFormatting.GOLD, "esame.passato");
					candida(w, m);
				} else {
					dice(w, ChatFormatting.YELLOW, "esame.bocciato", Mestiere.regola("riprova"));
				}
			}));
		}
		Scelte.chiedi(p, t("esame.titolo", n + 1, Mestiere.regola("domande")), t("esame." + q), out);
	}

	/** A day of study for who wants to be a doctor; a trial landing for who wants to fly. */
	private static void lezione(ServerPlayer p, Mestiere m) {
		if (m.volo()) {
			if (p.level() instanceof ServerLevel city) {
				TurnoVolo.scuola(p, city);
			}
			return;
		}
		Curriculum c = di(p);
		long day = Cure.giorno(p);
		if (c.studiato() == day) {
			dice(p, ChatFormatting.GRAY, "studio.domani", c.lezioni(m.id()), m.lezioni());
			return;
		}
		int q = EsameSanita.domanda(p.getUUID() + "studio", day, 0);
		List<Scelte.Opzione> out = new ArrayList<>();
		for (int a = 0; a < EsameSanita.RISPOSTE; a++) {
			int answer = a;
			out.add(new Scelte.Opzione(t("esame." + q + "." + a), w -> {
				Curriculum now = di(w);
				if (now.studiato() == Cure.giorno(w)) {
					return;
				}
				boolean right = EsameSanita.giusta(q, answer);
				metti(w, right ? now.studia(m.id(), Cure.giorno(w)) : now.studiato(Cure.giorno(w)));
				dice(w, right ? ChatFormatting.GREEN : ChatFormatting.YELLOW, right ? "studio.bene" : "studio.male", di(w).lezioni(m.id()), m.lezioni());
			}));
		}
		Scelte.chiedi(p, t("studio.titolo", c.lezioni(m.id()) + 1, m.lezioni()), t("esame." + q), out);
	}

	// ------------------------------------------------------------------ the shifts

	static boolean inTurno(ServerPlayer p) {
		return servizio != null && servizio.inTurno(p.getUUID()) || TurnoCorsia.di(p.getUUID()) || TurnoMezzo.di(p.getUUID()) || SalaOperatoria.di(p.getUUID()) || TurnoVolo.di(p.getUUID());
	}

	/** Why one cannot begin a shift now, as the end of a key; null when one can. */
	static String perche(ServerPlayer p) {
		Mestiere m = Mestiere.di(di(p).mestiere());
		double hour = Cure.ora(p);
		if (m == null) {
			return "nessuno";
		}
		if (inTurno(p)) {
			return "in_corso";
		}
		if (di(p).riposa(SaluteServer.ora(p))) {
			return "riposo";
		}
		if (SaluteServer.di(p).cosa() != null && !SaluteServer.di(p).curato()) {
			return "malato";
		}
		if (hour < m.dalle() || hour >= m.alle()) {
			return m.servizio() ? "ora.servizio" : "ora";
		}
		return luogo(p, m) ? null : m.servizio() ? "luogo.servizio" : m.corsia() ? "luogo.corsia" : m.strada() ? "luogo.strada" : m.volo() ? "luogo.volo" : "luogo.sala";
	}

	static Presidio ospedale(ServerPlayer p) {
		return Presidio.tutti().stream().filter(h -> Math.hypot(p.getX() - h.ingresso()[0], p.getZ() - h.ingresso()[1]) < OSPEDALE || Math.hypot(p.getX() - h.ps()[0], p.getZ() - h.ps()[1]) < OSPEDALE).findFirst().orElse(null);
	}

	private static boolean luogo(ServerPlayer p, Mestiere m) {
		if (m.servizio()) {
			return servizio != null && servizio.luogo(p);
		}
		if (m.strada()) {
			return Postazione.tutte().stream().anyMatch(o -> o.km(p.getX(), p.getZ()) * 1000 < POSTAZIONE);
		}
		if (m.volo()) {
			Piazzola pad = Piazzola.di("abate");
			return Math.hypot(p.getX() - pad.x(), p.getZ() - pad.z()) < PISTA;
		}
		Presidio h = ospedale(p);
		return h != null && !Reparti.sale(h).isEmpty() && (m.corsia() || h.reti().contains("chirurgia"));
	}

	static void inizia(ServerPlayer p) {
		if (it.trapanimafia.core.Lucidita.ferma(p)) {
			return;
		}
		String why = perche(p);
		if (why != null || !(p.level() instanceof ServerLevel city)) {
			dice(p, ChatFormatting.GRAY, "no." + why, Math.max(1, Math.round(di(p).riposo() - SaluteServer.ora(p))));
			return;
		}
		Mestiere m = Mestiere.di(di(p).mestiere());
		if (m.servizio()) {
			servizio.inizia(p, city, m);
		} else if (m.corsia()) {
			TurnoCorsia.inizia(p, city, m, ospedale(p));
		} else if (m.strada()) {
			TurnoMezzo.inizia(p, city, m);
		} else if (m.volo()) {
			TurnoVolo.inizia(p, city, m);
		} else {
			SalaOperatoria.inizia(p, ospedale(p), m);
		}
	}

	static void smette(ServerPlayer p, ServerLevel city) {
		if (servizio != null) {
			servizio.smette(p);
		}
		TurnoCorsia.smette(p);
		TurnoMezzo.smette(p, city);
		TurnoVolo.smette(p, city);
	}

	/** A shift is over: the pay, the rest, a word of whoever has seen it. */
	public static void smonta(ServerPlayer p, Mestiere m, int how) {
		Curriculum before = di(p), after = before.smonta(m.id(), how, SaluteServer.ora(p));
		metti(p, after);
		long pay = m.paga(how);
		EconomyService.earn(p, pay, true, "trapani_mafia.ledger.turno_sanita", "ASP di Trapani");
		dice(p, ChatFormatting.GREEN, "fine." + (how >= 80 ? "bene" : how >= 50 ? "giusto" : "male"), Money.format(pay), after.turni(m.id()));
		if (how >= 80) {
			FactionsFeature.setProfile(p, FactionsFeature.profile(p).withReputation(Profile.CITY, 1));
		}
		// what these shifts open
		for (Mestiere next : Mestiere.tutti()) {
			Integer need = next.dopo().get(m.id());
			if (need != null && after.turni(m.id()) == need) {
				PhoneService.notify(p, t("mittente"), "asp", t("si_apre", Component.translatable(next.key())));
			}
		}
	}
}
