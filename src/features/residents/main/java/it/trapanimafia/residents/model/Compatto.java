package it.trapanimafia.residents.model;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import it.trapanimafia.residents.model.Resident.Family;
import it.trapanimafia.residents.model.Resident.Habits;
import it.trapanimafia.residents.model.Resident.Home;
import it.trapanimafia.residents.model.Resident.Identity;
import it.trapanimafia.residents.model.Resident.Relation;
import it.trapanimafia.residents.model.Resident.Work;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtOps;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The citizens as they are saved (phase 33): one row of bytes for all of them. There are three thousand six hundred, a hundred thousand little things to write, to copy and to translate every five
 * minutes, and for a fifth of a second nobody in the town moved. Now who they are is written once ({@link Resident#scritto}) and only what they think of the players is written again. The worlds saved
 * before have a list of them, that is read as it always was.
 */
public final class Compatto {
	private static final int VERSIONE = 1;

	static final Codec<List<Resident>> CODEC = Codec.withAlternative(Codec.BYTE_BUFFER.flatXmap(Compatto::legge, Compatto::scrive), Resident.CODEC.listOf());

	private Compatto() {
	}

	/** Writes aside, before the first saving, what does not change. */
	public static void prepara(List<Resident> all) {
		try {
			for (Resident r : all) {
				r.scritto();
			}
		} catch (IOException e) {
			throw new IllegalStateException(e);
		}
	}

	private static DataResult<ByteBuffer> scrive(List<Resident> all) {
		try {
			ByteArrayOutputStream bytes = new ByteArrayOutputStream(all.size() * 720 + 64);
			DataOutputStream out = new DataOutputStream(bytes);
			out.writeInt(VERSIONE);
			out.writeInt(all.size());
			for (Resident r : all) {
				byte[] fixed = r.scritto();
				out.writeInt(fixed.length);
				out.write(fixed);
				out.writeLong(r.money);
				out.writeUTF(r.faction);
				out.writeInt(r.factionRank);
				out.writeBoolean(r.alive);
				Map<UUID, Relation> known = r.relations();
				out.writeInt(known.size());
				for (Map.Entry<UUID, Relation> e : known.entrySet()) {
					Relation k = e.getValue();
					out.writeLong(e.getKey().getMostSignificantBits());
					out.writeLong(e.getKey().getLeastSignificantBits());
					out.writeInt(k.affinity);
					out.writeInt(k.trust);
					out.writeInt(k.timesMet);
					out.writeLong(k.lastMetDay);
					out.writeBoolean(k.knowsName);
					out.writeInt(k.memories.size());
					for (String m : k.memories) {
						out.writeUTF(m);
					}
				}
			}
			return DataResult.success(ByteBuffer.wrap(bytes.toByteArray()));
		} catch (IOException | RuntimeException e) {
			return DataResult.error(() -> "citizens not written: " + e);
		}
	}

	private static DataResult<List<Resident>> legge(ByteBuffer from) {
		byte[] bytes = new byte[from.remaining()];
		from.duplicate().get(bytes);
		try (DataInputStream in = new DataInputStream(new ByteArrayInputStream(bytes))) {
			int version = in.readInt();
			if (version != VERSIONE) {
				return DataResult.error(() -> "citizens of version " + version);
			}
			int many = in.readInt();
			List<Resident> out = new ArrayList<>(many);
			for (int n = 0; n < many; n++) {
				CompoundTag fixed = NbtIo.read(new DataInputStream(new ByteArrayInputStream(in.readNBytes(in.readInt()))), NbtAccounter.unlimitedHeap());
				long money = in.readLong();
				String faction = in.readUTF();
				int rank = in.readInt();
				boolean alive = in.readBoolean();
				Map<String, Relation> known = new HashMap<>();
				for (int k = in.readInt(); k > 0; k--) {
					UUID who = new UUID(in.readLong(), in.readLong());
					Relation one = new Relation();
					one.affinity = in.readInt();
					one.trust = in.readInt();
					one.timesMet = in.readInt();
					one.lastMetDay = in.readLong();
					one.knowsName = in.readBoolean();
					for (int m = in.readInt(); m > 0; m--) {
						one.memories.add(in.readUTF());
					}
					known.put(who.toString(), one);
				}
				out.add(new Resident(Identity.CODEC.parse(NbtOps.INSTANCE, fixed.get("identity")).getOrThrow(), Home.CODEC.parse(NbtOps.INSTANCE, fixed.get("home")).getOrThrow(),
						Work.CODEC.parse(NbtOps.INSTANCE, fixed.get("work")).getOrThrow(), Habits.CODEC.parse(NbtOps.INSTANCE, fixed.get("habits")).getOrThrow(),
						Family.CODEC.parse(NbtOps.INSTANCE, fixed.get("family")).getOrThrow(), money, faction, rank, known, alive));
			}
			return DataResult.success(out);
		} catch (IOException | RuntimeException e) {
			return DataResult.error(() -> "citizens not read: " + e);
		}
	}
}
