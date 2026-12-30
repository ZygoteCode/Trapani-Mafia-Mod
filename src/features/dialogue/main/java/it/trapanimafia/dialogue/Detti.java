package it.trapanimafia.dialogue;

import net.minecraft.commands.arguments.StringArgument;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.CityWeather;
import it.trapanimafia.core.TrapaniCommands;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.residents.model.Resident;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;
import java.util.Set;

/**
 * The words of respect and of wisdom, and the gestures (phase 11 [10, 28]; docs/studi/CULTURA_SICILIANA.md, 4 and 5): the <i>vossìa</i> one gives to the old,
 * who are glad of it because the young no longer use it; the proverb the old say at the right moment, with its subtitles (the hour, the season, the wind, the feast,
 * a child far away, the Comune under the commission); and the gestures of the player, the <i>nzù</i> of the chin that says no, the hand like an artichoke that
 * asks «what do you want?», the greeting.
 */
final class Detti implements DialogueOptions.Provider {
	/** A proverb: what is said, in Sicilian, Italian and English. Traditional sayings, to be checked by a speaker of the place. */
	record Proverbio(String id, String scn, String it, String en) {
	}

	private static final Proverbio ALBA = new Proverbio("alba", "Cu dormi nun pigghia pisci.", "Chi dorme non piglia pesci.", "Who sleeps catches no fish.");
	private static final Proverbio TAVOLA = new Proverbio("tavola", "Cu mancia sulu s'affuca.", "Chi mangia da solo si strozza.", "Who eats alone chokes.");
	private static final Proverbio SERA = new Proverbio("sera", "Russu di sira, bon tempu si spera.", "Rosso di sera, bel tempo si spera.", "Red at evening, good weather is hoped for.");
	private static final Proverbio AGOSTO = new Proverbio("agosto", "Austu riustu, capu d'invernu.", "Agosto, capo d'inverno: l'estate sta finendo.", "August is the head of winter: summer is ending.");
	private static final Proverbio NATALE = new Proverbio("natale", "Natali cu li toi, Pasqua cu cu voi.", "Natale con i tuoi, Pasqua con chi vuoi.", "Christmas with your family, Easter with whoever you like.");
	private static final Proverbio PASQUA = new Proverbio("pasqua", "Tintu è cu nun mancia a cassata a matina ri Pasqua.", "Povero chi non mangia la cassata la mattina di Pasqua.", "Wretched is who eats no cassata on Easter morning.");
	private static final Proverbio VENTO = new Proverbio("vento", "Sciroccu chiaru e tramuntana scura, mettiti a mari senza paura.", "Scirocco chiaro e tramontana scura, mettiti in mare senza paura.", "Clear scirocco and dark north wind, go to sea without fear.");
	private static final Proverbio LONTANO = new Proverbio("lontano", "Cu nesci, arrinesci.", "Chi esce, riesce: chi parte trova la sua strada.", "Who leaves, succeeds.");
	private static final Proverbio TESTA = new Proverbio("testa", "U pisci feti dâ testa.", "Il pesce puzza dalla testa.", "The fish stinks from the head.");
	private static final Proverbio GUSTO = new Proverbio("gusto", "Unni c'è gustu, nun c'è pirdenza.", "Dove c'è gusto, non c'è perdita.", "Where there is pleasure there is no loss.");
	private static final List<Proverbio> ALWAYS = List.of(
			new Proverbio("lingua", "Cu avi lingua, passa u mari.", "Chi ha lingua passa il mare: chiedendo si arriva ovunque.", "Who has a tongue crosses the sea."),
			new Proverbio("compagnia", "Megghiu sulu ca mali accumpagnatu.", "Meglio soli che male accompagnati.", "Better alone than in bad company."),
			new Proverbio("spartiri", "Cu sparti, havi a megghiu parti.", "Chi divide ha la parte migliore.", "Who shares gets the better part."),
			new Proverbio("tempu", "U tempu è galantomu.", "Il tempo è galantuomo: prima o poi rende giustizia.", "Time is a gentleman: sooner or later it gives justice."));

