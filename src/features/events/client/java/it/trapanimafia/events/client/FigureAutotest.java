package it.trapanimafia.events.client;

import it.trapanimafia.client.test.ClientAutotest;
import it.trapanimafia.client.test.ClientAutotest.Step;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.CityWeather;
import it.trapanimafia.core.DailyEvents;
import it.trapanimafia.personaggi.capi.Capi;
import it.trapanimafia.personaggi.capi.Capo;
import it.trapanimafia.personaggi.capi.CapoEntity;
import it.trapanimafia.personaggi.client.GazzettaScreen;
import it.trapanimafia.personaggi.giornale.Gazzetta;
import it.trapanimafia.personaggi.vita.Maresciallo;
import it.trapanimafia.personaggi.vita.PanaruEntity;
import it.trapanimafia.personaggi.vita.Sportello;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.gen.Ruoli;
import it.trapanimafia.residents.model.Abito;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.vehicles.VehicleEntity;
import it.trapanimafia.vehicles.VehicleType;
import it.trapanimafia.vehicles.VehiclesFeature;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.signals.Incroci;
import it.trapanimafia.world.signals.Premises;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

import static it.trapanimafia.events.client.TownAutotest.about;
import static it.trapanimafia.events.client.TownAutotest.at;
import static it.trapanimafia.events.client.TownAutotest.day;
import static it.trapanimafia.events.client.TownAutotest.go;
import static it.trapanimafia.events.client.TownAutotest.player;
import static it.trapanimafia.events.client.TownAutotest.run;

/**
 * Autotest of the figures of Trapani (phase 15, P-01…P-28): the eleven bosses in a row and the four at their table, the officer at the crossing, the maresciallo at his desk, the
 * antiracket desk, the lady and her basket, the street vendor, the newspaper, and the vehicles by day, at night and from the driver's seat.
 */
final class FigureAutotest {
	private static final List<VehicleEntity> PARKED = new ArrayList<>();
	private static long clock;
	private static int[] spot;

	private FigureAutotest() {
	}

	static void add(List<Step> steps) {
		bosses(steps);
		meeting(steps);
		officer(steps);
		offices(steps);
		basket(steps);
		vendor(steps);
		newspaper(steps);
		vehicles(steps);
		steps.add(ctx -> {
			ctx.mc.gui.setScreen(null);
			ctx.onServer(s -> {
				CityWeather.force(-1, CityWeather.Wind.CALMO);
				run(s, "time set " + clock);
			});
			return true;
		});
		steps.add(ClientAutotest.waitTicks(40));
	}

	private static long ordinary(MinecraftServer s) {
		return day(s, d -> DailyEvents.of(d) == DailyEvents.Event.NONE && !DailyEvents.feast(d) && !DailyEvents.market(d) && !CityCalendar.quiet(d) && !CityCalendar.holiday(d) && CityCalendar.weekday(d) < 5);
	}

	/** Goes to an hour of an ordinary working day without wind. */
	private static void ordinary(MinecraftServer s, double hour) {
		long day = ordinary(s);
		CityWeather.force(day, CityWeather.Wind.CALMO);
		at(s, day, hour);
	}

	private static void bosses(List<Step> steps) {
		for (boolean province : new boolean[] {false, true}) {
			steps.add(ctx -> {
				ctx.mc.gui.setScreen(null);
				ctx.onServer(s -> {
					if (!province) {
						clock = s.overworld().getOverworldClockTime();
						ordinary(s, 11);
					}
					go(s, 358.5, -73.5, 208f, 2f);
				});
				return true;
			});
			steps.add(ClientAutotest.waitTicks(120));
			steps.add(ctx -> {
				ctx.onServer(s -> {
					ServerPlayer p = player(s);
					List<Capo> row = java.util.Arrays.stream(Capo.values()).filter(c -> c.province() == province).toList();
					Vec3 ahead = p.position().add(p.getLookAngle().multiply(1, 0, 1).normalize().scale(5.5)), side = p.getLookAngle().multiply(1, 0, 1).normalize().yRot((float) (-Math.PI / 2));
					int there = 0;
					for (int k = 0; k < row.size(); k++) {
						Vec3 to = ahead.add(side.scale((k - (row.size() - 1) / 2.0) * 1.5));
						CapoEntity e = Capi.summon(TrapaniWorld.level(s), row.get(k), new Vec3(to.x, CityTerrain.standY(to.x, to.z), to.z), p.getYRot() + 180);
						if (e != null) {
							e.setNoAi(true);
							e.gesture(0);
							there++;
						}
					}
					ctx.check(there == row.size(), "the bosses of the " + (province ? "province" : "town") + " in a row: " + there);
				});
				return true;
			});
			steps.add(ClientAutotest.waitTicks(18));
			steps.add(ctx -> {
				ctx.screenshot(province ? "121-i-sette-della-provincia" : "120-i-quattro-capi-di-trapani");
				ctx.onServer(s -> java.util.Arrays.stream(Capo.values()).map(Capi::about).filter(java.util.Objects::nonNull).forEach(CapoEntity::discard));
				return true;
			});
		}
	}

