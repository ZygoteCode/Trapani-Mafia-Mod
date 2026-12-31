package it.trapanimafia.provincia.client;

import it.trapanimafia.TrapaniMafiaMod;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.core.provincia.Allerte;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.core.provincia.Comuni.Problema;
import it.trapanimafia.core.provincia.Folla;
import it.trapanimafia.core.provincia.Mappa;
import it.trapanimafia.economy.Money;
import it.trapanimafia.memoria.client.MemoriaClient;
import it.trapanimafia.memoria.client.PagineProvincia;
import it.trapanimafia.phone.client.PhoneApps;
import it.trapanimafia.provincia.Acquedotto;
import it.trapanimafia.provincia.AllerteMeteo;
import it.trapanimafia.provincia.Amministrazione;
import it.trapanimafia.provincia.Bollettino;
import it.trapanimafia.provincia.CantieriEuro;
import it.trapanimafia.provincia.CaseAntiche;
import it.trapanimafia.provincia.Associazioni;
import it.trapanimafia.provincia.BancoMercato;
import it.trapanimafia.provincia.Commissioni;
import it.trapanimafia.provincia.Conferimento;
import it.trapanimafia.provincia.Consorzio;
import it.trapanimafia.provincia.Demografia;
import it.trapanimafia.provincia.Egadi;
import it.trapanimafia.provincia.Elezioni;
import it.trapanimafia.provincia.Filiera;
import it.trapanimafia.provincia.GiroAutobotte;
import it.trapanimafia.provincia.Navetta;
import it.trapanimafia.provincia.NavettaPlan;
import it.trapanimafia.provincia.Opifici;
import it.trapanimafia.provincia.PacchiPaesi;
import it.trapanimafia.provincia.Opificio;
import it.trapanimafia.provincia.Pratica;
import it.trapanimafia.provincia.ProvinciaServer;
import it.trapanimafia.provincia.Racconto;
import it.trapanimafia.provincia.Rinascita;
import it.trapanimafia.provincia.Soci;
import it.trapanimafia.provincia.StatoProvincia;
import it.trapanimafia.provincia.pompieri.Presidi;
import it.trapanimafia.provincia.Torneo;
import it.trapanimafia.provincia.Strade;
import it.trapanimafia.provincia.Tratte;
import it.trapanimafia.provincia.Turismo;
import it.trapanimafia.provincia.fuoco.Rischio;
import it.trapanimafia.viaggi.Provincia;
import it.trapanimafia.viaggi.Rotte;
import it.trapanimafia.core.provincia.Corriere;
import it.trapanimafia.core.provincia.Pendolari;
import it.trapanimafia.provincia.Agenda;
import it.trapanimafia.provincia.Mari;
import it.trapanimafia.provincia.Milo;
import it.trapanimafia.provincia.Municipio;
import it.trapanimafia.provincia.Opere;
import it.trapanimafia.provincia.RadioFicodindia;
import it.trapanimafia.provincia.RitornoInPorto;
import it.trapanimafia.provincia.ScuolaPlan;
import it.trapanimafia.provincia.Scuolabus;
import it.trapanimafia.provincia.Sedute;
import it.trapanimafia.provincia.Testate;
import it.trapanimafia.world.live.treno.Treni;
import it.trapanimafia.world.signals.Linee;
import it.trapanimafia.world.live.Flotta;
import it.trapanimafia.world.live.Mercati;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.screens.ConfirmLinkScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.util.FormattedCharSequence;

import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * «Provincia» (phase 12; phase 20 [PV-1, 7, 10, 12, 39]): the province of Trapani as it is today. The map, coloured by zone or by a problem; the bulletin of the
 * roads; the Libero Consorzio; and a page for each comune, that begins with today (who lives there, the feast, the problem of the moment, who runs it) and goes
 * on with what the studies tell of it: history, landscape, work, food, feasts, words, people, and, always last, the documented history of the mafia with the response to it.
 */
final class ProvinciaApp implements PhoneApps.App {
	private static final int INK = 0xFF20242B, GREY = 0xFF6A7480, SOFT = 0xFF4A5260, HEAD = 0xFF3E6B8A, GOOD = 0xFF2E7D4F, BAD = 0xFFA33A2B, GOLD = 0xFF8A6D3B, LINK = 0xFF2F5FA8;
	private static final String KEY = "trapani_mafia.provincia.";

	enum Pagina {
		MAPPA, STRADE, ORARI, AGENDA, RACCOLTI, TORNEO, GIORNALI, CONSORZIO, COMUNI
	}

	/** Something one can touch: its box in the content, and what it does. */
	private record Tocco(int x0, int y0, int x1, int y1, Runnable does) {
	}

	private static volatile StatoProvincia state;
	private final List<Tocco> touches = new ArrayList<>();
	Pagina page = Pagina.MAPPA;
	/** What the map is coloured by: null the zones. */
	Problema theme;
	/** The comune whose page is open, or null. */
	private String open;
	private boolean council;
	/** Where the content begins: the boxes are kept from there. */
	private int left, top;
	/** Where the map is in the content (left, top, width, height), or null when it is not there. */
	private int[] mapped;

	static void register() {
		ClientPlayNetworking.registerGlobalReceiver(ProvinciaServer.Vista.TYPE, (v, context) -> {
			state = StatoProvincia.leggi(v.stato());
			ProvinciaServer.ricevuta(state);
		});
		ClientPlayNetworking.registerGlobalReceiver(ProvinciaServer.Giornale.TYPE, (v, context) -> {
			for (Testate t : Testate.values()) {
				if (t.id().equals(v.testata()) && state != null) {
					context.client().execute(() -> Minecraft.getInstance().gui.setScreen(new GiornaleZonaScreen(t, state)));
				}
			}
		});
		PhoneApps.register(new ProvinciaApp());
		KiteRenderer.register();
		PhoneApps.register(new it.trapanimafia.realestate.client.PaginaApp("anticorpi", Component.translatable("trapani_mafia.phone.app.anticorpi"), 0xFF3B7A57, "Ant", 27, null, 48));
		PhoneApps.register(new it.trapanimafia.realestate.client.PaginaApp("campagna", Component.translatable("trapani_mafia.phone.app.campagna"), 0xFF6E8E3C, "Cam", 26, null, 48));
		PhoneApps.register(new it.trapanimafia.realestate.client.PaginaApp("giornate", Component.translatable("trapani_mafia.phone.app.giornate"), 0xFFD9822B, "Gio", 8, null, 48));
	}

	public String id() { return "provincia"; }
	public Component name() { return Component.translatable("trapani_mafia.phone.app.provincia"); }
	public int color() { return HEAD; }
	public String glyph() { return "Prv"; }
	public int order() { return 89; }

	@Override
	public void onOpen() {
		open = null;
		council = false;
		page = Pagina.MAPPA;
		PagineProvincia.all();
		if (ClientPlayNetworking.canSend(ProvinciaServer.Chiedi.TYPE)) {
			ClientPlayNetworking.send(new ProvinciaServer.Chiedi());
		}
	}

	@Override
	public boolean back() {
		if (open == null) {
			return false;
		}
		open = null;
		council = false;
		return true;
	}

	@Override
	public boolean click(double x, double y) {
		if (mapped != null && x >= mapped[0] && x < mapped[0] + mapped[2] && y >= mapped[1] && y < mapped[1] + mapped[3]) {
			Comuni.Profilo c = CartaProvincia.under((x - mapped[0]) * CartaProvincia.W / mapped[2], (y - mapped[1]) * CartaProvincia.H / mapped[3]);
			if (c != null) {
				show(c.id());
			}
			return true;
		}
		for (Tocco t : List.copyOf(touches)) {
			if (x >= t.x0 && x < t.x1 && y >= t.y0 && y < t.y1) {
				t.does.run();
				return true;
			}
		}
		return false;
	}

	private void touch(int x0, int y0, int x1, int y1, Runnable does) {
		touches.add(new Tocco(x0 - left, y0 - top, x1 - left, y1 - top, does));
	}

	void show(String comune) {
		open = comune;
		council = false;
	}

	@Override
	public int render(GuiGraphicsExtractor g, Font font, int x, int y, int w, int h, int scroll) {
		touches.clear();
		mapped = null;
		left = x;
		top = y;
		StatoProvincia s = state;
		if (open != null) {
			return comune(g, font, x, y, w, s, Comuni.of(open)) - top + 4;
		}
		// the pages, as wide as their names, on as many rows as they take
		int at = x;
		for (Pagina p : Pagina.values()) {
			Component name = Component.translatable(KEY + "pagina." + p.name().toLowerCase(Locale.ROOT));
			int wide = font.width(name) + 7;
			if (at > x && at + wide > x + w) {
				at = x;
				y += 15;
			}
			g.fill(at, y, at + wide, y + 13, p == page ? HEAD : 0xFFD6DCE2);
			g.text(font, name, at + 4, y + 3, p == page ? 0xFFFFFFFF : INK, false);
			touch(at, y, at + wide, y + 13, () -> page = p);
			at += wide + 2;
		}
		y += 17;
		if (s == null && page != Pagina.COMUNI) {
			return wrap(g, font, Component.translatable(KEY + "attesa"), x, y, w, GREY) - top + 4;
		}
		return switch (page) {
			case MAPPA -> map(g, font, x, y, w, s);
			case STRADE -> roads(g, font, x, y, w, s);
			case ORARI -> hours(g, font, x, y, w, s);
			case AGENDA -> agenda(g, font, x, y, w, s);
			case RACCOLTI -> harvests(g, font, x, y, w, s);
			case TORNEO -> league(g, font, x, y, w, s);
			case GIORNALI -> papers(g, font, x, y, w, s);
			case CONSORZIO -> assembly(g, font, x, y, w, s);
			case COMUNI -> list(g, font, x, y, w, s);
		} - top + 4;
	}

	private int map(GuiGraphicsExtractor g, Font font, int x, int y, int w, StatoProvincia s) {
		int mw = w, mh = w * CartaProvincia.H / CartaProvincia.W;
		CartaProvincia.of(s, theme).draw(g, x, y, mw, mh);
		int oy = y;
		// where the player is, and the name of the comune under the mouse of who touches: a touch opens its page
		var me = Minecraft.getInstance().player;
		if (me != null) {
			double[] at = CartaProvincia.at(me.getX(), me.getZ(), false);
			int px = x + (int) (at[0] * mw / CartaProvincia.W), py = y + (int) (at[1] * mh / CartaProvincia.H);
			if (px > x && px < x + mw && py > y && py < y + mh) {
				g.fill(px - 2, py - 2, px + 3, py + 3, 0xFFFFFFFF);
				g.fill(px - 1, py - 1, px + 2, py + 2, 0xFF1E6FD0);
			}
		}
		mapped = new int[] {x - left, oy - top, mw, mh};
		y += mh + 3;
		y = errands(g, font, x, y, w, s, null);
		y = alert(g, font, x, y, w, s);
		// what the colours say: the button goes round the problems
		Component what = theme == null ? Component.translatable(KEY + "tema.zone") : Component.translatable(KEY + "problema." + theme.name().toLowerCase(Locale.ROOT));
		g.fill(x, y, x + w, y + 13, 0xFFE4E8EC);
		g.text(font, Component.translatable(KEY + "tema", what), x + 4, y + 3, INK, false);
		g.text(font, "›", x + w - 9, y + 3, HEAD, false);
		touch(x, y, x + w, y + 13, () -> theme = theme == null ? Problema.values()[0] : theme.ordinal() + 1 < Problema.values().length ? Problema.values()[theme.ordinal() + 1] : null);
		y += 16;
		if (theme != null) {
			for (int i = 0; i < w; i++) {
				g.fill(x + i, y, x + i + 1, y + 4, CartaProvincia.indice(15 + 70.0 * i / w));
			}
			g.text(font, Component.translatable(KEY + "tema.male"), x, y + 6, GREY, false);
			Component well = Component.translatable(KEY + "tema.bene");
			g.text(font, well, x + w - font.width(well), y + 6, GREY, false);
			y += 18;
		}
		if (theme == Problema.ACQUA) {
			y = sources(g, font, x, y, w, s);
		} else if (theme == Problema.INCENDI) {
			int danger = Rischio.di(s.giorno);
			Rischio.Livello level = Rischio.livello(danger);
			g.fill(x, y, x + w, y + 7, 0xFFD6DCE2);
			g.fill(x, y, x + w * danger / 100, y + 7, new int[] {0xFF5E9E4A, 0xFFE8C22A, 0xFFE8842A, 0xFFC02B22}[level.ordinal()]);
			y = wrap(g, font, Component.translatable("trapani_mafia.fuoco.rischio", Component.translatable("trapani_mafia.fuoco.livello." + level.name().toLowerCase(Locale.ROOT))).withStyle(ChatFormatting.BOLD), x, y + 10, w, INK);
			y = wrap(g, font, Component.translatable("trapani_mafia.fuoco.consiglio." + level.name().toLowerCase(Locale.ROOT)), x, y, w, SOFT) + 3;
			y = farthest(g, font, x, y, w, s);
		} else if (theme == Problema.SPOPOLAMENTO) {
			y = leaving(g, font, x, y, w, s);
		} else if (theme == Problema.TURISMO) {
			y = fullest(g, font, x, y, w, s);
		}
		y = wrap(g, font, Component.translatable(KEY + "meteo", Racconto.SCHERMO.tempo(s.giorno)), x, y, w, SOFT) + 3;
		y = wrap(g, font, Component.translatable(KEY + "ultime").withStyle(ChatFormatting.BOLD), x, y, w, HEAD);
		return news(g, font, x, y, w, s, null, 6);
	}

