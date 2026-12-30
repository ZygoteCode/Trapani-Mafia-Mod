package it.trapanimafia.quotidiano.giochi;

import it.trapanimafia.core.Scelte;
import it.trapanimafia.provincia.giornate.Giornate;
import it.trapanimafia.provincia.giornate.Momento;
import it.trapanimafia.quotidiano.Vita;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Gesto;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/** The tombola of the old people (phase 32 [AD-44]): one draws the numbers and has to shout each with its own name, or they protest. They play for beans. */
final class Tombola {
	/** The numbers one may draw, each with a name of its own in the lang files: those everybody knows, and some that this club gives. */
	static final int[] NUMERI = {1, 4, 10, 17, 21, 22, 25, 31, 47, 55, 60, 71, 72, 77, 80, 88, 89, 90};
	static final int GIRI = 7;

	private Tombola() {
	}

	static void comincia(ServerPlayer p, Momento m) {
		List<Integer> bag = new ArrayList<>();
		for (int n : NUMERI) {
			bag.add(n);
		}
		Collections.shuffle(bag, new Random(p.getRandom().nextLong()));
		giro(p, m, bag, 0, 0);
	}

	/** Three names for a number, the right one among them: always other ones. Pure. */
	static List<Integer> nomi(List<Integer> bag, int k, Random luck) {
		List<Integer> out = new ArrayList<>(List.of(bag.get(k)));
		while (out.size() < 3) {
			int other = NUMERI[luck.nextInt(NUMERI.length)];
			if (!out.contains(other)) {
				out.add(other);
			}
		}
		Collections.shuffle(out, luck);
		return out;
	}

	private static void giro(ServerPlayer p, Momento m, List<Integer> bag, int k, int right) {
		if (k >= GIRI) {
			Vita.scrive(p, ChatFormatting.AQUA, "giochi.tombola.fine", right, GIRI);
			Giornate.compiuta(p, m.id(), Vita.giorno(p));
			return;
		}
		int number = bag.get(k);
		List<Scelte.Opzione> options = new ArrayList<>();
		for (int n : nomi(bag, k, new Random(p.getRandom().nextLong()))) {
			options.add(new Scelte.Opzione(Component.translatable("trapani_mafia.giochi.tombola." + n), who -> {
				boolean good = n == number;
				reagisce(who, m, good, k);
				giro(who, m, bag, k + 1, right + (good ? 1 : 0));
			}));
		}
		options.add(Scelte.Opzione.basta(who -> giro(who, m, bag, GIRI, right)));
		Scelte.chiedi(p, Component.translatable(m.chiave("nome")), Component.translatable("trapani_mafia.giochi.tombola.esce", number, k + 1, GIRI), options);
	}

	private static void reagisce(ServerPlayer p, Momento m, boolean good, int k) {
		List<CittadinoEntity> here = Giornate.chi((ServerLevel) p.level(), m);
		if (!here.isEmpty()) {
			CittadinoEntity e = here.get(Math.floorMod(k * 3 + 1, here.size()));
			Vita.dice(e, "giochi.tombola." + (good ? "si." : "no.") + p.getRandom().nextInt(3));
			e.gesture(good ? Gesto.APPLAUDE : Gesto.MANO_A_CARCIOFO);
		}
	}
}
