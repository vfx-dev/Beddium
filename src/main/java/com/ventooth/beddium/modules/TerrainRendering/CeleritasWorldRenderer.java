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

package com.ventooth.beddium.modules.TerrainRendering;

import com.ventooth.beddium.config.TerrainRenderingConfig;
import com.ventooth.beddium.modules.MEGAChunks.MEGAChunkTracker;
import com.ventooth.beddium.modules.MEGAChunks.MegaChunkMetadata;
import com.ventooth.beddium.modules.TerrainRendering.ext.RenderGlobalExt;
import com.ventooth.beddium.modules.TerrainRendering.fog.FogGL;
import com.ventooth.beddium.modules.TerrainRendering.fog.FogHandler;
import com.ventooth.beddium.modules.TerrainRendering.fog.FogState;
import com.ventooth.beddium.modules.TerrainRendering.fog.FogStateService;
import lombok.Getter;
import lombok.val;
import org.embeddedt.embeddium.impl.common.util.NativeBuffer;
import org.embeddedt.embeddium.impl.gl.device.CommandList;
import org.embeddedt.embeddium.impl.gl.device.RenderDevice;
import org.embeddedt.embeddium.impl.render.chunk.ChunkRenderMatrices;
import org.embeddedt.embeddium.impl.render.chunk.RenderPassConfiguration;
import org.embeddedt.embeddium.impl.render.chunk.data.MinecraftBuiltRenderSectionData;
import org.embeddedt.embeddium.impl.render.chunk.lists.ChunkRenderList;
import org.embeddedt.embeddium.impl.render.chunk.lists.SortedRenderLists;
import org.embeddedt.embeddium.impl.render.chunk.map.ChunkTracker;
import org.embeddedt.embeddium.impl.render.chunk.map.ChunkTrackerHolder;
import org.embeddedt.embeddium.impl.render.chunk.terrain.TerrainRenderPass;
import org.embeddedt.embeddium.impl.render.viewport.CameraTransform;
import org.embeddedt.embeddium.impl.render.viewport.Viewport;
import org.embeddedt.embeddium.impl.util.PositionUtil;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.client.renderer.ActiveRenderInfo;
import net.minecraft.entity.Entity;
import net.minecraft.profiler.Profiler;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.AxisAlignedBB;

import java.util.Collection;
import java.util.Iterator;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * Provides an extension to vanilla's {@link net.minecraft.client.renderer.RenderGlobal}.
 */
public class CeleritasWorldRenderer {
    private final Minecraft client;

    private WorldClient world;
    private int renderDistance;

    private double lastCameraX, lastCameraY, lastCameraZ;
    private double lastCameraPitch, lastCameraYaw;
    private float lastFogDistance;

    private boolean useEntityCulling;

    private Viewport currentViewport;

    @Getter
    private ArchaicRenderSectionManager renderSectionManager;

    /**
     * @return The CeleritasWorldRenderer based on the current dimension
     */
    public static CeleritasWorldRenderer instance() {
        var instance = instanceNullable();

        if (instance == null) {
            throw new IllegalStateException("No renderer attached to active world");
        }

        return instance;
    }

    public void setPlayerEdit(boolean playerEdit) {
        if (this.renderSectionManager != null) {
            this.renderSectionManager.setPlayerEdit(playerEdit);
        }
    }

    public static ChunkTracker createChunkTracker() {
        return switch (TerrainRenderingConfig.ChunkDrawMode) {
            case Vanilla -> TerrainRenderingConfig.MEGAChunks == 0 ? new SafeChunkTracker() : new MEGAChunkTracker.Vanilla();
            case Fast -> TerrainRenderingConfig.MEGAChunks == 0 ? new ChunkTracker() : new MEGAChunkTracker.Fast();
        };
    }

    /**
     * @return The CeleritasWorldRenderer based on the current dimension, or null if none is attached
     */
    public static CeleritasWorldRenderer instanceNullable() {
        var world = Minecraft.getMinecraft().renderGlobal;

        if (world instanceof RenderGlobalExt extension) {
            return extension.celeritas$worldRenderer();
        }

        return null;
    }

    public CeleritasWorldRenderer(Minecraft client) {
        this.client = client;
    }

    public void setWorld(WorldClient world) {
        // Check that the world is actually changing
        if (this.world == world) {
            return;
        }

        // If we have a world is already loaded, unload the renderer
        if (this.world != null) {
            this.unloadWorld();
        }

        // If we're loading a new world, load the renderer
        if (world != null) {
            this.loadWorld(world);
        }
    }

    private void loadWorld(WorldClient world) {
        this.world = world;

        try (CommandList commandList = RenderDevice.INSTANCE.createCommandList()) {
            this.initRenderer(commandList);
        }
    }

