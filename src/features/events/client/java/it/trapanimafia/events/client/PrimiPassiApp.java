package it.trapanimafia.events.client;

import it.trapanimafia.client.Talianu;
import it.trapanimafia.events.EventsFeature;
import it.trapanimafia.events.PrimiPassi;
import it.trapanimafia.phone.client.PhoneApps;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

import java.util.List;

/** The phone app of the first steps: the six things, ticked off when they are done. */
final class PrimiPassiApp implements PhoneApps.App {
	public String id() { return "primi_passi"; }
	public Component name() { return Component.translatable("trapani_mafia.phone.app.primi_passi"); }
	public int color() { return 0xFF4E8F5A; }
	public String glyph() { return "1·2"; }
	public int order() { return 5; }

	private static List<String> done() {
		var p = Minecraft.getInstance().player;
		List<String> d = p == null ? null : p.getAttached(EventsFeature.PRIMI_PASSI);
		return d == null ? List.of() : d;
	}

	@Override
	public int badge() {
		return PrimiPassi.Passo.values().length - done().size();
	}

	@Override
	public int render(GuiGraphicsExtractor g, Font font, int x, int y, int w, int h, int scroll) {
		int start = y;
		List<String> done = done();
		Component intro = Component.translatable("trapani_mafia.primi_passi.intro").withStyle(ChatFormatting.ITALIC);
		for (var line : font.split(intro, w)) {
			g.text(font, line, x, y, 0xFF4A5260, false);
			y += 10;
		}
		y += 4;
		for (PrimiPassi.Passo s : PrimiPassi.Passo.values()) {
			boolean ok = done.contains(s.id());
			Component label = Component.translatable("trapani_mafia.primi_passi." + s.id());
			g.text(font, ok ? "✔" : "○", x, y, ok ? 0xFF2E9E5B : 0xFF8A8F98, false);
			int top = y;
			for (var line : font.split(ok ? label.copy().withStyle(ChatFormatting.STRIKETHROUGH) : label, w - 12)) {
				g.text(font, line, x + 12, y, ok ? 0xFF8A8F98 : 0xFF20242B, false);
				y += 10;
			}
			Talianu.hover(g, font, label, x + 12, top, w - 12, y - top);
			y += 4;
		}
		return y - start;
	}
}
