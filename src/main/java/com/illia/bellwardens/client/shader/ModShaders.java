package com.illia.bellwardens.client.shader;

import com.illia.bellwardens.Bellwardens;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.io.IOException;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.ShaderInstance;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import org.joml.Matrix4f;

/** Завантажує шейдери інтерфейсу й неба обширу, малює ними прямокутники. */
public final class ModShaders {
    private static ShaderInstance titleSky;
    private static ShaderInstance logo;
    private static ShaderInstance iris;
    private static ShaderInstance expanseSky;
    private static ShaderInstance screen;

    private ModShaders() {}

    public static void register(RegisterShadersEvent event) {
        try {
            event.registerShader(load(event, "title_sky"), s -> titleSky = s);
            event.registerShader(load(event, "logo"), s -> logo = s);
            event.registerShader(load(event, "iris"), s -> iris = s);
            event.registerShader(load(event, "screen"), s -> screen = s);
            event.registerShader(new ShaderInstance(event.getResourceProvider(), Bellwardens.id("expanse_sky"),
                    DefaultVertexFormat.POSITION), s -> expanseSky = s);
        } catch (IOException e) {
            throw new IllegalStateException("Cannot load Bellwardens shaders", e);
        }
    }

    private static ShaderInstance load(RegisterShadersEvent event, String name) throws IOException {
        return new ShaderInstance(event.getResourceProvider(), Bellwardens.id(name), DefaultVertexFormat.POSITION_TEX);
    }

    public static ShaderInstance titleSky() {
        return titleSky;
    }

    public static ShaderInstance logo() {
        return logo;
    }

    public static ShaderInstance iris() {
        return iris;
    }

    public static ShaderInstance expanseSky() {
        return expanseSky;
    }

    public static ShaderInstance screen() {
        return screen;
    }

    /** Секунди для анімацій. Раз на годину починаються з нуля, щоб не втрачати точність. */
    public static float seconds() {
        return (Util.getMillis() % 3_600_000L) / 1000f;
    }

    /** Малює прямокутник заданим шейдером. Параметри шейдера треба виставити раніше. */
    public static void drawQuad(GuiGraphics graphics, ShaderInstance shader, float x, float y, float width, float height) {
        graphics.flush();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableDepthTest();
        RenderSystem.setShader(() -> shader);
        Matrix4f pose = graphics.pose().last().pose();
        BufferBuilder buffer = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
        buffer.addVertex(pose, x, y + height, 0).setUv(0, 1);
        buffer.addVertex(pose, x + width, y + height, 0).setUv(1, 1);
        buffer.addVertex(pose, x + width, y, 0).setUv(1, 0);
        buffer.addVertex(pose, x, y, 0).setUv(0, 0);
        BufferUploader.drawWithShader(buffer.buildOrThrow());
        RenderSystem.enableDepthTest();
    }
}
