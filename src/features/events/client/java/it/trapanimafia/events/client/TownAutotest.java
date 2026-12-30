package it.trapanimafia.events.client;

import it.trapanimafia.client.test.ClientAutotest;
import it.trapanimafia.client.test.ClientAutotest.Step;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.CityWeather;
import it.trapanimafia.core.DailyEvents;
import it.trapanimafia.events.Cicerone;
import it.trapanimafia.events.Crociera;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.residents.ResidentHooks;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.Visitors;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.client.mare.NaviRenderer;
import it.trapanimafia.world.guide.Scene;
import it.trapanimafia.world.live.Concert;
import it.trapanimafia.world.live.Fair;
import it.trapanimafia.world.live.Fairs;
import it.trapanimafia.world.live.RoadWorks;
import it.trapanimafia.world.live.SetUps;
import it.trapanimafia.world.route.Closures;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

/**
 * Autotest of the town that lives by its calendar (NC-15…NC-19, NC-22, NC-23): the windows of Via Fardella in the evening and at night,
 * the Thursday market with its sellers and a purchase, the stalls gone in the afternoon, the chairs before the doors, the concert, the
 * road works, who tells at the old fish market, the passengers of the cruise ship. The day is put back as it was at the end.
 */
final class TownAutotest {
	private static long saved, cash;
	private static int npc = -1;

	private TownAutotest() {
	}

	static ServerPlayer player(MinecraftServer s) {
		return s.getPlayerList().getPlayers().getFirst();
	}

	static void run(MinecraftServer s, String command) {
		s.getCommands().performPrefixedCommand(s.createCommandSourceStack().withSuppressedOutput(), command);
	}

	/** The clock of a day and an hour. */
	static void at(MinecraftServer s, long day, double hour) {
		run(s, "time set " + Math.round((day * 24 + hour - 6) * 1000));
	}

	/** The first day from tomorrow on that answers. */
	static long day(MinecraftServer s, java.util.function.LongPredicate wanted) {
		long d = CityCalendar.day(s.overworld().getOverworldClockTime()) + 1;
		while (!wanted.test(d)) {
			d++;
		}
		return d;
	}

	static void go(MinecraftServer s, double x, double z, float yaw, float pitch) {
		if (player(s).getAbilities().flying) {
			player(s).getAbilities().flying = false;
			player(s).onUpdateAbilities();
		}
		player(s).teleportTo(TrapaniWorld.level(s), x, CityTerrain.standY(x, z), z, Set.of(), yaw, pitch, true);
	}

	static List<CittadinoEntity> about(MinecraftServer s, double radius, Predicate<Resident> who) {
		ServerLevel city = TrapaniWorld.level(s);
		return city.getEntitiesOfClass(CittadinoEntity.class, player(s).getBoundingBox().inflate(radius), e -> e.resident() != null && who.test(e.resident()));
	}

	static void add(List<Step> steps) {
		evening(steps);
		market(steps);
		doors(steps);
		concert(steps);
		works(steps);
		teller(steps);
		ship(steps);
		steps.add(ctx -> {
			ctx.mc.gui.setScreen(null);
			ctx.onServer(s -> {
				DailyEvents.force(-1, DailyEvents.Event.NONE);
				SetUps.again();
				SetUps.clear(TrapaniWorld.level(s));
				run(s, "time set " + saved);
			});
			return true;
		});
		steps.add(ClientAutotest.waitTicks(40));
	}

