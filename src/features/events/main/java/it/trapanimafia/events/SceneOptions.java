package it.trapanimafia.events;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.ModLang;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.dialogue.DialogueOptions.Option;
import it.trapanimafia.dialogue.DialogueOptions.Reply;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Census;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.Programme;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.guide.Scene;
import it.trapanimafia.world.guide.Scene.Luogo;
import it.trapanimafia.world.guide.Scene.Quiz;
import it.trapanimafia.world.guide.Scene.Swap;
import it.trapanimafia.world.guide.Scene.Text;
import it.trapanimafia.world.signals.Premises;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.net.URI;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Who tells about a place, and what one says to them (NC-18): at the salt museum, at the Torre di Ligny, at the old fish market, at
 * the port, at the Museo Pepoli and in the Rua Nova somebody of the town stands there by day. They ask a question with three answers
 * and say why, with the source in the chat; the first right answer of the day earns a small thing. They have something to swap, too,
 * once a day.
 */
public final class SceneOptions implements DialogueOptions.Provider {
	/** What a player has done at a place: the day of the last prize and of the last swap, the questions seen, the right answers. */
	record Visit(long prized, long swapped, int seen, int right) {
		static final Visit NONE = new Visit(-1, -1, 0, 0);
		static final Codec<Visit> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.LONG.optionalFieldOf("prized", -1L).forGetter(Visit::prized), Codec.LONG.optionalFieldOf("swapped", -1L).forGetter(Visit::swapped),
				Codec.INT.optionalFieldOf("seen", 0).forGetter(Visit::seen), Codec.INT.optionalFieldOf("right", 0).forGetter(Visit::right)).apply(i, Visit::new));
	}

	static final AttachmentType<Map<String, Visit>> VISITS = AttachmentRegistry.create(TrapaniIds.id("scene_visits"),
			b -> b.persistent(Codec.unboundedMap(Codec.STRING, Visit.CODEC)).copyOnDeath());

	/** The question somebody has been asked and has not answered yet. */
	private record Asked(int npc, String place, int quiz) {
	}

	private final Map<UUID, Asked> asked = new HashMap<>();
	private static Census of;
	private static long chosen = Long.MIN_VALUE;
	private static final Programme.Asking OURS = SceneOptions::duty;
	private static final Map<UUID, Luogo> TELLING = new HashMap<>();

	private SceneOptions() {
	}

	static void register() {
		SceneOptions options = new SceneOptions();
		DialogueOptions.register(options);
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> options.asked.remove(handler.player.getUUID()));
		Programme.register(OURS);
		Premises.open(SceneOptions::place);
	}

	// ------------------------------------------------------------------ who stands there

	/** Chooses who tells at each place: two people of the right trades for each, one day the one and one day the other; who has something else to do that day gives the turn to the next. */
	private static void choose(long day) {
		Census census = ResidentsFeature.census();
		if (census == null || census == of && chosen == day) {
			return;
		}
		of = census;
		chosen = day;
		TELLING.clear();
		for (Luogo l : Scene.all()) {
			List<Resident> fit = new ArrayList<>();
			for (Resident r : census.residents()) {
				if (r.alive && r.identity().age() >= 18 && l.jobs().contains(r.profession().name()) && !TELLING.containsKey(r.id())) {
					fit.add(r);
				}
			}
			fit.sort(Comparator.comparingInt((Resident r) -> l.jobs().indexOf(r.profession().name())).thenComparingLong(r -> CityHash.mix(r.id().getLeastSignificantBits() ^ l.id().hashCode())));
			if (!fit.isEmpty()) {
				int turn = (int) Math.min(Math.floorMod(day, 2L), fit.size() - 1);
				Resident who = null;
				for (int k = 0; k < fit.size() && who == null; k++) {
					Resident r = fit.get((turn + k) % fit.size());
					who = Programme.libero(r, day, l.from() + 0.2, OURS) && Programme.libero(r, day, (l.from() + l.to()) / 2.0, OURS) && Programme.libero(r, day, l.to() - 0.2, OURS) ? r : null;
				}
				TELLING.put((who == null ? fit.get(turn) : who).id(), l);
			}
		}
	}

	private static Programme.Duty duty(Resident r, long day, double hour) {
		choose(day);
		Luogo l = TELLING.get(r.id());
		int[] spot = l == null || hour < l.from() || hour >= l.to() || CityCalendar.quiet(day) ? null : Scene.spot(l);
		return spot == null ? null : new Programme.Duty(Activity.WORK, spot[0], spot[1]);
	}

	private static Premises.Place place(int x, int z) {
		for (Luogo l : Scene.all()) {
			int[] spot = Scene.spot(l);
			if (spot != null && spot[0] == x && spot[1] == z) {
				return new Premises.Place(0, List.of(new Premises.Spot(x, CityTerrain.streetY(x, z) + 1, z, (int) Math.floorMod(CityHash.mix(x * 31L + z), 4L), false)), List.of());
			}
		}
		return null;
	}

	/** Who tells at a place today, whether they are there or not; null when there is nobody of the right trades. For the tests in the game. */
	public static Resident narra(String meta) {
		for (Map.Entry<UUID, Luogo> e : TELLING.entrySet()) {
			if (e.getValue().id().equals(meta) || e.getValue() == Scene.at(meta)) {
				return ResidentsFeature.resident(e.getKey());
			}
		}
		return null;
	}

	/** The place somebody tells about now, or null. */
	private static Luogo telling(CittadinoEntity npc, Resident r) {
		Luogo l = r.onDuty ? TELLING.get(r.id()) : null;
		int[] spot = l == null ? null : Scene.spot(l);
		return spot != null && r.targetX == spot[0] && r.targetZ == spot[1] && Math.hypot(npc.getX() - spot[0] - 0.5, npc.getZ() - spot[1] - 0.5) < 12 ? l : null;
	}

	// ------------------------------------------------------------------ what one says

	private static Visit visit(ServerPlayer p, Luogo l) {
		Map<String, Visit> all = p.getAttached(VISITS);
		return all == null ? Visit.NONE : all.getOrDefault(l.id(), Visit.NONE);
	}

	private static void keep(ServerPlayer p, Luogo l, Visit v) {
		Map<String, Visit> all = new HashMap<>(p.getAttachedOrElse(VISITS, Map.of()));
		all.put(l.id(), v);
		p.setAttached(VISITS, all);
	}

	private static Spoken spoken(Text t) {
		return new Spoken(t.scn(), t.it(), t.en(), "da_verificare");
	}

	private static Item item(String id) {
		return BuiltInRegistries.ITEM.getValue(Identifier.parse(id));
	}

	@Override
	public boolean alone(ServerPlayer player, CittadinoEntity npc, Resident r) {
		Asked a = asked.get(player.getUUID());
		return a != null && a.npc == npc.getId() && telling(npc, r) != null;
	}

	@Override
	public void collect(ServerPlayer player, CittadinoEntity npc, Resident r, List<Option> out) {
		Luogo l = telling(npc, r);
		if (l == null) {
			return;
		}
		Asked a = asked.get(player.getUUID());
		if (a != null && a.npc == npc.getId() && a.place.equals(l.id())) {
			String language = ModLang.code(player);
			List<Text> answers = l.quizzes().get(a.quiz).answers();
			for (int k = 0; k < answers.size(); k++) {
				out.add(new Option("luogo_risposta:" + k, Component.literal(answers.get(k).in(language)), k));
			}
			out.add(new Option("luogo_basta", Component.translatable("trapani_mafia.luogo.option.enough"), 900));
			return;
		}
		out.add(new Option("luogo_quiz", Component.translatable("trapani_mafia.luogo.option.ask"), 1));
		long day = CityCalendar.day(npc.level().getOverworldClockTime());
		if (visit(player, l).swapped != day) {
			for (int k = 0; k < l.swaps().size(); k++) {
				Swap s = l.swaps().get(k);
				boolean has = player.getInventory().countItem(item(s.wants())) >= s.many();
				out.add(has ? new Option("luogo_scambio:" + k, Component.translatable("trapani_mafia.luogo.option.swap", s.many(), new ItemStack(item(s.wants())).getHoverName(), s.back(), new ItemStack(item(s.gives())).getHoverName()), 2 + k)
						: new Option("luogo_serve:" + k, Component.translatable("trapani_mafia.luogo.option.need"), 2 + k));
			}
		}
	}

	@Override
	public Reply handle(ServerPlayer player, CittadinoEntity npc, Resident r, String id) {
		if (!id.startsWith("luogo_")) {
			return null;
		}
		Luogo l = telling(npc, r);
		if (l == null) {
			asked.remove(player.getUUID());
			return new Reply(null, true);
		}
		long day = CityCalendar.day(npc.level().getOverworldClockTime());
		Visit v = visit(player, l);
		if (id.equals("luogo_quiz")) {
			int quiz = v.seen % l.quizzes().size();
			asked.put(player.getUUID(), new Asked(npc.getId(), l.id(), quiz));
			return Reply.of(spoken(l.quizzes().get(quiz).question()));
		}
		if (id.equals("luogo_basta")) {
			asked.remove(player.getUUID());
			return Reply.of(new Spoken("Comu voli. Iu ccà sugnu.", "Come vuole. Io sono qua.", "As you like. I'll be here.", "comune"));
		}
		if (id.startsWith("luogo_risposta:")) {
			Asked a = asked.remove(player.getUUID());
			if (a == null) {
				return Reply.of(null);
			}
			return Reply.of(answer(player, r, l, l.quizzes().get(a.quiz), Integer.parseInt(id.substring("luogo_risposta:".length())), v, day));
		}
		int k = Integer.parseInt(id.substring(id.indexOf(':') + 1));
		Swap s = l.swaps().get(k);
		if (id.startsWith("luogo_serve:")) {
			return Reply.of(spoken(s.text()));
		}
		return Reply.of(swap(player, r, l, s, v, day));
	}

	private static Spoken answer(ServerPlayer player, Resident r, Luogo l, Quiz q, int chosen, Visit v, long day) {
		boolean right = chosen == q.right(), prize = right && v.prized != day;
		keep(player, l, new Visit(prize ? day : v.prized, v.swapped, v.seen + 1, v.right + (right ? 1 : 0)));
		if (right) {
			r.relation(player.getUUID()).changeAffinity(2);
			ResidentsFeature.markDirty();
		}
		if (prize) {
			ItemStack gift = new ItemStack(item(l.prize()));
			player.sendSystemMessage(Component.translatable("trapani_mafia.luogo.prize", gift.getHoverName()).withStyle(ChatFormatting.GREEN));
			give(player, gift);
		}
		player.sendSystemMessage(Component.translatable("trapani_mafia.luogo.source", Component.literal(q.source()).withStyle(s -> s.withUnderlined(true).withClickEvent(new ClickEvent.OpenUrl(URI.create(q.url())))))
				.withStyle(ChatFormatting.GRAY));
		Text why = q.why();
		return right ? new Spoken("Giustu! " + why.scn(), "Giusto! " + why.it(), "Right! " + why.en(), "da_verificare")
				: new Spoken("Nonzi. " + why.scn(), "No no. " + why.it(), "Oh no. " + why.en(), "da_verificare");
	}

	/** Into the pockets, or at the player's feet when they are full. */
	private static void give(ServerPlayer player, ItemStack stack) {
		if (!player.getInventory().add(stack) || !stack.isEmpty()) {
			player.drop(stack, false, net.minecraft.util.Prediction.SERVER_ONLY);
		}
	}

	private static Spoken swap(ServerPlayer player, Resident r, Luogo l, Swap s, Visit v, long day) {
		Item wanted = item(s.wants());
		if (v.swapped == day || player.getInventory().countItem(wanted) < s.many()) {
			return spoken(s.text());
		}
		int left = s.many();
		for (int slot = 0; slot < player.getInventory().getContainerSize() && left > 0; slot++) {
			ItemStack stack = player.getInventory().getItem(slot);
			if (stack.is(wanted)) {
				int take = Math.min(left, stack.getCount());
				stack.shrink(take);
				left -= take;
			}
		}
		give(player, new ItemStack(item(s.gives()), s.back()));
		keep(player, l, new Visit(v.prized, day, v.seen, v.right));
		r.relation(player.getUUID()).changeAffinity(3);
		ResidentsFeature.markDirty();
		return new Spoken("Affari fattu! Grazzi assai.", "Affare fatto! Grazie tante.", "Done! Many thanks.", "comune");
	}
}
