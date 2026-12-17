package com.exemplo.machos;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import java.io.InputStream;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.ChickenModel;
import net.minecraft.client.model.CowModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.entity.animal.Cow;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = "machos", bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class Cliente {
    static final ModelLayerLocation BOI = new ModelLayerLocation(new ResourceLocation("machos", "boi"), "main");
    static final ModelLayerLocation GALO = new ModelLayerLocation(new ResourceLocation("machos", "galo"), "main");
    static final ResourceLocation VACA = new ResourceLocation("textures/entity/cow/cow.png");
    static final ResourceLocation GALINHA = new ResourceLocation("textures/entity/chicken.png");

    @SubscribeEvent
    public static void camadas(EntityRenderersEvent.RegisterLayerDefinitions ev) {
        ev.registerLayerDefinition(BOI, Cliente::modeloBoi);
        ev.registerLayerDefinition(GALO, Cliente::modeloGalo);
    }

    @SubscribeEvent
    public static void renderizadores(EntityRenderersEvent.RegisterRenderers ev) {
        ev.registerEntityRenderer(EntityType.COW, VacaRender::new);
        ev.registerEntityRenderer(EntityType.CHICKEN, GalinhaRender::new);
    }

    // ---------- modelos ----------
    static LayerDefinition modeloBoi() {
        MeshDefinition m = new MeshDefinition();
        PartDefinition r = m.getRoot();
        CubeListBuilder cabeca = CubeListBuilder.create().texOffs(0, 0).addBox(-4, -4, -6, 8, 8, 6);
        // chifres grandes em L
        for (int x = 4; x <= 6; x++) {
            cabeca.texOffs(22, 0).addBox(x, -4, -4, 1, 1, 1);
            cabeca.texOffs(22, 0).addBox(-x - 1, -4, -4, 1, 1, 1);
        }
        cabeca.texOffs(22, 0).addBox(6, -7, -4, 1, 3, 1);
        cabeca.texOffs(22, 0).addBox(-7, -7, -4, 1, 3, 1);
        r.addOrReplaceChild("head", cabeca, PartPose.offset(0, 4, -8));
        r.addOrReplaceChild("body", CubeListBuilder.create().texOffs(18, 4).addBox(-6, -10, -7, 12, 18, 10),
                PartPose.offsetAndRotation(0, 5, 2, Mth.HALF_PI, 0, 0));
        CubeListBuilder perna = CubeListBuilder.create().texOffs(0, 16).addBox(-2, 0, -2, 4, 12, 4);
        r.addOrReplaceChild("right_hind_leg", perna, PartPose.offset(-4, 12, 7));
        r.addOrReplaceChild("left_hind_leg", perna, PartPose.offset(4, 12, 7));
        r.addOrReplaceChild("right_front_leg", perna, PartPose.offset(-4, 12, -6));
        r.addOrReplaceChild("left_front_leg", perna, PartPose.offset(4, 12, -6));
        return LayerDefinition.create(m, 64, 32);
    }

    static LayerDefinition modeloGalo() {
        MeshDefinition m = new MeshDefinition();
        PartDefinition r = m.getRoot();
        PartPose cab = PartPose.offset(0, 15, -4);
        r.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 0).addBox(-2, -6, -2, 4, 6, 3), cab);
        r.addOrReplaceChild("beak", CubeListBuilder.create().texOffs(14, 0).addBox(-2, -4, -4, 4, 2, 2), cab);
        // barbela + crista
        r.addOrReplaceChild("red_thing", CubeListBuilder.create().texOffs(14, 4).addBox(-1, -2, -3, 2, 2, 2)
                .texOffs(44, 10).addBox(-0.5F, -8, -2, 1, 2, 3), cab);
        // corpo + cauda
        r.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 9).addBox(-3, -4, -3, 6, 8, 6)
                .texOffs(44, 0).addBox(-1, 4, -6, 2, 2, 6),
                PartPose.offsetAndRotation(0, 16, 0, Mth.HALF_PI, 0, 0));
        CubeListBuilder perna = CubeListBuilder.create().texOffs(26, 0).addBox(-1, 0, -3, 3, 5, 3);
        r.addOrReplaceChild("right_leg", perna, PartPose.offset(-2, 19, 1));
        r.addOrReplaceChild("left_leg", perna, PartPose.offset(1, 19, 1));
        r.addOrReplaceChild("right_wing", CubeListBuilder.create().texOffs(24, 13).addBox(0, 0, -3, 1, 4, 6),
                PartPose.offset(-4, 13, 0));
        r.addOrReplaceChild("left_wing", CubeListBuilder.create().texOffs(24, 13).addBox(-1, 0, -3, 1, 4, 6),
                PartPose.offset(4, 13, 0));
        return LayerDefinition.create(m, 64, 32);
    }

    // ---------- texturas: repinta a textura original do jogo ----------
    static ResourceLocation texBoi, texGalo;

    static ResourceLocation pintar(ResourceLocation original, String nome, boolean boi) {
        try (InputStream in = Minecraft.getInstance().getResourceManager().getResource(original).orElseThrow().open()) {
            NativeImage img = NativeImage.read(in);
            for (int x = 0; x < img.getWidth(); x++) {
                for (int y = 0; y < img.getHeight(); y++) {
                    int c = img.getPixelRGBA(x, y); // formato ABGR
                    int r = c & 255, g = (c >> 8) & 255, b = (c >> 16) & 255;
                    int max = Math.max(r, Math.max(g, b)), min = Math.min(r, Math.min(g, b));
                    boolean claro = (c >>> 24) != 0 && max > 120 && max - min < 35;
                    if (!claro) continue;
                    float s = max / 255F;
                    if (boi) {
                        boolean chifre = x >= 22 && x < 28 && y < 5;
                        boolean focinho = x >= 6 && x < 14 && y >= 6 && y < 14;
                        if (!chifre && !focinho) img.setPixelRGBA(x, y, cor(c, 85 * s, 55 * s, 35 * s));
                    } else if (x >= 24 && y >= 13) {
                        img.setPixelRGBA(x, y, cor(c, 30 * s, 110 * s, 90 * s));   // asas verdes
                    } else if (y < 9) {
                        img.setPixelRGBA(x, y, cor(c, 255 * s, 170 * s, 30 * s));  // cabeca dourada
                    } else {
                        img.setPixelRGBA(x, y, cor(c, 190 * s, 55 * s, 20 * s));   // corpo vermelho
                    }
                }
            }
            if (!boi) {
                for (int x = 44; x < 60; x++)
                    for (int y = 0; y < 8; y++)
                        img.setPixelRGBA(x, y, cor(0xFF000000, 15, (x + y) % 3 == 0 ? 100 : 65, 60)); // cauda
                for (int x = 44; x < 52; x++)
                    for (int y = 10; y < 15; y++)
                        img.setPixelRGBA(x, y, cor(0xFF000000, 210, 20, 20)); // crista
            }
            ResourceLocation id = new ResourceLocation("machos", nome);
            Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(img));
            return id;
        } catch (Exception e) {
            return original;
        }
    }

    static int cor(int antiga, float r, float g, float b) {
        return (antiga & 0xFF000000) | ((int) b << 16) | ((int) g << 8) | (int) r;
    }

    // ---------- renderizadores: femea igual ao original, macho diferente ----------
    static class VacaRender extends MobRenderer<Cow, CowModel<Cow>> {
        private final CowModel<Cow> femea, macho;

        VacaRender(EntityRendererProvider.Context ctx) {
            super(ctx, new CowModel<>(ctx.bakeLayer(ModelLayers.COW)), 0.7F);
            femea = model;
            macho = new CowModel<>(ctx.bakeLayer(BOI));
        }

        @Override
        public void render(Cow e, float yaw, float pt, PoseStack ps, MultiBufferSource buf, int luz) {
            model = Machos.ehMacho(e) ? macho : femea;
            super.render(e, yaw, pt, ps, buf, luz);
        }

        @Override
        public ResourceLocation getTextureLocation(Cow e) {
            if (!Machos.ehMacho(e)) return VACA;
            if (texBoi == null) texBoi = pintar(VACA, "boi.png", true);
            return texBoi;
        }
    }

    static class GalinhaRender extends MobRenderer<Chicken, ChickenModel<Chicken>> {
        private final ChickenModel<Chicken> femea, macho;

        GalinhaRender(EntityRendererProvider.Context ctx) {
            super(ctx, new ChickenModel<>(ctx.bakeLayer(ModelLayers.CHICKEN)), 0.3F);
            femea = model;
            macho = new ChickenModel<>(ctx.bakeLayer(GALO));
        }

        @Override
        public void render(Chicken e, float yaw, float pt, PoseStack ps, MultiBufferSource buf, int luz) {
            model = Machos.ehMacho(e) ? macho : femea;
            super.render(e, yaw, pt, ps, buf, luz);
        }

        @Override
        public ResourceLocation getTextureLocation(Chicken e) {
            if (!Machos.ehMacho(e)) return GALINHA;
            if (texGalo == null) texGalo = pintar(GALINHA, "galo.png", false);
            return texGalo;
        }

        @Override
        protected float getBob(Chicken e, float pt) {
            float a = Mth.lerp(pt, e.oFlap, e.flap);
            float v = Mth.lerp(pt, e.oFlapSpeed, e.flapSpeed);
            return (Mth.sin(a) + 1F) * v;
        }
    }
}
