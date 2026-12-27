package it.trapanimafia.forze;

import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.core.TrapaniItems;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.equipment.EquipmentAssets;
import net.minecraft.world.item.equipment.Equippable;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** What one is given to wear when one serves (phase 28 [FA-18, FA-27, FA-30, FA-49], phase 29 [AR-36]; drawn by tools/gen_uniformi.py): nobody sells them. */
final class Divise {
	static final Map<String, EquipmentSlot> CAPI = new LinkedHashMap<>();

	static {
		CAPI.put("felpa_servizio_civile", EquipmentSlot.CHEST);
		CAPI.put("giacca_protezione", EquipmentSlot.CHEST);
		CAPI.put("pantaloni_protezione", EquipmentSlot.LEGS);
		CAPI.put("giacca_mimetica", EquipmentSlot.CHEST);
		CAPI.put("pantaloni_mimetici", EquipmentSlot.LEGS);
		CAPI.put("stivali_campo", EquipmentSlot.FEET);
		CAPI.put("tuta_volo", EquipmentSlot.CHEST);
		CAPI.put("pantaloni_volo", EquipmentSlot.LEGS);
		CAPI.put("casacca_marina", EquipmentSlot.CHEST);
		CAPI.put(Protezioni.GIUBBOTTO, EquipmentSlot.CHEST);
	}

	private Divise() {
	}

	static void register() {
		CAPI.forEach((name, where) -> TrapaniItems.register(name, Item::new, new Item.Properties().stacksTo(1)
				.component(DataComponents.EQUIPPABLE, Equippable.builder(where).setEquipSound(SoundEvents.ARMOR_EQUIP_LEATHER).setAsset(ResourceKey.create(EquipmentAssets.ROOT_ID, TrapaniIds.id(name))).setDamageOnHurt(false).build())
				.component(DataComponents.LORE, new ItemLore(List.of(Component.translatable("item.trapani_mafia." + name + ".lore"))))));
	}
}
