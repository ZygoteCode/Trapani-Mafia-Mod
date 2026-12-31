package it.trapanimafia.events.client;

import it.trapanimafia.client.test.ClientAutotest;
import it.trapanimafia.client.test.ClientAutotest.Context;
import it.trapanimafia.client.test.ClientAutotest.Step;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.Numeri;
import it.trapanimafia.core.SanSilvestro;
import it.trapanimafia.core.ShopCommittee;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.dialogue.Dialogue;
import it.trapanimafia.events.Mamma;
import it.trapanimafia.events.Traslochi;
import it.trapanimafia.events.traslochi.FurgoneEntity;
import it.trapanimafia.factions.FactionsFeature;
import it.trapanimafia.factions.Profile;
import it.trapanimafia.phone.PhoneFeature;
import it.trapanimafia.phone.client.CallScreen;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.sanita.Custodi;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.city.CityFeatures.Poi;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;

import static it.trapanimafia.events.client.TownAutotest.about;
import static it.trapanimafia.events.client.TownAutotest.at;
import static it.trapanimafia.events.client.TownAutotest.day;
import static it.trapanimafia.events.client.TownAutotest.go;
import static it.trapanimafia.events.client.TownAutotest.player;

/**
 * What the neighbours do, that only the tests without the game had seen (phase 33): a household that moves in and one of the young who leaves, with the van, the boxes and a hand given; the numbers of
 * the phone that answer with somebody who comes; the mother's Sunday call; the children with a sparkler, on the evening of the thirty-first, each with a grown-up a step away.
 */
final class ViciniAutotest {
	private static final Set<String> BOXES = Set.of("pila_scatoloni", "scatolone", "scatolone_aperto");
	/** The keys of what the game has told the player so far. */
	private static final List<String> TOLD = new CopyOnWriteArrayList<>();

	private ViciniAutotest() {
	}

