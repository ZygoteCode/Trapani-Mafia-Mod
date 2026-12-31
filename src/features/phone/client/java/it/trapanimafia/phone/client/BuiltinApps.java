package it.trapanimafia.phone.client;

import it.trapanimafia.client.Talianu;
import it.trapanimafia.economy.EconomyFeature;
import it.trapanimafia.economy.Money;
import it.trapanimafia.economy.Wallet;
import it.trapanimafia.phone.NewsDesk;
import it.trapanimafia.phone.PhoneData;
import it.trapanimafia.phone.PhoneFeature;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

import java.util.List;

/** Built-in phone apps: messages, contacts, wallet, news; the map and the guide have their own classes. */
final class BuiltinApps {
	private static final int INK = 0xFF20242B, GREY = 0xFF6B7380, LINE = 0xFFDDD6C8;

	private BuiltinApps() {
	}

	static PhoneData data() {
		var p = Minecraft.getInstance().player;
		return p == null ? null : p.getAttached(PhoneFeature.PHONE);
	}

	static void register() {
		PhoneApps.register(new Messages());
		PhoneApps.register(new Contacts());
		PhoneApps.register(new WalletApp());
		PhoneApps.register(new MapApp());
		PhoneApps.register(new GuideApp());
		PhoneApps.register(new News());
	}

	/**
	 * A wrapped text; with the Sicilian language the Italian shows on hover and, when the IT chip is on, under the
	 * Sicilian in grey. @return the height drawn
	 */
	static int wrap(GuiGraphicsExtractor g, Font font, Component text, int x, int y, int w, int color) {
		return Talianu.wrap(g, font, text, x, y, w, color, GREY);
	}

	/** Something on the left of a line and something short on its right; what is on the left goes on below when there is no room for both. How tall it is. */
	static int coppia(GuiGraphicsExtractor g, Font font, Component left, int ink, Component right, int tint, int x, int y, int w) {
		Talianu.text(g, font, right, x + w - font.width(right), y, tint, false);
		int tall = 0;
		for (var line : font.split(left, Math.max(40, w - font.width(right) - 5))) {
			g.text(font, line, x, y + tall, ink, false);
			tall += 10;
		}
		Talianu.hover(g, font, left, x, y, w - font.width(right) - 5, Math.max(10, tall));
		return Math.max(10, tall);
	}

	static final class Messages implements PhoneApps.App {
		/** Clickable areas: the "write" button and the rows of messages from players (to reply). */
		private record Row(int y0, int y1, String key, String name) {
		}

		private final java.util.List<Row> rows = new java.util.ArrayList<>();

		public String id() { return "messaggi"; }
		public Component name() { return Component.translatable("trapani_mafia.phone.app.messages"); }
		public int color() { return 0xFF2E9E5B; }
		public String glyph() { return "SMS"; }
		public int order() { return 10; }

		@Override
		public int badge() {
			PhoneData d = data();
			return d == null ? 0 : (int) d.unread();
		}

		@Override
		public void onOpen() {
			PhoneData d = data();
			if (d != null && d.unread() > 0 && ClientPlayNetworking.canSend(PhoneFeature.Action.TYPE)) {
				ClientPlayNetworking.send(new PhoneFeature.Action("read"));
			}
		}

		@Override
		public boolean click(double x, double y) {
			for (Row r : java.util.List.copyOf(rows)) {
				if (y >= r.y0 && y < r.y1) {
					String to = r.key == null ? null : r.key.substring("player:".length());
					Minecraft mc = Minecraft.getInstance();
					mc.gui.setScreen(new ComposeScreen(mc.gui.screen(), to, r.name));
					return true;
				}
			}
			return false;
		}

