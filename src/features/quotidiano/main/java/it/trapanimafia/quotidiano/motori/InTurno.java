package it.trapanimafia.quotidiano.motori;

import com.mojang.serialization.Codec;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.economy.Money;
import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.quotidiano.Corpo;
import it.trapanimafia.quotidiano.QuotidianoSuoni;
import it.trapanimafia.quotidiano.Vita;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.vehicles.Carburante;
import it.trapanimafia.vehicles.VehicleEntity;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * A morning at the pump (phase 32 [NC3-124]): on Saturday whoever works there looks for a hand. Six customers with what they drive, each with a sum in mind; who stops the pump at the right cent is given a tip, who runs over makes up the
 * difference out of their own pay; a clean windscreen is a euro more. The pay is that of a contract for the day. Server thread.
 */
public final class InTurno implements DialogueOptions.Provider {
	/** How many come; what one is paid for each, in cents; how far from the sum is still right; the tips. */
	public static final int CLIENTI = 6, GIUSTO = 35;
	public static final long PAGA = 400, VETRO = 100;
	/** On which day of the week, between which hours it may begin. */
	public static final int SABATO = 5;
	static final double DA = 7.5, A = 11.5;
	private static final double LONTANO = 26;
	private static final AttachmentType<Long> ULTIMO = AttachmentRegistry.create(TrapaniIds.id("turno_pompa"), b -> b.persistent(Codec.LONG).copyOnDeath());

	/** Somebody's morning. */
	private static final class Mattina {
		final long stazione, giorno;
		final List<BlockPos> pompe;
		final double x, z;
		int n, serviti, contenti, lontano;
		long mance, tolti;
		Cliente c;
		Rifornimento r;
		boolean vetro, chiesto;
		int pausa = 60, saluta;

		Mattina(Benzinaio b, long day) {
			stazione = b.poi.osmRef();
			pompe = b.pompe();
			giorno = day;
			x = pompe.getFirst().getX() + 0.5;
			z = pompe.getFirst().getZ() + 0.5;
		}
	}

	private static final Map<UUID, Mattina> ORA = new HashMap<>();

	private InTurno() {
	}

