package it.trapanimafia.civic.client;

import it.trapanimafia.civic.PianoComune;
import it.trapanimafia.civic.PianoTraffico;
import it.trapanimafia.economy.Money;
import it.trapanimafia.factions.FactionsFeature;
import it.trapanimafia.factions.Profile;
import it.trapanimafia.phone.client.PhoneApps;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * The «Piano del traffico» app (phase 19 [UL-46]): the six measures to put together, each with what it brings or costs, and what the model says of the package
 * as one ticks them: for each zone the cars of the busy hour against today, the minutes of a trip, the shops, what who lives there thinks; the money, the
 * votes one may expect; then to the council. The plan in force and the one waiting for the vote at the top. The numbers are worked out here, by the same
 * rules the town follows.
 */
final class PianoApp implements PhoneApps.App {
	private static final int INK = 0xFF20242B, GREY = 0xFF6B7380, GOOD = 0xFF2E7D4F, BAD = 0xFFA33A2B, BLUE = 0xFF2E5FA8;
	private static volatile PianoComune.Stato state = new PianoComune.Stato(0, 0, 0, "stima");
	/** The measures ticked, as a number; -1 before the app has been opened once. */
	private static int ticked = -1;

	private record Button(int top, int bottom, int measure) {
	}

	private final List<Button> buttons = new ArrayList<>();

	static void register() {
		ClientPlayNetworking.registerGlobalReceiver(PianoComune.Stato.TYPE, (s, context) -> {
			state = s;
			if (ticked < 0) {
				ticked = s.active();
			}
		});
		PhoneApps.register(new PianoApp());
	}

	public String id() { return "piano_traffico"; }
	public Component name() { return Component.translatable("trapani_mafia.phone.app.piano_traffico"); }
	public int color() { return BLUE; }
	public String glyph() { return "Pia"; }
	public int order() { return 63; }

	private static void ask(String action, int bits) {
		CivicClient.request(action, bits, "");
	}

	@Override
	public void onOpen() {
		ask("piano", 0);
	}

	@Override
	public boolean click(double x, double y) {
		for (Button b : List.copyOf(buttons)) {
			if (y >= b.top && y < b.bottom) {
				if (b.measure >= 0) {
					ticked = Math.max(0, ticked) ^ 1 << b.measure;
				} else {
					ask("piano_proponi", Math.max(0, ticked));
				}
				return true;
			}
		}
		return false;
	}

	private static Component list(int bits) {
		var out = Component.empty();
		int k = 0;
		for (PianoTraffico.Misura m : PianoTraffico.decode(bits)) {
			out.append(k++ == 0 ? "" : ", ").append(Component.translatable("trapani_mafia.piano.misura." + m.name().toLowerCase(Locale.ROOT)));
		}
		return bits == 0 ? Component.translatable("trapani_mafia.piano.nessuno") : out;
	}

	private static String signed(double v, String unit) {
		long r = Math.round(v);
		return (r > 0 ? "+" : r < 0 ? "−" : "±") + Math.abs(r) + unit;
	}

