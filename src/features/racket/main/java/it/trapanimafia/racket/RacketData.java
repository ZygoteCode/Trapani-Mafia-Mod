package it.trapanimafia.racket;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * Per-player progress in the organisation's career: envelopes delivered, the last day something was offered, how
 * the story ended (empty while it goes on) and the last day the boss sent a letter to the province.
 */
public record RacketData(int envelopes, int refused, long lastOfferDay, String ending, long lastProvinceDay) {
	public static final long NEVER = -1000;
	public static final RacketData EMPTY = new RacketData(0, 0, -1, "", NEVER);

	public static final Codec<RacketData> CODEC = RecordCodecBuilder.create(i -> i.group(
			Codec.INT.optionalFieldOf("envelopes", 0).forGetter(RacketData::envelopes),
			Codec.INT.optionalFieldOf("refused", 0).forGetter(RacketData::refused),
			Codec.LONG.optionalFieldOf("last_offer_day", -1L).forGetter(RacketData::lastOfferDay),
			Codec.STRING.optionalFieldOf("ending", "").forGetter(RacketData::ending),
			Codec.LONG.optionalFieldOf("last_province_day", NEVER).forGetter(RacketData::lastProvinceDay)
	).apply(i, RacketData::new));

	public RacketData delivered() {
		return new RacketData(envelopes + 1, refused, lastOfferDay, ending, lastProvinceDay);
	}

	public RacketData wasRefused() {
		return new RacketData(envelopes, refused + 1, lastOfferDay, ending, lastProvinceDay);
	}

	public RacketData offeredOn(long day) {
		return new RacketData(envelopes, refused, day, ending, lastProvinceDay);
	}

	public RacketData ended(String how) {
		return new RacketData(envelopes, refused, lastOfferDay, how, lastProvinceDay);
	}

	public RacketData letterOn(long day) {
		return new RacketData(envelopes, refused, lastOfferDay, ending, day);
	}
}