	static void register() {
		ULTIMO.identifier();
		DialogueOptions.register(new InTurno());
		net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> { // whoever leaves in the middle has what they have earned so far
			Mattina m = ORA.get(handler.player.getUUID());
			if (m != null) {
				chiude(handler.player.getUUID(), handler.player, m);
			}
		});
		UseEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
			if (hand == InteractionHand.MAIN_HAND && player instanceof ServerPlayer p && entity instanceof VehicleEntity v && ORA.get(p.getUUID()) instanceof Mattina m && m.c != null && m.c.v == v) {
				if (p.isShiftKeyDown()) {
					pulisce(p, m);
				} else {
					tocca(p, false);
				}
				return InteractionResult.SUCCESS;
			}
			return InteractionResult.PASS;
		});
	}

	static void clear() {
		ORA.clear();
	}

	/** Whether a player is working at a station, in the place of who is always there. */
	static boolean alPosto(long station) {
		return ORA.values().stream().anyMatch(m -> m.stazione == station);
	}

	/** What a sum that has run is worth against the one that was asked for: {tip, what the pay loses}, in cents. Pure. */
	public static long[] conto(long asked, long run) {
		long off = run - asked;
		return new long[] {Math.abs(off) <= GIUSTO ? off == 0 ? 100 : 50 : 0, Math.max(0, off - GIUSTO)};
	}

	// ------------------------------------------------------------------ it is offered

	private static Benzinaio qui(CittadinoEntity npc) {
		return Benzinaio.di(npc);
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		Benzinaio b = qui(npc);
		if (b != null && !b.occupato() && !ORA.containsKey(p.getUUID())) {
			out.add(new DialogueOptions.Option("turno_pompa", Component.translatable(AllaPompa.K + "turno.chiedi"), 40));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		if (!id.equals("turno_pompa")) {
			return null;
		}
		Benzinaio b = qui(npc);
		long day = Vita.giorno(p);
		double hour = Vita.ora(p);
		String no = b == null || b.occupato() ? "adesso_no" : CityCalendar.weekday(day) != SABATO || hour < DA || hour > A ? "sabato" : p.getAttachedOrElse(ULTIMO, -1L) == day ? "gia" : b.pompe().stream().allMatch(at -> Cliente.viene((ServerLevel) p.level(), at, day, 0, "prova") == null)
				? "strada" : null;
		if (no != null) {
			return new DialogueOptions.Reply(Spoken.key(AllaPompa.K + "turno.no." + no), true);
		}
		p.setAttached(ULTIMO, day);
		ORA.put(p.getUUID(), new Mattina(b, day));
		Vita.scrive(p, ChatFormatting.AQUA, "pompa.turno.comincia", CLIENTI, Money.format(PAGA * CLIENTI));
		Vita.scrive(p, ChatFormatting.GRAY, "pompa.turno.come", GIUSTO);
		return new DialogueOptions.Reply(Spoken.key(AllaPompa.K + "turno.si"), true);
	}

	// ------------------------------------------------------------------ the work

	/** A click on a pump, or on the vehicle of the customer. @return whether the player is at work here */
	static boolean tocca(ServerPlayer p, boolean pump) {
		Mattina m = ORA.get(p.getUUID());
		if (m == null) {
			return false;
		}
		if (m.c == null || m.c.fa != Cliente.Fa.ASPETTA || m.r == null) {
			Vita.sotto(p, ChatFormatting.GRAY, "pompa.turno.nessuno");
			return true;
		}
		if (m.r.passo() == Rifornimento.Passo.FATTO) {
			return true;
		}
		String no = m.r.tocca(pump);
		if (no != null) {
			Vita.sotto(p, ChatFormatting.GOLD, "pompa.no." + no);
			return true;
		}
		ServerLevel city = (ServerLevel) p.level();
		Corpo.fa(p, pump ? Gesto.PORGE : Gesto.EROGA);
		Corpo.presta(p, m.r.passo() == Rifornimento.Passo.INFILA ? Accessorio.EROGATORE_CARBURANTE.id() : null);
		if (m.r.passo() != Rifornimento.Passo.EROGA) {
			city.playSound(null, pump ? m.c.pompa : m.c.v.blockPosition(), pump ? QuotidianoSuoni.AGGANCIO : QuotidianoSuoni.TAPPO, SoundSource.PLAYERS, 0.8f, 1);
		} else if (!m.r.scorre()) {
			city.playSound(null, m.c.v.blockPosition(), QuotidianoSuoni.SCATTO_EROGATORE, SoundSource.PLAYERS, 0.8f, 1.1f);
		}
		mostra(p, m);
		if (m.r.passo() == Rifornimento.Passo.FATTO) {
			fatto(p, m);
		}
		return true;
	}

	private static void mostra(ServerPlayer p, Mattina m) {
		AllaPompa.mostra(m.c.v, new AllaPompa.Tubo(m.c.pompa, m.r.passo() == Rifornimento.Passo.EROGA ? AllaPompa.DENTRO : m.r.passo() == Rifornimento.Passo.INFILA ? p.getId() : AllaPompa.APPESA, m.r.senzaTappo(), (float) m.r.litri(), (int) m.r.costo()));
		Vita.sotto(p, Math.abs(m.r.costo() - m.c.chiede) <= GIUSTO ? ChatFormatting.GREEN : m.r.costo() > m.c.chiede ? ChatFormatting.RED : ChatFormatting.YELLOW, "pompa.turno.conto", Money.format(m.r.costo()), Money.format(m.c.chiede));
	}

	private static void pulisce(ServerPlayer p, Mattina m) {
		if (m.vetro || m.c.fa != Cliente.Fa.ASPETTA || m.c.tipo.width() < 1.2f) {
			return;
		}
		m.vetro = true;
		m.mance += VETRO;
		Corpo.presta(p, Accessorio.TERGIVETRO.id());
		Corpo.fa(p, Gesto.PULISCE_VETRO);
		Vita.scrive(p, ChatFormatting.GREEN, "pompa.turno.vetro", Money.format(VETRO));
		m.saluta = Math.max(m.saluta, 40);
	}

	private static void fatto(ServerPlayer p, Mattina m) {
		long[] c = conto(m.c.chiede, m.r.costo());
		m.serviti++;
		m.mance += c[0];
		m.tolti += c[1];
		m.saluta = Math.max(m.saluta, 50);
		if (c[0] > 0) {
			m.contenti++;
			m.c.dice("pompa.turno.dice.bravo." + p.getRandom().nextInt(3));
			Vita.scrive(p, ChatFormatting.GREEN, "pompa.turno.mancia", Money.format(c[0]));
		} else if (c[1] > 0) {
			m.c.dice("pompa.turno.dice.troppo." + p.getRandom().nextInt(2));
			Vita.scrive(p, ChatFormatting.RED, "pompa.turno.troppo", Money.format(c[1]));
		} else {
			m.c.dice("pompa.turno.dice.poco." + p.getRandom().nextInt(2));
			Vita.scrive(p, ChatFormatting.GOLD, "pompa.turno.poco", Money.format(m.c.chiede - m.r.costo()));
		}
	}

	static void tick(ServerLevel city) {
		for (Map.Entry<UUID, Mattina> e : Map.copyOf(ORA).entrySet()) {
			Mattina m = e.getValue();
			ServerPlayer p = city.getServer().getPlayerList().getPlayer(e.getKey());
			if (p == null || p.level() != city || !p.isAlive()) {
				chiude(e.getKey(), p, m);
				continue;
			}
			m.lontano = Math.hypot(p.getX() - m.x, p.getZ() - m.z) > LONTANO ? m.lontano + 1 : 0;
			if (m.lontano == 40) {
				Vita.sotto(p, ChatFormatting.GOLD, "pompa.turno.torna");
			} else if (m.lontano > 300) {
				chiude(e.getKey(), p, m);
				continue;
			}
			passo(city, p, m);
			if (m.n >= CLIENTI && m.c == null) {
				chiude(e.getKey(), p, m);
			}
		}
	}

	private static void passo(ServerLevel city, ServerPlayer p, Mattina m) {
		if (m.c == null) {
			if (m.n < CLIENTI && --m.pausa <= 0) {
				m.c = Cliente.viene(city, m.pompe.get(m.n % m.pompe.size()), m.giorno, m.n, "cliente_turno/" + m.stazione);
				if (m.c == null) {
					m.c = Cliente.viene(city, m.pompe.getFirst(), m.giorno, m.n, "cliente_turno/" + m.stazione);
				}
				m.n++;
				m.r = null;
				m.vetro = false;
				m.chiesto = false;
				m.pausa = 50;
			}
			return;
		}
		m.c.tick(city);
		if (m.c.fa == Cliente.Fa.VIA) {
			m.c = null;
			return;
		}
		if (m.c.fa != Cliente.Fa.ASPETTA) {
			return;
		}
		if (m.r == null) {
			m.r = new Rifornimento(m.c.posto, Carburante.price(m.giorno) + Carburante.SERVITO, m.c.chiede, true);
		}
		if (!m.chiesto && m.c.aspetta > 10) {
			m.chiesto = true;
			m.c.dice("pompa.cliente." + Math.floorMod(m.c.numero, 6), Money.format(m.c.chiede));
			Vita.scrive(p, ChatFormatting.YELLOW, "pompa.turno.chiede", m.n, CLIENTI, Money.format(m.c.chiede));
		}
		if (m.r.scorre()) {
			boolean full = m.r.tick();
			if (city.getGameTime() % 8 == 0) {
				city.playSound(null, m.c.pompa, QuotidianoSuoni.EROGA, SoundSource.BLOCKS, 0.5f, 1);
			}
			if (city.getGameTime() % 2 == 0 || full) {
				mostra(p, m);
			}
		}
		if (m.r.passo() == Rifornimento.Passo.FATTO) {
			if (--m.saluta <= 0) {
				Corpo.presta(p, null);
				AllaPompa.toglie(m.c.v);
				m.c.parte();
			}
		} else if (m.c.aspetta > 20 * 90) { // nobody waits for ever
			m.c.dice("pompa.turno.dice.stufo");
			AllaPompa.toglie(m.c.v);
			Corpo.presta(p, null);
			m.c.parte();
		} else if (m.saluta > 0) {
			m.saluta--;
			if (m.saluta == 0 && m.r.passo() != Rifornimento.Passo.INFILA) {
				Corpo.presta(p, null);
			}
		}
	}

	private static void chiude(UUID who, ServerPlayer p, Mattina m) {
		ORA.remove(who);
		if (m.c != null) {
			if (m.c.v != null) {
				AllaPompa.toglie(m.c.v);
			}
			m.c.via();
		}
		if (p == null) {
			return;
		}
		Corpo.libera(p);
		int done = m.serviti; // not who came, nor who got tired of waiting
		long pay = Math.max(0, PAGA * done - m.tolti) + m.mance;
		if (done > 0 && pay > 0) {
			EconomyService.earn(p, pay, false, "trapani_mafia.ledger.turno_pompa", "trapani_mafia.controparte.distributore");
		}
		Vita.scrive(p, ChatFormatting.GREEN, m.contenti == CLIENTI ? "pompa.turno.fine_perfetta" : "pompa.turno.fine", done, m.contenti, Money.format(pay), Money.format(m.mance), Money.format(m.tolti));
	}
}
