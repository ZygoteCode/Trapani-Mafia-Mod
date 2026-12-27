package it.trapanimafia.silvestro;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.ArrayList;
import java.util.List;

/**
 * Who has signed for a night with lights and without bangs (phase 31 [CB-44]). Pure.
 *
 * @param anno     of which end of the year; {@code portate} how many families whoever plays has brought; {@code chiesti} whom they have asked, one each
 * @param giocatori who of the players has signed
 * @param vinti    the years in which it was enough
 */
record Adesioni(long anno, int portate, List<String> chiesti, List<String> giocatori, List<Long> vinti) {
	static final Adesioni NESSUNA = new Adesioni(-1, 0, List.of(), List.of(), List.of());
	static final Codec<Adesioni> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.LONG.optionalFieldOf("anno", -1L).forGetter(Adesioni::anno), Codec.INT.optionalFieldOf("portate", 0).forGetter(Adesioni::portate),
			Codec.STRING.listOf().optionalFieldOf("chiesti", List.of()).forGetter(Adesioni::chiesti), Codec.STRING.listOf().optionalFieldOf("giocatori", List.of()).forGetter(Adesioni::giocatori),
			Codec.LONG.listOf().optionalFieldOf("vinti", List.of()).forGetter(Adesioni::vinti)).apply(i, Adesioni::new));
	/** So many families are needed; so many come by themselves until the evening of the thirty-first; a neighbour one has spoken to brings the whole staircase. */
	static final int SERVONO = 150, DA_SOLE = 102, SCALA = 8;

	Adesioni del(long day) {
		return anno == Diario.anno(day) ? this : new Adesioni(Diario.anno(day), 0, List.of(), List.of(), vinti);
	}

	/** How many have signed without anybody asking, from nine of the twenty-sixth to six in the evening of the last day. */
	static int daSole(boolean last, double hour) {
		double each = Math.clamp((hour - 9) / 9.0, 0, 1);
		return (int) Math.round(DA_SOLE * (last ? 0.55 + 0.45 * each : 0.55 * each));
	}

	int firme(boolean last, double hour) {
		return daSole(last, hour) + portate + giocatori.size();
	}

	Adesioni firma(String player) {
		return giocatori.contains(player) ? this : new Adesioni(anno, portate, chiesti, piu(giocatori, player), vinti);
	}

	/** Somebody has been asked, and has said yes or no: nobody is asked twice. */
	Adesioni chiesto(String who, boolean yes) {
		return chiesti.contains(who) ? this : new Adesioni(anno, portate + (yes ? SCALA : 0), piu(chiesti, who), giocatori, vinti);
	}

	Adesioni vinto() {
		if (vinti.contains(anno)) {
			return this;
		}
		List<Long> won = new ArrayList<>(vinti);
		won.add(anno);
		return new Adesioni(anno, portate, chiesti, giocatori, List.copyOf(won));
	}

	private static List<String> piu(List<String> all, String one) {
		List<String> out = new ArrayList<>(all);
		out.add(one);
		return List.copyOf(out);
	}

	/** Whether somebody says yes: the old and who has small children nearly always, who has a dog always, a boy of twenty one time in three. {@code roll} from 0 to 99. */
	static boolean dice(int age, boolean children, boolean dog, int roll) {
		return dog || roll < (age >= 62 ? 88 : children ? 80 : age < 27 ? 34 : 58);
	}
}
