package it.trapanimafia.quotidiano.sportelli;

import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.economy.Money;
import it.trapanimafia.phone.Agenda;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.provincia.Piazze;
import it.trapanimafia.quotidiano.Dati;
import it.trapanimafia.quotidiano.QuotidianoSuoni;
import it.trapanimafia.quotidiano.Vita;
import it.trapanimafia.quotidiano.sportelli.Sede.Tipo;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.compra.Disegno;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Gesto;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * At the window of the registry (phase 32 [AD-9, AD-10]): the electronic card, with the photograph, two fingers on the glass and a signature; the certificates, that cost little and are good for a fortnight; the card one has lost, for
 * which one has to have been to the police first. Whoever is before the glass has their number in the hand. Server thread.
 */
final class Anagrafe {
	static final String KIND = "anagrafe_sportello", T = "trapani_mafia.anagrafe.";
	/** Which fingers the reader wants, one after the other; the four one may put there. */
	static final List<String> DITA = List.of("pollice", "indice", "medio", "mignolo");
	private static final int VUOLE = 1;
	/** How far somebody is with the fingers: 0 the right hand, 1 the left. */
	private static final Map<UUID, Integer> IMPRONTE = new HashMap<>();
	private static final Map<UUID, Integer> SBAGLIATE = new HashMap<>();

	private Anagrafe() {
	}

	static void clear() {
		IMPRONTE.clear();
		SBAGLIATE.clear();
	}

	static Component t(String key, Object... args) {
		return Component.translatable(T + key, args);
	}

	static Item foto() {
		return BuiltInRegistries.ITEM.getValue(TrapaniIds.id("foto_tessera"));
	}

