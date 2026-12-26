package it.trapanimafia.armi;

import it.trapanimafia.core.TrapaniItems;
import it.trapanimafia.economy.Regali;
import it.trapanimafia.usi.cucina.Ricetta;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemLore;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** What becomes of it at home (phase 29 [AR-26]): three dishes in the notebook by the stove, as long as the hunting is on. One eats them, or takes them to somebody: nobody buys them, because the law does not allow it and because one does not. */
final class Tavola {
	/** The dishes, and how much they feed. */
	static final Map<String, Integer> PIATTI = new LinkedHashMap<>();

	static {
		PIATTI.put("coniglio_agrodolce", 13);
		PIATTI.put("tordi_umido", 12);
		PIATTI.put("busiate_cinghiale", 15);
	}

	private Tavola() {
	}

	static void register() {
		PIATTI.forEach((name, feeds) -> TrapaniItems.register(name, Item::new, new Item.Properties().stacksTo(1).usingConvertsTo(Items.BOWL).food(new FoodProperties.Builder().nutrition(feeds).saturationModifier(0.95f).build())
				.component(DataComponents.LORE, new ItemLore(List.of(Component.translatable("item.trapani_mafia." + name + ".lore"))))));
		Ricetta.aggiungi("cacciagione", Parte.CACCIA::acceso);
		PIATTI.keySet().forEach(name -> Regali.anche("trapani_mafia:" + name, 10));
		Carniere.INCARTI.forEach(name -> Regali.anche("trapani_mafia:" + name, 6));
	}
}
