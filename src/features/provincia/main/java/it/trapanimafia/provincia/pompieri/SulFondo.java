package it.trapanimafia.provincia.pompieri;

import it.trapanimafia.provincia.pompieri.Pompieri.Chiamata;
import it.trapanimafia.provincia.pompieri.Pompieri.Stato;
import it.trapanimafia.usi.Usi;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.geo.TrapaniGrid;
import it.trapanimafia.world.live.Pieces;
import it.trapanimafia.world.live.SetUps;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * The divers at work (phase 26 [VF-29]): their float on the water, the thing on the bed; who has done the course puts the bottles on and goes down with them, follows what they see, ties the lifting bag, and up it goes.
 * Without a player they find it themselves. Server thread.
 */
final class SulFondo {
	private static final String K = Pompieri.K + "fondo.";
	/** How long the bottles last, how long one is waited for, in seconds; how long the thing takes to come up, in ticks. */
	private static final int ARIA = 480, ATTESA = 420, SALE = 70;

	private RicercaFondo dove;
	private boolean cercata, trovata, fuori;
	private final Set<UUID> sub = new HashSet<>();
	private int durata;
	private long da;

	private SulFondo() {
	}

	static SulFondo di(Posto p) {
		return p.caso() == Caso.FONDALE ? new SulFondo() : null;
	}

	static void register() {
		Usi.on((p, city, pos, state) -> {
			for (Chiamata c : Pompieri.ATTIVE) {
				if (c.fondo != null && c.fondo.dove != null && Math.hypot(pos.getX() - c.fondo.dove.ox, pos.getZ() - c.fondo.dove.oz) < 3) {
					c.fondo.lega(p, city, c);
					return true;
				}
			}
			return false;
		}, "cassa_fondale", "campana_fondale", "motorino_fondale");
	}

	/** The clock of the crew stands still while a player looks for it. */
	boolean piano(Chiamata c) {
		return c.lavoro.passo() == 1 && dove != null && !fuori && (trovata || !sub.isEmpty() && durata < ATTESA);
	}

