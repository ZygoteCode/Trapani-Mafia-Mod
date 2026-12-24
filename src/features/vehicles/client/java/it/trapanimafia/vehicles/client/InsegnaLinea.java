package it.trapanimafia.vehicles.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import it.trapanimafia.vehicles.VehicleType;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

import java.util.ArrayList;
import java.util.List;

/**
 * The lit signs of a bus: over the windscreen the number of the line and where it is going, beside the first door and behind the number alone. The letters are those
 * of the game, which are made of dots like those of the real ones. An end of the line that is too long goes by in pieces.
 */
final class InsegnaLinea extends RenderLayer<VehicleRenderState, VehicleModel> {
	private static final int AMBER = 0xFFFFB347, FULL_BRIGHT = 15728880;
	/** How tall a capital of the font is, and how long a piece of the end of the line stays, in milliseconds. */
	private static final float CAPITAL = 7;
	private static final long STAYS = 1800;

	/** The words of a bus, ready to be drawn. */
	record Words(String sign, FormattedCharSequence number, int wide, List<FormattedCharSequence> end, int[] widths) {
	}

	/**
	 * Where the signs are on the model, in its pixels: how high the middle of the front one is, how far ahead, how much it leans, how wide it is and how tall its
	 * letters; then the one of the side (along z, out along x, how high), and the one behind (how high, how far).
	 */
	private record Where(float y, float z, float lean, float wide, float tall, float sideZ, float sideX, float sideY, float backY, float backZ) {
	}

	/** On the models of free faces (tools/mezzi_persone.py), whose fronts are a little round: the words keep to the flat of them. */
	private static final Where LARGE = new Where(39.1f, -72.6f, 4.9f, 30, 3.6f, -49, 19.45f, 40.1f, 39.3f, 72.65f), SMALL = new Where(35.6f, -40.25f, 14.1f, 25.4f, 2.8f, -16.8f, 16.4f, 36.6f, 35.9f, 42.6f),
			COACH = new Where(46.8f, -79.05f, 8.8f, 30.4f, 3.7f, -52, 19.45f, 46.5f, 46.7f, 80.45f);

	private static Where where(VehicleType kind) {
		return kind == VehicleType.MINIBUS ? SMALL : kind == VehicleType.CORRIERA ? COACH : LARGE;
	}

	private final Font font;
	private final Where where;

	InsegnaLinea(RenderLayerParent<VehicleRenderState, VehicleModel> parent, Font font, VehicleType kind) {
		super(parent);
		this.font = font;
		where = where(kind);
	}

	/** The words of a sign "23 Ospedale", the end of the line in pieces that find room beside the number. */
	static Words words(Font font, String sign, VehicleType kind) {
		Where w = where(kind);
		int space = sign.indexOf(' ');
		String number = space < 0 ? sign : sign.substring(0, space), end = space < 0 ? "" : sign.substring(space + 1);
		int wide = font.width(number), room = (int) (w.wide / (w.tall / CAPITAL)) - Math.max(wide, 12) - 5;
		List<FormattedCharSequence> pieces = new ArrayList<>();
		StringBuilder piece = new StringBuilder();
		for (String word : end.split(" ")) {
			if (!piece.isEmpty() && font.width(piece + " " + word) > room) {
				pieces.add(Component.literal(piece.toString()).getVisualOrderText());
				piece.setLength(0);
			}
			piece.append(piece.isEmpty() ? "" : " ").append(word);
		}
		pieces.add(Component.literal(piece.toString()).getVisualOrderText());
		return new Words(sign, Component.literal(number).getVisualOrderText(), wide, List.copyOf(pieces), pieces.stream().mapToInt(font::width).toArray());
	}

	@Override
	public void submit(PoseStack pose, SubmitNodeCollector nodes, int light, VehicleRenderState state, float yRot, float xRot) {
		if (state.words == null) {
			return;
		}
		Words words = state.words;
		float scale = where.tall / CAPITAL / 16;
		// in the space of the model y goes down from a block and a half, and what looks ahead is read by who stands before it
		pose.pushPose();
		pose.translate(0, (24 - where.y) / 16, where.z / 16);
		pose.rotate(Axis.XP.rotationDegrees(-where.lean));
		pose.scale(scale, scale, scale);
		float left = -where.wide / (where.tall / CAPITAL) / 2 + 1;
		write(pose, nodes, words.number, left, -CAPITAL / 2);
		int k = (int) (System.currentTimeMillis() / STAYS % words.end.size());
		float from = left + Math.max(words.wide, 12) + 4, room = -left - from;
		write(pose, nodes, words.end.get(k), from + Math.max(0, (room - words.widths[k]) / 2), -CAPITAL / 2);
		pose.popPose();
		// on the side of the door: the right one, that the space of the model has on the left
		pose.pushPose();
		pose.translate(-where.sideX / 16, (24 - where.sideY) / 16, where.sideZ / 16);
		pose.rotate(Axis.YP.rotationDegrees(90));
		pose.scale(scale * 0.9f, scale * 0.9f, scale * 0.9f);
		write(pose, nodes, words.number, -words.wide / 2f, -CAPITAL / 2);
		pose.popPose();
		pose.pushPose();
		pose.translate(0, (24 - where.backY) / 16, where.backZ / 16);
		pose.rotate(Axis.YP.rotationDegrees(180));
		pose.scale(scale, scale, scale);
		write(pose, nodes, words.number, -words.wide / 2f, -CAPITAL / 2);
		pose.popPose();
	}

	private static void write(PoseStack pose, SubmitNodeCollector nodes, FormattedCharSequence what, float x, float y) {
		nodes.submitText(pose, x, y, what, false, Font.DisplayMode.POLYGON_OFFSET, FULL_BRIGHT, AMBER, 0, 0);
	}
}
