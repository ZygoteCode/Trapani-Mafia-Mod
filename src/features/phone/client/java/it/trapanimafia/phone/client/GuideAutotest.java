package it.trapanimafia.phone.client;

import it.trapanimafia.client.test.ClientAutotest;
import it.trapanimafia.client.test.ClientAutotest.Step;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.client.Navigator;
import it.trapanimafia.world.route.Directions;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Autotest of the guide, the map and the navigator (NC-11, NC-12, NC-13, NC-96), with the mouse as a player would: the guide opens
 * from its sign, a search finds the Torre di Ligny, its page leads there, the panel and the minimap show the way, straying from it
 * makes another, arriving ends it; the map is dragged, enlarged and touched.
 */
final class GuideAutotest {
	private static double before;
	private static Object first;

	private GuideAutotest() {
	}

	private static PhoneScreen phone(ClientAutotest.Context ctx) {
		return ctx.mc.gui.screen() instanceof PhoneScreen p ? p : null;
	}

	/** A click of the left button on a point of the screen. */
	private static void touch(PhoneScreen phone, int[] at) {
		MouseButtonEvent e = new MouseButtonEvent(at[0], at[1], new MouseButtonInfo(1, 0));
		phone.mouseClicked(e, false);
		phone.mouseReleased(e);
	}

	private static Step teleport(java.util.function.Supplier<double[]> where) {
		return ctx -> {
			double[] to = where.get();
			if (to != null) {
				ctx.onServer(s -> {
					ServerPlayer p = s.getPlayerList().getPlayers().getFirst();
					p.teleportTo(TrapaniWorld.level(s), to[0], CityTerrain.standY(to[0], to[1]), to[1], Set.of(), p.getYRot(), 5f, true);
				});
			}
			return true;
		};
	}

	private static double[] along(double metres) {
		Navigator.Walk w = Navigator.walk();
		return w == null ? null : Directions.at(w.path(), w.along(), metres);
	}

