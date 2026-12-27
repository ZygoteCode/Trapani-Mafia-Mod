package it.trapanimafia.silvestro;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * How somebody wants to see and hear the night (phase 31 [CB-12]): how loud at most, with or without flashes, few sparks or many, only lights and no bang at all. Each for himself; what the town allows is another thing (TrapaniConfig.NewYear).
 */
public record Preferenze(int volume, boolean lampi, boolean poche, boolean soloLuci) {
	public static final Preferenze SOLITE = new Preferenze(100, true, false, false);
	static final Codec<Preferenze> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.INT.optionalFieldOf("volume", 100).forGetter(Preferenze::volume), Codec.BOOL.optionalFieldOf("lampi", true).forGetter(Preferenze::lampi),
			Codec.BOOL.optionalFieldOf("poche", false).forGetter(Preferenze::poche), Codec.BOOL.optionalFieldOf("solo_luci", false).forGetter(Preferenze::soloLuci)).apply(i, Preferenze::new));
	static final StreamCodec<RegistryFriendlyByteBuf, Preferenze> STREAM = StreamCodec.composite(ByteBufCodecs.VAR_INT, Preferenze::volume, ByteBufCodecs.BOOL, Preferenze::lampi, ByteBufCodecs.BOOL, Preferenze::poche,
			ByteBufCodecs.BOOL, Preferenze::soloLuci, Preferenze::new);

	public Preferenze {
		volume = Math.clamp(volume, 0, 100);
	}

	/** A button of the page. */
	Preferenze tocca(String what) {
		return switch (what) {
			case "piu" -> new Preferenze(volume + 25, lampi, poche, soloLuci);
			case "meno" -> new Preferenze(volume - 25, lampi, poche, soloLuci);
			case "lampi" -> new Preferenze(volume, !lampi, poche, soloLuci);
			case "poche" -> new Preferenze(volume, lampi, !poche, soloLuci);
			case "luci" -> new Preferenze(volume, lampi, poche, !soloLuci);
			case "solite" -> SOLITE;
			default -> this;
		};
	}

	/**
	 * How loud something is for them, from 0 to 1. What bangs is not heard at all by who wants only lights.
	 *
	 * @param few whether they have asked for fewer effects in everything: then nothing is louder than half
	 */
	public float forte(boolean bang, boolean few) {
		return bang && soloLuci ? 0 : Math.min(few ? 0.5f : 1, volume / 100f);
	}
}
