package it.trapanimafia.justice;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.Programme;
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
import net.minecraft.world.item.component.ItemLore;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Acts served by hand (phase 16 [NC-78]): the notice of the end of the investigation does not only ring on the phone. A court clerk walks from the
 * courthouse to wherever the player is and hands over the paper; who cannot be found within an hour and a half gets it «per compiuta giacenza», left at
 * the office and valid all the same.
 */
final class Notifica {
	static final double WAIT = 1.5;

	/** A paper on its way: who carries it, to whom, the act, and where the player was last seen. */
	static final class Consegna {
		final UUID clerk, player;
		final String act;
		final Object[] args;
		final long day;
		final double until;
		volatile int x, z;

		Consegna(UUID clerk, UUID player, String act, Object[] args, long day, double until, int x, int z) {
			this.clerk = clerk;
			this.player = player;
			this.act = act;
			this.args = args;
			this.day = day;
			this.until = until;
			this.x = x;
			this.z = z;
		}
	}

	private static final List<Consegna> ON_THE_WAY = new CopyOnWriteArrayList<>();

	private Notifica() {
	}

	static void register() {
		Programme.register(Notifica::duty);
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % 40 == 31 && !ON_THE_WAY.isEmpty()) {
				tick(server);
			}
		});
	}

	/** Sends an act by hand: the paper's name is {@code trapani_mafia.atto.<act>}, its lines {@code .riga1}, {@code .riga2} with the arguments. */
	static void send(ServerPlayer p, String act, Object... args) {
		List<UUID> clerks = Ruoli.with("cancelliere");
		long clock = p.level().getOverworldClockTime();
		double hour = CityCalendar.hour(clock);
		if (clerks.isEmpty() || hour + WAIT >= 24) {
			hand(p, act, args, null);
			return;
		}
		UUID clerk = clerks.get(Math.floorMod(p.getUUID().hashCode(), clerks.size()));
		ON_THE_WAY.add(new Consegna(clerk, p.getUUID(), act, args, CityCalendar.day(clock), hour + WAIT, p.getBlockX(), p.getBlockZ()));
		p.sendSystemMessage(Component.translatable("trapani_mafia.atto.in_arrivo").withStyle(ChatFormatting.GRAY));
	}

	private static Programme.Duty duty(Resident r, long day, double hour) {
		for (Consegna c : ON_THE_WAY) {
			if (c.clerk.equals(r.id()) && c.day == day && hour < c.until) {
				return new Programme.Duty(Activity.WORK, c.x + 1, c.z);
			}
		}
		return null;
	}

	/** The paper itself: the act, the office, who served it. */
	static ItemStack paper(String act, Object[] args, String clerk) {
		ItemStack paper = new ItemStack(Items.PAPER);
		paper.set(DataComponents.CUSTOM_NAME, Component.translatable("trapani_mafia.atto." + act).withStyle(ChatFormatting.WHITE));
		paper.set(DataComponents.LORE, new ItemLore(List.of(
				Component.translatable("trapani_mafia.atto." + act + ".riga1", args).withStyle(ChatFormatting.GRAY),
				Component.translatable("trapani_mafia.atto." + act + ".riga2", args).withStyle(ChatFormatting.GRAY),
				clerk == null ? Component.translatable("trapani_mafia.atto.giacenza").withStyle(ChatFormatting.DARK_GRAY)
						: Component.translatable("trapani_mafia.atto.ufficiale", clerk).withStyle(ChatFormatting.DARK_GRAY))));
		return paper;
	}

	private static void hand(ServerPlayer p, String act, Object[] args, String clerk) {
		ItemStack paper = paper(act, args, clerk);
		if (!p.getInventory().add(paper)) {
			p.drop(paper, false, net.minecraft.util.Prediction.SERVER_ONLY);
		}
		p.sendSystemMessage(Component.translatable(clerk == null ? "trapani_mafia.atto.consegnato_giacenza" : "trapani_mafia.atto.consegnato",
				Component.translatable("trapani_mafia.atto." + act), clerk == null ? "" : clerk).withStyle(ChatFormatting.GOLD));
	}

	private static void tick(MinecraftServer server) {
		ServerLevel city = TrapaniWorld.level(server);
		if (city == null) {
			return;
		}
		long clock = city.getOverworldClockTime(), day = CityCalendar.day(clock);
		double hour = CityCalendar.hour(clock);
		for (Consegna c : ON_THE_WAY) {
			ServerPlayer p = server.getPlayerList().getPlayer(c.player);
			if (c.day != day || hour >= c.until) {
				ON_THE_WAY.remove(c);
				if (p != null) {
					hand(p, c.act, c.args, null);
				}
				continue;
			}
			if (p == null || p.level() != city) {
				continue;
			}
			c.x = p.getBlockX();
			c.z = p.getBlockZ();
			List<CittadinoEntity> near = city.getEntitiesOfClass(CittadinoEntity.class, p.getBoundingBox().inflate(3), e -> c.clerk.equals(e.residentId()));
			if (!near.isEmpty()) {
				ON_THE_WAY.remove(c);
				Resident clerk = ResidentsFeature.resident(c.clerk);
				hand(p, c.act, c.args, clerk == null ? "" : clerk.fullName());
			}
		}
	}
}