	/** The proverb for the moment: the feast first, then the wind, the hour, what one is doing, the family; else one of those good at any time. */
	static Proverbio of(long day, double hour, CityWeather.Wind wind, Activity doing, boolean childFar, boolean commission, int index) {
		int cycle = CityCalendar.cycleDay(day);
		if (it.trapanimafia.core.DailyEvents.christmas(day)) {
			return NATALE;
		}
		if (cycle == CityCalendar.EASTER_DAY) {
			return PASQUA;
		}
		if (cycle >= 14 && cycle <= 17) {
			return AGOSTO;
		}
		if (commission) {
			return TESTA;
		}
		if (wind == CityWeather.Wind.SCIROCCO) {
			return VENTO;
		}
		if (hour >= 4 && hour < 7.5) {
			return ALBA;
		}
		if (hour >= 12.5 && hour < 15) {
			return TAVOLA;
		}
		if (hour >= 18 && hour < 20.5) {
			return SERA;
		}
		if (doing == Activity.BAR || doing == Activity.MARKET || doing == Activity.RESTAURANT) {
			return GUSTO;
		}
		if (childFar) {
			return LONTANO;
		}
		return ALWAYS.get(Math.floorMod(index + (int) day, ALWAYS.size()));
	}

	static void register() {
		DialogueOptions.register(new Detti());
		// the gestures of the player, for who is about
		TrapaniCommands.contribute((root, context) -> root.then(Commands.literal("gesto")
				.then(Commands.argument("quale", StringArgument.word()).suggests(TrapaniCommands.suggerisce((c, b) -> {
					for (String g : GESTURES) {
						b.suggest(g);
					}
					return b.buildFuture();
				})).executes(c -> gesture(c.getSource().getPlayerOrException(), StringArgument.getString(c, "quale"))))));
	}

	static final List<String> GESTURES = List.of("nzu", "carciofo", "saluto");

	private static int gesture(ServerPlayer p, String which) {
		if (!GESTURES.contains(which)) {
			p.sendSystemMessage(Component.translatable("trapani_mafia.gesto.non_so"));
			return 0;
		}
		Component said = Component.translatable("trapani_mafia.gesto." + which, p.getName()).withStyle(ChatFormatting.ITALIC, ChatFormatting.GRAY);
		for (ServerPlayer other : p.level().getServer().getPlayerList().getPlayers()) {
			if (other.level() == p.level() && other.distanceTo(p) < 24) {
				other.sendSystemMessage(said);
			}
		}
		// the nearest citizen answers in kind
		CittadinoEntity near = null;
		for (CittadinoEntity e : p.level().getEntitiesOfClass(CittadinoEntity.class, p.getBoundingBox().inflate(5))) {
			if (near == null || e.distanceTo(p) < near.distanceTo(p)) {
				near = e;
			}
		}
		if (near != null) {
			near.gesture(switch (which) {
				case "nzu" -> Gesto.NZU;
				case "carciofo" -> Gesto.MANO_A_CARCIOFO;
				default -> Gesto.SALUTA;
			});
		}
		return 1;
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		int age = r.identity().age();
		if (age < 60 || npc.distanceTo(p) > 8) {
			return;
		}
		long day = CityCalendar.day(p.level().getOverworldClockTime());
		Resident.Relation rel = r.relationOrNull(p.getUUID());
		if (age >= 70 && (rel == null || !rel.memories.contains("vossia:" + day))) {
			out.add(new DialogueOptions.Option("vossia", Component.translatable("trapani_mafia.detti.opzione_vossia"), 20));
		}
		out.add(new DialogueOptions.Option("proverbio", Component.translatable("trapani_mafia.detti.opzione_proverbio"), 60));
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		long clock = p.level().getOverworldClockTime(), day = CityCalendar.day(clock);
		switch (id) {
			case "vossia" -> {
				Resident.Relation rel = r.relation(p.getUUID());
				rel.remember("vossia:" + day);
				rel.changeAffinity(2);
				ResidentsFeature.markDirty();
				return DialogueOptions.Reply.of(Dialogue.say(npc, r, p, "vossia", null).orElse(null));
			}
			case "proverbio" -> {
				boolean far = it.trapanimafia.residents.sim.Lontani.of(r) != null;
				Proverbio said = of(day, CityCalendar.hour(clock), CityWeather.of(day), r.activity, far, it.trapanimafia.core.Prefettura.dissolved.getAsBoolean(),
						r.identity().index());
				DialogueLine line = new DialogueLine("proverbio." + said.id(), "proverbio", said.scn(), said.it(), said.en(),
						new DialogueLine.Conditions(-1, -1, Set.of(), Set.of(), -100, 100, 0, 200, null, Set.of(), false), "da_verificare", 1);
				npc.gesture(Gesto.INDICA);
				return DialogueOptions.Reply.of(Spoken.of(line, Spoken.vars(r, p.getGameProfile().name(), null)));
			}
			default -> {
				return null;
			}
		}
	}
}
