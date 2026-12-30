package it.trapanimafia.vehicles.client;

import it.trapanimafia.client.test.ClientAutotest;
import it.trapanimafia.client.test.ClientAutotest.Step;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.DailyEvents;
import it.trapanimafia.vehicles.LineBuses;
import it.trapanimafia.vehicles.VehicleEntity;
import it.trapanimafia.vehicles.VehicleType;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.signals.Linee;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

/** Autotest of the buses of the real lines: lines ready, a bus of a line comes to the player and drives on, the terminal, the small bus of the old town. */
final class BusAutotest {
	private static VehicleEntity bus;
	private static Vec3 seenAt;

	private BusAutotest() {
	}

	private static ServerPlayer player(MinecraftServer s) {
		return s.getPlayerList().getPlayers().getFirst();
	}

	private static void go(MinecraftServer s, double x, double z, float yaw, float pitch) {
		ServerPlayer p = player(s);
		p.stopRiding();
		p.teleportTo(TrapaniWorld.level(s), x, it.trapanimafia.world.CityTerrain.standY(x, z), z, Set.of(), yaw, pitch, true);
	}

	/** The terminal with the buses in their bays, the car park beside it, and the small bus in the old town. */
	private static void terminal(List<Step> steps) {
		steps.add(ctx -> {
			ctx.onServer(s -> {
				s.getCommands().performPrefixedCommand(s.createCommandSourceStack(), "time set 3500");
				go(s, 1192, 330, 0f, 0f); // they take their places while nobody is near
			});
			return true;
		});
		steps.add(ctx -> {
			int[] standing = new int[1];
			ctx.onServer(s -> standing[0] = LineBuses.get().standing());
			if (standing[0] < 3 && ctx.stepTicks < 500) {
				return false;
			}
			ctx.check(standing[0] >= 3, "buses in the bays of the terminal: " + standing[0]);
			ctx.onServer(s -> {
				long cars = player(s).level().getEntitiesOfClass(VehicleEntity.class, player(s).getBoundingBox().inflate(60), VehicleEntity::isParked).size();
				ctx.check(cars >= 10, "cars in the stalls of the car park: " + cars);
				go(s, 1194.5, 338.5, -60f, 8f);
			});
			return true;
		});
		steps.add(ClientAutotest.waitTicks(60));
		steps.add(ctx -> {
			ctx.screenshot("147-il-parcheggio");
			ctx.onServer(s -> go(s, 1206.5, 418.5, -30f, 6f));
			return true;
		});
		steps.add(ClientAutotest.waitTicks(60));
		steps.add(ctx -> {
			ctx.screenshot("146-il-terminal");
			ctx.onServer(s -> {
				s.getCommands().performPrefixedCommand(s.createCommandSourceStack(), "time set 2500");
				Linee.Linea l = Linee.of("10");
				double[] at = l.route.get(l.route.size() / 2);
				go(s, at[0], at[1], 0f, 8f);
			});
			return true;
		});
		steps.add(ctx -> {
			VehicleEntity[] small = new VehicleEntity[1];
			ctx.onServer(s -> {
				ServerPlayer p = player(s);
				small[0] = p.level().getEntitiesOfClass(VehicleEntity.class, p.getBoundingBox().inflate(26), v -> v.kind() == VehicleType.MINIBUS).stream().findFirst().orElse(null);
				if (small[0] != null) {
					float yaw = (float) Math.toDegrees(Math.atan2(-(small[0].getX() - p.getX()), small[0].getZ() - p.getZ()));
					p.teleportTo(TrapaniWorld.level(s), p.getX(), p.getY(), p.getZ(), Set.of(), yaw, 8f, true);
				}
			});
			if (small[0] == null && ctx.stepTicks < 1500) {
				return false;
			}
			ctx.check(small[0] != null, "the small electric bus in the old town" + (small[0] == null ? "" : ": " + small[0].sign()));
			return true;
		});
		steps.add(ClientAutotest.waitTicks(4));
		steps.add(ctx -> {
			ctx.screenshot("148-il-pollicino");
			return true;
		});
	}

