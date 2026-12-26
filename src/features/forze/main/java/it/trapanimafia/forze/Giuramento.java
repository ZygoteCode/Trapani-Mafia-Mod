package it.trapanimafia.forze;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.factions.FactionsFeature;
import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Abito;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.sanita.Custodi;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.city.ZoneMilitari;
import it.trapanimafia.world.city.ZoneMilitari.Zona;
import it.trapanimafia.world.live.Pieces;
import it.trapanimafia.world.live.SetUps;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The day of the oath (phase 28 [FA-15]): the last of the course, at eleven, in the yard of the regiment. Fourteen others in three rows, an empty place, twenty chairs with the families; whoever plays says the formula, which is that of the
 * law, everybody shouts it, the families clap, and one's mother comes with something to say. Server thread; where each stands is pure.
 */
final class Giuramento {
	private static final String K = "trapani_mafia.forze.concorsi.giuramento.";
	static final double ORA = 11, DALLE = 10.2, FINO = 12.3;
	/** How many pieces the formula is said in; how many others swear, how many chairs there are. */
	static final int PEZZI = 3, RECLUTE = 14, SEDIE = 20;
	/** The empty place, and that of who commands: {u, v}. */
	static final int[] MIO = {-6, 22}, COMANDA = {-3, 27};
	/** The ticks of what happens, from when one is at one's place. */
	private static final int PAROLE = 110, FORMULA = 260, TROPPO = 1_400, APPLAUSI = 34, MUSICA = 110, MADRE = 130, FINE = 560;

	private static final class Stato {
		long posto = Long.MIN_VALUE, detto = Long.MIN_VALUE;
		int pezzi;
	}

	private static final Map<UUID, Stato> STATI = new HashMap<>();
	/** Until when somebody is about to swear in the yard: those who serve there make room. */
	private static long finoA = Long.MIN_VALUE;

	private Giuramento() {
	}

	static void clear() {
		STATI.clear();
		finoA = Long.MIN_VALUE;
	}

