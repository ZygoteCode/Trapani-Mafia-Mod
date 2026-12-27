package it.trapanimafia.ombre;

import it.trapanimafia.factions.FactionsFeature;
import it.trapanimafia.factions.Profile;
import it.trapanimafia.justice.CrimeKind;
import it.trapanimafia.justice.JusticeService;
import it.trapanimafia.ombre.Fiuto.Dove;
import it.trapanimafia.ombre.Regole.Cosa;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.vehicles.PostoDiBlocco;
import it.trapanimafia.vehicles.Rimozione;
import it.trapanimafia.vehicles.VehicleEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * She has sat down (phase 30 [DD-14, DD-16, DD-17]): one gives it up at once, or says that one knows nothing of it. The first is a letter of the Prefecture, and the first time not even that lasts. The second is a search, and it goes worse for
 * one. More than one finds by chance is a crime in either case. And at the road block, whoever is not themselves goes home on foot. Server thread.
 */
final class Controlli {
	private static final String T = "trapani_mafia.ombre.controllo.";

	/** What an officer has asked and is waiting for: at the lead of a dog, or at the window of a car; what one has answered. */
	private static final class Fermo {
		final boolean auto;
		final Dove dove;
		final VehicleEntity mezzo;
		final String via;
		int risposta = -1;

		Fermo(boolean car, Dove where, VehicleEntity v, String street) {
			auto = car;
			dove = where;
			mezzo = v;
			via = street;
		}
	}

	private static final Map<UUID, Fermo> FERMI = new HashMap<>();

	private Controlli() {
	}

	static void clear() {
		FERMI.clear();
	}

	static void register() {
		PostoDiBlocco.ALTRI.addFirst((p, car, street) -> {
			if (Ombre.storto(p)) {
				FERMI.put(p.getUUID(), new Fermo(true, Dove.BLOCCO, car, street));
				Pagine.mostra(p, "controllo:");
				return true;
			}
			long day = Ombre.giorno(p);
			if (Regole.permesso(Cosa.CONTROLLI) && Taccuino.tasca(p).quanti() > 0 && Fiuto.sente(p.getUUID().getLeastSignificantBits(), day, Dove.BLOCCO)) {
				fermato(p, Dove.BLOCCO);
				return true;
			}
			return false;
		});
		Pagine.register("controllo", new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				Fermo f = FERMI.get(p.getUUID());
				return f == null ? null : f.auto ? PaginaControlli.alVolante(f.risposta) : PaginaControlli.seduta(f.dove, f.risposta, Taccuino.tasca(p).troppi());
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				Fermo f = FERMI.get(p.getUUID());
				if (f == null || f.risposta >= 0 || !action.equals("si") && !action.equals("no")) {
					return;
				}
				f.risposta = action.equals("si") ? 0 : f.auto || !Taccuino.tasca(p).troppi() ? 1 : 2; // before the pockets are empty
				if (f.auto) {
					volante(p, f, action.equals("si"));
				} else {
					tasche(p, action.equals("si"));
				}
			}
		});
	}

	/** She sits in front of somebody. */
	static void fermato(ServerPlayer p, Dove where) {
		FERMI.put(p.getUUID(), new Fermo(false, where, null, ""));
		Cinofili.dice(p, "seduta");
		Pagine.mostra(p, "controllo:");
	}

	/** One gives it up, or does not. */
	private static void tasche(ServerPlayer p, boolean gives) {
		Tasca t = Taccuino.tasca(p);
		long day = Ombre.giorno(p);
		boolean many = t.troppi();
		Taccuino.salva(p, Tasca.VUOTA);
		Taccuino.salva(p, Taccuino.procedimento(p).apre(day, p.getUUID().getLeastSignificantBits() ^ day, gives));
		Cinofili.libera(p);
		if (!gives) {
			FactionsFeature.setProfile(p, FactionsFeature.profile(p).withReputation(Profile.CITY, -4));
		}
		if (many) { // so many are not found on the ground on one's way home
			if (gives) {
				JusticeService.denuncia(p, CrimeKind.DETENZIONE.id(), CrimeKind.DETENZIONE.severity(), 2);
				p.sendSystemMessage(Component.translatable(T + "denuncia").withStyle(ChatFormatting.RED));
			} else {
				JusticeService.report(p, CrimeKind.DETENZIONE.id(), CrimeKind.DETENZIONE.severity(), 3, true);
			}
		}
	}

	/** The one who should not be driving: the car goes to the pound, the licence to an office. */
	private static void volante(ServerPlayer p, Fermo f, boolean accepts) {
		long day = Ombre.giorno(p);
		JusticeService.denuncia(p, CrimeKind.GUIDA_ALTERATA.id(), CrimeKind.GUIDA_ALTERATA.severity(), 2);
		Taccuino.salva(p, Taccuino.procedimento(p).sospendi(day + (accepts ? Procedimento.SOSPENSIONE : Procedimento.ASSENTE)));
		p.stopRiding();
		if (f.mezzo != null) {
			Rimozione.tow(f.mezzo, f.via, "trapani_mafia.patente.fermo_alterato");
		}
	}
}
