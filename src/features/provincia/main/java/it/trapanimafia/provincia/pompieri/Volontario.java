package it.trapanimafia.provincia.pompieri;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.trapanimafia.world.gen.CityHash;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Somebody who is, or wants to be, a volunteer of the fire brigade (phase 26 [VF-38]): a lesson a day at the station, one question each, about what anybody should know; then the shifts. Pure.
 *
 * @param lezioni how many lessons have gone well; {@code ultima} the day of the last one
 * @param interventi how many calls one has been to
 */
public record Volontario(int lezioni, long ultima, int interventi) {
	public static final Codec<Volontario> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.INT.fieldOf("lezioni").forGetter(Volontario::lezioni), Codec.LONG.optionalFieldOf("ultima", -1L).forGetter(Volontario::ultima),
			Codec.INT.optionalFieldOf("interventi", 0).forGetter(Volontario::interventi)).apply(i, Volontario::new));
	public static final Volontario ISCRITTO = new Volontario(0, -1, 0);

	/** Which answer is the right one to each question ("vvf.domanda.N", with ".1" to ".3" for the answers). */
	private static final int[] GIUSTE = {2, 1, 3, 1, 2, 3, 2, 1};
	public static final int RISPOSTE = 3;

	/** What the volunteers get and what is asked of them: numbers of the game, in data/trapani_mafia/pompieri/volontari.json. */
	public record Regole(int lezioni, long paga, long sala, int chiamate, int caposquadra, double dalle, double alle, boolean verificato) {
	}

	private static Regole rules;

	public static synchronized Regole regole() {
		if (rules == null) {
			try (InputStream in = Volontario.class.getResourceAsStream("/data/trapani_mafia/pompieri/volontari.json")) {
				JsonObject o = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
				rules = new Regole(o.get("lezioni").getAsInt(), o.get("paga_intervento").getAsLong(), o.get("paga_sala").getAsLong(), o.get("chiamate_per_turno").getAsInt(), o.get("interventi_caposquadra").getAsInt(), o.get("turno_dalle").getAsDouble(),
						o.get("turno_fino").getAsDouble(), o.get("verificato").getAsBoolean());
			} catch (IOException e) {
				throw new UncheckedIOException(e);
			}
		}
		return rules;
	}

	public static int domande() {
		return GIUSTE.length;
	}

	public static boolean giusta(int question, int answer) {
		return GIUSTE[question] == answer;
	}

	public boolean abilitato() {
		return lezioni >= regole().lezioni();
	}

	/** Whether there is a lesson today. */
	public boolean lezione(long day) {
		return !abilitato() && ultima < day;
	}

	/** The question of today: another one each time that one has not known the answer, never one that has gone well. */
	public int domanda(String who) {
		List<Integer> left = new ArrayList<>();
		for (int k = 0; k < GIUSTE.length; k++) {
			left.add(k);
		}
		int out = 0;
		for (int k = 0; k <= Math.min(lezioni, GIUSTE.length - 1); k++) {
			out = left.remove((int) Math.floorMod(CityHash.mix(who.hashCode() * 0x9E3779B9L ^ k * 104_729L), (long) left.size()));
		}
		return out;
	}

	/** The answer has been given: right, and the lesson counts; wrong, and it is for tomorrow. */
	public Volontario risponde(boolean right, long day) {
		return new Volontario(lezioni + (right ? 1 : 0), day, interventi);
	}

	public Volontario intervenuto() {
		return new Volontario(lezioni, ultima, interventi + 1);
	}

	/** Whether one is in charge of the crew by now. */
	public boolean caposquadra() {
		return abilitato() && interventi >= regole().caposquadra();
	}
}