	static void register() {
		List<Step> steps = new ArrayList<>();
		steps.add(ctx -> {
			boolean[] ready = new boolean[1];
			ctx.onServer(s -> ready[0] = !LineBuses.get().lines().isEmpty());
			if (!ready[0] && ctx.stepTicks < 400) {
				return false;
			}
			ctx.onServer(s -> {
				ctx.check(LineBuses.get().lines().size() == Linee.all().size(), "real bus lines with a driving route: " + LineBuses.get().lines().size());
				ServerPlayer p = player(s);
				p.stopRiding();
				// a working day like any other, a little before the bus is due
				long d = CityCalendar.day(s.overworld().getOverworldClockTime());
				while (CityCalendar.weekday(d) < 1 || CityCalendar.weekday(d) > 3 || CityCalendar.holiday(d) || DailyEvents.of(d) != DailyEvents.Event.NONE) {
					d++;
				}
				long day = d;
				// the middle of the line, among the ten longest, that has a bus there soonest
				LineBuses.get().lines().stream().sorted(Comparator.comparingInt(l -> -l.route().size())).limit(10).filter(l -> l.linea().next(day, 8, l.scheduled(l.along()[l.route().size() / 2])) >= 0)
						.min(Comparator.comparingInt(l -> l.linea().next(day, 8, l.scheduled(l.along()[l.route().size() / 2])))).ifPresent(l -> {
					double[] mid = l.route().get(l.route().size() / 2);
					int wait = l.linea().next(day, 8, l.scheduled(l.along()[l.route().size() / 2]));
					ctx.log("line " + l.label() + ": due in " + wait + " minutes, seen " + LineBuses.LEAD + " before");
					s.getCommands().performPrefixedCommand(s.createCommandSourceStack().withEntity(p), "time set " + (day * 24000 + 2000 + (long) (Math.max(0, wait - LineBuses.LEAD) * LineBuses.TICKS_A_MINUTE)));
					p.teleportTo(TrapaniWorld.level(s), mid[0] + 0.5, it.trapanimafia.world.CityTerrain.standY(mid[0] + 0.5, mid[1] + 0.5), mid[1] + 0.5, Set.of(), 0f, 10f, true);
				});
			});
			return true;
		});
		steps.add(ctx -> {
			ctx.onServer(s -> {
				ServerPlayer p = player(s);
				bus = p.level().getEntitiesOfClass(VehicleEntity.class, p.getBoundingBox().inflate(150),
						v -> v.kind().bus() && LineBuses.get().lineOf(v) != null).stream().findFirst().orElse(null);
			});
			if (bus == null && ctx.stepTicks < 600) {
				return false;
			}
			ctx.check(bus != null, "a bus of a real line comes towards the player" + (bus == null ? "" : ": line " + LineBuses.get().lineOf(bus)));
			if (bus != null) {
				seenAt = bus.position();
				ctx.check(bus.sign().startsWith(LineBuses.get().lineOf(bus) + " "), "the number and the end of the line over the windscreen: " + bus.sign());
				ctx.check(!bus.getPassengers().isEmpty(), "people aboard at eight in the morning: " + bus.getPassengers().size());
			}
			return true;
		});
		steps.add(ClientAutotest.waitTicks(300));
		steps.add(ctx -> {
			ctx.onServer(s -> {
				if (bus == null) {
					return;
				}
				ServerPlayer p = player(s);
				ctx.check(!bus.isRemoved(), "the line bus is still on its way near the player (left so far: " + LineBuses.get().removals() + ")");
				double moved = bus.isRemoved() ? -1 : bus.position().distanceTo(seenAt);
				ctx.check(moved > 5, String.format("the line bus drives along its route: %.0f blocks", moved));
				if (!bus.isRemoved()) {
					float yaw = (float) Math.toDegrees(Math.atan2(-(bus.getX() - p.getX()), bus.getZ() - p.getZ()));
					p.teleportTo(TrapaniWorld.level(s), p.getX(), p.getY(), p.getZ(), Set.of(), yaw, 8f, true);
				}
			});
			return true;
		});
		steps.add(ClientAutotest.waitTicks(10));
		steps.add(ctx -> {
			ctx.screenshot("43-autobus-di-linea");
			// the pole of the nearest real stop, with the numbers of its lines
			ctx.onServer(s -> {
				ServerPlayer p = player(s);
				var level = TrapaniWorld.level(s);
				var city = it.trapanimafia.world.CityRepository.get();
				var near = it.trapanimafia.world.signals.BusStops.of(city.data(), city.index()).stream()
						.filter(st -> !st.lines().isEmpty())
						.sorted(Comparator.comparingDouble(st -> Math.hypot(st.signX() - p.getX(), st.signZ() - p.getZ())))
						.limit(5).toList();
				ctx.check(!near.isEmpty(), "bus stops with the numbers of their lines");
				String found = "";
				for (var stop : near) {
					// a pole can be missing where a lamp post or a tree already stood
					var pos = new net.minecraft.core.BlockPos(stop.signX(), it.trapanimafia.world.CityTerrain.standY(stop.signX(), stop.signZ()), stop.signZ());
					level.getChunk(pos);
					// the sign is the third block of the pole
					if (level.getBlockEntity(pos.above(2)) instanceof it.trapanimafia.arredi.ScrittaEntity sign && !sign.lines().isEmpty()) {
						found = String.join(" ", sign.lines()) + String.format(" (%.0f blocks away)", Math.hypot(stop.signX() - p.getX(), stop.signZ() - p.getZ()));
						break;
					}
				}
				ctx.check(!found.isEmpty(), "a stop pole with its lines near the bus line: " + (found.isEmpty() ? "none among the 5 nearest" : found));
			});
			return true;
		});
		terminal(steps);
		ClientAutotest.scenario("city", steps);
	}
}
