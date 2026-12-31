package it.trapanimafia.usi.client;

import it.trapanimafia.client.Talianu;
import it.trapanimafia.economy.EconomyFeature.Merce;
import it.trapanimafia.economy.Money;
import it.trapanimafia.economy.shop.Vestiti;
import it.trapanimafia.usi.Prova;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** The fitting room (phase 22 [CO-19]): oneself before the mirror with what one is trying on, turned by dragging; beside it what the shop has, a click to try, another to take off, a button to pay. */
public final class CamerinoScreen extends Screen {
	private static final int W = 300, H = 206, MIRROR = 104, ROW = 20, INK = 0xFF2C2A30, GREY = 0xFF6F6A60, RED = 0xFFB5322A;
	private Prova view;
	private final Map<EquipmentSlot, Merce> addosso = new EnumMap<>(EquipmentSlot.class);
	private int left, top, scroll;
	private float turn = 24;
	private Merce ultimo;

	public CamerinoScreen(Prova view) {
		super(Component.translatable("trapani_mafia.camerino.titolo"));
		this.view = view;
	}

	/** After something has been paid: what is left, the rest as it was. */
	void aggiorna(Prova now) {
		view = now;
		addosso.clear();
		ultimo = null;
	}

	@Override
	protected void init() {
		left = (width - W) / 2;
		top = Math.max(2, (height - H) / 2);
	}

	static ItemStack stack(Merce m) {
		return new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse(m.item())));
	}

	private static EquipmentSlot dove(Merce m) {
		return Vestiti.CAPI.get(m.item().substring(m.item().indexOf(':') + 1)).dove();
	}

	private int righe() {
		return (H - 44) / ROW;
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g) {
		// the room: the panel, the mirror with its frame, the curtain at its side
		g.fill(left, top, left + W, top + H, 0xFFE9E0CC);
		g.fill(left, top, left + W, top + 2, 0xFFB89B62);
		g.fill(left, top + H - 2, left + W, top + H, 0xFFB89B62);
		int x0 = left + 12, y0 = top + 12, x1 = x0 + MIRROR, y1 = top + H - 12;
		g.fill(x0 - 4, y0 - 4, x1 + 4, y1 + 4, 0xFF6E4A2C);
		g.fillGradient(x0, y0, x1, y1, 0xFFC9D8DE, 0xFF93A7B0);
		for (int k = 0; k < 4; k++) {
			g.fill(x1 - 8 + k * 3, y0, x1 - 6 + k * 3, y1, k % 2 == 0 ? 0xFF8E2F3C : 0xFF6F2330);
		}
		figura(g, x0, y0, x1 - 8, y1);

		int x = x1 + 16, w = left + W - 10 - x, y = top + 10;
		Talianu.text(g, font, title.copy().withStyle(ChatFormatting.BOLD), x, y, INK, false);
		y += 14;
		List<Merce> all = view.capi();
		scroll = Math.clamp(scroll, 0, Math.max(0, all.size() - righe()));
		for (int k = scroll; k < Math.min(all.size(), scroll + righe()); k++) {
			Merce m = all.get(k);
			boolean on = m.equals(addosso.get(dove(m))), over = g.mouseX() >= x && g.mouseX() < x + w && g.mouseY() >= y && g.mouseY() < y + ROW - 1;
			g.fill(x, y, x + w, y + ROW - 1, on ? 0xFFF6D98A : over ? 0xFFF5EEDD : 0xFFDDD2BA);
			g.item(stack(m), x + 1, y + 1);
			g.text(font, it.trapanimafia.client.Corto.di(font, stack(m).getHoverName().getString(), w - 74), x + 20, y + 6, m.resto() > 0 ? INK : GREY, false);
			boolean sale = m.cents() < m.intero();
			String price = Money.format(m.cents());
			g.text(font, price, x + w - font.width(price) - 3, y + (sale ? 10 : 6), sale ? RED : INK, false);
			if (sale) {
				String was = Money.format(m.intero());
				int wx = x + w - font.width(was) - 3;
				g.text(font, was, wx, y + 1, GREY, false);
				g.fill(wx - 1, y + 5, x + w - 2, y + 6, GREY);
			}
			y += ROW;
		}
		int by = top + H - 24;
		if (ultimo != null) {
			boolean ok = ultimo.resto() > 0;
			g.fill(x, by, x + w, by + 14, ok ? 0xFF3D6B8C : 0xFF9A948A);
			g.centeredText(font, ok ? Component.translatable("trapani_mafia.camerino.prendi", Money.format(ultimo.cents())) : Component.translatable("trapani_mafia.camerino.finito"), x + w / 2, by + 3, 0xFFFFFFFF);
		} else {
			Talianu.text(g, font, Component.translatable("trapani_mafia.camerino.prova"), x, by + 3, GREY, false);
		}
		super.extractRenderState(g);
	}

	/** The player as they would look. */
	private void figura(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null) {
			return;
		}
		EntityRenderState state = mc.getEntityRenderDispatcher().extractEntity(mc.player, 1);
		state.lightCoords = 0xF000F0;
		state.shadowPieces.clear();
		state.outlineColor = 0;
		if (state instanceof HumanoidRenderState h) {
			h.bodyRot = 180 + turn;
			h.yRot = Math.clamp(turn * 0.2f, -20, 20);
			h.xRot = 0;
			for (Map.Entry<EquipmentSlot, Merce> e : addosso.entrySet()) {
				ItemStack s = stack(e.getValue());
				switch (e.getKey()) {
					case CHEST -> h.chestEquipment = s;
					case LEGS -> h.legsEquipment = s;
					case FEET -> h.feetEquipment = s;
					default -> {
					}
				}
			}
		}
		g.entity(state, 78, new Vector3f(0, state.boundingBoxHeight / 2 + 0.06f, 0), new Quaternionf().rotateZ((float) Math.PI), null, x0, y0, x1, y1);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean twice) {
		double mx = event.x(), my = event.y();
		if (mx < left || mx > left + W || my < top || my > top + H) {
			onClose();
			return true;
		}
		int x = left + 12 + MIRROR + 16, w = left + W - 10 - x, y = top + 24;
		if (mx >= x && mx < x + w) {
			if (my >= top + H - 24 && my < top + H - 10 && ultimo != null && ultimo.resto() > 0) {
				ClientPlayNetworking.send(new Prova.Prende(view.seller(), ultimo.item()));
				return true;
			}
			int k = scroll + (int) Math.floor((my - y) / ROW);
			if (my >= y && k >= scroll && k < Math.min(view.capi().size(), scroll + righe())) {
				Merce m = view.capi().get(k);
				if (m.equals(addosso.get(dove(m)))) {
					addosso.remove(dove(m));
					ultimo = null;
				} else {
					addosso.put(dove(m), m);
					ultimo = m;
				}
				return true;
			}
		}
		return super.mouseClicked(event, twice);
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
		turn += (float) dx * 1.6f;
		return true;
	}

	@Override
	public boolean mouseScrolled(double x, double y, double sideways, double up) {
		scroll -= (int) Math.signum(up);
		return true;
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		return Talianu.keyPressed(event) || super.keyPressed(event);
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor g) {
		g.fill(0, 0, width, height, 0x66000000);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
