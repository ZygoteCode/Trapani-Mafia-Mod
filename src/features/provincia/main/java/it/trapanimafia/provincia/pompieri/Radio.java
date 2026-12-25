package it.trapanimafia.provincia.pompieri;

import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.economy.Money;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.compra.Pagina;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/**
 * The radio of the operations room with players in the streets (phase 26 [VF-49]): one of them sits at the desk, the others are out with the pumpers; when a call comes, who is at the radio sees where it is, how far each
 * crew is, and says who goes. Who does not answer in time is not waited for: the crew that was nearest to it goes by itself, as when nobody is at the desk. Server thread, but for the page and the choice.
 */
final class Radio {
	/** A crew of players: who drives, their name, the station, where they are, whether they are free. */
	record Squadra(UUID guida, String nome, String sede, double x, double z, boolean libera) {
		double km(Posto at) {
			return Math.hypot(at.x() - x, at.z() - z) / 1_000;
		}
	}

	private static final String K = Pompieri.K + "radio.";
	/** How many ticks an answer is waited for; how far from the desk one may go; what each call is worth, in cents. */
	static final int ASPETTA = 600;
	private static final double BANCO = 9;
	private static final long PAGA = 350;

	private static UUID operatore;
	private static BlockPos banco;
	/** The call that waits for an answer, the crew it was found for, until when; how many have been given out. */
	private static Posto attesa;
	private static UUID chiede;
	private static long scade;
	private static int date;

	private Radio() {
	}

	static void clear() {
		operatore = chiede = null;
		attesa = null;
		banco = null;
		date = 0;
	}

