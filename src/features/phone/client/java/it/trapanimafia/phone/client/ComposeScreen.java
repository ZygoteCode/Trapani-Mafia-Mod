package it.trapanimafia.phone.client;

import it.trapanimafia.client.Talianu;
import it.trapanimafia.phone.PhoneFeature;
import it.trapanimafia.phone.PhoneService;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.List;

/**
 * Writing a message to another player: the people reachable now (online) as buttons, a text field, send. Opened
 * from the Messages app of the phone, to which it goes back after sending.
 */
public final class ComposeScreen extends Screen {
	private static final int PANEL_W = 300, BG = 0xF01B1F26, FRAME = 0xFF3D4552, MUTED = 0xFF9AA4B2;
	private final Screen parent;
	private String to;
	private String toName = "";
	private EditBox text;
	private List<PhoneFeature.Entry> shown = List.of();
	private int left, top;

	public ComposeScreen(Screen parent, String presetTo, String presetName) {
		super(Component.translatable("trapani_mafia.phone.sms.title"));
		this.parent = parent;
		this.to = presetTo;
		this.toName = presetName == null ? "" : presetName;
	}

	@Override
	protected void init() {
		PhoneClient.requestDirectory();
		left = (width - PANEL_W) / 2;
		top = Math.max(10, height / 2 - 110);
		String typed = text == null ? "" : text.getValue();
		text = new EditBox(font, left + 12, top + 150, PANEL_W - 24, 20, Component.translatable("trapani_mafia.phone.sms.text"));
		text.setMaxLength(PhoneService.MAX_TEXT);
		text.setValue(typed);
		addRenderableWidget(text);
		shown = PhoneClient.directory();
		int i = 0;
		for (PhoneFeature.Entry e : shown.subList(0, Math.min(8, shown.size()))) {
			int col = i % 2, row = i / 2;
			addRenderableWidget(Button.builder(Component.literal((e.id().equals(to) ? "▶ " : "") + e.name()), b -> {
				to = e.id();
				toName = e.name();
				rebuildWidgets();
			}).bounds(left + 12 + col * ((PANEL_W - 30) / 2 + 6), top + 46 + row * 22, (PANEL_W - 30) / 2, 20).build());
			i++;
		}
		addRenderableWidget(Talianu.tip(Button.builder(Component.translatable("trapani_mafia.phone.sms.send"), b -> send())
				.bounds(left + PANEL_W - 112, top + 178, 100, 20).build()));
		addRenderableWidget(Talianu.tip(Button.builder(Component.translatable("trapani_mafia.phone.sms.cancel"), b -> onClose())
				.bounds(left + 12, top + 178, 100, 20).build()));
		setInitialFocus(text);
	}

	private void send() {
		if (to == null || text.getValue().isBlank() || !ClientPlayNetworking.canSend(PhoneFeature.Send.TYPE)) {
			return;
		}
		ClientPlayNetworking.send(new PhoneFeature.Send(to, text.getValue()));
		onClose();
	}

	@Override
	public void tick() {
		super.tick();
		// the phone book arrives from the server a moment after opening
		if (!PhoneClient.directory().equals(shown)) {
			rebuildWidgets();
		}
	}

	@Override
	public void onClose() {
		minecraft.gui.setScreen(parent);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g) {
		g.fill(left - 1, top - 1, left + PANEL_W + 1, top + 206, FRAME);
		g.fill(left, top, left + PANEL_W, top + 205, BG);
		g.text(font, title, left + 12, top + 10, 0xFFFFD27A, true);
		Component who = to == null ? Component.translatable("trapani_mafia.phone.sms.choose")
				: Component.translatable("trapani_mafia.phone.sms.to", toName);
		Talianu.text(g, font, who, left + 12, top + 28, MUTED, false);
		if (shown.isEmpty()) {
			Talianu.text(g, font, Component.translatable("trapani_mafia.phone.sms.nobody"), left + 12, top + 50, MUTED, false);
		}
		Talianu.text(g, font, Component.translatable("trapani_mafia.phone.sms.text"), left + 12, top + 138, MUTED, false);
		super.extractRenderState(g);
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor g) {
		g.fill(0, 0, width, height, 0x88000000);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
