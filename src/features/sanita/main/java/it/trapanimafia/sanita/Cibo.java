package it.trapanimafia.sanita;

import com.mojang.serialization.Codec;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.DelMondo;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * The day on the food one carries (phase 27 [OS-29]): what spoils remembers since which day one has it; in a refrigerator the days do not go by. Whoever eats something old is unwell some hours later, and
 * reads why on the paper of the hospital. Server thread.
 */
public final class Cibo {
	private static final String PRESO = "preso";

	/** What somebody is eating now; what is still to come of what they have eaten. */
	private record Boccone(String item, long days) {
	}

	private record Dopo(double ora, String condizione) {
	}

	private static DelMondo<Map<String, Long>> frighi;
	private static final Map<UUID, Boccone> IN_BOCCA = new HashMap<>();
	private static final Map<UUID, Map<String, Integer>> MANGIATI = new HashMap<>();
	private static final Map<UUID, Dopo> DOPO = new HashMap<>();
	private static final int FRIGHI = 200;

	private Cibo() {
	}

	static void register() {
		frighi = new DelMondo<>("sanita_frighi", Codec.unboundedMap(Codec.STRING, Codec.LONG), Map.of());
		it.trapanimafia.usi.Mobili.frigo = Cibo::frigo;
	}

	static void clear() {
		IN_BOCCA.clear();
		MANGIATI.clear();
		DOPO.clear();
	}

	static String id(ItemStack stack) {
		return stack.isEmpty() ? "" : BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
	}

	/** Since which day one has it; {@link Long#MIN_VALUE} when it is not written. */
	public static long preso(ItemStack stack) {
		CustomData d = stack.get(DataComponents.CUSTOM_DATA);
		return d == null ? Long.MIN_VALUE : d.copyTag().getLongOr(PRESO, Long.MIN_VALUE);
	}

	private static void segna(ItemStack stack, long day) {
		CompoundTag tag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
		tag.putLong(PRESO, day);
		stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
	}

	/** Every tick. */
	static void tick(ServerLevel city) {
		long clock = city.getServer().overworld().getOverworldClockTime(), day = CityCalendar.day(clock);
		double now = day * 24.0 + CityCalendar.hour(clock);
		for (ServerPlayer p : city.players()) {
			if (p.isUsingItem() && QualitaCibo.deperibile(id(p.getUseItem()))) {
				long since = preso(p.getUseItem());
				IN_BOCCA.put(p.getUUID(), new Boccone(id(p.getUseItem()), since == Long.MIN_VALUE ? 0 : Math.max(0, day - since)));
			}
			Boccone b = IN_BOCCA.get(p.getUUID());
			if (b != null) {
				int many = p.getStats().getValue(Stats.ITEM_USED.get(BuiltInRegistries.ITEM.getValue(net.minecraft.resources.Identifier.parse(b.item))));
				Integer had = MANGIATI.computeIfAbsent(p.getUUID(), k -> new HashMap<>()).put(b.item, many);
				if (had != null && many > had) {
					IN_BOCCA.remove(p.getUUID());
					mangiato(p, b, now);
				}
			}
			Dopo d = DOPO.get(p.getUUID());
			if (d != null && now >= d.ora) {
				DOPO.remove(p.getUUID());
				SaluteServer.ammala(p, d.condizione);
			}
			if (city.getGameTime() % 100 == 37) {
				zaino(p, day);
			}
		}
	}

	private static void mangiato(ServerPlayer p, Boccone b, double now) {
		if (p.isCreative() || p.getRandom().nextDouble() >= QualitaCibo.rischio(b.item, b.days)) {
			return;
		}
		p.sendOverlayMessage(Component.translatable("trapani_mafia.cibo.sapore").withStyle(ChatFormatting.YELLOW));
		DOPO.putIfAbsent(p.getUUID(), new Dopo(now + 0.8 + p.getRandom().nextDouble() * 1.6, QualitaCibo.malanno(b.item, b.days, p.getRandom().nextDouble())));
	}

	/** Writes the day on what has none, and puts together what is of the same day. */
	private static void zaino(ServerPlayer p, long day) {
		var bag = p.getInventory();
		for (int k = 0; k < bag.getContainerSize(); k++) {
			ItemStack s = bag.getItem(k);
			if (!QualitaCibo.deperibile(id(s)) || s == p.getUseItem()) {
				continue;
			}
			if (preso(s) == Long.MIN_VALUE) {
				segna(s, day);
			}
			for (int j = 0; j < k && !s.isEmpty(); j++) {
				ItemStack o = bag.getItem(j);
				if (o != p.getUseItem() && ItemStack.isSameItemSameComponents(o, s) && o.getCount() < o.getMaxStackSize()) {
					int moved = Math.min(s.getCount(), o.getMaxStackSize() - o.getCount());
					o.grow(moved);
					s.shrink(moved);
				}
			}
		}
	}

	/** A refrigerator is opened: for what has been in it since the last time the days have not gone by. */
	private static void frigo(ServerLevel level, BlockPos at, Container inside) {
		long day = CityCalendar.day(level.getServer().overworld().getOverworldClockTime());
		String key = at.getX() + "," + at.getY() + "," + at.getZ();
		Map<String, Long> known = frighi.di(level.getServer());
		Long before = known.get(key);
		if (before != null && before < day) {
			for (int k = 0; k < inside.getContainerSize(); k++) {
				ItemStack s = inside.getItem(k);
				long since = QualitaCibo.deperibile(id(s)) ? preso(s) : Long.MIN_VALUE;
				if (since != Long.MIN_VALUE) {
					segna(s, Math.min(day, since + day - before));
				}
			}
			inside.setChanged();
		}
		if (before == null || before != day) {
			Map<String, Long> next = new HashMap<>(known);
			next.put(key, day);
			if (next.size() > FRIGHI) {
				next.entrySet().stream().min(Map.Entry.comparingByValue()).map(Map.Entry::getKey).ifPresent(next::remove);
			}
			frighi.salva(level.getServer(), Map.copyOf(next));
		}
	}
}