	/** The towns that wait longest for the fire brigade, with the posts that are on duty now. */
	private int farthest(GuiGraphicsExtractor g, Font font, int x, int y, int w, StatoProvincia s) {
		var posts = Presidi.attivi(s, s.giorno);
		y = wrap(g, font, Component.translatable(KEY + "soccorso.titolo").withStyle(ChatFormatting.BOLD), x, y, w, HEAD);
		for (Comuni.Profilo c : Comuni.all().stream().filter(o -> !o.isola()).sorted(java.util.Comparator.comparingInt((Comuni.Profilo o) -> -Presidi.minuti(o, posts))).limit(8).toList()) {
			int from = y, minutes = Presidi.minuti(c, posts), bar = 52;
			Component much = Component.literal(minutes + "'");
			g.text(font, it.trapanimafia.client.Corto.di(font, c.nome(), w - bar - 24), x, y, INK, false);
			g.text(font, much, x + w - bar - 4 - font.width(much), y, SOFT, false);
			g.fill(x + w - bar, y + 2, x + w, y + 7, 0xFFD6DCE2);
			g.fill(x + w - bar, y + 2, x + w - bar + Math.min(bar, Math.max(1, bar * minutes / 32)), y + 7, minutes >= 20 ? 0xFFC9705E : minutes >= Presidi.LONTANO ? 0xFFE0A93E : 0xFF6FAE86);
			y += 11;
			touch(x, from, x + w, y, () -> show(c.id()));
		}
		return y + 4;
	}

	/** The towns with the most visitors today, and how long the queue is. */
	private int fullest(GuiGraphicsExtractor g, Font font, int x, int y, int w, StatoProvincia s) {
		y = wrap(g, font, Component.translatable("trapani_mafia.al_mare.titolo").withStyle(ChatFormatting.BOLD), x, y, w, HEAD);
		for (Comuni.Profilo c : Comuni.all().stream().sorted(java.util.Comparator.comparingInt((Comuni.Profilo c) -> -Folla.di(c, s.giorno))).limit(8).toList()) {
			int from = y, much = Folla.di(c, s.giorno), bar = 52;
			g.text(font, it.trapanimafia.client.Corto.di(font, c.nome(), w - bar - 4), x, y, INK, false);
			g.fill(x + w - bar, y + 2, x + w, y + 7, 0xFFD6DCE2);
			g.fill(x + w - bar, y + 2, x + w - bar + Math.max(1, bar * much / 135), y + 7, much >= Folla.PIENO ? 0xFFC9705E : much >= 55 ? 0xFFE0A93E : 0xFF6FAE86);
			y += 11;
			touch(x, from, x + w, y, () -> show(c.id()));
		}
		return y + 4;
	}

	/** The towns that have lost the most people in the last twelve years of the calendar, and those that have gained some. */
	private int leaving(GuiGraphicsExtractor g, Font font, int x, int y, int w, StatoProvincia s) {
		record Riga(Comuni.Profilo town, double change) {
		}
		List<Riga> all = Comuni.all().stream().map(c -> {
			Demografia.Vita v = Demografia.di(s, c.id());
			return new Riga(c, 100.0 * v.abitanti / v.storia.getFirst() - 100);
		}).sorted(java.util.Comparator.comparingDouble(Riga::change)).toList();
		y = wrap(g, font, Component.translatable("trapani_mafia.gente.classifica").withStyle(ChatFormatting.BOLD), x, y, w, HEAD);
		List<Riga> shown = new ArrayList<>(all.subList(0, 6));
		all.reversed().stream().filter(r -> r.change() > 0).limit(3).toList().reversed().forEach(shown::add);
		for (Riga r : shown) {
			int from = y, middle = x + w - 58, wide = (int) Math.min(34, Math.abs(r.change()) * 1.9);
			boolean down = r.change() < 0;
			g.text(font, it.trapanimafia.client.Corto.di(font, r.town().nome(), w - 98), x, y, INK, false);
			Component much = Component.literal(String.format(Locale.ITALY, "%+.1f%%", r.change()));
			g.text(font, much, x + w - font.width(much), y, down ? BAD : GOOD, false);
			g.fill(down ? middle - wide : middle - 34, y + 2, down ? middle : middle - 34 + wide, y + 7, down ? 0xFFC9705E : 0xFF6FAE86);
			y += 11;
			touch(x, from, x + w, y, () -> show(r.town().id()));
		}
		return y + 4;
	}

	/** Who lives in a comune: how many, how it goes, the shut homes, the school, the doctor, the bank, the post office. */
	private int people(GuiGraphicsExtractor g, Font font, int x, int y, int w, StatoProvincia s, Comuni.Profilo c) {
		String key = "trapani_mafia.gente.";
		Demografia.Vita v = Demografia.di(s, c.id());
		y = wrap(g, font, Component.translatable(key + "titolo").withStyle(ChatFormatting.BOLD), x, y + 2, w, HEAD);
		int change = Demografia.saldo(v);
		y = wrap(g, font, Component.translatable(key + (change < 0 ? "meno" : "piu"), String.format(Locale.ITALY, "%,d", v.abitanti), String.format(Locale.ITALY, "%,d", Math.abs(change))), x, y, w, change < 0 ? BAD : GOOD);
		// the years: a bar each, from a little under the least of them
		List<Integer> years = new ArrayList<>(v.storia);
		years.add(v.abitanti);
		int least = years.stream().mapToInt(Integer::intValue).min().orElse(0), most = years.stream().mapToInt(Integer::intValue).max().orElse(1), high = 26, wide = w / years.size();
		double low = least - Math.max(1, (most - least) * 0.35);
		for (int k = 0; k < years.size(); k++) {
			int up = (int) Math.max(2, high * (years.get(k) - low) / (most - low));
			g.fill(x + k * wide, y + 2 + high - up, x + k * wide + wide - 2, y + 2 + high, k == years.size() - 1 ? HEAD : 0xFFA9BCC9);
		}
		y += high + 5;
		y = share(g, font, x, y, w, Component.translatable(key + "case"), v.case_ / 1000);
		y = share(g, font, x, y, w, Component.translatable(key + "botteghe"), Demografia.serrande(s, c, s.giorno) / 1000.0);
		if (Demografia.seconde(c) >= 150) {
			y = share(g, font, x, y, w, Component.translatable(key + "seconde"), Demografia.seconde(c) / 1000.0);
		}
		y = wrap(g, font, Component.translatable(key + "scuola", Demografia.alunni(v), v.classi), x, y + 1, w, INK);
		if (v.pluriclassi > 0) {
			y = wrap(g, font, Component.translatable(key + (v.pluriclassi == 1 ? "pluriclasse" : "pluriclassi"), v.pluriclassi), x, y, w, GOLD);
		}
		int[] days = Demografia.giorni(c);
		y = v.medici >= v.medici_dovuti ? wrap(g, font, Component.translatable(key + "medici", v.medici), x, y, w, INK) : v.medici > 0 ? wrap(g, font, Component.translatable(key + "medici_pochi", v.medici, v.medici_dovuti), x, y, w, GOLD)
				: wrap(g, font, Component.translatable(key + "medico_giorni", Component.translatable(KEY + "giorno." + days[0]), Component.translatable(KEY + "giorno." + days[1])), x, y, w, BAD);
		if (v.banca != null) {
			y = wrap(g, font, Component.translatable(key + "banca", Component.translatable(KEY + "giorno." + Demografia.sportelloMobile(c))), x, y, w, GOLD);
		}
		if (Demografia.postaRidotta(c)) {
			y = wrap(g, font, Component.translatable(key + "posta"), x, y, w, GOLD);
		}
		return wrap(g, font, Component.translatable(key + "farmacia", Demografia.farmacia(c.zona(), s.giorno).nome()), x, y, w, SOFT) + 2;
	}

	/** The colours of the plaster a town allows, as they look on the wall: in the order of Restauro.colore. */
	private static final int[] INTONACI = {0xFFEFEBE2, 0xFFE9DEC5, 0xFFD5AD6B, 0xFFDEB19A, 0xFFC3885B, 0xFFE2CC95};

	/** The houses for one euro of a comune: those still free, how far the others are, and what to do with one's own. */
	private int euro(GuiGraphicsExtractor g, Font font, int x, int y, int w, StatoProvincia s, Comuni.Profilo c) {
		if (!Rinascita.adatto(c)) {
			return y;
		}
		String key = "trapani_mafia.euro.";
		var me = Minecraft.getInstance().player;
		String who = me == null ? "" : me.getUUID().toString();
		y = wrap(g, font, Component.translatable(key + "titolo").withStyle(ChatFormatting.BOLD), x, y + 2, w, HEAD);
		List<Rinascita.Casa> all = s.rinascita.paesi.getOrDefault(c.id(), List.of());
		int done = s.rinascita.finite(c.id());
		if (all.isEmpty()) {
			return wrap(g, font, Component.translatable(key + "nessuna", done), x, y, w, GREY) + 2;
		}
		if (done > 0) {
			y = wrap(g, font, Component.translatable(key + "riaperte", done), x, y, w, GOOD);
		}
		List<CaseAntiche.Vecchia> where = CaseAntiche.di(c.id());
		if (where == null) {
			return wrap(g, font, Component.translatable(KEY + "attesa"), x, y, w, GREY) + 2;
		}
		for (Rinascita.Casa h : all) {
			if (h.quale >= where.size()) {
				continue;
			}
			CaseAntiche.Vecchia v = where.get(h.quale);
			boolean mine = h.di(who), free = h.fase == Rinascita.Fase.LIBERA;
			int from = y, in = x + 7, wide = w - 7;
			y = wrap(g, font, Component.translatable(key + "voce", v.via(), v.metri()).withStyle(ChatFormatting.BOLD), in, y, wide, INK);
			Component stage = Component.translatable(key + "fase." + h.fase.name().toLowerCase(Locale.ROOT), Money.format(Rinascita.CAUZIONE));
			if (free) {
				y = wrap(g, font, stage, in, y, wide, GOLD);
			} else if (mine) {
				y = wrap(g, font, Component.translatable(key + "tua").withStyle(ChatFormatting.BOLD), in, y, wide, GOOD);
				if (h.fase == Rinascita.Fase.FINITA) {
					y = wrap(g, font, stage, in, y, wide, GOOD);
				} else {
					y = wrap(g, font, h.fino != null ? Component.translatable(key + "in_corso", stage, Racconto.SCHERMO.giorni(Math.max(1, h.fino - s.giorno))) : Component.translatable(key + "da_pagare", stage, Money.format(Rinascita.costo(h.fase, v.metri()))), in, y, wide, SOFT);
					if (Rinascita.mancaAtto(h)) {
						y = wrap(g, font, Component.translatable(key + "atto_manca", c.nome(), Money.format(Rinascita.ATTO)), in, y, wide, GOLD);
					}
					// how far the works are: six pieces
					for (int k = 1; k < Rinascita.Fase.FINITA.ordinal(); k++) {
						int px = in + (k - 1) * (wide / 5);
						g.fill(px, y + 1, px + wide / 5 - 2, y + 5, k < h.fase.ordinal() ? GOOD : k == h.fase.ordinal() ? h.fino != null ? 0xFFC08A2E : 0xFFE0C88E : 0xFFD6DCE2);
					}
					y += 8;
					if (h.fase == Rinascita.Fase.SGOMBERO && h.fino == null) {
						y = wrap(g, font, Component.translatable(key + "a_mano"), in, y, wide, GREY);
					}
					if (h.fase == Rinascita.Fase.FINITURE && h.fino == null) {
						y = wrap(g, font, Component.translatable(key + "colore"), in, y, wide, INK);
						for (int k = 0; k < INTONACI.length; k++) {
							int px = in + k * 17, colour = k;
							g.fill(px, y, px + 14, y + 12, k == h.colore ? INK : 0xFFB9C0C6);
							g.fill(px + 1, y + 1, px + 13, y + 11, INTONACI[k]);
							touch(px, y, px + 14, y + 12, () -> ClientPlayNetworking.send(new CantieriEuro.Mossa(c.id(), h.quale, "colore", colour)));
						}
						y += 15;
					}
					y = wrap(g, font, Component.translatable(key + "scade", Racconto.SCHERMO.giorni(Math.max(0, h.scadenza - s.giorno))), in, y, wide, GREY);
				}
			} else {
				y = wrap(g, font, Component.translatable(key + "di", h.nuovi() ? Component.translatable("trapani_mafia.rinascita.chi." + h.nome) : Component.literal(h.nome)).append(": ").append(stage), in, y, wide, SOFT);
			}
			int at = in;
			at = bottone(g, font, at, y, Component.translatable(key + "portami"), LINK, () -> {
				it.trapanimafia.world.route.GrandeVia.closed = () -> Strade.chiuse(s);
				it.trapanimafia.world.client.Navigator.go(Component.literal(v.via()), v.x(), v.z(), 0x2F6B4F);
				Minecraft.getInstance().gui.setScreen(null);
			});
			if (free && me != null && Math.hypot(me.getX() - v.x(), me.getZ() - v.z()) < 40 && Rinascita.inCorso(s, who) == null) {
				at = bottone(g, font, at, y, Component.translatable(key + "prendi"), GOOD, () -> ClientPlayNetworking.send(new CantieriEuro.Mossa(c.id(), h.quale, "prendi", 0)));
			}
			if (mine && h.fase != Rinascita.Fase.FINITA) {
				int[] hall = Rinascita.mancaAtto(h) ? Municipio.sede(c.id()) : null;
				if (hall != null && me != null && Math.hypot(me.getX() - hall[0], me.getZ() - hall[1]) <= Municipio.VICINO) {
					at = bottone(g, font, at, y, Component.translatable(key + "firma"), GOOD, () -> ClientPlayNetworking.send(new CantieriEuro.Mossa(c.id(), h.quale, "atto", 0)));
				} else if (hall != null) {
					at = bottone(g, font, at, y, Component.translatable(key + "al_municipio"), LINK, () -> {
						it.trapanimafia.world.route.GrandeVia.closed = () -> Strade.chiuse(s);
						it.trapanimafia.world.client.Navigator.go(Component.translatable("trapani_mafia.municipio.app.meta", c.nome()), hall[0], hall[1], 0x2F6FA8);
						Minecraft.getInstance().gui.setScreen(null);
					});
				} else if (h.fino == null) {
					at = bottone(g, font, at, y, Component.translatable(key + "ordina"), GOOD, () -> ClientPlayNetworking.send(new CantieriEuro.Mossa(c.id(), h.quale, "paga", 0)));
				}
				if (at + font.width(Component.translatable(key + "rinuncia")) + 8 > x + w) {
					at = in;
					y += 15;
				}
				bottone(g, font, at, y, Component.translatable(key + "rinuncia"), 0xFF9A7B73, () -> ClientPlayNetworking.send(new CantieriEuro.Mossa(c.id(), h.quale, "rinuncia", 0)));
			}
			y += 15;
			g.fill(x, from + 1, x + 3, y - 3, mine ? GOOD : free ? 0xFFE0B040 : 0xFFB9C0C6);
			y += 2;
		}
		return wrap(g, font, Component.translatable(key + "regola").withStyle(ChatFormatting.ITALIC), x, y, w, GREY) + 3;
	}

