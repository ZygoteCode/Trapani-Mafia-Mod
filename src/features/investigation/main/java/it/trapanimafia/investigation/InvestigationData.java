package it.trapanimafia.investigation;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;

import java.util.Optional;

/**
 * Per-player investigation state: the current case (if any) and the career counters.
 *
 * @param lastOfferDay   game day of the last case offered by phone
 * @param lastNetworkDay game day of the last case on a network of the province
 */
public record InvestigationData(Optional<InvestigationCase> current, int solved, int failed, int nextId, long lastOfferDay, long lastNetworkDay) {
	public static final long NEVER = -1000;
	public static final InvestigationData EMPTY = new InvestigationData(Optional.empty(), 0, 0, 1, -1, NEVER);

	public static final Codec<InvestigationData> CODEC = RecordCodecBuilder.create(i -> i.group(
			InvestigationCase.CODEC.optionalFieldOf("current").forGetter(InvestigationData::current),
			Codec.INT.optionalFieldOf("solved", 0).forGetter(InvestigationData::solved),
			Codec.INT.optionalFieldOf("failed", 0).forGetter(InvestigationData::failed),
			Codec.INT.optionalFieldOf("next_id", 1).forGetter(InvestigationData::nextId),
			Codec.LONG.optionalFieldOf("last_offer_day", -1L).forGetter(InvestigationData::lastOfferDay),
			Codec.LONG.optionalFieldOf("last_network_day", NEVER).forGetter(InvestigationData::lastNetworkDay)
	).apply(i, InvestigationData::new));

	public static final StreamCodec<RegistryFriendlyByteBuf, InvestigationData> STREAM_CODEC = StreamCodec.of(
			(buf, d) -> {
				buf.writeBoolean(d.current.isPresent());
				d.current.ifPresent(c -> InvestigationCase.STREAM_CODEC.encode(buf, c));
				buf.writeVarInt(d.solved);
				buf.writeVarInt(d.failed);
				buf.writeVarInt(d.nextId);
				buf.writeVarLong(d.lastOfferDay + 1);
				buf.writeLong(d.lastNetworkDay);
			},
			buf -> {
				Optional<InvestigationCase> c = buf.readBoolean() ? Optional.of(InvestigationCase.STREAM_CODEC.decode(buf)) : Optional.empty();
				return new InvestigationData(c, buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarLong() - 1, buf.readLong());
			});

	/** The case when it is still being worked on (open, or charged and waiting for the arrest). */
	public Optional<InvestigationCase> active() {
		return current.filter(c -> InvestigationCase.OPEN.equals(c.status()) || InvestigationCase.CHARGED.equals(c.status()));
	}

	public InvestigationData withCase(InvestigationCase c) {
		return new InvestigationData(Optional.ofNullable(c), solved, failed, nextId, lastOfferDay, lastNetworkDay);
	}

	public InvestigationData opened(InvestigationCase c, long day) {
		boolean network = NetworkCaseGenerator.KIND.equals(c.kind());
		return new InvestigationData(Optional.of(c), solved, failed, nextId + 1, day, network ? day : lastNetworkDay);
	}

	public InvestigationData offeredOn(long day) {
		return new InvestigationData(current, solved, failed, nextId, day, lastNetworkDay);
	}

	public InvestigationData closed(InvestigationCase c, boolean success) {
		return new InvestigationData(Optional.of(c), solved + (success ? 1 : 0), failed + (success ? 0 : 1), nextId, lastOfferDay, lastNetworkDay);
	}
}