	/** The bottles: who has done the course goes down. @return whether they do */
	boolean scende(ServerPlayer p, Chiamata c) {
		if (dove == null || trovata || !Pompieri.volontario(p)) {
			return false;
		}
		p.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, ARIA * 20, 0, true, false, true));
		p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, ARIA * 20, 0, true, false, false));
		p.level().playSound(null, p.blockPosition(), SoundEvents.ARMOR_EQUIP_TURTLE.value(), SoundSource.PLAYERS, 1f, 0.9f);
		if (sub.add(p.getUUID())) {
			c.lavoro.mani.merge(p.getUUID(), 2, Integer::sum);
			p.sendSystemMessage(Component.translatable(K + "bombole", dove.profondo).withStyle(ChatFormatting.GREEN));
			TurnoVolontario.meta(p, dove.x, dove.z, K + "meta");
		}
		return true;
	}

	/** The bag is tied: from now on it goes by itself. */
	private void lega(ServerPlayer p, ServerLevel city, Chiamata c) {
		if (trovata) {
			return;
		}
		if (!sub.contains(p.getUUID())) {
			p.sendOverlayMessage(Component.translatable(K + "non_cosi").withStyle(ChatFormatting.YELLOW));
			return;
		}
		c.lavoro.mani.merge(p.getUUID(), 4, Integer::sum);
		p.sendSystemMessage(Component.translatable(K + "legato." + dove.cosa.id()).withStyle(ChatFormatting.GREEN));
		TurnoVolontario.meta(p, 0, 0, "");
		trova(city);
	}

	private void trova(ServerLevel city) {
		trovata = true;
		da = city.getGameTime();
		int y = letto();
		SetUps.add(new SetUps.SetUp(nome("pallone"), dove.ox, dove.oz, 0, 24, () -> new Pieces().add("pallone_sollevamento", dove.ox, y + 1, dove.oz, 0).blocks()));
		city.playSound(null, new BlockPos(dove.ox, y, dove.oz), SoundEvents.BUBBLE_COLUMN_UPWARDS_INSIDE, SoundSource.BLOCKS, 1.2f, 0.8f);
	}

	private String nome(String what) {
		return "vvf/fondo/" + dove.x + "_" + dove.z + "/" + what;
	}

	/** Where what lies on the bed stands. */
	private int letto() {
		return TrapaniGrid.SEA_SURFACE_Y - dove.profondo + 1;
	}

	private void prepara(Chiamata c) {
		CityRepository.Loaded data = CityRepository.ready(c.posto.x(), c.posto.z());
		if (data == null) {
			return;
		}
		cercata = true;
		dove = RicercaFondo.di(Posto.fondo(data), c.posto.x(), c.posto.z(), Posto.seme(c.posto.x(), c.posto.z()));
	}

	/** Every second. */
	void secondo(ServerLevel city, Chiamata c, long now) {
		if (!cercata) {
			prepara(c);
		}
		if (dove == null) {
			return;
		}
		boolean at = c.stato == Stato.AL_LAVORO, over = c.stato == Stato.VIA || fuori;
		if (!over) {
			int y = letto();
			SetUps.add(new SetUps.SetUp(nome("cosa"), dove.ox, dove.oz, 0, 24, () -> new Pieces().add(dove.cosa.pezzo, dove.ox, y, dove.oz, Math.floorMod(dove.ox, 4)).blocks()));
		}
		if (at && !over) {
			SetUps.add(new SetUps.SetUp(nome("boa"), dove.x, dove.z, 0, 24, () -> new Pieces().add("boa_sub", dove.x, TrapaniGrid.SEA_SURFACE_Y + 1, dove.z, 0).blocks()));
		}
		if (!at || c.lavoro.passo() != 1 || over) {
			return;
		}
		durata++;
		sub.removeIf(u -> !(city.getServer().getPlayerList().getPlayer(u) instanceof ServerPlayer p) || p.level() != city || c.far(p) > 150);
		for (UUID u : sub) {
			guida(city.getServer().getPlayerList().getPlayer(u));
		}
		if (!trovata && (sub.isEmpty() && c.lavoro.delPasso() > 0.8 || durata >= ATTESA)) { // one of theirs has it
			trova(city);
		}
		if (!trovata && now / 20 % 4 == 0) { // a little air comes out of it, now and then
			city.sendParticles(ParticleTypes.BUBBLE, dove.ox + 0.5, letto() + 0.6, dove.oz + 0.5, 5, 0.2, 0.3, 0.2, 0.05);
		}
	}

	/** What one sees, by how near one is. */
	private void guida(ServerPlayer p) {
		if (trovata) {
			return;
		}
		if (!dove.dentro(p.getX(), p.getZ())) {
			p.sendOverlayMessage(Component.translatable(K + "boa", (int) Math.hypot(p.getX() - dove.x, p.getZ() - dove.z), Component.translatable(Pompieri.K + "verso." + Idranti.verso(dove.x - p.getX(), dove.z - p.getZ()))).withStyle(ChatFormatting.AQUA));
			return;
		}
		int near = dove.indizio(p.getX(), p.getZ(), p.isUnderWater());
		p.sendOverlayMessage(Component.translatable(K + (p.isUnderWater() ? "indizio." + near : "indizio.sopra")).withStyle(near >= 3 ? ChatFormatting.GOLD : near >= 1 ? ChatFormatting.YELLOW : ChatFormatting.AQUA));
	}

	/** Every tick: up it comes, with the bag full. */
	void tick(ServerLevel city, Chiamata c, long now) {
		if (!trovata || fuori) {
			return;
		}
		long t = now - da;
		double y = letto() + 0.8 + (dove.profondo + 0.4) * Math.max(0, t - 20) / (double) (SALE - 20);
		if (t % 2 == 0) {
			city.sendParticles(ParticleTypes.BUBBLE, dove.ox + 0.5, Math.min(y, TrapaniGrid.SEA_SURFACE_Y + 0.7), dove.oz + 0.5, 8, 0.4, 0.3, 0.4, 0.02);
		}
		if (t == 20) {
			SetUps.toglie(nome("cosa"));
			SetUps.toglie(nome("pallone"));
		}
		if (t >= SALE) {
			fuori = true;
			city.sendParticles(ParticleTypes.SPLASH, dove.ox + 0.5, TrapaniGrid.SEA_SURFACE_Y + 1, dove.oz + 0.5, 60, 0.8, 0.2, 0.8, 0.2);
			city.playSound(null, new BlockPos(dove.ox, TrapaniGrid.SEA_SURFACE_Y, dove.oz), SoundEvents.PLAYER_SPLASH, SoundSource.BLOCKS, 1.2f, 0.8f);
			SetUps.toglie(nome("boa"));
			for (ServerPlayer p : city.players()) {
				if (c.far(p) < 70) {
					p.sendSystemMessage(Component.translatable(K + "su." + dove.cosa.id()).withStyle(ChatFormatting.GOLD));
				}
			}
			if (c.lavoro.passo() == 1) {
				c.lavoro.avanza(999);
			}
		}
	}

	void chiude() {
		if (dove != null) {
			for (String what : new String[] {"cosa", "boa", "pallone"}) {
				SetUps.toglie(nome(what));
			}
		}
	}

	/** Where the bed is, for the tests: as the generator makes it. */
	static int fondo(CityRepository.Loaded data, int x, int z) {
		return CityTerrain.fondale(data.data(), x, z, -60);
	}
}
