package it.trapanimafia.quotidiano.sportelli;

import it.trapanimafia.core.Oggi;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.economy.Money;
import it.trapanimafia.phone.Agenda;
import it.trapanimafia.quotidiano.Dati;
import it.trapanimafia.quotidiano.QuotidianoSuoni;
import it.trapanimafia.quotidiano.Vita;
import it.trapanimafia.quotidiano.sportelli.Caso.Errore;
import it.trapanimafia.quotidiano.sportelli.Sede.Tipo;
import it.trapanimafia.quotidiano.sportelli.Uffici.Aperto;
import it.trapanimafia.quotidiano.sportelli.Uffici.Sportello;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.sanita.Custodi;
import it.trapanimafia.world.gen.CityHash;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * A morning on the other side of the glass (phase 32 [AD-64]), for who has won the place: the last window is theirs, eight people come one after the other with their papers, one stamps or says kindly what is missing. Who sends back
 * somebody who had everything sees them again the day after, and hears it. Server thread.
 */
final class DietroIlVetro implements DialogueOptions.Provider {
	private static final class Turno {
		final String sede;
		final int finestra;
		final long seme;
		int n, giuste;
		long da, uscito = -1;
		String detto;

		Turno(String sede, int finestra, long seme, long now) {
			this.sede = sede;
			this.finestra = finestra;
			this.seme = seme;
			this.da = now;
		}
	}

	static final String KIND = "vetro", T = "trapani_mafia.vetro.";
	private static final Oggi FATTO = new Oggi("turno_sportello");
	private static final Map<UUID, Turno> TURNI = new HashMap<>();

	private DietroIlVetro() {
	}

	static void clear() {
		TURNI.clear();
	}

	private static int quanti() {
		return Dati.intero("sportelli", "turno", "persone");
	}

	/** Whether a player is at a window of an office now, and which: that one belongs to nobody else. */
	static int finestra(String sede) {
		return TURNI.values().stream().filter(t -> t.sede.equals(sede)).mapToInt(t -> t.finestra).findFirst().orElse(-1);
	}