    private void unloadWorld() {
        if (this.renderSectionManager != null) {
            this.renderSectionManager.destroy();
            this.renderSectionManager = null;
        }

        this.world = null;
    }

    /**
     * @return The number of chunk renders which are visible in the current camera's frustum
     */
    public int getVisibleChunkCount() {
        return this.renderSectionManager.getVisibleChunkCount();
    }

    /**
     * Notifies the chunk renderer that the graph scene has changed and should be re-computed.
     */
    public void scheduleTerrainUpdate() {
        // BUG: seems to be called before init
        if (this.renderSectionManager != null) {
            this.renderSectionManager.markGraphDirty();
        }
    }

    /**
     * @return True if no chunks are pending rebuilds
     */
    public boolean isTerrainRenderComplete() {
        return this.renderSectionManager.getBuilder().isBuildQueueEmpty();
    }

    public static int getEffectiveRenderDistance() {
        return Minecraft.getMinecraft().gameSettings.renderDistanceChunks;
    }

    /**
     * Called prior to any chunk rendering in order to update necessary state.
     *
     * @implNote Avoid big changes, this is meant to be kept in sync with the reference impl as close as possible!
     */
    public void setupTerrain(Viewport viewport, float ticks, @Deprecated(forRemoval = true) int frame, boolean spectator, boolean updateChunksImmediately) {
        Profiler profiler = Profiling.getProfiler();

        profiler.startSection("reclaim_mem");
        NativeBuffer.reclaim(false);

        boolean isShadowPass = this.renderSectionManager.isInShadowPass();

        if (this.renderSectionManager != null) {
            profiler.endStartSection("bed_graph_updates");
            this.renderSectionManager.finishAllGraphUpdates();
        }

        profiler.endStartSection("chunk_updates");
        this.processChunkEvents();

        this.useEntityCulling = true;

        if (getEffectiveRenderDistance() != this.renderDistance) {
            this.reload();
        }

        profiler.endStartSection("setup_camera");

        Entity viewEntity = Objects.requireNonNull(this.client.renderViewEntity, "Client must have view entity");

        var camPosition = CameraHelper.getCurrentCameraPosition(ticks);
        double x = camPosition.x;
        double y = camPosition.y + (double) viewEntity.getEyeHeight();
        double z = camPosition.z;

        float pitch = viewEntity.rotationPitch;
        float yaw = viewEntity.rotationYaw;
        float fogDistance = FogStateService.INSTANCE.getFogCutoff();

        boolean dirty = x != this.lastCameraX || y != this.lastCameraY || z != this.lastCameraZ || pitch != this.lastCameraPitch || yaw != this.lastCameraYaw ||
                        fogDistance != this.lastFogDistance;

        if (dirty) {
            profiler.endStartSection("mark_graph_dirty");
            this.renderSectionManager.markGraphDirty();
        }

        this.currentViewport = viewport;

        this.lastCameraX = x;
        this.lastCameraY = y;
        this.lastCameraZ = z;
        this.lastCameraPitch = pitch;
        this.lastCameraYaw = yaw;
        this.lastFogDistance = fogDistance;

        profiler.endStartSection("run_async_tasks");

        this.renderSectionManager.runAsyncTasks();

        profiler.endStartSection("chunk_update");

        this.renderSectionManager.updateChunks(updateChunksImmediately);

        profiler.endStartSection("chunk_upload");

        this.renderSectionManager.uploadChunks();

        // TODO: detect sun not moving and skip update during shadow pass
        if (this.renderSectionManager.needsUpdate() || isShadowPass) {
            profiler.endStartSection("chunk_render_lists");

            this.renderSectionManager.update(viewport, frame, spectator);
        }

        if (updateChunksImmediately) {
            profiler.endStartSection("chunk_upload_immediately");

            this.renderSectionManager.uploadChunks();
        }

        profiler.endStartSection("chunk_render_tick");

        this.renderSectionManager.tickVisibleRenders();

        profiler.endSection();

        double entityDistanceScale = 1.0;

        //Entity.setRenderDistanceWeight(MathHelper.clamp((double) this.client.gameSettings.renderDistanceChunks / 8.0D, 1.0D, 2.5D) * 2000);

        //Entity.setViewScale(Mth.clamp((double) getEffectiveRenderDistance() / 8.0D, 1.0D, 2.5D) * entityDistanceScale);
    }

    private void processChunkEvents() {
        var tracker = ChunkTrackerHolder.get(this.world);
        tracker.forEachEvent(this.renderSectionManager::onChunkAdded, this.renderSectionManager::onChunkRemoved);
    }

