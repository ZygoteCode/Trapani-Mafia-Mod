package it.trapanimafia.events.client;

import it.trapanimafia.economy.EconomyFeature;
import it.trapanimafia.economy.Money;
import it.trapanimafia.economy.Wallet;
import it.trapanimafia.events.EventsFeature;
import it.trapanimafia.events.mobilita.DiarioGiornate;
import it.trapanimafia.events.mobilita.GiornataCittadino;
import it.trapanimafia.events.PrimiPassi;
import it.trapanimafia.factions.FactionsFeature;
import it.trapanimafia.factions.Profile;
import it.trapanimafia.justice.JusticeData;
import it.trapanimafia.justice.JusticeFeature;
import it.trapanimafia.missions.Mission;
import it.trapanimafia.missions.MissionsFeature;
import it.trapanimafia.phone.client.PhoneApps;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

import java.util.List;

/**
 * The diary (phase 16 [NC-96]): not a notebook to fill, but the game's own state told as a page: who the player is in town and with which family, the word
 * kept and broken, how the city and justice see them, the measures and the debts, the last movements of the wallet, the first steps. Nothing is stored for
 * it: it reads what the game already knows.
 */
final class DiarioApp implements PhoneApps.App {
	private static final int INK = 0xFF20242B, GREY = 0xFF6B7380, HEAD = 0xFF4A5260;
	/** The day of somebody one knows, as the server last told it (phase 19 [UL-45]). */
	static volatile DiarioGiornate.Pagina page = DiarioGiornate.Pagina.NONE;
	/** The colours of the strip: by what one does, and by how one goes. */
	private static final java.util.Map<String, Integer> WHAT = java.util.Map.ofEntries(java.util.Map.entry("SLEEP", 0xFF2B3A5C), java.util.Map.entry("HOME", 0xFF8FA3C4), java.util.Map.entry("LUNCH", 0xFFC9A15A),
			java.util.Map.entry("WORK", 0xFF3E7F6B), java.util.Map.entry("SCHOOL", 0xFF3E7F6B), java.util.Map.entry("FISHING", 0xFF2F6F9E), java.util.Map.entry("BAR", 0xFFB8683C),
			java.util.Map.entry("RESTAURANT", 0xFFB8683C), java.util.Map.entry("PASSEGGIATA", 0xFFD98FA0), java.util.Map.entry("CHURCH", 0xFF7D6BA8), java.util.Map.entry("MARKET", 0xFFA8B04E),
			java.util.Map.entry("VISIT", 0xFFC27BB0));

	private static int colour(GiornataCittadino.Mezzo m) {
		return switch (m) {
			case A_PIEDI -> 0xFF4A4A4A;
			case AUTOBUS -> 0xFF1E88E5;
			case MOTORINO -> 0xFFE08A1E;
			case AUTO -> 0xFFD0392B;
			case PASSAGGIO -> 0xFF8E5BB5;
		};
	}

	public String id() { return "diario"; }
	public Component name() { return Component.translatable("trapani_mafia.phone.app.diario"); }
	public int color() { return 0xFF8B5E3C; }
	public String glyph() { return "Dia"; }
	public int order() { return 85; }

	@Override
	public void onOpen() {
		if (net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.canSend(DiarioGiornate.Chiedi.TYPE)) {
			net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.send(new DiarioGiornate.Chiedi());
		}
	}

	/** The page of somebody's day: the strip from midnight to midnight with a tick every six hours and the hand of now, then the ways one by one. */
	private static int day(GuiGraphicsExtractor g, Font font, int x, int y, int w) {
		DiarioGiornate.Pagina p = page;
		y += 4;
		y = line(g, font, Component.translatable("trapani_mafia.giornata.titolo", p.name()).withStyle(ChatFormatting.BOLD), x, y, w, HEAD);
		y = line(g, font, Component.translatable("trapani_mafia.giornata.chi", Component.translatable(p.job()), p.age()), x, y, w, GREY);
		int top = y + 1;
		for (GiornataCittadino.Pezzo z : p.day()) {
			int a = x + w * z.from() / GiornataCittadino.DAY, b = Math.max(a + 1, x + w * z.to() / GiornataCittadino.DAY);
			if (z.mezzo() == null) {
				g.fill(a, top + 2, b, top + 12, WHAT.getOrDefault(z.what(), 0xFF9AA0A8));
			} else {
				g.fill(a, top, b, top + 14, colour(z.mezzo()));
			}
		}
		for (int h = 0; h <= 24; h += 6) {
			int at = Math.min(x + w - 1, x + w * h / 24);
			g.fill(at, top + 14, at + 1, top + 17, GREY);
			String s = String.valueOf(h);
			g.text(font, s, Math.clamp(at - font.width(s) / 2, x, x + w - font.width(s)), top + 18, GREY, false);
		}
		var level = Minecraft.getInstance().level;
		if (level != null) {
			int at = x + (int) (w * it.trapanimafia.core.CityCalendar.hour(level.getOverworldClockTime()) / 24);
			g.fill(at, top - 2, at + 1, top + 16, 0xFF20242B);
		}
		y = top + 30;
		for (GiornataCittadino.Pezzo z : p.day()) {
			if (z.mezzo() == null) {
				continue;
			}
			Component where = Component.translatable("trapani_mafia.activity." + z.what().toLowerCase(java.util.Locale.ROOT));
			Component how = z.mezzo() == GiornataCittadino.Mezzo.AUTOBUS ? Component.translatable("trapani_mafia.giornata.bus", z.line(), z.up(), z.down(), z.stops())
					: Component.translatable("trapani_mafia.giornata.mezzo." + z.mezzo().name().toLowerCase(java.util.Locale.ROOT));
			g.fill(x, y + 2, x + 3, y + 6, colour(z.mezzo()));
			y = line(g, font, Component.translatable(z.queue() > 0 ? "trapani_mafia.giornata.viaggio_coda" : "trapani_mafia.giornata.viaggio", DiarioGiornate.hhmm(z.from()), where, how, z.minutes(), z.queue()),
					x + 6, y, w - 6, INK);
		}
		GiornataCittadino.Conto c = GiornataCittadino.count(p.day());
		return line(g, font, Component.translatable("trapani_mafia.giornata.conto", c.travel(), c.queue(), String.format(java.util.Locale.ITALY, "%.1f", c.metres() / 1000.0), c.stops()), x, y + 2, w, GREY);
	}