	private static void meeting(List<Step> steps) {
		steps.add(ctx -> {
			ctx.onServer(s -> {
				ServerPlayer p = player(s);
				ctx.check(Capi.meet(TrapaniWorld.level(s), 361, -79, 20 * 60), "the families meet at their table");
				go(s, 358.5, -73.5, 208f, 6f);
			});
			return true;
		});
		steps.add(ClientAutotest.waitTicks(260));
		steps.add(ctx -> {
			ctx.onServer(s -> {
				long sitting = List.of(Capo.GERLANDO, Capo.SARO, Capo.NINNI, Capo.CONCETTA).stream().filter(c -> Capi.about(c) != null).count();
				ctx.check(sitting == 4, "the four of them are there: " + sitting);
			});
			ctx.screenshot("122-la-riunione-delle-famiglie");
			ctx.onServer(s -> java.util.Arrays.stream(Capo.values()).map(Capi::about).filter(java.util.Objects::nonNull).forEach(CapoEntity::discard));
			return true;
		});
	}

	private static void officer(List<Step> steps) {
		steps.add(ctx -> {
			ctx.onServer(s -> {
				ordinary(s, 8);
				CityRepository.Loaded city = CityRepository.get();
				Incroci.Incrocio c = Incroci.of(city.data(), city.index()).getFirst();
				spot = new int[] {c.x(), c.z()};
				go(s, c.x() + 0.5 + c.ax() * 8, c.z() + 0.5 + c.az() * 8, (float) (Math.atan2(c.ax(), -c.az()) * 180 / Math.PI), 4f);
			});
			return true;
		});
		steps.add(ClientAutotest.waitTicks(500));
		steps.add(ctx -> {
			ctx.onServer(s -> {
				List<CittadinoEntity> there = about(s, 24, r -> true).stream().filter(e -> e.occasion() == Abito.VIGILE && Math.hypot(e.getX() - spot[0] - 0.5, e.getZ() - spot[1] - 0.5) < 2).toList();
				ctx.check(there.size() == 1, "the officer is in the middle of the crossing at eight: " + there.size());
			});
			ctx.screenshot("123-il-vigile-all-incrocio");
			return true;
		});
	}

	/** Puts the player before a place to work, looking at who is there. */
	private static void before(MinecraftServer s, Premises.Spot post) {
		player(s).teleportTo(TrapaniWorld.level(s), post.x() + 0.5 + post.dx() * 2.4, post.y(), post.z() + 0.5 + post.dz() * 2.4, java.util.Set.of(), post.yaw() + 180, 12f, true);
	}

	private static void offices(List<Step> steps) {
		steps.add(ctx -> {
			ctx.onServer(s -> {
				ordinary(s, 10);
				Resident chief = ResidentsFeature.role(Ruoli.MARESCIALLO);
				ctx.check(chief != null, "Maresciallo Lo Cascio lives in the census");
				if (chief != null) {
					go(s, chief.work().x() + 0.5, chief.work().z() + 0.5, 0f, 0f);
				}
			});
			return true;
		});
		steps.add(ClientAutotest.waitTicks(260));
		steps.add(ctx -> {
			ctx.onServer(s -> {
				Resident chief = ResidentsFeature.role(Ruoli.MARESCIALLO);
				Premises.Place inside = chief == null ? null : Premises.at(chief.work().x(), chief.work().z(), Runnable::run);
				Premises.Spot desk = inside == null ? null : Maresciallo.last(inside);
				ctx.check(desk != null, "he has a desk of his own at the station");
				if (desk != null) {
					before(s, desk);
				}
			});
			return true;
		});
		steps.add(ClientAutotest.waitTicks(120));
		steps.add(ctx -> {
			ctx.onServer(s -> {
				Resident chief = ResidentsFeature.role(Ruoli.MARESCIALLO);
				CittadinoEntity e = chief == null ? null : ResidentsFeature.director().entityOf(chief.id());
				ctx.check(e != null && e.occasion() == Abito.MARESCIALLO && e.inPlace(), "he is at his desk at ten, in uniform" + (e == null ? ": not there" : ""));
			});
			ctx.screenshot("124-il-maresciallo-alla-scrivania");
			return true;
		});
		steps.add(ctx -> {
			ctx.onServer(s -> {
				var office = Sportello.place();
				ctx.check(office != null, "there is an antiracket desk");
				if (office != null) {
					go(s, office.doorX() + 0.5, office.doorZ() + 0.5, 0f, 0f);
				}
			});
			return true;
		});
		steps.add(ClientAutotest.waitTicks(300));
		steps.add(ctx -> {
			ctx.onServer(s -> {
				List<CittadinoEntity> there = about(s, 20, r -> r.activity == Activity.WORK).stream().filter(e -> e.occasion() == Abito.VOLONTARIO_SPALLA).toList();
				ctx.check(!there.isEmpty(), "somebody is at the antiracket desk: " + there.size());
				if (!there.isEmpty() && there.getFirst().place() != null) {
					before(s, there.getFirst().place());
				}
			});
			return true;
		});
		steps.add(ClientAutotest.waitTicks(40));
		steps.add(ctx -> {
			ctx.screenshot("125-lo-sportello-antiracket");
			return true;
		});
	}

