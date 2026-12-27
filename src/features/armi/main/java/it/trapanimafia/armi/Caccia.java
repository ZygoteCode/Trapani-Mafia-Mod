package it.trapanimafia.armi;

import it.trapanimafia.armi.ChiPuoPortare.Luogo;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.phone.NewsDesk;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.RealEstateService;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.usi.Usi;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Util;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Going hunting, as far as papers and places go (phase 29 [AR-22, AR-24, AR-45]): the card of the season from any town hall, the app that says where one stands, what is open and until when, the cross to make before going out. Server thread; the
 * map is drawn aside.
 */
final class Caccia {
	/** Whether a court has stopped the hunting on a day [AR-43]; nobody says so until somebody does. */
	static volatile java.util.function.LongPredicate sospesa = day -> false;
	/** The step of the map, in blocks, and how many it has across and down. */
	static final int PASSO = 40, LARGA = 58, ALTA = 38;

	private record Qui(int x, int z, long day, Zone.Dove dove) {
	}

	private record Carta(int x, int z, Zone.Che[][] che) {
	}

	private static final Map<UUID, Qui> DOVE = new HashMap<>();
	private static final Map<UUID, Carta> CARTE = new HashMap<>();
	private static final Set<UUID> CHIESTE = new HashSet<>();

	private Caccia() {
	}

	static void clear() {
		DOVE.clear();
		CARTE.clear();
		CHIESTE.clear();
	}

	/** What the ground somebody stands on is: looked at again when they have moved a few steps. */
	static Zone.Dove dove(ServerPlayer p) {
		Qui q = DOVE.get(p.getUUID());
		if (q == null || Math.abs(q.x - p.getBlockX()) + Math.abs(q.z - p.getBlockZ()) > 5) {
			q = new Qui(p.getBlockX(), p.getBlockZ(), 0, Zone.di(p.getX(), p.getZ()));
			DOVE.put(p.getUUID(), q);
		}
		return q.dove;
	}

	/** Whether somebody lives in one of the towns of a district: on the islands only they hunt. */
	private static boolean residente(ServerPlayer p, Calendario.Ambito a) {
		int[] home = RealEstateService.portaInCitta(p.level().getServer(), p.getUUID());
		Comuni.Profilo town = home == null ? null : Comuni.at(home[0], home[1]);
		return town != null && a.comuni().contains(town.id());
	}

	/** What is in the way of who wants to begin there and then: the end of a key, or nothing. */
	static String manca(ServerPlayer p, Zone.Dove where, long day, double hour) {
		Calendario.Perche today = Calendario.giornata(day, sospesa.test(day));
		double[] h = Calendario.ore(null, day);
		return !where.libera() ? "zona." + where.che().name().toLowerCase(java.util.Locale.ROOT) : !today.si() ? "caccia.perche." + today.name().toLowerCase(java.util.Locale.ROOT) : where.ambito().soloResidenti() && !residente(p, where.ambito()) ? "caccia.perche.residenti"
				: hour < h[0] || hour > h[1] ? "caccia.perche.ora" : p.isPassenger() ? "caccia.perche.veicolo" : Carte.tesserino(p).per(day).di(day) == null ? "caccia.perche.segna" : "";
	}

