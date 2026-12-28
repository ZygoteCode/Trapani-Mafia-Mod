package it.trapanimafia.vehicles.client;

import com.mojang.blaze3d.vertex.PoseStack;
import it.trapanimafia.client.mesh.Assetto;
import it.trapanimafia.client.mesh.MeshParts;
import it.trapanimafia.client.mesh.Mezzo;
import it.trapanimafia.client.mesh.Passata;
import it.trapanimafia.client.mesh.Rullata;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.vehicles.VehicleEntity;
import it.trapanimafia.vehicles.VehicleType;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;

/**
 * Draws a vehicle with the texture of its colour, its lamps lit in the evening: near, the body made of free faces (tools/gen_mezzi.py) and then its glass; beyond {@link Mezzo#LONTANO} blocks, or when that is not there, the model of
 * boxes (tools/gen_veicoli.py).
 */
public final class VehicleRenderer extends LivingEntityRenderer<VehicleEntity, VehicleRenderState, VehicleModel> {
	/** From how far the number of a bus is worth writing, in blocks. */
	private static final double READABLE = 72;
	/** From how far one sees that a vehicle leans with the street. */
	private static final double INCLINATI = 112;
	/** One of the two models, with its sheets. */
	record Aspetto(VehicleModel body, VehicleModel glass, Identifier[] skins, Identifier lamps, Identifier indicators) {
		static Aspetto di(VehicleType kind, ModelPart root, boolean mesh) {
			String sheet = "textures/entity/veicolo/" + kind.id() + (mesh ? "_mesh_" : "_");
			Identifier[] skins = new Identifier[VehicleType.COLORS];
			for (int i = 0; i < skins.length; i++) {
				skins[i] = TrapaniIds.id(sheet + i + ".png");
			}
			VehicleModel body = new VehicleModel(root, mesh ? Passata.CORPO : Passata.TUTTO);
			return new Aspetto(body, mesh && body.vetri() ? new VehicleModel(root, Passata.VETRI) : null, skins, TrapaniIds.id(sheet + "luci.png"), TrapaniIds.id(sheet + "frecce.png"));
		}

		Identifier skin(VehicleRenderState state) {
			return skins[Math.floorMod(state.color, skins.length)];
		}
	}

	private final Aspetto near, far;
	private final net.minecraft.client.gui.Font font;

	public VehicleRenderer(EntityRendererProvider.Context context, VehicleType kind) {
		this(context, kind, MeshParts.carica(context.getResourceManager(), TrapaniIds.id(kind.id())));
	}

	/** @param mesh the body made of free faces; null when it is not there or cannot be read */
	private VehicleRenderer(EntityRendererProvider.Context context, VehicleType kind, ModelPart mesh) {
		this(context, kind, mesh == null ? null : Aspetto.di(kind, mesh, true), mesh != null && kind.soloFacce() ? null : Aspetto.di(kind, context.bakeLayer(VehicleModels.layer(kind)), false));
	}

	private VehicleRenderer(EntityRendererProvider.Context context, VehicleType kind, Aspetto mesh, Aspetto boxes) {
		super(context, (mesh != null ? mesh : boxes).body(), kind.width() * 0.55f);
		near = mesh != null ? mesh : boxes;
		far = boxes != null ? boxes : mesh;
		addLayer(new VetriLayer(this));
		addLayer(new FariLayer(this));
		addLayer(new FrecceLayer(this));
		font = context.getFont();
		if (kind.bus()) {
			addLayer(new InsegnaLinea(this, font, kind));
		}
		if (kind == VehicleType.UTILITARIA) {
			addLayer(new NumeroDiGara(this, font));
		}
		SulManubrio.prese(kind, mesh == null ? null : MeshParts.prese(context.getResourceManager(), TrapaniIds.id(kind.id())));
	}

	Aspetto aspetto(VehicleRenderState state) {
		return state.far ? far : near;
	}

	@Override
	public void submit(VehicleRenderState state, PoseStack pose, SubmitNodeCollector nodes, CameraRenderState camera) {
		model = aspetto(state).body(); // what is submitted keeps the model it was given
		super.submit(state, pose, nodes, camera);
	}

	@Override
	public VehicleRenderState createRenderState() {
		return new VehicleRenderState();
	}

