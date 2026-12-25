package it.trapanimafia.core;

import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Function;

/**
 * Item registration helper shared by all features, plus the single "Trapani Mafia" creative tab that lists
 * every item registered through it.
 */
public final class TrapaniItems {
	private static final List<Item> ALL = new ArrayList<>();
	private static final java.util.Set<Item> HIDDEN = new java.util.HashSet<>();
	private static Item icon = Items.PAPER;

	private TrapaniItems() {
	}

	public static Item register(String name, Function<Item.Properties, Item> factory, Item.Properties properties) {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, TrapaniIds.id(name));
		Item item = Registry.register(BuiltInRegistries.ITEM, key, factory.apply(properties.setId(key)));
		ALL.add(item);
		return item;
	}

	/** Takes something out of the creative tab: it exists, but nobody has any use for it. */
	public static void nascondi(Item item) {
		HIDDEN.add(item);
	}

	public static void setIcon(Item item) {
		icon = item;
	}

	public static List<Item> all() {
		return Collections.unmodifiableList(ALL);
	}

	static void init() {
		Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, TrapaniIds.id("trapani_mafia"), FabricCreativeModeTab.builder()
				.title(Component.translatable("itemGroup.trapani_mafia.trapani_mafia"))
				.icon(() -> new ItemStack(icon))
				.displayItems((params, output) -> ALL.stream().filter(i -> !HIDDEN.contains(i)).forEach(output::accept))
				.build());
	}
}