	private static void evening(List<Step> steps) {
		for (double hour : new double[] {20.5, 3}) {
			steps.add(ctx -> {
				ctx.mc.gui.setScreen(null);
				ctx.onServer(s -> {
					if (hour == 20.5) {
						saved = s.overworld().getOverworldClockTime();
					}
					long day = day(s, d -> DailyEvents.of(d) == DailyEvents.Event.NONE && !CityCalendar.quiet(d) && !CityCalendar.holiday(d));
					CityWeather.force(day, CityWeather.Wind.CALMO);
					at(s, day, hour);
					go(s, 570.5, -124.5, -115f, -8f);
				});
				return true;
			});
			steps.add(ClientAutotest.waitTicks(400));
			steps.add(ctx -> {
				ctx.check(it.trapanimafia.world.live.TownLife.get().houses() > 20, "the houses about are known: " + it.trapanimafia.world.live.TownLife.get().houses());
				ctx.screenshot(hour == 3 ? "96b-via-fardella-alle-tre" : "96-via-fardella-di-sera");
				return true;
			});
		}
	}

	private static void market(List<Step> steps) {
		steps.add(ctx -> {
			ctx.onServer(s -> {
				long day = day(s, DailyEvents::market);
				at(s, day, 9.5);
				go(s, 929.5, 409.5, 0f, 4f);
			});
			return true;
		});
		int[] up = {0};
		steps.add(ctx -> {
			ctx.onServer(s -> up[0] = SetUps.count("mercato/")); // the server is putting them up: it knows how many
			return ctx.stepTicks > 1200 || up[0] >= 60;
		});
		steps.add(ClientAutotest.waitTicks(500));
		steps.add(ctx -> {
			ctx.check(ctx.sul(s -> SetUps.count("mercato/")) >= 55, "the stalls are up: " + ctx.sul(s -> SetUps.count("mercato/")) + " of " + Fairs.MARKET.stalls().size());
			ctx.screenshot("97-mercato-del-giovedi");
			ctx.onServer(s -> {
				List<CittadinoEntity> selling = about(s, 60, r -> r.onDuty && r.activity == Activity.WORK && Fair.stall(r.targetX, r.targetZ) != null);
				List<CittadinoEntity> buying = about(s, 60, r -> r.onDuty && r.activity == Activity.MARKET);
				ctx.check(selling.size() >= 8, "sellers behind their stalls: " + selling.size());
				ctx.check(buying.size() >= 5, "people buying: " + buying.size());
				CittadinoEntity fruit = selling.stream().filter(CittadinoEntity::inPlace).findFirst().orElse(null);
				ctx.check(fruit != null, "one of them stands at the stall");
				if (fruit != null) {
					ServerPlayer p = player(s);
					npc = fruit.getId();
					Fair.Stall stall = Fair.stall(fruit.resident().targetX, fruit.resident().targetZ);
					var before = stall.customers().getFirst();
					p.teleportTo(TrapaniWorld.level(s), before.x() + 0.5, before.y(), before.z() + 0.5, Set.of(), before.yaw(), 5f, true);
					EconomyService.earn(p, 10_000, false, "trapani_mafia.ledger.admin", "autotest");
					cash = EconomyService.wallet(p).total();
					ResidentHooks.fireInteract(p, fruit, fruit.resident());
				}
			});
			return true;
		});
		steps.add(ClientAutotest.waitTicks(30));
		steps.add(ctx -> {
			choose("negozio");
			return true;
		});
		steps.add(ClientAutotest.waitTicks(25));
		steps.add(ctx -> {
			ctx.screenshot("97b-banco-del-mercato");
			ctx.check(chooseFirst("compra:"), "the stall has something to sell");
			return true;
		});
		steps.add(ClientAutotest.waitTicks(25));
		steps.add(ctx -> {
			ctx.mc.gui.setScreen(null);
			ctx.onServer(s -> {
				ctx.check(EconomyService.wallet(player(s)).total() < cash, "something has been bought at the market");
				at(s, CityCalendar.day(s.overworld().getOverworldClockTime()), 15);
			});
			return true;
		});
		steps.add(ctx -> ctx.stepTicks > 400 || ctx.sul(s -> SetUps.count("mercato/")) == 0);
		steps.add(ctx -> {
			ctx.check(ctx.sul(s -> SetUps.count("mercato/")) == 0, "in the afternoon the car park is empty again: " + ctx.sul(s -> SetUps.count("mercato/")));
			ctx.screenshot("97c-piazzale-dopo-il-mercato");
			return true;
		});
	}

