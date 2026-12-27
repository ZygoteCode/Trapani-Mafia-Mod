package it.trapanimafia.ombre;

import com.mojang.serialization.Codec;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.ombre.Catalogo.Sostanza;
import it.trapanimafia.ombre.Messaggi.ComeStai;
import it.trapanimafia.ombre.Messaggi.Gira;
import it.trapanimafia.ombre.Messaggi.Quanto;
import it.trapanimafia.ombre.Regole.Cosa;
import it.trapanimafia.ombre.Stato.Fase;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;

/** How each player is, kept with them (phase 30 [DD-3, DD-4]): the hours that go by, how one walks, what the screen is told. Whoever has something to say about it listens here. Server thread. */
public final class Ombre {
	/** Somebody has said yes: whoever keeps count of what follows. */
	interface Ascolta {
		void successo(ServerPlayer p, Sostanza s, Stato before, Stato after);
	}

	static final List<Ascolta> DOPO = new CopyOnWriteArrayList<>();
	private static final Identifier PASSO = TrapaniIds.id("ombre_passo");
	private static AttachmentType<Stato> stato;
	private static AttachmentType<Boolean> avvisato;
	/** What each screen has been told last. */
	private static final Map<UUID, ComeStai> DETTO = new HashMap<>();

	private Ombre() {
	}

	static void register() {
		stato = AttachmentRegistry.create(TrapaniIds.id("ombre_stato"), b -> b.persistent(Stato.CODEC).copyOnDeath());
		avvisato = AttachmentRegistry.create(TrapaniIds.id("ombre_avvisato"), b -> b.persistent(Codec.BOOL).copyOnDeath());
	}

	/** The first time somebody comes into a town where this is told: what is in it, how one does without, where one finds a hand. Once. */
	static void avvisa(ServerPlayer p) {
		if (Regole.permesso(Cosa.STORIE) && !p.getAttachedOrElse(avvisato, false)) {
			p.setAttached(avvisato, true);
			p.sendSystemMessage(Component.translatable("trapani_mafia.ombre.benvenuto").withStyle(ChatFormatting.GRAY));
		}
	}

	static void clear() {
		DETTO.clear();
	}

	static Stato di(ServerPlayer p) {
		return stato == null ? Stato.MAI : p.getAttachedOrElse(stato, Stato.MAI);
	}

	static void salva(ServerPlayer p, Stato s) {
		p.setAttached(stato, s);
	}

	/** The clock of the town. */
	static long ora(ServerPlayer p) {
		return p.level().getServer().overworld().getOverworldClockTime();
	}

	static long giorno(ServerPlayer p) {
		return CityCalendar.day(ora(p));
	}

	/** Whether somebody is not themselves now: at the wheel, at work, before a decision. */
	public static boolean storto(ServerPlayer p) {
		return Regole.permesso(Cosa.USO) && di(p).fase(ora(p)).storto();
	}

	/** Somebody has said yes: the shot, black, and then what comes. @return whether it could be at all */
	static boolean si(ServerPlayer p, Sostanza s) {
		if (s == null || !Regole.permesso(Cosa.USO)) {
			return false;
		}
		int shot = p.getRandom().nextInt(Math.max(1, Ripresa.tutte().size())), ticks = Regole.permesso(Cosa.LUNGA) ? Ripresa.LUNGA : Ripresa.CORTA;
		if (ServerPlayNetworking.canSend(p, Gira.TYPE)) {
			ServerPlayNetworking.send(p, new Gira(shot, ticks));
		}
		Stato before = di(p).passa(ora(p), giorno(p), false), after = before.usa(s, ora(p) + ticks, giorno(p));
		salva(p, after);
		for (Ascolta a : DOPO) {
			a.successo(p, s, before, after);
		}
		return true;
	}

	/** Every second, for each player. {@code cura} whether somebody helps them. */
	static void tick(ServerPlayer p, boolean cura) {
		Stato s = di(p);
		if (s.mai() && s.volonta() == 0) {
			return; // most people, always
		}
		long now = ora(p), day = giorno(p);
		if (Math.abs(now - s.ora()) >= 200 || day != s.giorno()) {
			s = s.passa(now, day, cura);
			salva(p, s);
		}
		boolean on = Regole.permesso(Cosa.USO) && !p.isCreative() && !p.isSpectator();
		Sostanza what = s.sostanza();
		Fase f = on ? s.fase(now) : Fase.NIENTE;
		long gone = now - s.da();
		double up = what == null ? 0 : Effetto.sale(what, gone), down = what == null ? 0 : Effetto.cade(what, gone);
		cammina(p, f == Fase.NIENTE ? 0 : Effetto.passo(what == null ? Catalogo.Famiglia.CALMA : what.famiglia(), up, down, s.bisogno()));
		if (f == Fase.CROLLO) {
			p.causeFoodExhaustion(0.05f);
		}
		dice(p, f == Fase.NIENTE ? ComeStai.BENE : new ComeStai(what == null || f == Fase.ASTINENZA ? 0 : what.famiglia().ordinal() + 1, (int) Math.max(0, gone), what == null ? 1 : what.dura(), what == null ? 1 : what.cade(), (int) s.bisogno()), now);
	}

	private static void cammina(ServerPlayer p, double more) {
		AttributeInstance speed = p.getAttribute(Attributes.MOVEMENT_SPEED);
		if (speed == null) {
			return;
		}
		AttributeModifier old = speed.getModifier(PASSO);
		if (old == null ? Math.abs(more) < 0.01 : Math.abs(old.amount() - more) < 0.015) {
			return;
		}
		speed.removeModifier(PASSO);
		if (Math.abs(more) >= 0.01) {
			speed.addTransientModifier(new AttributeModifier(PASSO, more, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
		}
	}

	/** The screen goes on by itself: it is told again when something else has begun, and now and then. */
	private static void dice(ServerPlayer p, ComeStai now, long tick) {
		ComeStai told = DETTO.getOrDefault(p.getUUID(), ComeStai.BENE);
		boolean same = told.famiglia() == now.famiglia() && told.dura() == now.dura() && told.cade() == now.cade() && now.da() >= told.da() && Math.abs(told.bisogno() - now.bisogno()) < 5;
		if (same && (now.famiglia() == 0 || tick / 20 % 10 != 0) || !ServerPlayNetworking.canSend(p, ComeStai.TYPE)) {
			return;
		}
		DETTO.put(p.getUUID(), now);
		ServerPlayNetworking.send(p, now);
	}

	/** Which level there is here, to one or to all. */
	static void livello(ServerPlayer p) {
		if (ServerPlayNetworking.canSend(p, Quanto.TYPE)) {
			ServerPlayNetworking.send(p, new Quanto(Livello.qui().ordinal()));
		}
	}

	static void livello(MinecraftServer server) {
		server.getPlayerList().getPlayers().forEach(Ombre::livello);
	}
}