	static void register() {
		Luoghi.aggiungi((p, day, hour) -> {
			if (!Parte.CACCIA.acceso() || Luoghi.aCasa(p)) {
				return null;
			}
			Zone.Dove d = dove(p);
			if (d.che() == Zone.Che.ABITATO || d.che() == Zone.Che.ACQUA) {
				return null;
			}
			String missing = manca(p, d, day, hour);
			return new Luoghi.Qui(d.libera() ? Luogo.CACCIA : Luogo.VIETATO, missing.isEmpty(), missing.isEmpty() ? "" : "trapani_mafia.armi." + missing);
		});
		Usi.COMUNE.add(p -> {
			long day = Carte.giorno(p);
			if (!Parte.CACCIA.acceso() || !vicina(day) || !Carte.ha(p, Documento.PORTO_CACCIA) || Carte.ha(p, Documento.TESSERINO)) {
				return false;
			}
			Pagine.mostra(p, "caccia:rilascio");
			return true;
		});
		Pagine.app("caccia", new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				return Caccia.pagina(p, about);
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				Caccia.tasto(p, action);
			}
		});
		NewsDesk.addSpecial(day -> CityCalendar.cycleDay(day) == Calendario.DAL ? "trapani_mafia.news.special.apertura_caccia" : CityCalendar.cycleDay(day) == Calendario.AL + 1 ? "trapani_mafia.news.special.chiusura_caccia" : null);
	}

	/** Whether the card of a season may be asked for: from two days of the game before it opens until it shuts. */
	static boolean vicina(long day) {
		return Calendario.stagione(day) || Calendario.stagione(day + 2);
	}

	private static Pagina pagina(ServerPlayer p, String about) {
		long day = Carte.giorno(p);
		double hour = Carte.ora(p);
		Documenti d = Carte.di(p);
		Tesserino card = Carte.tesserino(p).per(day);
		if (!Parte.CACCIA.acceso()) {
			return PaginaCaccia.spenta();
		}
		return switch (about) {
			case "calendario" -> PaginaCaccia.calendario(day, sospesa.test(day));
			case "tesserino" -> PaginaCaccia.tesserino(card, d.ha(Documento.TESSERINO, day), day);
			case "rilascio" -> PaginaCaccia.rilascio(d, day);
			case "mattina" -> PaginaUscite.mattina(Carte.uscita(p), Uscite.mattina(day), Uscite.mattina(day + 1), Mattina.manca(p, day + 1), card, day, hour);
			case "caffe" -> Uscite.mattina(day) == null || Carte.uscita(p).fase() != Uscita.Fase.BAR ? null : PaginaUscite.caffe(Uscite.mattina(day), Mattina.giroOfferto(p, day), Carte.uscita(p).cane());
			case "vigilanza" -> PaginaGuardia.vigilanza(Carte.vigile(p), Carte.vigilato(p), Volontari.manca(p), Volontari.apre(day, hour), day);
			case "verifica" -> Volontari.davanti(p) == null ? null : PaginaGuardia.verifica(Volontari.davanti(p), day);
			case "pranzo" -> PaginaUscite.pranzo(Mattina.aTavola(p), card.di(day) == null ? 0 : card.di(day).tutti());
			case "regole" -> PaginaUscite.regole(Battuta.posta(p.getUUID(), day), Vestiti.visibile(p));
			case "battuta" -> {
				long on = Uscite.battuta(day) != null && Battuta.fase(hour) != Battuta.Fase.FINITA && Carte.uscita(p).iscritto() == day ? day : Uscite.prossima(day + 1);
				yield PaginaUscite.battuta(Carte.uscita(p), on < 0 ? null : Uscite.battuta(on), on, on < 0 ? "" : Squadra.manca(p, on), Battuta.posta(p.getUUID(), on), day, hour);
			}
			case "mappa" -> {
				Carta map = CARTE.get(p.getUUID());
				if (map == null || Math.hypot(map.x - p.getX(), map.z - p.getZ()) > PASSO * 4) {
					chiede(p);
				}
				yield PaginaCaccia.mappa(map == null ? null : map.che, map == null ? 0 : map.x, map == null ? 0 : map.z, p.getX(), p.getZ());
			}
			default -> {
				Zone.Dove where = dove(p);
				yield PaginaCaccia.oggi(where, manca(p, where, day, hour), card, d, Carte.uscita(p), day, hour, sospesa.test(day), DallAlto.resta(p));
			}
		};
	}

	/** Draws the map aside, and shows it when it is ready. */
	private static void chiede(ServerPlayer p) {
		if (!CHIESTE.add(p.getUUID())) {
			return;
		}
		int x = p.getBlockX(), z = p.getBlockZ();
		UUID who = p.getUUID();
		var server = p.level().getServer();
		Util.backgroundExecutor().execute(() -> {
			Zone.Che[][] map = Zone.mappa(x, z, PASSO, LARGA, ALTA);
			server.execute(() -> {
				CHIESTE.remove(who);
				CARTE.put(who, new Carta(x, z, map));
				ServerPlayer q = server.getPlayerList().getPlayer(who);
				if (q != null) {
					Pagine.rinfresca(q, "caccia");
				}
			});
		});
	}

	private static void tasto(ServerPlayer p, String action) {
		if (action.equals("associazioni") && Parte.CACCIA.acceso()) {
			Sedi.daTelefono(p);
			return;
		}
		long day = Carte.giorno(p);
		if (action.startsWith("vai/")) {
			Pagine.apri(p, "caccia:" + action.substring(4));
		} else if (action.startsWith("esco/")) {
			Mattina.tasto(p, action.substring(5));
		} else if (action.startsWith("squadra/")) {
			Squadra.tasto(p, action.substring(8));
		} else if (action.startsWith("vigila/")) {
			Volontari.tasto(p, action.substring(7));
		} else if (action.equals("manuale")) {
			Pagine.mostra(p, "documenti:manuale");
		} else if (action.equals("segna")) {
			Zone.Dove where = dove(p);
			if (Carte.ha(p, Documento.TESSERINO) && where.ambito() != null && Calendario.giornata(day, sospesa.test(day)).si() && Carte.tesserino(p).puo(day)) {
				Carte.salva(p, Carte.tesserino(p).segna(day, where.ambito().id()));
				p.level().playSound(null, p.blockPosition(), ArmiSuoni.FOGLIO, SoundSource.PLAYERS, 0.6f, 1);
			}
		} else if (action.equals("ritira") && vicina(day) && Carte.ha(p, Documento.PORTO_CACCIA) && !Carte.ha(p, Documento.TESSERINO)) {
			if (EconomyService.pay(p, Dati.prezzo("tesserino"), "trapani_mafia.ledger.tesserino", "")) {
				Carte.salva(p, Carte.di(p).rilascia(Documento.TESSERINO, day));
				Carte.salva(p, new Tesserino(Tesserino.stagione(day + (Calendario.stagione(day) ? 0 : 2)), java.util.List.of()));
				p.level().playSound(null, p.blockPosition(), ArmiSuoni.TIMBRO, SoundSource.PLAYERS, 0.8f, 1);
			} else {
				p.sendOverlayMessage(Component.translatable("trapani_mafia.armi.licenze.soldi"));
			}
		}
	}

	/** In the morning of the first day and of the last: who has a licence is told. */
	static void avvisa(ServerPlayer p, long day) {
		int c = CityCalendar.cycleDay(day);
		if (Parte.CACCIA.acceso() && Carte.ha(p, Documento.PORTO_CACCIA) && (c == Calendario.DAL - 2 || c == Calendario.DAL || c == Calendario.AL)) {
			PhoneService.notify(p, Component.translatable("trapani_mafia.armi.caccia.regione"), "caccia", Component.translatable("trapani_mafia.armi.caccia.avviso." + (c == Calendario.AL ? "ultimo" : c == Calendario.DAL ? "primo" : "tesserino")));
		}
	}
}
