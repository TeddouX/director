package teddy.director.client.rendering;

import com.mojang.blaze3d.GpuFormat;
import com.mojang.blaze3d.PrimitiveTopology;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.client.renderer.RenderPipelines;
import teddy.director.Director;

import java.util.Optional;

public class DirectorRenderPipelines {
    public static final RenderPipeline FORCE_ALPHA = RenderPipelines.register(
            RenderPipeline.builder()
                    .withLocation(Director.id("pipeline/force_alpha"))
                    .withVertexShader(Director.id("core/force_alpha"))
                    .withFragmentShader(Director.id("core/force_alpha"))
                    .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
                    .withCull(false)
                    .withColorTargetState(new ColorTargetState(
                            Optional.empty(),
                            GpuFormat.RGBA8_UNORM,
                            ColorTargetState.WRITE_ALPHA
                    ))
                    .build()
    );

    public static final RenderPipeline ICON_BILLBOARD = RenderPipelines.register(
            RenderPipeline.builder()
                    .withLocation(Director.id("pipeline/icon_billboard"))
                    .withBindGroupLayout(BindGroupLayouts.MATRICES_PROJECTION)
                    .withVertexShader("core/position_tex_color")
                    .withFragmentShader("core/position_tex_color")
                    .withBindGroupLayout(BindGroupLayouts.SAMPLER0)
                    .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
                    .withVertexBinding(0, DefaultVertexFormat.POSITION_TEX_COLOR)
                    .withPrimitiveTopology(PrimitiveTopology.QUADS)
                    .withDepthStencilState(Optional.empty())
                    .withCull(false)
                    .build()
    );
}
