package it.trapanimafia.provincia.client;

import it.trapanimafia.client.test.ClientAutotest;
import it.trapanimafia.client.test.ClientAutotest.Step;
import it.trapanimafia.client.test.Scritte;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.CityWeather;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.core.provincia.Fermate;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.phone.client.PhoneApps;
import it.trapanimafia.phone.client.PhoneScreen;
import it.trapanimafia.viaggi.Provincia;
import it.trapanimafia.viaggi.client.GitaScreen;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.signals.Linee;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * The province by stages, in the game (phase 33): every page of the app «Provincia» and the page of every comune, from the top to the bottom, whether they can be read; then a ticket, the coach that is
 * waited for, the way told on a page and the arrival in the town; and the same with the night ferry for Pantelleria.
 */
final class TappeAutotest {
	/** What is looked at: a page of the app, a problem the map is coloured by, or a comune. */
	private record Vista(ProvinciaApp.Pagina page, Comuni.Problema theme, String comune) {
		String nome() {
			return comune != null ? comune : theme != null ? "mappa-" + theme.name().toLowerCase(Locale.ROOT) : page.name().toLowerCase(Locale.ROOT);
		}
	}

	private TappeAutotest() {
	}

	private static ServerPlayer player(MinecraftServer s) {
		return s.getPlayerList().getPlayers().getFirst();
	}

	private static void run(MinecraftServer s, String command) {
		s.getCommands().performPrefixedCommand(s.createCommandSourceStack().withSuppressedOutput(), command);
	}

	private static void go(MinecraftServer s, double x, double z, float yaw) {
		ServerPlayer p = player(s);
		p.stopRiding();
		p.teleportTo(TrapaniWorld.level(s), x, CityTerrain.standY(x, z), z, Set.of(), yaw, 4f, true);
	}

	static void register() {
		if (!ClientAutotest.active()) {
			return;
		}
		List<Step> steps = new ArrayList<>();
		pages(steps);
		trip(steps, "castellammare_del_golfo", Fermate.Mezzo.CORRIERA, 8.2, Linee.TERMINAL_X + 1.5, Linee.TERMINAL_Z + 1.5, "221-in-corriera");
		trip(steps, "pantelleria", Fermate.Mezzo.NAVE, 21.5, -109.5, 488, "223-la-nave-della-notte");
		steps.add(ctx -> {
			ctx.onServer(s -> go(s, -300.5, 95.5, 90f));
			return true;
		});
		ClientAutotest.scenario("city", steps);
	}

	/** Every page, a second and a half each. */
	private static void pages(List<Step> steps) {
		List<Vista> all = new ArrayList<>();
		for (ProvinciaApp.Pagina p : ProvinciaApp.Pagina.values()) {
			all.add(new Vista(p, null, null));
		}
		for (Comuni.Problema q : Comuni.Problema.values()) {
			all.add(new Vista(ProvinciaApp.Pagina.MAPPA, q, null));
		}
		for (Comuni.Profilo c : Comuni.all()) {
			all.add(new Vista(ProvinciaApp.Pagina.COMUNI, null, c.id()));
		}
		steps.add(ctx -> { // at the Terminal, on a working morning, where a comune also has its ticket
			ctx.onServer(s -> {
				long day = CityCalendar.day(s.overworld().getOverworldClockTime()) + 1;
				while (CityCalendar.weekday(day) > 4 || CityCalendar.holiday(day) || Linee.sciopero(day)) {
					day++;
				}
				run(s, "time set " + Math.round((day * 24 + 7.5 - 6) * 1000));
				go(s, Linee.TERMINAL_X + 1.5, Linee.TERMINAL_Z + 1.5, 0f);
			});
			PhoneScreen phone = new PhoneScreen();
			ctx.mc.gui.setScreen(phone);
			phone.open(app());
			return true;
		});
		steps.add(ClientAutotest.waitTicks(60));
		int[] at = {0, 0, 0};
		steps.add(ctx -> {
			ctx.stepTicks = 0;
			if (at[0] >= all.size()) {
				ctx.check(at[2] == Comuni.all().size(), "the pages of the comuni opened: " + at[2]);
				ctx.mc.gui.setScreen(null);
				return true;
			}
			Vista v = all.get(at[0]);
			String picture = String.format(Locale.ROOT, "tappe-%02d-%s", at[0], v.nome());
			boolean kept = v.theme == null && (v.comune == null || at[0] % 5 == 0);
			if (at[1] == 0) {
				PhoneScreen phone = new PhoneScreen();
				ctx.mc.gui.setScreen(phone);
				phone.open(app());
				app().page = v.page;
				app().theme = v.theme;
				if (v.comune != null) {
					app().show(v.comune);
					at[2]++;
				}
			} else if (at[1] == 14) {
				if (kept) {
					ctx.screenshot(picture);
				}
				List<String> bad = ctx.mc.gui.screen() instanceof PhoneScreen phone ? Scritte.guai(ctx.mc, phone) : List.of("closed");
				ctx.check(bad.isEmpty(), "the page «" + v.nome() + "» can be read" + (bad.isEmpty() ? "" : ": " + bad));
			} else if (at[1] > 15 && at[1] < 28 && kept && ctx.mc.gui.screen() instanceof PhoneScreen phone) {
				phone.mouseScrolled(phone.width / 2.0, phone.height / 2.0, 0, v.comune == null ? -2 : -5);
			} else if (at[1] == 31 && kept) {
				ctx.screenshot(picture + "-sotto");
			} else if (at[1] >= (kept ? 33 : 15)) {
				at[0]++;
				at[1] = -1;
			}
			at[1]++;
			return false;
		});
		steps.add(ctx -> {
			app().theme = null;
			return true;
		});
	}

