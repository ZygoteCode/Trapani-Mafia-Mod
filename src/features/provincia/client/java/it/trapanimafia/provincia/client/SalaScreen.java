package it.trapanimafia.provincia.client;

import it.trapanimafia.client.Picture;
import it.trapanimafia.client.Talianu;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.core.provincia.Mappa;
import it.trapanimafia.provincia.pompieri.Centrale;
import it.trapanimafia.provincia.pompieri.Centrale.Invio;
import it.trapanimafia.provincia.pompieri.Centrale.Stato;
import it.trapanimafia.provincia.pompieri.Centrale.Voce;
import it.trapanimafia.provincia.pompieri.SalaOperativa;
import it.trapanimafia.provincia.pompieri.Sedi;
import it.trapanimafia.vehicles.VehicleType;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Util;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * The screens of the operations room (phase 26 [VF-40, VF-2]): the province with its stations and its calls, the queue on the right, the radio below. One clicks a call and then the station that goes. What it draws goes through a
 * {@link Tela}, so that the preview without the game is the same.
 */
final class SalaScreen extends Screen {
	/** Where one draws: the screen, or a list for the preview. */
	interface Tela {
		void fill(int x0, int y0, int x1, int y1, int colour);

		void text(Component text, int x, int y, int colour);

		int width(Component text);

		void map(int x, int y, int w, int h);
	}

	static final int W = 416, H = 228, MAP_X = 6, MAP_Y = 20, MAP_W = 240, MAP_H = 184, LIST_X = 252, LIST_W = W - LIST_X - 6;
	private static final int BACK = 0xF2101820, PANEL = 0xFF1A2632, LINE = 0xFF2F4456, INK = 0xFFE7EEF4, GREY = 0xFF8FA2B2, GREEN = 0xFF58C47C, YELLOW = 0xFFF2C744, RED = 0xFFE8503F, BLUE = 0xFF5AA9E0;
	private static final String K = "trapani_mafia.vvf.sala.";
	private static final int CARD = 21, ROW = 12;
	private static Picture night;

	private final Centrale game;
	private int chosen = -1;
	private long last = Util.getMillis();
	private boolean sent;
	private int heard;

	SalaScreen(long seed) {
		super(Component.translatable(K + "titolo"));
		game = new Centrale(seed);
	}

	/** One of the places one may click: a call, or a station. */
	record Tocco(int x0, int y0, int x1, int y1, int voce, int sede) {
		boolean in(double x, double y) {
			return x >= x0 && x < x1 && y >= y0 && y < y1;
		}
	}

	static List<Voce> attesa(Centrale game) {
		return game.voci().stream().filter(v -> game.stato(v) == Stato.ATTESA).toList();
	}

	private static Component t(String key, Object... args) {
		return Component.translatable(K + key, args);
	}

	private static Component nome(Voce v) {
		return Component.translatable("trapani_mafia.vvf.caso." + v.caso().id());
	}

	private static Component sede(Sedi.Sede s) {
		return Component.translatable("trapani_mafia.vvf.sede.breve." + s.id());
	}

	private static String ora(double minutes) {
		int m = (int) minutes;
		return String.format(java.util.Locale.ROOT, "%02d:%02d", m / 60, m % 60);
	}

	private static int[] punto(double x, double z) {
		double[] p = CartaProvincia.at(x, z, false);
		return new int[] {MAP_X + (int) Math.round(p[0] * MAP_W / CartaProvincia.W), MAP_Y + (int) Math.round(p[1] * MAP_H / CartaProvincia.H)};
	}

