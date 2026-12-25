package it.trapanimafia.economy.shop;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.core.TrapaniItems;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import com.mojang.serialization.Codec;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.equipment.EquipmentAssets;
import net.minecraft.world.item.equipment.Equippable;

import java.util.List;

/** What the shops of the quarter sell (phase 22 [CO-24...CO-36]): glasses, a wristwatch, kits for who mends things alone, herbal tea, soap, toys. No brand on any of it. */
public final class Articoli {
	/** The day the wristwatch of a player was last set; a minute a day it goes its own way. */
	private static final class Ora {
		static final AttachmentType<Long> REGOLATO = AttachmentRegistry.create(TrapaniIds.id("orologio_regolato"), b -> b.persistent(Codec.LONG).copyOnDeath());
	}

	/** The toys: who is little likes them twice as much. */
	public static final List<String> GIOCATTOLI = List.of("trapani_mafia:bambola_pezza", "trapani_mafia:trenino_legno", "trapani_mafia:gioco_oca", "trapani_mafia:strummula", "trapani_mafia:pallone");

	private Articoli() {
	}

	public static void register() {
		Ora.REGOLATO.identifier();
		for (String name : List.of("occhiali_vista", "occhiali_sole")) {
			TrapaniItems.register(name, Item::new, props(name, 1).component(DataComponents.EQUIPPABLE,
					Equippable.builder(EquipmentSlot.HEAD).setEquipSound(SoundEvents.ARMOR_EQUIP_LEATHER).setAsset(ResourceKey.create(EquipmentAssets.ROOT_ID, TrapaniIds.id(name))).build()));
		}
		for (String name : List.of("orologio_polso", "kit_serratura", "guarnizioni", "sapone_sale", "bambola_pezza", "trenino_legno", "gioco_oca", "ago_filo", "foto_tessera", "certificato_parrocchiale")) {
			TrapaniItems.register(name, Item::new, props(name, name.equals("orologio_polso") ? 1 : 16));
		}
		TrapaniItems.register("tisana", Item::new, props("tisana", 16).food(new FoodProperties.Builder().nutrition(1).saturationModifier(0.2f).alwaysEdible().build()));
		UseItemCallback.EVENT.register((player, level, hand) -> {
			if (!(player instanceof ServerPlayer p) || !BuiltInRegistries.ITEM.getKey(player.getItemInHand(hand).getItem()).equals(TrapaniIds.id("orologio_polso"))) {
				return InteractionResult.PASS;
			}
			long clock = p.level().getServer().overworld().getOverworldClockTime(), day = CityCalendar.day(clock);
			int off = scarto(day - p.getAttachedOrElse(Ora.REGOLATO, day), p.getUUID().getLeastSignificantBits());
			double real = CityCalendar.hour(clock), shown = (real + off / 60.0 + 24) % 24;
			p.sendOverlayMessage(Component.translatable(off == 0 ? "trapani_mafia.orologio.giusto" : "trapani_mafia.orologio.storto", ora(shown), ora(real)).withStyle(off == 0 ? ChatFormatting.GREEN : ChatFormatting.GOLD));
			return InteractionResult.SUCCESS_SERVER;
		});
	}

	private static Item.Properties props(String name, int stack) {
		return new Item.Properties().stacksTo(stack).component(DataComponents.LORE, new ItemLore(List.of(Component.translatable("item.trapani_mafia." + name + ".lore"))));
	}

	/** By how many minutes a watch is wrong so many days after it was set: always the same way for the same wrist, at most twenty. Pure. */
	public static int scarto(long days, long wrist) {
		return (int) Math.clamp(days, 0, 20) * (Math.floorMod(wrist, 2L) == 0 ? 1 : -1);
	}

	static String ora(double h) {
		int m = (int) Math.round(h * 60) % 1_440;
		return String.format("%d:%02d", m / 60, m % 60);
	}

	/** The watchmaker has set it. */
	public static void regola(ServerPlayer p, long day) {
		p.setAttached(Ora.REGOLATO, day);
	}
}
