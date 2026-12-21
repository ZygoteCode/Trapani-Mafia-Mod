package it.trapanimafia.provincia;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.ModLang;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.core.provincia.Comuni.Problema;
import it.trapanimafia.core.provincia.Pendolari;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.sim.Paesani;
import it.trapanimafia.residents.sim.Visitors;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;
import java.util.Locale;
import java.util.function.Function;

/**
 * A word with who comes from the towns of the province every morning (phase 20 [PV-6]): where they are from and how the trip was, with the coach of their line, the
 * train or the coach that stands in for it, as late as the roads make it today; and what is new in their town, from the province that lives. With who lives in a town and
 * is met there (Paesani): how one lives in it, what is new, what they think of who governs it, the paper of the zone.
 */
final class Compaesani implements DialogueOptions.Provider {
	private static final String KEY = "trapani_mafia.compaesani.";

	static void register() {
		DialogueOptions.register(new Compaesani());
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		String home = Paesani.town(r.id());
		if (home != null && r.identity().age() >= 12 && npc.distanceTo(p) <= 8) {
			String name = Comuni.of(home).nome();
			out.add(new DialogueOptions.Option("paese_vita", Component.translatable(KEY + "opzione.vita", name), 30));
			out.add(new DialogueOptions.Option("paese_novita", Component.translatable(KEY + "opzione.novita", name), 31));
			out.add(new DialogueOptions.Option("paese_giornale", Component.translatable(KEY + "opzione.giornale"), 32));
			if (r.identity().age() >= 18 && !home.equals("trapani")) {
				out.add(new DialogueOptions.Option("paese_sindaco", Component.translatable(KEY + "opzione.sindaco"), 33));
			}
			return;
		}
		String town = Visitors.town(r.id());
		if (town != null && npc.distanceTo(p) <= 8) {
			out.add(new DialogueOptions.Option("paese_viaggio", Component.translatable(KEY + "opzione.viaggio"), 30));
			out.add(new DialogueOptions.Option("paese_novita", Component.translatable(KEY + "opzione.novita", Comuni.of(town).nome()), 31));
			out.add(new DialogueOptions.Option("paese_giornale", Component.translatable(KEY + "opzione.giornale"), 32));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		String home = Paesani.town(r.id()), town = home != null ? home : Visitors.town(r.id());
		if (home != null && id.equals("paese_vita")) {
			return DialogueOptions.Reply.of(spoken(l -> l.say(KEY + "vita." + home + "." + r.identity().index() % 2)));
		}
		if (home != null && id.equals("paese_sindaco")) {
			StatoProvincia.Paese state = ProvinciaServer.today(p.level().getServer()).paesi.get(home);
			return state == null ? null : DialogueOptions.Reply.of(spoken(l -> sindaco(l, Comuni.of(home), state)));
		}
		if (town != null && id.equals("paese_giornale")) {
			// the paper of their town, from hand to hand
			Testate paper = Testate.di(Comuni.of(town));
			ServerPlayNetworking.send(p, new ProvinciaServer.Giornale(paper.id()));
			return DialogueOptions.Reply.of(spoken(l -> l.say(KEY + "giornale." + r.identity().age() % 2, paper.nome)));
		}
		if (town == null || !id.equals("paese_viaggio") && !id.equals("paese_novita")) {
			return null;
		}
		StatoProvincia s = ProvinciaServer.today(p.level().getServer());
		return DialogueOptions.Reply.of(spoken(id.equals("paese_viaggio") ? l -> viaggio(l, town, Visitors.run(r.id()), Pendolari.ritardo.applyAsInt(town), r.identity().age()) : l -> novita(l, s, town, r.identity().age())));
	}

	private static Spoken spoken(Function<Racconto<String>, String> says) {
		return new Spoken(says.apply(Racconto.voce(ModLang.SICILIAN)), says.apply(Racconto.voce(ModLang.ITALIAN)), says.apply(Racconto.voce(ModLang.ENGLISH)), "comune");
	}

	/** What one thinks of who governs the town: by how many are with them today. */
	static String sindaco(Racconto<String> in, Comuni.Profilo town, StatoProvincia.Paese state) {
		Amministrazione.Persona who = Amministrazione.di(town, state).sindaco();
		return in.say(KEY + "sindaco." + (state.consenso >= 55 ? "bene" : state.consenso >= 38 ? "cosi" : "male"), who.nome() + " " + who.cognome());
	}

	/** How the trip was: by train, with the coach that stands in for it, by coach on time or late. */
	static String viaggio(Racconto<String> in, String town, String run, int late, int age) {
		String name = Comuni.of(town).nome();
		int k = age % 2;
		if ("treno".equals(run)) {
			return in.say(KEY + "viaggio.treno." + k, name);
		}
		if (run != null && run.startsWith("S")) {
			return in.say(KEY + "viaggio.sostitutivo." + k, name);
		}
		return late >= 2 ? in.say(KEY + "viaggio.tardi." + k, name, run, String.valueOf(late)) : in.say(KEY + "viaggio.puntuale." + k, name, run);
	}

	/** What is new there: something of the last week, the feast that comes, the problem of the moment, or just how the work goes. */
	static String novita(Racconto<String> in, StatoProvincia s, String town, int age) {
		Comuni.Profilo c = Comuni.of(town);
		for (StatoProvincia.Fatto f : s.fatti) {
			if (f.comune().equals(town) && s.giorno - f.giorno() <= 7) {
				return in.say(KEY + "novita.fatto." + age % 2, in.di(f));
			}
		}
		int until = Math.floorMod(c.patrono().ciclo() - CityCalendar.cycleDay(s.giorno), CityCalendar.CYCLE);
		if (until > 0 && until <= 5) {
			return in.say(KEY + "novita.festa", c.nome(), c.patrono().nome(), in.giorni(until));
		}
		Problema bad = s.guaio(town);
		if (bad != null) {
			return in.say(KEY + "novita.guaio." + bad.name().toLowerCase(Locale.ROOT), c.nome());
		}
		return in.say(KEY + "novita.lavoro." + c.filiere().get(age % c.filiere().size()), c.nome());
	}
}
