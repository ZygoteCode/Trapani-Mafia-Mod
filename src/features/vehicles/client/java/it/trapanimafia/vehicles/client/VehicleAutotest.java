package it.trapanimafia.vehicles.client;

import it.trapanimafia.client.test.ClientAutotest;
import it.trapanimafia.client.test.ClientAutotest.Step;
import it.trapanimafia.vehicles.VehicleEntity;
import it.trapanimafia.vehicles.VehicleKeyItem;
import it.trapanimafia.vehicles.VehicleType;
import it.trapanimafia.vehicles.VehiclesFeature;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.city.CityFeatures.Road;
import it.trapanimafia.world.geo.TrapaniGrid;
import net.minecraft.client.CameraType;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Extends the "city" autotest with driving: the keys call a small car on the seafront, the player gets in and
 * the real forward key is held down; the car must cover some distance along the road. Then the scooter and the
 * three-wheeler are called and shown.
 */
final class VehicleAutotest {
	private static int vehicleId = -1;
	private static Vec3 start = Vec3.ZERO;
	private static final java.util.Map<Integer, Vec3> trafficStart = new java.util.HashMap<>();

	private VehicleAutotest() {
	}

	private static ServerPlayer player(MinecraftServer s) {
		return s.getPlayerList().getPlayers().getFirst();
	}

	private static ServerPlayer p(MinecraftServer s) {
		return player(s);
	}

	/** Midpoint and heading (yaw) of the longest piece of a street. */
	private static double[] streetHeading(String name) {
		CityRepository.Loaded city = CityRepository.get();
		Road best = null;
		for (Road r : city.data().roads()) {
			if (name.equals(city.data().string(r.name())) && (best == null || r.line().lengthMetres() > best.line().lengthMetres())) {
				best = r;
			}
		}
		if (best == null || best.line().size() < 2) {
			return null;
		}
		int mid = Math.min(best.line().size() - 2, best.line().size() / 2);
		double ax = best.line().x(mid) / 10.0, az = best.line().z(mid) / 10.0;
		double bx = best.line().x(mid + 1) / 10.0, bz = best.line().z(mid + 1) / 10.0;
		float yaw = (float) Math.toDegrees(Math.atan2(-(bx - ax), bz - az));
		return new double[]{ax, az, yaw};
	}

