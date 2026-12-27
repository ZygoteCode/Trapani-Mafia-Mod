package it.trapanimafia.armi;

import it.trapanimafia.armi.PaginaDocumenti.Altro;
import it.trapanimafia.armi.PaginaDocumenti.Passo;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.economy.Money;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.vehicles.Autoscuola;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/** Who writes the app «Documenti» (phase 29 [AR-4]): the wallet of who plays, and the way to each licence with where its next step is. Server thread. */
final class Portafoglio {
	/** Takes who plays to the place of a step; each part of the module says where its own are. */
	interface Dove {
		/** @return whether it knew the way */
		boolean porta(ServerPlayer p, String step);
	}

	private static final List<Dove> DOVE = new ArrayList<>();

	private Portafoglio() {
	}

	static void dove(Dove who) {
		DOVE.add(who);
	}

	static void register() {
		Pagine.app("documenti", new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				Documenti d = Carte.di(p);
				long day = Carte.giorno(p);
				boolean on = Parte.MODULO.acceso();
				if (on && about.startsWith("manuale")) {
					return PaginaUffici.manuale(about.length() > 8 ? about.substring(8) : "");
				}
				if (on && about.startsWith("carta/")) {
					Documento what = documento(about.substring(6));
					Pagina page = what == null ? null : PaginaDocumenti.carta(d, what, p.getGameProfile().name(), day, stampata(p, what));
					return page == null ? prima(p, d, day, true) : page;
				}
				return switch (on ? about : "") {
					case "caccia" -> PaginaDocumenti.percorso("caccia", caccia(d, day), (step, w) -> daQui(p, "caccia", step, w));
					case "tiro" -> PaginaDocumenti.percorso("tiro", tiro(d, day), (step, w) -> daQui(p, "tiro", step, w));
					case "regole" -> PaginaDocumenti.regole();
					case "quaderno" -> PaginaLuoghi.quaderno(Carte.quaderno(p));
					default -> prima(p, d, day, on);
				};
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				if (action.equals("indietro")) {
					Pagine.apri(p, "documenti:");
				} else if (!Parte.MODULO.acceso()) {
					return;
				} else if (action.startsWith("carta/") || action.equals("caccia") || action.equals("tiro") || action.equals("regole") || action.equals("quaderno") || action.startsWith("manuale")) {
					Pagine.apri(p, "documenti:" + action);
				} else if (action.equals("giurata")) {
					Pagine.apri(p, "giurata:");
				} else if (action.startsWith("stampa/")) {
					stampa(p, documento(action.substring(7)));
				} else if (action.equals("prenota")) {
					Esame.prenota(p);
				} else if (action.equals("polizza")) {
					polizza(p);
				} else if (action.startsWith("ricorso/")) {
					Documento what = documento(action.substring(8));
					if (what != null) {
						Carte.salva(p, Carte.pratiche(p).ricorre(what, Carte.giorno(p)));
					}
				} else if (action.startsWith("dove/") && DOVE.stream().noneMatch(w -> w.porta(p, action.substring(5)))) {
					p.sendOverlayMessage(PaginaDocumenti.t("dove_no").copy().withStyle(ChatFormatting.GRAY));
				}
			}
		});
	}

	/** What one can do about the next step without leaving the phone: the place, a seat at the exam, the insurance. */
	private static void daQui(ServerPlayer p, String which, String step, Pagina.Penna w) {
		long day = Carte.giorno(p);
		Pratiche q = Carte.pratiche(p);
		switch (step) {
			case "esame" -> {
				if (q.prenotato() >= day) {
					w.buono(Component.translatable("trapani_mafia.armi.esame." + (q.prenotato() == day ? "oggi" : q.prenotato() == day + 1 ? "domani" : "tra"), q.prenotato() - day));
				} else {
					if (day < q.riprova()) {
						w.piccolo(Component.translatable("trapani_mafia.armi.esame.riprova", q.riprova() - day));
					}
					w.tasto(Component.translatable("trapani_mafia.armi.esame.prenota", Money.format(Dati.prezzo("esame"))), "documenti:prenota");
				}
			}
			case "polizza" -> {
				w.tasto(Component.translatable("trapani_mafia.armi.polizza.paga", Money.format(Dati.prezzo("polizza"))), "documenti:polizza");
				return;
			}
			default -> {
			}
		}
		w.tasto(PaginaDocumenti.t("tasto.dove"), "documenti:dove/" + which + "/" + step);
	}

	/** The insurance is paid from the phone, as everybody does. */
	private static void polizza(ServerPlayer p) {
		long day = Carte.giorno(p);
		if (PaginaUffici.presto(Documento.ASSICURAZIONE, Carte.di(p), day)) {
			return;
		}
		if (EconomyService.pay(p, Dati.prezzo("polizza"), "trapani_mafia.ledger.polizza_caccia", "")) {
			Carte.salva(p, Carte.di(p).rilascia(Documento.ASSICURAZIONE, day));
		} else {
			p.sendOverlayMessage(Component.translatable("trapani_mafia.armi.licenze.soldi").withStyle(ChatFormatting.YELLOW));
		}
	}

	private static Documento documento(String id) {
		for (Documento d : Documento.values()) {
			if (d.id().equals(id)) {
				return d;
			}
		}
		return null;
	}

	private static Pagina prima(ServerPlayer p, Documenti d, long day, boolean on) {
		var car = Autoscuola.licences(p);
		List<Altro> others = List.of(new Altro(PaginaDocumenti.t("patente"), PaginaDocumenti.t(car.b() ? "patente.b" : car.am() ? "patente.am" : "patente.no"), car.am() || car.b()));
		return PaginaDocumenti.prima(d, Carte.pratiche(p), day, others, on);
	}

	/** What going hunting takes, in order. */
	static List<Passo> caccia(Documenti d, long day) {
		boolean licence = d.ha(Documento.PORTO_CACCIA, day);
		return List.of(new Passo("esame", d.ha(Documento.ABILITAZIONE, day)), new Passo("visita", licence || d.ha(Documento.CERTIFICATO_MEDICO, day)), new Passo("questura", licence), new Passo("polizza", d.ha(Documento.ASSICURAZIONE, day)),
				new Passo("tesserino", d.ha(Documento.TESSERINO, day)), new Passo("armeria", d.armi().stream().anyMatch(a -> Catalogo.arma(a.arma()).famiglia() == Catalogo.Famiglia.CACCIA)), new Passo("denuncia", !d.armi().isEmpty() && d.daDenunciare().isEmpty()));
	}

	/** What shooting at paper takes. */
	static List<Passo> tiro(Documenti d, long day) {
		boolean own = d.armi().stream().anyMatch(a -> Catalogo.arma(a.arma()).famiglia() == Catalogo.Famiglia.TIRO);
		return List.of(new Passo("tessera", d.ha(Documento.TESSERA, day)), new Passo("corso", d.ha(Documento.MANEGGIO, day)), new Passo("visita", d.ha(Documento.PORTO_SPORTIVO, day) || d.ha(Documento.CERTIFICATO_MEDICO, day)),
				new Passo("questura", d.ha(Documento.PORTO_SPORTIVO, day)), new Passo("armeria", own), new Passo("denuncia", own && d.daDenunciare().isEmpty()), new Passo("trasporto", d.ha(Documento.TRASPORTO, day)));
	}

	private static boolean stampata(ServerPlayer p, Documento what) {
		for (int k = 0; k < p.getInventory().getContainerSize(); k++) {
			ItemStack s = p.getInventory().getItem(k);
			if (s.is(ArmiFeature.CARTA) && what.id().equals(s.get(CartaItem.TIPO))) {
				return true;
			}
		}
		return false;
	}

	/** On card, one of each at a time. */
	private static void stampa(ServerPlayer p, Documento what) {
		Documenti.Carta c = what == null ? null : Carte.di(p).carta(what);
		if (c == null || stampata(p, what)) {
			return;
		}
		ItemStack card = CartaItem.di(what, c, p.getGameProfile().name());
		if (!p.getInventory().add(card)) {
			p.sendOverlayMessage(Component.translatable("trapani_mafia.armi.mano.tasche").withStyle(ChatFormatting.YELLOW));
		}
	}
}
