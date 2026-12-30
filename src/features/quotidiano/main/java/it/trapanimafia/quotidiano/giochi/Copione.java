package it.trapanimafia.quotidiano.giochi;

import com.mojang.serialization.Codec;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.core.Scelte;
import it.trapanimafia.provincia.giornate.Giornate;
import it.trapanimafia.provincia.giornate.Momento;
import it.trapanimafia.quotidiano.Corpo;
import it.trapanimafia.quotidiano.QuotidianoSuoni;
import it.trapanimafia.quotidiano.Vita;
import it.trapanimafia.residents.model.Gesto;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * The amateurs' company (phase 32 [AD-35]): a comedy of ours in one act, «U lustru astutatu», and a part for whoever wants it: the neighbour who comes to ask for salt. At the rehearsals somebody prompts; on the night one has to know the lines.
 * Six cues, three lines to choose from, and only one makes the hall laugh.
 */
final class Copione {
	static final int BATTUTE = 6;
	/** How many rehearsals one has been to since the last performance. */
	private static final AttachmentType<Integer> PROVE = AttachmentRegistry.create(TrapaniIds.id("prove_teatro"), b -> b.persistent(Codec.INT).copyOnDeath());

	private Copione() {
	}

	static void init() {
		PROVE.identifier();
	}

	static int prove(ServerPlayer p) {
		return p.getAttachedOrElse(PROVE, 0);
	}

	static void prova(ServerPlayer p, Momento m) {
		battuta(p, m, 0, 0, true);
	}

	static void recita(ServerPlayer p, Momento m) {
		if (prove(p) == 0) {
			Vita.scrive(p, ChatFormatting.GOLD, "giochi.copione.mai_provato");
			return;
		}
		battuta(p, m, 0, 0, false);
	}

	private static void battuta(ServerPlayer p, Momento m, int k, int right, boolean trial) {
		ServerLevel city = (ServerLevel) p.level();
		if (k >= BATTUTE) {
			fine(p, m, right, trial);
			return;
		}
		String key = "trapani_mafia.giochi.copione.";
		List<Integer> order = new ArrayList<>(List.of(0, 1, 2));
		Collections.shuffle(order, new Random(p.getRandom().nextLong()));
		List<Scelte.Opzione> options = new ArrayList<>();
		for (int line : order) {
			options.add(new Scelte.Opzione(Component.translatable(key + k + "." + line), who -> {
				boolean good = line == 0;
				Corpo.fa(who, good ? Gesto.CHIACCHIERA : Gesto.MANO_A_CARCIOFO);
				if (!trial) {
					city.playSound(null, who.blockPosition(), good ? QuotidianoSuoni.RISATE : QuotidianoSuoni.TOSSE, net.minecraft.sounds.SoundSource.NEUTRAL, 1, 1);
				} else {
					Vita.sotto(who, good ? ChatFormatting.GREEN : ChatFormatting.GOLD, good ? "giochi.copione.bene" : "giochi.copione.suggerisce", Component.translatable(key + k + ".0"));
				}
				battuta(who, m, k + 1, right + (good ? 1 : 0), trial);
			}));
		}
		options.add(Scelte.Opzione.basta(who -> fine(who, m, right, trial)));
		Scelte.chiedi(p, Component.translatable(m.chiave("nome")), Component.translatable(key + (trial ? "attacco_prova" : "attacco"), Component.translatable(key + k), k + 1, BATTUTE), options);
	}

	private static void fine(ServerPlayer p, Momento m, int right, boolean trial) {
		if (trial) {
			p.setAttached(PROVE, prove(p) + 1);
			Vita.scrive(p, ChatFormatting.AQUA, "giochi.copione.prova_finita", right, BATTUTE);
			Giornate.compiuta(p, m.id(), Vita.giorno(p));
			return;
		}
		p.setAttached(PROVE, 0);
		int how = right >= BATTUTE - 1 ? 0 : right >= BATTUTE / 2 ? 1 : 2;
		Vita.scrive(p, how == 0 ? ChatFormatting.GOLD : ChatFormatting.AQUA, "giochi.copione.finale." + how, right, BATTUTE);
		Vita.suona(p, QuotidianoSuoni.APPLAUSI, how == 0 ? 1.4f : 0.6f, 1);
		Giornate.compiuta(p, m.id(), Vita.giorno(p));
	}
}