	/** Draws a moment of the game. @return what may be clicked, in the same measures */
	static List<Tocco> disegna(Tela g, Centrale game, int chosen, double beat) {
		List<Tocco> out = new ArrayList<>();
		g.fill(0, 0, W, H, BACK);
		g.fill(0, 0, W, 16, 0xFFB8261E);
		g.text(t("titolo"), 6, 4, 0xFFFFFFFF);
		Component clock = Component.literal(ora(game.adesso())), mean = t("media", game.media());
		g.text(clock, MAP_X + MAP_W - g.width(clock), 4, 0xFFFFFFFF);
		g.text(mean, W - 6 - g.width(mean), 4, 0xFFFFE9B8);
		g.fill(MAP_X - 1, MAP_Y - 1, MAP_X + MAP_W + 1, MAP_Y + MAP_H + 1, LINE);
		g.map(MAP_X, MAP_Y, MAP_W, MAP_H);
		List<Sedi.Sede> stations = Centrale.sedi();
		// who is on the way: a line of dots from the station, the truck on it
		for (Voce v : game.voci()) {
			Invio i = game.invio(v);
			if (i == null || game.adesso() >= i.rientra()) {
				continue;
			}
			Sedi.Sede s = Sedi.di(i.sede());
			int[] a = punto(s.x(), s.z()), b = punto(v.x(), v.z());
			double way = i.arriva() - i.ora(), at = game.adesso() < i.arriva() ? (game.adesso() - i.ora()) / way : game.adesso() < i.fine() ? 1 : 1 - (game.adesso() - i.fine()) / way;
			int n = Math.max(2, (int) (Math.hypot(b[0] - a[0], b[1] - a[1]) / 4));
			for (int k = 0; k <= n; k++) {
				int x = a[0] + (b[0] - a[0]) * k / n, y = a[1] + (b[1] - a[1]) * k / n;
				g.fill(x, y, x + 1, y + 1, game.adesso() < i.fine() ? 0xB0F2C744 : 0x708FA2B2);
			}
			int x = (int) (a[0] + (b[0] - a[0]) * at), y = (int) (a[1] + (b[1] - a[1]) * at);
			g.fill(x - 2, y - 1, x + 3, y + 2, game.adesso() < i.fine() ? 0xFFE8503F : 0xFF8FA2B2);
			g.fill(x - 1, y - 1, x + 1, y, game.adesso() < i.fine() && beat % 1 < 0.5 ? BLUE : 0xFFE7EEF4);
		}
		Voce sel = chosen < 0 ? null : game.voci().get(chosen);
		for (int k = 0; k < stations.size(); k++) {
			int[] p = punto(stations.get(k).x(), stations.get(k).z());
			boolean can = sel != null && !game.manda(stations.get(k), sel.caso()).isEmpty();
			g.fill(p[0] - 4, p[1] - 4, p[0] + 5, p[1] + 5, 0xFF0B1118);
			g.fill(p[0] - 3, p[1] - 3, p[0] + 4, p[1] + 4, sel == null ? YELLOW : can ? GREEN : 0xFF5C6873);
			int free = game.dentro(stations.get(k)).size();
			g.text(Component.literal(String.valueOf(free)), p[0] - 2, p[1] - 3, 0xFF101820);
			if (sel != null) {
				out.add(new Tocco(p[0] - 6, p[1] - 6, p[0] + 7, p[1] + 7, sel.id(), k));
			}
		}
		for (Voce v : game.voci()) {
			Stato now = game.stato(v);
			if (now != Stato.ATTESA && now != Stato.POSTO) {
				continue;
			}
			int[] p = punto(v.x(), v.z());
			int colour = now == Stato.POSTO ? BLUE : urgenza(game, v), r = now == Stato.ATTESA && beat % 1 < 0.5 ? 3 : 2;
			g.fill(p[0] - r - 1, p[1] - r - 1, p[0] + r + 2, p[1] + r + 2, v.id() == chosen ? 0xFFFFFFFF : 0xFF0B1118);
			g.fill(p[0] - r, p[1] - r, p[0] + r + 1, p[1] + r + 1, colour);
			if (now == Stato.ATTESA) {
				out.add(new Tocco(p[0] - 6, p[1] - 6, p[0] + 7, p[1] + 7, v.id(), -1));
			}
		}
		if (game.finito()) {
			fine(g, game);
			return List.of();
		}
		coda(g, game, chosen, stations, out);
		radio(g, game);
		return out;
	}

	private static int urgenza(Centrale game, Voce v) {
		double waits = game.adesso() - v.ora();
		return waits < 8 ? GREEN : waits < 20 ? YELLOW : RED;
	}

