package it.trapanimafia.arredi.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import it.trapanimafia.arredi.InsegnaBlock;
import it.trapanimafia.arredi.ScrittaEntity;
import it.trapanimafia.arredi.Scritto;
import it.trapanimafia.core.TrapaniIds;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Writes the words on the boards of the shops, on the plaques of the streets, on the poles of the bus stops: as large as their strip
 * allows, all the lines of one size, in the middle. Letters are drawn for whoever is near enough to read them; those of a board that is
 * lit shine in the dark with it.
 */
public final class ScrittaRenderer implements BlockEntityRenderer<ScrittaEntity, ScrittaRenderer.State> {
	/** The size of the typefaces in assets/trapani_mafia/font/*.json, how tall their capitals are, and the room between two lines. */
	private static final float SIZE = 16, CAPITAL = 0.7f * SIZE, GAP = 0.42f;
	/** Where the font of the game has its baseline, counted from the top of a line. */
	private static final float BASELINE = 7;
	private static final int FULL_BRIGHT = 15728880, DISTANCE = 72;

	/** The words ready to be drawn. */
	private record Drawn(FormattedCharSequence[] lines, int[] widths, int widest) {
	}

	/** What a frame needs of a piece with words. */
	public static final class State extends BlockEntityRenderState {
		Direction facing = Direction.NORTH;
		Scritto.Strip strip;
		Drawn words;
		int ink, length;
		boolean bright;
		org.joml.Matrix4f moved;
	}

	private final Font font;

	public ScrittaRenderer(BlockEntityRendererProvider.Context context) {
		font = context.font();
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	private Drawn words(ScrittaEntity entity, Scritto.Strip strip) {
		if (entity.drawn instanceof Drawn ready) {
			return ready;
		}
		List<String> lines = entity.lines().isEmpty() ? strip.words() : entity.lines();
		Style style = Style.EMPTY.withFont(new FontDescription.Resource(TrapaniIds.id(entity.font().isEmpty() ? strip.font() : entity.font())));
		Drawn drawn = new Drawn(new FormattedCharSequence[lines.size()], new int[lines.size()], 1);
		int widest = 1;
		for (int k = 0; k < lines.size(); k++) {
			drawn.lines[k] = Component.literal(lines.get(k)).withStyle(style).getVisualOrderText();
			drawn.widths[k] = font.width(drawn.lines[k]);
			widest = Math.max(widest, drawn.widths[k]);
		}
		drawn = new Drawn(drawn.lines, drawn.widths, widest);
		entity.drawn = drawn;
		return drawn;
	}

	@Override
	public void extractRenderState(ScrittaEntity entity, State state, float partial, Vec3 camera, ModelFeatureRenderer.CrumblingOverlay crumbling) {
		BlockEntityRenderer.super.extractRenderState(entity, state, partial, camera, crumbling);
		BlockState block = entity.getBlockState();
		state.words = null;
		if (!(block.getBlock() instanceof Scritto piece) || !piece.written(block) || entity.lines().isEmpty() && piece.strip().words().isEmpty()) {
			return;
		}
		state.moved = Spostati.di(entity.getLevel(), entity.getBlockPos(), block);
		state.strip = piece.strip();
		state.facing = block.getValue(HorizontalDirectionalBlock.FACING);
		state.words = words(entity, state.strip);
		state.ink = entity.ink() != 0 ? entity.ink() : state.strip.ink();
		boolean board = block.getBlock() instanceof InsegnaBlock;
		state.length = board && entity.getLevel() != null ? InsegnaBlock.length(entity.getLevel(), entity.getBlockPos(), block) : 1;
		state.bright = board && block.getValue(InsegnaBlock.LIT) || state.strip.bright();
	}

	@Override
	public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
		if (state.words == null) {
			return;
		}
		Scritto.Strip s = state.strip;
		pose.pushPose();
		if (state.moved != null) {
			pose.mulPose(state.moved);
		}
		face(state, pose, collector, s.z(), false);
		if (!Double.isNaN(s.back())) {
			face(state, pose, collector, s.back(), true);
		}
		pose.popPose();
	}

	private static void face(State state, PoseStack pose, SubmitNodeCollector collector, double z, boolean behind) {
		Scritto.Strip s = state.strip;
		Drawn words = state.words;
		int n = words.lines.length;
		double longer = 16.0 * (state.length - 1);
		float high = CAPITAL * (n + GAP * (n - 1));
		float scale = (float) Math.min((s.wide() + longer) / words.widest, s.high() / high) / 16;
		pose.pushPose();
		// the piece looks north, and whoever reads it looks south: its west is on their right
		pose.translate(0.5, 0, 0.5);
		pose.rotate(Axis.YP.rotationDegrees(-state.facing.toYRot() - 180));
		pose.translate((s.x() + longer / 2 - 16 * cell(s, state)) / 16 - 0.5, (s.y() - 16 * row(s)) / 16, z / 16 - 0.5);
		if (!behind) {
			pose.rotate(Axis.YP.rotationDegrees(180));
		}
		pose.scale(scale, -scale, scale);
		for (int k = 0; k < n; k++) {
			float baseline = -high / 2 + CAPITAL + k * CAPITAL * (1 + GAP);
			collector.submitText(pose, -words.widths[k] / 2f, baseline - BASELINE, words.lines[k], false, Font.DisplayMode.POLYGON_OFFSET,
					state.bright ? FULL_BRIGHT : state.lightCoords, state.ink, 0, 0);
		}
		pose.popPose();
	}

	/** The column and the row of the cell that keeps the words: the strip is measured from the first cell of the piece. */
	private static int cell(Scritto.Strip s, State state) {
		return state.length > 1 ? 0 : (int) Math.floor((s.x() - 0.01) / 16);
	}

	private static int row(Scritto.Strip s) {
		return (int) Math.floor(s.y() / 16);
	}

	@Override
	public int getViewDistance() {
		return DISTANCE;
	}
}
