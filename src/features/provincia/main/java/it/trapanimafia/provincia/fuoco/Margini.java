package it.trapanimafia.provincia.fuoco;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.core.provincia.Comuni.Problema;
import it.trapanimafia.core.provincia.Tempo;
import it.trapanimafia.factions.FactionsFeature;
import it.trapanimafia.factions.Profile;
import it.trapanimafia.provincia.ProvinciaServer;
import it.trapanimafia.provincia.StatoProvincia;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.city.CityEnums;
import it.trapanimafia.world.city.CityEnums.RoadKind;
import it.trapanimafia.world.city.CityFeatures.Road;
import it.trapanimafia.world.city.Polyline2;
import it.trapanimafia.world.gen.Abitato;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.live.SetUps;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * The edges of the roads before the summer (phase 20 [PV-15]): in May and June, where nobody has cleaned, the dry weeds stand along the country roads, the more of them the worse the
 * comune is kept; with bare hands one pulls them up, and every clump less is a little less danger for that comune when the scirocco comes.
 */
public final class Margini {
	private static final String KEY = "trapani_mafia.margini.";
	/** How many blocks from one clump to the next, at most; after how many pulled up one is thanked. */
	private static final double OGNI = 11;
	static final int TANTE = 24;

	private static long day = Long.MIN_VALUE;
	/** The clumps pulled up today, and how many by whom. */
	private static final Set<Long> TOLTE = new HashSet<>();
	private static final Map<UUID, Integer> CONTO = new HashMap<>();

	private Margini() {
	}

	static void register() {
		SetUps.register((SetUps.Around) (day, x0, z0, side) -> {
			if (!stagione(day)) {
				return List.of();
			}
			StatoProvincia s = ProvinciaServer.seen;
			CityRepository.Loaded data = CityRepository.ready(x0 + side / 2, z0 + side / 2);
			return data == null || s == null ? null : ciuffi(s, data, x0, z0, side);
		});
		UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
			if (hand != InteractionHand.MAIN_HAND || !(player instanceof ServerPlayer p) || !(level instanceof ServerLevel city) || city.dimension() != TrapaniWorld.LEVEL) {
				return InteractionResult.PASS;
			}
			BlockState there = city.getBlockState(hit.getBlockPos());
			return there.is(Blocks.DEAD_BUSH) || there.is(Blocks.TALL_DRY_GRASS) ? strappa(city, p, hit.getBlockPos()) : InteractionResult.PASS;
		});
	}

	/** Before the summer: when the ordinances of the mayors ask for it. */
	static boolean stagione(long day) {
		int m = Tempo.mese(day);
		return m == 5 || m == 6;
	}

	/** The clumps along the country roads of a square. */
	public static List<SetUps.SetUp> ciuffi(StatoProvincia s, CityRepository.Loaded data, int x0, int z0, int side) {
		List<SetUps.SetUp> out = new ArrayList<>();
		for (int r : data.index().roads(x0, z0, x0 + side, z0 + side)) {
			Road road = data.data().roads().get(r);
			boolean country = road.kind() == RoadKind.TERTIARY || road.kind() == RoadKind.SECONDARY || road.kind() == RoadKind.UNCLASSIFIED;
			if (!country || road.layer() != 0 || road.hasFlag(CityEnums.FLAG_BRIDGE) || road.hasFlag(CityEnums.FLAG_TUNNEL)) {
				continue;
			}
			Polyline2 l = road.line();
			double half = road.widthDm() / 20.0, left = OGNI / 2;
			for (int i = 0; i + 1 < l.size(); i++) {
				double ax = l.x(i) / 10.0, az = l.z(i) / 10.0, dx = l.x(i + 1) / 10.0 - ax, dz = l.z(i + 1) / 10.0 - az, len = Math.hypot(dx, dz), at = left;
				for (; at < len; at += OGNI) {
					double x = ax + dx * at / len, z = az + dz * at / len;
					int cx = (int) Math.floor(x), cz = (int) Math.floor(z), h = CityHash.at(cx, cz, 0x57E);
					if (cx < x0 || cz < z0 || cx >= x0 + side || cz >= z0 + side || Abitato.of(data.data()).hamlet(cx, cz)) {
						continue;
					}
					Comuni.Profilo c = Comuni.at(cx, cz);
					double kept = c == null ? 100 : s.paesi.get(c.id()).indice(Problema.INCENDI);
					if (h % 100 >= 74 - kept) {
						continue;
					}
					double way = (h >> 8) % 2 == 0 ? 1 : -1, ux = dx / len, uz = dz / len;
					out.add(SetUps.SetUp.loose(SetUps.FAR + "ciuffo/" + cx + "," + cz, cx, cz, 0, 24, () -> {
						Map<BlockPos, BlockState> clump = new LinkedHashMap<>();
						for (int k = 0; k < 4 + (h >> 10) % 4; k++) {
							int q = CityHash.at(cx, cz, 0x580 + k);
							double along = (q % 100 - 50) / 50.0 * 3, across = way * (half + 0.9 + (q >> 8) % 100 / 100.0 * 1.8);
							int px = (int) Math.floor(x + ux * along - uz * across), pz = (int) Math.floor(z + uz * along + ux * across);
							if (!TOLTE.contains(BlockPos.asLong(px, 0, pz))) {
								clump.put(new BlockPos(px, CityTerrain.streetY(px, pz) + 1, pz), ((q >> 16) % 3 == 0 ? Blocks.DEAD_BUSH : Blocks.TALL_DRY_GRASS).defaultBlockState());
							}
						}
						return clump;
					}));
				}
				left = at - len;
			}
		}
		return out;
	}

	private static InteractionResult strappa(ServerLevel city, ServerPlayer p, BlockPos at) {
		long today = CityCalendar.day(city.getOverworldClockTime());
		if (!stagione(today)) {
			return InteractionResult.PASS;
		}
		if (day != today) {
			day = today;
			TOLTE.clear();
			CONTO.clear();
		}
		Comuni.Profilo c = Comuni.at(at.getX(), at.getZ());
		if (c == null) {
			return InteractionResult.PASS;
		}
		TOLTE.add(BlockPos.asLong(at.getX(), 0, at.getZ()));
		BlockState was = city.getBlockState(at);
		city.sendParticles(new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.BLOCK, was), at.getX() + 0.5, at.getY() + 0.4, at.getZ() + 0.5, 8, 0.25, 0.25, 0.25, 0.02);
		city.setBlock(at, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
		city.playSound(null, at, SoundEvents.CROP_BREAK, SoundSource.BLOCKS, 0.7f, 0.9f);
		p.causeFoodExhaustion(0.12f);
		StatoProvincia s = ProvinciaServer.today(city.getServer());
		s.muovi(c.id(), Problema.INCENDI, 0.12);
		int n = CONTO.merge(p.getUUID(), 1, Integer::sum);
		if (n == TANTE) {
			ProvinciaServer.save(city.getServer());
			FactionsFeature.setProfile(p, FactionsFeature.profile(p).withReputation(Profile.CITY, 1));
			p.sendSystemMessage(Component.translatable(KEY + "grazie", c.nome()).withStyle(ChatFormatting.GREEN));
		} else if (n < TANTE) {
			p.sendOverlayMessage(Component.translatable(KEY + "ancora", n, TANTE).withStyle(ChatFormatting.GRAY));
		}
		return InteractionResult.SUCCESS;
	}
}
