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

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.ventooth.beddium.config.TerrainRenderingConfig;
import com.ventooth.beddium.modules.TerrainRendering.CeleritasWorldRenderer;
import lombok.val;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

import net.minecraft.client.multiplayer.PlayerControllerMP;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import java.util.function.BooleanSupplier;

@Mixin(PlayerControllerMP.class)
public abstract class PlayerControllerMPMixin {
    @WrapMethod(method = "onPlayerDestroyBlock")
    private boolean beddium$rebuildBrokenBlock(int x, int y, int z, int side, Operation<Boolean> original) {
        return beddium$playerEdit(() -> original.call(x, y, z, side));
    }

    @WrapMethod(method = "onPlayerRightClick")
    private boolean beddium$rebuildUsedBlock(EntityPlayer player, World worldIn, ItemStack itemStackIn, int x, int y, int z, int side, Vec3 hitVector, Operation<Boolean> original) {
        return beddium$playerEdit(() -> original.call(player, worldIn, itemStackIn, x, y, z, side, hitVector));
    }

    @Unique
    private static boolean beddium$playerEdit(BooleanSupplier action) {
        val renderer = CeleritasWorldRenderer.instanceNullable();
        if (!TerrainRenderingConfig.InstantPlayerEdits || renderer == null) {
            return action.getAsBoolean();
        }

        renderer.setPlayerEdit(true);
        try {
            return action.getAsBoolean();
        } finally {
            renderer.setPlayerEdit(false);
        }
    }
}
