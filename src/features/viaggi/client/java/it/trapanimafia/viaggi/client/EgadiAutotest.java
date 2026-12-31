package it.trapanimafia.viaggi.client;

import it.trapanimafia.client.test.ClientAutotest;
import it.trapanimafia.client.test.ClientAutotest.Step;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.CityWeather;
import it.trapanimafia.viaggi.AliscafoEntity;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.TrapaniWorld;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/** The hydrofoils for the Egadi in the game: one lying at its berth, the player on its stern deck, out of the harbour the day on the islands, back on the quay with a postcard. */
final class EgadiAutotest {
	private static AliscafoEntity deck;
	/** How long one has been at sea. */
	private static int sea;

	private EgadiAutotest() {
	}

	private static ServerPlayer player(MinecraftServer s) {
		return s.getPlayerList().getPlayers().getFirst();
	}

	static void register() {
		List<Step> steps = new ArrayList<>();
		steps.add(ctx -> {
			ctx.onServer(s -> {
				ServerPlayer p = player(s);
				p.stopRiding();
				long day = CityCalendar.day(s.overworld().getOverworldClockTime()) + 1;
				CityWeather.force(day, CityWeather.Wind.CALMO);
				s.getCommands().performPrefixedCommand(s.createCommandSourceStack().withEntity(p), "time set " + (day * 24_000 + 2750)); // 8:45, the hydrofoil of nine o'clock is in
				sea = 0;
				p.teleportTo(TrapaniWorld.level(s), -127.5, CityTerrain.standY(-127.5, 488), 488, Set.of(), -90f, 10f, true);
			});
			return true;
		});
		steps.add(ctx -> {
			ctx.onServer(s -> deck = player(s).level().getEntitiesOfClass(AliscafoEntity.class, player(s).getBoundingBox().inflate(30)).stream().findFirst().orElse(null));
			if (deck == null && ctx.stepTicks < 300) {
				return false;
			}
			ctx.check(deck != null, "a hydrofoil lies at its berth, and one can get on it");
			ctx.screenshot("163-aliscafo-ormeggiato");
			return true;
		});
		steps.add(ctx -> {
			ctx.onServer(s -> {
				ServerPlayer p = player(s);
				if (deck != null) {
					s.getCommands().performPrefixedCommand(s.createCommandSourceStack().withEntity(p), "give @s trapani_mafia:biglietto_egadi 1");
					deck.interact(p, InteractionHand.MAIN_HAND, Vec3.ZERO);
				}
				ctx.check(p.getVehicle() instanceof AliscafoEntity, "the player sits on the stern deck with a ticket");
			});
			return true;
		});
		steps.add(ctx -> {
			boolean away = ctx.mc.gui.screen() instanceof GitaScreen;
			ctx.stepTicks = 0; // out of the harbour it takes more than the two minutes of a step
			if (!away && ++sea < 3600) {
				if (sea == 600) {
					ctx.screenshot("164-aliscafo-in-mare");
				}
				return false;
			}
			ctx.check(away, "out of the harbour, the day on the Egadi begins");
			return true;
		});
		steps.add(ClientAutotest.waitTicks(50)); // the page is drawn, and read: whether the words lie on one another
		steps.add(ctx -> {
			ctx.screenshot("165-una-giornata-alle-egadi");
			return true;
		});
		steps.add(ClientAutotest.waitTicks(5));
		steps.add(ctx -> {
			if (ctx.mc.gui.screen() instanceof GitaScreen page) {
				page.onClose();
			}
			return true;
		});
		steps.add(ClientAutotest.waitTicks(200));
		steps.add(ctx -> {
			ctx.screenshot("165b-favignana-dal-molo");
			ctx.onServer(s -> {
				ServerPlayer p = player(s);
				boolean card = p.getInventory().contains(new net.minecraft.world.item.ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(it.trapanimafia.core.TrapaniIds.id("cartolina_favignana"))));
				ctx.check(!p.isPassenger() && Math.hypot(p.getX() + 16780, p.getZ() - 9028) < 40 && card, "on the quay of Favignana, for real, with its postcard");
			});
			return true;
		});
		ClientAutotest.scenario("city", steps);
	}
}