	static void register() {
		Pagine.register(KIND, new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				if (Uffici.allo(p, Tipo.ANAGRAFE) == null) {
					return null;
				}
				Carte c = MieCarte.di(p);
				long day = Vita.giorno(p);
				return about.equals("impronte") ? impronte(IMPRONTE.getOrDefault(p.getUUID(), 0), SBAGLIATE.getOrDefault(p.getUUID(), 0)) : about.equals("altro") ? altro(p) : ingresso(c, day, p.getInventory().contains(s -> s.is(foto())), w -> InAula.voce(p, w));
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				if (Uffici.allo(p, Tipo.ANAGRAFE) != null) {
					fa(p, action);
				}
			}
		});
	}

	// ------------------------------------------------------------------ what one asks for

	private static void timbra(ServerPlayer p) {
		CittadinoEntity who = Uffici.impiegato(p);
		if (who != null) {
			who.gesture(Gesto.TIMBRA);
		}
		Vita.suona(p, QuotidianoSuoni.TIMBRO, 0.9f, 1);
	}

	private static void fa(ServerPlayer p, String action) {
		long day = Vita.giorno(p);
		Carte c = MieCarte.di(p);
		switch (action) {
			case "indietro" -> Pagine.apri(p, KIND + ":");
			case "altro" -> Pagine.apri(p, KIND + ":altro");
			case "concorso" -> InAula.iscrive(p);
			case "app" -> {
				net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.send(p, new it.trapanimafia.usi.Apri("app:comune"));
				Pagine.chiudi(p);
			}
			case "carta" -> {
				if (!c.rinnovabile(day)) {
					return;
				}
				if (!p.getInventory().contains(s -> s.is(foto()))) {
					Vita.scrive(p, ChatFormatting.GOLD, "anagrafe.msg.foto");
					return;
				}
				long price = (long) Dati.numero("sportelli", "carta", "costo");
				if (EconomyService.wallet(p).total() < price) {
					Vita.sotto(p, ChatFormatting.YELLOW, "anagrafe.msg.soldi");
					return;
				}
				IMPRONTE.put(p.getUUID(), 0); // the photo is taken, and the money, when the fingers are done: whoever goes away before has lost nothing
				SBAGLIATE.put(p.getUUID(), 0);
				Pagine.apri(p, KIND + ":impronte");
			}
			case "ritira" -> {
				if (!c.pronta(day)) {
					return;
				}
				Carte now = c.ritira(day);
				MieCarte.metti(p, now);
				ItemStack card = MieCarte.carta(p);
				if (!p.getInventory().add(card)) {
					p.drop(card, false, net.minecraft.util.Prediction.SERVER_ONLY);
				}
				timbra(p);
				PhoneService.notify(p, Component.translatable(MieCarte.T + "mittente"), "comune", Component.translatable(MieCarte.T + "sms.seconda_meta", now.meta(true)));
				Vita.scrive(p, ChatFormatting.GREEN, "anagrafe.msg.ritirata", Agenda.breve(now.fino()), MieCarte.anno(now.fino()));
			}
			case "sblocca" -> {
				if (c.bloccata()) {
					Carte now = c.sblocca(day, MieCarte.seme(p.getUUID()));
					MieCarte.metti(p, now);
					timbra(p);
					PhoneService.notify(p, Component.translatable(MieCarte.T + "mittente"), "comune", Component.translatable(MieCarte.T + "sms.nuovo_numero", now.meta(false) + " " + now.meta(true)));
				}
			}
			case "persa" -> Vita.scrive(p, ChatFormatting.GOLD, c.ha(Carte.DENUNCIA, day) ? "anagrafe.msg.persa_gia" : "anagrafe.msg.persa");
			default -> {
				if (action.startsWith("dito/")) {
					dito(p, c, day, action.substring(5));
				} else if (action.startsWith("certificato/")) {
					certificato(p, c, day, action.substring(12));
				}
			}
		}
	}

	private static void dito(ServerPlayer p, Carte c, long day, String which) {
		int hand = IMPRONTE.getOrDefault(p.getUUID(), -1);
		if (hand < 0 || !DITA.contains(which)) {
			return;
		}
		if (DITA.indexOf(which) != VUOLE) {
			SBAGLIATE.merge(p.getUUID(), 1, Integer::sum);
			return;
		}
		Vita.suona(p, QuotidianoSuoni.BIGLIETTO, 0.4f, 1.6f);
		if (hand == 0) {
			IMPRONTE.put(p.getUUID(), 1);
			return;
		}
		IMPRONTE.remove(p.getUUID());
		if (!c.rinnovabile(day)) {
			return;
		}
		if (!p.getInventory().contains(s -> s.is(foto()))) {
			Vita.scrive(p, ChatFormatting.GOLD, "anagrafe.msg.foto");
			return;
		}
		if (!EconomyService.pay(p, (long) Dati.numero("sportelli", "carta", "costo"), "trapani_mafia.ledger.carta_identita", MieCarte.comune(p))) {
			Vita.sotto(p, ChatFormatting.YELLOW, "anagrafe.msg.soldi");
			return;
		}
		p.getInventory().clearOrCountMatchingItems(s -> s.is(foto()), false, 1, p.inventoryMenu.getCraftSlots());
		Carte now = c.chiede(day, MieCarte.seme(p.getUUID()));
		MieCarte.metti(p, now);
		timbra(p);
		PhoneService.notify(p, Component.translatable(MieCarte.T + "mittente"), "comune", Component.translatable(MieCarte.T + "sms.prima_meta", now.meta(false), Agenda.data(now.pronta())));
		Agenda.segna(p, now.pronta(), 9, MieCarte.T + "agenda");
		Vita.scrive(p, ChatFormatting.GREEN, "anagrafe.msg.chiesta", Agenda.data(now.pronta()));
		Pagine.apri(p, KIND + ":");
	}

	private static void certificato(ServerPlayer p, Carte c, long day, String kind) {
		if (!List.of(Carte.NASCITA, Carte.RESIDENZA, Carte.FAMIGLIA).contains(kind) || c.ha(kind, day)) {
			return;
		}
		if (!EconomyService.pay(p, (long) Dati.numero("sportelli", "certificati", "diritti"), "trapani_mafia.ledger.certificato_anagrafe", MieCarte.comune(p))) {
			Vita.sotto(p, ChatFormatting.YELLOW, "anagrafe.msg.soldi");
			return;
		}
		MieCarte.metti(p, c.certificato(kind, day));
		timbra(p);
		Vita.scrive(p, ChatFormatting.GREEN, "anagrafe.msg.certificato", Component.translatable(MieCarte.T + "certificato." + kind));
	}

	// ------------------------------------------------------------------ the sheets

	/** What there is to ask for. Pure. */
	static Pagina ingresso(Carte c, long day, boolean photo, java.util.function.Consumer<Pagina.Penna> call) {
		Pagina.Penna w = new Pagina.Penna().titolo(t("titolo")).testo(t("prego"));
		boolean plastic = c.emessa() >= 0;
		if (c.chiesta() >= 0) {
			w.buono(t(c.pronta(day) ? "carta.pronta" : "carta.aspetta", Agenda.data(c.pronta())));
			if (c.pronta(day)) {
				w.tasto(t("carta.ritira"), KIND + ":ritira");
			}
		} else if (c.rinnovabile(day)) {
			w.testo(t(plastic ? "carta.rinnova" : "carta.nuova", Money.format((long) Dati.numero("sportelli", "carta", "costo"))));
			if (photo) {
				w.tasto(t("carta.chiedi"), KIND + ":carta");
			} else {
				w.male(t("carta.senza_foto"));
			}
		} else {
			w.piccolo(t("carta.buona", Agenda.breve(c.fino()), MieCarte.anno(c.fino())));
		}
		if (c.bloccata()) {
			w.tasto(t("carta.sblocca"), KIND + ":sblocca");
		}
		w.riga().titolo(Component.translatable(MieCarte.T + "certificati"));
		for (String kind : List.of(Carte.NASCITA, Carte.RESIDENZA, Carte.FAMIGLIA)) {
			Component name = Component.translatable(MieCarte.T + "certificato." + kind);
			if (c.ha(kind, day)) {
				w.piccolo(t("certificato.gia", name));
			} else {
				w.tasto(t("certificato.chiedi", name, Money.format((long) Dati.numero("sportelli", "certificati", "diritti"))), KIND + ":certificato/" + kind);
			}
		}
		w.riga();
		call.accept(w);
		w.tasto(t("altro"), KIND + ":altro");
		if (plastic) {
			w.tasto(t("persa"), KIND + ":persa");
		}
		return w.pagina("anagrafe");
	}

	/** The reader of the fingers: it wants the index, and it wants it twice. Pure. */
	static Pagina impronte(int hand, int wrong) {
		int w = Disegno.LARGO;
		Disegno d = new Disegno(64).pieno(0, 0, w, 64, 0xE8E2D2).pieno(62, 8, 118, 58, 0x2B3138).pieno(68, 14, 112, 52, wrong > 0 && wrong % 2 == 1 ? 0x7A2E2A : 0x1F6A4C);
		for (int k = 0; k < 7; k++) { // the lines of a finger
			d.linea(0x9BE8C4, 78 + k * 2, 46 - k, 79 + k, 24 + k, 90, 18 + 2 * k, 101 - k, 24 + k, 102 - k * 2, 46 - k);
		}
		Pagina.Penna p = new Pagina.Penna().titolo(t("impronte")).disegno(d).testo(t("impronte." + (hand == 0 ? "destra" : "sinistra")));
		if (wrong > 0) {
			p.male(t("impronte.no." + (wrong - 1) % 3));
		}
		for (String finger : DITA) {
			p.tasto(t("dito." + finger), KIND + ":dito/" + finger);
		}
		return p.pagina("anagrafe");
	}

	/** What is not done here, and where it is done. */
	private static Pagina altro(ServerPlayer p) {
		Pagina.Penna w = new Pagina.Penna().titolo(t("altro")).testo(t("altro.testo"));
		w.piccolo(t("altro.residenza")).piccolo(t("altro.impresa")).piccolo(t("altro.caccia"));
		return w.tasto(t("altro.app"), KIND + ":app").tasto(t("indietro"), KIND + ":indietro").pagina("anagrafe");
	}

	/** The nearest registry: the navigator takes there. */
	static void portami(ServerPlayer p) {
		Comuni.Profilo here = Comuni.at(p.getX(), p.getZ());
		Sede near = Sede.vicine(p.getX(), p.getZ(), 4_000).stream().filter(s -> s.tipo() == Tipo.ANAGRAFE).min(java.util.Comparator.comparingDouble(s -> Math.hypot(s.x() - p.getX(), s.z() - p.getZ()))).orElse(null);
		int[] at = near != null ? new int[] {near.x(), near.z()} : here == null ? null : Piazze.municipio(here.id());
		if (at != null) {
			Pagine.portami(p, Tipo.ANAGRAFE.nome(), at[0], at[1]);
		}
	}
}