		@Override
		public int render(GuiGraphicsExtractor g, Font font, int x, int y, int w, int h, int scroll) {
			rows.clear();
			int origin = y;
			// write to another player
			g.fill(x, y, x + w, y + 14, 0xFF2E9E5B);
			g.centeredText(font, Component.translatable("trapani_mafia.phone.sms.write"), x + w / 2, y + 3, 0xFFFFFFFF);
			Talianu.hover(g, font, Component.translatable("trapani_mafia.phone.sms.write"), x, y, w, 14);
			rows.add(new Row(0, 14, null, null));
			y += 18;
			PhoneData d = data();
			if (d == null || d.messages().isEmpty()) {
				Talianu.text(g, font, Component.translatable("trapani_mafia.phone.no_messages"), x, y, GREY, false);
				return y + 20 - origin;
			}
			int start = origin;
			boolean english = Minecraft.getInstance().getLanguageManager().getSelected().startsWith("en");
			for (int i = d.messages().size() - 1; i >= 0; i--) {
				PhoneData.Message m = d.messages().get(i);
				int rowTop = y;
				y += coppia(g, font, Component.literal(m.sender()).withStyle(ChatFormatting.BOLD), m.read() ? INK : 0xFF1B7F45, Component.translatable("trapani_mafia.phone.when", m.day() + 1, m.hour()), GREY, x, y, w) + 1;
				y += wrap(g, font, Component.literal(m.text()), x, y, w, INK);
				if (!m.subtitle().isEmpty() && !english && !m.subtitle().equals(m.text())) {
					y += wrap(g, font, Component.literal(m.subtitle()).withStyle(ChatFormatting.ITALIC), x, y, w, GREY);
				}
				if (m.senderKey().startsWith("player:")) {
					// messages from players: touch to reply
					String name = m.sender().startsWith("\u2192 ") ? m.sender().substring(2) : m.sender();
					rows.add(new Row(rowTop - origin, y - origin, m.senderKey(), name));
					Talianu.text(g, font, Component.translatable("trapani_mafia.phone.sms.reply"), x + w - font.width(Component.translatable("trapani_mafia.phone.sms.reply")), y, 0xFF2E9E5B, false);
					y += 10;
				}
				g.fill(x, y + 3, x + w, y + 4, LINE);
				y += 8;
			}
			return y - start;
		}
	}

	static final class Contacts implements PhoneApps.App {
		public String id() { return "contatti"; }
		public Component name() { return Component.translatable("trapani_mafia.phone.app.contacts"); }
		public int color() { return 0xFF3D7BD9; }
		public String glyph() { return "Rub"; }
		public int order() { return 20; }

		private record Row(int y0, int y1, PhoneData.Contact contact) {
		}

		private final java.util.List<Row> rows = new java.util.ArrayList<>();

		/** Touching a contact calls them. */
		@Override
		public boolean click(double x, double y) {
			for (Row r : java.util.List.copyOf(rows)) {
				if (y >= r.y0 && y < r.y1) {
					call(r.contact);
					return true;
				}
			}
			return false;
		}

		static void call(PhoneData.Contact c) {
			if (c.residentId().startsWith("player:")) {
				// another player: the messages, not a call
				Minecraft mc = Minecraft.getInstance();
				mc.gui.setScreen(new ComposeScreen(mc.gui.screen(), c.residentId().substring("player:".length()), c.name()));
				return;
			}
			if (ClientPlayNetworking.canSend(PhoneFeature.Call.TYPE)) {
				Minecraft mc = Minecraft.getInstance();
				mc.gui.setScreen(new CallScreen(mc.gui.screen(), c.name()));
				ClientPlayNetworking.send(new PhoneFeature.Call(c.residentId()));
			}
		}

		@Override
		public int render(GuiGraphicsExtractor g, Font font, int x, int y, int w, int h, int scroll) {
			rows.clear();
			PhoneData d = data();
			if (d == null || d.contacts().isEmpty()) {
				return wrap(g, font, Component.translatable("trapani_mafia.phone.no_contacts"), x, y, w, GREY);
			}
			int start = y;
			Component callLabel = Component.translatable("trapani_mafia.phone.call.button");
			for (PhoneData.Contact c : d.contacts()) {
				int top = y;
				y += coppia(g, font, Component.literal(c.name()), INK, callLabel, 0xFF2E9E5B, x, y, w);
				// the numbers everybody knows are their own number: 112, 118, 1515
				Component job = Component.translatable(c.professionKey());
				String known = c.name().replaceFirst("^(\\d{3,5}) · .*$", "$1");
				y += coppia(g, font, job.getString().equals(c.name()) ? Component.empty() : job, GREY, Component.literal(known.equals(c.name()) ? c.number() : known), GREY, x, y, w);
				g.fill(x, y + 2, x + w, y + 3, LINE);
				y += 6;
				rows.add(new Row(top - start, y - 2 - start, c));
			}
			return y - start;
		}
	}

	static final class WalletApp implements PhoneApps.App {
		public String id() { return "portafoglio"; }
		public Component name() { return Component.translatable("trapani_mafia.phone.app.wallet"); }
		public int color() { return 0xFFC28B2C; }
		public String glyph() { return "€"; }
		public int order() { return 30; }