	private static ProvinciaApp app() {
		return (ProvinciaApp) PhoneApps.apps().stream().filter(a -> a.id().equals("provincia")).findFirst().orElseThrow();
	}

	/** A ticket from the phone, the run waited for on the bench, the page of the way, the town at the other end with its postcard. */
	private static void trip(List<Step> steps, String to, Fermate.Mezzo with, double hour, double x, double z, String picture) {
		steps.add(ctx -> {
			ctx.mc.gui.setScreen(null);
			ctx.onServer(s -> {
				ServerPlayer p = player(s);
				long day = CityCalendar.day(s.overworld().getOverworldClockTime()) + 1;
				while (CityCalendar.weekday(day) > 4 || CityCalendar.holiday(day) || Linee.sciopero(day)) {
					day++;
				}
				CityWeather.force(day, CityWeather.Wind.CALMO);
				run(s, "time set " + Math.round((day * 24 + hour - 6) * 1000));
				EconomyService.earn(p, 10_000, false, "trapani_mafia.ledger.provincia", "autotest");
				go(s, x, z, 0f);
			});
			return true;
		});
		steps.add(ClientAutotest.waitTicks(60));
		steps.add(ctx -> {
			ctx.check(ctx.sul(s -> Provincia.canLeave(player(s).getX(), player(s).getZ(), to)), "from here one can leave for " + to);
			ClientPlayNetworking.send(new Provincia.Vai(to)); // the ticket
			return true;
		});
		steps.add(ClientAutotest.waitTicks(30));
		steps.add(ctx -> {
			ClientPlayNetworking.send(new Provincia.Vai(to)); // who plays alone sits down and waits for it
			return true;
		});
		steps.add(ctx -> {
			boolean left = ctx.mc.gui.screen() instanceof GitaScreen;
			if (!left && ctx.stepTicks < 700) {
				return false;
			}
			ctx.check(left, "the run for " + to + " leaves with the player");
			return true;
		});
		steps.add(ClientAutotest.waitTicks(40));
		steps.add(ctx -> {
			ctx.screenshot(picture);
			if (ctx.mc.gui.screen() instanceof GitaScreen page) {
				List<String> bad = Scritte.guai(ctx.mc, page);
				ctx.check(bad.isEmpty(), "the page of the way can be read" + (bad.isEmpty() ? "" : ": " + bad));
				page.onClose();
			}
			return true;
		});
		double[] was = new double[3];
		steps.add(ctx -> { // one stays where one has got off: nothing takes one away
			ctx.onServer(s -> {
				ServerPlayer p = player(s);
				if (was[2] != 0 && Math.hypot(p.getX() - was[0], p.getZ() - was[2]) > 0.3) {
					ctx.log(String.format(Locale.ROOT, "moved to %.1f %.1f %.1f, tick %d; near: %s", p.getX(), p.getY(), p.getZ(), ctx.stepTicks,
							p.level().getEntities(p, p.getBoundingBox().inflate(7)).stream().map(e -> e.getType().toShortString() + String.format(Locale.ROOT, " %.1f %.1f", e.getX(), e.getZ())).toList()));
				}
				was[0] = p.getX();
				was[1] = p.getY();
				was[2] = p.getZ();
			});
			return ctx.stepTicks > 260;
		});
		steps.add(ctx -> {
			ctx.screenshot(picture + "-arrivo");
			ctx.onServer(s -> {
				ServerPlayer p = player(s);
				Fermate.Fermata f = Fermate.of(to, with);
				double far = f == null ? -1 : Math.hypot(p.getX() - f.x(), p.getZ() - f.z());
				ctx.check(f != null && far < 5, "one gets off at the stop of " + to + ": " + Math.round(far) + " blocks from it, at " + CityCalendar.clock(CityCalendar.hour(s.overworld().getOverworldClockTime())));
				ctx.check(p.level().canSeeSky(p.blockPosition()), String.format(Locale.ROOT, "in the open, at %.1f %.1f %.1f", p.getX(), p.getY(), p.getZ()));
				var card = BuiltInRegistries.ITEM.getOptional(TrapaniIds.id("cartolina_" + to));
				ctx.check(card.isPresent() && p.getInventory().hasAnyMatching(i -> i.is(card.get())), "with its postcard in the pocket");
			});
			return true;
		});
	}
}
