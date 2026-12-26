package it.trapanimafia.armi;

import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.factions.FactionsFeature;
import it.trapanimafia.factions.Profile;
import it.trapanimafia.justice.JusticeFeature;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.residents.model.Resident;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * The volunteer wardens (phase 29 [AR-29]): they exist, they are not paid, a Prefect signs their paper. Who plays asks for one with a clean record and the exam behind them; on a morning that is open one goes round to three who hunt, looks at what they show
 * and says whether it is in order. Most of the time it is. Server thread.
 */
final class Volontari {
	private static final String T = "trapani_mafia.armi.volontari.";

	/** Whoever is in front of a volunteer, with their papers out. */
	record Fermo(UUID chi, String nome, String ambito, long giorno, Verifica.Cacciatore carte) {
	}

	private static final Map<UUID, Fermo> DAVANTI = new HashMap<>();
	private static final Set<String> VISTI = new HashSet<>();

	private Volontari() {
	}

	static void clear() {
		DAVANTI.clear();
		VISTI.clear();
	}

	/** What is in the way of asking: the end of a key, or nothing. */
	static String manca(ServerPlayer p) {
		var record = JusticeFeature.data(p);
		boolean clean = record.convictions() == 0 && record.record().stream().noneMatch(it.trapanimafia.justice.Offence::pending) && "".equals(FactionsFeature.profile(p).faction());
		return !clean ? "fedina" : !Carte.di(p).ha(Documento.ABILITAZIONE, Carte.giorno(p)) && !Carte.di(p).carte().containsKey(Documento.PORTO_CACCIA) ? "esame" : "";
	}

	static Fermo davanti(ServerPlayer p) {
		return DAVANTI.get(p.getUUID());
	}

	/** Somebody in the country is asked for their papers: only by who is on duty, and once a day. @return whether there was anything to ask */
	static boolean ferma(ServerPlayer p, CittadinoEntity c) {
		long day = Carte.giorno(p);
		if (!Carte.vigile(p).inTurno(day)) {
			return false;
		}
		Resident r = c.resident();
		if (VISTI.contains(day + "/" + r.id() + "/" + p.getUUID())) {
			Mattina.dice(p, c, "gia_visto");
			return true;
		}
		Calendario.Ambito where = Caccia.dove(p).ambito();
		String district = where == null ? "tp1" : where.id();
		DAVANTI.put(p.getUUID(), new Fermo(r.id(), r.fullName(), district, day, Verifica.caso(r.id().getLeastSignificantBits(), district, day)));
		c.gesture(Gesto.PORGE);
		p.level().playSound(null, p.blockPosition(), ArmiSuoni.FOGLIO, SoundSource.PLAYERS, 0.6f, 1);
		Pagine.mostra(p, "caccia:verifica");
		return true;
	}

	static void tasto(ServerPlayer p, String action) {
		long day = Carte.giorno(p);
		double hour = Carte.ora(p);
		Vigile v = Carte.vigile(p);
		if (action.equals("chiedi") && v.domanda() < 0 && manca(p).isEmpty()) {
			Carte.salva(p, v.chiede(day));
			p.level().playSound(null, p.blockPosition(), ArmiSuoni.TIMBRO, SoundSource.PLAYERS, 0.7f, 1);
		} else if (action.equals("turno") && v.decreto() >= 0 && v.turno() != day && apre(day, hour)) {
			Carte.salva(p, v.comincia(day));
			guida(p);
			p.sendSystemMessage(Component.translatable(T + "comincia").withStyle(ChatFormatting.AQUA));
		} else if (action.equals("prossimo") && v.inTurno(day)) {
			guida(p);
		} else if (action.startsWith("dice/")) {
			Fermo f = DAVANTI.remove(p.getUUID());
			if (f != null && f.giorno == day && v.inTurno(day)) {
				risponde(p, v, f, action.substring(5));
			}
		}
	}

	static boolean apre(long day, double hour) {
		return Calendario.giornata(day, Caccia.sospesa.test(day)).si() && hour >= Vigile.DALLE && hour < Vigile.ALLE;
	}

	/** The navigator goes to the nearest who has not been asked; with nobody about, to where the friends of the section go. */
	private static void guida(ServerPlayer p) {
		int[] at = Altri.vicino(p.getX(), p.getZ(), 20);
		if (at == null) {
			Uscite.Meta near = Uscite.mete().stream().min(java.util.Comparator.comparingDouble(m -> Math.hypot(m.postaX() - p.getX(), m.postaZ() - p.getZ()))).orElseThrow();
			at = new int[] {near.postaX(), near.postaZ()};
		}
		Pagine.portami(p, Component.translatable(T + "ronda"), at[0], at[1]);
	}

	private static void risponde(ServerPlayer p, Vigile v, Fermo f, String said) {
		VISTI.add(f.giorno + "/" + f.chi + "/" + p.getUUID());
		boolean right = f.carte.giusto().name().equalsIgnoreCase(said);
		Vigile next = v.controllo(right);
		Carte.salva(p, next);
		boolean fine = f.carte.giusto() == Verifica.Esito.IN_REGOLA;
		p.sendSystemMessage(Component.translatable(T + (right ? fine ? "giusto.regola" : "giusto.verbale" : fine ? "sbagliato.regola" : "sbagliato.altro"), f.nome, Component.translatable(f.carte.giusto().key())).withStyle(right ? ChatFormatting.GREEN : ChatFormatting.YELLOW));
		Resident r = ResidentsFeature.resident(f.chi);
		if (r != null) {
			r.relation(p.getUUID()).changeAffinity(right && fine ? 2 : right ? -1 : fine ? -5 : 1);
			ResidentsFeature.markDirty();
			CittadinoEntity e = ResidentsFeature.director().entityOf(r.id());
			if (e != null) {
				e.gesture(right || !fine ? Gesto.SALUTA : Gesto.MANO_A_CARCIOFO);
			}
		}
		Pagine.chiudi(p);
		if (next.fatti() >= Vigile.CONTROLLI) {
			EconomyService.earn(p, Vigile.RIMBORSO, false, "trapani_mafia.ledger.guardia_volontaria", "");
			FactionsFeature.setProfile(p, FactionsFeature.profile(p).withReputation(Profile.CITY, 2));
			PhoneService.notify(p, Component.translatable(T + "nucleo"), "caccia", Component.translatable(T + "sms.fine." + Math.floorMod(next.servizi(), 3), next.servizi()));
		} else {
			guida(p);
		}
	}

	/** Every five seconds, for each player: the Prefect has signed; or takes it back from who has been charged. */
	static void tick(ServerPlayer p, long day, double hour) {
		Vigile v = Carte.vigile(p);
		if (v.domanda() < 0 || hour < 9 || !Parte.CACCIA.acceso()) {
			return;
		}
		if (!manca(p).isEmpty()) {
			Carte.salva(p, v.revocato());
			PhoneService.notify(p, Component.translatable("trapani_mafia.armi.prefettura"), "caccia", Component.translatable(T + "sms.revocato"));
		} else if (v.decreto() < 0 && day >= v.domanda() + Vigile.ATTESA) {
			Carte.salva(p, v.firmato(day));
			PhoneService.notify(p, Component.translatable("trapani_mafia.armi.prefettura"), "caccia", Component.translatable(T + "sms.decreto"));
		}
	}
}
