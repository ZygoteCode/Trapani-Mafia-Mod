package it.trapanimafia.usi.client;

import it.trapanimafia.client.Talianu;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.usi.Lavagna;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.Style;

import java.util.ArrayList;
import java.util.List;

/** Writing on the blackboard of a school: the slate in its wooden frame, four lines in the hand of who writes them, the sponge. */
public final class LavagnaScreen extends Screen {
	private static final int W = 300, H = 150, SLATE = 0xFF20342C, WOOD = 0xFF8A5E34, WOOD_DARK = 0xFF5E3D1F, CHALK = 0xFFF1F2EA;
	private static final Style HAND = Style.EMPTY.withFont(new FontDescription.Resource(TrapaniIds.id("corsivo")));

	private final Lavagna.Gesso board;
	private final List<EditBox> lines = new ArrayList<>();
	private int left, top;

	public LavagnaScreen(Lavagna.Gesso board) {
		super(Component.translatable("trapani_mafia.lavagna.titolo"));
		this.board = board;
	}

	@Override
	protected void init() {
		left = (width - W) / 2;
		top = Math.max(8, height / 2 - H / 2 - 16);
		List<String> had = lines.isEmpty() ? board.righe() : lines.stream().map(EditBox::getValue).toList();
		lines.clear();
		for (int k = 0; k < Lavagna.RIGHE; k++) {
			EditBox line = new EditBox(font, left + 18, top + 18 + 31 * k, W - 36, 22, Component.translatable("trapani_mafia.lavagna.riga", k + 1));
			line.setMaxLength(Lavagna.LUNGA);
			line.setBordered(false);
			line.setTextColor(CHALK);
			line.addFormatter((text, at) -> Component.literal(text).withStyle(HAND).getVisualOrderText());
			line.setValue(k < had.size() ? had.get(k) : "");
			lines.add(line);
			addRenderableWidget(line);
		}
		addRenderableWidget(Talianu.tip(Button.builder(Component.translatable("trapani_mafia.lavagna.scrivi"), b -> send(lines.stream().map(EditBox::getValue).toList())).bounds(left + W - 100, top + H + 10, 100, 20).build()));
		addRenderableWidget(Talianu.tip(Button.builder(Component.translatable("trapani_mafia.lavagna.cancella"), b -> send(List.of())).bounds(left, top + H + 10, 100, 20).build()));
		setInitialFocus(lines.getFirst());
	}

	private void send(List<String> words) {
		if (ClientPlayNetworking.canSend(Lavagna.Gesso.TYPE)) {
			ClientPlayNetworking.send(new Lavagna.Gesso(board.pos(), words));
		}
		onClose();
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g) {
		g.fill(left - 8, top - 8, left + W + 8, top + H + 8, WOOD_DARK);
		g.fill(left - 6, top - 6, left + W + 6, top + H + 6, WOOD);
		g.fill(left, top, left + W, top + H, SLATE);
		for (int k = 0; k < Lavagna.RIGHE; k++) { // the ghost of what was written before
			g.fill(left + 14, top + 42 + 31 * k, left + W - 14, top + 43 + 31 * k, 0x22FFFFFF);
		}
		super.extractRenderState(g);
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