	private static void doors(List<Step> steps) {
		steps.add(ctx -> {
			ctx.onServer(s -> {
				long day = day(s, d -> DailyEvents.summer(d) && DailyEvents.of(d) == DailyEvents.Event.NONE && !DailyEvents.feast(d));
				CityWeather.force(day, CityWeather.Wind.CALMO);
				at(s, day, 21.2);
				SetUps.again();
				SetUps.SetUp chair = SetUps.of(day).stream().filter(u -> u.id().startsWith("fresco/")).findFirst().orElse(null);
				ctx.check(chair != null, "somebody sits out tonight");
				if (chair != null) {
					go(s, chair.x() + 0.5, chair.z() + 0.5, 0f, 8f);
				}
			});
			return true;
		});
		steps.add(ClientAutotest.waitTicks(500));
		steps.add(ctx -> {
			ctx.check(ctx.sul(s -> SetUps.count("fresco/")) > 0, "chairs before the doors: " + ctx.sul(s -> SetUps.count("fresco/")));
			ctx.onServer(s -> ctx.log("sitting out: " + about(s, 50, r -> r.activity == Activity.FRESCO).stream().filter(CittadinoEntity::seated).count()));
			ctx.screenshot("98-sedie-davanti-alle-porte");
			return true;
		});
	}

	private static void concert(List<Step> steps) {
		steps.add(ctx -> {
			ctx.onServer(s -> {
				long day = CityCalendar.day(s.overworld().getOverworldClockTime());
				DailyEvents.force(day, DailyEvents.Event.CONCERTO);
				SetUps.again();
				at(s, day, 21.6);
				go(s, Concert.X - 5.5, Concert.Z + 20.5, -165f, -4f);
			});
			return true;
		});
		steps.add(ctx -> ctx.stepTicks > 400 || ctx.sul(s -> SetUps.up("concerto/palco")));
		steps.add(ClientAutotest.waitTicks(700));
		steps.add(ctx -> {
			ctx.check(ctx.sul(s -> SetUps.up("concerto/palco")), "the stage is up");
			ctx.onServer(s -> {
				int listening = about(s, 40, r -> r.onDuty && r.activity == Activity.PASSEGGIATA).size(), playing = about(s, 40, r -> r.onDuty && r.activity == Activity.WORK).size();
				ctx.check(listening >= 10, "the town listens: " + listening);
				ctx.log(ResidentsFeature.director().comparse());
				ctx.check(playing >= 3, "musicians on the stage: " + playing);
			});
			ctx.screenshot("99-concerto-in-piazza");
			return true;
		});
	}

	private static void works(List<Step> steps) {
		steps.add(ctx -> {
			ctx.onServer(s -> {
				long day = CityCalendar.day(s.overworld().getOverworldClockTime());
				DailyEvents.force(day, DailyEvents.Event.LAVORI);
				SetUps.again();
				at(s, day, 10);
				go(s, 1022.5, -168.5, -96f, 8f);
			});
			return true;
		});
		steps.add(ctx -> ctx.stepTicks > 400 || ctx.sul(s -> SetUps.count("lavori/")) >= 25);
		steps.add(ClientAutotest.waitTicks(300));
		steps.add(ctx -> {
			int[] middle = RoadWorks.middle();
			ctx.check(ctx.sul(s -> SetUps.count("lavori/")) >= 22, "barriers, cones and heaps: " + ctx.sul(s -> SetUps.count("lavori/")));
			ctx.check(Closures.now() != null, "the street is closed to the traffic");
			ctx.onServer(s -> {
				int men = about(s, 70, r -> r.onDuty && r.activity == Activity.WORK && r.targetX == middle[0] && r.targetZ == middle[1]).size();
				ctx.check(men >= 2, "men at work: " + men);
			});
			ctx.screenshot("99b-lavori-in-via-fardella");
			return true;
		});
	}

