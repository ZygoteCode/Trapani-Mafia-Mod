// Made with Blockbench MCP headless 1.10.1
// Exported for Minecraft version 1.17 or later with Mojang mappings
// Paste this class into your mod and generate all required imports


public class RulloModel<T extends Entity> extends EntityModel<T> {
	// This layer location should be baked with EntityRendererProvider.Context in the entity renderer and passed into this model's constructor
	public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(new ResourceLocation("modid", "rullomodel"), "main");
	private final ModelPart rullo;
	private final ModelPart tamburo_anteriore;
	private final ModelPart tamburo_anteriore_0;
	private final ModelPart tamburo_anteriore_1;
	private final ModelPart tamburo_anteriore_2;
	private final ModelPart tamburo_anteriore_3;
	private final ModelPart tamburo_posteriore;
	private final ModelPart tamburo_posteriore_0;
	private final ModelPart tamburo_posteriore_1;
	private final ModelPart tamburo_posteriore_2;
	private final ModelPart tamburo_posteriore_3;
	private final ModelPart operatore;
	private final ModelPart operatore_braccio_destro;
	private final ModelPart operatore_braccio_sinistro;
	private final ModelPart operatore_coscia_destra;
	private final ModelPart operatore_stinco_destra;
	private final ModelPart operatore_coscia_sinistra;
	private final ModelPart operatore_stinco_sinistra;

	public RulloModel(ModelPart root) {
		this.rullo = root.getChild("rullo");
		this.tamburo_anteriore = this.rullo.getChild("tamburo_anteriore");
		this.tamburo_anteriore_0 = this.tamburo_anteriore.getChild("tamburo_anteriore_0");
		this.tamburo_anteriore_1 = this.tamburo_anteriore.getChild("tamburo_anteriore_1");
		this.tamburo_anteriore_2 = this.tamburo_anteriore.getChild("tamburo_anteriore_2");
		this.tamburo_anteriore_3 = this.tamburo_anteriore.getChild("tamburo_anteriore_3");
		this.tamburo_posteriore = this.rullo.getChild("tamburo_posteriore");
		this.tamburo_posteriore_0 = this.tamburo_posteriore.getChild("tamburo_posteriore_0");
		this.tamburo_posteriore_1 = this.tamburo_posteriore.getChild("tamburo_posteriore_1");
		this.tamburo_posteriore_2 = this.tamburo_posteriore.getChild("tamburo_posteriore_2");
		this.tamburo_posteriore_3 = this.tamburo_posteriore.getChild("tamburo_posteriore_3");
		this.operatore = this.rullo.getChild("operatore");
		this.operatore_braccio_destro = this.operatore.getChild("operatore_braccio_destro");
		this.operatore_braccio_sinistro = this.operatore.getChild("operatore_braccio_sinistro");
		this.operatore_coscia_destra = this.operatore.getChild("operatore_coscia_destra");
		this.operatore_stinco_destra = this.operatore.getChild("operatore_stinco_destra");
		this.operatore_coscia_sinistra = this.operatore.getChild("operatore_coscia_sinistra");
		this.operatore_stinco_sinistra = this.operatore.getChild("operatore_stinco_sinistra");
	}

