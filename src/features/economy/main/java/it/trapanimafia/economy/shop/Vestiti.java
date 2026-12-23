package it.trapanimafia.economy.shop;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.core.TrapaniItems;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Resident;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.equipment.EquipmentAssets;
import net.minecraft.world.item.equipment.Equippable;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The clothes of the shops (phase 22 [CO-18, CO-20]): one wears them, everybody sees them, they protect from nothing but remarks. Drawn by tools/gen_vestiti.py. Who is dressed for the occasion, in a
 * jacket on a Sunday, in a raincoat in the rain, is looked at with other eyes.
 */
public final class Vestiti {
	/** When one looks right in it. */
	public enum Stile {
		COMUNE, FESTA, MARE, PIOGGIA, FREDDO
	}

	public record Capo(EquipmentSlot dove, long cents, Stile stile) {
	}

	public static final Map<String, Capo> CAPI = new LinkedHashMap<>();

	static {
		capo("camicia_lino", EquipmentSlot.CHEST, 4_900, Stile.FESTA);
		capo("maglia_righe", EquipmentSlot.CHEST, 2_200, Stile.MARE);
		capo("camicia_sarde", EquipmentSlot.CHEST, 3_500, Stile.MARE);
		capo("giacca_velluto", EquipmentSlot.CHEST, 8_900, Stile.FESTA);
		capo("maglione_lana", EquipmentSlot.CHEST, 5_200, Stile.FREDDO);
		capo("impermeabile", EquipmentSlot.CHEST, 5_900, Stile.PIOGGIA);
		capo("camicetta_fiori", EquipmentSlot.CHEST, 3_400, Stile.FESTA);
		capo("jeans", EquipmentSlot.LEGS, 4_900, Stile.COMUNE);
		capo("pantaloni_lino", EquipmentSlot.LEGS, 4_500, Stile.FESTA);
		capo("pantaloni_velluto", EquipmentSlot.LEGS, 5_500, Stile.FESTA);
		capo("gonna_fiori", EquipmentSlot.LEGS, 3_900, Stile.FESTA);
		capo("bermuda", EquipmentSlot.LEGS, 2_400, Stile.MARE);
		capo("scarpe_cuoio", EquipmentSlot.FEET, 7_900, Stile.FESTA);
		capo("sandali", EquipmentSlot.FEET, 2_900, Stile.MARE);
		capo("scarpe_ginnastica", EquipmentSlot.FEET, 5_900, Stile.COMUNE);
		capo("stivali_gomma", EquipmentSlot.FEET, 2_600, Stile.PIOGGIA);
	}

	private Vestiti() {
	}

	private static void capo(String name, EquipmentSlot where, long cents, Stile style) {
		CAPI.put(name, new Capo(where, cents, style));
	}

	public static void register() {
		CAPI.forEach((name, c) -> TrapaniItems.register(name, Item::new, new Item.Properties().stacksTo(1)
				.component(DataComponents.EQUIPPABLE, Equippable.builder(c.dove).setEquipSound(SoundEvents.ARMOR_EQUIP_LEATHER).setAsset(ResourceKey.create(EquipmentAssets.ROOT_ID, TrapaniIds.id(name))).setDamageOnHurt(false).build())
				.component(DataComponents.LORE, new ItemLore(List.of(Component.translatable("item.trapani_mafia." + name + ".lore"))))));
		// who is dressed for the occasion makes a good impression, once a day for each
		UseEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
			if (hand == InteractionHand.MAIN_HAND && player instanceof ServerPlayer p && entity instanceof CittadinoEntity e && e.resident() != null) {
				long clock = level.getServer().overworld().getOverworldClockTime(), day = CityCalendar.day(clock);
				Resident.Relation rel = e.resident().relationOrNull(p.getUUID());
				if (rel != null && giudizio(indosso(p), day, CityCalendar.hour(clock)) > 0 && !rel.memories.contains("elegante:" + day)) {
					rel.remember("elegante:" + day);
					rel.changeAffinity(1);
				}
			}
			return InteractionResult.PASS;
		});
	}

	/** What a player has on, of these. */
	public static List<Stile> indosso(ServerPlayer p) {
		return java.util.stream.Stream.of(EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET).map(s -> CAPI.get(BuiltInRegistries.ITEM.getKey(p.getItemBySlot(s).getItem()).getPath())).filter(java.util.Objects::nonNull).map(Capo::stile).toList();
	}

	/** Whether some clothes suit a moment: one, or nothing, or less than nothing for who goes to a feast in a bathing outfit. Pure. */
	public static int giudizio(List<Stile> worn, long day, double hour) {
		if (worn.isEmpty()) {
			return 0;
		}
		boolean rain = it.trapanimafia.core.provincia.Allerte.piove(day, hour) > 0;
		int month = it.trapanimafia.core.provincia.Tempo.mese(day), wd = CityCalendar.weekday(day);
		if (rain) {
			return worn.contains(Stile.PIOGGIA) ? 1 : 0;
		}
		long smart = worn.stream().filter(s -> s == Stile.FESTA).count(), sea = worn.stream().filter(s -> s == Stile.MARE).count();
		if (wd == 6 || CityCalendar.holiday(day) || !CityCalendar.festa(day).isEmpty()) {
			return smart >= 2 ? 1 : sea >= 2 ? -1 : 0;
		}
		if (month >= 6 && month <= 9) {
			return sea >= 2 ? 1 : worn.contains(Stile.FREDDO) ? -1 : 0;
		}
		return month <= 2 || month == 12 ? worn.contains(Stile.FREDDO) ? 1 : 0 : 0;
	}
}
