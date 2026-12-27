package it.trapanimafia.silvestro;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.trapanimafia.core.DelMondo;
import net.minecraft.server.MinecraftServer;

/**
 * What has happened in a night (phase 31 [CB-29]): lit, among them what was forbidden, tickets, what was seized, burnt fingers, dogs that ran away and that have come home, calls of who could not sleep. The paper of the first of January
 * writes from here and from nowhere else. Pure but for where it is kept.
 */
record Bilancio(long anno, int accesi, int vietati, int multe, int sequestri, int scottati, int scappati, int tornati, int telefonate, int raccolti, int spesi) {
	enum Che {
		ACCESO, VIETATO, MULTA, SEQUESTRO, SCOTTATO, SCAPPATO, TORNATO, TELEFONATA, RACCOLTO, SPESO
	}

	static final Bilancio VUOTO = new Bilancio(-1, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0);
	private static final Codec<Integer> N = Codec.INT;
	static final Codec<Bilancio> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.LONG.optionalFieldOf("anno", -1L).forGetter(Bilancio::anno), N.optionalFieldOf("accesi", 0).forGetter(Bilancio::accesi),
			N.optionalFieldOf("vietati", 0).forGetter(Bilancio::vietati), N.optionalFieldOf("multe", 0).forGetter(Bilancio::multe), N.optionalFieldOf("sequestri", 0).forGetter(Bilancio::sequestri),
			N.optionalFieldOf("scottati", 0).forGetter(Bilancio::scottati), N.optionalFieldOf("scappati", 0).forGetter(Bilancio::scappati), N.optionalFieldOf("tornati", 0).forGetter(Bilancio::tornati),
			N.optionalFieldOf("telefonate", 0).forGetter(Bilancio::telefonate), N.optionalFieldOf("raccolti", 0).forGetter(Bilancio::raccolti), N.optionalFieldOf("spesi", 0).forGetter(Bilancio::spesi)).apply(i, Bilancio::new));
	private static DelMondo<Bilancio> notte;

	static void register() {
		notte = new DelMondo<>("silvestro_bilancio", CODEC, VUOTO);
	}

	Bilancio del(long day) {
		return anno == Diario.anno(day) ? this : new Bilancio(Diario.anno(day), 0, 0, 0, 0, 0, 0, 0, 0, 0, 0);
	}

	Bilancio piu(Che what, int many) {
		int[] v = {accesi, vietati, multe, sequestri, scottati, scappati, tornati, telefonate, raccolti, spesi};
		v[what.ordinal()] += many;
		return new Bilancio(anno, v[0], v[1], v[2], v[3], v[4], v[5], v[6], v[7], v[8], v[9]);
	}

	static Bilancio di(MinecraftServer server, long day) {
		return notte.di(server).del(day);
	}

	/** What is known without a server at hand: for the paper. */
	static Bilancio noto(long day) {
		return notte == null ? VUOTO.del(day) : notte.noto().del(day);
	}

	static void segna(MinecraftServer server, long day, Che what, int many) {
		notte.salva(server, di(server, day).piu(what, many));
	}
}
