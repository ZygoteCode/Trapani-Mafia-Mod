package it.trapanimafia.sanita;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.Oggi;
import it.trapanimafia.economy.Money;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.world.city.CityFeatures.Poi;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The health on the telephone (phase 27 [OS-10, OS-11, OS-49]): how one is, the times one has been to a hospital with what was said in plain words, the prescription and the chemist on duty, the card, the
 * hours of the wards, what one would rather not see. Nobody reads the pages of anybody else.
 */
final class PaginaSalute implements Pagine.Libro {
	static final String APP = "salute", LETTERA = "salute_lettera";
	private static final String K = "trapani_mafia.salute.";
	/** Which page each player has in front. */
	private static final Map<UUID, String> DOVE = new HashMap<>();
	private static final Oggi MOSTRATA = new Oggi("salute_mostrata");

	private static Component t(String key, Object... args) {
		return Component.translatable(K + key, args);
	}

	static void register() {
		Pagine.app(APP, new PaginaSalute());
		// the letter one is given on leaving, and the card, on a sheet of their own
		Pagine.register(LETTERA, new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				Salute s = SaluteServer.di(p);
				if (about.equals("tessera")) {
					return tessera(p.getGameProfile().name(), SanitaOggetti.numero(p), LETTERA);
				}
				int k = numero(about);
				return k < 0 || k >= s.episodi().size() ? Pagina.VUOTA : lettera(s.episodi().get(k), s, giorno(p), LETTERA);
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				if (action.equals("farmacia")) {
					farmacia(p);
				}
			}
		});
	}

	static void clear() {
		DOVE.clear();
	}

	/** Opens the app on one of its pages. */
	static void apri(ServerPlayer p, String where) {
		DOVE.put(p.getUUID(), where);
		Pagine.mostra(p, APP + ":");
	}

	private static int numero(String s) {
		try {
			return Integer.parseInt(s);
		} catch (NumberFormatException e) {
			return -1;
		}
	}

	private static long giorno(ServerPlayer p) {
		return CityCalendar.day(p.level().getServer().overworld().getOverworldClockTime());
	}

	@Override
	public Pagina pagina(ServerPlayer p, String about) {
		String where = DOVE.getOrDefault(p.getUUID(), "");
		Salute s = SaluteServer.di(p);
		if (where.equals("episodi")) {
			return episodi(s, giorno(p));
		}
		if (where.startsWith("ep/")) {
			int k = numero(where.substring(3));
			return k < 0 || k >= s.episodi().size() ? episodi(s, giorno(p)) : episodio(s.episodi().get(k), k, giorno(p), MOSTRATA.getOrDefault(p.getUUID(), Long.MIN_VALUE) == giorno(p));
		}
		if (where.equals("tessera")) {
			boolean has = p.getInventory().contains(stack -> stack.is(SanitaOggetti.TESSERA));
			return tesseraApp(p.getGameProfile().name(), SanitaOggetti.numero(p), has);
		}
		if (where.equals("visite")) {
			return visite();
		}
		if (where.equals("tutele")) {
			return tutele(s);
		}
		if (where.startsWith("cura")) {
			return PaginaCura.pagina(p, where);
		}
		Poi duty = Farmacia.diTurno(p.getX(), p.getZ(), giorno(p));
		return casa(s, Accoglienza.di(p), duty == null ? "" : Farmacia.nome(duty), Farmacia.alCampanello(p));
	}

	@Override
	public void tasto(ServerPlayer p, String about, String action) {
		switch (action) {
			case "indietro" -> DOVE.put(p.getUUID(), DOVE.getOrDefault(p.getUUID(), "").startsWith("ep/") ? "episodi" : DOVE.getOrDefault(p.getUUID(), "").startsWith("cura/") ? "cura" : "");
			case "episodi", "tessera", "visite", "tutele", "cura" -> DOVE.put(p.getUUID(), action);
			case "118" -> it.trapanimafia.realestate.Pagine.mostra(p, chiamata(p));
			case "vicino" -> {
				Presidio near = Destinazione.da_solo(SaluteServer.di(p).cosa(), p.getX(), p.getZ(), Cure.giorno(p));
				if (near != null) {
					Pagine.portami(p, Component.literal(near.nome()), near.ps()[0], near.ps()[1]);
				}
			}
			case "farmacia" -> farmacia(p);
			case "campanello" -> Farmacia.suona(p);
			case "copia" -> {
				if (!p.getInventory().contains(stack -> stack.is(SanitaOggetti.TESSERA))) {
					p.getInventory().placeItemBackInInventory(SanitaOggetti.tessera(p), net.minecraft.util.Prediction.SERVER_ONLY);
				}
			}
			case "mostra" -> {
				if (MOSTRATA.getOrDefault(p.getUUID(), Long.MIN_VALUE) != giorno(p)) {
					MOSTRATA.put(p.getUUID(), giorno(p));
					PhoneService.notify(p, t("famiglia"), "famiglia", t("famiglia.risponde." + Math.floorMod(giorno(p), 4L)));
				}
			}
			default -> {
				if (action.startsWith("ep/")) {
					DOVE.put(p.getUUID(), action);
				} else if (action.startsWith("cura/")) {
					String then = PaginaCura.tasto(p, action);
					if (then != null) {
						DOVE.put(p.getUUID(), then);
					}
				} else if (action.startsWith("tutela/")) {
					for (Tutela u : Tutela.values()) {
						if (u.id().equals(action.substring(7))) {
							SaluteServer.metti(p, SaluteServer.di(p).sceglie(u, !SaluteServer.di(p).vuole(u)));
						}
					}
				} else if (action.startsWith("osp/")) {
					Presidio there = Presidio.di(action.substring(4));
					if (there != null) {
						Pagine.portami(p, Component.literal(there.nome()), there.ingresso()[0], there.ingresso()[1]);
					}
				}
			}
		}
	}

	/** Calls the 118 from here: the same call as from the keypad. */
	private static String chiamata(ServerPlayer p) {
		p.sendSystemMessage(Component.translatable(Telefonata.chiama(p)));
		return Telefonata.LIBRO + ":";
	}

	private static void farmacia(ServerPlayer p) {
		Poi duty = Farmacia.diTurno(p.getX(), p.getZ(), giorno(p));
		if (duty != null) {
			Pagine.portami(p, Component.literal(Farmacia.nome(duty)), duty.blockX(), duty.blockZ());
		}
	}

	// ------------------------------------------------------------------ the pages, pure

	/** The first one. */
	static Pagina casa(Salute s, Accoglienza.Permanenza now, String duty, boolean bell) {
		Pagina.Penna w = new Pagina.Penna().titolo(t("titolo"));
		Condizione c = s.cosa();
		if (now != null) {
			w.dato(t("ora"), Component.literal(now.dove.nome())).dato(t("numero"), Component.literal(now.numero), TriageSala.COLORI[now.codice]);
		}
		if (c == null) {
			w.buono(t("stai_bene"));
		} else if (s.curato()) {
			w.dato(t("hai"), Component.translatable(c.key())).buono(t("curato"));
		} else {
			w.dato(t("hai"), Component.translatable(c.key()), TriageSala.COLORI[c.livello()]).avviso(t(c.livello() <= 2 ? "consiglio.grave" : c.livello() == 3 ? "consiglio.serio" : "consiglio.lieve"));
		}
		if (now == null) {
			w.tasto(t("tasto.118"), APP + ":118").tasto(t("tasto.vicino"), APP + ":vicino");
		}
		if (!s.ricetta().isEmpty()) {
			w.riga().dato(t("ricetta"), Component.translatable("trapani_mafia.ospedale.cura." + s.ricetta())).piccolo(t("ricetta.nota"));
		}
		if (!duty.isEmpty()) {
			w.riga().dato(t("turno"), Component.literal(duty)).tasto(t("tasto.farmacia"), APP + ":farmacia");
			if (bell) {
				w.tasto(t("tasto.campanello"), APP + ":campanello");
			}
		}
		w.riga().tasto(t("tasto.cura"), APP + ":cura").tasto(t("tasto.episodi", s.episodi().size()), APP + ":episodi").tasto(t("tasto.tessera"), APP + ":tessera").tasto(t("tasto.visite"), APP + ":visite").tasto(t("tasto.tutele"), APP + ":tutele");
		return w.piccolo(t("nota")).pagina(APP);
	}

	private static Component quando(long day, long today) {
		long ago = today - day;
		return ago <= 0 ? t("oggi") : ago == 1 ? t("ieri") : t("giorni_fa", ago);
	}

	static Pagina episodi(Salute s, long today) {
		Pagina.Penna w = new Pagina.Penna().titolo(t("episodi"));
		if (s.episodi().isEmpty()) {
			w.testo(t("episodi.nessuno"));
		}
		for (int k = 0; k < Math.min(20, s.episodi().size()); k++) {
			Salute.Episodio e = s.episodi().get(k);
			Condizione c = Condizione.di(e.condizione());
			w.tasto(t("episodio", c == null ? Component.literal("?") : Component.translatable(c.key()), quando(e.giorno(), today)), APP + ":ep/" + k);
		}
		return w.pagina(APP + "/episodi");
	}

	private static Pagina.Penna corpo(Pagina.Penna w, Salute.Episodio e, long today) {
		Condizione c = Condizione.di(e.condizione());
		Presidio where = Presidio.di(e.presidio());
		w.dato(t("dove"), Component.literal(where == null ? "" : where.nome())).dato(t("quando"), t("alle", quando(e.giorno(), today), Degenza.orologio(e.ora())));
		w.dato(t("codice"), t("codice.valore", e.codice(), Component.translatable("trapani_mafia.ospedale.colore." + TriageSala.NOMI[Math.clamp(e.codice(), 1, 5)])), TriageSala.COLORI[Math.clamp(e.codice(), 1, 5)]);
		if (c != null) {
			w.dato(t("motivo"), Component.translatable(c.key()));
		}
		for (String exam : e.esami()) {
			w.piccolo(t("esame", Component.translatable("trapani_mafia.ospedale.esame." + exam)));
		}
		if (c != null) {
			w.testo(Component.translatable(c.referto()));
		}
		w.dato(t("esito"), Component.translatable("trapani_mafia.ospedale.esito.nome." + e.esito()));
		return w.dato(t("ticket"), e.ticket() > 0 ? Component.literal(Money.format(e.ticket())) : t("ticket.niente"));
	}

	static Pagina episodio(Salute.Episodio e, int k, long today, boolean shown) {
		Pagina.Penna w = corpo(new Pagina.Penna().titolo(t("referto")), e, today);
		if (shown) {
			w.piccolo(t("mostrato"));
		} else {
			w.tasto(t("tasto.mostra"), APP + ":mostra");
		}
		return w.pagina(APP + "/ep/" + k);
	}

	/** The letter one goes home with. */
	static Pagina lettera(Salute.Episodio e, Salute s, long today, String book) {
		Pagina.Penna w = corpo(new Pagina.Penna().titolo(t("lettera")), e, today);
		Condizione c = Condizione.di(e.condizione());
		if (c != null) {
			w.riga().testo(t("indicazioni." + (c.rete().equals("cuore") ? "cuore" : c.livello() <= 2 ? "gravi" : c.livello() == 3 ? "serie" : "lievi")));
		}
		if (!s.ricetta().isEmpty()) {
			w.dato(t("ricetta"), Component.translatable("trapani_mafia.ospedale.cura." + s.ricetta())).piccolo(t("ricetta.nota")).tasto(t("tasto.farmacia"), book + ":farmacia");
		}
		return w.piccolo(t("lettera.nota")).pagina(book);
	}

	private static Pagina.Penna carta(String name, String number) {
		return new Pagina.Penna().titolo(t("tessera")).dato(t("tessera.nome"), Component.literal(name)).dato(t("tessera.numero"), Component.literal(number)).dato(t("tessera.esenzione"), t("tessera.esenzione.valore")).piccolo(t("tessera.nota"));
	}

	static Pagina tessera(String name, String number, String book) {
		return carta(name, number).pagina(book);
	}

	static Pagina tesseraApp(String name, String number, boolean has) {
		Pagina.Penna w = carta(name, number);
		if (!has) {
			w.tasto(t("tasto.copia"), APP + ":copia");
		}
		return w.pagina(APP + "/tessera");
	}

	static Pagina visite() {
		Pagina.Penna w = new Pagina.Penna().titolo(t("visite"));
		for (double[] h : Degenza.orari()) {
			w.dato(t("visite.orario"), t("visite.dalle", Degenza.orologio(h[0]), Degenza.orologio(h[1])));
		}
		w.testo(t("visite.regola", Degenza.visitatori())).piccolo(t("visite.nota"));
		for (Presidio p : Presidio.tutti()) {
			w.tasto(Component.literal(p.nome()), APP + ":osp/" + p.id());
		}
		return w.pagina(APP + "/visite");
	}

	static Pagina tutele(Salute s) {
		Pagina.Penna w = new Pagina.Penna().titolo(t("tutele")).testo(t("tutele.testo"));
		for (Tutela u : Tutela.values()) {
			w.dato(Component.translatable(u.key()), t(s.vuole(u) ? "si" : "no")).tasto(t(s.vuole(u) ? "tasto.togli" : "tasto.metti"), APP + ":tutela/" + u.id());
		}
		return w.piccolo(t("tutele.nota")).pagina(APP + "/tutele");
	}

	/** For the drawings of the pages. */
	static List<String> pagine() {
		return List.of("casa", "episodi", "episodio", "lettera", "tessera", "visite", "tutele");
	}
}
