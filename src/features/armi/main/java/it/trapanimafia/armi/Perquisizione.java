package it.trapanimafia.armi;

import it.trapanimafia.armi.Catalogo.Arma;
import it.trapanimafia.armi.Reati.Violazione;
import it.trapanimafia.core.Oggi;
import it.trapanimafia.justice.CrimeKind;
import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.RealEstateService;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.sanita.Custodi;
import it.trapanimafia.world.TrapaniWorld;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * The search (phase 29 [AR-31]): when there are three things at least, a magistrate signs a sheet, and one morning two officers are at the door with it. They look at what one has declared and at where it is kept; what is not in order is written down and goes
 * with them, everything else stays as it was. One may stay, one may call a lawyer. The neighbours look on. Nobody breaks anything. Server thread; what comes of it is pure.
 */
final class Perquisizione {
	static final String T = "trapani_mafia.armi.perquisizione.";

	/** One of the things they look at: which, whether it has been declared, where it is; what they write about it, {@link Esito}. */
	record Cosa(int matricola, String arma, boolean denunciata, Custodia.Dove dove, boolean custodia) {
	}

	enum Esito {
		BENE, CUSTODIA, DENUNCIA;
	}

	/** The sheet, once it is open on the table: whether a lawyer has been called. */
	private static final Map<UUID, Boolean> APERTE = new HashMap<>();
	private static final Set<UUID> ALLA_PORTA = new HashSet<>();
	private static final Oggi SUONATO = new Oggi("armi_perquisizione");

	private Perquisizione() {
	}

	static void clear() {
		APERTE.clear();
		ALLA_PORTA.clear();
	}

	/** What they write about a thing: declared and under lock, or in one's own hands in its case, is fine. Pure. */
	static Esito guarda(Cosa c) {
		return !c.denunciata ? Esito.DENUNCIA : !c.dove.bene() || c.dove == Custodia.Dove.ADDOSSO && !c.custodia ? Esito.CUSTODIA : Esito.BENE;
	}

	/** The charges that come of it, at most three: what was found in the country before, and what was found at home. Pure. */
	static List<CrimeKind> capi(List<Vigilato.Elemento> found, List<Cosa> things) {
		Set<CrimeKind> out = new LinkedHashSet<>();
		for (Violazione v : Reati.principali(found.stream().map(Vigilato.Elemento::che).toList())) {
			if (v.penale()) {
				out.add(v.reato());
			}
		}
		for (Cosa c : things) {
			Esito e = guarda(c);
			if (e != Esito.BENE) {
				out.add(e == Esito.DENUNCIA ? CrimeKind.OMESSA_DENUNCIA : CrimeKind.OMESSA_CUSTODIA);
			}
		}
		return List.copyOf(out).subList(0, Math.min(3, out.size()));
	}

	/** With somebody who reads every line beside one, a judge asks for a fifth less. Pure. */
	static long multa(long cents, boolean lawyer) {
		return lawyer ? cents * 4 / 5 : cents;
	}

	private static List<Cosa> cose(ServerPlayer p) {
		List<Cosa> out = new ArrayList<>();
		long day = Carte.giorno(p);
		Set<Integer> cased = new HashSet<>();
		for (Controllo.Vista v : Controllo.addosso(p)) {
			if (v.custodia()) {
				cased.add(v.matricola());
			}
		}
		for (Documenti.Detenuta d : Carte.di(p).armi()) {
			Arma a = Catalogo.arma(d.arma());
			if (a != null) {
				out.add(new Cosa(d.matricola(), d.arma(), d.inRegola() || d.resta(day) >= 0, Custodia.dove(p, d.matricola()), cased.contains(d.matricola())));
			}
		}
		return out;
	}

	static Pagina pagina(ServerPlayer p) {
		Boolean lawyer = APERTE.get(p.getUUID());
		return lawyer == null ? null : PaginaGuardia.decreto(cose(p), Carte.vigilato(p), Carniere.senzaNome(p) + Vigilanza.tasche(p, Vigilanza.RICHIAMO, false), lawyer, Carte.giorno(p));
	}

	static void tasto(ServerPlayer p, String action) {
		Boolean lawyer = APERTE.get(p.getUUID());
		if (lawyer == null) {
			return;
		}
		if (action.equals("avvocato") && !lawyer) {
			APERTE.put(p.getUUID(), true);
			PhoneService.notify(p, Component.translatable(T + "avvocato.nome"), "studio", Component.translatable(T + "avvocato"));
		} else if (action.equals("firma")) {
			esegue(p, lawyer, true);
			Pagine.chiudi(p);
		}
	}

