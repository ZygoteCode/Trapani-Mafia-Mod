package it.trapanimafia.economy.shop;

import it.trapanimafia.core.TrapaniItems;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BundleItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.BundleContents;
import net.minecraft.world.item.component.ItemLore;

import java.util.List;
import java.util.function.Function;

/** What one buys at a stall and does not eat: the puppet, the spinning top, the bag of dwarf palm leaves, the beach ball. */
public final class Merci {
	public static Item PUPO, STRUMMULA, COFFA, PALLONE;

	private Merci() {
	}

	public static void register() {
		PUPO = ware("pupo", Item::new, new Item.Properties().stacksTo(16));
		STRUMMULA = ware("strummula", Item::new, new Item.Properties().stacksTo(16));
		PALLONE = ware("pallone", Item::new, new Item.Properties().stacksTo(16));
		// the bag is a bag: the shopping goes in
		COFFA = ware("coffa", BundleItem::new, new Item.Properties().stacksTo(1).component(DataComponents.BUNDLE_CONTENTS, BundleContents.EMPTY));
	}

	private static Item ware(String name, Function<Item.Properties, Item> make, Item.Properties props) {
		return TrapaniItems.register(name, make, props.component(DataComponents.LORE, new ItemLore(List.of(Component.translatable("item.trapani_mafia." + name + ".lore")))));
	}
}