	static void register() {
		DialogueOptions.register(new DietroIlVetro());
		net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> { // the chair is free again, and one may sit down again the same day
			Turno t = TURNI.remove(handler.player.getUUID());
			if (t != null) {
				Custodi.lascia(chiave(handler.player, t));
				FATTO.put(handler.player.getUUID(), -1L);
			}
		});
		Pagine.register(KIND, new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				Turno t = TURNI.get(p.getUUID());
				if (t == null) {
					return null;
				}
				long day = Vita.giorno(p);
				Caso c = Caso.di(t.seme, t.n);
				return c.pagina(t.n, quanti(), Agenda.breve(day), Agenda.breve(day + c.giorni()), t.detto);
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				Turno t = TURNI.get(p.getUUID());
				if (t != null) {
					decide(p, t, action);
				}
			}
		});
	}

	private static void decide(ServerPlayer p, Turno t, String what) {
		Caso c = Caso.di(t.seme, t.n);
		boolean right = c.errore().key().equals(what);
		boolean slow = p.level().getGameTime() - t.da > 20L * Dati.intero("sportelli", "turno", "secondi");
		CittadinoEntity who = Vita.al(chiave(p, t));
		if (what.equals(Errore.NESSUNO.key())) {
			Vita.suona(p, QuotidianoSuoni.TIMBRO, 1, 1);
		}
		if (who != null) {
			who.gesture(right ? Gesto.INCHINO : Gesto.MANO_A_CARCIOFO);
			Vita.dice(who, "vetro.dice." + (right ? what.equals(Errore.NESSUNO.key()) ? "grazie" : "capito" : c.errore() == Errore.NESSUNO ? "avevo_tutto" : "tanto_meglio"));
			if (right) {
				Vita.affetto(p, who.resident(), 1);
			}
		}
		t.giuste += right ? 1 : 0;
		t.detto = T + (right ? slow ? "giusto_lento" : "giusto" : "sbagliato." + c.errore().key());
		Custodi.lascia(chiave(p, t));
		t.n++;
		t.da = p.level().getGameTime();
		if (t.n >= quanti()) {
			finisce(p, t);
		}
	}

	private static void finisce(ServerPlayer p, Turno t) {
		TURNI.remove(p.getUUID());
		Pagine.chiudi(p);
		long all = (long) Dati.numero("sportelli", "turno", "paga"), wage = all / 2 + all / 2 * t.giuste / quanti();
		EconomyService.earn(p, wage, true, "trapani_mafia.ledger.turno_sportello", "Trapani");
		InAula.metti(p, InAula.di(p).turno(t.giuste));
		Vita.scrive(p, ChatFormatting.GREEN, "vetro.fine", t.giuste, quanti(), Money.format(wage));
	}

	private static String chiave(ServerPlayer p, Turno t) {
		return KIND + "/" + p.getUUID().toString().substring(0, 8) + "/" + t.n;
	}

	/** Every second: who is next comes to the glass; who gets up from the chair has a little while to come back. */
	static void tick(ServerLevel city, ServerPlayer p, long day, double hour) {
		Turno t = TURNI.get(p.getUUID());
		if (t == null) {
			return;
		}
		Aperto a = Uffici.aperto(t.sede);
		if (a == null || !a.fila.aperto(hour) || t.finestra >= a.sportelli.size()) {
			TURNI.remove(p.getUUID());
			Vita.scrive(p, ChatFormatting.GRAY, "vetro.chiuso");
			return;
		}
		Sportello s = a.sportelli.get(t.finestra);
		double far = Math.hypot(p.getX() - s.dietro().x() - 0.5, p.getZ() - s.dietro().z() - 0.5);
		if (far > 2.6) {
			t.uscito = t.uscito < 0 ? city.getGameTime() : t.uscito;
			if (city.getGameTime() - t.uscito > 20 * 40) {
				TURNI.remove(p.getUUID());
				Custodi.lascia(chiave(p, t));
				Vita.scrive(p, ChatFormatting.GRAY, "vetro.andato");
			} else if (city.getGameTime() % 100 < 20) {
				Vita.sotto(p, ChatFormatting.GOLD, "vetro.torna");
			}
			return;
		}
		boolean back = t.uscito >= 0 || t.n == 0 && t.detto == null && city.getGameTime() - t.da < 25;
		t.uscito = -1;
		Custodi.tiene(city, chiave(p, t), 1_400, Custodi.ADULTI, s.davanti().x(), s.davanti().y(), s.davanti().z(), s.davanti().way(), null, null, null, null);
		if (back) {
			Pagine.mostra(p, KIND + ":");
		}
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		if (InAula.di(p).assunto() && !TURNI.containsKey(p.getUUID()) && Custodi.ruolo(r.id()).equals("impiegato") && Uffici.lavora(npc) != null && Uffici.lavora(npc).sede.tipo() == Tipo.ANAGRAFE) {
			out.add(new DialogueOptions.Option("vetro/turno", Component.translatable(T + "opzione"), 5));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		Aperto a = id.equals("vetro/turno") ? Uffici.lavora(npc) : null;
		if (a == null || !InAula.di(p).assunto()) {
			return null;
		}
		long day = Vita.giorno(p);
		if (FATTO.getOrDefault(p.getUUID(), -1L) == day) {
			return DialogueOptions.Reply.of(Spoken.key(T + "domani"));
		}
		if (!a.fila.distribuisce(Vita.ora(p)) || finestra(a.sede.id()) >= 0) {
			return DialogueOptions.Reply.of(Spoken.key(T + "tardi"));
		}
		FATTO.put(p.getUUID(), day);
		int window = a.sportelli.size() - 1;
		TURNI.put(p.getUUID(), new Turno(a.sede.id(), window, CityHash.mix(p.getUUID().getLeastSignificantBits() ^ day * 31), p.level().getGameTime()));
		a.fila.chiude(window);
		return new DialogueOptions.Reply(Spoken.key(T + "siediti", window + 1), true);
	}
}
