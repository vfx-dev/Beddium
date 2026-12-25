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

package com.ventooth.beddium.mixin.mixins.client.TerrainRendering;

import com.ventooth.beddium.config.TerrainRenderingConfig;
import org.embeddedt.embeddium.impl.gl.device.DirectMultiDrawBatch;
import org.embeddedt.embeddium.impl.gl.device.IndirectMultiDrawBatch;
import org.embeddedt.embeddium.impl.gl.device.MultiDrawBatch;
import org.embeddedt.embeddium.impl.render.chunk.multidraw.BatchAssembler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;

// TODO: This is a temporary patch, since it's doing it's fancy defaulting logic
@Mixin(value = BatchAssembler.class,
       remap = false)
public abstract class BatchAssemblerMixin {
    /**
     * @reason Embeddedt told me so
     * @author Ven
     */
    @Overwrite
    private MultiDrawBatch createBatch(int capacity) {
        if (TerrainRenderingConfig.UseMultiDrawIndirect) {
            return new IndirectMultiDrawBatch(capacity);
        } else {
            return new DirectMultiDrawBatch(capacity);
        }
    }

    /**
     * @reason Embeddedt told me so
     * @author Ven
     */
    @Overwrite
    public boolean prefersIndirect() {
        return TerrainRenderingConfig.UseMultiDrawIndirect;
    }
}
