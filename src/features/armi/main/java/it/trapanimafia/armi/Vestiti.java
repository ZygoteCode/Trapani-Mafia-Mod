package it.trapanimafia.armi;

import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.core.TrapaniItems;
import it.trapanimafia.forze.Protezioni;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.equipment.EquipmentAssets;
import net.minecraft.world.item.equipment.Equippable;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** What one wears where the module of weapons takes place (phase 29 [AR-12, AR-25]; drawn by tools/gen_giubbini.py): the vest that one sees from afar, the ear muffs. */
final class Vestiti {
	static final Map<String, EquipmentSlot> CAPI = new LinkedHashMap<>();

	static {
		CAPI.put("giubbino_alta_visibilita", EquipmentSlot.CHEST);
		CAPI.put("giacca_guardia", EquipmentSlot.CHEST);
	}

	private Vestiti() {
	}

	static void register() {
		CAPI.forEach((name, where) -> TrapaniItems.register(name, Item::new, new Item.Properties().stacksTo(1)
				.component(DataComponents.EQUIPPABLE, Equippable.builder(where).setEquipSound(SoundEvents.ARMOR_EQUIP_LEATHER).setAsset(ResourceKey.create(EquipmentAssets.ROOT_ID, TrapaniIds.id(name))).setDamageOnHurt(false).build())
				.component(DataComponents.LORE, new ItemLore(List.of(Component.translatable("item.trapani_mafia." + name + ".lore"))))));
		Rumore.cuffie = Vestiti::cuffie;
	}

	/** Whether somebody has something over their ears. */
	static boolean cuffie(Player p) {
		return Protezioni.di(p, Protezioni.Caso.RUMORE) > 0; // what counts for what is written in one table (phase 29 [AR-36])
	}

	/** Whether one can be seen from afar. */
	static boolean visibile(Player p) {
		return BuiltInRegistries.ITEM.getKey(p.getItemBySlot(EquipmentSlot.CHEST).getItem()).getPath().equals("giubbino_alta_visibilita");
	}
}