	private static void esegue(ServerPlayer p, boolean lawyer, boolean there) {
		long day = Carte.giorno(p);
		List<Cosa> things = cose(p);
		Vigilato v = Carte.vigilato(p);
		List<CrimeKind> charges = capi(v.elementi(), things);
		int taken = 0;
		for (Cosa c : things) {
			if (guarda(c) != Esito.BENE) {
				Custodia.togli(p, c.matricola);
				Carte.salva(p, Carte.di(p).lascia(c.matricola));
				Carte.salva(p, Carte.fascicolo(p).deposita(c.matricola, c.arma, day, "sequestro", c.denunciata));
				taken++;
			}
		}
		taken += Vigilanza.tasche(p, Carniere.SENZA_NOME, true) + Vigilanza.tasche(p, Vigilanza.RICHIAMO, true);
		for (CrimeKind k : charges) {
			Provvedimenti.denuncia(p, k, 3, multa(k.severity() * 20_000L, lawyer), day);
		}
		if (charges.stream().anyMatch(k -> k.severity() >= 3)) {
			Carte.salva(p, Carte.di(p).sospendi(day + 28));
		}
		Carte.salva(p, v.eseguita());
		APERTE.remove(p.getUUID());
		Component said = Component.translatable(T + (charges.isEmpty() ? "niente" : "verbale"), charges.size(), taken);
		if (there) {
			p.sendSystemMessage(said.copy().withStyle(charges.isEmpty() ? ChatFormatting.GREEN : ChatFormatting.YELLOW));
		} else {
			PhoneService.notify(p, Component.translatable(T + "procura"), "procura", Component.translatable(T + "senza_di_te", said));
		}
	}

	private static int[] casa(ServerPlayer p) {
		return RealEstateService.portaInCitta(p.level().getServer(), p.getUUID());
	}

	/** Every five seconds, for each player: a magistrate signs; the morning comes; nobody was at home. */
	static void tick(ServerPlayer p, long day, double hour) {
		Vigilato v = Carte.vigilato(p);
		if (v.basta(day) && hour >= 9) {
			Carte.salva(p, v.firmata(day));
			return;
		}
		if (v.perquisizione() < 0 || day < v.perquisizione() || !Parte.MODULO.acceso()) {
			return;
		}
		int[] home = casa(p);
		if (day > v.perquisizione() || hour >= Vigilato.ALLE) { // in front of two witnesses, as the law says
			boolean there = APERTE.containsKey(p.getUUID());
			esegue(p, there && APERTE.get(p.getUUID()), there);
			ALLA_PORTA.remove(p.getUUID());
			return;
		}
		if (home == null || hour < Vigilato.DALLE) {
			return;
		}
		ALLA_PORTA.add(p.getUUID());
		boolean near = p.level().dimension() == TrapaniWorld.LEVEL && Math.hypot(p.getX() - home[0], p.getZ() - home[1]) < 11;
		if (SUONATO.getOrDefault(p.getUUID(), -1L) != day) {
			SUONATO.put(p.getUUID(), day);
			PhoneService.notify(p, Component.translatable(T + "citofono"), "caserma", Component.translatable(T + "suonano"));
		}
		if (near && !APERTE.containsKey(p.getUUID())) {
			APERTE.put(p.getUUID(), false);
			p.sendSystemMessage(Component.translatable(T + "entrano").withStyle(ChatFormatting.AQUA));
			Pagine.mostra(p, "guardia:decreto");
		}
	}

	/** Somebody speaks to one of the two: the sheet again. */
	static void parla(ServerPlayer p) {
		if (APERTE.containsKey(p.getUUID())) {
			Pagine.mostra(p, "guardia:decreto");
		}
	}

	/** Every second: the two of them at the door, and whoever has come out to look. */
	static void gente(ServerLevel city) {
		for (UUID who : Set.copyOf(ALLA_PORTA)) {
			ServerPlayer p = city.getServer().getPlayerList().getPlayer(who);
			int[] home = p == null ? null : casa(p);
			if (home == null || Carte.vigilato(p).perquisizione() < 0) {
				ALLA_PORTA.remove(who);
				continue;
			}
			List<int[]> room = Largo.di(home[0], home[1], 5, 9, Largo.mondo(city));
			for (int k = 0; k < room.size(); k++) {
				int[] at = room.get(k);
				boolean officer = k < 2;
				Custodi.tiene(city, "perquisizione/" + who.toString().substring(0, 8) + k, officer ? 40_000 : 500, officer ? r -> r.profession() == it.trapanimafia.residents.model.Profession.CARABINIERE : Perquisizione::vicino, at[0], at[1], at[2], Largo.verso(home[0] - at[0], home[1] - at[2]), null, null,
						k == 0 ? Accessorio.FASCICOLO : null, officer ? null : k == 3 ? Gesto.CHIACCHIERA : Gesto.BRACCIA_CONSERTE);
			}
		}
	}

	private static boolean vicino(Resident r) {
		return Custodi.ADULTI.test(r) && r.identity().age() >= 40;
	}
}
