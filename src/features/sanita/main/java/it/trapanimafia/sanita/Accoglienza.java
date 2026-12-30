package it.trapanimafia.sanita;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.ModLang;
import it.trapanimafia.core.Scelte;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.economy.Money;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.sim.Seating;
import it.trapanimafia.sanita.Condizione.Esame;
import it.trapanimafia.sanita.Percorso.Fase;
import it.trapanimafia.sanita.Percorso.Tappa;
import it.trapanimafia.sanita.Personale.Ruolo;
import it.trapanimafia.sanita.Reparti.Posto;
import it.trapanimafia.sanita.Reparti.Sala;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.gen.interior.Ospedale.Stanza;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * What happens to a player from the door of the hospital on (phase 27 [OS-7…OS-12, OS-28]): the number and the wait, somebody who listens, the examinations, what it was in plain words, some hours or some
 * days in a bed, the letter. On one's feet one goes from a room to the next and talks to who is there; on a stretcher one is taken, and sees the ceilings go by. Whatever one does one gets out of it
 * well, and nothing one had is lost. Server thread.
 */
public final class Accoglienza {
	/** What one pays for a white code, in cents: nothing for the others. */
	static final long TICKET = 2_500;
	/** How near one must come to who waits for one; after how many ticks there it begins by itself; how far away is gone, and for how long. */
	private static final double DAVANTI = 2.8, LONTANO = 95;
	private static final int DA_SOLO = 50, ANDATO = 400;
	/** The eyes shut between one scene and the next, and when in it one is moved. */
	private static final int STACCO = 44, MOSSO = 16;

	/** Somebody in a hospital: how far they have come. */
	static final class Permanenza {
		final UUID chi;
		final Presidio dove;
		final String condizione, numero;
		final int codice;
		/** Brought in on a stretcher. */
		final boolean portato;
		final List<Tappa> tappe;
		int k;
		/** Since when this step goes on, or is waited for; how long it goes on once it has begun. */
		long da;
		int dura, davanti, minuti;
		boolean dentro;
		Sala sala;
		Posto posto;
		BarellaEntity letto;
		/** Where one lies, for who is taken into the ring; how long one has been before who waits; since when one is far away. */
		double lx, ly, lz;
		int fermo, momento = -1;
		long via = Long.MIN_VALUE;
		boolean paura, chiesto;
		/** How many days one is kept; the minutes it took to get here, 0 where they do not count. */
		int giorni, minuti118;
		/** Whether one has been told what comes, and has not answered yet. */
		boolean avvisato, aspetta;
		/** What they have booked, for who has not come through the emergency room; null for the others. */
		Cup.Prenotazione cup;

		/** The steps of the giving of blood are those of a blood test, but longer. */
		boolean dono() {
			return cup != null && cup.servizio().equals("sangue");
		}

		Permanenza(UUID who, Presidio where, Condizione c, boolean carried, String slip) {
			this(who, where, c, carried, slip, false);
		}

		Permanenza(UUID who, Presidio where, Condizione c, boolean carried, String slip, boolean onward) {
			giorni = c.giorni();
			chi = who;
			dove = where;
			condizione = c.id();
			codice = c.livello();
			portato = carried;
			numero = slip;
			tappe = Percorso.di(c, carried, onward);
		}

		/** Somebody who has booked, or has come for the tests: on their feet, by other steps (phase 27 [OS-35, OS-36]). */
		Permanenza(UUID who, Presidio where, String slip, Cup.Prenotazione booked) {
			chi = who;
			dove = where;
			condizione = "controllo";
			codice = 5;
			portato = false;
			numero = slip;
			cup = booked;
			tappe = Percorso.prenotata(booked.servizio());
		}

		Condizione cosa() {
			return Condizione.di(condizione);
		}

		Tappa tappa() {
			return tappe.get(Math.min(k, tappe.size() - 1));
		}
	}

	private static final Map<UUID, Permanenza> DENTRO = new HashMap<>();
	private static int slip;

	private Accoglienza() {
	}

	static void clear() {
		DENTRO.clear();
	}

	static Permanenza di(ServerPlayer p) {
		return DENTRO.get(p.getUUID());
	}

	/** Whether a player is in the hands of a hospital. */
	static boolean inCorso(ServerPlayer p) {
		return DENTRO.containsKey(p.getUUID());
	}

	/** Which one, empty for none. */
	static String dove(ServerPlayer p) {
		return SaluteServer.di(p).affidato();
	}

	/** The rooms where somebody is needed now, whatever the hour. */
	static Set<Sala> servono(Presidio p) {
		Set<Sala> out = new HashSet<>();
		for (Permanenza o : DENTRO.values()) {
			if (o.dove == p && o.sala != null) {
				out.add(o.sala);
			}
		}
		return out;
	}

	/** The beds given to players. */
	static Set<Posto> occupati(Presidio p) {
		Set<Posto> out = new HashSet<>();
		for (Permanenza o : DENTRO.values()) {
			if (o.dove == p && o.posto != null) {
				out.add(o.posto);
			}
		}
		return out;
	}

	private static long giorno(ServerPlayer p) {
		return CityCalendar.day(p.level().getServer().overworld().getOverworldClockTime());
	}

	private static double ora(ServerPlayer p) {
		return CityCalendar.hour(p.level().getServer().overworld().getOverworldClockTime());
	}