	@Override
	public int render(GuiGraphicsExtractor g, Font font, int x, int y, int w, int h, int scroll) {
		buttons.clear();
		int start = y;
		y = CivicClient.ComuneApp.wrap(g, font, Component.translatable("trapani_mafia.piano.titolo").withStyle(ChatFormatting.BOLD), x, y, w, INK);
		y = CivicClient.ComuneApp.wrap(g, font, Component.translatable("trapani_mafia.piano.in_vigore", list(state.active())), x, y + 1, w, GREY);
		if (state.proposed() != 0) {
			y = CivicClient.ComuneApp.wrap(g, font, Component.translatable("trapani_mafia.piano.in_consiglio", list(state.proposed()), state.days()), x, y + 1, w, BLUE);
		}
		y += 4;
		Set<PianoTraffico.Misura> plan = PianoTraffico.decode(Math.max(0, ticked));
		for (PianoTraffico.Misura m : PianoTraffico.Misura.values()) {
			boolean on = plan.contains(m);
			int top = y;
			g.outline(x, y, 9, 9, on ? BLUE : GREY);
			if (on) {
				g.fill(x + 2, y + 2, x + 7, y + 7, BLUE);
			}
			String cost = (m.cents >= 0 ? "+" : "−") + Money.format(Math.abs(m.cents));
			g.text(font, cost, x + w - font.width(cost), y + 1, m.cents >= 0 ? GOOD : BAD, false);
			y = CivicClient.ComuneApp.wrap(g, font, Component.translatable("trapani_mafia.piano.misura." + m.name().toLowerCase(Locale.ROOT)), x + 13, y + 1, w - 17 - font.width(cost), INK) + 3;
			buttons.add(new Button(top - start, y - start, m.ordinal()));
		}
		y += 3;
		PianoTraffico.Esito today = PianoTraffico.of(Set.of()), then = PianoTraffico.of(plan);
		for (PianoTraffico.Zona z : PianoTraffico.Zona.values()) {
			PianoTraffico.Voce a = today.zones().get(z), b = then.zones().get(z);
			g.text(font, Component.translatable("trapani_mafia.piano.zona." + z.name().toLowerCase(Locale.ROOT)), x, y, INK, false);
			String minutes = String.format(Locale.ITALY, "%.1f′", b.minutes());
			g.text(font, minutes, x + w - font.width(minutes), y, b.minutes() < a.minutes() - 0.05 ? GOOD : b.minutes() > a.minutes() + 0.05 ? BAD : GREY, false);
			y += 10;
			// the cars of the busy hour: today in grey, then in colour over it
			int full = w * 9 / 10;
			g.fill(x, y, x + (int) (full * a.cars() / 1_100), y + 4, 0xFFD5D0C4);
			g.fill(x, y + 1, x + (int) (full * b.cars() / 1_100), y + 3, b.cars() <= a.cars() ? GOOD : BAD);
			y += 6;
			Component line = Component.translatable("trapani_mafia.piano.zona_riga", signed(b.shops(), "%"), signed(b.esteem(), ""));
			y = CivicClient.ComuneApp.wrap(g, font, line, x, y, w, b.esteem() >= -0.5 ? 0xFF4A5260 : BAD) + 3;
		}
		String money = (then.cents() >= 0 ? "+" : "−") + Money.format(Math.abs(then.cents()));
		y = CivicClient.ComuneApp.wrap(g, font, Component.translatable("trapani_mafia.piano.conti", money), x, y, w, then.cents() >= 0 ? GOOD : BAD);
		var player = Minecraft.getInstance().player;
		Profile profile = player == null ? null : player.getAttached(FactionsFeature.PROFILE);
		int votes = PianoTraffico.votes(plan, profile == null ? 0 : profile.rep(Profile.CITY));
		if (!plan.isEmpty()) {
			y = CivicClient.ComuneApp.wrap(g, font, Component.translatable("trapani_mafia.piano.previsione", votes, PianoTraffico.SEATS, PianoTraffico.MAJORITY), x, y, w, votes >= PianoTraffico.MAJORITY ? GOOD : BAD);
		}
		y += 3;
		if (!state.why().isEmpty()) {
			return CivicClient.ComuneApp.wrap(g, font, Component.translatable("trapani_mafia.piano.perche." + state.why(), PianoTraffico.HEARD), x, y, w, GREY) - start + 2;
		}
		if (plan.isEmpty() || PianoTraffico.code(plan) == state.active()) {
			return CivicClient.ComuneApp.wrap(g, font, Component.translatable("trapani_mafia.piano.scegli"), x, y, w, GREY) - start + 2;
		}
		g.fill(x, y, x + w, y + 14, BLUE);
		g.centeredText(font, Component.translatable("trapani_mafia.piano.porta"), x + w / 2, y + 3, 0xFFFFFFFF);
		buttons.add(new Button(y - start, y + 14 - start, -1));
		return y + 18 - start;
	}
}
