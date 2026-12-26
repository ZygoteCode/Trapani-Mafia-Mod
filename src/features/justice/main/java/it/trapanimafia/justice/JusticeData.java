package it.trapanimafia.justice;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;

import java.util.ArrayList;
import java.util.List;

/**
 * Per-player justice state: criminal record and detention. Immutable; every change stores a new value.
 * The wanted level lives in the player's profile (factions feature) so that every feature can read it.
 *
 * @param detentionLeft seconds of detention still to serve (0 = free)
 * @param savedMode     game mode to restore at the end of the detention
 * @param cell          index of the cell in the detention block
 * @param convictions   number of convictions (previous offences, "precedenti")
 */
public record JusticeData(List<Offence> record, int nextId, int detentionLeft, String savedMode, int cell, int convictions) {
	public static final JusticeData EMPTY = new JusticeData(List.of(), 1, 0, "", 0, 0);
	private static final int MAX_RECORD = 100;
	private static final int SYNCED_RECORD = 20;

	public static final Codec<JusticeData> CODEC = RecordCodecBuilder.create(i -> i.group(
			Offence.CODEC.listOf().optionalFieldOf("record", List.of()).forGetter(JusticeData::record),
			Codec.INT.optionalFieldOf("next_id", 1).forGetter(JusticeData::nextId),
			Codec.INT.optionalFieldOf("detention_left", 0).forGetter(JusticeData::detentionLeft),
			Codec.STRING.optionalFieldOf("saved_mode", "").forGetter(JusticeData::savedMode),
			Codec.INT.optionalFieldOf("cell", 0).forGetter(JusticeData::cell),
			Codec.INT.optionalFieldOf("convictions", 0).forGetter(JusticeData::convictions)
	).apply(i, JusticeData::new));

	public static final StreamCodec<RegistryFriendlyByteBuf, JusticeData> STREAM_CODEC = StreamCodec.of(
			(buf, d) -> {
				List<Offence> recent = d.record.subList(Math.max(0, d.record.size() - SYNCED_RECORD), d.record.size());
				buf.writeVarInt(recent.size());
				recent.forEach(o -> Offence.STREAM_CODEC.encode(buf, o));
				buf.writeVarInt(d.nextId);
				buf.writeVarInt(d.detentionLeft);
				buf.writeUtf(d.savedMode, 16);
				buf.writeVarInt(d.cell);
				buf.writeVarInt(d.convictions);
			},
			buf -> {
				int n = Math.min(SYNCED_RECORD, buf.readVarInt());
				List<Offence> r = new ArrayList<>(n);
				for (int k = 0; k < n; k++) {
					r.add(Offence.STREAM_CODEC.decode(buf));
				}
				return new JusticeData(List.copyOf(r), buf.readVarInt(), buf.readVarInt(), buf.readUtf(16), buf.readVarInt(), buf.readVarInt());
			});

	public boolean detained() {
		return detentionLeft > 0;
	}

	public List<Offence> pending() {
		return record.stream().filter(Offence::pending).toList();
	}

	/** Sum of the severity of the pending offences (capped: a trial weighs at most 15 points). */
	public int pendingSeverity() {
		return Math.min(15, pending().stream().mapToInt(Offence::severity).sum());
	}

	public int pendingWitnesses() {
		return Math.min(10, pending().stream().mapToInt(Offence::witnesses).sum());
	}

	public JusticeData add(String kind, int severity, int witnesses, long day) {
		List<Offence> l = new ArrayList<>(record);
		l.add(new Offence(nextId, day, kind, severity, witnesses, Offence.REPORTED, ""));
		while (l.size() > MAX_RECORD) {
			l.removeFirst();
		}
		return new JusticeData(List.copyOf(l), nextId + 1, detentionLeft, savedMode, cell, convictions);
	}

	/** Changes every pending offence (e.g. charged at the arrest, convicted by the court). */
	/** The offences of the long trial: back to charged, for the sentence to resolve them. */
	public JusticeData reopenTrial() {
		List<Offence> l = new ArrayList<>(record.size());
		for (Offence o : record) {
			l.add(Offence.IN_TRIAL.equals(o.status()) ? o.with(Offence.CHARGED, "") : o);
		}
		return new JusticeData(List.copyOf(l), nextId, detentionLeft, savedMode, cell, convictions);
	}

	public JusticeData resolvePending(String status, String outcome) {
		List<Offence> l = new ArrayList<>(record.size());
		for (Offence o : record) {
			l.add(o.pending() ? o.with(status, outcome) : o);
		}
		return new JusticeData(List.copyOf(l), nextId, detentionLeft, savedMode, cell, convictions);
	}

	/** One offence that has been decided on its own. */
	public JusticeData with(int id, String status, String outcome) {
		return new JusticeData(record.stream().map(o -> o.id() == id ? o.with(status, outcome) : o).toList(), nextId, detentionLeft, savedMode, cell, convictions);
	}

	public JusticeData charge() {
		List<Offence> l = new ArrayList<>(record.size());
		for (Offence o : record) {
			l.add(Offence.REPORTED.equals(o.status()) ? o.with(Offence.CHARGED, "") : o);
		}
		return new JusticeData(List.copyOf(l), nextId, detentionLeft, savedMode, cell, convictions);
	}

	/** So many more pieces of evidence, on the last of the offences still to be judged. */
	public JusticeData withEvidence(int more) {
		List<Offence> l = new ArrayList<>(record);
		for (int k = l.size() - 1; k >= 0; k--) {
			Offence o = l.get(k);
			if (o.pending()) {
				l.set(k, new Offence(o.id(), o.day(), o.kind(), o.severity(), o.witnesses() + more, o.status(), o.outcome()));
				break;
			}
		}
		return new JusticeData(List.copyOf(l), nextId, detentionLeft, savedMode, cell, convictions);
	}

	public JusticeData withConviction() {
		return new JusticeData(record, nextId, detentionLeft, savedMode, cell, convictions + 1);
	}

	public JusticeData withDetention(int seconds, String mode, int newCell) {
		return new JusticeData(record, nextId, Math.max(0, seconds), mode, newCell, convictions);
	}

	public JusticeData withDetentionLeft(int seconds) {
		return new JusticeData(record, nextId, Math.max(0, seconds), savedMode, cell, convictions);
	}

	public JusticeData released() {
		return new JusticeData(record, nextId, 0, "", cell, convictions);
	}
}