		@Override
		public int render(GuiGraphicsExtractor g, Font font, int x, int y, int w, int h, int scroll) {
			var p = Minecraft.getInstance().player;
			Wallet wallet = p == null ? null : p.getAttached(EconomyFeature.WALLET);
			if (wallet == null) {
				return 0;
			}
			int start = y;
			Talianu.text(g, font, Component.translatable("trapani_mafia.phone.cash"), x, y, GREY, false);
			g.text(font, Money.format(wallet.cash()), x + w - font.width(Money.format(wallet.cash())), y, INK, false);
			y += 12;
			Talianu.text(g, font, Component.translatable("trapani_mafia.phone.bank"), x, y, GREY, false);
			g.text(font, Money.format(wallet.bank()), x + w - font.width(Money.format(wallet.bank())), y, INK, false);
			y += 16;
			g.fill(x, y - 3, x + w, y - 2, LINE);
			List<Wallet.Transaction> l = wallet.ledger();
			for (int i = l.size() - 1; i >= 0 && i >= l.size() - 30; i--) {
				Wallet.Transaction t = l.get(i);
				String amount = (t.amount() >= 0 ? "+" : "") + Money.format(t.amount());
				y += coppia(g, font, Component.translatable(t.reason()), INK, Component.literal(amount), t.amount() >= 0 ? 0xFF2E9E5B : 0xFFD0453A, x, y, w) - 10;
				if (!t.counterparty().isEmpty()) {
					// a counterparty may be a key, translated for whoever reads (phase 17)
					String who = t.counterparty().startsWith("trapani_mafia.") ? Component.translatable(t.counterparty()).getString() : t.counterparty();
					g.text(font, it.trapanimafia.client.Corto.di(font, who, w), x, y + 10, GREY, false);
					y += 10;
				}
				y += 14;
			}
			return y - start;
		}
	}

	static final class News implements PhoneApps.App {
		public String id() { return "notizie"; }
		public Component name() { return Component.translatable("trapani_mafia.phone.app.news"); }
		public int color() { return 0xFFB23A48; }
		public String glyph() { return "GF"; }
		public int order() { return 50; }

		@Override
		public int render(GuiGraphicsExtractor g, Font font, int x, int y, int w, int h, int scroll) {
			PhoneData d = data();
			int start = y;
			// a fictional masthead (Drepanon, the Greek name of Trapani, means sickle); short form on narrow screens
			Component masthead = Component.literal("Gazzetta della Falce").withStyle(ChatFormatting.BOLD);
			if (font.width(masthead) > w) {
				masthead = Component.literal("La Falce").withStyle(ChatFormatting.BOLD);
			}
			g.text(font, masthead, x, y, 0xFFB23A48, false);
			y += 14;
			if (d != null) {
				for (String key : d.news()) {
					y += photograph(g, NewsDesk.photo(key), x, y, w);
					y += wrap(g, font, headline(key), x, y, w, INK);
					g.fill(x, y + 3, x + w, y + 4, LINE);
					y += 8;
				}
			}
			return y - start;
		}
	}

	/** Draws a photograph of the Gazzetta as wide as asked, with its border. @return the height it takes, 0 when there is none */
	public static int photograph(GuiGraphicsExtractor g, String name, int x, int y, int w) {
		if (name == null) {
			return 0;
		}
		int h = w * 9 / 16;
		g.fill(x, y, x + w, y + h, INK);
		g.blit(net.minecraft.client.gui.GuiPipeline.TEXTURED, it.trapanimafia.core.TrapaniIds.id("textures/gui/gazzetta/" + name + ".png"), x + 1, y + 1, 0f, 0f, w - 2, h - 2, 160, 90, 160, 90, 0xFFFFFFFF);
		return h + 4;
	}

	/**
	 * A headline of the Gazzetta: a translation key, optionally followed by "|"-separated arguments, each a translation
	 * key or, after "=", literal text (the news of the province: "key|group|network"). The photograph after "#" is left out.
	 */
	public static Component headline(String news) {
		String[] parts = NewsDesk.words(news).split("\\|");
		Object[] args = new Object[parts.length - 1];
		for (int i = 1; i < parts.length; i++) {
			args[i - 1] = parts[i].startsWith("=") ? Component.literal(parts[i].substring(1)) : Component.translatable(parts[i]);
		}
		return Component.translatable(parts[0], args);
	}
}
