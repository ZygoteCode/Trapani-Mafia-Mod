package it.trapanimafia.ombre;

import it.trapanimafia.core.TrapaniScheduler;
import it.trapanimafia.events.Mamma;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.sanita.Malori;
import it.trapanimafia.sanita.SaluteServer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * A bad turn (phase 30 [DD-12, DD-13]): the body says so, there are some seconds to call somebody; then one is on the ground, somebody comes, a night goes by under a light that is never put out, and in the morning a doctor asks one question,
 * once. Nobody is ever seen to die of it: when help has been long in coming, a black screen says what it would have been. Server thread.
 */
final class Malore {
	private static final String T = "trapani_mafia.ombre.malore.";

	/** One that is on its way, or goes on. */
	private static final class Uno {
		final long segni;
		long cade = Long.MAX_VALUE, terra = -1;
		boolean chiamato, aggravato, fiala;

		Uno(long signs) {
			segni = signs;
		}
	}

	private static final Map<UUID, Uno> IN_CORSO = new HashMap<>();
	/** Who has just come out: what they had, where from; until they have answered. */
	private static final Map<UUID, String[]> USCITI = new HashMap<>();

	private Malore() {
	}

	static void clear() {
		IN_CORSO.clear();
		USCITI.clear();
	}

	static void register() {
		Ombre.DOPO.add((p, s, before, after) -> {
			long seed = p.getUUID().getLeastSignificantBits() ^ after.da() * 31 + after.volte();
			if (!IN_CORSO.containsKey(p.getUUID()) && Allarme.tocca(seed, Allarme.rischio(before, Ombre.ora(p), Ombre.giorno(p)))) {
				IN_CORSO.put(p.getUUID(), new Uno(p.level().getGameTime() + Ripresa.LUNGA + Allarme.quando(s, seed)));
			}
		});
		Malori.DIMESSI.add((p, what, where) -> {
			if (!what.equals(Malori.MALORE) && !what.equals(Malori.GRAVE)) {
				return false;
			}
			IN_CORSO.remove(p.getUUID());
			USCITI.put(p.getUUID(), new String[] {what, where});
			Ombre.salva(p, Ombre.di(p).aiuta(25, 4));
			Taccuino.salva(p, Taccuino.richiami(p).riposa(Ombre.giorno(p) + 1));
			UUID id = p.getUUID();
			boolean grave = what.equals(Malori.GRAVE);
			if (grave) { // it is a game, and it goes on; what it would have been is said once, on a black screen
				SaluteServer.stacco(p, 190, Component.translatable(T + "buio"), Component.translatable(T + "buio.sotto"));
			}
			TrapaniScheduler.later(grave ? 200 : 70, server -> {
				ServerPlayer q = server.getPlayerList().getPlayer(id);
				if (q != null) {
					Pagine.mostra(q, "dimissione:");
				}
			});
			return true;
		});
		Pagine.register("dimissione", new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				String[] w = USCITI.get(p.getUUID());
				return w == null ? null : PaginaMalore.dimissione(w[1], w[0].equals(Malori.GRAVE), about.isEmpty() ? -1 : about.equals("si") ? 1 : 0);
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				if (action.equals("lettera")) {
					Malori.lettera(p);
				} else if (about.isEmpty() && (action.equals("si") || action.equals("no"))) {
					if (action.equals("si")) {
						Percorsi.chiede(p);
					}
					Pagine.apri(p, "dimissione:" + action);
				}
			}
		});
	}

	/** Whether somebody is not well now, or is about not to be. */
	static boolean sta(ServerPlayer p) {
		Uno u = IN_CORSO.get(p.getUUID());
		return u != null && u.cade != Long.MAX_VALUE || Malori.condizione(p).equals(Malori.MALORE) || Malori.condizione(p).equals(Malori.GRAVE);
	}

	/** Every second. */
	static void tick(ServerPlayer p) {
		Uno u = IN_CORSO.get(p.getUUID());
		if (u == null) {
			return;
		}
		long now = p.level().getGameTime();
		if (p.isCreative() || p.isSpectator() || !Regole.permesso(Regole.Cosa.USO)) {
			IN_CORSO.remove(p.getUUID());
			return;
		}
		if (now < u.segni) {
			return;
		}
		if (u.cade == Long.MAX_VALUE) { // the first sign: there is time to call
			u.cade = now + Allarme.segni(Taccuino.corso(p).fatto());
			Malori.sente(p, Malori.MALORE);
			Pagine.mostra(p, "aiuto:adesso");
			return;
		}
		int how = Malori.stato(p);
		if (u.terra < 0) {
			if (how > 0 || Malori.assistito(p)) { // they have been quick
				u.terra = now;
			} else if (now >= u.cade) {
				u.terra = now;
				Pagine.chiudi(p);
				p.closeContainer();
				Malori.cade(p, Malori.MALORE);
			}
			return;
		}
		if (how >= 2 && !u.fiala) {
			u.fiala = true;
			p.sendSystemMessage(Component.translatable(T + "fiala").withStyle(ChatFormatting.AQUA));
		}
		if (how == 1 && !u.aggravato && now - u.terra > Allarme.tardi(Taccuino.corso(p).fatto())) {
			u.aggravato = true;
			Malori.aggrava(p, Malori.GRAVE);
			p.sendSystemMessage(Component.translatable("trapani_mafia.sanita.senti.malore_grave").withStyle(ChatFormatting.DARK_RED));
		}
		if (how == 0 && !Malori.assistito(p) && now - u.terra > 200 && Malori.condizione(p).isEmpty()) {
			IN_CORSO.remove(p.getUUID()); // it is over, one way or the other
		}
	}

	// ------------------------------------------------------------------ to call

	/** One touch, and an ambulance sets off. */
	static void chiama118(ServerPlayer p) {
		Uno u = IN_CORSO.get(p.getUUID());
		boolean goes = Malori.chiama(p);
		if (u != null) {
			u.chiamato |= goes;
		}
		p.sendSystemMessage(Component.translatable(T + (goes ? "parte" : "occupati")).withStyle(ChatFormatting.AQUA));
	}

	/** Somebody who loves one: she says she is coming, and calls herself. */
	static void chiamaCasa(ServerPlayer p) {
		Resident mother = Mamma.mother(p);
		PhoneService.notify(p, mother == null ? Component.translatable(T + "amico") : Component.translatable("trapani_mafia.family.mother", mother.identity().firstName()), mother == null ? "amico" : "mamma", Component.translatable(T + "arrivo"));
		if (mother != null) {
			mother.relation(p.getUUID()).changeTrust(4);
		}
		chiama118(p);
	}

	static boolean chiamato(ServerPlayer p) {
		Uno u = IN_CORSO.get(p.getUUID());
		return u != null && u.chiamato;
	}
}