	private static Component t(String key, Object... args) {
		return Component.translatable("trapani_mafia.ospedale." + key, args);
	}

	// ------------------------------------------------------------------ coming in

	/** At the desk, on one's own feet. Without anything one asks for a look over: a white number like any other. */
	static void triage(ServerPlayer p, Presidio where) {
		Salute s = SaluteServer.di(p);
		Condizione c = s.cosa() == null || s.curato() ? Condizione.di("controllo") : s.cosa();
		if (inCorso(p) || c == null) {
			return;
		}
		if (s.vuole(Tutela.SENZA_CURE)) {
			riassunto(p, c.id());
			return;
		}
		double hour = ora(p);
		Permanenza o = new Permanenza(p.getUUID(), where, c, false, TriageSala.numero(hour, slip++));
		TriageSala.Attesa wait = TriageSala.attesa(where.id(), giorno(p), hour, c.livello());
		o.minuti = wait.minuti();
		o.davanti = wait.davanti();
		int longer = InPiazza.minuti(where.id(), giorno(p), hour, c.livello(), o.minuti);
		if (longer > o.minuti) { // the plan for the great emergencies
			o.minuti = longer;
			p.sendSystemMessage(t("triage.maxi").copy().withStyle(ChatFormatting.YELLOW));
		}
		o.da = p.level().getGameTime();
		DENTRO.put(p.getUUID(), o);
		SaluteServer.metti(p, s.affidata(where.id()));
		p.sendSystemMessage(t("codice", o.numero, c.livello(), t("colore." + TriageSala.NOMI[c.livello()])).copy().withColor(TriageSala.COLORI[c.livello()]));
		p.sendSystemMessage(c.livello() <= 1 ? t("subito") : t("attesa", o.davanti, o.minuti));
		if (Cure.di(p).biglietto() >= giorno(p) - 1) {
			p.sendSystemMessage(t("triage.biglietto").copy().withStyle(ChatFormatting.GRAY));
		} else if (c.livello() >= 5 && Territorio.guardiaAperta(giorno(p), hour)) { // for so little there is somebody next door
			p.sendSystemMessage(t("triage.guardia").copy().withStyle(ChatFormatting.GRAY));
		}
		passa(p, o, 0);
	}

	/** Who has booked is at the desk: they are given a number of the surgeries, and few are before them. */
	static void prenotata(ServerPlayer p, Presidio where, Cup.Prenotazione b) {
		if (inCorso(p)) {
			return;
		}
		Permanenza o = new Permanenza(p.getUUID(), where, TriageSala.numero(ora(p), slip++), b);
		int some = Math.floorMod(p.getUUID().hashCode() + (int) b.giorno() * 7, 5);
		o.davanti = o.dono() ? some / 3 : 1 + some;
		o.minuti = o.dono() ? 3 + some : 5 + 4 * some;
		DENTRO.put(p.getUUID(), o);
		p.sendSystemMessage(t("cup.numero", o.numero, titolo(o, o.tappe.getLast()), o.minuti).copy().withStyle(ChatFormatting.AQUA));
		passa(p, o, 0);
	}

	/** Through the door, on a stretcher; or on foot with the crew, where no ambulance could come. */
	static void arriva(ServerPlayer p, Soccorso s, boolean piedi) {
		Soccorsi.sveglia(p);
		Condizione c = Condizione.di(s.condizione);
		entra(p, s.dove.verso(), s.condizione, ReteTempo.conta(c) ? s.minuti() : 0, s.dove.palermo());
	}

	/** One has not waited: one wakes up there. */
	static void salta(ServerPlayer p, Soccorso s) {
		Condizione c = SaluteServer.di(p).cosa();
		Presidio to = s != null ? s.dove.verso() : Destinazione.scegli(c == null ? Condizione.di("svenimento") : c, p.getX(), p.getZ(), giorno(p)).verso();
		entra(p, to, SaluteServer.di(p).condizione());
	}

	/** One had left the game meanwhile: whoever was in a bed is in it again, whoever was on their feet has been seen to. */
	static void riprende(ServerPlayer p) {
		Presidio to = Presidio.di(SaluteServer.di(p).affidato());
		fuori(p, to == null ? Presidio.di(Presidio.TRAPANI) : to, SaluteServer.di(p).condizione());
	}

	static void esce(ServerPlayer p) {
		Permanenza o = DENTRO.remove(p.getUUID());
		if (o != null && o.letto != null) {
			o.letto.discard();
		}
	}

	private static void entra(ServerPlayer p, Presidio to, String condition) {
		entra(p, to, condition, 0, false);
	}

