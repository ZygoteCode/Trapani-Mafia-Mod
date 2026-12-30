package it.trapanimafia.residents;

import it.trapanimafia.residents.gen.CensusGenerator;
import it.trapanimafia.residents.model.Census;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.PlaceBook;
import it.trapanimafia.world.CityRepository;
import net.minecraft.nbt.ByteArrayTag;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The citizens are written down at every saving (phase 33): soon, and nothing of them is lost; the worlds saved before are read as they were. */
class SalvataggioTest {
	private static final UUID PLAYER = new UUID(11, 12), OTHER = new UUID(13, 14);

	private static Census paese() {
		Census all = CensusGenerator.generate(CityRepository.get().data(), PlaceBook.get(), 7L, 3_600);
		Resident friend = all.residents().get(5), gone = all.residents().get(9);
		friend.relation(PLAYER).changeAffinity(31);
		friend.relation(PLAYER).knowsName = true;
		friend.relation(PLAYER).lastMetDay = 12;
		friend.relation(PLAYER).remember("il gelato alla Villa, è vero");
		friend.relation(OTHER).changeTrust(-7);
		friend.money = 1_234;
		gone.alive = false;
		gone.faction = "prova";
		gone.factionRank = 2;
		return all;
	}

	private static void uguali(Census all, Census back) {
		assertEquals(all.size(), back.size());
		assertEquals(all.version(), back.version());
		assertEquals(all.seed, back.seed);
		assertEquals(all.roles(), back.roles());
		for (Resident r : all.residents()) {
			Resident b = back.get(r.id());
			assertEquals(r.identity(), b.identity());
			assertEquals(r.home().street(), b.home().street());
			assertEquals(r.home().household(), b.home().household());
			assertEquals(r.work(), b.work());
			assertEquals(r.habits(), b.habits());
			assertEquals(r.family(), b.family());
			assertEquals(r.money, b.money);
			assertEquals(r.faction, b.faction);
			assertEquals(r.factionRank, b.factionRank);
			assertEquals(r.alive, b.alive);
			assertEquals(r.relationCount(), b.relationCount());
		}
		Resident.Relation known = back.get(all.residents().get(5).id()).relationOrNull(PLAYER);
		assertEquals(31, known.affinity);
		assertEquals(12, known.lastMetDay);
		assertTrue(known.knowsName);
		assertEquals("il gelato alla Villa, è vero", known.memories.getFirst());
		assertEquals(-7, back.get(all.residents().get(5).id()).relationOrNull(OTHER).trust);
	}

	@Test
	void whatIsWrittenIsReadAgain() {
		Census all = paese();
		CompoundTag first = (CompoundTag) Census.CODEC.encodeStart(NbtOps.INSTANCE, all).getOrThrow();
		assertInstanceOf(ByteArrayTag.class, first.get("residents"));
		long t = System.nanoTime();
		CompoundTag second = (CompoundTag) Census.CODEC.encodeStart(NbtOps.INSTANCE, all).getOrThrow();
		System.out.println("secondo salvataggio: " + Math.round((System.nanoTime() - t) / 1e5) / 10.0 + " ms per " + all.size() + " cittadini, " + ((ByteArrayTag) second.get("residents")).size() / 1024 + " KB");
		assertEquals(first, second);
		uguali(all, Census.CODEC.parse(NbtOps.INSTANCE, second).getOrThrow());
	}

	@Test
	void whoHasChangedIsWrittenAsTheyAre() {
		Census all = paese();
		Census.CODEC.encodeStart(NbtOps.INSTANCE, all).getOrThrow();
		Resident one = all.residents().get(20);
		one.setWork(new Resident.Work("PANETTIERE", 10, 20, 0, "Forno di prova"));
		one.relation(PLAYER).changeAffinity(5);
		Resident back = Census.CODEC.parse(NbtOps.INSTANCE, Census.CODEC.encodeStart(NbtOps.INSTANCE, all).getOrThrow()).getOrThrow().get(one.id());
		assertEquals("Forno di prova", back.work().placeName());
		assertEquals(5, back.relationOrNull(PLAYER).affinity);
	}

	@Test
	void theWorldsSavedBefore() {
		Census all = paese();
		CompoundTag old = (CompoundTag) Census.CODEC.encodeStart(NbtOps.INSTANCE, all).getOrThrow();
		old.put("residents", Resident.CODEC.listOf().encodeStart(NbtOps.INSTANCE, all.residents()).getOrThrow());
		uguali(all, Census.CODEC.parse(NbtOps.INSTANCE, old).getOrThrow());
	}
}
