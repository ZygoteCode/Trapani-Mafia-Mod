package it.trapanimafia.investigation;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.world.TrapaniWorld;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemLore;

import java.util.List;
import java.util.Optional;

/**
 * The interception decree as a paper (phase 13 [12]; procedure only): when the third lead comes in, the prosecutor asks and the GIP authorises the listening
 * for fifteen days. The player gets the decree with its number, the case and the day it expires; every morning while it holds the listening brings one
 * lead that was missing, until it expires. Nothing on how listening is done: the paper, the dates, and what the case gains.
 */
final class Decreto {
	static final int DAYS = 15;
	static final double MORNING = 9;

	private Decreto() {
	}

	static void register() {
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % 200 == 91) {
				tick(server);
			}
		});
	}

	/** The decree's number in the register of the Procura, from the case. */
	static String number(InvestigationCase c, long day) {
		return Math.floorMod(c.id().hashCode(), 900) + 100 + "/" + Math.floorMod(day / CityCalendar.CYCLE, 100) + " R.G.N.R.";
	}

	/** Whether a decree issued on a day still holds on another: fifteen days, the first included. */
	static boolean valid(long issued, long day) {
		return day >= issued && day < issued + DAYS;
	}

	static void issue(ServerPlayer p, InvestigationCase c) {
		long day = CityCalendar.day(p.level().getOverworldClockTime());
		ItemStack paper = new ItemStack(Items.PAPER);
		paper.set(DataComponents.CUSTOM_NAME, Component.translatable("trapani_mafia.decreto.nome").withStyle(ChatFormatting.WHITE));
		paper.set(DataComponents.LORE, new ItemLore(List.of(
				Component.translatable("trapani_mafia.decreto.procura").withStyle(ChatFormatting.GRAY),
				Component.translatable("trapani_mafia.decreto.numero", number(c, day)).withStyle(ChatFormatting.GRAY),
				Component.translatable("trapani_mafia.decreto.caso", InvestigationService.title(c)).withStyle(ChatFormatting.GRAY),
				Component.translatable("trapani_mafia.decreto.durata", DAYS, day + DAYS - 1).withStyle(ChatFormatting.GOLD))));
		var tag = new net.minecraft.nbt.CompoundTag();
		tag.putString("decreto_caso", c.id());
		tag.putLong("decreto_giorno", day);
		paper.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
		if (!p.getInventory().add(paper)) {
			p.drop(paper, false, net.minecraft.util.Prediction.SERVER_ONLY);
		}
		p.sendSystemMessage(Component.translatable("trapani_mafia.decreto.firmato", DAYS).withStyle(ChatFormatting.GOLD));
	}

	/** Whether the player carries a decree for the case that still holds on that day (the teams that listen ask for it, phase 13 [11]). */
	static boolean holds(ServerPlayer p, String caseId, long day) {
		return carried(p, caseId).map(issued -> valid(issued, day)).orElse(false);
	}

	/** The decree the player carries for a case: the day it was issued, if any. */
	private static Optional<Long> carried(ServerPlayer p, String caseId) {
		for (ItemStack s : p.getInventory().getNonEquipmentItems()) {
			CustomData data = s.get(DataComponents.CUSTOM_DATA);
			if (s.is(Items.PAPER) && data != null) {
				var tag = data.copyTag();
				if (caseId.equals(tag.getStringOr("decreto_caso", ""))) {
					return Optional.of(tag.getLongOr("decreto_giorno", Long.MIN_VALUE));
				}
			}
		}
		return Optional.empty();
	}

	private static long lastMorning = Long.MIN_VALUE;

	private static void tick(MinecraftServer server) {
		ServerLevel city = TrapaniWorld.level(server);
		if (city == null) {
			return;
		}
		long clock = city.getOverworldClockTime(), day = CityCalendar.day(clock);
		if (CityCalendar.hour(clock) < MORNING || lastMorning == day) {
			return;
		}
		lastMorning = day;
		for (ServerPlayer p : server.getPlayerList().getPlayers()) {
			InvestigationCase c = InvestigationService.data(p).current().orElse(null);
			if (c == null || !InvestigationCase.OPEN.equals(c.status())) {
				continue;
			}
			Optional<Long> issued = carried(p, c.id());
			if (issued.isEmpty()) {
				continue;
			}
			if (!valid(issued.get(), day)) {
				if (day == issued.get() + DAYS) {
					p.sendSystemMessage(Component.translatable("trapani_mafia.decreto.scaduto").withStyle(ChatFormatting.GRAY));
				}
				continue;
			}
			c.leads().stream().filter(l -> !l.found()).findFirst().ifPresent(l -> {
				p.sendSystemMessage(Component.translatable("trapani_mafia.decreto.ascolti").withStyle(ChatFormatting.DARK_AQUA));
				InvestigationService.discover(p, c, l);
			});
		}
	}
}
