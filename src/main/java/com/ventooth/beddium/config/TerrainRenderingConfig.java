/*
 * Beddium
 *
 * Copyright (C) 2025 Ven, FalsePattern
 * All Rights Reserved
 *
 * The above copyright notice and this permission notice shall be included
 * in all copies or substantial portions of the Software.
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Lesser General Public License as published by
 * the Free Software Foundation, only version 3 of the License.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU Lesser General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package com.ventooth.beddium.config;

import com.falsepattern.lib.config.Config;
import com.ventooth.beddium.Tags;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

@Config.Comment("Celeritas based terrain rendering")
@Config(modid = Tags.MOD_ID,
        category = "01_terrain")
@Config.LangKey
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class TerrainRenderingConfig {
    static {
        Configs.poke();
    }

    @Config.Name("MEGAChunks")
    @Config.Comment({
            "Larger chunk renderers. One minecraft 16x256x16 chunk is 16 subchunks",
            "0 - 1x1x1 - 1 subchunk per renderer (disabled)",
            "1 - 2x2x2 - 8 subchunks per renderer",
            "2 - 4x4x4 - 64 subchunks per renderer",
            "3 - 8x8x8 - 512 subchunks per renderer (implementation limit)"
    })
    @Config.LangKey("config.beddium.terrainrendering.MEGAChunks")
    @Config.RequiresMcRestart
    @Config.DefaultInt(0)
    @Config.RangeInt(min = 0,
                     max = 3)
    public static int MEGAChunks;

    @Config.Name("ChunkDrawMode")
    @Config.Comment({
            "Changes the way chunks at the world edge are rendered.",
            "Vanilla: Renders \"chunk cliffs\" at the world edge. Slightly slower,",
            "         but fixes issues such as invisible chunks in minigame servers,",
            "         or reduced render distance.",
            "Fast: Only renders chunks if all of the neighboring chunks are loaded.",
            "      A bit faster than safe, but on some servers this might cause missing",
            "      chunks at map edges,",
            "      and it reduces visual render distance by 1 (the chunks are still present).",
    })
    @Config.LangKey("config.beddium.terrainrendering.ChunkDrawMode")
    @Config.RequiresWorldRestart
    @Config.DefaultEnum("Vanilla")
    public static DrawModeEnum ChunkDrawMode;

    @Config.Name("FastChunkDrawModeFogBias")
    @Config.Comment({
            "Adds a bias (in blocks) to the fog distance when using Fast Chunk Edge Mode.",
            "The default value is set to hide all pop in, but can be adjusted to taste.",
    })
    @Config.LangKey("config.beddium.terrainrendering.FastChunkDrawModeFogBias")
    @Config.DefaultDouble(-16D)
    @Config.RangeDouble(min = -16D,
                        max = 0D)
    public static double FastChunkDrawModeFogBias;

    @Config.Name("UseMultiDrawIndirect")
    @Config.Comment({
            "Controls if chunks should be drawn using MultiDrawIndirect.",
            "This option is a trade off between CPU and GPU overhead when rendering chunks.",
            "It is best left disabled in most cases, particularly on Intel iGPUs.",
            "Can improve performance on render distances beyond 16 if you are CPU limited.",
    })
    @Config.LangKey("config.beddium.terrainrendering.UseMultiDrawIndirect")
    @Config.RequiresWorldRestart
    @Config.DefaultBoolean(false)
    public static boolean UseMultiDrawIndirect;

    @Config.Name("FastFog")
    @Config.Comment({
            "Uses a method for fog which improves performance significantly.",
            "Turn this off if fog looks really broken in some dimensions, but keep it enabled if possible."
    })
    @Config.LangKey("config.beddium.terrainrendering.FastFog")
    @Config.DefaultBoolean(true)
    public static boolean FastFog;

    @Config.Name("FastFogAsm")
    @Config.Comment({
            "If extra ASM hooks should be used to help track fog state.",
    })
    @Config.LangKey("config.beddium.terrainrendering.FastFogAsm")
    @Config.RequiresMcRestart
    @Config.DefaultBoolean(true)
    public static boolean FastFogAsm;

    @Config.Name("FastFogAsmExclusions")
    @Config.Comment({
            "List of classes which are excluded by the ASM hooks which are excluded from fog tracking.",
            "The following are excluded by default:",
            "net.minecraft.*",
            "net.minecraftforge.*",
            "cpw.mods.fml.*",
            "org.lwjgl.*",
            "org.lwjglx.*",
            "If you want to disable any of these for testing, add it but with a - sign in front (e.g. -net.minecraft.*)"
    })
    @Config.LangKey("config.beddium.terrainrendering.FastFogAsmExclusions")
    @Config.RequiresMcRestart
    @Config.DefaultStringList({})
    public static String[] FastFogAsmExclusions;

    @Config.Name("NetherliciousCompat")
    @Config.Comment({
            "Fixes compatibility with Netherlicious.",
            "Without this, you may see intense flickering in the Nether.",
    })
    @Config.LangKey("config.beddium.terrainrendering.NetherliciousCompat")
    @Config.RequiresMcRestart
    @Config.DefaultBoolean(true)
    public static boolean NetherliciousCompat;

    @Config.Name("AlwaysTranslucentSprites")
    @Config.Comment({
            "List of sprites which should always be treated as translucent.",
            "Beddium includes a feature which can automatically downgrade opaque sprites,",
            "incorrectly rendered on the opaque pass. Textures added to this list will",
            "always be considered translucent.",
            "",
            "Requires ResourcePack reload (F3+T)",
    })
    @Config.LangKey("config.beddium.terrainrendering.AlwaysTranslucentSprites")
    @Config.DefaultStringList({"jewelrycraft2:blockCrystal"})
    public static String[] AlwaysTranslucentSprites;

    @Config.Name("LockTessellator")
    @Config.Comment({
            "Allows Beddium to 'lock' the tessellator.",
            "Enable to help debug blocks making chunks turn invisible.",
            "Has a minor performance impact on chunk updates.",
    })
    @Config.LangKey("config.beddium.terrainrendering.LockTessellator")
    @Config.RequiresMcRestart
    @Config.DefaultBoolean(false)
    public static boolean LockTessellator;

    @Config.Name("AsyncOcclusionCulling")
    @Config.Comment({
            "Asynchronous Chunk Occlusion Culling",
            "Might cause chunks to be hidden for a moment if quickly turning the camera"
    })
    @Config.LangKey("config.beddium.terrainrendering.AsyncOcclusionCulling")
    @Config.DefaultBoolean(true)
    public static boolean AsyncOcclusionCulling;

    @Config.Name("FogOcclusionCulling")
    @Config.Comment({
            "Fog Chunk Occlusion Culling",
            "Disable this if you can see chunks popping in and out past the fog cutoff,",
            "such as with certain biome or cave mods when using shaders.",
    })
    @Config.LangKey("config.beddium.terrainrendering.FogOcclusionCulling")
    @Config.DefaultBoolean(true)
    public static boolean FogOcclusionCulling;

    @Config.Name("RasterOcclusionCulling")
    @Config.Comment({
            "CPU-Side Raster Chunk Occlusion Culling",
            "Constant but small performance cost for higher culling granularity.",
    })
    @Config.LangKey("config.beddium.terrainrendering.RasterOcclusionCulling")
    @Config.DefaultBoolean(true)
    public static boolean RasterOcclusionCulling;

    @Config.Name("InstantPlayerEdits")
    @Config.Comment({
            "Makes chunks edited by players update immediately",
            "You almost always want this on, unless you're mining using huge AoE tools.",
    })
    @Config.LangKey("config.beddium.terrainrendering.InstantPlayerEdits")
    @Config.DefaultBoolean(true)
    public static boolean InstantPlayerEdits;

    public enum DrawModeEnum {
        Vanilla,
        Fast
    }
}
