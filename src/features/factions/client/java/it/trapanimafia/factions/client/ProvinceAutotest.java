package it.trapanimafia.factions.client;

import it.trapanimafia.client.test.ClientAutotest;
import it.trapanimafia.client.test.ClientAutotest.Step;
import it.trapanimafia.factions.FactionsFeature;
import it.trapanimafia.factions.ProvinceWorld;
import it.trapanimafia.factions.ProvincialGroup;
import it.trapanimafia.residents.sim.RoutinePlanner;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Autotest of the groups of the province: seven fictional groups, each on its own, allied with an organisation of
 * Trapani or in a network; an operation of the forces of order makes the news of the day, and the news app shows
 * it with the names in place.
 */
final class ProvinceAutotest {
	private static String headline;

	private ProvinceAutotest() {
	}

	static void register() {
		List<Step> steps = new ArrayList<>();
		steps.add(ctx -> {
			ctx.onServer(server -> {
				ProvinceWorld.State s = FactionsFeature.province(server);
				ctx.check(s.strength().size() == ProvincialGroup.values().length, "the groups of the province: " + s.strength().size());
				int networks = 0, allied = 0, alone = 0;
				for (ProvincialGroup g : ProvincialGroup.values()) {
					switch (ProvinceWorld.stance(s, g).kind()) {
						case "rete" -> networks++;
						case "alleato" -> allied++;
						default -> alone++;
					}
				}
				ctx.check(networks + allied + alone == ProvincialGroup.values().length && Set.of("rete", "alleato", "autonomo")
								.containsAll(java.util.Arrays.stream(ProvincialGroup.values()).map(g -> ProvinceWorld.stance(s, g).kind()).toList()),
						"each group is on its own, allied with Trapani or in a network: " + networks + " in networks, " + allied + " allied, " + alone + " alone");
				server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withSuppressedOutput(), "trapani provincia");
				server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withSuppressedOutput(), "trapani provincia operazione");
				long day = RoutinePlanner.day(server.overworld().getOverworldClockTime());
				ProvinceWorld.State after = FactionsFeature.province(server);
				headline = null;
				for (String e : after.events()) {
					String[] p = e.split("\\|", 2);
					if (p.length == 2 && Long.parseLong(p[0]) == day && p[1].startsWith("trapani_mafia.news.province.operation")) {
						headline = p[1];
					}
				}
				ctx.check(headline != null, "an operation of the forces of order in the province: " + headline);
				ctx.check(ProvinceWorld.news(after, day) != null
								&& it.trapanimafia.phone.NewsDesk.headlines(day, server.overworld().getSeed()).stream().anyMatch(h -> h.startsWith("trapani_mafia.news.province.")),
						"the Gazzetta della Falce has the news from the province");
			});
			return true;
		});
		steps.add(ctx -> {
			if (headline == null) {
				return true;
			}
			String text = it.trapanimafia.phone.client.PhoneClient.headline(headline).getString();
			ctx.check(text.contains("«") && !text.contains("%") && !text.contains("trapani_mafia."),
					"the news app shows it with the names in place: " + text);
			return true;
		});
		ClientAutotest.scenario("city", steps);
	}
}
