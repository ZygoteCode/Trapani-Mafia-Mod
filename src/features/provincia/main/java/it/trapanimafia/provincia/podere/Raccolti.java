package it.trapanimafia.provincia.podere;

import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.core.TrapaniItems;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Prediction;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;

import java.util.List;

/** What the trees, the bushes and the open country give, and what one makes of it at home (phase 25 [IT-16, IT-20, IT-21, IT-25]): the things themselves. The wine is a thing to sell and to give, not to drink. */
public final class Raccolti {
	/** Those one eats, with how much they fill. */
	private static final List<String> FRUTTA = List.of("fichi", "limoni", "melograni", "nespole", "gelsi");
	private static final List<String> ALTRO = List.of("mandorle_guscio", "ficodindia_spine", "capperi_freschi", "origano", "finocchietto");
	/** What comes in jars and in bottles. */
	private static final List<String> VASI = List.of("marmellata_arance", "marmellata_limoni", "fichi_secchi", "vino_bianco", "vino_rosso", "vino_liquoroso");

	private Raccolti() {
	}

	static void register() {
		for (String name : FRUTTA) {
			TrapaniItems.register(name, Item::new, props(name).food(new FoodProperties.Builder().nutrition(name.equals("limoni") ? 1 : 3).saturationModifier(0.3f).build()));
		}
		for (String name : ALTRO) {
			TrapaniItems.register(name, Item::new, props(name));
		}
		for (String name : VASI) {
			Item.Properties one = props(name).stacksTo(16);
			TrapaniItems.register(name, Item::new, name.startsWith("vino") ? one : one.food(new FoodProperties.Builder().nutrition(4).saturationModifier(0.6f).build()));
		}
	}

	private static Item.Properties props(String name) {
		return new Item.Properties().stacksTo(64).component(DataComponents.LORE, new ItemLore(List.of(Component.translatable("item.trapani_mafia." + name + ".lore"))));
	}

	public static Item cosa(String id) {
		return BuiltInRegistries.ITEM.getValue(id.contains(":") ? Identifier.parse(id) : TrapaniIds.id(id));
	}

	public static int ha(ServerPlayer p, String id) {
		return p.getInventory().countItem(cosa(id));
	}

	public static void da(ServerPlayer p, String id, int many) {
		Item item = cosa(id);
		for (int left = many; left > 0; ) {
			ItemStack s = new ItemStack(item);
			s.setCount(Math.min(left, s.getMaxStackSize()));
			left -= s.getCount();
			p.getInventory().placeItemBackInInventory(s, Prediction.SERVER_ONLY);
		}
	}

	/** The same for what one has picked or made with one's own hands: the notebook knows it (phase 25 [IT-29]). */
	public static void miei(ServerPlayer p, String id, int many) {
		da(p, id, many);
		it.trapanimafia.provincia.vendita.Quaderni.produce(p, id, many);
	}

	public static void prende(ServerPlayer p, String id, int many) {
		Item item = cosa(id);
		p.getInventory().clearOrCountMatchingItems(s -> s.is(item), false, many, p.inventoryMenu.getCraftSlots());
	}
}
