package it.trapanimafia.silvestro;

import it.trapanimafia.phone.PhoneData;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.compra.Disegno;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.model.Resident;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The telephone at midnight (phase 31 [CB-25]): everybody writes at the same moment, so nothing gets through, and then it all does. One can answer them all together, which nobody minds. Server thread.
 */
final class Auguri {
	private static final String T = "trapani_mafia.silvestro.auguri_sms.", KIND = "auguri_anno";
	/** How many write at most. */
	static final int MASSIMO = 9, TESTI = 10;

	private record InCoda(UUID player, String key, String name, int which, long at) {
	}

	private static final List<InCoda> CODA = new ArrayList<>();
	private static final Map<UUID, List<InCoda>> ARRIVATI = new HashMap<>();
	private static final Map<UUID, Boolean> RISPOSTO = new HashMap<>();

	private Auguri() {
	}

	static void clear() {
		CODA.clear();
		ARRIVATI.clear();
		RISPOSTO.clear();
	}

	/** After how many ticks the n-th gets through: the first in a few seconds, the last when one has stopped waiting. Pure. */
	static int ritardo(int n) {
		return 60 + n * n * 22 + n * 40;
	}

	static void register() {
		Pagine.register(KIND, new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				List<InCoda> all = ARRIVATI.get(p.getUUID());
				return all == null ? null : Auguri.pagina(all.stream().map(InCoda::name).toList(), RISPOSTO.containsKey(p.getUUID()));
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				if (action.equals("tutti") && RISPOSTO.putIfAbsent(p.getUUID(), true) == null) {
					for (InCoda one : ARRIVATI.getOrDefault(p.getUUID(), List.of())) {
						Resident r = di(one.key);
						if (r != null) {
							r.relation(p.getUUID()).changeAffinity(1);
						}
					}
					ResidentsFeature.markDirty();
				}
			}
		});
	}

	private static Resident di(String id) {
		try {
			return ResidentsFeature.census() == null ? null : ResidentsFeature.census().get(UUID.fromString(id));
		} catch (IllegalArgumentException e) {
			return null; // an office, a number of the town
		}
	}

	/** Midnight: those one knows write, all together. */
	static void arrivano(ServerPlayer p) {
		long now = p.level().getGameTime();
		int n = 0;
		ARRIVATI.remove(p.getUUID());
		RISPOSTO.remove(p.getUUID());
		p.sendSystemMessage(Component.translatable(T + "rete").withStyle(ChatFormatting.GRAY));
		for (PhoneData.Contact c : PhoneService.data(p).contacts()) {
			Resident r = di(c.residentId());
			if (r != null && r.alive && n < MASSIMO) {
				CODA.add(new InCoda(p.getUUID(), c.residentId(), c.name(), (int) Math.floorMod(r.id().getLeastSignificantBits() + Diario.anno(Libretto.giorno(p)), (long) TESTI), now + ritardo(n++)));
			}
		}
	}

	/** Every second: what has got through. */
	static void tick(MinecraftServer server, long now) {
		if (CODA.isEmpty()) {
			return;
		}
		List<InCoda> due = CODA.stream().filter(c -> c.at <= now).toList();
		CODA.removeAll(due);
		for (InCoda c : due) {
			ServerPlayer p = server.getPlayerList().getPlayer(c.player);
			if (p == null) {
				continue;
			}
			PhoneService.detta(p, c.name, c.key, T + c.which, p.getGameProfile().name());
			List<InCoda> all = ARRIVATI.computeIfAbsent(c.player, k -> new ArrayList<>());
			all.add(c);
			if (CODA.stream().noneMatch(x -> x.player.equals(c.player))) { // the last of them: now one can answer
				p.sendSystemMessage(Component.translatable(T + "tutti_arrivati", all.size()).withStyle(ChatFormatting.AQUA));
				if (p.containerMenu == p.inventoryMenu && !p.isPassenger()) {
					Pagine.mostra(p, KIND + ":");
				}
			}
		}
	}

	/** Who has written, and one answer for all. Pure. */
	static Pagina pagina(List<String> names, boolean answered) {
		int w = Disegno.LARGO;
		Disegno d = new Disegno(58).pieno(0, 0, w, 58, 0x16203C).pieno(70, 4, 110, 58, 0x0E1016).pieno(73, 8, 107, 58, 0xEDEFF3);
		for (int k = 0; k < Math.min(5, names.size()); k++) {
			boolean left = k % 3 != 1;
			d.pieno(left ? 75 : 84, 11 + 9 * k, left ? 96 : 105, 17 + 9 * k, left ? 0xFFFFFF : 0xCDE8C4).pieno(left ? 77 : 86, 13 + 9 * k, left ? 92 : 101, 14 + 9 * k, 0x9AA0AA);
		}
		for (int k = 0; k < 8; k++) {
			d.pieno(12 + 19 * k + (k > 2 ? 14 : 0), 8 + k * 17 % 34, 14 + 19 * k + (k > 2 ? 14 : 0), 10 + k * 17 % 34, new int[] {0xFFD257, 0xE8503A, 0x5AD08A, 0x6FB8FF}[k % 4]);
		}
		Pagina.Penna q = new Pagina.Penna().titolo(Component.translatable(T + "titolo", names.size())).disegno(d);
		names.forEach(n -> q.piccolo(Component.literal(n)));
		return (answered ? q.buono(Component.translatable(T + "risposto")) : q.tasto(Component.translatable(T + "rispondi"), KIND + ":tutti")).pagina("auguri_anno");
	}
}
