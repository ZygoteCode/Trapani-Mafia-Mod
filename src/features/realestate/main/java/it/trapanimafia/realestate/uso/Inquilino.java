package it.trapanimafia.realestate.uso;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.trapanimafia.world.gen.CityHash;

import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;

/**
 * Somebody who looks for a home (phase 21 [CI-30, CI-32]): what they do, how many they are, what they earn, what the last landlord says of them. How they will really pay is not written anywhere.
 * Invented people, never judged by where they come from. Pure.
 */
public record Inquilino(String nome, String lavoro, int persone, long guadagna, int puntuale, int referenze) {
	static final Codec<Inquilino> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.STRING.fieldOf("nome").forGetter(Inquilino::nome), Codec.STRING.fieldOf("lavoro").forGetter(Inquilino::lavoro), Codec.INT.fieldOf("persone").forGetter(Inquilino::persone),
			Codec.LONG.fieldOf("guadagna").forGetter(Inquilino::guadagna), Codec.INT.fieldOf("puntuale").forGetter(Inquilino::puntuale), Codec.INT.fieldOf("referenze").forGetter(Inquilino::referenze)).apply(i, Inquilino::new));

	/** What they do: by its name, what it brings in a day in cents, whether they are students. */
	private record Lavoro(String key, long gain, boolean student) {
	}

	private static final List<Lavoro> LAVORI = List.of(new Lavoro("infermiera", 5_600, false), new Lavoro("maestra", 5_000, false), new Lavoro("muratore", 4_800, false), new Lavoro("barista", 3_900, false), new Lavoro("pescatore", 4_300, false),
			new Lavoro("commessa", 3_800, false), new Lavoro("pensionato", 3_600, false), new Lavoro("cuoco", 4_700, false), new Lavoro("impiegata", 5_200, false), new Lavoro("stagionale", 3_300, false), new Lavoro("studente", 2_300, true), new Lavoro("dottorando", 3_000, true), new Lavoro("militare", 5_300, false));

	/** Who answers an advertisement of a day: three, or more names than that are not asked for. */
	public static List<Inquilino> candidati(String key, Contratto how, long day, List<String> names) {
		SplittableRandom rng = new SplittableRandom(CityHash.mix(key.hashCode() * 0x9E3779B9L ^ Math.floorDiv(day, 3L) * 7_919L ^ how.ordinal()));
		List<Lavoro> all = LAVORI.stream().filter(l -> l.student == (how == Contratto.STUDENTI)).toList();
		List<Inquilino> out = new ArrayList<>();
		for (int k = 0; k < 3; k++) {
			Lavoro l = all.get(rng.nextInt(all.size()));
			int people = how == Contratto.STUDENTI ? 1 + rng.nextInt(3) : 1 + rng.nextInt(4), good = 55 + rng.nextInt(44);
			// the landlord before tells the truth, more or less; one in four has none to ask
			int says = rng.nextInt(4) == 0 ? 0 : good + rng.nextInt(21) - 10 >= 84 ? 3 : good + rng.nextInt(21) - 10 >= 68 ? 2 : 1;
			long gain = l.gain * (how == Contratto.STUDENTI ? people : people > 1 && rng.nextInt(2) == 0 ? 2 : 1) * (90 + rng.nextInt(26)) / 100;
			out.add(new Inquilino(names.isEmpty() ? "?" : names.get(k % names.size()), l.key, people, Math.round(gain / 100.0) * 100, good, says));
		}
		return out;
	}
}