	static void register() {
		Pagine.register("vvf_radio", new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				return p.level() instanceof ServerLevel city && p.getUUID().equals(operatore) ? Radio.pagina(TurnoVolontario.squadre(city), attesa, attesa == null ? 0 : (int) Math.max(0, (scade - city.getGameTime()) / 20), date) : null;
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				if (p.level() instanceof ServerLevel city && p.getUUID().equals(operatore)) {
					if (action.equals("lascia")) {
						lascia(p);
					} else if (action.startsWith("manda:") && attesa != null) {
						String who = action.substring(6);
						TurnoVolontario.squadre(city).stream().filter(s -> s.guida.toString().equals(who)).findFirst().ifPresent(s -> manda(city, p, s));
					}
				}
			}
		});
	}

	/** The first by distance among those that are free; null when none is. Pure. */
	static Squadra vicina(List<Squadra> all, Posto at) {
		return all.stream().filter(Squadra::libera).min(Comparator.comparingDouble(s -> s.km(at))).orElse(null);
	}

	/** Pure. */
	static Pagina pagina(List<Squadra> all, Posto call, int seconds, int given) {
		Pagina.Penna w = new Pagina.Penna().titolo(Component.translatable(K + "titolo"));
		if (call == null) {
			w.testo(Component.translatable(K + "silenzio"));
		} else {
			Comuni.Profilo town = Comuni.at(call.x(), call.z());
			w.avviso(Component.translatable(K + "chiamata", Component.translatable(Pompieri.K + "caso." + call.caso().id()))).testo(Component.translatable(K + "dove", call.via().isEmpty() ? Component.translatable(K + "senza_nome") : Component.literal(call.via()), town == null ? "" : town.nome()));
			w.piccolo(Component.translatable(K + "secondi", seconds));
		}
		w.riga();
		for (Squadra s : all.stream().sorted(Comparator.comparingDouble((Squadra s) -> call == null ? 0 : s.km(call))).toList()) {
			Component name = Component.translatable(K + "squadra", s.nome, Component.translatable(Pompieri.K + "sede.titolo." + (s.sede.startsWith("presidio") ? "presidio" : s.sede), Comuni.of(Sedi.di(s.sede) == null ? "trapani" : Sedi.di(s.sede).comune()).nome()));
			Component far = call == null ? Component.translatable(K + (s.libera ? "libera" : "occupata")) : Component.translatable(K + "km", (int) s.km(call), (int) (s.km(call) * 10) % 10);
			w.dato(name, far, s.libera ? 0x5C8A4A : 0xB3402A);
			if (call != null && s.libera) {
				w.tasto(Component.translatable(K + "tasto.manda", s.nome), "vvf_radio:manda:" + s.guida);
			}
		}
		if (all.isEmpty()) {
			w.piccolo(Component.translatable(K + "nessuna"));
		}
		if (given > 0) {
			w.piccolo(Component.translatable(K + (given == 1 ? "data" : "date"), given));
		}
		return w.riga().tasto(Component.translatable(K + "tasto.lascia"), "vvf_radio:lascia").pagina("vvf_radio");
	}

	/** Whether one could sit at the radio now: there are crews of players out, and nobody is there. */
	static boolean libera(ServerPlayer p, ServerLevel city) {
		return !TurnoVolontario.inTurno(p) && (operatore == null || operatore.equals(p.getUUID())) && TurnoVolontario.squadre(city).stream().anyMatch(s -> !s.guida.equals(p.getUUID()));
	}

	static void prende(ServerPlayer p) {
		operatore = p.getUUID();
		banco = p.blockPosition();
		date = 0;
		p.sendSystemMessage(Component.translatable(K + "msg.preso").withStyle(ChatFormatting.GREEN));
		Pagine.mostra(p, "vvf_radio:");
	}

	private static void lascia(ServerPlayer p) {
		operatore = null;
		if (p != null) {
			p.sendSystemMessage(Component.translatable(K + "msg.lasciato", date, Money.format(date * PAGA)).withStyle(ChatFormatting.GRAY));
			if (date > 0) {
				EconomyService.earn(p, date * PAGA, true, "trapani_mafia.ledger.vigile_volontario", "Vigili del fuoco");
			}
		}
		date = 0;
	}

	/** Who is at the radio, when they are there. */
	private static ServerPlayer chi(ServerLevel city) {
		ServerPlayer p = operatore == null ? null : city.getServer().getPlayerList().getPlayer(operatore);
		if (operatore != null && (p == null || p.level() != city || banco == null || p.blockPosition().distSqr(banco) > BANCO * BANCO)) {
			lascia(p);
			return null;
		}
		return p;
	}

	/** A call has been found for a crew: who is at the radio is asked. @return whether somebody is */
	static boolean offre(ServerLevel city, Posto at, UUID driver) {
		ServerPlayer p = chi(city);
		if (p == null || attesa != null) {
			return false;
		}
		attesa = at;
		chiede = driver;
		scade = city.getGameTime() + ASPETTA;
		city.playSound(null, p.blockPosition(), it.trapanimafia.vehicles.VehiclesFeature.GONG_CASERMA, net.minecraft.sounds.SoundSource.NEUTRAL, 0.5f, 1.2f);
		Pagine.mostra(p, "vvf_radio:");
		return true;
	}

	private static void manda(ServerLevel city, ServerPlayer p, Squadra s) {
		Posto at = attesa;
		Squadra near = vicina(TurnoVolontario.squadre(city), at);
		if (!TurnoVolontario.manda(city, s.guida, at, p.getGameProfile().name())) {
			return;
		}
		attesa = null;
		date++;
		p.sendSystemMessage(Component.translatable(K + (near != null && near.guida.equals(s.guida) ? "msg.bene" : "msg.lontana"), s.nome).withStyle(near != null && near.guida.equals(s.guida) ? ChatFormatting.GREEN : ChatFormatting.YELLOW));
	}

	/** Every second: who does not answer is not waited for. */
	static void tick(ServerLevel city) {
		ServerPlayer p = chi(city);
		if (attesa != null && (p == null || city.getGameTime() >= scade)) {
			Posto at = attesa;
			attesa = null;
			if (!TurnoVolontario.manda(city, chiede, at, "")) {
				Squadra other = vicina(TurnoVolontario.squadre(city), at);
				if (other != null) {
					TurnoVolontario.manda(city, other.guida, at, "");
				}
			}
			if (p != null) {
				p.sendOverlayMessage(Component.translatable(K + "msg.tardi").withStyle(ChatFormatting.YELLOW));
			}
		}
	}
}