	private static void entra(ServerPlayer p, Presidio to, String condition, int minutes, boolean onward) {
		ServerLevel city = TrapaniWorld.level(p.level().getServer());
		Condizione c = Condizione.di(condition);
		if (city == null) {
			return;
		}
		if (c == null || Reparti.sale(to).isEmpty()) { // the plan is not ready: everything in one go
			fuori(p, to, condition);
			return;
		}
		p.setHealth(Math.max(p.getHealth(), Svenimento.TENUTO));
		Permanenza o = new Permanenza(p.getUUID(), to, c, true, TriageSala.numero(ora(p), slip++), onward);
		if (minutes > 0) { // the sooner one is there, the sooner one is out
			o.minuti118 = minutes;
			o.giorni = ReteTempo.esito(minutes).giorni;
			p.sendSystemMessage(t("tempo", minutes, Component.translatable(ReteTempo.esito(minutes).key())).copy().withStyle(ChatFormatting.AQUA));
		}
		DENTRO.put(p.getUUID(), o);
		SaluteServer.metti(p, SaluteServer.di(p).affidata(to.id()));
		p.stopRiding();
		int[] ps = to.ps();
		if (Math.hypot(p.getX() - to.x(), p.getZ() - to.z()) > 160) { // so that its rooms are there when the eyes open
			p.teleportTo(city, ps[0] + 0.5, CityTerrain.standY(ps[0] + 0.5, ps[1] + 0.5) + 0.1, ps[1] + 0.5, Set.of(), p.getYRot(), 0f, true);
		}
		passa(p, o, 0);
	}

	// ------------------------------------------------------------------ from one step to the next

	/** Goes to a step: looks for its room; on a stretcher one shuts the eyes and is there. */
	private static void passa(ServerPlayer p, Permanenza o, int k) {
		libera(p, o);
		o.k = k;
		o.da = p.level().getGameTime();
		o.dentro = false;
		o.fermo = 0;
		o.momento = -1;
		o.chiesto = false;
		if (k >= o.tappe.size()) {
			fine(p, o);
			return;
		}
		Tappa now = o.tappa();
		if ((now.fase() == Fase.OPERAZIONE || now.fase() == Fase.TRASFERIMENTO) && !o.avvisato) {
			o.avvisato = true;
			if (!SaluteServer.di(p).vuole(Tutela.SENZA_AVVISI)) {
				avvisa(p, o, now);
				return;
			}
		}
		o.sala = sala(o, now);
		o.posto = o.sala == null ? null : posto(o, now);
		o.dura = o.dono() && now.fase() == Fase.ESAME ? Donatori.DURA : now.fase() == Fase.ATTESA ? TriageSala.ticks(o.minuti) : now.fase() == Fase.RICOVERO ? o.giorni * Degenza.giornoTick() : Percorso.dura(now, o.cosa());
		if (now.fase() == Fase.ATTESA && o.dura <= 0) {
			passa(p, o, k + 1);
			return;
		}
		if (now.fase() == Fase.TRASFERIMENTO) {
			SaluteServer.stacco(p, 200, t("palermo.titolo"), t("palermo.strada", ReteTempo.palermo(o.dove)));
		} else if (o.portato || now.fase() == Fase.OPERAZIONE || now.fase() == Fase.RICOVERO) {
			SaluteServer.stacco(p, STACCO, titolo(o, now), Component.literal(o.dove.nome()));
		} else if (now.fase() != Fase.ATTESA && now.fase() != Fase.RISULTATI && o.sala != null) {
			int[] at = o.posto == null ? new int[] {o.sala.x(), o.sala.z()} : o.posto.davanti(1);
			p.sendSystemMessage(t("vai", o.numero, titolo(o, now)).copy().withStyle(ChatFormatting.AQUA));
			Pagine.portami(p, titolo(o, now), at[0], at[1]);
			suono(p, SanitaSuoni.CHIAMATA, 0.8f);
		} else {
			o.dentro = true;
		}
	}

	/** What comes may be more than somebody wants to see: they say so before, and may skip it (phase 27 [OS-20, OS-49]). */
	private static void avvisa(ServerPlayer p, Permanenza o, Tappa now) {
		o.aspetta = true;
		o.dentro = true;
		UUID id = p.getUUID();
		Scelte.chiedi(p, t("avviso.titolo"), t(now.fase() == Fase.TRASFERIMENTO ? "avviso.palermo" : "avviso.sala"), List.of(new Scelte.Opzione(t("avviso.vedo"), q -> {
			Permanenza r = DENTRO.get(id);
			if (r != null && r.aspetta) {
				r.aspetta = false;
				passa(q, r, r.k);
			}
		}), Scelte.Opzione.esce(t("avviso.salto"), q -> {
			Permanenza r = DENTRO.get(id);
			if (r != null && r.aspetta) {
				r.aspetta = false;
				q.sendSystemMessage(t("avviso.saltato").copy().withStyle(ChatFormatting.GRAY));
				passa(q, r, r.k + 1);
			}
		})));
	}

	/** The words for a step: where one is called to. */
	private static Component titolo(Permanenza o, Tappa now) {
		if (o.cup != null && Cup.servizio(o.cup.servizio()) != null && now.fase() != Fase.ATTESA) {
			return Component.translatable(Cup.servizio(o.cup.servizio()).key());
		}
		if (now.fase() == Fase.ESAME) {
			return t("esame." + now.esame().key());
		}
		if (now.fase() == Fase.RICOVERO && o.sala != null) {
			return t("stanza", Component.translatable("trapani_mafia.reparto." + o.sala.reparto()), o.sala.piano(), o.sala.numero());
		}
		return t("tappa." + now.fase().name().toLowerCase(java.util.Locale.ROOT));
	}

