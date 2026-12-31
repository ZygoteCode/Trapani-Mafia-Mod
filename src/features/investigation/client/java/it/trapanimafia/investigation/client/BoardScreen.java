package it.trapanimafia.investigation.client;

import it.trapanimafia.client.Talianu;
import it.trapanimafia.factions.Faction;
import it.trapanimafia.factions.FactionsFeature;
import it.trapanimafia.investigation.InvestigationCase;
import it.trapanimafia.investigation.InvestigationCase.Lead;
import it.trapanimafia.investigation.InvestigationCase.Suspect;
import it.trapanimafia.investigation.InvestigationFeature;
import it.trapanimafia.investigation.InvestigationService;
import it.trapanimafia.investigation.NetworkCaseGenerator;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

/**
 * The investigation board. An ordinary case: the three suspects as pinned cards, the leads found so far (and those
 * still missing), and the accusation; cards that contradict a lead are marked as excluded. A case on a network of
 * the province: the seven groups in a ring, a red thread for every link found (to the organisation of Trapani in the
 * middle, when a lead points there), the groups ruled out greyed; the player clicks the cards of the members and
 * sends the informativa (or publishes the inquiry).
 */
public final class BoardScreen extends Screen {
	private static final int PANEL_W = 470;
	private static final int CARD_W = 146;
	private static final int CARD_H = 92;
	private static final int CORK = 0xFF8A6A45;
	private static final int PAPER = 0xFFF3EBD9;
	private static final int INK = 0xFF262019;
	private static final int MUTED = 0xFF7A6E5E;
	private static final int THREAD = 0xFFB0302A;
	/** The network board: card size, the ring, the rows of the leads. */
	private static final int NET_W = 118, NET_H = 34, RING_X = 170, RING_Y = 58, ROW = 20;

	private InvestigationCase current;
	private int left, top, panelH;
	/** Network cases: the indexes of the cards marked as members. */
	private final Set<Integer> selected = new TreeSet<>();
	private Button send;

	public BoardScreen() {
		super(Component.translatable("trapani_mafia.case.board.title"));
	}

	public InvestigationCase current() {
		return current;
	}

	static InvestigationCase active() {
		var p = Minecraft.getInstance().player;
		var d = p == null ? null : p.getAttached(InvestigationFeature.INVESTIGATION);
		return d == null ? null : d.current().orElse(null);
	}

	/** The phases of the investigation, a strip under the title: the ones done in thread red, the one under way brighter; the names on the mouse. */
	private void phases(GuiGraphicsExtractor g) {
		int phase = current.phase(), n = InvestigationCase.PHASES.size();
		int x0 = left + 8, w = (PANEL_W - 16 - (n - 1) * 2) / n, y = top + 29;
		for (int i = 0; i < n; i++) {
			int x = x0 + i * (w + 2);
			g.fill(x, y, x + w, y + 3, i < phase ? THREAD : i == phase ? 0xFFE0B040 : 0xFF8A8070);
			int mx = g.mouseX(), my = g.mouseY();
			if (mx >= x && mx < x + w && my >= y - 1 && my < y + 4) {
				g.setTooltipForNextFrame(font, Component.translatable("trapani_mafia.case.fase", i + 1, n,
						Component.translatable("trapani_mafia.case.fase." + InvestigationCase.PHASES.get(i))), mx, my);
			}
		}
	}

	private boolean network() {
		return current != null && NetworkCaseGenerator.KIND.equals(current.kind());
	}

	@Override
	protected void init() {
		current = active();
		if (network()) {
			initNetwork();
			return;
		}
		int leadsH = current == null ? 20 : current.leads().size() * 22 + 16;
		panelH = 34 + CARD_H + 30 + leadsH + 10;
		left = (width - PANEL_W) / 2;
		top = Math.max(6, (height - panelH) / 2);
		if (current == null) {
			return;
		}
		boolean canAccuse = InvestigationCase.OPEN.equals(current.status()) && current.found() >= 3;
		List<Suspect> suspects = current.suspects();
		for (int i = 0; i < suspects.size(); i++) {
			Suspect s = suspects.get(i);
			int x = left + 10 + i * (CARD_W + 8);
			int y = top + 34 + CARD_H + 4;
			Button b = Talianu.tip(Button.builder(Component.translatable("trapani_mafia.case.board.accuse"), btn -> accuse(s.id()))
					.bounds(x, y, CARD_W, 20).build());
			b.active = canAccuse;
			addRenderableWidget(b);
		}
	}