	public static LayerDefinition createBodyLayer() {
		MeshDefinition meshdefinition = new MeshDefinition();
		PartDefinition partdefinition = meshdefinition.getRoot();

		PartDefinition rullo = partdefinition.addOrReplaceChild("rullo", CubeListBuilder.create().texOffs(0, 23).addBox(11.0F, -17.0F, -16.0F, 1.0F, 10.0F, 4.0F, new CubeDeformation(0.0F))
		.texOffs(10, 23).addBox(-12.0F, -17.0F, -16.0F, 1.0F, 10.0F, 4.0F, new CubeDeformation(0.0F))
		.texOffs(20, 23).addBox(11.0F, -17.0F, 12.0F, 1.0F, 10.0F, 4.0F, new CubeDeformation(0.0F))
		.texOffs(30, 23).addBox(-12.0F, -17.0F, 12.0F, 1.0F, 10.0F, 4.0F, new CubeDeformation(0.0F))
		.texOffs(0, 37).addBox(-12.0F, -17.0F, -15.0F, 24.0F, 4.0F, 30.0F, new CubeDeformation(0.0F))
		.texOffs(54, 0).addBox(-10.0F, -26.0F, -20.0F, 20.0F, 9.0F, 12.0F, new CubeDeformation(0.0F))
		.texOffs(118, 0).addBox(-10.0F, -25.0F, 10.0F, 20.0F, 8.0F, 9.0F, new CubeDeformation(0.0F))
		.texOffs(176, 0).addBox(-11.0F, -18.0F, -8.0F, 22.0F, 1.0F, 18.0F, new CubeDeformation(0.0F))
		.texOffs(40, 23).addBox(-4.0F, -22.0F, 4.0F, 8.0F, 4.0F, 6.0F, new CubeDeformation(0.0F))
		.texOffs(0, 71).addBox(-4.0F, -30.0F, 9.0F, 8.0F, 8.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(68, 23).addBox(-1.0F, -28.0F, -6.0F, 2.0F, 10.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(18, 71).addBox(-3.0F, -29.0F, -7.0F, 6.0F, 1.0F, 5.0F, new CubeDeformation(0.0F))
		.texOffs(108, 37).addBox(9.0F, -44.0F, -8.0F, 2.0F, 26.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(116, 37).addBox(-11.0F, -44.0F, -8.0F, 2.0F, 26.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(124, 37).addBox(9.0F, -44.0F, 9.0F, 2.0F, 26.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(132, 37).addBox(-11.0F, -44.0F, 9.0F, 2.0F, 26.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(140, 37).addBox(-12.0F, -46.0F, -10.0F, 24.0F, 2.0F, 22.0F, new CubeDeformation(0.0F))
		.texOffs(40, 71).addBox(-2.0F, -49.0F, 6.0F, 4.0F, 3.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 24.0F, 0.0F));

		PartDefinition tamburo_anteriore = rullo.addOrReplaceChild("tamburo_anteriore", CubeListBuilder.create(), PartPose.offset(0.0F, -8.0F, -14.0F));

		PartDefinition tamburo_anteriore_0 = tamburo_anteriore.addOrReplaceChild("tamburo_anteriore_0", CubeListBuilder.create().texOffs(0, 0).addBox(-10.0F, -8.0F, -4.0F, 20.0F, 16.0F, 7.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 0.0F, 0.0F));

		PartDefinition tamburo_anteriore_1 = tamburo_anteriore.addOrReplaceChild("tamburo_anteriore_1", CubeListBuilder.create().texOffs(0, 0).addBox(-10.0F, -8.0F, -4.0F, 20.0F, 16.0F, 7.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, -0.7854F, 0.0F, 0.0F));

		PartDefinition tamburo_anteriore_2 = tamburo_anteriore.addOrReplaceChild("tamburo_anteriore_2", CubeListBuilder.create().texOffs(0, 0).addBox(-10.0F, -8.0F, -4.0F, 20.0F, 16.0F, 7.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, -1.5708F, 0.0F, 0.0F));

		PartDefinition tamburo_anteriore_3 = tamburo_anteriore.addOrReplaceChild("tamburo_anteriore_3", CubeListBuilder.create().texOffs(0, 0).addBox(-10.0F, -8.0F, -4.0F, 20.0F, 16.0F, 7.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, -2.3562F, 0.0F, 0.0F));

		PartDefinition tamburo_posteriore = rullo.addOrReplaceChild("tamburo_posteriore", CubeListBuilder.create(), PartPose.offset(0.0F, -8.0F, 14.0F));

		PartDefinition tamburo_posteriore_0 = tamburo_posteriore.addOrReplaceChild("tamburo_posteriore_0", CubeListBuilder.create().texOffs(0, 0).addBox(-10.0F, -8.0F, -4.0F, 20.0F, 16.0F, 7.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 0.0F, 0.0F));

		PartDefinition tamburo_posteriore_1 = tamburo_posteriore.addOrReplaceChild("tamburo_posteriore_1", CubeListBuilder.create().texOffs(0, 0).addBox(-10.0F, -8.0F, -4.0F, 20.0F, 16.0F, 7.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, -0.7854F, 0.0F, 0.0F));

		PartDefinition tamburo_posteriore_2 = tamburo_posteriore.addOrReplaceChild("tamburo_posteriore_2", CubeListBuilder.create().texOffs(0, 0).addBox(-10.0F, -8.0F, -4.0F, 20.0F, 16.0F, 7.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, -1.5708F, 0.0F, 0.0F));

		PartDefinition tamburo_posteriore_3 = tamburo_posteriore.addOrReplaceChild("tamburo_posteriore_3", CubeListBuilder.create().texOffs(0, 0).addBox(-10.0F, -8.0F, -4.0F, 20.0F, 16.0F, 7.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, -2.3562F, 0.0F, 0.0F));

		PartDefinition operatore = rullo.addOrReplaceChild("operatore", CubeListBuilder.create().texOffs(76, 23).addBox(-4.0F, -9.0F, -2.0F, 8.0F, 9.0F, 4.0F, new CubeDeformation(0.0F))
		.texOffs(0, 80).addBox(-4.0F, -17.0F, -4.0F, 8.0F, 8.0F, 8.0F, new CubeDeformation(0.0F))
		.texOffs(100, 23).addBox(-4.0F, -18.0F, -4.0F, 8.0F, 4.0F, 8.0F, new CubeDeformation(0.45F))
		.texOffs(0, 96).addBox(-4.0F, -15.0F, -7.0F, 8.0F, 1.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, -22.0F, 5.0F));

		PartDefinition operatore_braccio_destro = operatore.addOrReplaceChild("operatore_braccio_destro", CubeListBuilder.create().texOffs(132, 23).addBox(-1.5F, -0.5F, -1.5F, 3.0F, 9.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-5.0F, -8.0F, 0.0F, -0.8727F, 0.0F, 0.1222F));

		PartDefinition operatore_braccio_sinistro = operatore.addOrReplaceChild("operatore_braccio_sinistro", CubeListBuilder.create().texOffs(144, 23).addBox(-1.5F, -0.5F, -1.5F, 3.0F, 9.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(5.0F, -8.0F, 0.0F, -0.8727F, 0.0F, -0.1222F));

		PartDefinition operatore_coscia_destra = operatore.addOrReplaceChild("operatore_coscia_destra", CubeListBuilder.create().texOffs(156, 23).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 7.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-2.0F, -1.0F, 0.0F, -0.036F, 0.0F, 0.0F));

		PartDefinition operatore_stinco_destra = operatore.addOrReplaceChild("operatore_stinco_destra", CubeListBuilder.create().texOffs(168, 23).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 8.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-2.0F, 5.9955F, -0.252F, -1.9946F, 0.0F, 0.0F));

		PartDefinition operatore_coscia_sinistra = operatore.addOrReplaceChild("operatore_coscia_sinistra", CubeListBuilder.create().texOffs(180, 23).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 7.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(2.0F, -1.0F, 0.0F, -0.036F, 0.0F, 0.0F));

		PartDefinition operatore_stinco_sinistra = operatore.addOrReplaceChild("operatore_stinco_sinistra", CubeListBuilder.create().texOffs(192, 23).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 8.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(2.0F, 5.9955F, -0.252F, -1.9946F, 0.0F, 0.0F));

		return LayerDefinition.create(meshdefinition, 256, 256);
	}

	@Override
	public void setupAnim(Entity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {

	}

	@Override
	public void renderToBuffer(PoseStack poseStack, VertexConsumer vertexConsumer, int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
		rullo.render(poseStack, vertexConsumer, packedLight, packedOverlay, red, green, blue, alpha);
	}
}