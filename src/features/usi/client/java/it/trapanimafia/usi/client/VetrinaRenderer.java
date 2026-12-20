package it.trapanimafia.usi.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import it.trapanimafia.arredi.FinestraBlock;
import it.trapanimafia.arredi.VetrinaEntity;
import it.trapanimafia.economy.Money;
import it.trapanimafia.economy.shop.ShopCatalog;
import it.trapanimafia.usi.Merce;
import it.trapanimafia.usi.Scaffale;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Util;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * Puts behind the pane of a shop what is for sale in it: one thing on the sill and one on the shelf of glass, as many of each as there are left, and before them the card with the price. Things are drawn for
 * whoever is in the street, the cards for whoever stops to look.
 */
public final class VetrinaRenderer implements BlockEntityRenderer<VetrinaEntity, VetrinaRenderer.State> {
	private static final int DISTANCE = 40, READING = 9, WARM = 13;
	/** How long what has been made ready is kept before it is looked at again, in milliseconds. */
	private static final long KEPT = 4_000;
	/** The board over the sill and the shelf, in pixels from the ground; how deep the things stand, how large they are. */
	private static final double[] SHELVES = {6.9, 22.1};
	private static final double DEPTH = 9, SIZE = 6.2;
	/** No thing is drawn larger than this, however small it is. */
	private static final float LARGEST = 0.62f;
	private static final int INK = 0xFF2B2A28, CARD = 0xF0F6F1E2, GONE = 0xFF9A3B32, PEN = 0xFF1E3A78, PAPER = 0xF4FBF8EE;
	/** Where the shopkeeper's card is stuck on the pane, in pixels from the ground. */
	private static final double CAPTION = 28.6;

	/** One shelf ready to be drawn; {@code scale} makes every thing about as large as the others, {@code foot} is how far its lowest point is from its middle. */
	private record Ripiano(ItemStackRenderState thing, float scale, double foot, int copies, FormattedCharSequence price, int width, int ink) {
	}

	private record Pronta(Merce goods, long at, List<Ripiano> shelves, FormattedCharSequence caption, int captionWidth) {
	}

	public static final class State extends BlockEntityRenderState {
		Direction facing = Direction.NORTH;
		List<Ripiano> shelves = List.of();
		/** The card the shopkeeper wrote, null when there is none (phase 16). */
		FormattedCharSequence caption;
		int captionWidth;
		boolean near;
		long seed;
	}

	private final ItemModelResolver items;
	private final Font font;