	private static Sala sala(Permanenza o, Tappa now) {
		int[] ps = o.cup != null ? o.dove.ingresso() : o.dove.ps();
		if (o.cup != null && (now.fase() == Fase.VISITA || now.fase() == Fase.ESITO)) {
			return SportelloCup.stanza(o.dove, o.cup.servizio());
		}
		if (now.fase() == Fase.RICOVERO) {
			String ward = Percorso.reparto(o.cosa(), o.dove);
			if (o.cosa().rete().equals("cuore")) { // watched over, by the monitors
				Sala watched = Reparti.sale(o.dove).stream().filter(s -> s.stanza() == Stanza.UTIC && !s.pezzi("letto_ospedale").isEmpty()).findFirst().orElse(null);
				if (watched != null) {
					return watched;
				}
			}
			return Reparti.reparto(o.dove, ward).stream().filter(s -> s.stanza() == Stanza.DEGENZA && !s.pezzi("letto_ospedale").isEmpty()).findFirst().orElse(null);
		}
		if (now.fase() == Fase.OPERAZIONE && o.cosa().rete().equals("cuore")) {
			Sala room = Reparti.sale(o.dove).stream().filter(s -> s.stanza() == Stanza.EMODINAMICA && pezzo(o, now, s) != null).findFirst().orElse(null);
			if (room != null) {
				return room;
			}
		}
		for (Stanza want : now.dove(o.portato ? Math.min(o.codice, 2) : Math.max(o.codice, 3))) {
			List<Sala> all = Reparti.per(o.dove, want, ps[0], ps[1]);
			List<Sala> fit = all.stream().filter(s -> now.fase() == Fase.ATTESA || now.fase() == Fase.RISULTATI || pezzo(o, now, s) != null).toList();
			if (!fit.isEmpty()) {
				// two surgeries: one each in turn
				return want == Stanza.VISITA ? fit.get(Math.floorMod(o.numero.hashCode(), Math.min(2, fit.size()))) : fit.getFirst();
			}
		}
		return null;
	}

	/** What a step is done on: the bed, the couch, the machine; null where the room has none. */
	private static Posto pezzo(Permanenza o, Tappa now, Sala s) {
		String[] ids = switch (now.fase()) {
			case ATTESA, RISULTATI -> new String[0];
			case VISITA, ESITO -> new String[] {"letto_ospedale", "lettino_medico"};
			case ESAME -> switch (now.esame()) {
				case RADIOGRAFIA -> new String[] {"tavolo_radiologico"};
				case PRELIEVO -> o.portato ? new String[] {"letto_ospedale", "poltrona_prelievi", "lettino_medico"} : new String[] {"poltrona_prelievi", "lettino_medico"};
				case ECOGRAFIA -> new String[] {"lettino_medico"};
				case TAC -> new String[] {"tac_lettino"};
				case ELETTROCARDIOGRAMMA -> new String[] {"letto_ospedale", "lettino_medico"};
			};
			case OSSERVAZIONE, RICOVERO -> new String[] {"letto_ospedale"};
			case OPERAZIONE -> new String[] {"tavolo_operatorio"};
			case TRASFERIMENTO -> new String[] {"letto_ospedale", "lettino_medico"};
		};
		for (String id : ids) {
			Posto at = s.primo(id);
			if (at != null) {
				return at;
			}
		}
		return null;
	}

	/** The place one is given: in a room with more beds the first that no other player has. */
	private static Posto posto(Permanenza o, Tappa now) {
		if (now.fase() == Fase.OSSERVAZIONE || now.fase() == Fase.RICOVERO) {
			Set<Posto> taken = occupati(o.dove);
			for (Sala s : now.fase() == Fase.OSSERVAZIONE ? Reparti.per(o.dove, Stanza.OSSERVAZIONE, o.dove.ps()[0], o.dove.ps()[1]) : o.sala.stanza() == Stanza.UTIC ? List.of(o.sala) : Reparti.reparto(o.dove, o.sala.reparto()).stream().filter(q -> q.stanza() == Stanza.DEGENZA).toList()) {
				for (Posto bed : s.pezzi("letto_ospedale")) {
					if (!taken.contains(bed)) {
						o.sala = s;
						return bed;
					}
				}
			}
		}
		return pezzo(o, now, o.sala);
	}

	/** Out of the bed, off the chair. */
	private static void libera(ServerPlayer p, Permanenza o) {
		if (o.letto != null) {
			if (p.getVehicle() == o.letto) {
				p.stopRiding();
			}
			o.letto.discard();
			o.letto = null;
		} else if (o.dentro && p.isPassenger()) {
			p.stopRiding();
		}
		o.posto = null;
	}

	/** Lies down on something; or sits, where one is given a chair. */
	private static void sistema(ServerLevel city, ServerPlayer p, Permanenza o) {
		Posto at = o.posto;
		if (at == null) {
			return;
		}
		p.stopRiding();
		if (at.pezzo().equals("poltrona_prelievi")) {
			int[] by = at.davanti(1);
			p.teleportTo(city, by[0] + 0.5, at.y(), by[1] + 0.5, Set.of(), Coricato.guarda(at.way()), 0f, true);
			Seating.sit(city, new BlockPos(at.x(), at.y(), at.z()), p, 0.1);
			return;
		}
		double[] m = Coricato.mezzo(at);
		if (p.distanceToSqr(m[0], at.y(), m[1]) > 64) {
			int[] by = at.davanti(1);
			p.teleportTo(city, by[0] + 0.5, at.y(), by[1] + 0.5, Set.of(), Coricato.guarda(at.way()), 0f, true);
		}
		o.letto = Turni.letto(city, at);
		o.lx = m[0];
		o.ly = at.y();
		o.lz = m[1];
		if (o.letto != null) {
			p.startRiding(o.letto, true, true);
			// the eyes towards the feet, and up: the ceiling, the lamp, who leans over
			p.forceSetRotation(Coricato.yaw(at) + 180f, false, -42f, false);
		}
	}