	private void accuse(String suspectId) {
		if (current != null && ClientPlayNetworking.canSend(InvestigationFeature.Accuse.TYPE)) {
			ClientPlayNetworking.send(new InvestigationFeature.Accuse(current.id(), suspectId));
			onClose();
		}
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g) {
		g.fill(left - 2, top - 2, left + PANEL_W + 2, top + panelH + 2, 0xFF3B2A1A);
		g.fill(left, top, left + PANEL_W, top + panelH, CORK);
		if (current == null) {
			g.centeredText(font, Component.translatable("trapani_mafia.case.board.empty"), left + PANEL_W / 2, top + 14, PAPER);
			Talianu.hover(g, font, Component.translatable("trapani_mafia.case.board.empty"), left, top + 10, PANEL_W, 14);
			super.extractRenderState(g);
			return;
		}
		if (network()) {
			renderNetwork(g);
			super.extractRenderState(g);
			return;
		}
		Component title = InvestigationService.title(current);
		g.fill(left + 8, top + 6, left + PANEL_W - 8, top + 28, PAPER);
		Component bold = title.copy().withStyle(ChatFormatting.BOLD);
		g.text(font, bold, left + (PANEL_W - font.width(bold)) / 2, top + 9, INK, false); // ink on paper has no shadow
		Component status = Component.translatable("trapani_mafia.case.board.status." + current.status(), current.victimName(),
				current.found(), current.leads().size());
		g.centeredText(font, status, left + PANEL_W / 2, top + 19, MUTED);
		Talianu.hover(g, font, status, left + 8, top + 18, PANEL_W - 16, 10);
		phases(g);

		List<Suspect> compatible = current.compatible();
		List<Suspect> suspects = current.suspects();
		for (int i = 0; i < suspects.size(); i++) {
			Suspect s = suspects.get(i);
			int x = left + 10 + i * (CARD_W + 8);
			int y = top + 34;
			boolean excluded = !compatible.contains(s);
			g.fill(x, y, x + CARD_W, y + CARD_H, excluded ? 0xFFC9BFAF : PAPER);
			g.fill(x + CARD_W / 2 - 3, y - 2, x + CARD_W / 2 + 3, y + 4, THREAD);
			int ty = y + 6;
			ty = line(g, Component.literal(s.name()).withStyle(ChatFormatting.BOLD), x + 5, ty, CARD_W - 10) + 1;
			Talianu.text(g, font, Component.translatable(s.female() ? "trapani_mafia.case.board.age_f" : "trapani_mafia.case.board.age_m", s.age()),
					x + 5, ty, INK, false);
			ty += 10;
			Talianu.text(g, font, Component.translatable(s.professionKey()), x + 5, ty, INK, false);
			ty += 10;
			ty = line(g, Component.translatable("trapani_mafia.case.board.home", s.homeStreet()), x + 5, ty, CARD_W - 10);
			g.text(font, Component.translatable("trapani_mafia.case.board.initials", s.initials()), x + 5, ty, INK, false);
			ty += 10;
			line(g, Component.translatable("trapani_mafia.case.board.bar", s.barStreet()), x + 5, ty, CARD_W - 10);
			if (excluded) {
				stamp(g, Component.translatable("trapani_mafia.case.board.excluded"), x + CARD_W - 4, y + CARD_H - 15);
			}
		}

		int y = top + 34 + CARD_H + 30;
		Talianu.text(g, font, Component.translatable("trapani_mafia.case.board.leads").withStyle(ChatFormatting.BOLD), left + 10, y, PAPER, false);
		if (InvestigationCase.OPEN.equals(current.status()) && current.found() < 3) {
			Component more = Component.translatable("trapani_mafia.case.board.need_more");
			Talianu.text(g, font, more, left + PANEL_W - 10 - font.width(more), y, 0xFFFFE08A, false);
		}
		y += 12;
		for (Lead l : current.leads()) {
			g.fill(left + 10, y, left + PANEL_W - 10, y + 19, l.found() ? PAPER : 0xFFD8CDB8);
			List<FormattedCharSequence> parts = font.split(leadText(l), PANEL_W - 30);
			g.text(font, parts.getFirst(), left + 15, y + 6, l.found() ? INK : MUTED, false);
			// the row shows the first line: with the Sicilian language the whole lead in Italian shows on hover
			Talianu.hover(g, font, leadText(l), left + 10, y, PANEL_W - 20, 19);
			y += 22;
		}
		super.extractRenderState(g);
	}

