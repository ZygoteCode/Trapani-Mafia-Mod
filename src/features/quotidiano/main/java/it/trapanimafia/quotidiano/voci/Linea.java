package it.trapanimafia.quotidiano.voci;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.trapanimafia.core.Numeri;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.quotidiano.Vita;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.RealEstateService;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Abito;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.sanita.Custodi;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.gen.CityHash;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * The line that does not work (phase 32 [AD-70]): once in a while the modem of one's home blinks in a colour that is not in the booklet. One rings «Filo Lento», an operator of ours, finds the way through its voices, waits, and is given an
 * appointment «between eight and twenty»; the day after somebody comes, and it is the cable. Server thread; the way through the voices is pure.
 */
final class Linea {
	/** What is wrong with somebody's line: since which day (0 for nothing), the day of the appointment, the last day it was mended. */
	record Stato(long guasta, long appuntamento, long riparata) {
		static final Codec<Stato> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.LONG.fieldOf("guasta").forGetter(Stato::guasta), Codec.LONG.fieldOf("appuntamento").forGetter(Stato::appuntamento), Codec.LONG.fieldOf("riparata").forGetter(Stato::riparata)).apply(i, Stato::new));
		static final Stato BENE = new Stato(-1, -1, 0);
	}

	/** The voices one goes through. */
	enum Voce {
		INIZIO(4), RIACCESO(2), ATTESA(1), CODICE(3), FATTO(0);

		final int tasti;

		Voce(int keys) {
			tasti = keys;
		}
	}

	/** Somebody on the phone: which voice, how many are before, how many times they have been round. */
	static final class Chiamata {
		Voce voce = Voce.INIZIO;
		int davanti = 7, giri, spento;
		String detto = "benvenuto";

		/** One presses a key. {@code right} is which of the three codes is that of the modem. Pure. */
		void preme(int key, int right) {
			switch (voce) {
				case INIZIO -> {
					if (key == 2) { // faults; the others sing a song and come back
						voce = Voce.RIACCESO;
						detto = "riacceso";
					} else {
						giri++;
						detto = "giro." + key;
					}
				}
				case RIACCESO -> {
					if (key == 0 || ++spento > 1) {
						voce = Voce.ATTESA;
						detto = "attesa";
					} else {
						detto = "lo_faccia";
					}
				}
				case ATTESA -> {
					davanti = CODA[Math.min(CODA.length - 1, java.util.Arrays.stream(CODA).boxed().toList().indexOf(davanti) + 1)];
					if (davanti == 0) {
						voce = Voce.CODICE;
						detto = "operatore";
					} else {
						detto = davanti == 5 ? "indietro" : "attesa";
					}
				}
				case CODICE -> {
					if (key == right) {
						voce = Voce.FATTO;
						detto = "appuntamento";
					} else {
						voce = Voce.INIZIO;
						davanti = 7;
						spento = 0;
						giri++;
						detto = "codice_sbagliato";
					}
				}
				default -> {
				}
			}
		}
	}

	/** How many are before one, call after call: it does not always go down. */
	static final int[] CODA = {7, 4, 2, 5, 1, 0};
	static final String NUMERO = "0923 000 777", FOGLIO = "filo_lento", K = "trapani_mafia.linea.";
	private static final AttachmentType<Stato> STATO = AttachmentRegistry.create(TrapaniIds.id("linea_di_casa"), b -> b.persistent(Stato.CODEC).copyOnDeath());
	private static final Map<UUID, Chiamata> ORA = new HashMap<>();
	private static final Map<UUID, Long> TECNICO = new HashMap<>();

	private Linea() {
	}

	static void clear() {
		ORA.clear();
		TECNICO.clear();
	}

	/** The code under the modem of somebody: a letter and four figures; the other two are nearly the same. Pure. */
	static String codice(UUID who, int which) {
		long h = CityHash.mix(who.getLeastSignificantBits() ^ 0x70DE3L);
		int n = 1_000 + (int) Math.floorMod(h, 8_990L);
		return "FL-" + (which == giusto(who) ? n : which == (giusto(who) + 1) % 3 ? n + 9 : n + 90);
	}

	static int giusto(UUID who) {
		return (int) Math.floorMod(CityHash.mix(who.getMostSignificantBits() ^ 0x51L), 3L);
	}

	/** Whether the line breaks on a day: about once in eighteen, and never within ten days of the last time. Pure. */
	static boolean siGuasta(UUID who, long day, long mended) {
		return day - mended >= 10 && Math.floorMod(CityHash.mix(day * 977 + who.getLeastSignificantBits()), 18L) == 0;
	}

	static void register() {
		STATO.identifier();
		Numeri.CALLS.put(NUMERO, p -> {
			if (p.getAttachedOrElse(STATO, Stato.BENE).guasta < 0) {
				return K + "funziona";
			}
			ORA.put(p.getUUID(), new Chiamata());
			Pagine.mostra(p, FOGLIO + ":");
			return K + "risponde";
		});
		Pagine.register(FOGLIO, new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				Chiamata c = ORA.get(p.getUUID());
				return c == null ? null : foglio(c, p.getUUID());
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				Chiamata c = ORA.get(p.getUUID());
				if (c == null) {
					return;
				}
				c.preme(Integer.parseInt(action), giusto(p.getUUID()));
				if (c.voce == Voce.FATTO) {
					Stato s = p.getAttachedOrElse(STATO, Stato.BENE);
					p.setAttached(STATO, new Stato(s.guasta, Vita.giorno(p) + 1, s.riparata));
				}
			}
		});
	}

	/** What the voice says, and the keys there are. Pure. */
	static Pagina foglio(Chiamata c, UUID who) {
		Pagina.Penna w = new Pagina.Penna().titolo(Component.translatable(K + "nome")).testo(Component.translatable(K + c.detto, c.davanti));
		if (c.giri > 1 && c.voce == Voce.INIZIO) {
			w.piccolo(Component.translatable(K + "giri", c.giri));
		}
		w.riga();
		for (int k = 0; k < c.voce.tasti; k++) {
			w.tasto(c.voce == Voce.CODICE ? Component.literal(codice(who, k)) : Component.translatable(K + "tasto." + c.voce.name().toLowerCase(java.util.Locale.ROOT) + "." + k), FOGLIO + ":" + k);
		}
		return w.pagina(FOGLIO);
	}

	static void secondo(ServerLevel city, long day, double hour) {
		if (city.getGameTime() % 40 >= 20) {
			return;
		}
		for (ServerPlayer p : city.players()) {
			int[] home = RealEstateService.portaInCitta(city.getServer(), p.getUUID());
			if (home == null) {
				continue;
			}
			Stato s = p.getAttachedOrElse(STATO, Stato.BENE);
			if (s.guasta < 0) {
				if (hour > 8 && hour < 20 && s.riparata != day && siGuasta(p.getUUID(), day, s.riparata)) {
					p.setAttached(STATO, new Stato(day, -1, s.riparata));
					PhoneService.addContact(p, NUMERO, "Filo Lento", K + "contatto");
					PhoneService.notify(p, Component.translatable(K + "nome"), "filo_lento", Component.translatable(K + "avviso", codice(p.getUUID(), giusto(p.getUUID()))));
				}
				continue;
			}
			if (s.appuntamento >= 0 && day >= s.appuntamento) {
				viene(city, p, s, day, hour, home);
			}
		}
	}

	/** The technician at the door: from nine to one, whatever they had said. */
	private static void viene(ServerLevel city, ServerPlayer p, Stato s, long day, double hour, int[] home) {
		String key = "tecnico_linea/" + p.getUUID();
		if (hour >= 13) { // they have been, and nobody was in; the third time it turns out it was in the street
			boolean enough = day - s.guasta >= 4;
			p.setAttached(STATO, enough ? new Stato(-1, -1, day) : new Stato(s.guasta, day + 1, s.riparata));
			Custodi.lascia(key);
			TECNICO.remove(p.getUUID());
			Vita.scrive(p, enough ? ChatFormatting.GREEN : ChatFormatting.GOLD, enough ? "linea.in_strada" : "linea.nessuno_in_casa");
			return;
		}
		if (day > s.appuntamento) {
			p.setAttached(STATO, new Stato(s.guasta, day, s.riparata));
			return;
		}
		if (hour < 9 || Math.hypot(p.getX() - home[0], p.getZ() - home[1]) > 22) {
			return;
		}
		CityRepository.Loaded l = CityRepository.ready(home[0], home[1]);
		int[] out = l == null ? null : CityTerrain.doorSide(l.data(), l.index(), home[0], home[1]);
		if (out == null) {
			return;
		}
		boolean first = !TECNICO.containsKey(p.getUUID());
		CittadinoEntity e = Custodi.tiene(city, key, 3_000, r -> Custodi.ADULTI.test(r) && r.identity().age() < 60, out[0], CityTerrain.standY(out[0], out[1]), out[1], it.trapanimafia.armi.Largo.verso(home[0] - out[0], home[1] - out[1]), Abito.MECCANICO, null, null,
				Gesto.LAVORA_AL_BANCO);
		if (e == null) {
			return;
		}
		if (first) {
			TECNICO.put(p.getUUID(), city.getGameTime());
			Vita.scrive(p, ChatFormatting.AQUA, "linea.tecnico");
			Vita.dice(e, "linea.dice.0");
		} else if (city.getGameTime() - TECNICO.get(p.getUUID()) > 20 * 22 && p.distanceTo(e) < 16) {
			Vita.dice(e, "linea.dice." + (1 + p.getRandom().nextInt(3)));
			p.setAttached(STATO, new Stato(-1, -1, day));
			TECNICO.remove(p.getUUID());
			PhoneService.notify(p, Component.translatable(K + "nome"), "filo_lento", Component.translatable(K + "tornata." + p.getRandom().nextInt(3)));
		}
	}
}