	static void register() {
		Pagine.register("giuramento", new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				Stato s = STATI.get(p.getUUID());
				return s == null || s.pezzi >= PEZZI ? Pagina.VUOTA : PaginaConcorsi.formula(s.pezzi);
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				Stato s = STATI.get(p.getUUID());
				if (s != null && action.equals(String.valueOf(s.pezzi)) && s.pezzi < PEZZI) {
					s.pezzi++;
					if (s.pezzi >= PEZZI) {
						s.detto = p.level().getGameTime();
						Pagine.chiudi(p);
						p.closeContainer();
					}
				}
			}
		});
	}

	/** Where the k-th of the others stands: {u, v}: three rows of five, one place empty. */
	static int[] recluta(int k) {
		int n = k >= 12 ? k + 1 : k; // the empty one is in the middle of the first row
		return new int[] {-10 + n % 5 * 2, 18 + n / 5 * 2};
	}

	/** The k-th chair: four files of five, on the right of the ground. */
	static int[] sedia(int k) {
		return new int[] {6 + k / 5 * 2, 15 + k % 5 * 2};
	}

	/** Whether the ground is taken for it now. */
	static boolean inCorso(ServerLevel city) {
		return city.getGameTime() < finoA;
	}

	/** Every tick, for who has only the oath left. */
	static void tick(ServerLevel city, long now) {
		if (now % 2 != 0) {
			return;
		}
		long clock = city.getServer().overworld().getOverworldClockTime(), day = CityCalendar.day(clock);
		double hour = CityCalendar.hour(clock);
		Zona z = ZoneMilitari.di(CasermeAperte.ZONA);
		double y = z == null ? 0 : CityTerrain.standY(z.varco()[0], z.varco()[1]);
		for (ServerPlayer p : city.players()) {
			Ferma f = Ferme.di(p);
			Stato s = STATI.get(p.getUUID());
			boolean sworn = s != null && s.detto != Long.MIN_VALUE;
			if (!f.giuramento() && !sworn || !sworn && (day < f.dal() || !Orario.feriale(day) || hour < DALLE || hour >= FINO)) {
				if (s != null) {
					STATI.remove(p.getUUID());
				}
				continue;
			}
			double px = z.x(MIO[0], MIO[1]) + 0.5, pz = z.z(MIO[0], MIO[1]) + 0.5, off = Math.hypot(p.getX() - px, p.getZ() - pz);
			if (off > 70) {
				continue;
			}
			finoA = now + 60;
			if (s == null) {
				STATI.put(p.getUUID(), s = new Stato());
				p.sendSystemMessage(Component.translatable(K + "arrivo").withStyle(ChatFormatting.GOLD));
				cose(z, (int) y).forEach(SetUps::add);
			}
			if (now % 20 == 0) {
				gente(city, z, y, s, now);
			}
			if (s.detto == Long.MIN_VALUE) {
				prima(city, p, s, z, y, off, hour, now);
			} else {
				dopo(city, p, s, z, y, now, day);
			}
		}
	}

	/** Until the formula is said. */
	private static void prima(ServerLevel city, ServerPlayer p, Stato s, Zona z, double y, double off, double hour, long now) {
		if (off > 1.6) {
			if (s.posto != Long.MIN_VALUE && now - s.posto < FORMULA) {
				s.posto = Long.MIN_VALUE;
			}
			if (s.posto == Long.MIN_VALUE && now % 10 == 0) {
				double x = z.x(MIO[0], MIO[1]) + 0.5, zz = z.z(MIO[0], MIO[1]) + 0.5;
				for (int k = 0; k < 4; k++) {
					city.sendParticles(p, ParticleTypes.HAPPY_VILLAGER, true, false, x, y + 0.3 + k * 0.5, zz, 1, 0.1, 0.05, 0.1, 0);
				}
				if (now % 40 == 0) {
					p.sendOverlayMessage(Component.translatable(K + "posto"));
				}
			}
			return;
		}
		if (hour < ORA - 0.12) {
			if (now % 40 == 0) {
				p.sendOverlayMessage(Component.translatable(K + "presto", CityCalendar.clock(ORA)));
			}
			return;
		}
		if (s.posto == Long.MIN_VALUE) {
			s.posto = now;
			suona(city, ForzeSuoni.di(Orario.Squillo.ADUNATA), z, y, 0, 27, 3f);
			p.sendOverlayMessage(Component.translatable(K + "attenti").withStyle(ChatFormatting.WHITE));
		}
		long gone = now - s.posto;
		if (gone == PAROLE) {
			UUID who = Custodi.chi("giuramento/comandante/0");
			CittadinoEntity boss = who == null ? null : ResidentsFeature.director().entityOf(who);
			if (boss != null) {
				Spoken.key(K + "comandante").aloud(boss, 130);
			}
		}
		if (gone >= FORMULA && (gone - FORMULA) % 300 == 0) {
			Pagine.mostra(p, "giuramento:");
		}
		if (gone > TROPPO) {
			s.posto = Long.MIN_VALUE;
			s.pezzi = 0;
		}
	}

	/** The shout, the clapping, the music, one's mother. */
	private static void dopo(ServerLevel city, ServerPlayer p, Stato s, Zona z, double y, long now, long day) {
		long gone = now - s.detto;
		if (gone <= 1) {
			s.detto = now - 2; // the ticks are even
			suona(city, ForzeSuoni.GIURO, z, y, MIO[0], 21, 3f);
			for (int k = 0; k < RECLUTE; k += 3) {
				UUID who = Custodi.chi("giuramento/recluta/" + k);
				CittadinoEntity e = who == null ? null : ResidentsFeature.director().entityOf(who);
				if (e != null) {
					Spoken.key(K + "giuro").aloud(e, 50);
				}
			}
			Ferma then = Ferme.di(p).giura(day);
			Ferme.salva(p, then);
			p.sendSystemMessage(Component.translatable(K + "fatto").withStyle(ChatFormatting.GOLD));
		} else if (gone == APPLAUSI) {
			suona(city, ForzeSuoni.APPLAUSI, z, y, 9, 19, 2.6f);
		} else if (gone == MUSICA) {
			suona(city, ForzeSuoni.SALUTO, z, y, -14, 28, 2.4f);
			InPiazza.da(p, new ItemStack(BuiltInRegistries.ITEM.getValue(TrapaniIds.id("cartolina_giuramento"))));
		} else if (gone > MADRE && gone < FINE && gone % 20 == 0) {
			List<UUID> family = FactionsFeature.profile(p).family();
			for (int k = 0; k < Math.min(2, family.size()); k++) {
				Resident r = ResidentsFeature.resident(family.get(k));
				if (r != null && r.alive) {
					CittadinoEntity e = Custodi.tieni(city, "giuramento/casa/" + k, r, z.x(MIO[0] + 1 + k, MIO[1] + 1), y, z.z(MIO[0] + 1 + k, MIO[1] + 1), z.way(3), null, null, null, null);
					if (e != null) {
						e.face(p, 40);
						if (k == 0 && gone < MADRE + 60) {
							e.gesture(Gesto.PIZZICA_GUANCIA);
							Spoken.key(K + "madre").aloud(e, 120);
						}
					}
				}
			}
		} else if (gone >= FINE) {
			STATI.remove(p.getUUID());
			finoA = now;
		}
	}

	private static void suona(ServerLevel city, SoundEvent what, Zona z, double y, int u, int v, float loud) {
		city.playSound(null, z.x(u, v) + 0.5, y + 1.6, z.z(u, v) + 0.5, what, SoundSource.RECORDS, loud, 1f);
	}

	/** The chairs, and the lectern of who commands. */
	static List<SetUps.SetUp> cose(Zona z, int y) {
		List<SetUps.SetUp> out = new ArrayList<>();
		for (int k = 0; k < SEDIE; k++) {
			int[] at = sedia(k);
			int x = z.x(at[0], at[1]), zz = z.z(at[0], at[1]);
			out.add(new SetUps.SetUp("giuramento/sedia/" + k, x, zz, DALLE, FINO + 0.2, () -> new Pieces().add("sedia_moderna", x, y, zz, z.way(3)).blocks()));
		}
		int lx = z.x(COMANDA[0], COMANDA[1] - 1), lz = z.z(COMANDA[0], COMANDA[1] - 1);
		out.add(new SetUps.SetUp("giuramento/leggio", lx, lz, DALLE, FINO + 0.2, () -> new Pieces().add("leggio_cerimonia", lx, y, lz, z.way(2)).blocks()));
		return out;
	}

	private static void gente(ServerLevel city, Zona z, double y, Stato s, long now) {
		boolean stand = s.posto != Long.MIN_VALUE, claps = s.detto != Long.MIN_VALUE && now - s.detto < 300;
		for (int k = 0; k < RECLUTE; k++) {
			int[] at = recluta(k);
			Custodi.tiene(city, "giuramento/recluta/" + k, 9_000, r -> r.faction.isEmpty() && !r.profession().lawEnforcement() && r.identity().age() >= 18 && r.identity().age() <= 25, z.x(at[0], at[1]), y, z.z(at[0], at[1]), z.way(0), Abito.MIMETICA, Accessorio.FEZ_BERSAGLIERE, null,
					Gesto.SULL_ATTENTI);
		}
		for (int k = 0; k < SEDIE; k++) {
			int[] at = sedia(k);
			boolean child = k % 6 == 4;
			Custodi.tiene(city, "giuramento/famiglia/" + k, 6_000, r -> child ? r.identity().age() >= 5 && r.identity().age() <= 12 : r.faction.isEmpty() && !r.profession().lawEnforcement() && r.identity().age() >= 40 && r.identity().age() <= 80, z.x(at[0], at[1]), y, z.z(at[0], at[1]), z.way(3), null, null,
					null, claps ? Gesto.APPLAUDE : null);
		}
		List<Resident> all = Organico.di(z);
		int x = z.x(COMANDA[0], COMANDA[1]), zz = z.z(COMANDA[0], COMANDA[1]);
		if (!all.isEmpty()) {
			Custodi.tieni(city, "giuramento/comandante/0", all.getFirst(), x, y, zz, z.way(2), Abito.BERSAGLIERE, Accessorio.CAPPELLO_PIUMATO, null, stand && !claps ? Gesto.SULL_ATTENTI : claps ? Gesto.APPLAUDE : null);
		}
	}
}