	/** The calls that wait, and under the one that is chosen the stations with their minutes. */
	private static void coda(Tela g, Centrale game, int chosen, List<Sedi.Sede> stations, List<Tocco> out) {
		List<Voce> waiting = attesa(game);
		int y = MAP_Y - 1;
		g.text(t(waiting.isEmpty() ? "coda_vuota" : "coda", waiting.size()), LIST_X, y, GREY);
		y += 11;
		for (Voce v : waiting) {
			boolean on = v.id() == chosen;
			int high = CARD + (on ? stations.size() * ROW + 3 : 0);
			if (y + high > H - 6) {
				g.text(t("altre"), LIST_X, H - 12, GREY);
				break;
			}
			g.fill(LIST_X, y, LIST_X + LIST_W, y + high - 2, on ? 0xFF24384A : PANEL);
			g.fill(LIST_X, y, LIST_X + 3, y + high - 2, urgenza(game, v));
			g.text(nome(v), LIST_X + 7, y + 2, INK);
			g.text(t("dove", Comuni.of(v.comune()).nome(), (int) (game.adesso() - v.ora())), LIST_X + 7, y + 11, GREY);
			out.add(new Tocco(LIST_X, y, LIST_X + LIST_W, y + CARD - 2, v.id(), -1));
			if (on) {
				List<Integer> order = new ArrayList<>();
				for (int k = 0; k < stations.size(); k++) {
					order.add(k);
				}
				order.sort(java.util.Comparator.comparingDouble(k -> Centrale.minuti(stations.get(k), v)));
				int row = y + CARD;
				for (int k : order) {
					Sedi.Sede s = stations.get(k);
					List<VehicleType> go = game.manda(s, v.caso());
					boolean can = !go.isEmpty(), all = go.size() == v.caso().mezzi.size() && go.getFirst() == v.caso().mezzi.getFirst();
					Component time = can ? t("minuti", (int) Math.round(Centrale.minuti(s, v))) : t("manca");
					g.fill(LIST_X + 6, row, LIST_X + LIST_W - 4, row + ROW - 1, can ? 0xFF2F4A3A : 0xFF222C35);
					g.text(sede(s), LIST_X + 9, row + 2, can ? INK : 0xFF66757F);
					g.text(time, LIST_X + LIST_W - 7 - g.width(time), row + 2, can ? all ? GREEN : YELLOW : 0xFF66757F);
					if (can) {
						out.add(new Tocco(LIST_X + 6, row, LIST_X + LIST_W - 4, row + ROW - 1, v.id(), k));
					}
					row += ROW;
				}
			}
			y += high;
		}
	}

	/** One thing said on the radio. */
	record Parola(double ora, Component testo) {
	}

	/** What has been said up to now, the last first. */
	static List<Parola> parole(Centrale game) {
		List<Parola> said = new ArrayList<>();
		for (Voce v : game.voci()) {
			Component town = Component.literal(Comuni.of(v.comune()).nome());
			if (v.ora() <= game.adesso()) {
				said.add(new Parola(v.ora(), t("radio.chiamata", nome(v), town)));
			}
			Invio i = game.invio(v);
			if (i == null) {
				if (game.stato(v) == Stato.PERSA) {
					said.add(new Parola(v.ora() + Centrale.PAZIENZA, t("radio.persa", town)));
				}
				continue;
			}
			Component from = sede(Sedi.di(i.sede()));
			said.add(new Parola(i.ora(), t("radio.partenza", from, town)));
			said.add(new Parola(i.arriva(), t("radio.posto", from, town)));
			said.add(new Parola(i.fine(), t("radio.rientro", from)));
		}
		for (Centrale.Guasto b : game.guasti()) {
			said.add(new Parola(b.da(), t("radio.guasto", sede(Sedi.di(b.sede())), Component.translatable(b.tipo().nameKey()), ora(b.a()))));
		}
		said.removeIf(p -> p.ora() > game.adesso());
		said.sort(java.util.Comparator.comparingDouble((Parola p) -> -p.ora()));
		return said;
	}

	private static void radio(Tela g, Centrale game) {
		int y = MAP_Y + MAP_H + 3;
		List<Parola> said = parole(game);
		for (int k = 0; k < Math.min(2, said.size()); k++) {
			g.text(Component.literal(ora(said.get(k).ora()) + "  ").append(said.get(k).testo()), MAP_X, y + k * 10, k == 0 ? INK : GREY);
		}
	}

	/** How it went, call by call. */
	private static void fine(Tela g, Centrale game) {
		g.fill(LIST_X, MAP_Y - 1, LIST_X + LIST_W, MAP_Y + MAP_H + 1, PANEL);
		int mean = game.media(), y = MAP_Y + 4;
		g.text(t("fine"), LIST_X + 6, y, INK);
		g.text(t("fine.media", mean), LIST_X + 6, y + 11, mean >= 70 ? GREEN : mean >= 45 ? YELLOW : RED);
		y += 26;
		for (Voce v : game.voci()) {
			int points = Math.max(0, game.punti(v));
			if (y > MAP_Y + MAP_H - 9) {
				break;
			}
			Component p = Component.literal(String.valueOf(points));
			g.text(Component.literal(Comuni.of(v.comune()).nome()), LIST_X + 6, y, GREY);
			g.text(p, LIST_X + LIST_W - 6 - g.width(p), y, points >= 70 ? GREEN : points >= 45 ? YELLOW : RED);
			y += 9;
		}
		g.text(t("giudizio." + SalaOperativa.giudizio(mean), mean), MAP_X, MAP_Y + MAP_H + 3, INK);
		g.text(t("chiudi"), MAP_X, MAP_Y + MAP_H + 13, GREY);
	}