    /**
     * Draws all visible chunks for the given pass.
     */
    public void drawChunkLayer(int vanillaPass, double x, double y, double z) {
        if (!TerrainRenderingConfig.FastFog) {
            FogGL.read();
        }
        if (FogHandler.DEBUG) {
            FogGL.debug(vanillaPass);
        }

        ChunkRenderMatrices matrices = new ChunkRenderMatrices(new Matrix4f(ActiveRenderInfo.projection), new Matrix4f(ActiveRenderInfo.modelview));

        Collection<TerrainRenderPass> passes = this.renderSectionManager.getRenderPassConfiguration().vanillaRenderStages().get(vanillaPass);

        if (passes != null && !passes.isEmpty()) {
            var occlusionCamera = this.currentViewport.getTransform();
            var realCamera = new CameraTransform(x, y, z);

            for (var pass : passes) {
                this.renderSectionManager.renderLayer(matrices, pass, occlusionCamera, realCamera);
            }
        }

        GL11.glColor4f(1, 1, 1, 1);
    }

    public void reload() {
        if (this.world == null) {
            return;
        }

        try (CommandList commandList = RenderDevice.INSTANCE.createCommandList()) {
            this.initRenderer(commandList);
        }
    }

    private void initRenderer(CommandList commandList) {
        if (TerrainRenderingConfig.FastFog) {
            FogState.setDefault(getEffectiveRenderDistance());
        } else {
            FogGL.read();
        }

        if (this.renderSectionManager != null) {
            this.renderSectionManager.destroy();
            this.renderSectionManager = null;
        }

        this.renderDistance = getEffectiveRenderDistance();
        this.renderSectionManager = ArchaicRenderSectionManager.create(this.world, this.renderDistance, commandList);

        var tracker = ChunkTrackerHolder.get(this.world);
        ChunkTracker.forEachChunk(tracker.getReadyChunks(), this.renderSectionManager::onChunkAdded);
    }

    // We track whether a block entity uses custom block outline rendering, so that the outline postprocessing
    // shader will be enabled appropriately
    private boolean blockEntityRequestedOutline;

    public boolean didBlockEntityRequestOutline() {
        return blockEntityRequestedOutline;
    }

    /**
     * {@return an iterator over all visible block entities}
     * <p>
     * Note that this method performs significantly more allocations and will generally be less efficient than
     * {@link CeleritasWorldRenderer#forEachVisibleBlockEntity(Consumer)}. It is intended only for situations where using
     * that method is not feasible.
     */
    public Iterator<TileEntity> blockEntityIterator() {
        return MinecraftBuiltRenderSectionData.generateBlockEntityIterator(this.renderSectionManager.getRenderLists(), this.renderSectionManager.getSectionsWithGlobalEntities());
    }

    public void forEachVisibleBlockEntity(Consumer<TileEntity> consumer) {
        MinecraftBuiltRenderSectionData.forEachBlockEntity(consumer, this.renderSectionManager.getRenderLists(), this.renderSectionManager.getSectionsWithGlobalEntities());
    }

    public boolean shouldRenderBlockEntity(TileEntity tileEntity, int pass) {
        if (!tileEntity.shouldRenderInPass(pass)) {
            return false;
        }

        var aabb = tileEntity.getRenderBoundingBox();

        if (aabb != TileEntity.INFINITE_EXTENT_AABB && !this.currentViewport.isBoxVisible(aabb.minX, aabb.minY, aabb.minZ, aabb.maxX, aabb.maxY, aabb.maxZ)) {
            return false;
        }
        return true;
    }

    private void getCulledBlockEntities(List<TileEntity> output) {
        SortedRenderLists renderLists = this.renderSectionManager.getRenderLists();
        Iterator<ChunkRenderList> renderListIterator = renderLists.iterator();

        while (renderListIterator.hasNext()) {
            var renderList = renderListIterator.next();

            var renderRegion = renderList.getRegion();
            var renderSectionIterator = renderList.sectionsWithEntitiesIterator();

            if (renderSectionIterator == null) {
                continue;
            }

            while (renderSectionIterator.hasNext()) {
                var renderSectionId = renderSectionIterator.nextByteAsInt();
                var renderSection = renderRegion.getSection(renderSectionId);

                if (renderSection == null) {
                    continue;
                }

                var context = renderSection.getBuiltContext();

                if (!(context instanceof MinecraftBuiltRenderSectionData mcData)) {
                    continue;
                }

                List<TileEntity> blockEntities = mcData.culledBlockEntities;

                if (blockEntities.isEmpty()) {
                    continue;
                }

                output.addAll(blockEntities);
            }
        }
    }

    private void getGlobalBlockEntities(List<TileEntity> output) {
        for (var renderSection : this.renderSectionManager.getSectionsWithGlobalEntities()) {
            var context = renderSection.getBuiltContext();

            if (!(context instanceof MinecraftBuiltRenderSectionData mcData)) {
                continue;
            }

            List<TileEntity> blockEntities = mcData.globalBlockEntities;

            if (blockEntities.isEmpty()) {
                continue;
            }

            output.addAll(blockEntities);
        }
    }