	static void register() {
		List<Step> steps = new ArrayList<>();
		steps.add(ctx -> {
			ctx.mc.gui.setScreen(null);
			ctx.onServer(s -> {
				ServerPlayer p = player(s);
				double[] h = streetHeading("Lungomare Dante Alighieri");
				ctx.check(h != null, "seafront road found for the driving test");
				if (h == null) {
					return;
				}
				p.teleportTo(TrapaniWorld.level(s), h[0] + 0.5, it.trapanimafia.world.CityTerrain.standY(h[0] + 0.5, h[1] + 0.5), h[1] + 0.5, Set.of(), (float) h[2], 10f, true);
			});
			return true;
		});
		steps.add(ClientAutotest.waitTicks(60));
		steps.add(ctx -> {
			vehicleId = -1;
			ctx.onServer(s -> {
				ServerPlayer p = player(s);
				ItemStack keys = new ItemStack(VehiclesFeature.key(VehicleType.UTILITARIA));
				VehicleEntity v = VehicleKeyItem.summon(p, keys);
				ctx.check(v != null, "the keys call the small car");
				if (v != null) {
					ctx.check(VehicleKeyItem.summon(p, keys) != null && !v.isAlive(), "calling it again moves the same car (one car per keys)");
					VehicleEntity again = (VehicleEntity) p.level().getEntitiesOfClass(VehicleEntity.class, p.getBoundingBox().inflate(8),
							e -> !e.isParked() && !e.isTraffic()).stream().findFirst().orElse(null);
					ctx.check(again != null && p.getUUID().equals(again.owner()), "the car belongs to the player");
					if (again != null) {
						again.snapTo(p.getX(), p.getY(), p.getZ(), p.getYRot(), 0f);
						again.setYBodyRot(p.getYRot());
						ctx.check(p.startRiding(again), "the player gets in");
						vehicleId = again.getId();
						start = again.position();
					}
				}
			});
			return true;
		});
		steps.add(ClientAutotest.waitTicks(10));
		steps.add(ctx -> {
			ctx.check(ctx.mc.player != null && ctx.mc.player.getVehicle() instanceof VehicleEntity, "driving seat taken on the client");
			ctx.mc.options.keyUp.setDown(true);
			return true;
		});
		steps.add(ClientAutotest.waitTicks(70));
		steps.add(ctx -> {
			ctx.mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
			return true;
		});
		steps.add(ClientAutotest.waitTicks(10));
		steps.add(ctx -> {
			ctx.screenshot("26-utilitaria-sul-lungomare");
			ctx.mc.options.keyUp.setDown(false);
			ctx.onServer(s -> {
				var e = player(s).level().getEntity(vehicleId);
				double moved = e == null ? 0 : e.position().distanceTo(start);
				ctx.check(moved > 6, "the car drives along the road with the forward key: " + String.format("%.1f", moved) + " blocks");
			});
			return true;
		});
		steps.add(ClientAutotest.waitTicks(20));
		steps.add(ctx -> {
			ctx.onServer(s -> {
				ServerPlayer p = player(s);
				p.stopRiding();
				var e = p.level().getEntity(vehicleId);
				if (e instanceof VehicleEntity car) {
					car.discard();
				}
				p.teleportTo(TrapaniWorld.level(s), p.getX(), it.trapanimafia.world.CityTerrain.standY(p.getX(), p.getZ()), p.getZ(), Set.of(), p.getYRot(), 15f, true);
				VehicleEntity scooter = VehicleKeyItem.summon(p, new ItemStack(VehiclesFeature.key(VehicleType.MOTORINO)));
				p.teleportTo(TrapaniWorld.level(s), p.getX() - 2, it.trapanimafia.world.CityTerrain.standY(p.getX() - 2, p.getZ()), p.getZ(), Set.of(), p.getYRot() + 40f, 15f, true);
				VehicleEntity van = VehicleKeyItem.summon(p, new ItemStack(VehiclesFeature.key(VehicleType.MOTOCARRO)));
				ctx.check(scooter != null && van != null, "scooter and three-wheeler called");
			});
			return true;
		});
		steps.add(ClientAutotest.waitTicks(30));
		steps.add(ctx -> {
			ctx.screenshot("27-motorino-e-motocarro");
			ctx.mc.options.setCameraType(CameraType.FIRST_PERSON);
			// city traffic on a main road
			ctx.onServer(s -> {
				ServerPlayer p = player(s);
				p.stopRiding();
				double[] h = streetHeading("Via Giovanbattista Fardella");
				if (h != null) {
					p.teleportTo(TrapaniWorld.level(s), h[0] + 0.5, it.trapanimafia.world.CityTerrain.standY(h[0] + 0.5, h[1] + 0.5) + 5, h[1] + 0.5, Set.of(), (float) h[2], 20f, true);
					p.getAbilities().flying = true;
					p.onUpdateAbilities();
				}
			});
			return true;
		});
		steps.add(ClientAutotest.waitTicks(260));
		// traffic is born at random on the roads around: wait up to 25 more seconds for the first vehicle
		int[] waited = {0};
		steps.add(ctx -> {
			boolean[] any = {false};
			ctx.onServer(s -> any[0] = !player(s).level().getEntitiesOfClass(VehicleEntity.class, player(s).getBoundingBox().inflate(110),
					VehicleEntity::isTraffic).isEmpty());
			return any[0] || ++waited[0] > 500;
		});
		steps.add(ctx -> {
			ctx.onServer(s -> {
				ServerPlayer p = player(s);
				List<VehicleEntity> traffic = p.level().getEntitiesOfClass(VehicleEntity.class, p.getBoundingBox().inflate(110), VehicleEntity::isTraffic);
				ctx.check(!traffic.isEmpty(), "city traffic around the player: " + traffic.size() + " vehicles ("
						+ traffic.stream().filter(v -> v.kind() == VehicleType.AUTOBUS).count() + " buses)");
				trafficStart.clear();
				traffic.forEach(v -> trafficStart.put(v.getId(), v.position()));
			});
			return true;
		});
		steps.add(ClientAutotest.waitTicks(60));
		steps.add(ctx -> {
			ctx.screenshot("28-traffico-in-via-fardella");
			ctx.onServer(s -> {
				long moving = trafficStart.entrySet().stream().filter(e -> {
					var v = player(s).level().getEntity(e.getKey());
					return v != null && v.position().distanceTo(e.getValue()) > 2;
				}).count();
				ctx.check(trafficStart.isEmpty() || moving > 0, "traffic moves along the roads: " + moving + " of " + trafficStart.size());
				p(s).getAbilities().flying = false;
				p(s).onUpdateAbilities();
			});
			return true;
		});
		ClientAutotest.scenario("city", steps);
	}
}