	// ------------------------------------------------------------------ every tick

	static void tick(ServerLevel city) {
		for (Iterator<Permanenza> i = List.copyOf(DENTRO.values()).iterator(); i.hasNext(); ) {
			Permanenza o = i.next();
			ServerPlayer p = city.getServer().getPlayerList().getPlayer(o.chi);
			if (p == null || p.level() != city) {
				if (o.letto != null) {
					o.letto.discard();
				}
				DENTRO.remove(o.chi);
				if (p != null) { // gone to another world on their own feet: nobody waits for them
					SaluteServer.metti(p, SaluteServer.di(p).affidata(""));
				}
				continue;
			}
			passo(city, p, o);
		}
	}

	private static void passo(ServerLevel city, ServerPlayer p, Permanenza o) {
		long now = city.getGameTime();
		int gone = (int) (now - o.da);
		Tappa step = o.tappa();
		if (o.aspetta) {
			if (gone > 400) { // no answer: they are spared it
				o.aspetta = false;
				passa(p, o, o.k + 1);
			}
			return;
		}
		boolean carried = o.portato || step.fase() == Fase.OPERAZIONE || step.fase() == Fase.TRASFERIMENTO || step.fase() == Fase.RICOVERO;
		if (o.letto != null) {
			o.letto.resta();
		}
		if (!o.dentro && carried) { // the eyes are shut: one is moved, and they open again
			if (gone == MOSSO) {
				sistema(city, p, o);
			}
			if (gone >= STACCO - 6) {
				o.dentro = true;
				o.da = now;
			}
			return;
		}
		if (!o.dentro) {
			cammina(city, p, o, now);
			return;
		}
		if (!carried && lontanato(p, o, now)) {
			return;
		}
		if (o.letto != null && p.getVehicle() != o.letto && !alzato(city, p, o, step, gone)) {
			return;
		}
		if (o.portato || step.fase() != Fase.ATTESA && step.fase() != Fase.RISULTATI) {
			scena(city, p, o, step, gone);
		} else {
			attende(p, o, step, gone);
		}
		if (o.dentro && DENTRO.get(o.chi) == o && o.tappa() == step && now - o.da >= o.dura) {
			passa(p, o, o.k + 1);
		}
	}

	/** On the way to the next room: once one is there and stops, it begins, also if there is nobody to talk to. */
	private static void cammina(ServerLevel city, ServerPlayer p, Permanenza o, long now) {
		if (lontanato(p, o, now)) {
			return;
		}
		if (o.sala == null || o.posto == null) { // this hospital has no such room: they do without
			passa(p, o, o.k + 1);
			return;
		}
		double far = Math.hypot(p.getX() - o.posto.x() - 0.5, p.getZ() - o.posto.z() - 0.5);
		boolean there = far < DAVANTI && Math.abs(p.getY() - o.posto.y()) < 2;
		o.fermo = there && !p.isPassenger() ? o.fermo + 1 : 0;
		if (now % 20 == 0) {
			p.sendOverlayMessage(there ? t("un_momento") : t("cammina", o.numero, titolo(o, o.tappa()), (int) far));
		}
		if (o.fermo >= DA_SOLO) {
			comincia(city, p, o);
		}
	}

	/** Who waits for one has been spoken to, or one has stood there long enough. */
	static void comincia(ServerLevel city, ServerPlayer p, Permanenza o) {
		if (o.dentro || o.portato) {
			return;
		}
		o.dentro = true;
		o.da = city.getGameTime();
		Fase f = o.tappa().fase();
		if (f == Fase.VISITA || f == Fase.ESITO) { // one sits down before the desk, if there is a chair
			Posto chair = o.sala.sedie().stream().filter(s -> !s.pezzo().isEmpty()).findFirst().orElse(null);
			if (chair != null && !p.isPassenger()) {
				Seating.sit(city, new BlockPos(chair.x(), chair.y(), chair.z()), p, 0.1);
			}
			return;
		}
		sistema(city, p, o);
	}

	/** Whoever goes away loses their number: nobody runs after them. */
	private static boolean lontanato(ServerPlayer p, Permanenza o, long now) {
		if (Math.hypot(p.getX() - o.dove.ps()[0], p.getZ() - o.dove.ps()[1]) < LONTANO || o.cup != null && Math.hypot(p.getX() - o.dove.ingresso()[0], p.getZ() - o.dove.ingresso()[1]) < LONTANO || o.sala != null && Math.hypot(p.getX() - o.sala.x(), p.getZ() - o.sala.z()) < LONTANO) {
			o.via = Long.MIN_VALUE;
			return false;
		}
		if (o.via == Long.MIN_VALUE) {
			o.via = now;
			p.sendSystemMessage(t("torna", o.numero).copy().withStyle(ChatFormatting.YELLOW));
		}
		if (now - o.via < ANDATO) {
			return false;
		}
		libera(p, o);
		DENTRO.remove(o.chi);
		SaluteServer.metti(p, SaluteServer.di(p).affidata(""));
		p.sendSystemMessage(t("andato", o.numero).copy().withStyle(ChatFormatting.GRAY));
		return true;
	}