    public void getRenderableBlockEntities(List<TileEntity> output) {
        getCulledBlockEntities(output);
        getGlobalBlockEntities(output);
    }


    // the volume of a section multiplied by the number of sections to be checked at most
    private static final double MAX_ENTITY_CHECK_VOLUME = MegaChunkMetadata.BLOCKS_PER_WR_VOLUME * 15;

    private static boolean isInfiniteExtentsBox(AxisAlignedBB box) {
        return Double.isInfinite(box.minX) || Double.isInfinite(box.minY) || Double.isInfinite(box.minZ) || Double.isInfinite(box.maxX) || Double.isInfinite(box.maxY) ||
               Double.isInfinite(box.maxZ);
    }

    /**
     * Returns whether or not the entity intersects with any visible chunks in the graph.
     *
     * @return True if the entity is visible, otherwise false
     */
    public boolean isEntityVisible(Entity entity) {
        if (!this.useEntityCulling) {
            return true;
        }

        AxisAlignedBB box = entity.getBoundingBox();


        if (isInfiniteExtentsBox(box)) {
            return true;
        }

        // bail on very large entities to avoid checking many sections
        double entityVolume = (box.maxX - box.minX) * (box.maxY - box.minY) * (box.maxZ - box.minZ);
        if (entityVolume > MAX_ENTITY_CHECK_VOLUME) {
            // TODO: do a frustum check instead, even large entities aren't visible if they're outside the frustum
            return true;
        }

        return this.isBoxVisible(box.minX, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ);
    }

    public boolean isBoxVisible(double x1, double y1, double z1, double x2, double y2, double z2) {
        // Boxes outside the valid world height will never map to a rendered chunk
        // Always render these boxes or they'll be culled incorrectly!
        if (y2 < 0.5D || y1 > 255 - 0.5D) {
            return true;
        }

        int minX = PositionUtil.posToSectionCoord(x1 - 0.5D);
        int minY = PositionUtil.posToSectionCoord(y1 - 0.5D);
        int minZ = PositionUtil.posToSectionCoord(z1 - 0.5D);

        int maxX = PositionUtil.posToSectionCoord(x2 + 0.5D);
        int maxY = PositionUtil.posToSectionCoord(y2 + 0.5D);
        int maxZ = PositionUtil.posToSectionCoord(z2 + 0.5D);

        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
                for (int y = minY; y <= maxY; y++) {
                    if (this.renderSectionManager.isSectionVisible(x, y, z)) {
                        return true;
                    }
                }
            }
        }

        return false;
    }

    public String getChunksDebugString() {
        // C: visible/total D: distance
        // TODO: add dirty and queued counts
        return String.format("C: %d/%d D: %d", this.renderSectionManager.getVisibleChunkCount(), this.renderSectionManager.getTotalSections(), this.renderDistance);
    }

    public RenderPassConfiguration<?> getRenderPassConfiguration() {
        return this.renderSectionManager.getRenderPassConfiguration();
    }

    /**
     * Schedules chunk rebuilds for all chunks in the specified block region.
     */
    public void scheduleRebuildForBlockArea(int minX, int minY, int minZ, int maxX, int maxY, int maxZ, boolean important) {
        val THESHIFT = MegaChunkMetadata.BLOCKS_PER_WR_EDGE_BITS;
        this.scheduleRebuildForChunks(minX >> THESHIFT, minY >> THESHIFT, minZ >> THESHIFT, maxX >> THESHIFT, maxY >> THESHIFT, maxZ >> THESHIFT, important);
    }

    /**
     * Schedules chunk rebuilds for all chunks in the specified chunk region.
     */
    public void scheduleRebuildForChunks(int minX, int minY, int minZ, int maxX, int maxY, int maxZ, boolean important) {
        for (int chunkX = minX; chunkX <= maxX; chunkX++) {
            for (int chunkY = minY; chunkY <= maxY; chunkY++) {
                for (int chunkZ = minZ; chunkZ <= maxZ; chunkZ++) {
                    this.scheduleRebuildForChunk(chunkX, chunkY, chunkZ, important);
                }
            }
        }
    }

    /**
     * Schedules a chunk rebuild for the render belonging to the given chunk section position.
     */
    public void scheduleRebuildForChunk(int x, int y, int z, boolean important) {
        this.renderSectionManager.scheduleRebuild(x, y, z, important);
    }

    public Collection<String> getDebugStrings() {
        return this.renderSectionManager.getDebugStrings();
    }

    public boolean isSectionReady(int x, int y, int z) {
        return this.renderSectionManager.isSectionBuilt(x, y, z);
    }
}
