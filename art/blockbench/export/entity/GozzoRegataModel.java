// Made with Blockbench MCP headless 1.10.1
// Exported for Minecraft version 1.17 or later with Mojang mappings
// Paste this class into your mod and generate all required imports


public class GozzoRegataModel<T extends Entity> extends EntityModel<T> {
	// This layer location should be baked with EntityRendererProvider.Context in the entity renderer and passed into this model's constructor
	public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(new ResourceLocation("modid", "gozzoregatamodel"), "main");
	private final ModelPart scafo;
	private final ModelPart prua_dx;
	private final ModelPart poppa_dx;
	private final ModelPart prua_sx;
	private final ModelPart poppa_sx;
	private final ModelPart busto_0;
	private final ModelPart testa_0;
	private final ModelPart braccia_0;
	private final ModelPart remo_0;
	private final ModelPart busto_1;
	private final ModelPart testa_1;
	private final ModelPart braccia_1;
	private final ModelPart remo_1;
	private final ModelPart busto_2;
	private final ModelPart testa_2;
	private final ModelPart braccia_2;
	private final ModelPart remo_2;
	private final ModelPart busto_3;
	private final ModelPart testa_3;
	private final ModelPart braccia_3;
	private final ModelPart remo_3;
	private final ModelPart timoniere;
	private final ModelPart testa_t;
	private final ModelPart braccio_t;
	private final ModelPart timone;

	public GozzoRegataModel(ModelPart root) {
		this.scafo = root.getChild("scafo");
		this.prua_dx = this.scafo.getChild("prua_dx");
		this.poppa_dx = this.scafo.getChild("poppa_dx");
		this.prua_sx = this.scafo.getChild("prua_sx");
		this.poppa_sx = this.scafo.getChild("poppa_sx");
		this.busto_0 = this.scafo.getChild("busto_0");
		this.testa_0 = this.busto_0.getChild("testa_0");
		this.braccia_0 = this.busto_0.getChild("braccia_0");
		this.remo_0 = this.scafo.getChild("remo_0");
		this.busto_1 = this.scafo.getChild("busto_1");
		this.testa_1 = this.busto_1.getChild("testa_1");
		this.braccia_1 = this.busto_1.getChild("braccia_1");
		this.remo_1 = this.scafo.getChild("remo_1");
		this.busto_2 = this.scafo.getChild("busto_2");
		this.testa_2 = this.busto_2.getChild("testa_2");
		this.braccia_2 = this.busto_2.getChild("braccia_2");
		this.remo_2 = this.scafo.getChild("remo_2");
		this.busto_3 = this.scafo.getChild("busto_3");
		this.testa_3 = this.busto_3.getChild("testa_3");
		this.braccia_3 = this.busto_3.getChild("braccia_3");
		this.remo_3 = this.scafo.getChild("remo_3");
		this.timoniere = this.scafo.getChild("timoniere");
		this.testa_t = this.timoniere.getChild("testa_t");
		this.braccio_t = this.timoniere.getChild("braccio_t");
		this.timone = this.scafo.getChild("timone");
	}

