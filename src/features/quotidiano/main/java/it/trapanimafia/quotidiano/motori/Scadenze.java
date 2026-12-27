package it.trapanimafia.quotidiano.motori;

import it.trapanimafia.civic.Verbali;
import it.trapanimafia.core.DelMondo;
import it.trapanimafia.core.TrapaniConfig;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.economy.Money;
import it.trapanimafia.events.mobilita.PaginaMezzi;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.quotidiano.Dati;
import it.trapanimafia.quotidiano.Vita;
import it.trapanimafia.quotidiano.motori.Libretto.Carta;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.vehicles.Carburante;
import it.trapanimafia.vehicles.IncidenteLieve;
import it.trapanimafia.vehicles.Incidenti;
import it.trapanimafia.vehicles.PostoDiBlocco;
import it.trapanimafia.vehicles.Registro;
import it.trapanimafia.vehicles.VehicleEntity;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * What runs out while one is thinking of something else (phase 32 [AD-15, AD-16]): the check-up, the policy, the tax of each vehicle of the players, with a notice some days before, on «My vehicles» of the phone, where the policy and the tax are
 * paid. Whoever is stopped without a policy pays dearly and leaves the vehicle where it is until there is one; whoever causes a crash pays the excess with a policy, all of it without. Server thread.
 */
public final class Scadenze {
	static final String K = "trapani_mafia.scadenze.";
	private static DelMondo<List<Libretto>> dati;
	private static final Map<UUID, Libretto> LIBRETTI = new HashMap<>();
	private static MinecraftServer di;

	private Scadenze() {
	}

	static boolean attive() {
		return TrapaniConfig.get().vehicles.papers;
	}

