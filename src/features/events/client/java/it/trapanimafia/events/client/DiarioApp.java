package it.trapanimafia.events.client;

import it.trapanimafia.economy.EconomyFeature;
import it.trapanimafia.economy.Money;
import it.trapanimafia.economy.Wallet;
import it.trapanimafia.events.EventsFeature;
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

	public String id() { return "diario"; }
	public Component name() { return Component.translatable("trapani_mafia.phone.app.diario"); }
	public int color() { return 0xFF8B5E3C; }
	public String glyph() { return "Dia"; }
	public int order() { return 85; }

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
		return y - start + 4;
	}
}
