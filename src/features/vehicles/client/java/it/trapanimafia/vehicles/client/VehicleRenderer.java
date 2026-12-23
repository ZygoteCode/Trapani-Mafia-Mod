package it.trapanimafia.vehicles.client;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.vehicles.VehicleEntity;
import it.trapanimafia.vehicles.VehicleType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.resources.Identifier;

/** Draws a vehicle with the texture of its colour (tools/gen_veicoli.py), its lamps lit in the evening. */
public final class VehicleRenderer extends LivingEntityRenderer<VehicleEntity, VehicleRenderState, VehicleModel> {
	/** From how far the number of a bus is worth writing, in blocks. */
	private static final double READABLE = 72;
	private final Identifier[] textures = new Identifier[VehicleType.COLORS];
	private final net.minecraft.client.gui.Font font;

	public VehicleRenderer(EntityRendererProvider.Context context, VehicleType kind) {
		this(context, kind, it.trapanimafia.client.mesh.MeshParts.carica(context.getResourceManager(), TrapaniIds.id(kind.id())));
	}

	/** @param mesh the body made of free faces (tools/gen_mezzi.py), with sheets of its own; null for the one made of boxes */
	private VehicleRenderer(EntityRendererProvider.Context context, VehicleType kind, net.minecraft.client.model.geom.ModelPart mesh) {
		super(context, new VehicleModel(mesh != null ? mesh : context.bakeLayer(VehicleModels.layer(kind)), VehicleModels.wheels(kind)), kind.width() * 0.55f);
		String sheet = "textures/entity/veicolo/" + kind.id() + (mesh != null ? "_mesh_" : "_");
		for (int i = 0; i < textures.length; i++) {
			textures[i] = TrapaniIds.id(sheet + i + ".png");
		}
		addLayer(new FariLayer(this, TrapaniIds.id(sheet + "luci.png")));
		addLayer(new FrecceLayer(this, TrapaniIds.id(sheet + "frecce.png")));
		font = context.getFont();
		if (kind.bus()) {
			addLayer(new InsegnaLinea(this, font, kind));
		}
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
		state.hazard = entity.brokenDown() || entity.isIncident();
		state.blink = (entity.tickCount + partialTick) % 20 < 10;
		if (entity.kind() == VehicleType.TRATTORE) {
			state.trailer = Math.clamp(net.minecraft.util.Mth.wrapDegrees(entity.trailerYaw(partialTick) - entity.getViewYRot(partialTick)), -62, 62);
			double month = it.trapanimafia.world.Colture.month();
			state.goods = month >= 8.6 && month < 10.2 ? 1 : month >= 10.4 && month < 12.4 ? 2 : month >= 5.4 && month < 7.6 ? 3 : 0;
		}
		state.siren = entity.siren() > 0;
		state.beat = entity.tickCount + partialTick;
		state.words = null;
		if (entity.kind().bus() && !entity.sign().isEmpty() && state.distanceToCameraSq < READABLE * READABLE) {
			if (!(entity.drawn instanceof InsegnaLinea.Words ready) || !ready.sign().equals(entity.sign())) {
				entity.drawn = InsegnaLinea.words(font, entity.sign(), entity.kind());
			}
			state.words = (InsegnaLinea.Words) entity.drawn;
		}
		net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
		state.occupantView = mc.player != null && entity.hasPassenger(mc.player) && mc.options.getCameraType().isFirstPerson();
	}

	@Override
	public Identifier getTextureLocation(VehicleRenderState state) {
		return textures[Math.floorMod(state.color, textures.length)];
	}

	@Override
	protected boolean shouldShowName(VehicleEntity entity, double distanceToCameraSq) {
		return false;
	}

	/** Vehicles are longer than their (square) hitbox: cull with a box as long as the model. */
	@Override
	protected net.minecraft.world.phys.AABB getBoundingBoxForCulling(VehicleEntity entity, float partialTick) {
		double reach = entity.kind() == VehicleType.AUTOBUS ? 5.0 : entity.kind() == VehicleType.CORRIERA ? 5.4 : entity.kind() == VehicleType.MINIBUS ? 3.0 : entity.kind() == VehicleType.TRATTORE ? 4.8 : entity.kind() == VehicleType.AUTOPOMPA ? 3.2 : 2.0;
		return super.getBoundingBoxForCulling(entity, partialTick).inflate(reach, 0.5, reach);
	}
}
