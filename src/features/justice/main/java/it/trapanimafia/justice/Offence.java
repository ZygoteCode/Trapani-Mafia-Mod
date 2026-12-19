package it.trapanimafia.justice;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;

/**
 * One entry of a player's criminal record ("fedina penale").
 *
 * @param day       game day of the offence
 * @param kind      {@link CrimeKind} id
 * @param witnesses people who reported or saw it (strength of the evidence)
 * @param status    see the constants
 * @param outcome   how it ended, e.g. {@code multa:20000}, {@code detenzione:120}, {@code lavori:90},
 *                  {@code sospesa}, {@code oblazione:10000}, {@code assolto}
 */
public record Offence(int id, long day, String kind, int severity, int witnesses, String status, String outcome) {
	public static final String REPORTED = "denunciato";
	public static final String CHARGED = "contestato";
	public static final String CONVICTED = "condannato";
	public static final String ACQUITTED = "assolto";
	public static final String SETTLED = "estinto";
	/** Charged and before the judges of the long trial of the organisations (phase 13): not to be charged again while it lasts. */
	public static final String IN_TRIAL = "a_processo";

	public static final Codec<Offence> CODEC = RecordCodecBuilder.create(i -> i.group(
			Codec.INT.fieldOf("id").forGetter(Offence::id),
			Codec.LONG.fieldOf("day").forGetter(Offence::day),
			Codec.STRING.fieldOf("kind").forGetter(Offence::kind),
			Codec.INT.fieldOf("severity").forGetter(Offence::severity),
			Codec.INT.optionalFieldOf("witnesses", 0).forGetter(Offence::witnesses),
			Codec.STRING.fieldOf("status").forGetter(Offence::status),
			Codec.STRING.optionalFieldOf("outcome", "").forGetter(Offence::outcome)
	).apply(i, Offence::new));

	public static final StreamCodec<RegistryFriendlyByteBuf, Offence> STREAM_CODEC = StreamCodec.of(
			(buf, o) -> {
				buf.writeVarInt(o.id);
				buf.writeVarLong(o.day);
				buf.writeUtf(o.kind, 32);
				buf.writeVarInt(o.severity);
				buf.writeVarInt(o.witnesses);
				buf.writeUtf(o.status, 32);
				buf.writeUtf(o.outcome, 64);
			},
			buf -> new Offence(buf.readVarInt(), buf.readVarLong(), buf.readUtf(32), buf.readVarInt(), buf.readVarInt(),
					buf.readUtf(32), buf.readUtf(64)));

	/** Reported or charged, not yet judged. */
	public boolean pending() {
		return REPORTED.equals(status) || CHARGED.equals(status);
	}

	public Offence with(String newStatus, String newOutcome) {
		return new Offence(id, day, kind, severity, witnesses, newStatus, newOutcome);
	}

	public Offence withWitnesses(int n) {
		return new Offence(id, day, kind, severity, n, status, outcome);
	}
}
