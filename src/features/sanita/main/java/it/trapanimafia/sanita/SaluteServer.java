package it.trapanimafia.sanita;

import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.sanita.ModelloSalute.Causa;
import it.trapanimafia.world.TrapaniWorld;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * The health of the players in the city (phase 27 [OS-1, OS-28]): what a fall, a blow, the smoke leave on them, what the hours do of it, how it slows their steps and what their screen shows; and that nobody dies there: who would, faints,
 * and somebody comes. Server thread.
 */
public final class SaluteServer {
	/** Server -> client: what one has and how one is: 0 on one's feet, 1 fainted, 2 fainted with somebody by, 3 awake on a stretcher; since how many ticks. */
	public record Sintomi(String condizione, boolean curato, int stato, int da) implements CustomPacketPayload {
		public static final Type<Sintomi> TYPE = new Type<>(TrapaniIds.id("sanita_sintomi"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Sintomi> CODEC = StreamCodec.composite(ByteBufCodecs.stringUtf8(48), Sintomi::condizione, ByteBufCodecs.BOOL, Sintomi::curato, ByteBufCodecs.VAR_INT, Sintomi::stato, ByteBufCodecs.VAR_INT, Sintomi::da, Sintomi::new);

		@Override
		public Type<Sintomi> type() {
			return TYPE;
		}
	}

	/** Server -> client: the eyes shut for so many ticks, and what one reads meanwhile. */
	public record Stacco(int ticks, Component titolo, Component sotto) implements CustomPacketPayload {
		public static final Type<Stacco> TYPE = new Type<>(TrapaniIds.id("sanita_stacco"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Stacco> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Stacco::ticks, ComponentSerialization.STREAM_CODEC, Stacco::titolo, ComponentSerialization.STREAM_CODEC, Stacco::sotto, Stacco::new);

		@Override
		public Type<Stacco> type() {
			return TYPE;
		}
	}

	/** Server -> client: the strip of paper with the line of a heart on it, for so many ticks (phase 27 [OS-22]): a line like all of them, of nobody. */
	public record Striscia(int ticks) implements CustomPacketPayload {
		public static final Type<Striscia> TYPE = new Type<>(TrapaniIds.id("sanita_striscia"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Striscia> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Striscia::ticks, Striscia::new);

		@Override
		public Type<Striscia> type() {
			return TYPE;
		}
	}

	private static final Identifier PASSO = TrapaniIds.id("sanita_passo");
	private static AttachmentType<Salute> salute;
	/** What each client has been told last. */
	private static final Map<UUID, Sintomi> DETTO = new HashMap<>();

	private SaluteServer() {
	}

	static void register() {
		salute = AttachmentRegistry.create(TrapaniIds.id("sanita_salute"), b -> b.persistent(Salute.CODEC).copyOnDeath());
		PayloadTypeRegistry.clientboundPlay().register(Sintomi.TYPE, Sintomi.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(Stacco.TYPE, Stacco.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(Striscia.TYPE, Striscia.CODEC);
		ServerLivingEntityEvents.ALLOW_DAMAGE.register((who, source, amount) -> !(who instanceof ServerPlayer p) || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || !Soccorsi.assistito(p));
		ServerLivingEntityEvents.AFTER_DAMAGE.register((who, source, base, taken, blocked) -> {
			if (who instanceof ServerPlayer p && qui(p) && taken > 0 && p.getHealth() > 0) {
				String left = ModelloSalute.daColpo(causa(p, source), taken, false, casco(p));
				if (left != null) {
					if (source.getEntity() instanceof net.minecraft.world.entity.LivingEntity by && by != p) {
						Referti.aggredito(p);
					}
					ammala(p, left);
				}
			}
		});
		ServerLivingEntityEvents.ALLOW_DEATH.register((who, source, amount) -> {
			if (!(who instanceof ServerPlayer p) || !qui(p) || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || !it.trapanimafia.core.TrapaniConfig.get().health.faintInsteadOfDying) {
				return true; // out of the city the game goes as it always has; so does whoever is taken away by a command, or plays where it has been chosen so
			}
			p.setHealth(Svenimento.TENUTO);
			p.clearFire();
			p.setAirSupply(p.getMaxAirSupply());
			Soccorsi.sviene(p, ModelloSalute.daColpo(causa(p, source), amount, true, casco(p)));
			return false;
		});
		ServerPlayerEvents.LEAVE.register(p -> {
			DETTO.remove(p.getUUID());
			Soccorsi.esce(p);
		});
		ServerPlayerEvents.JOIN.register(Soccorsi::entra);
	}

	static void clear() {
		DETTO.clear();
	}

	/** Whether what happens to somebody is of the city: in it, and not in the hands of who builds. */
	static boolean qui(ServerPlayer p) {
		return p.level().dimension() == TrapaniWorld.LEVEL && !p.isCreative() && !p.isSpectator();
	}

	public static Salute di(ServerPlayer p) {
		return salute == null ? Salute.SANA : p.getAttachedOrElse(salute, Salute.SANA);
	}

	public static void metti(ServerPlayer p, Salute s) {
		if (salute != null) {
			p.setAttached(salute, s);
		}
	}

	/** The hour of the world, from the first of all: a thousand ticks each. */
	public static double ora(ServerPlayer p) {
		return p.level().getServer().overworld().getOverworldClockTime() / 1000.0;
	}

	/** Whether one has a helmet on: on two wheels it counts. */
	private static boolean casco(ServerPlayer p) {
		return !p.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.HEAD).isEmpty();
	}

	private static Causa causa(ServerPlayer p, DamageSource s) {
		if (s.is(DamageTypeTags.IS_FALL)) {
			return Causa.CADUTA;
		}
		if (s.is(DamageTypeTags.IS_DROWNING)) {
			return Causa.ACQUA;
		}
		if (s.is(DamageTypeTags.IS_FIRE)) {
			return Causa.FUOCO;
		}
		if (s.is(DamageTypes.STARVE)) {
			return Causa.FAME;
		}
		if (s.is(DamageTypes.FLY_INTO_WALL) || s.is(DamageTypes.CRAMMING) || s.getDirectEntity() instanceof it.trapanimafia.vehicles.VehicleEntity) {
			return Causa.URTO;
		}
		return s.getEntity() != null || s.is(DamageTypeTags.IS_EXPLOSION) || s.is(DamageTypeTags.IS_PROJECTILE) ? Causa.FERITA : Causa.ALTRO;
	}

	/** Something happens to somebody: they are told what they feel; the gravest things put them on the ground. */
	public static void ammala(ServerPlayer p, String id) {
		Condizione c = Condizione.di(id);
		if (c == null || !c.tutti() || !qui(p)) {
			return;
		}
		Salute before = di(p), now = before.ammala(id, ora(p));
		if (now == before) {
			return;
		}
		metti(p, now);
		p.sendSystemMessage(Component.translatable("trapani_mafia.sanita.senti." + id).withStyle(c.livello() <= 2 ? ChatFormatting.RED : ChatFormatting.GOLD));
		if (c.livello() <= 4 && !c.aTerra()) {
			p.sendSystemMessage(Component.translatable("trapani_mafia.sanita.chiama").withStyle(ChatFormatting.GRAY));
		}
		if (c.aTerra()) {
			Soccorsi.sviene(p, id);
		}
		dici(p);
	}

	/** Every second: the hours go by, the steps are slower. */
	static void secondo(ServerLevel city) {
		for (ServerPlayer p : city.players()) {
			Salute s = di(p);
			if (!s.condizione().isEmpty() && !Soccorsi.assistito(p)) {
				Salute next = s.passa(ora(p));
				if (next != s) {
					metti(p, next);
					if (next.condizione().isEmpty()) {
						p.sendSystemMessage(Component.translatable("trapani_mafia.sanita.passato").withStyle(ChatFormatting.GREEN));
					} else {
						p.sendSystemMessage(Component.translatable("trapani_mafia.sanita.senti." + next.condizione()).withStyle(ChatFormatting.RED));
						if (next.cosa().aTerra()) {
							Soccorsi.sviene(p, next.condizione());
						}
					}
				}
			}
			passo(p);
			dici(p);
		}
	}

	private static void passo(ServerPlayer p) {
		AttributeInstance speed = p.getAttribute(Attributes.MOVEMENT_SPEED);
		if (speed == null) {
			return;
		}
		Salute s = di(p);
		double less = qui(p) ? ModelloSalute.passo(s.cosa(), s.curato()) : 0;
		AttributeModifier had = speed.getModifier(PASSO);
		if ((had == null ? 0 : had.amount()) != less) {
			speed.removeModifier(PASSO);
			if (less != 0) {
				speed.addTransientModifier(new AttributeModifier(PASSO, less, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
			}
		}
	}

	/** Tells the client how one is, when it has changed. */
	static void dici(ServerPlayer p) {
		Salute s = di(p);
		int how = Soccorsi.stato(p);
		Sintomi now = new Sintomi(qui(p) || how > 0 ? s.condizione() : "", s.curato(), how, 0), told = DETTO.get(p.getUUID());
		if (told == null ? how > 0 || !now.condizione().isEmpty() : !now.equals(told)) {
			DETTO.put(p.getUUID(), now);
			ServerPlayNetworking.send(p, new Sintomi(now.condizione(), now.curato(), how, Soccorsi.daQuanto(p)));
		}
	}

	/** The eyes shut, and one reads something. */
	public static void stacco(ServerPlayer p, int ticks, Component title, Component under) {
		ServerPlayNetworking.send(p, new Stacco(ticks, title, under));
	}
}