	static void register() {
		dati = new DelMondo<>("libretti", Libretto.CODEC.listOf(), List.of());
		PaginaMezzi.ALTRO.add(new PaginaMezzi.Altro() {
			@Override
			public void scrive(ServerPlayer p, Registro.Mezzo m, Pagina.Penna w) {
				if (attive() && Carburante.counts(m.kind())) {
					righe(w, libretto(p.level().getServer(), m.id(), Vita.giorno(p)), m, Vita.giorno(p), Incidenti.classe(p));
				}
			}

			@Override
			public boolean tasto(ServerPlayer p, String action) {
				return paga(p, action);
			}
		});
		PostoDiBlocco.ALTRI.add(Scadenze::controllo);
		Incidenti.polizza = Scadenze::sinistro;
		UseEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
			if (hand == InteractionHand.MAIN_HAND && player instanceof ServerPlayer p && entity instanceof VehicleEntity v && attive() && p.getUUID().equals(v.owner()) && !p.isShiftKeyDown() && LIBRETTI.get(v.getUUID()) instanceof Libretto l && l.fermo()) {
				Vita.sotto(p, ChatFormatting.RED, "scadenze.fermo");
				return InteractionResult.FAIL;
			}
			return InteractionResult.PASS;
		});
	}

	static void clear() {
		LIBRETTI.clear();
		di = null;
	}

	/** The papers of a vehicle: new ones when nobody has seen it before. */
	static Libretto libretto(MinecraftServer server, UUID id, long day) {
		if (di != server) {
			di = server;
			LIBRETTI.clear();
			dati.di(server).forEach(l -> LIBRETTI.put(l.id(), l));
		}
		Libretto l = LIBRETTI.get(id);
		if (l == null) {
			l = Libretto.nuovo(id, day);
			salva(server, l);
		}
		return l;
	}

	static void salva(MinecraftServer server, Libretto l) {
		LIBRETTI.put(l.id(), l);
		List<Libretto> keep = new ArrayList<>();
		for (Libretto o : LIBRETTI.values()) { // those of vehicles that are no more are not carried along
			if (Registro.mezzo(o.id()) != null || o.id().equals(l.id())) {
				keep.add(o);
			}
		}
		dati.salva(server, List.copyOf(keep));
	}

	// ------------------------------------------------------------------ on the phone

	/** The three lines of a vehicle. Pure. */
	static void righe(Pagina.Penna w, Libretto l, Registro.Mezzo m, long day, int classe) {
		for (Carta c : Carta.values()) {
			if (!Libretto.serve(m.kind(), c)) {
				continue;
			}
			long left = l.restano(c, day);
			Component name = Component.translatable(K + c.id());
			if (left < 0) {
				w.male(Component.translatable(K + "scaduta." + c.id(), -left));
			} else {
				w.dato(name, Component.translatable(left == 0 ? K + "oggi" : left == 1 ? K + "domani" : K + "giorni", left));
			}
			if (c == Carta.REVISIONE) {
				if (left <= Libretto.PRIMA) {
					w.piccolo(Component.translatable(K + "revisione.dove", Money.format(Dati.intero("motori", "revisione", "officina"))));
				}
			} else if (left <= 5) {
				long cost = c == Carta.POLIZZA ? Libretto.premio(m.kind(), classe) : Libretto.tassa(m.kind(), left < 0);
				w.tasto(Component.translatable(K + "tasto." + c.id(), Money.format(cost)), "mezzi:carta/" + c.id() + "/" + m.id());
			}
		}
		if (l.fermo()) {
			w.avviso(Component.translatable(K + "fermo"));
		}
	}

	private static boolean paga(ServerPlayer p, String action) {
		if (!action.startsWith("carta/")) {
			return false;
		}
		String[] a = action.split("/");
		Registro.Mezzo m = a.length == 3 ? Registro.mezzo(UUID.fromString(a[2])) : null;
		if (m == null || !m.chi().equals(p.getUUID())) {
			return true;
		}
		long day = Vita.giorno(p);
		Libretto l = libretto(p.level().getServer(), m.id(), day);
		Carta c = a[1].equals("polizza") ? Carta.POLIZZA : Carta.BOLLO;
		if (l.restano(c, day) > 5) {
			return true;
		}
		long cost = c == Carta.POLIZZA ? Libretto.premio(m.kind(), Incidenti.classe(p)) : Libretto.tassa(m.kind(), l.scaduta(c, day));
		if (!EconomyService.pay(p, cost, "trapani_mafia.ledger." + c.id(), "trapani_mafia.controparte." + c.id())) {
			Vita.scrive(p, ChatFormatting.RED, "scadenze.soldi", Money.format(cost));
			return true;
		}
		salva(p.level().getServer(), l.rinnovata(c, day));
		Vita.scrive(p, ChatFormatting.GREEN, "scadenze.pagata." + c.id(), Money.format(cost));
		return true;
	}

	/** Every second: once a day whoever has something about to end is told. */
	static void secondo(ServerLevel city, long day, double hour) {
		if (!attive() || hour < 8 || city.getGameTime() % 100 >= 20) {
			return;
		}
		for (ServerPlayer p : city.players()) {
			for (Registro.Mezzo m : Registro.di(p.getUUID())) {
				if (!Carburante.counts(m.kind())) {
					continue;
				}
				Libretto l = libretto(city.getServer(), m.id(), day);
				for (Carta c : Carta.values()) {
					int which = Libretto.serve(m.kind(), c) ? l.avviso(c, day) : -1;
					if (which >= 0) {
						l = l.avvisata(c, which);
						salva(city.getServer(), l);
						PhoneService.notify(p, Component.translatable(K + "mittente"), "scadenze", Component.translatable(K + "avviso." + c.id() + "." + which, Component.translatable(m.kind().nameKey()), Math.max(0, l.restano(c, day))));
					}
				}
			}
		}
	}

	// ------------------------------------------------------------------ on the road

	/** At the checkpoint, when the licence is in order. */
	private static boolean controllo(ServerPlayer p, VehicleEntity car, String street) {
		if (!attive() || !p.getUUID().equals(car.owner()) || !Carburante.counts(car.kind())) {
			return false;
		}
		long day = Vita.giorno(p);
		Libretto l = libretto(p.level().getServer(), car.getUUID(), day);
		if (l.scaduta(Carta.POLIZZA, day)) {
			Verbali.issue(p, "senza_polizza", street, Dati.intero("motori", "polizza", "multa"), "trapani_mafia.posto_blocco.carabinieri", "carabinieri");
			salva(p.level().getServer(), l.fermata(true));
			p.stopRiding();
			Vita.scrive(p, ChatFormatting.RED, "scadenze.fermata", street);
			return true;
		}
		if (l.scaduta(Carta.REVISIONE, day)) {
			Verbali.issue(p, "senza_revisione", street, Dati.intero("motori", "revisione", "multa"), "trapani_mafia.posto_blocco.carabinieri", "carabinieri");
			Vita.scrive(p, ChatFormatting.GOLD, "scadenze.revisione_strada");
			return true;
		}
		return false;
	}

	/** A crash one has caused, or half caused: what the policy leaves to pay. */
	private static void sinistro(ServerPlayer p, UUID vehicle, int danno, IncidenteLieve.Colpa colpa) {
		long all = IncidenteLieve.risarcimento(danno, colpa == IncidenteLieve.Colpa.A ? IncidenteLieve.Colpa.B : IncidenteLieve.Colpa.CONCORSO);
		if (!attive() || colpa == IncidenteLieve.Colpa.B || all <= 0 || vehicle == null) {
			return;
		}
		long day = Vita.giorno(p);
		boolean covered = !libretto(p.level().getServer(), vehicle, day).scaduta(Carta.POLIZZA, day);
		long due = covered ? Math.min(all, Dati.intero("motori", "polizza", "franchigia")) : all;
		if (EconomyService.pay(p, Math.min(due, EconomyService.wallet(p).total()), "trapani_mafia.ledger.danno_causato", "trapani_mafia.controparte.assicurazione")) {
			Vita.scrive(p, covered ? ChatFormatting.AQUA : ChatFormatting.RED, covered ? "scadenze.franchigia" : "scadenze.senza_copertura", Money.format(due), Money.format(all));
		}
	}
}