	@Override
	public void extractRenderState(VehicleEntity entity, VehicleRenderState state, float partialTick) {
		super.extractRenderState(entity, state, partialTick);
		state.color = entity.color();
		state.seller = entity.isSeller();
		// the vendor who has got off is not at the wheel
		state.cityDriver = entity.isTraffic() && (!state.seller || !entity.getPassengers().isEmpty());
		state.taxi = entity.isTaxi() || entity.isDuty() && entity.kind() == it.trapanimafia.vehicles.VehicleType.UTILITARIA;
		state.school = entity.isSchool();
		double hour = CityCalendar.hour(entity.level().getOverworldClockTime());
		state.lights = (entity.isTraffic() || !entity.getPassengers().isEmpty()) && (hour < 6.8 || hour >= 18.2 || entity.level().isRaining());
		state.hazard = entity.brokenDown() || entity.isIncident() || entity.risponde();
		state.blink = (entity.tickCount + partialTick) % 20 < 10;
		if (entity.kind() == VehicleType.TRATTORE) {
			state.trailer = Math.clamp(net.minecraft.util.Mth.wrapDegrees(entity.trailerYaw(partialTick) - entity.getViewYRot(partialTick)), -62, 62);
			double month = it.trapanimafia.world.Colture.month();
			state.goods = month >= 8.6 && month < 10.2 ? 1 : month >= 10.4 && month < 12.4 ? 2 : month >= 5.4 && month < 7.6 ? 3 : 0;
		}
		state.far = state.distanceToCameraSq > Mezzo.LONTANO * Mezzo.LONTANO;
		Rullata going = Rullata.di(entity, near.body().ruote().passo());
		state.road = going.strada(partialTick);
		state.steer = going.sterzata(partialTick);
		state.lean = going.piega(partialTick);
		state.turned = going.voltata(partialTick);
		boolean tracks = entity.kind().corazzato(), two = entity.kind() == VehicleType.MOTORINO || entity.kind().pedals();
		state.lies = state.distanceToCameraSq > INCLINATI * INCLINATI ? null
				: Assetto.di(entity, tracks ? 2.1 : Math.max(0.45, near.body().ruote().passo() / 2), two ? 0 : tracks ? 1.1 : entity.kind().width() * 0.4).ora(partialTick);
		if (entity.kind().torretta()) {
			Cingoli.Moto aims = Cingoli.Moto.di(entity);
			state.turret = aims.giro(partialTick);
			state.gun = aims.alza(partialTick);
			state.shot = entity.colpoDa(partialTick);
		}
		Sportelli doors = Sportelli.di(entity);
		state.leftDoor = doors.quanto(true, partialTick);
		state.rightDoor = doors.quanto(false, partialTick);
		state.siren = entity.siren() > 0;
		state.crew = entity.kind().sanitario() ? entity.sign() : null;
		state.beat = entity.tickCount + partialTick;
		state.opera = entity.kind().emergenza() ? entity.opera().posa(entity.level().getGameTime() + partialTick) : it.trapanimafia.vehicles.Opera.Posa.FERMA;
		state.words = null;
		state.number = entity.kind() == VehicleType.UTILITARIA && !entity.sign().isEmpty() ? net.minecraft.network.chat.Component.literal(" " + entity.sign() + " ").getVisualOrderText() : null;
		if (entity.kind().bus() && !entity.sign().isEmpty() && state.distanceToCameraSq < READABLE * READABLE) {
			if (!(entity.drawn instanceof InsegnaLinea.Words ready) || !ready.sign().equals(entity.sign())) {
				entity.drawn = InsegnaLinea.words(font, entity.sign(), entity.kind());
			}
			state.words = (InsegnaLinea.Words) entity.drawn;
		}
		net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
		state.occupantView = mc.player != null && entity.hasPassenger(mc.player) && mc.options.getCameraType().isFirstPerson();
	}

	/** As it lies on the ground: the nose up where the street climbs (phase 32-bis [NC2-14]), and all that is drawn on it with it. */
	@Override
	protected void setupRotations(VehicleRenderState state, PoseStack pose, float turn, float scale) {
		super.setupRotations(state, pose, turn, scale);
		Assetto.inclina(pose, state.lies);
	}

	@Override
	public Identifier getTextureLocation(VehicleRenderState state) {
		return aspetto(state).skin(state);
	}

	@Override
	protected boolean shouldShowName(VehicleEntity entity, double distanceToCameraSq) {
		return false;
	}

	/** Vehicles are longer than their (square) hitbox: cull with a box as long as the model. */
	@Override
	protected net.minecraft.world.phys.AABB getBoundingBoxForCulling(VehicleEntity entity, float partialTick) {
		// a ladder that is up is seen from farther than the truck it is on
		boolean up = Attrezzi.lontano(entity.kind()) && entity.opera() != it.trapanimafia.vehicles.Opera.FERMA;
		double reach = up ? 17 : entity.kind().lungo();
		return super.getBoundingBoxForCulling(entity, partialTick).inflate(reach, up ? 18 : 0.5, reach);
	}
}
