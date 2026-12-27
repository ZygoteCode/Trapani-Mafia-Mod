package it.trapanimafia.quotidiano.voci;

import com.mojang.serialization.Codec;
import it.trapanimafia.core.CityWeather;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.core.provincia.Tempo;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.quotidiano.Vita;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.world.gen.CityHash;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.List;

/**
 * The peasant's almanac (phase 32 [AD-83]): a saying a day about what the weather will do tomorrow; the day after, one sees whether it was right. Three are of the tradition and stand in the collections of proverbs, the others are of this
 * almanac, and the page says which is which. The first is always right, because it says everything. Who has worked in the open for fifty years knows them all, and tells one when asked. The reckoning is pure.
 */
public final class Lunario implements DialogueOptions.Provider {
	/** What a saying promises for tomorrow. */
	public enum Promette {
		SEMPRE, PIOGGIA, ASCIUTTO, VENTO, CALDO, FRESCO
	}

	/** A saying: which one, what it promises, in which months one says it, whether it is of the tradition. */
	public record Detto(int n, Promette cosa, int dal, int al, boolean antico) {
		boolean mese(int month) {
			return dal <= al ? month >= dal && month <= al : month >= dal || month <= al;
		}
	}

	public static final List<Detto> DETTI = List.of(new Detto(0, Promette.SEMPRE, 1, 12, true), new Detto(1, Promette.PIOGGIA, 10, 4, true), new Detto(2, Promette.PIOGGIA, 9, 5, true), new Detto(3, Promette.VENTO, 1, 12, false), new Detto(4, Promette.CALDO, 5, 9, false),
			new Detto(5, Promette.FRESCO, 10, 3, false), new Detto(6, Promette.ASCIUTTO, 4, 10, false), new Detto(7, Promette.VENTO, 10, 5, false), new Detto(8, Promette.PIOGGIA, 10, 3, false), new Detto(9, Promette.CALDO, 6, 9, false),
			new Detto(10, Promette.ASCIUTTO, 1, 12, false), new Detto(11, Promette.FRESCO, 11, 2, false), new Detto(12, Promette.VENTO, 1, 12, false), new Detto(13, Promette.PIOGGIA, 9, 5, false));
	private static final String K = "trapani_mafia.lunario.";
	/** The sayings somebody has told a player. */
	private static final AttachmentType<List<Integer>> IMPARATI = AttachmentRegistry.create(TrapaniIds.id("lunario_imparati"), b -> b.persistent(Codec.INT.listOf()).copyOnDeath());

	private Lunario() {
	}

	static void register() {
		IMPARATI.identifier();
		DialogueOptions.register(new Lunario());
	}

	private static List<Detto> diStagione(long day) {
		int month = Tempo.mese(day);
		return DETTI.stream().filter(d -> d.mese(month)).toList();
	}

	/** The saying of a day. Whoever has said them for fifty years looks at the sky before: more often than not they pick one that has a chance. */
	public static Detto di(long day) {
		List<Detto> may = diStagione(day);
		boolean looks = Math.floorMod(CityHash.mix(day * 4_441 + 9), 100L) < 46;
		List<Detto> right = looks ? may.stream().filter(d -> avvera(d, day)).toList() : List.of();
		List<Detto> from = right.isEmpty() ? may : right;
		return from.get((int) Math.floorMod(CityHash.mix(day * 7_907 + 5), (long) from.size()));
	}

	/** What somebody says when asked: each has their own, for three days. */
	static Detto diUno(long day, long who) {
		List<Detto> may = diStagione(day);
		return may.get((int) Math.floorMod(CityHash.mix(who ^ day / 3 * 977), (long) may.size()));
	}

	/** Whether the day after did as the saying said. */
	public static boolean avvera(Detto d, long day) {
		Tempo.Giorno now = Tempo.di(day), then = Tempo.di(day + 1);
		return switch (d.cosa) {
			case SEMPRE -> true;
			case PIOGGIA -> then.pioggia() >= 2;
			case ASCIUTTO -> then.pioggia() < 2;
			case VENTO -> then.vento() != CityWeather.Wind.CALMO;
			case CALDO -> then.massima() >= now.massima() + 1 || then.massima() >= 31;
			case FRESCO -> then.massima() <= now.massima() - 1 || then.massima() <= 13;
		};
	}

	/** How many of the last days it has been right. */
	public static int giuste(long day, int days) {
		int n = 0;
		for (int k = 1; k <= days; k++) {
			n += avvera(di(day - k), day - k) ? 1 : 0;
		}
		return n;
	}

	public static int imparati(ServerPlayer p) {
		return p.getAttachedOrElse(IMPARATI, List.of()).size();
	}

	private static Component t(String key, Object... args) {
		return Component.translatable(K + key, args);
	}

	/** At the foot of the forecast: what the app does not know. Pure. */
	public static void scrive(Pagina.Penna w, long day, int learnt) {
		Detto d = di(day), had = di(day - 1);
		w.riga().titolo(t("titolo")).testo(Component.literal("«").append(t("detto." + d.n)).append("»")).piccolo(t("vuol_dire." + d.n)).piccolo(t(d.antico ? "antico" : "nostro"));
		boolean right = avvera(had, day - 1);
		Component then = t(had.cosa == Promette.SEMPRE ? "ieri.sempre" : right ? "ieri.si" : "ieri.no", t("detto." + had.n));
		if (right) {
			w.buono(then);
		} else {
			w.testo(then);
		}
		w.piccolo(t("conto", giuste(day, 7)));
		if (learnt > 0) {
			w.piccolo(t("imparati", learnt, DETTI.size()));
		}
	}

	// ------------------------------------------------------------------ who knows them

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		if (r.profession() == Profession.CONTADINO || r.profession() == Profession.PESCATORE || r.profession() == Profession.SALINARO || r.identity().age() >= 72) {
			out.add(new DialogueOptions.Option("lunario/detto", t("opzione"), 63));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		if (!id.equals("lunario/detto")) {
			return null;
		}
		Detto d = diUno(Vita.giorno(p), r.id().getLeastSignificantBits());
		List<Integer> had = p.getAttachedOrElse(IMPARATI, List.of());
		if (!had.contains(d.n)) {
			List<Integer> next = new ArrayList<>(had);
			next.add(d.n);
			p.setAttached(IMPARATI, List.copyOf(next));
			Vita.affetto(p, r, 1);
			Vita.scrive(p, ChatFormatting.AQUA, "lunario.nuovo", t("detto." + d.n));
			if (next.size() == DETTI.size()) {
				Vita.scrive(p, ChatFormatting.GOLD, "lunario.tutti");
			}
		}
		return DialogueOptions.Reply.of(Spoken.key(K + "dice." + d.n));
	}
}
