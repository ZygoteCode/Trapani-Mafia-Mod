package it.trapanimafia.missions;

import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;

/**
 * A pizzino: a small folded note. It can be kept, read (use) and handed over. Its text lives in the item's
 * custom data ({@code text} in the writer's language, {@code subtitle} in Italian, {@code mission} id).
 * A sealed letter ({@code sealed}) only says that it is sealed; crouching and using it breaks the seal, reads it
 * and tells the listeners (the mission it belongs to may care). Notes are narrative devices only.
 */
public final class PizzinoItem extends Item {
	/** Someone broke the seal of a letter: (player, mission id). */
	@FunctionalInterface
	public interface Opened {
		void onOpened(ServerPlayer player, String missionId);
	}

	private static final java.util.List<Opened> OPENED = new java.util.concurrent.CopyOnWriteArrayList<>();

	/** Somebody has read a note: (player, the words, the Italian under them). */
	@FunctionalInterface
	public interface Letto {
		void onRead(ServerPlayer player, String text, String subtitle);
	}

	private static final java.util.List<Letto> LETTI = new java.util.concurrent.CopyOnWriteArrayList<>();

	public static void onRead(Letto listener) {
		LETTI.add(listener);
	}

	public PizzinoItem(Properties properties) {
		super(properties);
	}

	public static void onOpened(Opened listener) {
		OPENED.add(listener);
	}

	/** A sealed letter: what it says stays hidden until the seal is broken. */
	public static ItemStack sealed(Item item, String text, String subtitle, String missionId) {
		ItemStack stack = create(item, text, subtitle, missionId);
		CompoundTag tag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
		tag.putBoolean("sealed", true);
		stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
		return stack;
	}

	public static boolean isSealed(ItemStack stack) {
		return stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getBooleanOr("sealed", false);
	}

	public static ItemStack create(Item item, String text, String subtitle, String missionId) {
		ItemStack stack = new ItemStack(item);
		CompoundTag tag = new CompoundTag();
		tag.putString("text", text);
		tag.putString("subtitle", subtitle);
		tag.putString("mission", missionId);
		stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
		return stack;
	}

	public static String mission(ItemStack stack) {
		return stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getStringOr("mission", "");
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		if (player instanceof ServerPlayer sp) {
			ItemStack stack = player.getItemInHand(hand);
			CompoundTag tag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
			if (tag.getBooleanOr("sealed", false)) {
				if (!player.isShiftKeyDown()) {
					sp.sendSystemMessage(Component.translatable("trapani_mafia.pizzino.sealed").withStyle(ChatFormatting.GRAY));
					return InteractionResult.SUCCESS;
				}
				tag.putBoolean("sealed", false);
				stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
				sp.sendSystemMessage(Component.translatable("trapani_mafia.pizzino.seal_broken").withStyle(ChatFormatting.YELLOW));
				String mission = tag.getStringOr("mission", "");
				for (Opened l : OPENED) {
					l.onOpened(sp, mission);
				}
			}
			String text = tag.getStringOr("text", "");
			if (text.isEmpty()) {
				sp.sendSystemMessage(Component.translatable("trapani_mafia.pizzino.blank").withStyle(ChatFormatting.GRAY));
			} else {
				sp.sendSystemMessage(Component.literal("✉ «" + text + "»").withStyle(ChatFormatting.GOLD));
				String sub = tag.getStringOr("subtitle", "");
				LETTI.forEach(l -> l.onRead(sp, text, sub));
				if (!sub.isEmpty() && !sub.equals(text)) {
					sp.sendSystemMessage(Component.literal("   " + sub).withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
				}
			}
		}
		return InteractionResult.SUCCESS;
	}
}