	/** A button as wide as its words. @return where the next one begins */
	private int bottone(GuiGraphicsExtractor g, Font font, int x, int y, Component words, int colour, Runnable does) {
		int wide = font.width(words) + 8;
		g.fill(x, y, x + wide, y + 13, colour);
		g.text(font, words, x + 4, y + 3, 0xFFFFFFFF, false);
		touch(x, y, x + wide, y + 13, does);
		return x + wide + 4;
	}

	private static int share(GuiGraphicsExtractor g, Font font, int x, int y, int w, Component what, double much) {
		g.text(font, what, x, y, INK, false);
		Component number = Component.translatable("trapani_mafia.gente.su_cento", Math.round(much * 100));
		g.text(font, number, x + w - font.width(number), y, SOFT, false);
		g.fill(x, y + 10, x + w, y + 12, 0xFFD6DCE2);
		g.fill(x, y + 10, x + (int) (w * Math.min(1, much)), y + 12, 0xFFB98A5A);
		return y + 15;
	}

	private double hour() {
		var level = Minecraft.getInstance().level;
		return level == null ? 0 : CityCalendar.hour(level.getOverworldClockTime());
	}

	/** The tournament of the towns: the round that is next or on, the four tables, who won it last. */
	private int league(GuiGraphicsExtractor g, Font font, int x, int y, int w, StatoProvincia s) {
		String key = "trapani_mafia.torneo.app.";
		long season = Torneo.stagione(s.giorno);
		int done = Torneo.giocati(s.giorno, hour()), next = Torneo.prossimo(s.giorno, hour());
		y = wrap(g, font, Component.translatable(key + "titolo").withStyle(ChatFormatting.BOLD), x, y, w, HEAD);
		y = wrap(g, font, Component.translatable(key + "intro"), x, y, w, GREY) + 2;
		if (season >= 0 && done < 7) {
			y = wrap(g, font, Component.translatable(key + "campione", Torneo.squadra(Torneo.vince(Torneo.turno(season - 1, 6).getFirst()))), x, y, w, GOLD) + 2;
		} else if (done == 7) {
			y = wrap(g, font, Component.translatable(key + "vinto", Torneo.squadra(Torneo.vince(Torneo.turno(season, 6).getFirst()))).withStyle(ChatFormatting.BOLD), x, y, w, GOLD) + 2;
		}
		for (int t = Math.max(0, done - 1); t < Math.min(7, done + 1); t++) { // the last one played and the next
			boolean past = t < done;
			if (t >= 5 && Torneo.giocati(s.giorno, hour()) < t) {
				break; // who plays is not known yet
			}
			long in = Torneo.quando(season, t) - s.giorno;
			Component when = Math.abs(in) <= 1 ? Component.translatable(key + (in == 0 ? "oggi" : in > 0 ? "domani" : "ieri")) : in > 0 ? Component.translatable(key + "tra", in) : Component.translatable(key + "fa", -in);
			y = wrap(g, font, Component.translatable(key + (t == 6 ? "finale" : t == 5 ? "semifinali" : "giornata"), t + 1).append(" · ").append(when).withStyle(ChatFormatting.BOLD), x, y + 2, w, INK);
			for (Torneo.Gara m : Torneo.turno(season, t)) {
				int[] now = m.punteggio(hour());
				boolean live = in == 0 && hour() >= Torneo.INIZIO && !past;
				int from = y;
				int[] goals = past ? new int[] {m.golCasa(), m.golOspiti()} : now;
				for (int k = 0; k < 2; k++) { // a line for each team, with its whole name; who has lost is paler
					int ink = past && goals[k] < goals[1 - k] ? GREY : m.derby() ? HEAD : INK;
					g.text(font, Component.literal(Torneo.squadra(k == 0 ? m.casa() : m.ospiti())), x + 5, y, ink, false);
					if (past || live) {
						String scored = String.valueOf(goals[k]);
						g.text(font, Component.literal(scored), x + w - font.width(scored), y, live ? GOOD : ink, false);
					}
					y += 10;
				}
				g.fill(x, from, x + 2, y - 2, m.derby() ? HEAD : 0xFFD6DCE2);
				y += 3;
				touch(x, from, x + w, y, () -> show(m.casa()));
			}
		}
		for (int group = 0; group < 4; group++) {
			y = wrap(g, font, Component.translatable(key + "girone", String.valueOf((char) ('A' + group))).withStyle(ChatFormatting.BOLD), x, y + 4, w, HEAD);
			int place = 1;
			for (Torneo.Riga r : Torneo.classifica(season, group, Math.min(5, done))) {
				int from = y;
				g.text(font, Component.literal(place++ + "."), x, y, GREY, false);
				g.text(font, Component.literal(Torneo.squadra(r.comune())), x + 14, y, place == 2 && done >= 5 ? GOOD : INK, false);
				Component points = Component.literal(r.punti() + "  (" + r.fatti() + ":" + r.subiti() + ")");
				g.text(font, points, x + w - font.width(points), y, SOFT, false);
				y += 10;
				touch(x, from, x + w, y, () -> show(r.comune()));
			}
		}
		return y + 2;
	}

	/** The town hall: its hours, what one is waiting for, what one may ask for when one is there; on the day of the vote, the ballot. */
	private int counter(GuiGraphicsExtractor g, Font font, int x, int y, int w, StatoProvincia s, Comuni.Profilo c) {
		var me = Minecraft.getInstance().player;
		if (me == null) {
			return y;
		}
		boolean capital = c.id().equals("trapani");
		String key = "trapani_mafia.municipio.app.";
		Municipio.Fascicolo f = me.getAttachedOrElse(Municipio.FASCICOLO, Municipio.Fascicolo.VUOTO);
		int[] at = Municipio.sede(c.id());
		boolean here = at != null && Math.hypot(me.getX() - at[0], me.getZ() - at[1]) <= Municipio.VICINO, open = Pratica.aperto(s.giorno, hour()), resident = f.residenza().equals(c.id());
		int from = y;
		y = wrap(g, font, Component.translatable(key + "titolo").withStyle(ChatFormatting.BOLD), x, y + 2, w, HEAD);
		y = wrap(g, font, Component.translatable(key + "orario"), x, y, w, open ? GOOD : GREY);
		if (at != null && !here) {
			touch(x, from, x + w, y, () -> {
				it.trapanimafia.world.route.GrandeVia.closed = () -> Strade.chiuse(s);
				it.trapanimafia.world.client.Navigator.go(Component.translatable(key + "meta", c.nome()), at[0], at[1], 0x2F6FA8);
				Minecraft.getInstance().gui.setScreen(null);
			});
		}
		if (resident) {
			y = wrap(g, font, Component.translatable(key + "residente"), x, y, w, GOOD);
		}
		if (f.suolo().getOrDefault(c.id(), Long.MIN_VALUE) >= s.giorno) {
			y = wrap(g, font, Component.translatable(key + "suolo", f.suolo().get(c.id()) - s.giorno), x, y, w, GOOD);
		}
		for (Pratica q : Pratica.values()) {
			Municipio.Domanda d = f.di(c.id(), q);
			if (d != null) {
				boolean ready = s.giorno >= d.pronta() && !d.bollo();
				y = wrap(g, font, Component.translatable(key + "attesa." + q.key()).append(" · ").append(Component.translatable(key + (d.bollo() ? "col_bollo" : ready ? "pronta" : "in_corso"))), x, y, w, ready ? GOOD : SOFT);
			}
			boolean asks = d != null || !(q == Pratica.PESCA && (!c.id().equals("favignana") || Municipio.pescaFino(me) >= s.giorno)) && !(q == Pratica.RESIDENZA && resident) && !(q == Pratica.SUOLO && (Mercati.di(c.id()) == null || f.suolo().getOrDefault(c.id(), Long.MIN_VALUE) >= s.giorno));
			if (here && open && asks && (!capital || q == Pratica.RESIDENZA)) {
				y = offer(g, font, x, y, w, key + (d != null ? "ritira" : "chiedi." + q.key()), key + (d != null ? "ritira_come" : "chiedi_come." + q.key()), new Municipio.Chiede(c.id(), q.key(), 0));
			}
		}
		if (resident && Municipio.urne(s, c, s.giorno)) {
			boolean voted = f.voti().getOrDefault(c.id(), Long.MIN_VALUE) == s.giorno;
			y = wrap(g, font, Component.translatable(key + (voted ? "votato" : here ? "scheda" : "si_vota")).withStyle(ChatFormatting.BOLD), x, y + 2, w, GOLD);
			if (here && !voted) {
				boolean runoff = s.paesi.get(c.id()).attesa == s.giorno;
				int[] first = s.paesi.get(c.id()).quote;
				for (Elezioni.Candidato k : Elezioni.candidati(c, s.paesi.get(c.id()))) {
					if (runoff && java.util.Arrays.stream(first).filter(n -> n > first[k.indice()]).count() > 1) {
						continue; // only the two who are still in it
					}
					bottone(g, font, x, y, Component.literal(k.persona().intero()), LINK, () -> ClientPlayNetworking.send(new Municipio.Chiede(c.id(), "voto", k.indice())));
					y += 16;
				}
				y = wrap(g, font, Component.translatable(key + "segreto"), x, y, w, GREY);
			}
		}
		return y + 2;
	}

