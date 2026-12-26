package it.trapanimafia.sanita;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * What a player has done in the health service (phase 27 [OS-39…OS-42]), kept with them. Pure.
 *
 * @param mestiere what one is hired as now, or nothing
 * @param turni    how many shifts of each trade
 * @param esame    the trade one is being examined for, with how many answers, how many right, and from which day one may answer
 * @param idoneo   the trades whose examination has been passed
 * @param lezioni  the days of study, or the trial landings, of each trade; {@code studiato} the day of the last
 * @param riposo   until which hour of the world one rests after a shift
 * @param voto     how the shifts have gone, from 0 to 100, the last ones more than the first
 */
public record Curriculum(String mestiere, Map<String, Integer> turni, String esame, int risposte, int giuste, long prossimo, Set<String> idoneo, Map<String, Integer> lezioni, long studiato, double riposo, int voto) {
	public static final Curriculum VUOTO = new Curriculum("", Map.of(), "", 0, 0, -1, Set.of(), Map.of(), -1, 0, 70);
	private static final Codec<Map<String, Integer>> CONTI = Codec.unboundedMap(Codec.STRING, Codec.INT);
	public static final Codec<Curriculum> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.STRING.optionalFieldOf("mestiere", "").forGetter(Curriculum::mestiere), CONTI.optionalFieldOf("turni", Map.of()).forGetter(Curriculum::turni), Codec.STRING.optionalFieldOf("esame", "").forGetter(Curriculum::esame),
			Codec.INT.optionalFieldOf("risposte", 0).forGetter(Curriculum::risposte), Codec.INT.optionalFieldOf("giuste", 0).forGetter(Curriculum::giuste), Codec.LONG.optionalFieldOf("prossimo", -1L).forGetter(Curriculum::prossimo),
			Codec.STRING.listOf().<Set<String>>xmap(Set::copyOf, List::copyOf).optionalFieldOf("idoneo", Set.of()).forGetter(Curriculum::idoneo), CONTI.optionalFieldOf("lezioni", Map.of()).forGetter(Curriculum::lezioni), Codec.LONG.optionalFieldOf("studiato", -1L).forGetter(Curriculum::studiato),
			Codec.DOUBLE.optionalFieldOf("riposo", 0.0).forGetter(Curriculum::riposo), Codec.INT.optionalFieldOf("voto", 70).forGetter(Curriculum::voto)).apply(i, Curriculum::new));

	public int turni(String trade) {
		return turni.getOrDefault(trade, 0);
	}

	public int lezioni(String trade) {
		return lezioni.getOrDefault(trade, 0);
	}

	/** What is still missing before one can be hired as something, as the ends of keys: nothing when one can. */
	public List<String> manca(Mestiere m, boolean certificate, boolean licence) {
		List<String> out = new ArrayList<>();
		if (!m.dopo().isEmpty() && m.dopo().entrySet().stream().noneMatch(e -> turni(e.getKey()) >= e.getValue())) {
			out.add("dopo");
		}
		if (m.certificato() && !certificate) {
			out.add("certificato");
		}
		if (m.patente() && !licence) {
			out.add("patente");
		}
		if (lezioni(m.id()) < m.lezioni()) {
			out.add("lezioni");
		}
		if (m.esame() && !idoneo.contains(m.id())) {
			out.add("esame");
		}
		return List.copyOf(out);
	}

	/** One sits the examination for a trade: from its first question. */
	public Curriculum iscrive(String trade) {
		return new Curriculum(mestiere, turni, trade, 0, 0, prossimo, idoneo, lezioni, studiato, riposo, voto);
	}

	/** An answer; the last one decides. */
	public Curriculum risponde(boolean right, long day) {
		int n = risposte + 1, good = giuste + (right ? 1 : 0);
		if (n < Mestiere.regola("domande")) {
			return new Curriculum(mestiere, turni, esame, n, good, prossimo, idoneo, lezioni, studiato, riposo, voto);
		}
		boolean passed = good >= Mestiere.regola("giuste");
		Set<String> can = new HashSet<>(idoneo);
		if (passed) {
			can.add(esame);
		}
		return new Curriculum(mestiere, turni, "", 0, 0, passed ? -1 : day + Mestiere.regola("riprova"), Set.copyOf(can), lezioni, studiato, riposo, voto);
	}

	/** One more day of study, or one more landing. */
	public Curriculum studia(String trade, long day) {
		Map<String, Integer> all = new HashMap<>(lezioni);
		all.merge(trade, 1, Integer::sum);
		return new Curriculum(mestiere, turni, esame, risposte, giuste, prossimo, idoneo, Map.copyOf(all), day, riposo, voto);
	}

	public Curriculum studiato(long day) {
		return new Curriculum(mestiere, turni, esame, risposte, giuste, prossimo, idoneo, lezioni, day, riposo, voto);
	}

	public Curriculum assunto(String trade) {
		return new Curriculum(trade, turni, esame, risposte, giuste, prossimo, idoneo, lezioni, studiato, riposo, voto);
	}

	/** A shift is over: {@code hour} that of the world. */
	public Curriculum smonta(String trade, int how, double hour) {
		Map<String, Integer> all = new HashMap<>(turni);
		all.merge(trade, 1, Integer::sum);
		return new Curriculum(mestiere, Map.copyOf(all), esame, risposte, giuste, prossimo, idoneo, lezioni, studiato, hour + Mestiere.regola("riposo"), Math.round(voto * 0.7f + how * 0.3f));
	}

	public boolean riposa(double hour) {
		return hour < riposo;
	}
}