	private static void teller(List<Step> steps) {
		steps.add(ctx -> {
			ctx.onServer(s -> {
				DailyEvents.force(-1, DailyEvents.Event.NONE);
				SetUps.again();
				at(s, day(s, d -> !CityCalendar.quiet(d)), 10.5);
				int[] spot = Scene.spot(Scene.at("mercato_pesce"));
				go(s, spot[0] + 20.5, spot[1] + 0.5, 90f, 5f);
			});
			return true;
		});
		steps.add(ClientAutotest.waitTicks(500));
		steps.add(ctx -> {
			ctx.onServer(s -> {
				int[] spot = Scene.spot(Scene.at("mercato_pesce"));
				CittadinoEntity who = about(s, 50, r -> r.onDuty && r.profession() != Profession.TURISTA && r.targetX == spot[0] && r.targetZ == spot[1]).stream().findFirst().orElse(null);
				if (who == null) {
					Resident r = it.trapanimafia.events.SceneOptions.narra("mercato_pesce");
					var place = it.trapanimafia.world.signals.Premises.gathering(spot[0], spot[1]);
					ctx.log("the teller " + (r == null ? "is nobody" : r.fullName() + ", " + r.profession() + " does " + r.activity + " at " + r.targetX + " " + r.targetZ + (r.onDuty ? " on duty" : "") + ", body " + ResidentsFeature.director().entityOf(r.id()) + ", way " + (r.journey != null))
							+ "; the spot " + spot[0] + " " + spot[1] + " is of " + (place == null || place.posts().isEmpty() ? "none" : it.trapanimafia.residents.sim.Seating.chi(place.posts().getFirst())));
				}
				ctx.check(who != null, "somebody tells about the old fish market");
				npc = who == null ? -1 : who.getId();
				if (who != null) {
					go(s, who.getX() + 2, who.getZ() + 0.5, 90f, 5f);
					ResidentHooks.fireInteract(player(s), who, who.resident());
				}
			});
			return true;
		});
		steps.add(ClientAutotest.waitTicks(30));
		steps.add(ctx -> {
			if (npc >= 0) {
				ctx.check(choose("luogo_quiz"), "one can ask about the place");
			}
			return true;
		});
		steps.add(ClientAutotest.waitTicks(25));
		steps.add(ctx -> {
			if (npc >= 0) {
				ctx.screenshot("99c-domanda-di-luogo");
				ctx.check(choose("luogo_risposta:" + Scene.at("mercato_pesce").quizzes().getFirst().right()), "the three answers are there");
			}
			return true;
		});
		steps.add(ClientAutotest.waitTicks(25));
		steps.add(ctx -> {
			ctx.screenshot("99d-risposta-con-la-fonte");
			ctx.mc.gui.setScreen(null);
			return true;
		});
	}