	static void register() {
		if (!ClientAutotest.active()) {
			return;
		}
		ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
			if (message.getContents() instanceof TranslatableContents t) {
				TOLD.add(t.getKey());
			}
		});
		List<Step> steps = new ArrayList<>();
		steps.add(ctx -> { // somebody of the town, with a family and a phone
			ctx.mc.gui.setScreen(null);
			ctx.onServer(s -> {
				FactionsFeature.setProfile(player(s), Profile.NONE);
				s.getCommands().performPrefixedCommand(player(s).createCommandSourceStack(), "trapani entra");
			});
			return true;
		});
		steps.add(ClientAutotest.waitTicks(40));
		steps.add(ctx -> {
			ClientPlayNetworking.send(new FactionsFeature.Pick("cittadino", ""));
			ctx.mc.gui.setScreen(null);
			return true;
		});
		steps.add(ClientAutotest.waitTicks(220));
		arrival(steps);
		departure(steps);
		calls(steps);
		mother(steps);
		sparklers(steps);
		ClientAutotest.scenario("city", steps);
	}

	private static long today(MinecraftServer s) {
		return CityCalendar.day(s.overworld().getOverworldClockTime());
	}

	/** From a place, looking at another one. */
	private static void looking(MinecraftServer s, double x, double z, double toX, double toZ, float pitch) {
		go(s, x, z, (float) Math.toDegrees(Math.atan2(-(toX - x), toZ - z)), pitch);
	}

	// ------------------------------------------------------------------ who moves

	/** The morning of a move: the census at seven, then behind the van at an hour. */
	private static void morning(List<Step> steps, int cycleDay, double hour, double[][] move, String what) {
		steps.add(ctx -> {
			ctx.mc.gui.setScreen(null);
			ctx.onServer(s -> at(s, day(s, d -> CityCalendar.cycleDay(d) == cycleDay), 7.05));
			return true;
		});
		steps.add(ctx -> {
			move[0] = ctx.sul(s -> Traslochi.oggi());
			if (move[0] == null && ctx.stepTicks < 500) {
				return false;
			}
			ctx.check(move[0] != null, what);
			if (move[0] != null) {
				ctx.onServer(s -> {
					double[] m = move[0];
					at(s, today(s), hour);
					// behind the van, or as near to it as the street allows where it bends: with the doors, the boxes and the front door before one
					CityRepository.Loaded city = CityRepository.get();
					double behind = Math.atan2(m[3] - m[1], m[2] - m[0]), x = m[2], z = m[3];
					for (int k = 0; k < 16; k++) {
						double a = behind + (k % 2 == 0 ? 1 : -1) * ((k + 1) / 2) * Math.PI / 12, cx = m[2] + Math.cos(a) * 6.5, cz = m[3] + Math.sin(a) * 6.5;
						boolean open = true;
						for (double f = 0.25; f <= 1; f += 0.125) { // nothing built between one and the van
							open &= !CityTerrain.built(city.data(), city.index(), (int) Math.floor(m[2] + (cx - m[2]) * f), (int) Math.floor(m[3] + (cz - m[3]) * f));
						}
						if (open) {
							x = cx;
							z = cz;
							break;
						}
					}
					looking(s, x, z, (m[2] + m[4]) / 2, (m[3] + m[5]) / 2, 8f);
				});
			}
			return true;
		});
	}

	private static FurgoneEntity van(MinecraftServer s) {
		return TrapaniWorld.level(s).getEntitiesOfClass(FurgoneEntity.class, player(s).getBoundingBox().inflate(90)).stream().findFirst().orElse(null);
	}

	private static int boxes(MinecraftServer s, double[] m) {
		int n = 0;
		BlockPos door = BlockPos.containing(m[4], CityTerrain.standY(m[4], m[5]), m[5]);
		for (BlockPos p : BlockPos.betweenClosed(door.offset(-4, -4, -4), door.offset(4, 4, 4))) {
			n += BOXES.contains(BuiltInRegistries.BLOCK.getKey(TrapaniWorld.level(s).getBlockState(p).getBlock()).getPath()) ? 1 : 0;
		}
		return n;
	}

	private static List<CittadinoEntity> movers(MinecraftServer s) {
		return about(s, 40, r -> r.activity == Activity.TRASLOCO);
	}

	private static boolean carries(MinecraftServer s) {
		return player(s).getInventory().hasAnyMatching(i -> BuiltInRegistries.ITEM.getKey(i.getItem()).getPath().equals("scatolone"));
	}

	/** The scene of a move, waited for: the van with its doors open, the boxes, who carries them. */
	private static void scene(List<Step> steps, double[][] move, String who, String picture) {
		steps.add(ctx -> {
			if (move[0] == null) {
				return true;
			}
			boolean[] there = new boolean[3];
			ctx.onServer(s -> {
				FurgoneEntity v = van(s);
				there[0] = v != null && v.open();
				there[1] = boxes(s, move[0]) >= 3;
				there[2] = !movers(s).isEmpty();
			});
			if (!(there[0] && there[1] && there[2]) && ctx.stepTicks < 1800) {
				return false;
			}
			ctx.check(there[0], "the van is parked with its doors open");
			ctx.check(there[1], "three piles of boxes by the front door");
			ctx.check(there[2], who);
			return true;
		});
		steps.add(ClientAutotest.waitTicks(60));
		steps.add(ctx -> {
			ctx.screenshot(picture);
			return true;
		});
	}

	private static void arrival(List<Step> steps) {
		double[][] move = new double[1][];
		morning(steps, 10, 9.15, move, "a household comes to live here, and the van has a street to stop in");
		scene(steps, move, "who arrives goes from the van to the door", "200-trasloco-arrivo");
		int[] done = new int[1];
		for (int k = 0; k < 3; k++) {
			int n = k + 1;
			steps.add(ctx -> { // a box from the van
				ctx.onServer(s -> {
					FurgoneEntity v = van(s);
					if (v != null) {
						v.interact(player(s), InteractionHand.MAIN_HAND, Vec3.ZERO);
					}
				});
				return true;
			});
			steps.add(ClientAutotest.waitTicks(20));
			steps.add(ctx -> { // and to whoever is moving
				boolean[] given = new boolean[1];
				ctx.onServer(s -> {
					CittadinoEntity e = movers(s).stream().min(Comparator.comparingDouble(c -> c.distanceToSqr(player(s)))).orElse(null);
					if (e == null || !carries(s)) {
						return;
					}
					go(s, e.getX() + 1.4, e.getZ() + 0.4, 90f, 5f);
					if (Dialogue.talk(player(s), e) && Dialogue.offers(player(s), e).contains("trasloco_consegna")) {
						given[0] = Dialogue.ask(player(s), e, "trasloco_consegna");
					}
				});
				if (!given[0] && ctx.stepTicks < 300) {
					return false;
				}
				done[0] += given[0] ? 1 : 0;
				return true;
			});
			steps.add(ClientAutotest.waitTicks(25));
			steps.add(ctx -> {
				if (n == 1) {
					ctx.screenshot("201-ecco-lo-scatolone");
				}
				ctx.mc.gui.setScreen(null);
				return true;
			});
			steps.add(ClientAutotest.waitTicks(10));
		}
		steps.add(ctx -> {
			ctx.check(done[0] == 3 && TOLD.contains("trapani_mafia.trasloco.finito"), "three boxes carried, and the thanks: " + done[0]);
			return true;
		});
	}

	private static void departure(List<Step> steps) {
		double[][] move = new double[1][];
		morning(steps, 13, 12.3, move, "one of the young leaves the town today, and the van has a street to stop in");
		scene(steps, move, "who leaves goes from the door to the van", "202-trasloco-partenza");
		steps.add(ctx -> {
			boolean[] did = new boolean[2];
			ctx.onServer(s -> {
				CittadinoEntity e = movers(s).stream().findFirst().orElse(null);
				if (e == null) {
					return;
				}
				go(s, e.getX() + 1.4, e.getZ() + 0.4, 90f, 5f);
				if (Dialogue.talk(player(s), e)) {
					did[0] = Dialogue.ask(player(s), e, "trasloco_mano");
					did[1] = Dialogue.ask(player(s), e, "trasloco_viaggio");
				}
			});
			if (!did[0] && ctx.stepTicks < 300 && move[0] != null) {
				return false;
			}
			ctx.check(did[0] && did[1], "one can give a hand, and wish a good journey");
			return true;
		});
		steps.add(ClientAutotest.waitTicks(25));
		steps.add(ctx -> {
			ctx.screenshot("203-buon-viaggio");
			ctx.mc.gui.setScreen(null);
			ctx.onServer(s -> {
				FurgoneEntity v = van(s);
				if (v != null) {
					v.interact(player(s), InteractionHand.MAIN_HAND, Vec3.ZERO);
				}
				ctx.check(!carries(s) && v != null, "the box is in the van");
				at(s, today(s), 12.88);
			});
			return true;
		});
		double[] from = new double[2];
		steps.add(ctx -> { // the last minutes: who stays is at the door
			if (ctx.stepTicks < 130) {
				return false;
			}
			ctx.screenshot("204-i-saluti");
			return true;
		});
		steps.add(ctx -> { // at one it goes off along the street
			boolean[] gone = new boolean[1];
			ctx.onServer(s -> {
				FurgoneEntity v = van(s);
				double hour = CityCalendar.hour(s.overworld().getOverworldClockTime());
				if (v != null && move[0] != null) {
					from[0] = Math.max(from[0], Math.hypot(v.getX() - move[0][0], v.getZ() - move[0][1]));
				}
				gone[0] = hour > 13.25 && v == null;
			});
			if (!gone[0] && ctx.stepTicks < 700) {
				if (from[0] > 14 && from[1] == 0) {
					from[1] = 1;
					ctx.screenshot("205-il-furgone-parte");
				}
				return false;
			}
			ctx.check(from[0] > 14, "the van goes off along the street: " + Math.round(from[0]) + " blocks");
			ctx.onServer(s -> ctx.check(gone[0] && (move[0] == null || boxes(s, move[0]) == 0), "then neither the van nor the boxes are there"));
			return true;
		});
	}

	// ------------------------------------------------------------------ the numbers that answer

	private static void call(List<Step> steps, String number, String name, String picture) {
		steps.add(ctx -> {
			ctx.mc.gui.setScreen(new CallScreen(null, name));
			ClientPlayNetworking.send(new PhoneFeature.Call(number));
			return true;
		});
		steps.add(ClientAutotest.waitTicks(50));
		steps.add(ctx -> {
			PhoneFeature.CallView said = ctx.mc.gui.screen() instanceof CallScreen c ? c.answer() : null;
			ctx.check(said != null && said.outcome().equals("answered") && !said.italian().isEmpty(), "somebody answers the " + name + ": " + (said == null ? "-" : said.italian()));
			ctx.screenshot(picture);
			if (ctx.mc.gui.screen() instanceof CallScreen c) {
				c.onClose();
			}
			return true;
		});
	}

	private static void calls(List<Step> steps) {
		long[] shop = new long[1];
		steps.add(ctx -> { // before a shop of the old town that is not in the committee yet, on a working morning
			ctx.onServer(s -> {
				at(s, day(s, d -> CityCalendar.weekday(d) < 5 && !CityCalendar.holiday(d) && !CityCalendar.solemn(d)), 10.2);
				Set<Long> staffed = new java.util.HashSet<>();
				for (Resident r : ResidentsFeature.census().residents()) {
					if (r.alive && r.work().poiRef() != 0 && r.faction.isEmpty()) {
						staffed.add(r.work().poiRef());
					}
				}
				Poi best = null;
				for (Poi p : CityRepository.get().data().pois()) {
					if (staffed.contains(p.osmRef()) && !ShopCommittee.member(p.osmRef()) && it.trapanimafia.economy.shop.ShopCatalog.sells(p.kind())
							&& (best == null || Math.hypot(p.blockX() + 300, p.blockZ() - 90) < Math.hypot(best.blockX() + 300, best.blockZ() - 90))) {
						best = p;
					}
				}
				ctx.check(best != null, "a shop that pays nobody yet has not joined the committee");
				if (best != null) {
					shop[0] = best.osmRef();
					var hit = it.trapanimafia.world.CityLocator.nearestStreet(CityRepository.get(), best.blockX() + 0.5, best.blockZ() + 0.5, 40);
					double x = hit == null ? best.blockX() + 0.5 : hit.x(), z = hit == null ? best.blockZ() + 0.5 : hit.z();
					looking(s, x, z, best.blockX() + 0.5, best.blockZ() + 0.6, 4f);
				}
			});
			return true;
		});
		steps.add(ClientAutotest.waitTicks(80));
		call(steps, Numeri.EMERGENZA, "112", "206-chiamata-112");
		double[] near = {1e9};
		steps.add(ctx -> {
			int[] officers = new int[1];
			ctx.onServer(s -> {
				List<CittadinoEntity> come = about(s, 60, r -> r.profession().lawEnforcement());
				officers[0] = come.size();
				come.forEach(e -> near[0] = Math.min(near[0], e.distanceTo(player(s))));
			});
			if ((officers[0] < 2 || near[0] > 16) && ctx.stepTicks < 1500) {
				return false;
			}
			ctx.check(officers[0] >= 2 && near[0] <= 16, "a patrol of " + officers[0] + " comes to who has called, as near as " + Math.round(near[0]) + " blocks");
			ctx.onServer(s -> about(s, 60, r -> r.profession().lawEnforcement()).stream().min(Comparator.comparingDouble(e -> e.distanceToSqr(player(s)))).ifPresent(e ->
					looking(s, player(s).getX(), player(s).getZ(), e.getX(), e.getZ(), 2f)));
			return true;
		});
		steps.add(ClientAutotest.waitTicks(15));
		steps.add(ctx -> {
			ctx.screenshot("207-la-pattuglia");
			TOLD.clear();
			return true;
		});
		call(steps, Numeri.ANTIRACKET, "Sportello Antiracket", "208-chiamata-antiracket");
		int[] waited = new int[1];
		steps.add(ctx -> {
			ctx.stepTicks = 0; // an hour and a half of the town: more than a step may take
			boolean come = TOLD.contains("trapani_mafia.numeri.antiracket.arrivato") || TOLD.contains("trapani_mafia.numeri.antiracket.arrivata"), missed = TOLD.contains("trapani_mafia.numeri.antiracket.mancato");
			if (!come && !missed && ++waited[0] < 1800) {
				return false;
			}
			ctx.check(come, "a volunteer comes to who has called, after " + waited[0] / 20 + " s");
			return true;
		});
		steps.add(ClientAutotest.waitTicks(30));
		steps.add(ctx -> {
			ctx.check(TOLD.contains("trapani_mafia.numeri.antiracket.comitato") && ShopCommittee.member(shop[0]), "and the shop where they were called from is in the committee");
			ctx.onServer(s -> about(s, 12, r -> r.activity == Activity.VISIT).stream().min(Comparator.comparingDouble(e -> e.distanceToSqr(player(s)))).ifPresent(e ->
					looking(s, player(s).getX(), player(s).getZ(), e.getX(), e.getZ(), 4f)));
			return true;
		});
		steps.add(ClientAutotest.waitTicks(15));
		steps.add(ctx -> {
			ctx.screenshot("209-il-volontario");
			return true;
		});
	}

	// ------------------------------------------------------------------ Sunday, at the mother's

	private static void mother(List<Step> steps) {
		steps.add(ctx -> {
			TOLD.clear();
			ctx.onServer(s -> {
				Resident m = Mamma.mother(player(s));
				ctx.check(m != null, "the player has a mother in town");
				if (m != null) {
					at(s, day(s, d -> CityCalendar.weekday(d) == 6), 10.45);
					var hit = it.trapanimafia.world.CityLocator.nearestStreet(CityRepository.get(), m.home().doorX() + 60, m.home().doorZ() + 20, 90);
					go(s, hit == null ? m.home().doorX() + 9 : hit.x(), hit == null ? m.home().doorZ() + 9 : hit.z(), 0f, 0f);
				}
			});
			return true;
		});
		steps.add(ctx -> {
			boolean said = ctx.sul(s -> it.trapanimafia.phone.PhoneService.data(player(s)).messages().stream().anyMatch(m -> m.senderKey().equals("mamma")));
			if (ctx.stepTicks < 260) {
				return false;
			}
			ctx.check(said, "the mother calls on Sunday morning: lunch at two");
			ctx.screenshot("210-chiama-la-mamma");
			return true;
		});
		steps.add(ctx -> {
			ctx.onServer(s -> {
				Resident m = Mamma.mother(player(s));
				if (m != null) {
					at(s, today(s), 13.6);
					go(s, m.home().doorX() + 0.5, m.home().doorZ() + 0.5, 0f, 5f);
				}
			});
			return true;
		});
		steps.add(ctx -> {
			boolean eaten = TOLD.contains("trapani_mafia.mamma.in_tempo");
			if (ctx.stepTicks < 160 || !eaten && ctx.stepTicks < 300) { // the street has to be there for the picture
				return false;
			}
			int cannoli = ctx.sul(s -> player(s).getInventory().countItem(BuiltInRegistries.ITEM.getValue(TrapaniIds.id("cannolo"))));
			ctx.check(eaten && cannoli >= 3, "at the table in time, and the cannoli to take away: " + cannoli);
			ctx.screenshot("211-a-pranzo-dalla-mamma");
			return true;
		});
	}

	// ------------------------------------------------------------------ the evening of the thirty-first

	private static void sparklers(List<Step> steps) {
		steps.add(ctx -> {
			ctx.onServer(s -> {
				at(s, day(s, SanSilvestro::vigilia), 20.6);
				looking(s, -535, 204, -535, 198, 6f);
			});
			return true;
		});
		steps.add(ctx -> {
			int[] seen = new int[2];
			double[] apart = new double[1];
			ctx.onServer(s -> {
				List<CittadinoEntity> all = about(s, 32, r -> {
					String key = Custodi.chiave(r.id());
					return key != null && key.startsWith("stelline/");
				});
				CittadinoEntity adult = all.stream().filter(e -> e.resident().identity().age() >= 18).findFirst().orElse(null);
				seen[0] = adult == null ? 0 : 1;
				for (CittadinoEntity e : all) {
					if (e.resident().identity().age() < 18) {
						seen[1]++;
						apart[0] = Math.max(apart[0], adult == null ? 1e9 : e.distanceTo(adult));
						if (ctx.stepTicks % 40 == 39) {
							looking(s, player(s).getX(), player(s).getZ(), e.getX(), e.getZ(), 6f);
						}
					}
				}
			});
			if ((seen[0] == 0 || seen[1] == 0 || ctx.stepTicks < 160) && ctx.stepTicks < 1500) {
				return false;
			}
			ctx.check(seen[1] > 0 && seen[0] > 0 && apart[0] < 5, "children with a sparkler: " + seen[1] + ", and the grown-up no more than " + Math.round(apart[0]) + " blocks away");
			ctx.screenshot("212-le-stelline");
			return true;
		});
	}
}