	private Component leadText(Lead l) {
		if (l.found()) {
			Component what = InvestigationService.describe(l, current.kind());
			return Lead.WITNESS.equals(l.type()) ? Component.translatable("trapani_mafia.case.board.lead_witness", l.witnessName(), what)
					: Component.translatable("trapani_mafia.case.board.lead_clue", what);
		}
		if (Lead.WITNESS.equals(l.type())) {
			return Component.translatable("trapani_mafia.case.board.todo_witness", l.witnessName());
		}
		for (String source : new String[]{NetworkCaseGenerator.RECORDS, NetworkCaseGenerator.REGISTER, NetworkCaseGenerator.COMPANIES}) {
			if (network() && l.id().startsWith(source)) {
				return Component.translatable("trapani_mafia.case.board.todo." + source);
			}
		}
		return Component.translatable("trapani_mafia.case.board.todo_clue");
	}

	private int line(GuiGraphicsExtractor g, Component text, int x, int y, int w) {
		List<FormattedCharSequence> parts = font.split(text, w);
		g.text(font, parts.getFirst(), x, y, INK, false);
		return y + 10;
	}

	/** A red rubber stamp whose right edge is at {@code right}. */
	private void stamp(GuiGraphicsExtractor g, Component text, int right, int y) {
		Component t = text.copy().withStyle(ChatFormatting.BOLD);
		int sw = font.width(t) + 6;
		g.fill(right - sw, y, right, y + 12, THREAD);
		g.text(font, t, right - sw + 3, y + 2, PAPER, false);
	}

	// ------------------------------------------------------------------ the network of the province

	private void initNetwork() {
		panelH = 32 + 2 * RING_Y + NET_H + 8 + 12 + current.leads().size() * ROW + 30;
		left = (width - PANEL_W) / 2;
		top = Math.max(4, (height - panelH) / 2);
		boolean press = "giornalista".equals(role());
		send = Talianu.tip(Button.builder(Component.translatable(press ? "trapani_mafia.case.board.network.publish" : "trapani_mafia.case.board.network.send"),
				btn -> sendNetwork()).bounds(left + PANEL_W / 2 - 110, top + panelH - 26, 220, 20).build());
		addRenderableWidget(send);
		updateSend();
	}

	private static String role() {
		var p = Minecraft.getInstance().player;
		var profile = p == null ? null : p.getAttached(FactionsFeature.PROFILE);
		return profile == null ? "" : profile.role();
	}

	private void updateSend() {
		if (send != null) {
			send.active = current != null && InvestigationCase.OPEN.equals(current.status()) && current.found() >= 3 && selected.size() >= 2;
		}
	}

	/** Marks or unmarks a card as a member of the network. */
	public void toggle(int index) {
		if (current == null || index < 0 || index >= current.suspects().size() || !InvestigationCase.OPEN.equals(current.status())) {
			return;
		}
		if (!selected.remove(index)) {
			selected.add(index);
		}
		updateSend();
	}

	/** The cards marked as members, as the server expects them ("0,2,5"). */
	public String selection() {
		List<String> out = new ArrayList<>();
		for (int i : selected) {
			out.add(Integer.toString(i));
		}
		return String.join(",", out);
	}

