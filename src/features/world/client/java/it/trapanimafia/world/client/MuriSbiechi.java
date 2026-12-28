package it.trapanimafia.world.client;

import it.trapanimafia.core.TrapaniConfig;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.gen.Linea;
import it.trapanimafia.world.gen.Pieghe;
import it.trapanimafia.world.live.MuriVeri;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.fabricmc.fabric.api.client.model.loading.v1.wrapper.WrapperBlockStateModel;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.MutableQuadView;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.QuadEmitter;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.ShadeMode;
import net.fabricmc.fabric.api.util.TriState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Matrix4f;

import java.util.concurrent.atomic.LongAdder;
import java.util.function.Predicate;

/**
 * Draws the walls that run askew on their true line (phase 32-bis [NC2-12]): the models of the blocks are those of always, only the corners of the cells go where {@link Pieghe} says. The light of a
 * wall that has moved is taken from the air before it and not from the cells of the grid, or the steps that are no longer there would still cast their shade.
 */
public final class MuriSbiechi {
	/** How many blocks have been folded, and in how many nanoseconds: the self-tests of the game read it. */
	public static final LongAdder PIEGATI = new LongAdder(), TEMPO = new LongAdder();

	/** The places whose map was still being read when their walls were drawn: when it comes they are drawn again. */
	private static final java.util.Set<BlockPos> ATTESI = java.util.concurrent.ConcurrentHashMap.newKeySet();

	private MuriSbiechi() {
	}

	private static void aspetta(BlockPos pos) {
		if (Linea.dove() == Linea.Dove.TUTTO && CityRepository.leggendo(pos.getX(), pos.getZ())) {
			ATTESI.add(new BlockPos(pos.getX() >> 9 << 9, 0, pos.getZ() >> 9 << 9));
		}
	}

	private static void arrivati(Minecraft mc) {
		if (!ATTESI.isEmpty() && mc.level != null && mc.level.getGameTime() % 20 == 7 && ATTESI.removeIf(p -> !CityRepository.leggendo(p.getX(), p.getZ()))) {
			mc.levelExtractor.allChanged();
		}
	}

	static void register() {
		ModelLoadingPlugin.register(plugin -> plugin.modifyBlockModelAfterBake().register((model, c) -> Pieghe.puo(c.state()) ? new Piegato(model, Larghi.tocca(c.state())) : model));
		ClientPlayNetworking.registerGlobalReceiver(MuriVeri.Dove.TYPE, (d, context) -> {
			Linea.Dove before = Linea.dove(), slopes = it.trapanimafia.world.Pendio.dove();
			MuriVeri.follow(d);
			if (d.again() || Linea.dove() != before || it.trapanimafia.world.Pendio.dove() != slopes) {
				context.client().levelExtractor.allChanged();
			}
		});
		it.trapanimafia.arredi.client.Spostati.come(MuriSbiechi::sposta);
		Pendii.ruote();
		net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.END_CLIENT_TICK.register(MuriSbiechi::arrivati);
	}

	private static boolean here(ClientLevel level) {
		return level != null && level.dimension() == TrapaniWorld.LEVEL && Linea.dove() != Linea.Dove.NO && !"no".equals(TrapaniConfig.get().graphics.trueWalls);
	}

	/** Where the words of a sign or a statue go with the wall they are on; null when they stay in their cell. */
	private static Matrix4f sposta(net.minecraft.world.level.Level level, BlockPos pos, BlockState state) {
		if (!(level instanceof ClientLevel l) || !here(l)) {
			return null;
		}
		if (state.getBlock() instanceof it.trapanimafia.arredi.PortaleBlock && level.getBlockEntity(pos) instanceof it.trapanimafia.arredi.StatuaEntity portal) { // it stands on the plane of the wedges
			double[] by = Pieghe.portale(level, pos, pos.getX() + portal.dx(), pos.getZ() + portal.dz());
			return by == null ? null : new Matrix4f().translation((float) by[0], 0, (float) by[1]);
		}
		Pieghe.Piega p = Pieghe.di(level, pos.getX(), pos.getY(), pos.getZ(), state);
		if (p == null || p.nascosto()) {
			return null;
		}
		float[] a = p.angoli();
		return new Matrix4f(a[2] - a[0], 0, a[3] - a[1], 0, 0, 1, 0, 0, a[4] - a[0], 0, a[5] - a[1], 0, a[0], 0, a[1], 1);
	}

	/** The model of a block that knows where the walls really pass. */
	private static final class Piegato extends WrapperBlockStateModel {
		private final boolean wide;

		Piegato(BlockStateModel model, boolean wide) {
			super(model);
			this.wide = wide;
		}