	/** One has got up from where one lay: from an examination it is over sooner; from a bed one is asked whether one wants to go. @return whether the step goes on */
	private static boolean alzato(ServerLevel city, ServerPlayer p, Permanenza o, Tappa step, int gone) {
		if (gone < 30) { // the key that was still down
			p.startRiding(o.letto, true, true);
			return true;
		}
		if (step.fase() != Fase.OSSERVAZIONE && step.fase() != Fase.RICOVERO) {
			passa(p, o, o.k + 1);
			return false;
		}
		p.startRiding(o.letto, true, true);
		if (!o.chiesto) {
			o.chiesto = true;
			UUID id = p.getUUID();
			Scelte.chiedi(p, t("firma.titolo"), t(step.fase() == Fase.RICOVERO ? "firma.ricovero" : "firma.osservazione"), List.of(Scelte.Opzione.esce(t("firma.resto"), q -> {
				Permanenza r = DENTRO.get(id);
				if (r != null) {
					r.chiesto = false;
				}
			}), new Scelte.Opzione(t("firma.passa"), q -> avanti(q, true)), new Scelte.Opzione(t("firma.vado"), q -> avanti(q, false))));
		}
		return true;
	}

	/** The days go by at once, or one signs and goes: one gets out of it well in either case. */
	private static void avanti(ServerPlayer p, boolean waits) {
		Permanenza o = DENTRO.get(p.getUUID());
		if (o == null || !o.dentro) {
			return;
		}
		if (waits) {
			SaluteServer.stacco(p, 60, t("dopo"), Component.empty());
		} else {
			p.sendSystemMessage(t("firmato").copy().withStyle(ChatFormatting.GRAY));
		}
		passa(p, o, o.tappe.size());
	}

	/** Sitting in the waiting room: the time goes by three times as fast for who has found a chair. */
	private static void attende(ServerPlayer p, Permanenza o, Tappa step, int gone) {
		if (p.isPassenger() && p.level().getGameTime() % 3 != 0) {
			o.da--;
		}
		if (gone % 20 != 0) {
			return;
		}
		double part = Math.clamp(gone / (double) Math.max(1, o.dura), 0, 1);
		if (step.fase() == Fase.RISULTATI) {
			p.sendOverlayMessage(t("risultati", (int) Math.ceil((o.dura - gone) / 20.0)));
			return;
		}
		int before = (int) Math.ceil(o.davanti * (1 - part)), minutes = (int) Math.ceil(o.minuti * (1 - part));
		p.sendOverlayMessage(t(p.isPassenger() ? "davanti" : "davanti.in_piedi", o.numero, before, minutes));
	}

	// ------------------------------------------------------------------ what one lives through

	private static void scena(ServerLevel city, ServerPlayer p, Permanenza o, Tappa step, int gone) {
		switch (step.fase()) {
			case VISITA -> {
				if (o.cup != null) {
					if (gone == 12) {
						dice(p, o, Ruolo.SPECIALISTA, "cup.visita." + o.cup.servizio());
					}
					if (gone == 92) {
						dice(p, o, Ruolo.SPECIALISTA, "cup.visita.dopo." + Math.floorMod(o.numero.hashCode(), 3));
					}
					return;
				}
				Ruolo who = o.portato ? Ruolo.ROSSO : Ruolo.VISITA;
				if (gone == 12) {
					dice(p, o, who, o.portato ? "arrivo." + Math.min(2, o.codice) : "visita." + o.condizione);
				}
				if (gone == 84) {
					dice(p, o, who, o.cosa().esami().isEmpty() ? "visita.niente_esami" : o.portato ? "arrivo.esami" : "visita.esami");
				}
				if (o.portato && gone % 24 == 0) {
					suono(p, SanitaSuoni.BIP, 0.25f);
				}
			}
			case ESAME -> esame(city, p, o, step.esame(), gone);
			case ESITO -> {
				if (gone == 12) {
					voce(p, o, o.portato ? Ruolo.ROSSO : Ruolo.VISITA, o.cosa().referto());
				}
				if (gone == 92) {
					dice(p, o, o.portato ? Ruolo.ROSSO : Ruolo.VISITA, "esito." + o.cosa().esito().key());
				}
			}
			case OSSERVAZIONE -> {
				if (gone == 20) {
					dice(p, o, Ruolo.OSSERVAZIONE, "osservazione.0");
				}
				if (gone == o.dura / 2) {
					dice(p, o, Ruolo.OSSERVAZIONE, "osservazione.1");
				}
				if (gone == o.dura - 60) {
					dice(p, o, Ruolo.OSSERVAZIONE, "osservazione.2");
				}
				if (gone % 20 == 0) {
					p.sendOverlayMessage(t("osservazione.resta", (int) Math.ceil((o.dura - gone) / 20.0)));
				}
			}
			case OPERAZIONE -> Operazione.scena(city, p, o, gone);
			case TRASFERIMENTO -> Operazione.palermo(p, o, gone);
			case RICOVERO -> reparto(city, p, o, gone);
			default -> {
			}
		}
	}