	/** The associations of a comune: what they are called, who presides, when they next need somebody, and the card. */
	private int clubs(GuiGraphicsExtractor g, Font font, int x, int y, int w, StatoProvincia s, Comuni.Profilo c) {
		if (c.id().equals("trapani")) {
			return y;
		}
		String key = "trapani_mafia.associazioni.";
		var me = Minecraft.getInstance().player;
		java.util.Map<String, Integer> mine = me == null ? java.util.Map.of() : me.getAttachedOrElse(Associazioni.SOCIO, java.util.Map.of());
		y = wrap(g, font, Component.translatable(key + "titolo").withStyle(ChatFormatting.BOLD), x, y + 2, w, HEAD);
		for (Associazioni.Tipo t : Associazioni.Tipo.values()) {
			Integer times = mine.get(Associazioni.chiave(c.id(), t));
			Soci.Presidente boss = Soci.presidente(c.id(), t);
			long next = Soci.prossimo(c.id(), t, s.giorno) - s.giorno;
			int from = y;
			g.fill(x, y, x + 2, y + 18, times == null ? 0xFFD6DCE2 : GOOD);
			y = wrap(g, font, Component.literal(Soci.nome(c.id(), t)), x + 6, y, w - 6, times == null ? INK : GOOD);
			y = wrap(g, font, Component.translatable(key + (boss.donna() ? "presidente_f" : "presidente"), boss.nome()), x + 6, y, w - 6, GREY);
			if (next >= 0) {
				y = wrap(g, font, Component.translatable(key + "impegno." + t.key()).append(" · ").append(next == 0 ? Component.translatable("trapani_mafia.torneo.app.oggi") : Component.translatable("trapani_mafia.torneo.app.tra", next)), x + 6, y, w - 6, next == 0 ? GOLD : SOFT);
			}
			if (times != null) {
				y = wrap(g, font, Component.translatable(key + "tessera." + Soci.grado(times), times), x + 6, y, w - 6, GOOD);
			}
			bottone(g, font, x + 6, y + 1, Component.translatable(key + (times == null ? "iscriviti" : "lascia")), times == null ? LINK : 0xFF9A7B73, () -> ClientPlayNetworking.send(new Associazioni.Iscrizione(c.id(), t.key())));
			y = Math.max(y + 16, from + 20);
		}
		return y + 2;
	}

	/** The team of a comune: its place, the next match. */
	private int team(GuiGraphicsExtractor g, Font font, int x, int y, int w, StatoProvincia s, Comuni.Profilo c) {
		int group = Torneo.girone(c.id());
		if (group < 0) {
			return y;
		}
		String key = "trapani_mafia.torneo.app.";
		long season = Torneo.stagione(s.giorno);
		int done = Torneo.giocati(s.giorno, hour()), place = 1;
		for (Torneo.Riga r : Torneo.classifica(season, group, Math.min(5, done))) {
			if (r.comune().equals(c.id())) {
				break;
			}
			place++;
		}
		int from = y;
		y = wrap(g, font, Component.translatable(key + "squadra", Torneo.squadra(c.id()), place, String.valueOf((char) ('A' + group))), x, y, w, INK);
		for (int t = done; t < 5; t++) {
			Torneo.Gara m = Torneo.turno(season, t).stream().filter(q -> q.gioca(c.id())).findFirst().orElse(null);
			if (m != null) {
				long in = Torneo.quando(season, t) - s.giorno;
				y = wrap(g, font, Component.translatable(key + (m.casa().equals(c.id()) ? "in_casa" : "fuori"), Torneo.squadra(m.casa().equals(c.id()) ? m.ospiti() : m.casa()), in == 0 ? Component.translatable(key + "oggi") : Component.translatable(key + "tra", in)), x, y, w, m.derby() ? HEAD : SOFT);
				break;
			}
		}
		touch(x, from, x + w, y, () -> page = Pagina.TORNEO);
		return y + 2;
	}

	/** The calendar of what the province makes: a row of twelve months for each thing, how the year goes, what a kilo is worth; then the wineries and the mills. */
	private int harvests(GuiGraphicsExtractor g, Font font, int x, int y, int w, StatoProvincia s) {
		String key = KEY + "raccolti.";
		y = wrap(g, font, Component.translatable(key + "intro"), x, y, w, SOFT) + 2;
		g.fill(x, y + 1, x + 7, y + 7, 0xFFB5533C);
		g.text(font, Component.translatable(key + "legenda_raccolta"), x + 10, y, SOFT, false);
		int second = x + 18 + font.width(Component.translatable(key + "legenda_raccolta"));
		g.fill(second, y + 1, second + 7, y + 7, 0xFFE3B07A);
		g.text(font, Component.translatable(key + "legenda_lavora"), second + 10, y, SOFT, false);
		y += 13;
		int cell = w / 12, now = it.trapanimafia.core.provincia.Tempo.mese(s.giorno);
		List<String> today = new ArrayList<>();
		for (Filiera f : Filiera.tutte()) {
			Component name = Component.translatable("trapani_mafia.opifici.cosa." + f.id());
			double year = f.annata(s.giorno);
			g.text(font, name.copy().withStyle(ChatFormatting.BOLD), x, y, INK, false);
			Component price = Component.translatable(key + "al_chilo", String.format(Locale.ITALY, "%.2f €", f.quota(s.giorno) / 100.0));
			g.text(font, price, x + w - font.width(price), y, year < 0.92 ? BAD : year > 1.08 ? GOOD : SOFT, false);
			y += 10;
			for (int m = 1; m <= 12; m++) {
				int state = f.nelMese(m), px = x + (m - 1) * cell;
				if (m == now) {
					g.fill(px - 1, y - 1, px + cell, y + 7, INK);
				}
				g.fill(px, y, px + cell - 1, y + 6, state == 2 ? 0xFFB5533C : state == 1 ? 0xFFE3B07A : 0xFFDDE2E6);
			}
			y += 11;
			if (f.alLavoro(s.giorno)) {
				today.add(name.getString());
			}
		}
		y = wrap(g, font, today.isEmpty() ? Component.translatable(key + "fermo") : Component.translatable(key + "adesso", String.join(", ", today)), x, y + 2, w, INK);
		y = wrap(g, font, Component.translatable(key + "come"), x, y, w, GREY) + 3;
		var me = Minecraft.getInstance().player;
		for (Opificio o : Opificio.tutti().stream().sorted(java.util.Comparator.comparingDouble(o -> me == null ? 0 : Math.hypot(o.x() - me.getX(), o.z() - me.getZ()))).limit(8).toList()) {
			y = workshop(g, font, x, y, w, s, o);
		}
		return y;
	}

	/** A winery or a mill: where, whether it takes loads now, and the offer to bring one. */
	private int workshop(GuiGraphicsExtractor g, Font font, int x, int y, int w, StatoProvincia s, Opificio o) {
		var level = Minecraft.getInstance().level;
		double hour = level == null ? 0 : CityCalendar.hour(level.getOverworldClockTime());
		boolean open = Opifici.aperto(o, s.giorno, hour);
		int from = y;
		y = wrap(g, font, Component.translatable(KEY + "raccolti." + o.cosa(), Comuni.of(o.comune()).nome()), x, y, w, INK);
		y = wrap(g, font, open ? Component.translatable(KEY + "raccolti.aperta", CityCalendar.clock(Opifici.chiude(o))) : Component.translatable(KEY + "raccolti.chiusa"), x, y, w, open ? GOOD : GREY);
		touch(x, from, x + w, y, () -> {
			it.trapanimafia.world.route.GrandeVia.closed = () -> Strade.chiuse(s);
			it.trapanimafia.world.client.Navigator.go(Component.translatable(KEY + "raccolti." + o.cosa(), Comuni.of(o.comune()).nome()), (int) o.arrivoX(), (int) o.arrivoZ(), 0x8A2F4A);
			Minecraft.getInstance().gui.setScreen(null);
		});
		var me = Minecraft.getInstance().player;
		double far = me == null ? 0 : Math.hypot(me.getX() - o.arrivoX(), me.getZ() - o.arrivoZ());
		if (o.cosa().equals("segheria")) {
			y = wrap(g, font, Component.translatable("trapani_mafia.marmo.app"), x, y, w, GREY);
		}
		if (open && Opifici.raccoglie(o, s.giorno) && far >= 800 && far < 14_000) {
			y = offer(g, font, x, y, w, "trapani_mafia.conferimento.offri." + o.cosa(), "trapani_mafia.conferimento.offri_come", new Conferimento.Prendi(o.comune(), o.cosa()));
		}
		return y + 3;
	}

	/** The weekly market of a comune: its morning, what is worth taking there, and on the day the place one may rent. */
	private int market(GuiGraphicsExtractor g, Font font, int x, int y, int w, StatoProvincia s, Comuni.Profilo c) {
		Mercati.Mercato m = Mercati.di(c.id());
		if (m == null) {
			return y;
		}
		String key = "trapani_mafia.banco_mercato.app.";
		var level = Minecraft.getInstance().level;
		double hour = level == null ? 0 : CityCalendar.hour(level.getOverworldClockTime());
		boolean today = m.oggi(s.giorno) && hour < Mercati.CHIUDE;
		int from = y;
		Component when = Component.translatable(KEY + "giorno." + m.giorno());
		y = wrap(g, font, Component.translatable(key + (today ? "oggi" : "quando"), when, CityCalendar.clock(Mercati.APRE), CityCalendar.clock(Mercati.CHIUDE)), x, y, w, today ? GOOD : INK);
		int[] at = m.banchi().getFirst();
		touch(x, from, x + w, y, () -> {
			it.trapanimafia.world.route.GrandeVia.closed = () -> Strade.chiuse(s);
			it.trapanimafia.world.client.Navigator.go(Component.translatable(key + "meta", c.nome()), at[0], at[2], 0x3F7A55);
			Minecraft.getInstance().gui.setScreen(null);
		});
		y = wrap(g, font, Component.translatable(key + "conviene", String.join(", ", BancoMercato.conviene(c.id(), 3).stream().map(ProvinciaApp::merce).toList())), x, y, w, SOFT);
		if (today && hour >= 6 && hour < Mercati.CHIUDE - 1) {
			y = offer(g, font, x, y, w, key + "affitta", Component.translatable(key + "affitta_come", it.trapanimafia.economy.Money.format(BancoMercato.POSTO)), new BancoMercato.Affitta(c.id()));
		}
		return y + 2;
	}

	/** The harbour of Mazara: when the boats come in, whether there is an auction this afternoon. */
	private int trawlers(GuiGraphicsExtractor g, Font font, int x, int y, int w, StatoProvincia s, Comuni.Profilo c) {
		if (!c.id().equals("mazara_del_vallo")) {
			return y;
		}
		String key = "trapani_mafia.flotta.app.";
		int from = y;
		long next = Flotta.prossimo(s.giorno) - s.giorno;
		y = wrap(g, font, Flotta.fermo(s.giorno) ? Component.translatable(key + "fermo") : next == 0 ? Component.translatable(key + "oggi", CityCalendar.clock(Flotta.ATTRACCO)) : Component.translatable(key + "tra", next), x, y, w, next == 0 ? GOOD : INK);
		y = wrap(g, font, Flotta.asta(s.giorno) ? Component.translatable(key + "asta", CityCalendar.clock(Flotta.ASTA)) : Component.translatable(key + "niente_asta"), x, y, w, SOFT);
		touch(x, from, x + w, y, () -> {
			it.trapanimafia.world.route.GrandeVia.closed = () -> Strade.chiuse(s);
			it.trapanimafia.world.client.Navigator.go(Component.translatable(key + "meta"), RitornoInPorto.ATTESA_X, RitornoInPorto.ATTESA_Z, 0x2F6FA8);
			Minecraft.getInstance().gui.setScreen(null);
		});
		return y + 2;
	}

