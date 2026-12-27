package it.trapanimafia.silvestro;

import it.trapanimafia.core.Oggi;
import it.trapanimafia.core.SanSilvestro;
import it.trapanimafia.core.SanSilvestro.Fase;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.sanita.Custodi;
import it.trapanimafia.silvestro.Bilancio.Che;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * Somebody with a bag and nothing written on what is in it (phase 31 [CB-28]): not of any clan, not of any place, one like many who hopes to make some money before a feast. One says no, or says it to the two of the Polizia Municipale; who buys
 * has a parcel that is good for nothing, because what has no label is not lit, and can still give it back before it costs. Server thread.
 */
final class Abusivo implements DialogueOptions.Provider {
	private static final String T = "trapani_mafia.silvestro.abusivo.", CHI = "abusivo/borsa";
	private static final long PREZZO = 2_500;
	/** Where he may be: four car parks and courtyards of the town, another each year; none of them is known for anything. */
	private static final int[][] POSTI = {{520, 96}, {1360, -140}, {-60, 232}, {860, 150}};
	private static final Oggi VISTO = new Oggi("botti_abusivo_visto"), DETTO = new Oggi("botti_abusivo_detto");
	/** From which day on he is not there any more, because somebody has said so. */
	private static long andato = Long.MIN_VALUE;

	/** What he sells. */
	static final class Pacco extends Item {
		Pacco(Properties properties) {
			super(properties);
		}

		@Override
		public InteractionResult use(Level level, Player who, InteractionHand hand) {
			if (who instanceof ServerPlayer p) {
				p.sendOverlayMessage(Component.translatable(T + "niente_etichetta").withStyle(ChatFormatting.RED));
			}
			return InteractionResult.FAIL;
		}
	}

	static void register() {
		DialogueOptions.register(new Abusivo());
	}

	static void clear() {
		andato = Long.MIN_VALUE;
	}

	/** When he is there: before supper, on the last two days. Pure. */
	static boolean ce(long day, double hour) {
		Fase f = SanSilvestro.di(day);
		return (f == Fase.STAGIONE || f == Fase.SILVESTRO) && hour >= 16.5 && hour < 20;
	}

	static int[] dove(long day) {
		return POSTI[(int) Math.floorMod(Diario.anno(day), (long) POSTI.length)];
	}

	static void tick(ServerLevel city, long day, double hour) {
		if (!ce(day, hour) || andato >= day - 2 && andato <= day || it.trapanimafia.core.TrapaniConfig.get().gameplay.schoolMode) {
			return;
		}
		int[] at = dove(day);
		if (city.players().stream().noneMatch(p -> Math.hypot(p.getX() - at[0], p.getZ() - at[1]) < 70)) {
			return;
		}
		List<int[]> room = it.trapanimafia.armi.Largo.di(at[0], at[1], 1, 24, it.trapanimafia.armi.Largo.mondo(city));
		if (!room.isEmpty()) {
			int[] q = room.getFirst();
			Custodi.tiene(city, CHI, 9_000, r -> Custodi.ADULTI.test(r) && r.identity().age() <= 55, q[0], q[1], q[2], q[3], null, Accessorio.BERRETTO_LANA, Accessorio.BORSA_TAROCCA, Gesto.GUARDA_OROLOGIO);
		}
	}

	static boolean porta(ServerPlayer p) {
		for (int k = 0; k < p.getInventory().getContainerSize(); k++) {
			if (p.getInventory().getItem(k).is(SilvestroFeature.ANONIMO)) {
				return true;
			}
		}
		return false;
	}

	/** Whether somebody has seen him these days and has not said it yet. */
	static boolean visto(ServerPlayer p) {
		long day = Libretto.giorno(p);
		return VISTO.getOrDefault(p.getUUID(), -9L) >= day - 1 && DETTO.getOrDefault(p.getUUID(), -9L) < day - 1;
	}

	/** The parcel is given back by who has thought it over: no ticket. */
	static void consegna(ServerPlayer p) {
		int n = 0;
		for (int k = 0; k < p.getInventory().getContainerSize(); k++) {
			ItemStack s = p.getInventory().getItem(k);
			if (s.is(SilvestroFeature.ANONIMO)) {
				n += s.getCount();
				p.getInventory().setItem(k, ItemStack.EMPTY);
			}
		}
		Bilancio.segna(p.level().getServer(), Libretto.giorno(p), Che.SEQUESTRO, n);
		Annali.stima(p, 1);
	}

	/** Somebody has said where he is. */
	static void segnala(ServerPlayer p) {
		long day = Libretto.giorno(p);
		DETTO.put(p.getUUID(), day);
		if (andato < day) {
			andato = day;
			Custodi.lascia(CHI);
			Bilancio.segna(p.level().getServer(), day, Che.SEQUESTRO, 12);
		}
		Annali.stima(p, 3);
		PhoneService.notify(p, Component.translatable("trapani_mafia.controparte.polizia_municipale"), "vigili", Component.translatable(T + "sms"));
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		if (CHI.equals(Custodi.chiave(r.id()))) {
			VISTO.put(p.getUUID(), Libretto.giorno(p));
			out.add(new DialogueOptions.Option("abusivo/no", Component.translatable(T + "no"), 0));
			out.add(new DialogueOptions.Option("abusivo/etichetta", Component.translatable(T + "etichetta"), 1));
			out.add(new DialogueOptions.Option("abusivo/compra", Component.translatable(T + "compra", it.trapanimafia.economy.Money.format(PREZZO)), 2));
		}
	}

	@Override
	public boolean alone(ServerPlayer p, CittadinoEntity npc, Resident r) {
		return CHI.equals(Custodi.chiave(r.id()));
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		if (!id.startsWith("abusivo/") || !alone(p, npc, r)) {
			return null;
		}
		if (id.equals("abusivo/compra")) {
			if (!EconomyService.pay(p, PREZZO, "trapani_mafia.ledger.senza_scontrino", "?")) {
				return new DialogueOptions.Reply(Spoken.key(T + "soldi"), true);
			}
			ItemStack parcel = new ItemStack(SilvestroFeature.ANONIMO);
			if (!p.getInventory().add(parcel)) {
				p.drop(parcel, false, net.minecraft.util.Prediction.SERVER_ONLY);
			}
			p.sendSystemMessage(Component.translatable(T + "preso").withStyle(ChatFormatting.YELLOW));
		}
		return new DialogueOptions.Reply(Spoken.key(T + id.substring(8) + ".dice"), !id.equals("abusivo/etichetta"));
	}

	/** For the paper of the next morning. */
	static boolean preso(long day) {
		return andato == day - 1;
	}
}
