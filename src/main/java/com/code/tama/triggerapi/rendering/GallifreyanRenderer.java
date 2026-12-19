package com.code.tama.triggerapi.rendering;

import com.code.tama.triggerapi.universal.UniversalCommon;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;

public class GallifreyanRenderer {
    public static final ResourceLocation X0 = UniversalCommon.modRL("textures/gallifreyan/x0.png");
    public static final ResourceLocation X1 = UniversalCommon.modRL("textures/gallifreyan/x1.png");
    public static final ResourceLocation X2 = UniversalCommon.modRL("textures/gallifreyan/x2.png");
    public static final ResourceLocation X3 = UniversalCommon.modRL("textures/gallifreyan/x3.png");
    public static final ResourceLocation X4 = UniversalCommon.modRL("textures/gallifreyan/x4.png");

    public static final ResourceLocation Y0 = UniversalCommon.modRL("textures/gallifreyan/y0.png");
    public static final ResourceLocation Y1 = UniversalCommon.modRL("textures/gallifreyan/y1.png");
    public static final ResourceLocation Y2 = UniversalCommon.modRL("textures/gallifreyan/y2.png");
    public static final ResourceLocation Y3 = UniversalCommon.modRL("textures/gallifreyan/y3.png");

    public static final ResourceLocation A = UniversalCommon.modRL("textures/gallifreyan/a.png");
    public static final ResourceLocation E = UniversalCommon.modRL("textures/gallifreyan/e.png");
    public static final ResourceLocation I = UniversalCommon.modRL("textures/gallifreyan/i.png");
    public static final ResourceLocation O = UniversalCommon.modRL("textures/gallifreyan/o.png");
    public static final ResourceLocation U = UniversalCommon.modRL("textures/gallifreyan/u.png");


    public void Render(PoseStack stack, String toRender) {
        stack.pushPose();
        float wDeg = 0;

        String all[] = toRender.split(" ");
        for(String s : all) {
            float cDeg = 0;
            char lastChar = ' ';
            char nextChar = ' ';
            int wRad = (s.length() * 8); // Assuming each glyph is 8x8 px, this should give plenty of room

            stack.pushPose();

            stack.mulPose(Axis.ZP.rotationDegrees(wDeg));
            for(int i = 0; i < s.length(); i++) {
                if (i != s.length() - 1) nextChar = s.charAt(i + 1);

                stack.pushPose();

                stack.mulPose(Axis.ZP.rotationDegrees(cDeg));

                char c = s.charAt(i);

                if(isVowel(c))
                    stack.translate(0, 8, 0); // 8 Is a placeholder but it'll be however low the line is on each glyph
                else
                    stack.translate(0.0D, wRad, 0.0D);

                if (isVowel(c)) {

                    RenderVowel(stack, c);
                } else
                    RenderChar(stack, c);

                stack.popPose();

                if (!(isVowel(nextChar) && !isVowel(c)))
                    cDeg += (360f / s.length());
            }

            wDeg += (360f / all.length);

            stack.popPose();
        }

        stack.popPose();
    }

    public boolean isVowel(char c) {
        return "aeiou".indexOf(c) != -1;
    }
    
    public void RenderChar(PoseStack stack, char c) {
        switch (c) {
            case 'b' -> RenderGlyph(stack, 0, 0);
            case 'c' -> RenderGlyph(stack, 1, 0);
            case 'd' -> RenderGlyph(stack, 2, 0);
            case 'f' -> RenderGlyph(stack, 3, 0);
            case 'g' -> RenderGlyph(stack, 4, 0);
            case 'h' -> RenderGlyph(stack, 5, 0);
            case 'j' -> RenderGlyph(stack, 0, 1);
            case 'k' -> RenderGlyph(stack, 1, 1);
            case 'l' -> RenderGlyph(stack, 2, 1);
            case 'm' -> RenderGlyph(stack, 2, 1);
            case 'n' -> RenderGlyph(stack, 3, 1);
            case 'p' -> RenderGlyph(stack, 4, 1);
            case 'q' -> RenderGlyph(stack, 5, 1);
            case 'r' -> RenderGlyph(stack, 0, 2);
            case 's' -> RenderGlyph(stack, 1, 2);
            case 't' -> RenderGlyph(stack, 2, 2);
            case 'v' -> RenderGlyph(stack, 3, 2);
            case 'w' -> RenderGlyph(stack, 4, 2);
            case 'x' -> RenderGlyph(stack, 5, 2);
            case 'y' -> RenderGlyph(stack, 0, 3);
            case 'z' -> RenderGlyph(stack, 1, 3);
        }
    }

    public void RenderVowel(PoseStack stack, char v) {
        switch (v) {
            case 'a' -> RenderGlyph(stack, -1, 1);
            case 'e' ->  RenderGlyph(stack, -1, 2);
            case 'i' ->  RenderGlyph(stack, -1, 3);
            case 'o' ->  RenderGlyph(stack, -1, 4);
            case 'u' ->  RenderGlyph(stack, -1, 5);
        }
    }

    public void RenderGlyph(PoseStack stack, int x, int y) {
        ResourceLocation part1 = null;
        ResourceLocation part2 = null;

        if (x == -1) { // Vowel
            switch (y) {
                case 0 -> part2 = A;
                case 1 -> part2 = E;
                case 2 -> part2 = I;
                case 3 -> part2 = O;
                case 4 -> part2 = U;
            }
            return;
        } // Consonant
        else {
            switch (x) {
                case 1 -> part1 = X0;
                case 2 -> part1 = X1;
                case 3 -> part1 = X2;
                case 4 -> part1 = X3;
                case 5 -> part1 = X4;
            }

            switch (y) {
                case 0 -> part2 = Y0;
                case 1 -> part2 = Y1;
                case 2 -> part2 = Y2;
                case 3 -> part2 = Y3;
            }
        }

        Matrix4f matrix = stack.last().pose();
        BufferBuilder buffer = Tesselator.getInstance().getBuilder();

        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        RenderSystem.setShaderTexture(0, part1);
        RenderSystem.setShaderColor(1f, 1f, 1f, 1f);

        buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
        buffer.vertex(matrix, -0.5f, -0.5f, 0).uv(0, 0).endVertex();
        buffer.vertex(matrix, 0.5f, -0.5f, 0).uv(1, 0).endVertex();
        buffer.vertex(matrix, 0.5f, 0.5f, 0).uv(1, 1).endVertex();
        buffer.vertex(matrix, -0.5f, 0.5f, 0).uv(0, 1).endVertex();
        BufferUploader.drawWithShader(buffer.end());

        RenderSystem.setShaderTexture(0, part2);

        buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
        buffer.vertex(matrix, -0.5f, -0.5f, 0).uv(0, 0).endVertex();
        buffer.vertex(matrix, 0.5f, -0.5f, 0).uv(1, 0).endVertex();
        buffer.vertex(matrix, 0.5f, 0.5f, 0).uv(1, 1).endVertex();
        buffer.vertex(matrix, -0.5f, 0.5f, 0).uv(0, 1).endVertex();
        BufferUploader.drawWithShader(buffer.end());

        // Reset state
        RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
    }
}