	private static String merce(String item) {
		return new net.minecraft.world.item.ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(net.minecraft.resources.Identifier.parse(item))).getHoverName().getString();
	}

	/** What a comune lives on, its winery and its mill. */
	private int trades(GuiGraphicsExtractor g, Font font, int x, int y, int w, StatoProvincia s, Comuni.Profilo c) {
		List<Filiera> own = Filiera.del(c.id());
		if (!own.isEmpty()) {
			y = wrap(g, font, Component.translatable(KEY + "raccolti.vive_di", String.join(", ", own.stream().limit(5).map(f -> Component.translatable("trapani_mafia.opifici.cosa." + f.id()).getString()).toList())), x, y + 1, w, INK);
		}
		for (String what : List.of("cantina", "frantoio", "segheria")) {
			Opificio o = Opificio.di(c.id(), what);
			y = o == null ? y : workshop(g, font, x, y, w, s, o);
		}
		return y + 2;
	}

	/** How full of visitors a comune is today: the bar with the mark of where it is full, the queue, what the mayor has set up, and the offer to drive the shuttle. */
	private int crowd(GuiGraphicsExtractor g, Font font, int x, int y, int w, StatoProvincia s, Comuni.Profilo c) {
		String key = "trapani_mafia.al_mare.";
		int much = Folla.di(c, s.giorno), full = w * 100 / 135;
		g.text(font, Component.translatable(key + "titolo"), x, y, INK, false);
		y += 10;
		g.fill(x, y, x + w, y + 5, 0xFFD6DCE2);
		g.fill(x, y, x + Math.max(2, w * much / 135), y + 5, much >= Folla.PIENO ? 0xFFC9705E : much >= 55 ? 0xFFE0A93E : 0xFF6FAE86);
		g.fill(x + full, y - 1, x + full + 1, y + 6, SOFT);
		y = wrap(g, font, Component.translatable(key + "livello." + (much >= Folla.PIENO && Folla.meta(c) ? "pieno" : much >= 55 ? "vivo" : much >= 25 ? "mosso" : "vuoto")), x, y + 8, w, SOFT);
		int queue = Folla.coda(c, s.giorno, 10.5);
		if (queue > 0) {
			y = wrap(g, font, Component.translatable(key + "coda", queue), x, y, w, BAD);
		}
		if (s.turismo.misure.getOrDefault(c.id(), "").contains(Turismo.CHIUSO)) {
			y = wrap(g, font, Component.translatable(key + "posti_contati"), x, y, w, GOLD);
		}
		NavettaPlan.Linea line = Turismo.navetta(s, c.id()) ? NavettaPlan.di(c.id()) : null;
		if (line != null) {
			var level = Minecraft.getInstance().level;
			y = wrap(g, font, Component.translatable(key + "navetta_c_e", line.parcheggio().via()), x, y, w, INK);
			if (level != null && Navetta.serve(s, c.id(), s.giorno, CityCalendar.hour(level.getOverworldClockTime()))) {
				y = offer(g, font, x, y, w, "trapani_mafia.navetta.guida", Component.translatable("trapani_mafia.navetta.guida_come", line.parcheggio().via()), new Navetta.Prendi(c.id()));
			}
		}
		return y + 3;
	}

	/** The bus of the school of a comune: how long its round is, when one may ask for it, and in the right half hour the offer to drive it. */
	private int school(GuiGraphicsExtractor g, Font font, int x, int y, int w, Comuni.Profilo c) {
		String key = "trapani_mafia.scuolabus.";
		var level = Minecraft.getInstance().level;
		ScuolaPlan.Giro round = c.id().equals("trapani") ? null : ScuolaPlan.di(c.id());
		if (round == null || level == null) {
			return y;
		}
		long clock = level.getOverworldClockTime();
		y = wrap(g, font, Component.translatable(key + "giro", round.fermate().size(), String.format(Locale.ITALY, "%.1f", round.metri() / 1000.0)), x, y + 1, w, INK);
		return Scuolabus.serve(c.id(), CityCalendar.day(clock), CityCalendar.hour(clock)) ? offer(g, font, x, y, w, key + "guida", key + "guida_come", new Scuolabus.Prendi(c.id())) : wrap(g, font, Component.translatable(key + "quando"), x, y, w, GREY) + 2;
	}

	/** Something one can offer to do: a touch sends it and puts the phone away. */
	private int offer(GuiGraphicsExtractor g, Font font, int x, int y, int w, String what, String how, CustomPacketPayload send) {
		return offer(g, font, x, y, w, what, Component.translatable(how), send);
	}

	private int offer(GuiGraphicsExtractor g, Font font, int x, int y, int w, String what, Component how, CustomPacketPayload send) {
		int from = y + 1;
		g.fill(x, from, x + 2, from + 20, HEAD);
		y = wrap(g, font, Component.translatable(what).withStyle(ChatFormatting.UNDERLINE, ChatFormatting.BOLD), x + 6, from, w - 6, LINK);
		y = wrap(g, font, how, x + 6, y, w - 6, SOFT);
		touch(x, from, x + w, y, () -> {
			ClientPlayNetworking.send(send);
			Minecraft.getInstance().gui.setScreen(null);
		});
		return y + 2;
	}

	/** The parcel that waits in the town one is in, with where it goes and what it is paid. */
	private int parcel(GuiGraphicsExtractor g, Font font, int x, int y, int w, StatoProvincia s, Comuni.Profilo c) {
		var me = Minecraft.getInstance().player;
		var level = Minecraft.getInstance().level;
		int[] at = it.trapanimafia.provincia.Piazze.centro(c.id());
		if (me == null || level == null || Math.hypot(me.getX() - at[0], me.getZ() - at[1]) > 2_500) {
			return y;
		}
		Comuni.Profilo to = PacchiPaesi.destinazione(c.id(), s.giorno, CityCalendar.hour(level.getOverworldClockTime()));
		return to == null ? y : offer(g, font, x, y, w, "trapani_mafia.commissioni.pacco", Component.translatable("trapani_mafia.commissioni.pacco_come", to.nome(), it.trapanimafia.economy.Money.format(PacchiPaesi.compenso(s, c.id(), to.id()))),
				new Commissioni.Chiedi(Commissioni.PACCO, c.id()));
	}

	/** The errand one is running for somebody, with the way there; on the page of an island that waits for bread, the offer to bring it. */
	private int errands(GuiGraphicsExtractor g, Font font, int x, int y, int w, StatoProvincia s, Comuni.Profilo c) {
		String key = "trapani_mafia.commissioni.";
		var me = Minecraft.getInstance().player;
		Commissioni.Commissione now = me == null ? null : me.getAttached(Commissioni.IN_CORSO);
		if (now == null) {
			y = c == null ? y : parcel(g, font, x, y, w, s, c);
			return c != null && c.isola() && Commissioni.pane(s, c.id(), s.giorno) ? offer(g, font, x, y, w, key + "pane", key + "pane_come", new Commissioni.Chiedi(Commissioni.PANE, c.id())) : y;
		}
		if (c != null && !c.id().equals(now.comune())) {
			return y;
		}
		int from = y + 1;
		y = wrap(g, font, Component.translatable(key + "titolo").withStyle(ChatFormatting.BOLD), x + 7, from + 1, w - 7, GOOD);
		y = wrap(g, font, Component.translatable(key + "ora." + now.tipo(), now.chi()), x + 7, y, w - 7, INK);
		y = wrap(g, font, Component.translatable(key + (now.presa() ? "ora.portare" : "ora.prendere"), now.dove()), x + 7, y, w - 7, INK);
		y = wrap(g, font, Component.translatable(key + (now.scade() > s.giorno ? "ora.domani" : "ora.oggi")), x + 7, y, w - 7, GREY);
		int at = bottone(g, font, x + 7, y + 1, Component.translatable(key + "portami"), LINK, () -> {
			it.trapanimafia.world.route.GrandeVia.closed = () -> Strade.chiuse(s);
			it.trapanimafia.world.client.Navigator.go(Component.literal(now.dove()), now.x(), now.z(), 0x2F6B4F);
			Minecraft.getInstance().gui.setScreen(null);
		});
		bottone(g, font, at, y + 1, Component.translatable(key + "lascia"), 0xFF9A7B73, () -> ClientPlayNetworking.send(new Commissioni.Chiedi("basta", now.comune())));
		y += 16;
		g.fill(x, from, x + 3, y - 1, GOOD);
		return y + 3;
	}

	/** How full the reservoir and the wells are, whether the plant works, who has the water by turns. */
	private int sources(GuiGraphicsExtractor g, Font font, int x, int y, int w, StatoProvincia s) {
		String key = "trapani_mafia.acqua_paese.";
		for (var e : List.of(java.util.Map.entry("invaso", s.acqua.invaso), java.util.Map.entry("falda", s.acqua.falda))) {
			g.text(font, Component.translatable(key + e.getKey()), x, y, INK, false);
			Component much = Component.literal(Math.round(e.getValue() * 100) + "%");
			g.text(font, much, x + w - font.width(much), y, INK, false);
			g.fill(x, y + 10, x + w, y + 15, 0xFFD6DCE2);
			g.fill(x, y + 10, x + (int) (w * e.getValue()), y + 15, 0xFF3E8FB8);
			y += 19;
		}
		y = wrap(g, font, Component.translatable(key + (s.acqua.fermo > 0 ? "dissalatore_fermo" : "dissalatore_va"), Racconto.SCHERMO.giorni(Math.max(1, s.acqua.fermo))), x, y, w, s.acqua.fermo > 0 ? BAD : GOOD);
		String towns = String.join(", ", s.acqua.turni.keySet().stream().map(c -> Comuni.of(c).nome()).sorted().toList());
		return wrap(g, font, towns.isEmpty() ? Component.translatable(key + "nessun_turno") : Component.translatable(key + "chi_a_turni", towns), x, y, w, towns.isEmpty() ? GOOD : GOLD) + 4;
	}

	/** The water of a comune today: by turns or not, the tanker, a burst main; and, when nobody drives the tanker there, the offer to do it. */
	private int water(GuiGraphicsExtractor g, Font font, int x, int y, int w, StatoProvincia s, Comuni.Profilo c) {
		String key = "trapani_mafia.acqua_paese.";
		var level = Minecraft.getInstance().level;
		double hour = level == null ? 0 : CityCalendar.hour(level.getOverworldClockTime());
		if (s.acqua.guasti.containsKey(c.id())) {
			y = wrap(g, font, Component.translatable(key + "guasto"), x, y, w, BAD);
		}
		if (!Acquedotto.aTurni(s, c.id())) {
			return y;
		}
		boolean dry = Acquedotto.secco(s, c.id(), s.giorno);
		y = wrap(g, font, Component.translatable(key + "turni_da", Racconto.SCHERMO.giorni(Math.max(1, s.giorno - s.acqua.turni.get(c.id())))).withStyle(ChatFormatting.BOLD), x, y, w, GOLD);
		y = wrap(g, font, Component.translatable(key + (dry ? "oggi_no" : "oggi_si")), x, y, w, dry ? BAD : GOOD);
		if (Acquedotto.autobotte(s, c.id(), s.giorno)) {
			y = wrap(g, font, Component.translatable(key + "autobotte"), x, y, w, SOFT);
		} else if (GiroAutobotte.serve(s, c.id(), s.giorno, hour)) {
			y = offer(g, font, x, y, w, key + "porta", key + "porta_come", new GiroAutobotte.Prendi(c.id()));
		}
		return y + 2;
	}

	private static final int[] ALERT = {0, 0xFFF2C21B, 0xFFE8842A, 0xFFC02B22};

	/** The weather alert of today, or in the evening the one for tomorrow, in its colour, with what to do. */
	private int alert(GuiGraphicsExtractor g, Font font, int x, int y, int w, StatoProvincia s) {
		var level = Minecraft.getInstance().level;
		Allerte.Allerta now = Allerte.di(s.giorno), next = Allerte.di(s.giorno + 1);
		boolean today = now.almeno(Allerte.Livello.GIALLA);
		if (!today && (!next.almeno(Allerte.Livello.GIALLA) || level == null || CityCalendar.hour(level.getOverworldClockTime()) < 16)) {
			return y;
		}
		Allerte.Allerta a = today ? now : next;
		Component text = Component.translatable(KEY + (today ? "allerta.oggi" : "allerta.domani"), AllerteMeteo.titolo(Racconto.SCHERMO, a)).withStyle(ChatFormatting.BOLD);
		int high = 6 + 10 * font.split(text, w - 12).size() + 10 * font.split(AllerteMeteo.consiglio(Racconto.SCHERMO, a), w - 12).size();
		g.fill(x, y, x + w, y + high, 0xFFFFF6E4);
		g.fill(x, y, x + 5, y + high, ALERT[a.livello().ordinal()]);
		int in = wrap(g, font, text, x + 9, y + 3, w - 12, a.livello() == Allerte.Livello.ROSSA ? BAD : INK);
		wrap(g, font, AllerteMeteo.consiglio(Racconto.SCHERMO, a), x + 9, in, w - 12, SOFT);
		return y + high + 4;
	}

	/** The last facts, of the province or of a comune. */
	private int news(GuiGraphicsExtractor g, Font font, int x, int y, int w, StatoProvincia s, String comune, int most) {
		int n = 0;
		for (StatoProvincia.Fatto f : s.fatti) {
			if (comune != null && !f.comune().equals(comune)) {
				continue;
			}
			long ago = s.giorno - f.giorno();
			Component when = ago <= 0 ? Component.translatable(KEY + "oggi") : ago == 1 ? Component.translatable(KEY + "ieri") : Component.translatable(KEY + "giorni_fa", ago);
			y = wrap(g, font, Component.empty().append(when.copy().withStyle(ChatFormatting.BOLD)).append(" ").append(Racconto.SCHERMO.di(f)), x, y, w, INK) + 2;
			if (++n == most) {
				break;
			}
		}
		return n == 0 ? wrap(g, font, Component.translatable(KEY + "niente"), x, y, w, GREY) : y;
	}

	private int roads(GuiGraphicsExtractor g, Font font, int x, int y, int w, StatoProvincia s) {
		// the radio: the same bulletin, read by who has a voice for it
		g.fill(x, y, x + w, y + 13, 0xFFE9D9C4);
		g.text(font, Component.translatable("trapani_mafia.radio_ficodindia.ascolta"), x + 14, y + 3, 0xFF963A26, false);
		g.text(font, "♪", x + 5, y + 3, 0xFF963A26, false);
		touch(x, y, x + w, y + 13, () -> {
			radio = !radio;
			if (radio) {
				Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(net.minecraft.core.Holder.direct(RadioFicodindia.SIGLA), 1f, 0.7f));
			}
		});
		y += 16;
		if (radio) {
			for (Component l : Bollettino.di(s)) {
				y = wrap(g, font, l.copy().withStyle(ChatFormatting.ITALIC), x + 4, y, w - 4, SOFT) + 1;
			}
			y += 2;
		}
		y = wrap(g, font, Component.translatable(KEY + "strade.titolo").withStyle(ChatFormatting.BOLD), x, y, w, HEAD);
		if (s.chiusure.isEmpty()) {
			y = wrap(g, font, Component.translatable(KEY + "strade.libere"), x, y, w, GOOD);
		}
		for (Strade.Chiusura c : s.chiusure) {
			Tratte.Tratta t = Tratte.of(c.tratta);
			int from = y;
			g.fill(x, y + 1, x + 3, y + 28, c.chiusa ? 0xFFC02B22 : 0xFFF2B21B);
			y = wrap(g, font, Racconto.SCHERMO.tratta(t.strada(), t.da(), t.a()).copy().withStyle(ChatFormatting.BOLD), x + 7, y, w - 7, INK);
			y = wrap(g, font, Component.translatable(KEY + (c.chiusa ? "strade.chiusa" : "strade.alternata"), Component.translatable(KEY + "causa." + c.causa.name().toLowerCase(Locale.ROOT)), Comuni.of(t.comune()).nome()), x + 7, y, w - 7, c.chiusa ? BAD : GOLD);
			y = wrap(g, font, Component.translatable(c.rinvii > 0 ? KEY + "strade.fine_rinviata" : KEY + "strade.fine", Racconto.SCHERMO.giorni(Math.max(1, c.previsto - s.giorno)), Racconto.SCHERMO.volte(c.rinvii)), x + 7, y, w - 7, GREY) + 3;
			touch(x, from, x + w, y, () -> show(t.comune()));
		}
		y += 2;
		y = wrap(g, font, Component.translatable(KEY + "strade.ritardi").withStyle(ChatFormatting.BOLD), x, y, w, HEAD);
		Mappa.Albero today = Mappa.get().albero(Comuni.of("trapani"), Strade.chiuse(s));
		int n = 0;
		for (Comuni.Profilo c : Comuni.all()) {
			Strade.Ritardo late = Strade.ritardo(s, c, today);
			if (late.minuti() >= 2) {
				y = wrap(g, font, Component.translatable(KEY + "strade.ritardo", c.nome(), late.minuti(), late.colpa() == null ? "" : late.colpa().strada()), x, y, w, INK);
				n++;
			}
		}
		if (n == 0) {
			y = wrap(g, font, Component.translatable(KEY + "strade.nessun_ritardo"), x, y, w, GOOD);
		}
		y += 3;
		y = wrap(g, font, Component.translatable(KEY + "strade.peggiori").withStyle(ChatFormatting.BOLD), x, y, w, HEAD);
		for (String id : s.fondo.entrySet().stream().sorted(java.util.Map.Entry.comparingByValue()).limit(4).map(java.util.Map.Entry::getKey).toList()) {
			Tratte.Tratta t = Tratte.of(id);
			y = wrap(g, font, Component.translatable(KEY + "strade.fondo", Racconto.SCHERMO.tratta(t.strada(), t.da(), t.a()), s.fondo.get(id)), x, y, w, INK);
		}
		return wrap(g, font, Component.translatable(KEY + "strade.nota").withStyle(ChatFormatting.ITALIC), x, y + 3, w, GREY);
	}

	/** The news-stand: the six mastheads, each with the news of its first page; a touch opens the paper. */
	private int papers(GuiGraphicsExtractor g, Font font, int x, int y, int w, StatoProvincia s) {
		y = wrap(g, font, Component.translatable(KEY + "giornali.titolo").withStyle(ChatFormatting.BOLD), x, y, w, HEAD) + 2;
		for (Testate t : Testate.values()) {
			int from = y, high = w * 64 / 576;
			Testate.Pagina<Component> page = t.prima(Racconto.SCHERMO, s);
			int text = 0;
			for (FormattedCharSequence ignored : font.split(page.titolo(), w - 8)) {
				text += 10;
			}
			g.fill(x, y, x + w, y + high + text + 9, 0xFFF1E9D6);
			g.fill(x, y + high + 3, x + w, y + high + 4, 0xFF9A8F7C);
			g.blit(GuiPipeline.TEXTURED, TrapaniIds.id("textures/gui/testate/" + t.id() + ".png"), x + 1, y + 2, 0f, 0f, w - 2, high, 576, 64, 576, 64, 0xFFFFFFFF);
			wrap(g, font, page.titolo(), x + 4, y + high + 7, w - 8, INK);
			y += high + text + 13;
			touch(x, from, x + w, y, () -> Minecraft.getInstance().gui.setScreen(new GiornaleZonaScreen(t, s)));
		}
		return wrap(g, font, Component.translatable(KEY + "giornali.nota").withStyle(ChatFormatting.ITALIC), x, y, w, GREY);
	}

	/** Whether the bulletin of the radio is open. */
	private boolean radio;

	/** The council of a comune: live this evening, or how the last session went; when the next one is. */
	private int session(GuiGraphicsExtractor g, Font font, int x, int y, int w, StatoProvincia s, Comuni.Profilo c, Amministrazione a) {
		String key = "trapani_mafia.seduta.";
		y = wrap(g, font, Component.translatable(key + "titolo").withStyle(ChatFormatting.BOLD), x, y, w, HEAD);
		Sedute.Seduta q = s.paesi.get(c.id()).seduta;
		var level = Minecraft.getInstance().level;
		double hour = level == null ? 0 : CityCalendar.hour(level.getOverworldClockTime());
		boolean today = q != null && q.giorno() == s.giorno, live = today && hour >= Sedute.INIZIO && hour < Sedute.INIZIO + Sedute.PUNTO * (q.punti().size() + 1);
		if (today && hour < Sedute.INIZIO) {
			return wrap(g, font, Component.translatable(key + "stasera"), x, y, w, GOLD);
		}
		if (q == null || s.giorno - q.giorno() > 6) {
			return wrap(g, font, Component.translatable(key + "prossima", Racconto.SCHERMO.giorni(Sedute.prossima(c, s.giorno) - s.giorno)), x, y, w, GREY);
		}
		if (!q.valida()) {
			return wrap(g, font, Component.translatable(key + "deserta", q.presenti(), c.consiglieri()), x, y, w, BAD);
		}
		y = live ? wrap(g, font, Component.translatable(key + "diretta", q.presenti(), c.consiglieri()).withStyle(ChatFormatting.BOLD), x, y, w, BAD)
				: wrap(g, font, Component.translatable(key + "ultima", Racconto.SCHERMO.giorni(Math.max(1, s.giorno - q.giorno())), q.presenti(), c.consiglieri()), x, y, w, GREY);
		int voted = live ? Sedute.votati(q, hour) : q.punti().size();
		for (int k = 0; k < q.punti().size() && k <= voted; k++) {
			Sedute.Punto t = q.punti().get(k);
			Component what = Component.translatable(t.tipo().startsWith("curiosita") ? key + t.tipo() : key + "punto." + t.tipo());
			if (k == voted) {
				y = wrap(g, font, Component.translatable(key + "si_discute", what), x, y + 1, w, GOLD);
				y = says(g, font, x, y, w, a, t.pro(), "pro." + t.vocePro());
				break;
			}
			y = wrap(g, font, what, x, y + 1, w, INK);
			y = says(g, font, x, y, w, a, t.pro(), "pro." + t.vocePro());
			y = says(g, font, x, y, w, a, t.contro(), "contro." + t.voceContro());
			y = wrap(g, font, Component.translatable(key + (t.passa() ? "approvato" : "respinto"), t.si(), t.no(), t.astenuti()), x, y, w, t.passa() ? GOOD : BAD);
		}
		return y;
	}

	private int says(GuiGraphicsExtractor g, Font font, int x, int y, int w, Amministrazione a, int who, String words) {
		if (who >= a.consiglio().size()) {
			return y; // the council has changed since
		}
		Amministrazione.Consigliere q = a.consiglio().get(who);
		g.fill(x + 2, y + 1, x + 4, y + 9, a.liste().get(q.lista()).colore());
		return wrap(g, font, Component.translatable("trapani_mafia.seduta.dice", q.persona().cognome(), a.liste().get(q.lista()).nome(), Component.translatable("trapani_mafia.seduta." + words)), x + 8, y, w - 8, SOFT);
	}

	/** The line whose stops are shown. */
	private String line;

	/** The coaches of the towns with their next runs, the trains, the sea. */
	private int hours(GuiGraphicsExtractor g, Font font, int x, int y, int w, StatoProvincia s) {
		var level = Minecraft.getInstance().level;
		double hour = level == null ? 8 : CityCalendar.hour(level.getOverworldClockTime());
		int now = (int) (hour * 60);
		// in a town, first what leaves from there
		var me = Minecraft.getInstance().player;
		for (Rotte.Luogo l : me == null || level == null ? List.<Rotte.Luogo>of() : Rotte.qui(me.getX(), me.getZ())) {
			if (l.comune().equals(Rotte.TRAPANI)) {
				continue;
			}
			y = wrap(g, font, Component.translatable(KEY + "orari.da_qui", Rotte.nome(l.comune()), it.trapanimafia.core.provincia.Fermate.of(l.comune(), l.mezzo()).nome()).withStyle(ChatFormatting.BOLD), x, y, w, HEAD);
			for (Rotte.Prossima p : Rotte.tabellone(l, CityCalendar.day(level.getOverworldClockTime()), hour).stream().limit(6).toList()) {
				int from = y;
				String when = Corriere.ora(p.corsa().parte());
				g.text(font, when, x + 28 - font.width(when), y, p.day() == CityCalendar.day(level.getOverworldClockTime()) ? INK : GREY, false);
				y = wrap(g, font, Component.literal(Rotte.nome(p.corsa().a()) + (p.corsa().codice().isEmpty() ? "" : "  " + p.corsa().codice())).withStyle(ChatFormatting.UNDERLINE), x + 34, y, w - 34, LINK);
				touch(x, from, x + w, y, () -> {
					ClientPlayNetworking.send(new Provincia.Vai(p.corsa().a()));
					Minecraft.getInstance().gui.setScreen(null);
				});
			}
			y += 4;
		}
		y = wrap(g, font, Component.translatable(KEY + "orari.corriere", Corriere.AZIENDA).withStyle(ChatFormatting.BOLD), x, y, w, HEAD);
		if (Linee.sciopero(s.giorno)) {
			y = wrap(g, font, Component.translatable(KEY + "sciopero"), x, y, w, BAD);
		}
		for (Corriere.Linea l : Corriere.all()) {
			boolean instead = l.codice().startsWith("S");
			if (instead && s.milo.stato == Milo.Stato.APERTA) {
				continue;
			}
			int from = y;
			g.fill(x, y, x + 19, y + 10, instead ? 0xFFC08A2E : 0xFF2F6B4F);
			g.centeredText(font, l.codice(), x + 10, y + 1, 0xFFFFFFFF);
			g.text(font, l.capolinea(), x + 23, y + 1, INK, false);
			y += 11;
			StringBuilder next = new StringBuilder();
			int n = 0;
			for (int t : l.partenze(s.giorno)) {
				if (t >= now && n < 4) {
					next.append(n++ == 0 ? "" : "  ").append(Corriere.ora(t));
				}
			}
			y = wrap(g, font, n == 0 ? Component.translatable(KEY + "orari.finite") : Component.literal(next.toString()), x + 23, y, w - 23, n == 0 ? GREY : SOFT);
			if (l.codice().equals(line)) {
				for (Corriere.Tappa t : l.tappe()) {
					int late = Pendolari.ritardo.applyAsInt(t.comune());
					Component stop = Component.translatable(KEY + "orari.tappa", Comuni.of(t.comune()).nome(), Racconto.durata(t.minuti() + late), String.format(Locale.ITALY, "%.2f €", t.prezzo() / 100.0));
					y = wrap(g, font, stop, x + 23, y, w - 23, late >= 2 ? BAD : INK);
				}
			}
			y += 2;
			touch(x, from, x + w, y, () -> line = l.codice().equals(line) ? null : l.codice());
		}
		y = wrap(g, font, Component.translatable(KEY + "orari.treni").withStyle(ChatFormatting.BOLD), x, y + 2, w, HEAD);
		StringBuilder trains = new StringBuilder();
		for (double t : Treni.departures(s.giorno)) {
			trains.append(trains.isEmpty() ? "" : "  ").append(Corriere.ora((int) (CityCalendar.hour((long) t) * 60)));
		}
		y = wrap(g, font, Component.translatable(KEY + "orari.marsala", trains.toString()), x, y, w, INK);
		y = wrap(g, font, Component.translatable(KEY + "orari.milo." + s.milo.stato.name().toLowerCase(Locale.ROOT), (int) (s.milo.fatto / 10), Racconto.SCHERMO.giorni(Math.max(1, s.milo.apertura - s.giorno))), x, y, w, s.milo.stato == Milo.Stato.APERTA ? GOOD : GOLD);
		if (s.milo.stato == Milo.Stato.LAVORI) {
			g.fill(x, y + 1, x + w, y + 5, 0xFFD6DCE2);
			g.fill(x, y + 1, x + (int) (w * s.milo.fatto / 1000), y + 5, 0xFFC08A2E);
			y += 8;
		}
		y = wrap(g, font, Component.translatable(KEY + "orari.mare").withStyle(ChatFormatting.BOLD), x, y + 3, w, HEAD);
		for (Mari.Corsa c : Mari.CORSE) {
			Mari.Esito today = Mari.oggi(c, s.giorno);
			int colour = today == Mari.Esito.PARTE ? GOOD : today == Mari.Esito.MARE_GROSSO ? BAD : GREY;
			g.fill(x, y + 2, x + 5, y + 7, colour);
			y = wrap(g, font, Component.translatable(KEY + "orari.rotta", Comuni.of(c.porto()).nome(), Comuni.of(c.meta()).nome(), Component.translatable(KEY + "orari.mezzo." + c.mezzo()), Racconto.durata(c.minuti())), x + 9, y, w - 9, INK);
			y = wrap(g, font, Component.translatable(KEY + "orari.esito." + today.name().toLowerCase(Locale.ROOT)), x + 9, y, w - 9, colour) + 1;
		}
		for (String island : List.of("favignana", "pantelleria")) {
			int left = Mari.scorte(s, island);
			y = wrap(g, font, Component.translatable(KEY + (left >= 5 ? "orari.scorte_piene" : left > 0 ? "orari.scorte" : "orari.scorte_finite"), Comuni.of(island).nome(), Racconto.SCHERMO.giorni(Math.max(1, left))), x, y, w, left >= 5 ? GREY : BAD);
		}
		return wrap(g, font, Component.translatable(KEY + "orari.nota").withStyle(ChatFormatting.ITALIC), x, y + 3, w, GREY);
	}

	/** What is on in the towns in the next two weeks. */
	private int agenda(GuiGraphicsExtractor g, Font font, int x, int y, int w, StatoProvincia s) {
		y = wrap(g, font, Component.translatable(KEY + "agenda.titolo").withStyle(ChatFormatting.BOLD), x, y, w, HEAD);
		long day = Long.MIN_VALUE;
		for (Agenda.Voce v : Agenda.prossimi(s, s.giorno, 15)) {
			if (v.giorno() != day) {
				day = v.giorno();
				long in = day - s.giorno;
				MutableComponent when = Component.translatable(KEY + "giorno." + CityCalendar.weekday(day));
				when = in == 0 ? Component.translatable(KEY + "agenda.oggi", when) : in == 1 ? Component.translatable(KEY + "agenda.domani", when) : Component.translatable(KEY + "agenda.tra", when, in);
				y += 3;
				g.fill(x, y + 9, x + w, y + 10, 0xFFD6DCE2);
				y = wrap(g, font, when.withStyle(ChatFormatting.BOLD), x, y, w, in == 0 ? GOOD : GOLD) + 1;
			}
			int from = y;
			g.fill(x, y + 2, x + 4, y + 6, CartaProvincia.zona(Comuni.of(v.comune()).zona()));
			y = wrap(g, font, Racconto.SCHERMO.di(v), x + 8, y, w - 8, INK) + 1;
			String town = v.comune();
			touch(x, from, x + w, y, () -> show(town));
		}
		return day == Long.MIN_VALUE ? wrap(g, font, Component.translatable(KEY + "niente"), x, y, w, GREY) : y;
	}

	private int assembly(GuiGraphicsExtractor g, Font font, int x, int y, int w, StatoProvincia s) {
		Consorzio.Dati d = s.consorzio;
		y = wrap(g, font, Component.translatable(KEY + "consorzio.titolo").withStyle(ChatFormatting.BOLD), x, y, w, HEAD);
		Comuni.Profilo c = Comuni.of(d.presidente);
		if (c != null) {
			Amministrazione a = Amministrazione.di(c, s.paesi.get(c.id()));
			y = wrap(g, font, Component.translatable(KEY + "consorzio.presidente." + (a.sindaco().donna() ? "f" : "m"), a.sindaco().intero(), c.nome(), Racconto.quota(d.voti)), x, y, w, INK) + 2;
			touch(x, y - 22, x + w, y, () -> show(c.id()));
		}
		// the twelve seats, in a half circle
		int cx = x + w / 2, cy = y + 48, n = 0;
		int[] colours = {0xFF2F6FA8, 0xFFB0763A, 0xFF5B8C4A};
		for (int l = 0; l < d.seggi.length; l++) {
			for (int k = 0; k < d.seggi[l]; k++, n++) {
				double a = Math.PI * (1 - (n + 0.5) / Consorzio.CONSIGLIERI);
				int sx = cx + (int) Math.round(Math.cos(a) * 58), sy = cy - (int) Math.round(Math.sin(a) * 42);
				g.fill(sx - 5, sy - 4, sx + 5, sy + 5, colours[l]);
				g.fill(sx - 4, sy - 5, sx + 4, sy + 6, colours[l]);
			}
		}
		g.centeredText(font, Component.translatable(KEY + "consorzio.seggi", Consorzio.CONSIGLIERI), cx, cy - 10, GREY);
		y = cy + 10;
		for (int l = 0; l < d.seggi.length; l++) {
			g.fill(x, y + 1, x + 7, y + 8, colours[l]);
			g.text(font, Consorzio.LISTE.get(l) + ": " + d.seggi[l], x + 11, y, INK, false);
			y += 11;
		}
		y += 3;
		y = wrap(g, font, Component.translatable(KEY + "consorzio.casse").withStyle(ChatFormatting.BOLD), x, y, w, HEAD);
		for (Consorzio.Voce v : Consorzio.Voce.values()) {
			int money = d.casse[v.ordinal()];
			Component name = Component.translatable(KEY + "consorzio.voce." + v.name().toLowerCase(Locale.ROOT));
			String text = String.format(Locale.ITALY, "%,d.000 €", money);
			g.text(font, name, x, y, INK, false);
			g.text(font, text, x + w - font.width(text), y, GREY, false);
			g.fill(x, y + 10, x + w, y + 13, 0xFFD6DCE2);
			g.fill(x, y + 10, x + (int) (w * Math.min(1, money / 6_000.0)), y + 13, HEAD);
			y += 17;
		}
		y = wrap(g, font, Component.translatable(KEY + "consorzio.delibere").withStyle(ChatFormatting.BOLD), x, y, w, HEAD);
		for (Consorzio.Delibera q : d.delibere) {
			Component what = Racconto.SCHERMO.opera(q.voce.name().toLowerCase(Locale.ROOT), q.oggetto, q.comune);
			y = wrap(g, font, what, x, y, w, INK);
			y = wrap(g, font, Component.translatable(KEY + (q.passa ? "consorzio.passa" : "consorzio.respinta"), String.format(Locale.ITALY, "%,d.000 €", q.costo), q.si, q.no, q.assenti, Racconto.quota(q.popolazione)), x, y, w, q.passa ? GOOD : BAD) + 3;
		}
		y = wrap(g, font, Component.translatable(KEY + "consorzio.prossima", Racconto.SCHERMO.giorni(Consorzio.prossima(s, s.giorno + 1) - s.giorno)), x, y, w, GREY);
		return wrap(g, font, Component.translatable(KEY + "consorzio.nota").withStyle(ChatFormatting.ITALIC), x, y + 2, w, GREY);
	}

	private int list(GuiGraphicsExtractor g, Font font, int x, int y, int w, StatoProvincia s) {
		y = wrap(g, font, Component.translatable(KEY + "intro").withStyle(ChatFormatting.ITALIC), x, y, w, SOFT);
		String zone = "";
		for (Comuni.Profilo c : Comuni.all().stream().sorted(java.util.Comparator.comparingInt((Comuni.Profilo p) -> ZONE.indexOf(p.zona())).thenComparing(p -> -p.abitanti())).toList()) {
			if (!c.zona().equals(zone)) {
				zone = c.zona();
				y = wrap(g, font, Component.translatable(KEY + "zona." + zone).withStyle(ChatFormatting.BOLD), x, y + 4, w, HEAD);
			}
			int from = y;
			Problema bad = s == null ? null : s.guaio(c.id());
			g.fill(x, y + 2, x + 4, y + 6, CartaProvincia.zona(zone));
			String people = String.format(Locale.ITALY, "%,d", s == null ? c.abitanti() : Demografia.di(s, c.id()).abitanti);
			g.text(font, people, x + w - font.width(people), y, GREY, false);
			y = wrap(g, font, Component.literal(c.nome()), x + 8, y, w - 50, INK);
			if (bad != null) {
				y = wrap(g, font, Component.translatable(KEY + "guaio." + bad.name().toLowerCase(Locale.ROOT)), x + 8, y, w - 8, BAD);
			}
			y += 1;
			touch(x, from, x + w, y, () -> show(c.id()));
		}
		return y;
	}

	private static final List<String> ZONE = List.of("citta", "costa_nord", "golfo", "belice", "mazarese", "marsalese", "isole");

	private int comune(GuiGraphicsExtractor g, Font font, int x, int y, int w, StatoProvincia s, Comuni.Profilo c) {
		boolean english = Minecraft.getInstance().getLanguageManager().getSelected().startsWith("en");
		PagineProvincia.Comune told = PagineProvincia.of(c.id());
		int from = y;
		y = wrap(g, font, Component.translatable(KEY + "indietro").withStyle(ChatFormatting.UNDERLINE), x, y, w, LINK) + 2;
		touch(x, from, x + w, y, () -> open = null);
		y = wrap(g, font, Component.literal(c.nome() + (told == null || told.nameScn().equals(told.name()) ? "" : " (" + told.nameScn() + ")")).withStyle(ChatFormatting.BOLD), x, y, w, INK);
		y = wrap(g, font, Component.translatable(KEY + "testata", String.format(Locale.ITALY, "%,d", s == null ? c.abitanti() : Demografia.di(s, c.id()).abitanti), String.format(Locale.ITALY, "%.0f", c.kmq()), c.quota()), x, y, w, GOLD);
		long day = s == null ? 0 : s.giorno;
		int until = Math.floorMod(c.patrono().ciclo() - CityCalendar.cycleDay(day), CityCalendar.CYCLE);
		Component date = Component.translatable(KEY + "data", c.patrono().giorno(), Component.translatable(KEY + "mese." + c.patrono().mese()));
		y = wrap(g, font, Component.translatable(until == 0 ? KEY + "patrono_oggi" : KEY + "patrono", c.patrono().nome(), date, Racconto.SCHERMO.giorni(until)), x, y, w, until == 0 ? GOOD : SOFT);
		if (s != null) {
			y = today(g, font, x, y + 2, w, s, c);
		}
		y = trip(g, font, x, y + 2, w, c.id());
		if (c.id().equals("favignana")) {
			y = trip(g, font, x, trip(g, font, x, y, w, "levanzo"), w, "marettimo");
			y = egadi(g, font, x, y, w, s);
		}
		if (c.id().equals("marsala")) { // the two halts of the train by the Stagnone (phase 12 [SO 2])
			y = trip(g, font, x, trip(g, font, x, y, w, "mozia"), w, "spagnuola");
		}
		// there by oneself: on foot, by scooter, by car (phase 20 [PV-38])
		var place = it.trapanimafia.core.provincia.Mappa.get().confini(c.istat());
		int lead = y;
		y = wrap(g, font, Component.translatable(KEY + "portami").withStyle(ChatFormatting.UNDERLINE), x, y, w, LINK);
		touch(x, lead, x + w, y, () -> {
			it.trapanimafia.world.route.GrandeVia.closed = () -> s == null ? java.util.Set.of() : Strade.chiuse(s);
			it.trapanimafia.world.client.Navigator.go(Component.literal(c.nome()), place.x(), place.z(), 0x2F6B4F);
			Minecraft.getInstance().gui.setScreen(null);
		});
		// how to get there
		if (told != null) {
			y = wrap(g, font, Component.translatable(KEY + "viaggio." + told.travel(), told.minutes()), x, y + 2, w, 0xFF3E6B5A);
			if (s != null && told.travel().equals("bus")) {
				Strade.Ritardo late = Strade.ritardo(s, c);
				if (late.minuti() >= 2) {
					y = wrap(g, font, Component.translatable(KEY + "strade.ritardo", c.nome(), late.minuti(), late.colpa() == null ? "" : late.colpa().strada()), x, y, w, BAD);
				}
			}
			if (!told.frazioni().isEmpty()) {
				y = wrap(g, font, Component.translatable(KEY + "frazioni", String.join(", ", told.frazioni())), x, y, w, GREY);
			}
			for (String section : PagineProvincia.SECTIONS) {
				String text = told.text(section, english);
				if (!text.isEmpty()) {
					y = wrap(g, font, Component.translatable(KEY + "sezione." + section).withStyle(ChatFormatting.BOLD), x, y + 4, w, section.equals("mafia_antimafia") ? 0xFF6A3B3B : HEAD);
					y = wrap(g, font, Component.literal(text), x, y, w, INK);
				}
			}
			y += 4;
			for (MemoriaClient.Source source : told.sources()) {
				from = y;
				y = wrap(g, font, Component.translatable("trapani_mafia.memoria.source", source.title()).withStyle(ChatFormatting.UNDERLINE), x, y, w, LINK);
				touch(x, from, x + w, y, () -> {
					try {
						ConfirmLinkScreen.confirmLinkNow(Minecraft.getInstance().gui.screen(), new URI(source.url()), false);
					} catch (Exception e) {
						TrapaniMafiaMod.LOGGER.warn("Link non valido: {}", source.url());
					}
				});
			}
		}
		return y;
	}

	/** The sea of the Egadi with its zones, where one is, and the permit of the rod (phase 20 [NC3-120]). */
	private int egadi(GuiGraphicsExtractor g, Font font, int x, int y, int w, StatoProvincia s) {
		String key = "trapani_mafia.pesca_egadi.";
		var me = Minecraft.getInstance().player;
		y = wrap(g, font, Component.translatable(key + "titolo").withStyle(ChatFormatting.BOLD), x, y + 2, w, HEAD) + 1;
		int mh = w * CartaEgadi.H / CartaEgadi.W;
		CartaEgadi.get().draw(g, x, y, w, mh);
		if (me != null) {
			double[] at = CartaEgadi.at(me.getX(), me.getZ());
			int px = x + (int) (at[0] * w / CartaEgadi.W), py = y + (int) (at[1] * mh / CartaEgadi.H);
			if (px > x && px < x + w && py > y && py < y + mh) {
				g.fill(px - 2, py - 2, px + 3, py + 3, 0xFFFFFFFF);
				g.fill(px - 1, py - 1, px + 2, py + 2, 0xFF1E6FD0);
			}
		}
		y += mh + 3;
		for (Egadi.Zona z : List.of(Egadi.Zona.A, Egadi.Zona.B, Egadi.Zona.RESTO)) {
			g.fill(x, y + 1, x + 7, y + 8, CartaEgadi.colore(z));
			y = wrap(g, font, Component.translatable(key + "regola." + z.key()), x + 11, y, w - 11, SOFT);
		}
		long until = me == null ? Long.MIN_VALUE : Municipio.pescaFino(me);
		boolean good = s != null && until >= s.giorno;
		return wrap(g, font, good ? Component.translatable(key + "permesso_si", until - s.giorno) : Component.translatable(key + "permesso_no"), x, y + 1, w, good ? GOOD : GREY) + 2;
	}

	/** At a stop, a station or a quay, wherever it is in the province: the next run to a place, with its ticket. */
	private int trip(GuiGraphicsExtractor g, Font font, int x, int y, int w, String id) {
		var me = Minecraft.getInstance().player;
		var level = Minecraft.getInstance().level;
		List<Rotte.Luogo> here = me == null || level == null ? List.of() : Rotte.qui(me.getX(), me.getZ());
		if (here.isEmpty()) {
			return y;
		}
		long clock = level.getOverworldClockTime(), today = CityCalendar.day(clock);
		Rotte.Prossima next = Rotte.prossima(here, id, today, CityCalendar.hour(clock));
		if (next == null) {
			return y;
		}
		Rotte.Corsa run = next.corsa();
		int from = y;
		g.fill(x, y, x + 2, y + 20, GOOD);
		y = wrap(g, font, Component.translatable(KEY + "app.biglietto", Rotte.nome(id), String.format(Locale.ITALY, "%.2f €", run.prezzo() / 100.0)).withStyle(ChatFormatting.UNDERLINE, ChatFormatting.BOLD), x + 6, y, w - 6, GOOD);
		y = wrap(g, font, Component.translatable(KEY + "app.biglietto." + run.mezzo().name().toLowerCase(Locale.ROOT) + (next.day() == today ? "" : ".domani"), run.codice(), Corriere.ora(run.parte()), Corriere.ora(run.arriva())), x + 6, y, w - 6, SOFT) + 3;
		touch(x, from, x + w, y, () -> {
			ClientPlayNetworking.send(new Provincia.Vai(id));
			Minecraft.getInstance().gui.setScreen(null);
		});
		return y;
	}

	/** The comune today: the problems as bars, who runs it, what has happened. */
	private int today(GuiGraphicsExtractor g, Font font, int x, int y, int w, StatoProvincia s, Comuni.Profilo c) {
		StatoProvincia.Paese p = s.paesi.get(c.id());
		Amministrazione a = Amministrazione.di(c, p);
		for (Problema q : Problema.values()) {
			if (c.problema(q) == 0 && p.indice(q) > 60) {
				continue;
			}
			g.text(font, Component.translatable(KEY + "problema." + q.name().toLowerCase(Locale.ROOT)), x, y, INK, false);
			g.fill(x + w - 72, y + 2, x + w, y + 7, 0xFFD6DCE2);
			g.fill(x + w - 72, y + 2, x + w - 72 + (int) (72 * p.indice(q) / 100), y + 7, CartaProvincia.indice(p.indice(q)));
			y += 11;
		}
		g.text(font, Component.translatable(KEY + "decoro"), x, y, INK, false);
		g.fill(x + w - 72, y + 2, x + w, y + 7, 0xFFD6DCE2);
		g.fill(x + w - 72, y + 2, x + w - 72 + (int) (72 * p.decoro / 100), y + 7, CartaProvincia.indice(p.decoro));
		y += 11;
		y = water(g, font, x, y, w, s, c);
		y = trades(g, font, x, y, w, s, c);
		y = market(g, font, x, y, w, s, c);
		y = trawlers(g, font, x, y, w, s, c);
		y = team(g, font, x, y, w, s, c);
		y = clubs(g, font, x, y, w, s, c);
		y = counter(g, font, x, y, w, s, c);
		y = crowd(g, font, x, y, w, s, c);
		y = school(g, font, x, y, w, c);
		y = errands(g, font, x, y, w, s, c);
		if (!c.isola() || c.id().equals("pantelleria")) { // who comes when one calls the fire brigade, and after how long (phase 26 [VF-32])
			var posts = Presidi.attivi(s, s.giorno);
			y = wrap(g, font, Component.translatable(KEY + "soccorso", Comuni.of(Presidi.viene(c, posts).comune()).nome(), Presidi.minuti(c, posts)), x, y, w, SOFT);
		}
		y = people(g, font, x, y, w, s, c);
		y = euro(g, font, x, y, w, s, c);
		Problema bad = s.guaio(c.id());
		if (bad != null) {
			y = wrap(g, font, Component.translatable(KEY + "guaio." + bad.name().toLowerCase(Locale.ROOT)).withStyle(ChatFormatting.BOLD), x, y, w, BAD);
		}
		if (p.opera.fase != Opere.Fase.FINITA) {
			boolean still = p.opera.fase == Opere.Fase.FERMA;
			Component phase = Component.translatable(KEY + "opera_fase." + p.opera.fase.name().toLowerCase(Locale.ROOT));
			y = wrap(g, font, Component.translatable(KEY + "opera_in_corso", Component.translatable("trapani_mafia.opera." + p.opera.tipo.name().toLowerCase(Locale.ROOT))).append(" · ").append(phase), x, y + 1, w, still ? BAD : SOFT);
			if (still) {
				y = wrap(g, font, Component.translatable("trapani_mafia.opera.perche." + p.opera.perche).withStyle(ChatFormatting.ITALIC), x, y, w, GREY);
			}
			g.fill(x, y, x + w, y + 3, 0xFFD6DCE2);
			g.fill(x, y, x + (int) (w * p.opera.fatto / 1000), y + 3, still ? BAD : 0xFFC08A2E);
			y += 6;
		}
		y += 2;
		String gender = a.sindaco().donna() ? "f" : "m";
		y = wrap(g, font, Component.translatable(KEY + "sindaco." + gender, a.sindaco().intero(), a.sindaco().eta()).withStyle(ChatFormatting.BOLD), x, y, w, HEAD);
		y = wrap(g, font, Component.translatable("trapani_mafia.sindaco.stile." + a.stile().name().toLowerCase(Locale.ROOT) + "." + gender), x, y, w, INK);
		y = wrap(g, font, Component.translatable(KEY + "sindaco.lista", a.liste().get(a.listaSindaco()).nome(), a.maggioranza(), c.consiglieri(), Math.round(p.consenso)), x, y, w, GREY);
		// the vote: who runs, or how many days are left
		long next = Elezioni.prossima(c, s.giorno + (p.voto == s.giorno ? 1 : 0));
		if (p.attesa != Long.MIN_VALUE) {
			y = wrap(g, font, Component.translatable(KEY + "voto.ballottaggio", Racconto.SCHERMO.giorni(p.attesa - s.giorno)), x, y, w, GOLD);
		} else if (next - s.giorno <= Elezioni.CAMPAGNA) {
			y = wrap(g, font, Component.translatable(KEY + "voto.campagna", Racconto.SCHERMO.giorni(next - s.giorno)).withStyle(ChatFormatting.BOLD), x, y, w, GOLD);
			for (Elezioni.Candidato k : Elezioni.candidati(c, p)) {
				Amministrazione.Lista own = Elezioni.lista(c, p, k);
				g.fill(x, y + 1, x + 4, y + 8, own.colore());
				MutableComponent line = Component.translatable(k.uscente() ? KEY + "voto.uscente" : KEY + "voto.candidato", k.persona().intero(), own.nome());
				y = wrap(g, font, line, x + 8, y, w - 8, INK);
				y = wrap(g, font, Component.translatable("trapani_mafia.elezioni.slogan." + k.programma().getFirst().name().toLowerCase(Locale.ROOT) + "." + k.persona().eta() % 3).withStyle(ChatFormatting.ITALIC), x + 8, y, w - 8, SOFT);
			}
		}
		var plots = it.trapanimafia.provincia.orto.Lotti.di(c);
		if (plots != null && plots.size() > 2) {
			int[] garden = plots.getLast();
			bottone(g, font, x, y + 2, Component.translatable("trapani_mafia.orto.app"), LINK, () -> {
				it.trapanimafia.world.client.Navigator.go(Component.translatable("trapani_mafia.orto.app"), garden[0], garden[1], 0x3F8A5A);
				Minecraft.getInstance().gui.setScreen(null);
			});
			y += 18;
		}
		bottone(g, font, x, y + 2, Component.translatable("trapani_mafia.politica.app"), LINK, () -> ClientPlayNetworking.send(new Municipio.Chiede(c.id(), "politica", 0)));
		y += 20;
		int from = y;
		y = wrap(g, font, Component.translatable(council ? KEY + "consiglio.chiudi" : KEY + "consiglio.apri").withStyle(ChatFormatting.UNDERLINE), x, y, w, LINK);
		touch(x, from, x + w, y, () -> council = !council);
		if (council) {
			y = council(g, font, x, y + 2, w, a);
		}
		y = session(g, font, x, y + 2, w, s, c, a);
		y = wrap(g, font, Component.translatable(KEY + "oggi_qui").withStyle(ChatFormatting.BOLD), x, y + 2, w, HEAD);
		return news(g, font, x, y, w, s, c.id(), 3);
	}

	/** The giunta with what each looks after, the seats of the council, its members. */
	private int council(GuiGraphicsExtractor g, Font font, int x, int y, int w, Amministrazione a) {
		for (Amministrazione.Assessore q : a.giunta()) {
			MutableComponent looks = Component.empty();
			for (Amministrazione.Delega d : q.deleghe()) {
				looks.append(looks.getSiblings().isEmpty() ? "" : ", ").append(Component.translatable("trapani_mafia.delega." + d.name().toLowerCase(Locale.ROOT)));
			}
			y = wrap(g, font, Component.literal(q.persona().intero() + ": ").append(looks), x, y, w, INK);
		}
		y += 3;
		int size = Math.min(9, w / a.consiglio().size());
		int k = 0;
		for (Amministrazione.Consigliere q : a.consiglio()) {
			g.fill(x + k * size, y, x + k * size + size - 1, y + 8, a.liste().get(q.lista()).colore());
			k++;
		}
		y += 11;
		int list = -1;
		MutableComponent names = null;
		for (Amministrazione.Consigliere q : a.consiglio()) {
			if (q.lista() != list) {
				if (names != null) {
					y = wrap(g, font, names, x + 8, y, w - 8, INK) + 1;
				}
				list = q.lista();
				g.fill(x, y + 1, x + 5, y + 8, a.liste().get(list).colore());
				names = Component.empty().append(Component.literal(a.liste().get(list).nome()).withStyle(ChatFormatting.BOLD)).append(": ");
			} else {
				names.append(", ");
			}
			names.append(q.presidente() ? Component.translatable(KEY + "consiglio.presidente", q.persona().intero()) : Component.literal(q.persona().intero()));
		}
		y = wrap(g, font, names, x + 8, y, w - 8, INK);
		return wrap(g, font, Component.translatable(KEY + "consiglio.nota").withStyle(ChatFormatting.ITALIC), x, y + 1, w, GREY);
	}

	static int wrap(GuiGraphicsExtractor g, Font font, Component text, int x, int y, int w, int color) {
		for (FormattedCharSequence l : font.split(text, w)) {
			g.text(font, l, x, y, color, false);
			y += 10;
		}
		return y;
	}
}
