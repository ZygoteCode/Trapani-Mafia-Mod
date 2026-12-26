package it.trapanimafia.armi;

import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.compra.Pagina;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** The visit before a licence (phase 29 [AR-9]), with any doctor of the town at work: the board, three sounds, four questions. It ends well for everybody; what comes out of it is written on a sheet. Server thread. */
final class Visita {
	static final String LIBRO = "visita";

	private static final class InVisita {
		final long seme;
		int passo;
		boolean occhiali, orecchie, finita;
		final Set<Integer> detto = new HashSet<>();

		InVisita(long seed) {
			seme = seed;
		}
	}

	private static final Map<UUID, InVisita> VISITE = new HashMap<>();

	private Visita() {
	}

	static void clear() {
		VISITE.clear();
	}

	static void register() {
		Pagine.register(LIBRO, new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				InVisita v = VISITE.get(p.getUUID());
				return v == null ? null : v.finita ? PaginaUffici.visitaEsito(v.occhiali, v.orecchie, v.detto) : PaginaUffici.visita(v.passo, v.seme);
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				InVisita v = VISITE.get(p.getUUID());
				String[] w = action.split("/");
				if (v == null || v.finita) {
					return;
				}
				switch (w[0]) {
					case "vista" -> {
						if (v.passo == 0 && w.length == 2) {
							v.occhiali = !w[1].equals(String.valueOf(Vista.giusta(v.seme)));
							v.passo = 1;
							suona(p, v);
						}
					}
					case "udito" -> {
						if (v.passo >= 1 && v.passo <= Vista.SUONI && w.length == 2) {
							v.orecchie |= !w[1].equals(String.valueOf(Vista.suono(v.seme, v.passo - 1)));
							if (++v.passo <= Vista.SUONI) {
								suona(p, v);
							}
						}
					}
					case "ancora" -> suona(p, v);
					case "risposta" -> {
						if (v.passo > Vista.SUONI && w.length == 2) {
							if (w[1].equals("1")) {
								v.detto.add(v.passo - Vista.SUONI - 1);
							}
							if (++v.passo > Vista.SUONI + Vista.DOMANDE) {
								v.finita = true;
								Carte.salva(p, Carte.di(p).rilascia(Documento.CERTIFICATO_MEDICO, Carte.giorno(p)));
								p.level().playSound(null, p.blockPosition(), ArmiSuoni.TIMBRO, SoundSource.PLAYERS, 0.7f, 1.05f);
							}
						}
					}
					default -> {
					}
				}
			}
		});
	}

	/** The sound of a step, on the side it comes from, for their ears only; no sound at all one time out of three. */
	private static void suona(ServerPlayer p, InVisita v) {
		int side = v.passo < 1 || v.passo > Vista.SUONI ? 0 : Vista.suono(v.seme, v.passo - 1);
		if (side == 0) {
			return;
		}
		double a = Math.toRadians(p.getYRot());
		// to the right of who looks along (-sin a, cos a)
		double x = p.getX() - Math.cos(a) * 3 * side, z = p.getZ() - Math.sin(a) * 3 * side;
		p.connection.send(new ClientboundSoundPacket(BuiltInRegistries.SOUND_EVENT.wrapAsHolder(ArmiSuoni.TONO), SoundSource.PLAYERS, x, p.getEyeY(), z, 0.6f, 1, p.getRandom().nextLong()));
	}

	/** What the doctor answers to who asks for the certificate. */
	static String chiede(ServerPlayer p) {
		if (PaginaUffici.presto(Documento.CERTIFICATO_MEDICO, Carte.di(p), Carte.giorno(p))) {
			return "gia";
		}
		if (!EconomyService.pay(p, Dati.prezzo("visita"), "trapani_mafia.ledger.visita_licenza", "")) {
			return "soldi";
		}
		VISITE.put(p.getUUID(), new InVisita(p.getUUID().getLeastSignificantBits() * 31 + Carte.giorno(p)));
		return "si";
	}

	static void apre(ServerPlayer p) {
		Pagine.mostra(p, LIBRO + ":");
	}
}
