package it.trapanimafia.viaggi.client;

import it.trapanimafia.client.test.ClientAutotest;
import it.trapanimafia.client.test.ClientAutotest.Step;
import it.trapanimafia.viaggi.TrenoEntity;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.client.treno.TreniRenderer;
import it.trapanimafia.world.live.treno.Ferrovia;
import it.trapanimafia.world.live.treno.Treni;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/** The first train of the morning in the game: standing at the platform of Trapani, the player aboard with a ticket, off at Paceco. */
final class TrenoAutotest {
	private static TrenoEntity car;

	private TrenoAutotest() {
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
				s.getCommands().performPrefixedCommand(s.createCommandSourceStack().withEntity(p), "time set 23750"); // 5:45, the first train stands at the platform
				double[] at = Ferrovia.at(Treni.TRAPANI);
				double x = at[0] - at[3] * 3.2, z = at[1] + at[2] * 3.2;
				p.teleportTo(TrapaniWorld.level(s), x, it.trapanimafia.world.CityTerrain.standY(x, z), z, Set.of(), 0f, 5f, true);
			});
			return true;
		});
		steps.add(ctx -> {
			ctx.onServer(s -> car = player(s).level().getEntitiesOfClass(TrenoEntity.class, player(s).getBoundingBox().inflate(30)).stream().findFirst().orElse(null));
			if ((car == null || TreniRenderer.drawn() < 1) && ctx.stepTicks < 300) {
				return false;
			}
			ctx.check(car != null && TreniRenderer.drawn() >= 1, "the first train of the morning at the platform of Trapani, drawn: " + TreniRenderer.drawn());
			ctx.screenshot("166-treno-a-trapani");
			return true;
		});
		steps.add(ctx -> {
			ctx.onServer(s -> {
				ServerPlayer p = player(s);
				if (car != null) {
					s.getCommands().performPrefixedCommand(s.createCommandSourceStack().withEntity(p), "give @s trapani_mafia:biglietto_treno 1");
					car.interact(p, InteractionHand.MAIN_HAND, Vec3.ZERO);
				}
				ctx.check(p.getVehicle() instanceof TrenoEntity, "the player sits in the train with a ticket");
			});
			return true;
		});
		steps.add(ctx -> {
			boolean[] off = new boolean[1];
			ctx.onServer(s -> off[0] = !player(s).isPassenger());
			if (!off[0] && ctx.stepTicks < 3600) {
				if (ctx.stepTicks == 900) {
					ctx.screenshot("167-in-treno-tra-le-saline");
				}
				return false;
			}
			ctx.onServer(s -> {
				ServerPlayer p = player(s);
				ctx.check(Math.hypot(p.getX() - 3235, p.getZ() - 3007) < 60, "off the train at Paceco: " + Math.round(p.getX()) + ", " + Math.round(p.getZ()));
			});
			ctx.screenshot("168-stazione-di-paceco");
			return true;
		});
		ClientAutotest.scenario("city", steps);
	}
}