	public static LayerDefinition createBodyLayer() {
		MeshDefinition meshdefinition = new MeshDefinition();
		PartDefinition partdefinition = meshdefinition.getRoot();

		PartDefinition scafo = partdefinition.addOrReplaceChild("scafo", CubeListBuilder.create().texOffs(0, 0).addBox(-14.0F, -13.0F, -30.0F, 1.0F, 13.0F, 30.0F, new CubeDeformation(0.0F))
		.texOffs(0, 0).addBox(13.0F, -13.0F, -30.0F, 1.0F, 13.0F, 30.0F, new CubeDeformation(0.0F))
		.texOffs(0, 0).addBox(-14.0F, -13.0F, 0.0F, 1.0F, 13.0F, 30.0F, new CubeDeformation(0.0F))
		.texOffs(0, 0).addBox(13.0F, -13.0F, 0.0F, 1.0F, 13.0F, 30.0F, new CubeDeformation(0.0F))
		.texOffs(0, 43).addBox(-1.0F, 0.0F, -47.0F, 2.0F, 1.0F, 47.0F, new CubeDeformation(0.0F))
		.texOffs(0, 43).addBox(-1.0F, 0.0F, 0.0F, 2.0F, 1.0F, 47.0F, new CubeDeformation(0.0F))
		.texOffs(0, 91).addBox(-1.0F, -19.0F, -50.5F, 2.0F, 19.0F, 3.0F, new CubeDeformation(0.0F))
		.texOffs(0, 91).addBox(-1.0F, -17.0F, 47.5F, 2.0F, 17.0F, 3.0F, new CubeDeformation(0.0F))
		.texOffs(106, 0).addBox(-13.0F, -1.0F, -30.0F, 26.0F, 1.0F, 30.0F, new CubeDeformation(0.0F))
		.texOffs(106, 0).addBox(-13.0F, -1.0F, 0.0F, 26.0F, 1.0F, 30.0F, new CubeDeformation(0.0F))
		.texOffs(0, 113).addBox(-9.0F, -1.0F, -40.0F, 18.0F, 1.0F, 10.0F, new CubeDeformation(0.0F))
		.texOffs(0, 113).addBox(-9.0F, -1.0F, 30.0F, 18.0F, 1.0F, 10.0F, new CubeDeformation(0.0F))
		.texOffs(0, 124).addBox(-11.0F, -2.0F, -28.0F, 22.0F, 1.0F, 28.0F, new CubeDeformation(0.0F))
		.texOffs(0, 124).addBox(-11.0F, -2.0F, 0.0F, 22.0F, 1.0F, 28.0F, new CubeDeformation(0.0F))
		.texOffs(56, 113).addBox(-5.0F, -12.0F, -44.0F, 10.0F, 1.0F, 9.0F, new CubeDeformation(0.0F))
		.texOffs(56, 113).addBox(-5.0F, -12.0F, 41.0F, 10.0F, 1.0F, 5.0F, new CubeDeformation(0.0F))
		.texOffs(0, 153).addBox(-13.0F, -9.0F, -28.0F, 26.0F, 1.0F, 4.0F, new CubeDeformation(0.0F))
		.texOffs(0, 153).addBox(-13.0F, -9.0F, -12.0F, 26.0F, 1.0F, 4.0F, new CubeDeformation(0.0F))
		.texOffs(0, 153).addBox(-13.0F, -9.0F, 4.0F, 26.0F, 1.0F, 4.0F, new CubeDeformation(0.0F))
		.texOffs(0, 153).addBox(-13.0F, -9.0F, 20.0F, 26.0F, 1.0F, 4.0F, new CubeDeformation(0.0F))
		.texOffs(0, 153).addBox(-9.0F, -9.0F, 35.0F, 18.0F, 1.0F, 4.0F, new CubeDeformation(0.0F))
		.texOffs(94, 113).addBox(-3.5F, -12.0F, -24.5F, 7.0F, 3.0F, 8.0F, new CubeDeformation(0.0F))
		.texOffs(124, 113).addBox(-3.0F, -10.0F, -17.0F, 6.0F, 8.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(94, 113).addBox(-3.5F, -12.0F, -8.5F, 7.0F, 3.0F, 8.0F, new CubeDeformation(0.0F))
		.texOffs(160, 113).addBox(-3.0F, -10.0F, -1.0F, 6.0F, 8.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(94, 113).addBox(-3.5F, -12.0F, 7.5F, 7.0F, 3.0F, 8.0F, new CubeDeformation(0.0F))
		.texOffs(196, 113).addBox(-3.0F, -10.0F, 15.0F, 6.0F, 8.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(94, 113).addBox(-3.5F, -12.0F, 23.5F, 7.0F, 3.0F, 8.0F, new CubeDeformation(0.0F))
		.texOffs(232, 113).addBox(-3.0F, -10.0F, 31.0F, 6.0F, 8.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(94, 113).addBox(-3.5F, -12.0F, 27.5F, 7.0F, 3.0F, 8.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 24.0F, 0.0F));

		PartDefinition prua_dx = scafo.addOrReplaceChild("prua_dx", CubeListBuilder.create().texOffs(62, 0).addBox(-0.5F, -13.0F, -21.0F, 1.0F, 13.0F, 21.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-13.5F, 0.0F, -30.0F, 0.0F, -0.5685F, 0.0F));

		PartDefinition poppa_dx = scafo.addOrReplaceChild("poppa_dx", CubeListBuilder.create().texOffs(62, 0).addBox(-0.5F, -13.0F, 0.0F, 1.0F, 13.0F, 21.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-13.5F, 0.0F, 30.0F, 0.0F, 0.5685F, 0.0F));

		PartDefinition prua_sx = scafo.addOrReplaceChild("prua_sx", CubeListBuilder.create().texOffs(62, 0).addBox(-0.5F, -13.0F, -21.0F, 1.0F, 13.0F, 21.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(13.5F, 0.0F, -30.0F, 0.0F, 0.5685F, 0.0F));

		PartDefinition poppa_sx = scafo.addOrReplaceChild("poppa_sx", CubeListBuilder.create().texOffs(62, 0).addBox(-0.5F, -13.0F, 0.0F, 1.0F, 13.0F, 21.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(13.5F, 0.0F, 30.0F, 0.0F, -0.5685F, 0.0F));

		PartDefinition busto_0 = scafo.addOrReplaceChild("busto_0", CubeListBuilder.create().texOffs(0, 158).addBox(-3.5F, -10.0F, -2.0F, 7.0F, 10.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, -9.5F, -26.0F));

		PartDefinition testa_0 = busto_0.addOrReplaceChild("testa_0", CubeListBuilder.create().texOffs(22, 158).addBox(-3.0F, -6.0F, -3.0F, 6.0F, 6.0F, 6.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, -10.0F, 0.0F));

		PartDefinition braccia_0 = busto_0.addOrReplaceChild("braccia_0", CubeListBuilder.create().texOffs(140, 113).addBox(-5.5F, -0.5F, -1.0F, 2.0F, 3.0F, 8.0F, new CubeDeformation(0.0F))
		.texOffs(140, 113).addBox(3.5F, -0.5F, -1.0F, 2.0F, 3.0F, 8.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, -8.5F, 0.0F));

		PartDefinition remo_0 = scafo.addOrReplaceChild("remo_0", CubeListBuilder.create().texOffs(0, 172).addBox(-30.0F, -0.5F, -0.5F, 51.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(60, 153).addBox(-30.0F, -1.5F, -0.5F, 12.0F, 3.0F, 1.0F, new CubeDeformation(-0.2F))
		.texOffs(104, 172).addBox(16.0F, -0.5F, -0.5F, 5.0F, 1.0F, 1.0F, new CubeDeformation(0.2F)), PartPose.offset(-13.5F, -13.5F, -20.0F));

		PartDefinition busto_1 = scafo.addOrReplaceChild("busto_1", CubeListBuilder.create().texOffs(0, 158).addBox(-3.5F, -10.0F, -2.0F, 7.0F, 10.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, -9.5F, -10.0F));

		PartDefinition testa_1 = busto_1.addOrReplaceChild("testa_1", CubeListBuilder.create().texOffs(46, 158).addBox(-3.0F, -6.0F, -3.0F, 6.0F, 6.0F, 6.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, -10.0F, 0.0F));

		PartDefinition braccia_1 = busto_1.addOrReplaceChild("braccia_1", CubeListBuilder.create().texOffs(176, 113).addBox(-5.5F, -0.5F, -1.0F, 2.0F, 3.0F, 8.0F, new CubeDeformation(0.0F))
		.texOffs(176, 113).addBox(3.5F, -0.5F, -1.0F, 2.0F, 3.0F, 8.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, -8.5F, 0.0F));

		PartDefinition remo_1 = scafo.addOrReplaceChild("remo_1", CubeListBuilder.create().texOffs(0, 172).addBox(-21.0F, -0.5F, -0.5F, 51.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(60, 153).addBox(18.0F, -1.5F, -0.5F, 12.0F, 3.0F, 1.0F, new CubeDeformation(-0.2F))
		.texOffs(104, 172).addBox(-21.0F, -0.5F, -0.5F, 5.0F, 1.0F, 1.0F, new CubeDeformation(0.2F)), PartPose.offset(13.5F, -13.5F, -4.0F));

		PartDefinition busto_2 = scafo.addOrReplaceChild("busto_2", CubeListBuilder.create().texOffs(0, 158).addBox(-3.5F, -10.0F, -2.0F, 7.0F, 10.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, -9.5F, 6.0F));

		PartDefinition testa_2 = busto_2.addOrReplaceChild("testa_2", CubeListBuilder.create().texOffs(70, 158).addBox(-3.0F, -6.0F, -3.0F, 6.0F, 6.0F, 6.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, -10.0F, 0.0F));

		PartDefinition braccia_2 = busto_2.addOrReplaceChild("braccia_2", CubeListBuilder.create().texOffs(212, 113).addBox(-5.5F, -0.5F, -1.0F, 2.0F, 3.0F, 8.0F, new CubeDeformation(0.0F))
		.texOffs(212, 113).addBox(3.5F, -0.5F, -1.0F, 2.0F, 3.0F, 8.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, -8.5F, 0.0F));

		PartDefinition remo_2 = scafo.addOrReplaceChild("remo_2", CubeListBuilder.create().texOffs(0, 172).addBox(-30.0F, -0.5F, -0.5F, 51.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(60, 153).addBox(-30.0F, -1.5F, -0.5F, 12.0F, 3.0F, 1.0F, new CubeDeformation(-0.2F))
		.texOffs(104, 172).addBox(16.0F, -0.5F, -0.5F, 5.0F, 1.0F, 1.0F, new CubeDeformation(0.2F)), PartPose.offset(-13.5F, -13.5F, 12.0F));

		PartDefinition busto_3 = scafo.addOrReplaceChild("busto_3", CubeListBuilder.create().texOffs(0, 158).addBox(-3.5F, -10.0F, -2.0F, 7.0F, 10.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, -9.5F, 22.0F));

		PartDefinition testa_3 = busto_3.addOrReplaceChild("testa_3", CubeListBuilder.create().texOffs(94, 158).addBox(-3.0F, -6.0F, -3.0F, 6.0F, 6.0F, 6.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, -10.0F, 0.0F));

		PartDefinition braccia_3 = busto_3.addOrReplaceChild("braccia_3", CubeListBuilder.create().texOffs(118, 158).addBox(-5.5F, -0.5F, -1.0F, 2.0F, 3.0F, 8.0F, new CubeDeformation(0.0F))
		.texOffs(118, 158).addBox(3.5F, -0.5F, -1.0F, 2.0F, 3.0F, 8.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, -8.5F, 0.0F));

		PartDefinition remo_3 = scafo.addOrReplaceChild("remo_3", CubeListBuilder.create().texOffs(0, 172).addBox(-21.0F, -0.5F, -0.5F, 51.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(60, 153).addBox(18.0F, -1.5F, -0.5F, 12.0F, 3.0F, 1.0F, new CubeDeformation(-0.2F))
		.texOffs(104, 172).addBox(-21.0F, -0.5F, -0.5F, 5.0F, 1.0F, 1.0F, new CubeDeformation(0.2F)), PartPose.offset(13.5F, -13.5F, 28.0F));

		PartDefinition timoniere = scafo.addOrReplaceChild("timoniere", CubeListBuilder.create().texOffs(0, 158).addBox(-3.5F, -10.0F, -2.0F, 7.0F, 10.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, -9.5F, 37.0F));

		PartDefinition testa_t = timoniere.addOrReplaceChild("testa_t", CubeListBuilder.create().texOffs(138, 158).addBox(-3.0F, -6.0F, -3.0F, 6.0F, 6.0F, 6.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, -10.0F, 0.0F));

		PartDefinition braccio_t = timoniere.addOrReplaceChild("braccio_t", CubeListBuilder.create().texOffs(0, 174).addBox(-5.5F, -0.5F, -1.0F, 2.0F, 5.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, -8.5F, 0.0F));

		PartDefinition timone = scafo.addOrReplaceChild("timone", CubeListBuilder.create().texOffs(0, 181).addBox(-0.5F, -8.0F, -7.0F, 1.0F, 1.0F, 8.0F, new CubeDeformation(0.0F))
		.texOffs(10, 91).addBox(-0.5F, -5.0F, 0.5F, 1.0F, 13.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, -6.0F, 47.0F));

		return LayerDefinition.create(meshdefinition, 256, 256);
	}

	@Override
	public void setupAnim(Entity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {

	}

	@Override
	public void renderToBuffer(PoseStack poseStack, VertexConsumer vertexConsumer, int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
		scafo.render(poseStack, vertexConsumer, packedLight, packedOverlay, red, green, blue, alpha);
	}
}