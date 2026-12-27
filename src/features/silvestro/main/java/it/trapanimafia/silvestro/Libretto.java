package it.trapanimafia.silvestro;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.SanSilvestro;
import it.trapanimafia.core.TrapaniConfig;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.compra.Disegno;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.silvestro.Catalogo.Prodotto;
import it.trapanimafia.silvestro.Ordinanza.Regola;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/**
 * The sheets one can read (phase 31 [CB-2, CB-4, CB-12]): the label of a thing in the hand, the ordinance of the town one is in, and how loud and how bright one wants the night. Server thread.
 */
final class Libretto {
	static final String LIBRO = "botti";
	private static final String T = "trapani_mafia.silvestro.gusti.", O = "trapani_mafia.silvestro.ordinanza.";
	private static AttachmentType<Preferenze> gusti;

	private Libretto() {
	}

	static void register() {
		gusti = AttachmentRegistry.create(TrapaniIds.id("silvestro_gusti"), b -> b.persistent(Preferenze.CODEC).copyOnDeath());
		Pagine.register(LIBRO, new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				if (about.startsWith("etichetta/")) {
					Prodotto one = Catalogo.di(about.substring(10));
					return one == null ? null : Etichetta.pagina(one, Ordinanza.vieta(one, comune(p), giorno(p), Luogo.isolato(p.getX(), p.getZ()))).tasto(Component.translatable(O + "leggi"), LIBRO + ":ordinanza").pagina("botti/etichetta");
				}
				if (about.equals("conti")) {
					Comuni.Profilo town = Comuni.of(comune(p));
					return Consumi.di(town == null ? 54_900 : town.abitanti(), Esposti.tranquilla()).pagina(Annali.di(p).spesi());
				}
				return about.equals("ordinanza") ? ordinanza(comune(p), giorno(p)) : gusti(di(p), SanSilvestro.di(giorno(p)) == SanSilvestro.Fase.PRIMO || SanSilvestro.di(giorno(p)) == SanSilvestro.Fase.FESTE);
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				switch (action) {
					case "ordinanza", "gusti", "conti" -> Pagine.apri(p, LIBRO + ":" + action);
					default -> {
						if (about.equals("gusti")) {
							metti(p, di(p).tocca(action));
						}
					}
				}
			}
		});
	}

	static long giorno(ServerPlayer p) {
		return CityCalendar.day(p.level().getServer().overworld().getOverworldClockTime());
	}

	static double ora(ServerPlayer p) {
		return CityCalendar.hour(p.level().getServer().overworld().getOverworldClockTime());
	}

	/** The town one is in; at sea, that of the harbour one has left. */
	static String comune(ServerPlayer p) {
		Comuni.Profilo town = Comuni.at(p.getX(), p.getZ());
		return town == null ? "trapani" : town.id();
	}

	static Preferenze di(ServerPlayer p) {
		return p.getAttachedOrElse(gusti, Preferenze.SOLITE);
	}

	static void metti(ServerPlayer p, Preferenze how) {
		p.setAttached(gusti, how);
		manda(p);
	}

	/** Tells the screen of a player how they want it. */
	static void manda(ServerPlayer p) {
		if (ServerPlayNetworking.canSend(p, Messaggi.Gusti.TYPE)) {
			ServerPlayNetworking.send(p, new Messaggi.Gusti(di(p), Esposti.tranquilla()));
		}
	}

	static void etichetta(ServerPlayer p, String id) {
		Pagine.mostra(p, LIBRO + ":etichetta/" + id);
	}

	// ------------------------------------------------------------------ the sheets

	private static Component acceso(boolean on) {
		return Component.translatable(T + (on ? "si" : "no"));
	}

	/** Volume, flashes, sparks, only lights; with {@code accounts} also the way to what everybody has spent. Pure. */
	static Pagina gusti(Preferenze g, boolean accounts) {
		int w = Disegno.LARGO;
		Disegno d = new Disegno(54).pieno(0, 0, w, 54, 0x141B30);
		for (int k = 0; k < 10; k++) { // the bar of the volume
			d.pieno(12 + 16 * k, 44 - 3 * k, 24 + 16 * k, 48, k * 10 < g.volume() && !(g.soloLuci() && k > 1) ? 0xF4B93E : 0x2F3A58);
		}
		for (int k = 0; k < (g.poche() ? 5 : 14); k++) { // a flower of sparks
			double a = k * Math.PI * 2 / (g.poche() ? 5 : 14);
			d.linea(g.lampi() ? 0xFFF0B0 : 0x8A94B8, (int) (34 + 5 * Math.cos(a)), (int) (18 + 5 * Math.sin(a)), (int) (34 + 14 * Math.cos(a)), (int) (18 + 14 * Math.sin(a)));
		}
		Pagina.Penna p = new Pagina.Penna().titolo(Component.translatable(T + "titolo")).disegno(d).testo(Component.translatable(T + "testo"));
		p.dato(Component.translatable(T + "volume"), Component.literal(g.volume() + "%")).tasto(Component.translatable(T + "piu"), "botti:piu").tasto(Component.translatable(T + "meno"), "botti:meno");
		p.dato(Component.translatable(T + "lampi"), acceso(g.lampi())).tasto(Component.translatable(T + (g.lampi() ? "lampi.via" : "lampi.metti")), "botti:lampi");
		p.dato(Component.translatable(T + "poche"), acceso(g.poche())).tasto(Component.translatable(T + (g.poche() ? "poche.via" : "poche.metti")), "botti:poche");
		p.dato(Component.translatable(T + "luci"), acceso(g.soloLuci())).tasto(Component.translatable(T + (g.soloLuci() ? "luci.via" : "luci.metti")), "botti:luci");
		if (accounts) { // in the first days of January
			p.riga().tasto(Component.translatable("trapani_mafia.silvestro.conti.apri"), "botti:conti");
		}
		return p.riga().piccolo(Component.translatable(T + "nota")).piccolo(Component.translatable(T + "didascalie")).tasto(Component.translatable(T + "solite"), "botti:solite").pagina("botti/gusti");
	}

	/** What the mayor of a town forbids these days, in the words of the game. Pure. */
	static Pagina ordinanza(String town, long day) {
		Regola now = Ordinanza.regola(town, day);
		Comuni.Profilo c = Comuni.of(town);
		String name = c == null ? "Trapani" : c.nome();
		int w = Disegno.LARGO;
		Disegno d = new Disegno(60).pieno(0, 0, w, 60, 0xE9E2CE).pieno(46, 4, 134, 60, 0xFBF8EE).cornice(46, 4, 133, 59, 0xB7AC90).poligono(0x3A5A8A, 84, 8, 96, 8, 96, 16, 90, 21, 84, 16);
		for (int k = 0; k < 5; k++) {
			d.pieno(56, 26 + 6 * k, k == 4 ? 96 : 124, 28 + 6 * k, 0xA9A290);
		}
		d.poligono(0xC8362E, 112, 46, 120, 46, 124, 50, 124, 54, 120, 58, 112, 58, 108, 54, 108, 50).pieno(113, 51, 119, 53, 0xFBF8EE);
		Pagina.Penna p = new Pagina.Penna().titolo(Component.translatable(O + "titolo", name)).disegno(d);
		if (TrapaniConfig.get().newYear.quietNight && SanSilvestro.feste(day)) {
			p.buono(Component.translatable(O + "tranquilla"));
		}
		if (now == Regola.NESSUNA) {
			return p.testo(Component.translatable(O + (SanSilvestro.feste(day) ? "nessuna" : "non_ora"))).piccolo(Component.translatable(O + "buonsenso")).pagina("botti/ordinanza");
		}
		p.testo(Component.translatable(O + (now == Regola.SCOPPI ? "scoppi" : "isolate"))).riga();
		if (now == Regola.SCOPPI) {
			p.male(Component.translatable(O + "vietati")).buono(Component.translatable(O + "ammessi"));
		}
		return p.dato(Component.translatable(O + "fino"), Component.translatable(O + "epifania")).dato(Component.translatable(O + "multa"), Component.translatable(O + "da_a", euro(Ordinanza.testo(town).minimo()), euro(Ordinanza.testo(town).massimo())))
				.piccolo(Component.translatable(O + "sequestro")).piccolo(Component.translatable(O + "spettacoli")).piccolo(Component.translatable(O + "fonte")).pagina("botti/ordinanza");
	}

	private static String euro(long cents) {
		return it.trapanimafia.economy.Money.format(cents);
	}
}
