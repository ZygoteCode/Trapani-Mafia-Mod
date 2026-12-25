package it.trapanimafia.economy.shop;

import com.mojang.serialization.Codec;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Resident;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemLore;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * How well looked after one is (phase 22 [CO-23, CO-25, CO-40, CO-41]): the haircut of this week, the shoes just polished, the shirt from the laundry, the jacket taken in by the dressmaker. People
 * notice, once a day each, and like one a little more for it. The shoes wear out by walking. Nobody is worse off for not caring.
 */
public final class Aspetto {
	/** What one may have had done, and for how many days it shows. */
	public enum Cura {
		TAGLIO(6), VISO(4), SCARPE(3), BUCATO(5);

		final int giorni;

		Cura(int days) {
			giorni = days;
		}
	}

	/** After how many metres the soles are gone. */
	public static final int SUOLE = 20_000;
	private static final String SU_MISURA = "su_misura";

	private static final class Dati {
		static final AttachmentType<Map<String, Long>> CURE = AttachmentRegistry.create(TrapaniIds.id("aspetto"), b -> b.persistent(Codec.unboundedMap(Codec.STRING, Codec.LONG)).copyOnDeath());
	}

	private Aspetto() {
	}

	public static void register() {
		Dati.CURE.identifier();
		UseEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
			if (hand == InteractionHand.MAIN_HAND && player instanceof ServerPlayer p && entity instanceof CittadinoEntity e && e.resident() != null) {
				long day = giorno(p);
				Resident.Relation rel = e.resident().relationOrNull(p.getUUID());
				int well = curato(p, day);
				if (rel != null && well > 0 && !rel.memories.contains("curato:" + day)) {
					rel.remember("curato:" + day);
					rel.changeAffinity(well >= 3 ? 2 : 1);
				}
			}
			return InteractionResult.PASS;
		});
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % 400 == 211) {
				server.getPlayerList().getPlayers().forEach(Aspetto::suole);
			}
		});
	}

	private static long giorno(ServerPlayer p) {
		return CityCalendar.day(p.level().getServer().overworld().getOverworldClockTime());
	}

	/** Something has been done today: it shows for some days. */
	public static void cura(ServerPlayer p, Cura what) {
		Map<String, Long> all = new HashMap<>(p.getAttachedOrElse(Dati.CURE, Map.of()));
		all.put(what.name(), giorno(p) + what.giorni);
		p.setAttached(Dati.CURE, Map.copyOf(all));
	}

	/** How many things there are to notice: what has been done lately, and what fits as if it had been made for one. */
	public static int curato(ServerPlayer p, long day) {
		Map<String, Long> all = p.getAttachedOrElse(Dati.CURE, Map.of());
		int n = 0;
		for (Cura c : Cura.values()) {
			n += all.getOrDefault(c.name(), Long.MIN_VALUE) > day ? 1 : 0;
		}
		for (EquipmentSlot s : List.of(EquipmentSlot.CHEST, EquipmentSlot.LEGS)) {
			n += suMisura(p.getItemBySlot(s)) ? 1 : 0;
		}
		return n;
	}

	public static boolean suMisura(ItemStack s) {
		CustomData d = s.get(DataComponents.CUSTOM_DATA);
		return d != null && d.copyTag().contains(SU_MISURA);
	}

	/** The same garment, taken in for who wears it. */
	public static ItemStack adatta(ItemStack s) {
		ItemStack out = s.copyWithCount(1);
		CompoundTag tag = new CompoundTag();
		tag.putBoolean(SU_MISURA, true);
		out.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
		List<Component> lines = new ArrayList<>(s.getOrDefault(DataComponents.LORE, ItemLore.EMPTY).lines());
		lines.add(Component.translatable("trapani_mafia.aspetto.su_misura").withStyle(ChatFormatting.GOLD));
		out.set(DataComponents.LORE, new ItemLore(lines));
		return out;
	}

	// ------------------------------------------------------------------ the soles

	private static int metri(ServerPlayer p) {
		var walked = p.getStats();
		return (walked.getValue(Stats.CUSTOM.get(Stats.WALK_ONE_CM)) + walked.getValue(Stats.CUSTOM.get(Stats.SPRINT_ONE_CM))) / 100;
	}

	/** How many metres the soles have done since they were new. */
	public static int consumate(ServerPlayer p) {
		return (int) (metri(p) - p.getAttachedOrElse(Dati.CURE, Map.of()).getOrDefault("suole", 0L));
	}

	public static void risuola(ServerPlayer p) {
		Map<String, Long> all = new HashMap<>(p.getAttachedOrElse(Dati.CURE, Map.of()));
		all.put("suole", (long) metri(p));
		all.remove("suole_detto");
		p.setAttached(Dati.CURE, Map.copyOf(all));
	}

	private static void suole(ServerPlayer p) {
		Map<String, Long> all = p.getAttachedOrElse(Dati.CURE, Map.of());
		String shoes = BuiltInRegistries.ITEM.getKey(p.getItemBySlot(EquipmentSlot.FEET).getItem()).getPath();
		if (Vestiti.CAPI.containsKey(shoes) && consumate(p) > SUOLE && !all.containsKey("suole_detto")) {
			Map<String, Long> next = new HashMap<>(all);
			next.put("suole_detto", giorno(p));
			next.remove(Cura.SCARPE.name());
			p.setAttached(Dati.CURE, Map.copyOf(next));
			p.sendSystemMessage(Component.translatable("trapani_mafia.aspetto.suole", consumate(p) / 1_000).withStyle(ChatFormatting.GOLD));
		}
	}
}
