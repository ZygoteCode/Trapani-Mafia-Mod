package it.trapanimafia.realestate.client;

import it.trapanimafia.client.test.ClientAutotest;
import it.trapanimafia.client.test.ClientAutotest.Step;
import it.trapanimafia.client.test.Scritte;
import it.trapanimafia.realestate.Pagine;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Every sheet the server can put before somebody (phase 33), opened one after the other as it is for who has nothing to do with it: that it can be opened, that what is written in it can be read. A
 * part of the scenario of its own: {@code parte Fogli}.
 */
final class FogliAutotest {
	private FogliAutotest() {
	}

	static void register() {
		List<Step> steps = new ArrayList<>();
		int[] at = {0, 0, 0};
		steps.add(ctx -> {
			ctx.stepTicks = 0;
			List<String> all = Pagine.libri();
			if (at[0] >= all.size()) {
				ctx.check(at[2] > 20, "sheets with something in them: " + at[2] + " of " + all.size());
				ctx.mc.gui.setScreen(null);
				return true;
			}
			String kind = all.get(at[0]), name = String.format(Locale.ROOT, "foglio-%03d-%s", at[0], kind);
			switch (at[1]++) {
				case 0 -> {
					ctx.mc.gui.setScreen(null);
					ctx.onServer(s -> {
						ServerPlayer p = s.getPlayerList().getPlayers().getFirst();
						try {
							Pagine.mostra(p, kind + ":");
						} catch (RuntimeException e) { // a sheet about something in particular: there is none about nothing
							ctx.log("il foglio " + kind + " vuole sapere di che cosa: " + e);
							Pagine.chiudi(p);
						}
					});
				}
				case 8 -> {
					if (ctx.mc.gui.screen() instanceof FoglioScreen sheet) {
						at[2]++;
						ctx.screenshot(name);
						List<String> bad = Scritte.guai(ctx.mc, sheet);
						ctx.check(bad.isEmpty(), "the sheet «" + kind + "» can be read" + (bad.isEmpty() ? "" : ": " + bad));
					} else {
						at[0]++;
						at[1] = 0;
					}
				}
				case 10, 11, 12, 13, 14, 15, 16, 17, 18, 19, 20, 21, 22, 23 -> {
					if (ctx.mc.gui.screen() instanceof FoglioScreen sheet) {
						sheet.mouseScrolled(sheet.width / 2.0, sheet.height / 2.0, 0, -3);
						sheet.mouseScrolled(sheet.width / 2.0, sheet.height / 2.0, 0, -3);
					}
				}
				case 25 -> {
					if (ctx.mc.gui.screen() instanceof FoglioScreen sheet && sheet.lungo()) {
						ctx.screenshot(name + "-sotto");
					}
				}
				case 27 -> {
					at[0]++;
					at[1] = 0;
				}
				default -> {
				}
			}
			return false;
		});
		ClientAutotest.scenario("city", steps);
	}
}