	/** The examinations, as whoever has had one remembers them: a noise, a lamp, a sentence. */
	private static void esame(ServerLevel city, ServerPlayer p, Permanenza o, Esame e, int gone) {
		Ruolo who = switch (e) {
			case RADIOGRAFIA -> Ruolo.RADIOLOGIA;
			case PRELIEVO -> o.portato ? Ruolo.ROSSO : Ruolo.PRELIEVI;
			case ECOGRAFIA -> Ruolo.ECOGRAFIA;
			case TAC -> Ruolo.TAC;
			case ELETTROCARDIOGRAMMA -> o.portato ? Ruolo.ROSSO : Ruolo.VISITA;
		};
		if (o.dono()) { // the armchair, a red ball to squeeze, the ceiling
			CittadinoEntity nurse = Turni.addetto(o.dove, Ruolo.PRELIEVI, p.getX(), p.getZ());
			Donatori.scena(p, nurse == null ? null : nurse.getUUID(), gone);
			return;
		}
		if (gone == 10) {
			dice(p, o, who, "esame." + e.key() + ".0");
		}
		if (gone == o.dura - 34) {
			dice(p, o, who, "esame." + e.key() + ".1");
		}
		switch (e) {
			case RADIOGRAFIA -> {
				if (gone == 62) {
					suono(p, SanitaSuoni.RONZIO, 0.7f);
				}
			}
			case ELETTROCARDIOGRAMMA -> {
				if (gone > 24 && gone % 18 == 0) {
					suono(p, SanitaSuoni.BIP, 0.4f);
				}
			}
			case TAC -> {
				if (gone > 44 && gone < o.dura - 40 && gone % 40 == 5) {
					suono(p, SanitaSuoni.TAC, 0.6f);
				}
				if (o.letto != null && o.posto != null) { // the couch slides into the ring, stops, comes back
					double in = Math.clamp((gone - 40) / 60.0, 0, 1) - Math.clamp((gone - (o.dura - 60)) / 44.0, 0, 1);
					double[] ahead = Coricato.verso(o.posto);
					double s = in * in * (3 - 2 * in) * 1.1;
					o.letto.porta(o.lx + ahead[0] * s, o.ly, o.lz + ahead[1] * s, Coricato.yaw(o.posto));
				}
			}
			default -> {
			}
		}
	}

	/** The days in a ward: who comes, what one hears from the bed. */
	private static void reparto(ServerLevel city, ServerPlayer p, Permanenza o, int gone) {
		Degenza.Momento now = Degenza.momento(gone);
		int day = Degenza.giorno(gone, o.giorni);
		if (gone % 20 == 0) {
			p.sendOverlayMessage(t("reparto.giorno", day, o.giorni, Degenza.orologio(Degenza.ora(gone))));
		}
		int mark = day * 10 + now.ordinal();
		if (mark == o.momento) {
			return;
		}
		o.momento = mark;
		boolean last = day == o.giorni;
		switch (now) {
			case MATTINA -> dice(p, o, Ruolo.INFERMIERE, "reparto.mattina." + day % 3);
			case GIRO -> dice(p, o, Ruolo.MEDICO, last ? "reparto.giro.ultimo" : "reparto.giro." + day % 3);
			case PRANZO -> dice(p, o, Ruolo.INFERMIERE, "reparto.pranzo." + day % 3);
			case VISITE -> visite(p, day);
			case POMERIGGIO -> p.sendSystemMessage(t("reparto.vicino." + day % 4).copy().withStyle(ChatFormatting.GRAY));
			case SERA -> p.sendSystemMessage(t("reparto.sera." + day % 3).copy().withStyle(ChatFormatting.GRAY));
			case NOTTE -> {
				p.sendSystemMessage(t("reparto.notte").copy().withStyle(ChatFormatting.DARK_GRAY));
				p.setHealth(Math.min(p.getMaxHealth(), p.getHealth() + p.getMaxHealth() / Math.max(1, o.giorni)));
			}
		}
	}

	/** Two at the most may sit by a bed: who one has been good to comes. */
	private static void visite(ServerPlayer p, int day) {
		List<String> friends = it.trapanimafia.phone.PhoneService.data(p).contacts().stream().filter(c -> c.residentId() != null && c.residentId().length() == 36).map(c -> c.name()).toList();
		if (friends.isEmpty()) {
			p.sendSystemMessage(t("reparto.visita.famiglia." + day % 2).copy().withStyle(ChatFormatting.LIGHT_PURPLE));
			return;
		}
		String who = friends.get(Math.floorMod(day * 7 + p.getUUID().hashCode(), friends.size()));
		p.sendSystemMessage(t("reparto.visita.amico." + day % 4, who).copy().withStyle(ChatFormatting.LIGHT_PURPLE));
	}

	/** Somebody of the hospital says something: over their head if they are there, and in the chat. */
	static void dice(ServerPlayer p, Permanenza o, Ruolo who, String key) {
		voce(p, o, who, "trapani_mafia.ospedale." + key);
	}

	private static void voce(ServerPlayer p, Permanenza o, Ruolo who, String key) {
		CittadinoEntity e = Turni.addetto(o.dove, who, p.getX(), p.getZ());
		if (e != null) {
			e.say(ModLang.text(ModLang.SICILIAN, key), ModLang.text(ModLang.ITALIAN, key), ModLang.text(ModLang.ENGLISH, key), 90);
			e.face(p, 100);
		}
		p.sendSystemMessage(t("dice", t("ruolo." + who.key()), Component.translatable(key)).copy().withStyle(ChatFormatting.WHITE));
	}

