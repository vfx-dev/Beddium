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

package com.ventooth.beddium.modules.TerrainRendering.fog;

import lombok.NoArgsConstructor;
import org.embeddedt.embeddium.impl.render.chunk.fog.FogService;
import org.embeddedt.embeddium.impl.render.chunk.shader.ChunkFogMode;

/**
 * Informs Celeritas about the current fog state
 */
@NoArgsConstructor
public final class FogStateService implements FogService {
    public static final FogStateService INSTANCE = new FogStateService();

    @Override
    public float getFogEnd() {
        return FogState.end;
    }

    @Override
    public float getFogStart() {
        return FogState.start;
    }

    @Override
    public float getFogDensity() {
        return FogState.density;
    }

    @Override
    public int getFogShapeIndex() {
        return 0;
    }

    @Override
    public float getFogCutoff() {
        return getFogEnd();
    }

    @Override
    public float[] getFogColor() {
        return new float[]{
                FogState.red,
                FogState.green,
                FogState.blue,
                1F
        };
    }

    @Override
    public ChunkFogMode getFogMode() {
        return FogState.enabled ? ChunkFogMode.fromGLMode(FogState.mode) : ChunkFogMode.NONE;
    }
}