	private void sendNetwork() {
		if (current != null && selected.size() >= 2 && ClientPlayNetworking.canSend(InvestigationFeature.Accuse.TYPE)) {
			ClientPlayNetworking.send(new InvestigationFeature.Accuse(current.id(), selection()));
			onClose();
		}
	}

	private int ringX() {
		return left + PANEL_W / 2;
	}

	private int ringY() {
		return top + 32 + NET_H / 2 + RING_Y;
	}

	/** The top-left corner of card {@code i} of {@code n}, clockwise from the top. */
	private int[] cardAt(int i, int n) {
		double a = -Math.PI / 2 + i * 2 * Math.PI / n;
		int cx = ringX() + (int) Math.round(RING_X * Math.cos(a)), cy = ringY() + (int) Math.round(RING_Y * Math.sin(a));
		return new int[]{cx - NET_W / 2, cy - NET_H / 2};
	}

	private int indexOf(String id) {
		for (int i = 0; i < current.suspects().size(); i++) {
			if (current.suspects().get(i).id().equals(id)) {
				return i;
			}
		}
		return -1;
	}

	private void renderNetwork(GuiGraphicsExtractor g) {
		List<Suspect> cards = current.suspects();
		int n = cards.size();
		g.fill(left + 8, top + 4, left + PANEL_W - 8, top + 26, PAPER);
		Component bold = InvestigationService.title(current).copy().withStyle(ChatFormatting.BOLD);
		g.text(font, bold, left + (PANEL_W - font.width(bold)) / 2, top + 7, INK, false);
		Component networkStatus = Component.translatable("trapani_mafia.case.board.network.status." + current.status(), current.found(),
				current.leads().size(), selected.size());
		g.centeredText(font, networkStatus, left + PANEL_W / 2, top + 17, MUTED);
		Talianu.hover(g, font, networkStatus, left + 8, top + 16, PANEL_W - 16, 10);

		// the threads: two members linked, or a member and the organisation of Trapani in the middle
		String partner = null;
		for (Lead l : current.leads()) {
			if (!l.found()) {
				continue;
			}
			String[] said = NetworkCaseGenerator.statement(l);
			int a = indexOf(said[1]);
			if (a < 0) {
				continue;
			}
			int[] pa = cardAt(a, n);
			if (NetworkCaseGenerator.LINK.equals(said[0])) {
				int b = indexOf(said[2]);
				if (b >= 0) {
					int[] pb = cardAt(b, n);
					thread(g, pa[0] + NET_W / 2, pa[1] + NET_H / 2, pb[0] + NET_W / 2, pb[1] + NET_H / 2);
				}
			} else if (NetworkCaseGenerator.PARTNER.equals(said[0]) && said[2].startsWith("f:")) {
				partner = said[2].substring(2);
				thread(g, pa[0] + NET_W / 2, pa[1] + NET_H / 2, ringX(), ringY());
			}
		}
		if (partner != null) {
			Faction f = Faction.byId(partner);
			int w = 108, h = 24;
			g.fill(ringX() - w / 2 - 1, ringY() - h / 2 - 1, ringX() + w / 2 + 1, ringY() + h / 2 + 1, f == null ? INK : f.color());
			g.fill(ringX() - w / 2, ringY() - h / 2, ringX() + w / 2, ringY() + h / 2, PAPER);
			List<FormattedCharSequence> parts = font.split(Component.translatable("trapani_mafia.case.board.network.trapani",
					f == null ? Component.literal(partner) : Component.translatable(f.shortKey())), w - 6);
			for (int k = 0; k < Math.min(2, parts.size()); k++) {
				g.text(font, parts.get(k), ringX() - w / 2 + 3, ringY() - h / 2 + 3 + k * 10, INK, false);
			}
		}

		Set<String> out = NetworkCaseGenerator.ruledOut(current);
		for (int i = 0; i < n; i++) {
			Suspect s = cards.get(i);
			int[] p = cardAt(i, n);
			boolean marked = selected.contains(i), ruledOut = out.contains(s.id());
			if (marked) {
				g.fill(p[0] - 2, p[1] - 2, p[0] + NET_W + 2, p[1] + NET_H + 2, 0xFFE8B730);
			}
			g.fill(p[0], p[1], p[0] + NET_W, p[1] + NET_H, ruledOut ? 0xFFC9BFAF : PAPER);
			g.fill(p[0] + NET_W / 2 - 3, p[1] - 2, p[0] + NET_W / 2 + 3, p[1] + 3, THREAD);
			String name = Component.translatable(s.name()).getString();
			name = name.isEmpty() ? name : Character.toUpperCase(name.charAt(0)) + name.substring(1);
			List<FormattedCharSequence> parts = font.split(Component.literal(name).withStyle(ChatFormatting.BOLD), NET_W - 8);
			for (int k = 0; k < Math.min(2, parts.size()); k++) {
				g.text(font, parts.get(k), p[0] + 4, p[1] + 3 + k * 9, INK, false);
			}
			Component mark = ruledOut ? Component.translatable("trapani_mafia.case.board.network.out")
					: marked ? Component.translatable("trapani_mafia.case.board.network.in") : null;
			// the zone leaves room for the stamp, so that the two never overlap; next to a stamp it shows only if it
			// fits whole (cut at the first word it read "la" or "il", which says nothing)
			int room = mark == null ? NET_W - 8 : NET_W - 14 - font.width(mark.copy().withStyle(ChatFormatting.BOLD));
			Component zone = Component.translatable(s.homeStreet());
			if (font.width(zone) <= room) {
				g.text(font, zone, p[0] + 4, p[1] + NET_H - 11, MUTED, false);
			} else if (mark == null) {
				g.text(font, font.split(zone, room).getFirst(), p[0] + 4, p[1] + NET_H - 11, MUTED, false);
			}
			if (mark != null) {
				stamp(g, mark, p[0] + NET_W - 2, p[1] + NET_H - 13);
			}
		}

		int y = ringY() + RING_Y + NET_H / 2 + 8;
		Talianu.text(g, font, Component.translatable("trapani_mafia.case.board.leads").withStyle(ChatFormatting.BOLD), left + 10, y, PAPER, false);
		Component hint = Component.translatable(InvestigationCase.OPEN.equals(current.status()) && current.found() < 3
				? "trapani_mafia.case.board.need_more" : "trapani_mafia.case.board.network.hint");
		Talianu.text(g, font, hint, left + PANEL_W - 10 - font.width(hint), y, 0xFFFFE08A, false);
		y += 12;
		for (Lead l : current.leads()) {
			g.fill(left + 10, y, left + PANEL_W - 10, y + ROW - 1, l.found() ? PAPER : 0xFFD8CDB8);
			// two lines: what a lead says about the groups is long
			List<FormattedCharSequence> parts = font.split(leadText(l), PANEL_W - 30);
			int top = parts.size() > 1 ? y + 1 : y + 5;
			for (int k = 0; k < Math.min(2, parts.size()); k++) {
				g.text(font, parts.get(k), left + 15, top + k * 9, l.found() ? INK : MUTED, false);
			}
			Talianu.hover(g, font, leadText(l), left + 10, y, PANEL_W - 20, ROW - 1);
			y += ROW;
		}
	}

	/** A red thread pinned from (x0, y0) to (x1, y1). */
	private static void thread(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1) {
		int steps = Math.max(Math.abs(x1 - x0), Math.abs(y1 - y0));
		for (int k = 0; k <= steps; k++) {
			int x = x0 + (x1 - x0) * k / Math.max(1, steps), y = y0 + (y1 - y0) * k / Math.max(1, steps);
			g.fill(x, y, x + 2, y + 2, THREAD);
		}
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (network()) {
			double mx = event.x(), my = event.y();
			int n = current.suspects().size();
			for (int i = 0; i < n; i++) {
				int[] p = cardAt(i, n);
				if (mx >= p[0] && mx < p[0] + NET_W && my >= p[1] && my < p[1] + NET_H) {
					toggle(i);
					return true;
				}
			}
		}
		return super.mouseClicked(event, doubleClick);
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor g) {
		g.fill(0, 0, width, height, 0x99000000);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