	static void suono(ServerPlayer p, SoundEvent what, float volume) {
		p.level().playSound(null, p.blockPosition(), what, SoundSource.BLOCKS, volume, 1f);
	}

	// ------------------------------------------------------------------ the end

	private static void fine(ServerPlayer p, Permanenza o) {
		libera(p, o);
		DENTRO.remove(o.chi);
		if (o.dono()) {
			Donatori.fatto(p);
			return;
		}
		if (o.cup != null) {
			if (o.cup.servizio().equals("analisi")) {
				Cure.metti(p, Cure.di(p).conAnalisi(giorno(p)));
				p.sendSystemMessage(t("cup.analisi").copy().withStyle(ChatFormatting.GREEN));
			} else {
				Cure.fatta(p, o.cup);
			}
			return;
		}
		dimetti(p, o.dove, o.condizione);
	}

	/** Everything in one go: at the door, looked after, with the paper in one's hand. */
	private static void fuori(ServerPlayer p, Presidio to, String condition) {
		ServerLevel city = TrapaniWorld.level(p.level().getServer());
		if (city == null) {
			return;
		}
		SaluteServer.stacco(p, Soccorso.BUIO, Component.literal(to.nome()), Component.translatable("trapani_mafia.sanita.sveglio"));
		int[] ps = to.ps(), out = Ingressi.punto(ps, 0, 2);
		p.stopRiding();
		p.teleportTo(city, out[0] + 0.5, CityTerrain.standY(out[0] + 0.5, out[1] + 0.5) + 0.1, out[1] + 0.5, Set.of(), p.getYRot(), 0f, true);
		dimetti(p, to, condition);
	}

	/** The end of it: what it was, what one pays, what is written, the letter in one's hand. */
	static void dimetti(ServerPlayer p, Presidio where, String condition) {
		Condizione c = Condizione.di(condition);
		long day = giorno(p);
		p.setHealth(Math.max(p.getHealth(), Svenimento.SVEGLIO));
		Salute s = SaluteServer.di(p).affidata("");
		if (c == null) {
			SaluteServer.metti(p, s);
			return;
		}
		long due = 0;
		if (c.livello() == 5 && Cure.di(p).biglietto() < day - 1) { // whoever is sent by a doctor does not pay
			if (EconomyService.pay(p, TICKET, "trapani_mafia.ledger.ticket_ps", where.nome())) {
				due = TICKET;
			} else { // whoever has nothing does not pay
				p.sendSystemMessage(t("esente").copy().withStyle(ChatFormatting.GRAY));
			}
		}
		s = s.curata(SaluteServer.ora(p)).ricorda(new Salute.Episodio(day, ora(p), where.id(), condition, c.livello(), c.esito().key(), c.esami().stream().map(Esame::key).toList(), due));
		if (!c.cura().isEmpty()) {
			s = s.prescritta(c.cura(), day);
		}
		SaluteServer.metti(p, s);
		p.sendSystemMessage(Component.translatable(c.referto()).withStyle(ChatFormatting.GREEN));
		if (due > 0) {
			p.sendSystemMessage(Component.translatable("trapani_mafia.sanita.ticket", Money.format(due)).withStyle(ChatFormatting.GRAY));
		}
		if (!c.cura().isEmpty()) {
			p.sendSystemMessage(t("ricetta").copy().withStyle(ChatFormatting.GRAY));
		}
		Cure.controllo(p, c);
		Referti.chiede(p);
		if (!Malori.dimesso(p, condition, where.nome())) {
			Pagine.mostra(p, PaginaSalute.LETTERA + ":0");
		}
	}

	/** Looked after where they were, or left there because they would not come. */
	static void sulPosto(ServerPlayer p, Soccorso s) {
		Condizione c = s.cosa();
		Soccorsi.sveglia(p);
		if (c != null && c.livello() >= 4) {
			SaluteServer.metti(p, SaluteServer.di(p).curata(SaluteServer.ora(p)));
			p.setHealth(Math.max(p.getHealth(), Svenimento.SVEGLIO));
			p.sendSystemMessage(Component.translatable("trapani_mafia.sanita.sul_posto").withStyle(ChatFormatting.GREEN));
		} else {
			p.sendSystemMessage(Component.translatable("trapani_mafia.sanita.rifiuto").withStyle(ChatFormatting.YELLOW));
		}
	}

	/** Who has asked not to go through all this is only told so. */
	static void riassunto(ServerPlayer p, String condition) {
		SaluteServer.stacco(p, 60, Component.translatable("trapani_mafia.sanita.curato"), Component.empty());
		p.setHealth(Math.max(p.getHealth(), Svenimento.SVEGLIO));
		SaluteServer.metti(p, SaluteServer.di(p).guarita());
		p.sendSystemMessage(Component.translatable("trapani_mafia.sanita.curato").withStyle(ChatFormatting.GREEN));
	}

	/** One of the town has been taken away: they will be back in some days. */
	static void residente(ServerLevel city, UUID who, Soccorso s) {
		Ricoveri.entra(city.getServer(), who, s.condizione, s.dove.verso().id(), s.chiamante != null && city.getPlayerByUUID(s.chiamante) != null ? s.chiamante : null);
	}

	static List<String> nomi() {
		return Presidio.tutti().stream().map(Presidio::nome).toList();
	}
}