	private static void ship(List<Step> steps) {
		steps.add(ctx -> {
			ctx.onServer(s -> {
				long day = CityCalendar.day(s.overworld().getOverworldClockTime());
				DailyEvents.force(day, DailyEvents.Event.CROCIERA);
				SetUps.again();
				at(s, day, 11);
				run(s, "execute as " + player(s).getGameProfile().name() + " run trapani vai meta cattedrale");
			});
			return true;
		});
		steps.add(ClientAutotest.waitTicks(700));
		steps.add(ctx -> {
			ctx.onServer(s -> {
				int guests = about(s, 80, r -> Visitors.get(r.id()) != null).size();
				long walking = ResidentsFeature.census().residents().stream().filter(r -> r.journey != null).count();
				long due = Visitors.of(CityCalendar.day(s.overworld().getOverworldClockTime())).stream().filter(r -> r.onDuty && r.activity.outdoors() && Math.hypot(r.targetX - player(s).getX(), r.targetZ - player(s).getZ()) < 60).count();
				ctx.log("visitors who should be about: " + due + "; " + ResidentsFeature.director().comparse());
				ctx.check(guests >= 3, "passengers of the ship along the Corso: " + guests);
				ctx.log("citizens on their way and not seen: " + walking);
			});
			ctx.screenshot("99e-crocieristi-sul-corso");
			return true;
		});
		// the quay with the ship alongside, then the ship that comes in at dawn
		int[] gangway = Crociera.gangway();
		steps.add(ctx -> {
			ctx.onServer(s -> {
				at(s, CityCalendar.day(s.overworld().getOverworldClockTime()), 10.5);
				go(s, gangway[0] + 6.5, gangway[1] - 16.5, 22f, 0f);
			});
			return true;
		});
		steps.add(ClientAutotest.waitTicks(160));
		steps.add(ctx -> {
			ctx.check(NaviRenderer.drawn() >= 1, "ships drawn: " + NaviRenderer.drawn());
			ctx.onServer(s -> {
				BlockPos at = new BlockPos(gangway[0], CityTerrain.streetStandY(gangway[0], gangway[1] - 4), gangway[1] - 2);
				ctx.check(BuiltInRegistries.BLOCK.getKey(TrapaniWorld.level(s).getBlockState(at).getBlock()).getPath().equals("passerella_nave"), "the gangway of the ship at " + at);
				ctx.check(!about(s, 60, r -> Visitors.kind(r.id()) == Visitors.Kind.CRUISE || r.onDuty).isEmpty(), "people on the quay");
			});
			ctx.screenshot("149-la-nave-alla-banchina");
			return true;
		});
		steps.add(ctx -> {
			ctx.onServer(s -> {
				at(s, CityCalendar.day(s.overworld().getOverworldClockTime()), 6.9);
				go(s, -545.5, 488.5, 60f, -4f);
			});
			return true;
		});
		steps.add(ClientAutotest.waitTicks(60));
		steps.add(ctx -> {
			ctx.check(NaviRenderer.drawn() >= 1, "the ship that comes in: " + NaviRenderer.drawn());
			ctx.screenshot("150-la-nave-entra-in-porto");
			return true;
		});
		// one offers to show the town: the visitors follow
		steps.add(ctx -> {
			ctx.onServer(s -> {
				at(s, CityCalendar.day(s.overworld().getOverworldClockTime()), 10);
				go(s, gangway[0] + 0.5, gangway[1] - 13.5, 0f, 0f);
			});
			return true;
		});
		steps.add(ClientAutotest.waitTicks(300));
		steps.add(ctx -> {
			npc = -1;
			ctx.onServer(s -> about(s, 40, r -> r.profession() == Profession.TURISTA && r.identity().age() >= 18 && r.activity == Activity.PASSEGGIATA).stream().findFirst().ifPresent(e -> {
				npc = e.getId();
				go(s, e.getX(), e.getZ() - 2, 0f, 5f);
				ResidentHooks.fireInteract(player(s), e, e.resident());
			}));
			ctx.check(npc >= 0, "a visitor to talk to on the quay");
			return true;
		});
		steps.add(ClientAutotest.waitTicks(25));
		steps.add(ctx -> {
			if (npc >= 0) {
				ctx.check(choose("cicerone"), "one can offer to show them the town");
			}
			return true;
		});
		steps.add(ClientAutotest.waitTicks(25));
		steps.add(ctx -> {
			ctx.onServer(s -> ctx.check(npc < 0 || Cicerone.sight(player(s).getUUID()) != null, "they follow, to " + Cicerone.sight(player(s).getUUID())));
			ctx.mc.gui.setScreen(null);
			ctx.screenshot("151-cicerone");
			return true;
		});
	}

	// ------------------------------------------------------------------ talking, as the screen does

	private static boolean choose(String option) {
		return it.trapanimafia.dialogue.client.DialogueClient.choose(option);
	}

	private static boolean chooseFirst(String prefix) {
		return it.trapanimafia.dialogue.client.DialogueClient.chooseFirst(prefix);
	}
}