	/** The province by night: the towns, their borders, the roads. */
	static int[] mappa() {
		int[] px = new int[CartaProvincia.W * CartaProvincia.H];
		Arrays.fill(px, 0xFF0E1B28);
		Mappa m = Mappa.get();
		for (int[] r : m.oltre) {
			CartaProvincia.fill(px, r, false, 0xFF17222C);
		}
		int[] greens = {0xFF20443A, 0xFF254D40, 0xFF1C3E35};
		int n = 0;
		for (Mappa.Confini c : m.confini) {
			boolean far = Comuni.byIstat(c.istat()).id().equals("pantelleria");
			for (int[] r : c.anelli()) {
				CartaProvincia.fill(px, r, far, far ? 0xFF1B2A34 : greens[n % 3]);
			}
			n++;
		}
		for (Mappa.Confini c : m.confini) {
			for (int[] r : c.anelli()) {
				double[] a = CartaProvincia.at(r[r.length - 2], r[r.length - 1], Comuni.byIstat(c.istat()).id().equals("pantelleria"));
				for (int i = 0; i < r.length; i += 2) {
					double[] b = CartaProvincia.at(r[i], r[i + 1], Comuni.byIstat(c.istat()).id().equals("pantelleria"));
					CartaProvincia.line(px, a, b, 0xB05FA389, 0.6);
					a = b;
				}
			}
		}
		for (Mappa.Strada s : m.strade) {
			if (s.tipo().equals("motorway") || s.tipo().equals("trunk") || s.tipo().equals("primary")) {
				int[] l = m.linea(s);
				for (int i = 2; i < l.length; i += 2) {
					CartaProvincia.line(px, CartaProvincia.at(l[i - 2], l[i - 1], false), CartaProvincia.at(l[i], l[i + 1], false), s.tipo().equals("motorway") ? 0xC0D9A24B : 0x7090A8B4, 0.6);
				}
			}
		}
		return px;
	}

	private int left() {
		return (width - W) / 2;
	}

	private int top() {
		return Math.max(2, (height - H) / 2);
	}

	@Override
	public void tick() {
		long now = Util.getMillis();
		game.passa((now - last) / 1000.0 * Centrale.VELOCE);
		last = now;
		if (chosen >= 0 && game.stato(game.voci().get(chosen)) != Stato.ATTESA) {
			chosen = -1;
		}
		int calls = (int) game.voci().stream().filter(v -> v.ora() <= game.adesso()).count();
		if (calls > heard) {
			heard = calls;
			Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_BIT));
		}
		if (game.finito() && !sent) {
			sent = true;
			ClientPlayNetworking.send(new SalaOperativa.Finita(game.mosse()));
		}
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g) {
		int ox = left(), oy = top();
		disegna(new Tela() {
			@Override
			public void fill(int x0, int y0, int x1, int y1, int colour) {
				g.fill(ox + x0, oy + y0, ox + x1, oy + y1, colour);
			}

			@Override
			public void text(Component text, int x, int y, int colour) {
				g.text(font, text, ox + x, oy + y, colour, false);
				Talianu.hover(g, font, text, ox + x, oy + y, width(text), 9);
			}

			@Override
			public int width(Component text) {
				return font.width(text);
			}

			@Override
			public void map(int x, int y, int w, int h) {
				if (night == null) {
					night = new Picture("sala_operativa", CartaProvincia.W, CartaProvincia.H, true);
					night.upload(mappa());
				}
				night.draw(g, ox + x, oy + y, w, h);
			}
		}, game, chosen, Util.getMillis() / 500.0);
		super.extractRenderState(g);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean twice) {
		if (game.finito()) {
			onClose();
			return true;
		}
		double x = event.x() - left(), y = event.y() - top();
		// what is on top was drawn last
		List<Tocco> places = disegna(new Muta(), game, chosen, 0);
		for (int k = places.size() - 1; k >= 0; k--) {
			Tocco t = places.get(k);
			if (t.in(x, y)) {
				if (t.sede() < 0) {
					chosen = chosen == t.voce() ? -1 : t.voce();
				} else if (game.invia(t.voce(), t.sede())) {
					chosen = -1;
					Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK));
				}
				return true;
			}
		}
		return super.mouseClicked(event, twice);
	}

	/** Draws nothing: to know where things are. */
	private static final class Muta implements Tela {
		@Override
		public void fill(int x0, int y0, int x1, int y1, int colour) {
		}

		@Override
		public void text(Component text, int x, int y, int colour) {
		}

		@Override
		public int width(Component text) {
			return 0;
		}

		@Override
		public void map(int x, int y, int w, int h) {
		}
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		return Talianu.keyPressed(event) || super.keyPressed(event);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