	static void register() {
		List<Step> steps = new ArrayList<>();
		steps.add(ctx -> {
			Navigator.stop();
			ctx.onServer(s -> {
				ServerPlayer p = s.getPlayerList().getPlayers().getFirst();
				s.getCommands().performPrefixedCommand(s.createCommandSourceStack().withSuppressedOutput(), "time set 4000");
				s.getCommands().performPrefixedCommand(p.createCommandSourceStack().withSuppressedOutput(), "trapani vai meta cattedrale");
			});
			return true;
		});
		steps.add(ClientAutotest.waitTicks(60));
		steps.add(ctx -> {
			ctx.mc.gui.setScreen(new PhoneScreen());
			return true;
		});
		steps.add(ClientAutotest.waitTicks(5));
		steps.add(ctx -> {
			ctx.screenshot("95-telefono-app");
			PhoneScreen phone = phone(ctx);
			if (phone != null) {
				touch(phone, phone.sign("guida"));
				ctx.check(phone.current() instanceof GuideApp, "a touch on its sign opens the guide");
			}
			return true;
		});
		steps.add(ctx -> ctx.stepTicks > 100 || phone(ctx) != null && phone(ctx).current() instanceof GuideApp g && !g.shown().isEmpty());
		steps.add(ctx -> {
			if (phone(ctx) != null && phone(ctx).current() instanceof GuideApp g) {
				ctx.check(g.shown().size() >= 50, "the Atlante lists its places: " + g.shown().size());
				ctx.screenshot("95b-guida-atlante");
				phone(ctx).type("ligny");
			}
			return true;
		});
		steps.add(ClientAutotest.waitTicks(15));
		steps.add(ctx -> {
			if (phone(ctx) != null && phone(ctx).current() instanceof GuideApp g) {
				ctx.check(!g.shown().isEmpty() && g.shown().getFirst().id().equals("meta:torre_di_ligny"), "searching «ligny» finds the tower: "
						+ g.shown().stream().limit(3).map(f -> f.id()).toList());
				ctx.screenshot("95c-guida-ricerca");
				touch(phone(ctx), phone(ctx).content(40, 8));
				ctx.check(g.opened() != null, "a touch on the row opens its page");
			}
			return true;
		});
		steps.add(ClientAutotest.waitTicks(5));
		steps.add(ctx -> {
			if (phone(ctx) != null && phone(ctx).current() instanceof GuideApp g && g.opened() != null) {
				ctx.screenshot("95d-guida-scheda");
				touch(phone(ctx), phone(ctx).content(g.guide()[0], g.guide()[1]));
			}
			ctx.check(ctx.mc.gui.screen() == null && Navigator.chosen() != null, "«Guidami» puts the phone away and sets the goal");
			return true;
		});
		steps.add(ctx -> ctx.stepTicks > 200 || Navigator.walk() != null);
		steps.add(ClientAutotest.waitTicks(40));
		steps.add(ctx -> {
			Navigator.Walk w = Navigator.walk();
			ctx.check(w != null && w.path().metres() > 400, "the way from the cathedral to the tower: " + (w == null ? null : (int) w.path().metres() + " m, " + w.steps().size() + " steps"));
			ctx.check(Navigator.saying() != null && !Navigator.saying().contains("trapani_mafia."), "the panel says: " + Navigator.saying());
			ctx.screenshot("95e-navigatore");
			return true;
		});
		// forty metres on: the panel follows
		steps.add(teleport(() -> along(60)));
		steps.add(ClientAutotest.waitTicks(30));
		steps.add(ctx -> {
			ctx.check(Navigator.at() > 40 && Navigator.at() < 80, "who walks is followed along the way: " + Navigator.at());
			before = Navigator.walk() == null ? 0 : Navigator.walk().path().metres();
			first = Navigator.walk();
			return true;
		});
		// astray, two streets away: another way is worked out
		steps.add(teleport(() -> {
			double[] at = along(60);
			return at == null ? null : new double[] {at[0] + 8, at[1] + 60};
		}));
		steps.add(ctx -> ctx.stepTicks > 300 || Navigator.walk() != null && Navigator.walk() != first);
		steps.add(ctx -> {
			ctx.check(Navigator.walk() != null && Navigator.walk() != first, "astray, another way is worked out: " + (int) before + " m before, "
					+ (Navigator.walk() == null ? -1 : (int) Navigator.walk().path().metres()) + " now");
			return true;
		});
		steps.add(teleport(() -> Navigator.chosen() == null ? null : new double[] {Navigator.chosen().x() + 0.5, Navigator.chosen().z() + 0.5}));
		steps.add(ClientAutotest.waitTicks(30));
		steps.add(ctx -> {
			ctx.check(Navigator.chosen() == null, "arriving ends the walk");
			PhoneScreen phone = new PhoneScreen();
			ctx.mc.gui.setScreen(phone);
			phone.open(PhoneApps.apps().stream().filter(a -> a.id().equals("mappa")).findFirst().orElseThrow());
			return true;
		});
		steps.add(ClientAutotest.waitTicks(40));
		steps.add(ctx -> {
			ctx.screenshot("95f-mappa");
			if (phone(ctx) != null && phone(ctx).current() instanceof MapApp m) {
				double[] was = m.middle();
				int[] from = phone(ctx).content(60, 150);
				MouseButtonEvent e = new MouseButtonEvent(from[0], from[1], new MouseButtonInfo(1, 0));
				phone(ctx).mouseClicked(e, false);
				phone(ctx).mouseDragged(new MouseButtonEvent(from[0] - 40, from[1], new MouseButtonInfo(1, 0)), -40, 0);
				phone(ctx).mouseReleased(new MouseButtonEvent(from[0] - 40, from[1], new MouseButtonInfo(1, 0)));
				ctx.check(m.middle()[0] > was[0] + 20, "dragging moves the map: " + was[0] + " -> " + m.middle()[0]);
				for (int k = 0; k < 5; k++) {
					phone(ctx).mouseScrolled(from[0], from[1], 0, -1);
				}
			}
			return true;
		});
		steps.add(ClientAutotest.waitTicks(40));
		steps.add(ctx -> {
			ctx.screenshot("95g-mappa-da-lontano");
			if (phone(ctx) != null && phone(ctx).current() instanceof MapApp) {
				for (int k = 0; k < 6; k++) {
					phone(ctx).mouseScrolled(phone(ctx).content(80, 120)[0], phone(ctx).content(80, 120)[1], 0, 1);
				}
				touch(phone(ctx), phone(ctx).content(80, 120));
			}
			return true;
		});
		steps.add(ClientAutotest.waitTicks(30));
		steps.add(ctx -> {
			ctx.check(phone(ctx) != null && phone(ctx).current() instanceof MapApp m && m.chosen() != null, "a touch on the map says what is there");
			ctx.screenshot("95h-mappa-luogo");
			ctx.mc.gui.setScreen(null);
			return true;
		});
		ClientAutotest.scenario("city", steps);
	}
}