	private static void basket(List<Step> steps) {
		for (int k = 0; k < 4; k++) { // not every lady is at home, nor has a balcony over a free way down
			int which = k;
			steps.add(ctx -> {
				ctx.onServer(s -> {
					if (which == 0) {
						ordinary(s, 10.5);
					}
					if (!TrapaniWorld.level(s).getEntitiesOfClass(PanaruEntity.class, player(s).getBoundingBox().inflate(40)).isEmpty()) {
						return;
					}
					List<Resident> ladies = ResidentsFeature.census().residents().stream().filter(r -> r.identity().female() && r.identity().age() >= 58 && r.home().floor() >= 1 && r.activity == Activity.HOME).toList();
					if (!ladies.isEmpty()) {
						Resident r = ladies.get(which * 7 % ladies.size());
						go(s, r.home().doorX() + 0.5, r.home().doorZ() + 0.5, 0f, -20f);
					}
				});
				return true;
			});
			steps.add(ClientAutotest.waitTicks(80));
			steps.add(ctx -> {
				ctx.onServer(s -> {
					if (TrapaniWorld.level(s).getEntitiesOfClass(PanaruEntity.class, player(s).getBoundingBox().inflate(40)).isEmpty()) {
						run(s, "execute as " + player(s).getScoreboardName() + " at @s run trapani panaru");
					}
				});
				return true;
			});
			steps.add(ClientAutotest.waitTicks(100));
		}
		steps.add(ctx -> {
			ctx.onServer(s -> {
				List<PanaruEntity> down = TrapaniWorld.level(s).getEntitiesOfClass(PanaruEntity.class, player(s).getBoundingBox().inflate(40));
				ctx.check(!down.isEmpty(), "a basket comes down from a balcony");
				if (!down.isEmpty()) {
					Vec3 b = down.getFirst().position(), away = player(s).position().subtract(b).multiply(1, 0, 1);
					Vec3 from = b.add((away.lengthSqr() < 0.1 ? new Vec3(1, 0, 0) : away.normalize()).scale(5));
					go(s, from.x, from.z, (float) (Math.atan2(from.x - b.x, b.z - from.z) * 180 / Math.PI), -16f);
				}
			});
			return true;
		});
		steps.add(ClientAutotest.waitTicks(20));
		steps.add(ctx -> {
			ctx.screenshot("126-la-signora-del-panaru");
			return true;
		});
	}

	private static List<VehicleEntity> vendors(MinecraftServer s) {
		return TrapaniWorld.level(s).getEntitiesOfClass(VehicleEntity.class, player(s).getBoundingBox().inflate(110, 40, 110), VehicleEntity::isSeller);
	}