	public VetrinaRenderer(BlockEntityRendererProvider.Context context) {
		items = context.itemModelResolver();
		font = context.font();
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	private Pronta ready(VetrinaEntity entity) {
		Merce goods = entity.shop() == 0 ? null : Vetrina.of(entity.shop());
		long now = Util.getMillis();
		if (entity.drawn instanceof Pronta p && p.goods == goods && now - p.at < KEPT) {
			return p;
		}
		List<Ripiano> shelves = new ArrayList<>(SHELVES.length);
		List<ShopCatalog.Offer> offers = goods == null ? List.of() : offers(entity.kind());
		for (int k = 0; k < SHELVES.length && !offers.isEmpty() && goods.left().length == offers.size(); k++) {
			int thing = Scaffale.thing(entity.place(), k, offers.size());
			ShopCatalog.Offer offer = offers.get(thing);
			int copies = Scaffale.shown(goods.left()[thing], offer.dailyStock());
			ItemStackRenderState state = new ItemStackRenderState();
			items.updateForTopItem(state, new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse(offer.itemId()))), ItemDisplayContext.FIXED, entity.getLevel(), null, (int) entity.getBlockPos().asLong());
			Component price = copies == 0 ? Component.translatable("trapani_mafia.usi.vetrina.finito") : Component.literal(Money.format(offer.priceCents() * goods.percent() / 100));
			FormattedCharSequence words = price.getVisualOrderText();
			AABB size = state.isEmpty() ? new AABB(-0.5, -0.5, -0.5, 0.5, 0.5, 0.5) : state.getModelBoundingBox();
			float scale = (float) Math.min(LARGEST, SIZE / 16 / Math.max(0.2, Math.max(size.getXsize(), size.getYsize())));
			shelves.add(new Ripiano(state, scale, size.minY * scale, copies, words, font.width(words), copies == 0 ? GONE : INK));
		}
		FormattedCharSequence caption = goods == null || goods.caption().isEmpty() ? null
				: Component.literal(goods.caption()).withStyle(net.minecraft.ChatFormatting.ITALIC).getVisualOrderText();
		Pronta ready = new Pronta(goods, now, shelves, caption, caption == null ? 0 : font.width(caption));
		entity.drawn = ready;
		return ready;
	}

	private static List<ShopCatalog.Offer> offers(String kind) {
		try {
			return ShopCatalog.offers(PoiKind.valueOf(kind));
		} catch (IllegalArgumentException unknown) {
			return List.of();
		}
	}

	@Override
	public void extractRenderState(VetrinaEntity entity, State state, float partial, Vec3 camera, ModelFeatureRenderer.CrumblingOverlay crumbling) {
		BlockEntityRenderer.super.extractRenderState(entity, state, partial, camera, crumbling);
		BlockState block = entity.getBlockState();
		state.shelves = List.of();
		if (!block.hasProperty(HorizontalDirectionalBlock.FACING) || entity.getLevel() == null) {
			return;
		}
		state.facing = block.getValue(HorizontalDirectionalBlock.FACING);
		Vec3 to = camera.subtract(Vec3.atCenterOf(entity.getBlockPos()));
		if (to.x * state.facing.getStepX() + to.z * state.facing.getStepZ() < 0.2) {
			return; // seen from inside, or from the side: the cloth is in the way
		}
		Pronta ready = ready(entity);
		state.shelves = ready.shelves;
		state.caption = ready.caption;
		state.captionWidth = ready.captionWidth;
		state.near = to.lengthSqr() < READING * READING;
		state.seed = entity.getBlockPos().asLong();
		// the light of the street, and in the evening that of the window
		int light = LightCoordsUtil.getLightCoords(entity.getLevel(), entity.getBlockPos().relative(state.facing));
		boolean lit = block.hasProperty(FinestraBlock.LIT) && block.getValue(FinestraBlock.LIT);
		state.lightCoords = lit ? LightCoordsUtil.pack(Math.max(WARM, LightCoordsUtil.block(light)), LightCoordsUtil.sky(light)) : light;
	}

	@Override
	public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
		if (state.shelves.isEmpty() && state.caption == null) {
			return;
		}
		pose.pushPose();
		pose.translate(0.5, 0, 0.5);
		pose.rotate(Axis.YP.rotationDegrees(-state.facing.toYRot() - 180));
		pose.translate(-0.5, 0, -0.5);
		for (int k = 0; k < state.shelves.size(); k++) {
			Ripiano shelf = state.shelves.get(k);
			for (int c = 0; c < shelf.copies; c++) {
				double across = shelf.copies == 1 ? 8 : shelf.copies == 2 ? 5 + 6 * c : 3.4 + 4.6 * c, back = DEPTH + (c == 1 && shelf.copies == 3 ? -0.9 : 0.3 * c);
				float turn = Math.floorMod(state.seed * 31 + k * 7L + c * 13L, 25) - 12;
				pose.pushPose();
				pose.translate(across / 16, SHELVES[k] / 16 - shelf.foot, back / 16);
				pose.rotate(Axis.YP.rotationDegrees(turn));
				pose.scale(shelf.scale, shelf.scale, shelf.scale);
				shelf.thing.submit(pose, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
				pose.popPose();
			}
			if (state.near) {
				card(shelf, pose, collector, SHELVES[k], state.lightCoords);
			}
		}
		if (state.near && state.caption != null) {
			caption(state, pose, collector);
		}
		pose.popPose();
	}

	/** The card written by hand that the shopkeeper stuck on the pane, high up, in pen. */
	private static void caption(State state, PoseStack pose, SubmitNodeCollector collector) {
		float scale = (float) Math.min(1.1 / 8, 13.5 / state.captionWidth) / 16;
		pose.pushPose();
		pose.translate(0.5, CAPTION / 16, 6.2 / 16);
		pose.rotate(Axis.YP.rotationDegrees(180));
		pose.rotate(Axis.ZP.rotationDegrees(Math.floorMod(state.seed, 5) - 2));
		pose.scale(scale, -scale, scale);
		collector.submitTextBackground(pose, -state.captionWidth / 2f - 3, -6, state.captionWidth / 2f + 3, 6, PAPER, Font.DisplayMode.NORMAL, state.lightCoords);
		collector.submitText(pose, -state.captionWidth / 2f, -4, state.caption, false, Font.DisplayMode.POLYGON_OFFSET, state.lightCoords, PEN, 0, 0);
		pose.popPose();
	}

	/** The card with the price, at the edge of the shelf, just behind the pane. */
	private static void card(Ripiano shelf, PoseStack pose, SubmitNodeCollector collector, double y, int light) {
		float scale = (float) Math.min(1.5 / 8, 9.0 / shelf.width) / 16;
		pose.pushPose();
		pose.translate(0.5, (y + 1.5) / 16, 6.3 / 16);
		pose.rotate(Axis.YP.rotationDegrees(180));
		pose.scale(scale, -scale, scale);
		collector.submitTextBackground(pose, -shelf.width / 2f - 2, -5.5f, shelf.width / 2f + 2, 5, CARD, Font.DisplayMode.NORMAL, light);
		collector.submitText(pose, -shelf.width / 2f, -4, shelf.price, false, Font.DisplayMode.POLYGON_OFFSET, light, shelf.ink, 0, 0);
		pose.popPose();
	}

	@Override
	public int getViewDistance() {
		return DISTANCE;
	}
}
