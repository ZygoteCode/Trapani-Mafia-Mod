package it.trapanimafia.silvestro;

import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.sanita.Custodi;
import it.trapanimafia.world.CityTerrain;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Somebody of sixteen on the pavement of the shop (phase 31 [CB-3]): they have not been given one, because of the date on a paper, and ask whoever comes out to buy it for them. A no costs nothing; a sparkler makes everybody happy; a yes is
 * seen from the window. Server thread.
 */
final class Ragazzo implements DialogueOptions.Provider {
	private static final String T = "trapani_mafia.silvestro.ragazzo.";
	/** For whom one waits before which shop, until which tick. */
	private record Attesa(String bottega, long finoA) {
	}

	private static final Map<UUID, Attesa> ATTESE = new HashMap<>();
	private static final int RESTA = 20 * 75;

	static void register() {
		DialogueOptions.register(new Ragazzo());
	}

	static void clear() {
		ATTESE.clear();
	}

	/** Whoever has bought something from behind the glass finds somebody outside, once a day. */
	static void aspetta(ServerPlayer p, Bottega.Una b) {
		if (!p.isRemoved() && Annali.di(p).negato() != Libretto.giorno(p) && GIA.getOrDefault(p.getUUID(), -1L) != Libretto.giorno(p)) {
			GIA.put(p.getUUID(), Libretto.giorno(p));
			ATTESE.put(p.getUUID(), new Attesa(b.id(), p.level().getGameTime() + RESTA));
		}
	}

	private static final it.trapanimafia.core.Oggi GIA = new it.trapanimafia.core.Oggi("botti_ragazzo");

	/** Every second. */
	static void tick(ServerLevel city) {
		ATTESE.entrySet().removeIf(e -> {
			Bottega.Una b = Bottega.di(e.getValue().bottega);
			int[] out = b == null || city.getGameTime() > e.getValue().finoA ? null : Bottega.fuori(b);
			if (out == null) {
				Custodi.lascia(chiave(e.getKey()));
				return true;
			}
			int dx = out[2] == 1 ? 1 : out[2] == 3 ? -1 : 0, dz = out[2] == 2 ? 1 : out[2] == 0 ? -1 : 0, x = out[0] - 2 * dz + dx, z = out[1] + 2 * dx + dz;
			Custodi.tiene(city, chiave(e.getKey()), 2_500, r -> r.alive && r.faction.isEmpty() && r.identity().age() >= 15 && r.identity().age() <= 17, x, CityTerrain.standY(x, z), z, out[2] + 2 & 3, null, null, null, Gesto.MANI_DIETRO);
			return false;
		});
	}

	private static String chiave(UUID who) {
		return "ragazzo_festa/" + who.toString().substring(0, 8);
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		if (chiave(p.getUUID()).equals(Custodi.chiave(r.id()))) {
			out.add(new DialogueOptions.Option("botti_ragazzo/no", Component.translatable(T + "no"), 0));
			if (stellina(p, false)) {
				out.add(new DialogueOptions.Option("botti_ragazzo/stellina", Component.translatable(T + "stellina"), 1));
			}
			out.add(new DialogueOptions.Option("botti_ragazzo/si", Component.translatable(T + "si"), 2));
		}
	}

	@Override
	public boolean alone(ServerPlayer p, CittadinoEntity npc, Resident r) {
		return chiave(p.getUUID()).equals(Custodi.chiave(r.id()));
	}

	/** Whether there is a sparkler in the pockets, and takes one out when asked to. */
	private static boolean stellina(ServerPlayer p, boolean away) {
		Inventory all = p.getInventory();
		for (int k = 0; k < all.getContainerSize(); k++) {
			ItemStack s = all.getItem(k);
			if (s.getItem() instanceof BottoItem b && b.prodotto().famiglia() == Catalogo.Famiglia.STELLINA && !s.has(InMano.ACCESO)) {
				if (away) {
					s.shrink(1);
				}
				return true;
			}
		}
		return false;
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		if (!id.startsWith("botti_ragazzo/") || !alone(p, npc, r)) {
			return null;
		}
		String what = id.substring(14);
		ATTESE.computeIfPresent(p.getUUID(), (k, a) -> new Attesa(a.bottega, p.level().getGameTime() + 80));
		switch (what) {
			case "no" -> Annali.stima(p, 1);
			case "stellina" -> {
				if (!stellina(p, true)) {
					return null;
				}
				npc.gesture(Gesto.RIDE);
				Annali.stima(p, 2);
			}
			default -> { // it is seen from the window
				Annali.cambia(p, d -> d.negato(Libretto.giorno(p)));
				Annali.stima(p, -2);
				p.sendSystemMessage(Component.translatable(T + "visto").withStyle(net.minecraft.ChatFormatting.RED));
			}
		}
		return new DialogueOptions.Reply(Spoken.key(T + what + ".dice"), true);
	}
}
