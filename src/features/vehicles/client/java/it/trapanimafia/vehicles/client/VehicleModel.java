package it.trapanimafia.vehicles.client;

import it.trapanimafia.client.mesh.Passata;
import it.trapanimafia.client.mesh.Ruote;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.rendertype.RenderTypes;

import java.util.function.Function;

/**
 * A vehicle whose wheels roll as much as it goes and turn where it steers. Its windows are of glass that lets one see who and what is inside; from a seat, in first person, one sees the dashboard and the pillars, and looks out
 * without the reflections. The one made of free faces is drawn in two goes, the body and then the glass; that of boxes, from afar, all at once.
 */
public final class VehicleModel extends EntityModel<VehicleRenderState> {
	private final ModelPart body;
	private final ModelPart driver, glass, taxiSign, vendor, load, umbrella, school, instructor, trailer, right, left, fork, mate, nurse;
	private static final String[] GOODS = {"carico_uva", "carico_olive", "carico_fieno"};
	private final ModelPart[] goods = new ModelPart[GOODS.length];
	private final Ruote wheels;
	private final Attrezzi tools;
	private final Sportelli.Ossa doors;
	private final Cingoli tracks;
	private final Passata pass;
	private final Passata.Ossa bones;

	public VehicleModel(ModelPart root, Passata pass) {
		super(root, RenderTypes::entityCutout);
		this.pass = pass;
		body = root.getChild("body");
		Function<String, ModelPart> parts = root.createPartLookup();
		driver = parts.apply("driver");
		glass = parts.apply("vetri");
		taxiSign = parts.apply("taxi_sign");
		vendor = parts.apply("venditore");
		load = parts.apply("load");
		umbrella = parts.apply("ombrellone");
		school = parts.apply("scuola");
		instructor = parts.apply("istruttore");
		trailer = parts.apply("rimorchio");
		right = parts.apply("lampo_destro");
		left = parts.apply("lampo_sinistro");
		fork = parts.apply("gira");
		mate = parts.apply("compagno");
		nurse = parts.apply("soccorritore");
		for (int k = 0; k < GOODS.length; k++) {
			goods[k] = parts.apply(GOODS[k]);
		}
		wheels = new Ruote(root);
		tools = new Attrezzi(parts);
		doors = new Sportelli.Ossa(parts);
		tracks = new Cingoli(parts);
		bones = new Passata.Ossa(root);
	}

	public Ruote ruote() {
		return wheels;
	}

	/** Whether some of it is of glass. */
	boolean vetri() {
		return bones.vetri();
	}

	private static void show(ModelPart part, boolean shown) {
		if (part != null) {
			part.visible = shown;
		}
	}

	@Override
	public void setupAnim(VehicleRenderState state) {
		super.setupAnim(state);
		pass.apply(bones);
		show(driver, state.cityDriver && !state.seller && (state.crew == null || state.crew.indexOf('G') >= 0));
		if (state.crew != null) {
			show(mate, state.crew.indexOf('C') >= 0);
			show(nurse, state.crew.indexOf('S') >= 0);
		}
		if (pass != Passata.CORPO) {
			show(glass, !state.occupantView);
		}
		show(taxiSign, state.taxi && !state.school);
		show(school, state.school);
		show(instructor, state.school);
		show(vendor, state.seller && state.cityDriver);
		show(load, state.seller);
		show(umbrella, state.seller && !state.cityDriver);
		// the blue lights: two short flashes on one side, then two on the other
		boolean few = it.trapanimafia.world.client.EffettiClient.pochi();
		show(right, state.siren && it.trapanimafia.core.Effetti.lampo(state.beat, false, few));
		show(left, state.siren && it.trapanimafia.core.Effetti.lampo(state.beat, true, few));
		wheels.gira(state.road, state.steer);
		tools.muove(state.opera);
		doors.muovi(state, !state.occupantView);
		tracks.muovi(state);
		if (state.pitch != 0 || state.roll != 0 || state.lift != 0) { // as it lies on the ground
			body.xRot = -state.pitch;
			body.zRot = state.roll;
			body.y -= state.lift * 16;
		}
		if (fork != null && glass == null) {
			body.zRot = -state.lean; // on two wheels
		}
		if (trailer != null) {
			trailer.yRot = (float) Math.toRadians(state.trailer);
			for (int k = 0; k < goods.length; k++) {
				show(goods[k], state.goods == k + 1);
			}
		}
	}
}