	private static void vendor(List<Step> steps) {
		steps.add(ctx -> {
			ctx.onServer(s -> {
				ordinary(s, 9.5);
				int[] street = CityRepository.get().streetMidpoint("Via Vespri");
				if (street != null) {
					go(s, street[0] + 0.5, street[1] + 0.5, 0f, 0f);
				}
			});
			return true;
		});
		steps.add(ClientAutotest.waitTicks(200));
		for (int k = 0; k < 5; k++) { // his way is worked out aside, and not every street has one
			steps.add(ctx -> {
				ctx.onServer(s -> {
					if (vendors(s).isEmpty()) {
						run(s, "execute as " + player(s).getScoreboardName() + " at @s run trapani ambulante");
					}
				});
				return true;
			});
			steps.add(ClientAutotest.waitTicks(90));
		}
		steps.add(ctx -> {
			ctx.onServer(s -> {
				List<VehicleEntity> there = vendors(s);
				ctx.check(!there.isEmpty(), "the street vendor comes by with his three-wheeler");
				if (!there.isEmpty()) {
					Vec3 b = there.getFirst().position(), way = Vec3.directionFromRotation(0, there.getFirst().getYRot());
					Vec3 from = b.add(way.scale(9)).add(way.yRot((float) (Math.PI / 2)).scale(2.5));
					go(s, from.x, from.z, (float) (Math.atan2(from.x - b.x, b.z - from.z) * 180 / Math.PI), 4f);
				}
			});
			return true;
		});
		steps.add(ClientAutotest.waitTicks(30));
		steps.add(ctx -> {
			ctx.screenshot("127-l-ambulante-con-il-motocarro");
			return true;
		});
	}

	private static void newspaper(List<Step> steps) {
		steps.add(ctx -> {
			ctx.mc.gui.setScreen(null);
			ctx.onServer(s -> {
				Gazzetta.Pagina page = Gazzetta.today(player(s));
				ctx.check(!page.photo().isEmpty() && !page.title().isEmpty() && page.others().size() >= 3, "the front page of the day: " + page);
				Gazzetta.read(player(s));
			});
			return true;
		});
		steps.add(ClientAutotest.waitTicks(20));
		steps.add(ctx -> {
			ctx.check(ctx.mc.gui.screen() instanceof GazzettaScreen, "the newspaper is open");
			ctx.screenshot("128-la-gazzetta-della-falce");
			ctx.mc.gui.setScreen(null);
			return true;
		});
	}

	private static void vehicles(List<Step> steps) {
		for (boolean night : new boolean[] {false, true}) {
			steps.add(ctx -> {
				ctx.onServer(s -> {
					ordinary(s, night ? 21 : 11);
					go(s, 358.5, -73.5, 208f, 5f);
				});
				return true;
			});
			steps.add(ClientAutotest.waitTicks(100));
			steps.add(ctx -> {
				ctx.onServer(s -> {
					ServerPlayer p = player(s);
					ServerLevel city = TrapaniWorld.level(s);
					Vec3 way = p.getLookAngle().multiply(1, 0, 1).normalize(), side = way.yRot((float) (-Math.PI / 2));
					VehicleType[] kinds = {VehicleType.MOTORINO, VehicleType.UTILITARIA, VehicleType.MOTOCARRO, VehicleType.AUTOBUS};
					double[][] where = {{6, -3.4}, {8, -0.6}, {7, 3}, {15, 0.5}};
					for (int k = 0; k < kinds.length; k++) {
						VehicleEntity e = VehiclesFeature.type(kinds[k]).create(city, EntitySpawnReason.COMMAND);
						if (e != null) {
							Vec3 to = p.position().add(way.scale(where[k][0])).add(side.scale(where[k][1]));
							float yaw = p.getYRot() + (kinds[k] == VehicleType.AUTOBUS ? 90 : 150);
							e.snapTo(to.x, CityTerrain.standY(to.x, to.z), to.z, yaw, 0f);
							e.setYBodyRot(yaw);
							e.setYHeadRot(yaw);
							e.setColor(k);
							if (night) {
								e.setTraffic(true);
							} else {
								e.setParked(true);
							}
							city.addFreshEntity(e);
							PARKED.add(e);
						}
					}
					ctx.check(PARKED.size() == 4, "one of each vehicle: " + PARKED.size());
				});
				return true;
			});
			steps.add(ClientAutotest.waitTicks(30));
			steps.add(ctx -> {
				ctx.screenshot(night ? "130-i-fari-accesi" : "129-i-veicoli-rifatti");
				if (!night) {
					ctx.onServer(s -> {
						VehicleEntity car = PARKED.get(1);
						car.setParked(false);
						player(s).startRiding(car, true, true);
					});
				}
				return true;
			});
			steps.add(ClientAutotest.waitTicks(20));
			steps.add(ctx -> {
				if (!night) {
					ctx.check(ctx.mc.player != null && ctx.mc.player.getVehicle() instanceof VehicleEntity, "one sits at the wheel of the car");
					ctx.screenshot("129b-dal-posto-di-guida");
				}
				ctx.onServer(s -> {
					player(s).stopRiding();
					PARKED.forEach(VehicleEntity::discard);
					PARKED.clear();
				});
				return true;
			});
		}
	}
}