	private static int line(GuiGraphicsExtractor g, Font font, Component text, int x, int y, int w, int color) {
		for (FormattedCharSequence l : font.split(text, w)) {
			g.text(font, l, x, y, color, false);
			y += 10;
		}
		return y;
	}

	/** The words for a reputation: from «they don't trust you» to «they'd vouch for you». */
	static String standing(int rep) {
		return rep <= -40 ? "pessima" : rep < -10 ? "cattiva" : rep <= 10 ? "neutra" : rep < 40 ? "buona" : "ottima";
	}

	@Override
	public int render(GuiGraphicsExtractor g, Font font, int x, int y, int w, int h, int scroll) {
		var p = Minecraft.getInstance().player;
		if (p == null) {
			return 0;
		}
		int start = y;
		Profile profile = p.getAttached(FactionsFeature.PROFILE);
		if (profile == null || !profile.chosen()) {
			return line(g, font, Component.translatable("trapani_mafia.diario.nessuno"), x, y, w, GREY) - start;
		}
		y = line(g, font, Component.translatable("trapani_mafia.diario.titolo", p.getName()).withStyle(ChatFormatting.BOLD), x, y, w, INK);
		y = line(g, font, Component.translatable("trapani_mafia.diario.ruolo", Component.translatable("trapani_mafia.role." + profile.role())), x, y, w, GREY);
		if (!profile.familyName().isEmpty()) {
			y = line(g, font, Component.translatable("trapani_mafia.diario.famiglia", profile.familyName()), x, y, w, GREY);
		}
		y += 4;
		y = line(g, font, Component.translatable("trapani_mafia.diario.reputazione",
				Component.translatable("trapani_mafia.diario.stima." + standing(profile.rep(Profile.CITY))),
				Component.translatable("trapani_mafia.diario.stima." + standing(profile.rep(Profile.JUSTICE)))), x, y, w, INK);
		Mission.Log log = p.getAttached(MissionsFeature.MISSIONS);
		if (log != null) {
			long kept = log.history().stream().filter(s -> s.equals("favore:ok")).count();
			long broken = log.history().stream().filter(s -> s.equals("favore:fail")).count();
			long done = log.history().stream().filter(s -> !s.endsWith(":fail") && !s.endsWith(":seized")).count();
			y = line(g, font, Component.translatable("trapani_mafia.diario.missioni", done, log.history().size() - done), x, y, w, INK);
			if (kept + broken > 0) {
				y = line(g, font, Component.translatable("trapani_mafia.diario.parola", kept, broken), x, y, w, INK);
			}
		}
		JusticeData justice = p.getAttached(JusticeFeature.JUSTICE);
		if (justice != null && justice.convictions() > 0) {
			y = line(g, font, Component.translatable("trapani_mafia.diario.condanne", justice.convictions()), x, y, w, INK);
		}
		for (String f : profile.flags()) {
			if (f.startsWith("sorveglianza:")) {
				y = line(g, font, Component.translatable("trapani_mafia.diario.sorveglianza", f.substring("sorveglianza:".length())), x, y, w, 0xFFA0522D);
			} else if (f.startsWith("fondo:")) {
				y = line(g, font, Component.translatable("trapani_mafia.diario.fondo", Money.format(Long.parseLong(f.substring("fondo:".length())))), x, y, w, 0xFFA0522D);
			} else if (f.equals("white_list")) {
				y = line(g, font, Component.translatable("trapani_mafia.diario.white_list"), x, y, w, 0xFF2E7D4F);
			}
		}
		List<String> steps = p.getAttached(EventsFeature.PRIMI_PASSI);
		y = line(g, font, Component.translatable("trapani_mafia.diario.primi_passi", steps == null ? 0 : steps.size(), PrimiPassi.Passo.values().length), x, y, w, INK);
		Wallet wallet = p.getAttached(EconomyFeature.WALLET);
		if (wallet != null && !wallet.ledger().isEmpty()) {
			y += 4;
			y = line(g, font, Component.translatable("trapani_mafia.diario.movimenti").withStyle(ChatFormatting.BOLD), x, y, w, HEAD);
			List<Wallet.Transaction> ledger = wallet.ledger();
			for (int i = ledger.size() - 1; i >= Math.max(0, ledger.size() - 5); i--) {
				Wallet.Transaction t = ledger.get(i);
				Component what = Component.translatable(t.reason(), t.counterparty().startsWith("trapani_mafia.") ? Component.translatable(t.counterparty()) : t.counterparty());
				String amount = (t.amount() >= 0 ? "+" : "−") + Money.format(Math.abs(t.amount()));
				g.text(font, amount, x + w - font.width(amount), y, t.amount() >= 0 ? 0xFF2E7D4F : 0xFFA0522D, false);
				y = line(g, font, what, x, y, w - font.width(amount) - 6, GREY);
			}
		}
		if (!page.name().isEmpty()) {
			y = day(g, font, x, y, w);
		}
		return y - start + 4;
	}
}