		@Override
		public void emitQuads(QuadEmitter out, BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random, Predicate<Direction> culled) {
			boolean here = here(Minecraft.getInstance().level);
			Pieghe.Piega p = here ? Pieghe.di(level, pos.getX(), pos.getY(), pos.getZ(), state) : null;
			if (p == null) {
				if (here && (pos.getX() & 15) == 8 && (pos.getZ() & 15) == 8) {
					aspetta(pos);
				}
				if (!Pendii.disegna((e, as, hidden) -> emetti(wrapped, wide, e, level, pos, as, random, hidden), out, level, pos, state, culled)) {
					emetti(wrapped, wide, out, level, pos, state, random, culled);
				}
				return;
			}
			long t = System.nanoTime();
			if (!p.nascosto()) {
				BlockStateModel model = wrapped;
				BlockState as = state;
				if (p.come() != null) {
					as = p.come();
					model = Minecraft.getInstance().getModelManager().getBlockStateModelSet().get(as) instanceof Piegato other ? other.wrapped : wrapped;
				}
				boolean wall = Pieghe.corpo(state);
				Luce light = wall ? new Luce(level, pos) : null;
				out.pushTransform(q -> piega(q, p, culled, light));
				try {
					emetti(model, wide, out, level, pos, as, random, side -> !p.scoperta(side) && culled.test(side));
				} finally {
					out.popTransform();
				}
			}
			PIEGATI.increment();
			TEMPO.add(System.nanoTime() - t);
		}

		/** The faces of a model, in the wide drawing of their material: the last to be asked for is the first to be done, before any face is moved. */
		private static void emetti(BlockStateModel model, boolean wide, QuadEmitter out, BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random, Predicate<Direction> culled) {
			Larghi.Foglio now = wide ? Larghi.ora() : null;
			if (now == null) {
				model.emitQuads(out, level, pos, state, random, culled);
				return;
			}
			out.pushTransform(q -> Larghi.allarga(q, pos, now));
			try {
				model.emitQuads(out, level, pos, state, random, culled);
			} finally {
				out.popTransform();
			}
		}

		@Override
		public Object createGeometryKey(BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random) {
			return here(Minecraft.getInstance().level) && (Pieghe.di(level, pos.getX(), pos.getY(), pos.getZ(), state) != null || Pendii.tocca(level, pos, state)) || wide ? null : wrapped.createGeometryKey(level, pos, state, random);
		}
	}

	private static boolean piega(MutableQuadView q, Pieghe.Piega p, Predicate<Direction> culled, Luce light) {
		Direction side = q.cullFace();
		if (side != null) {
			if (!p.scoperta(side) && culled.test(side)) {
				return false;
			}
			q.cullFace(null); // the renderer would ask the block beside again, and it is not beside any more
		}
		for (int i = 0; i < 4; i++) {
			float x = q.x(i), z = q.z(i);
			q.pos(i, p.x(x, z), q.y(i), p.z(x, z));
		}
		q.shadeMode(ShadeMode.ENHANCED);
		q.ambientOcclusion(TriState.FALSE);
		if (light != null) {
			light.su(q);
		}
		return true;
	}

	/** The light and the shade of a wall that is not on the grid: four looks into the air before each corner of a face, as the game does on the grid. */
	private static final class Luce {
		private final BlockAndTintGetter level;
		private final BlockPos pos;
		private final BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();

		Luce(BlockAndTintGetter level, BlockPos pos) {
			this.level = level;
			this.pos = pos;
		}

		void su(MutableQuadView q) {
			var n = q.faceNormal();
			float nx = n.x(), ny = n.y(), nz = n.z();
			// two ways along the face: level and up a wall, east and south on a floor
			boolean flat = Math.abs(ny) > 0.7f;
			float ax = flat ? 1 : -nz, az = flat ? 0 : nx, bx = 0, by = flat ? 0 : 1, bz = flat ? 1 : 0;
			for (int i = 0; i < 4; i++) {
				int sky = 0, block = 0;
				float open = 0;
				for (int k = 0; k < 4; k++) {
					float a = (k & 1) == 0 ? -0.45f : 0.45f, b = k < 2 ? -0.45f : 0.45f;
					at.set(pos.getX() + (int) Math.floor(q.x(i) + nx * 0.5f + ax * a + bx * b), pos.getY() + (int) Math.floor(q.y(i) + ny * 0.5f + by * b), pos.getZ() + (int) Math.floor(q.z(i) + nz * 0.5f + az * a + bz * b));
					BlockState s = level.getBlockState(at);
					float bright = s.getShadeBrightness(level, at);
					open += bright;
					if (bright > 0.5f) { // the brightest and not the middle one: the renderer never goes under the light of the cell, and there must be no step from a block to the next
						int l = LightCoordsUtil.getLightCoords(level, at);
						sky = Math.max(sky, LightCoordsUtil.sky(l));
						block = Math.max(block, LightCoordsUtil.block(l));
					}
				}
				q.lightmap(i, LightCoordsUtil.pack(block, sky));
				float shade = open / 4;
				if (shade < 0.999f) {
					q.color(i, net.minecraft.util.ARGB.scaleRGB(q.color(i), shade));
				}
			}
		}
	}
}
