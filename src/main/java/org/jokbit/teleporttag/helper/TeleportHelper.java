package org.jokbit.teleporttag.helper;

import com.mojang.logging.LogUtils;
import net.minecraft.BlockUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.slf4j.Logger;

import java.util.Optional;

public class TeleportHelper {
    private static final Logger LOGGER = LogUtils.getLogger();
    public static final int USE_DURATION = 20; // 2秒
    public static final int COOLDOWN_TICKS = 100; // 5秒
    public static final int MAX_TAG_STACK_SIZE = 16;

    /**
     * 传送实体到对应的下界/主世界坐标
     *
     * @param serverPlayer 要传送的玩家
     */
    public static boolean teleportPlayerToNetherOrBack(ServerPlayer serverPlayer) {
        if (serverPlayer == null || serverPlayer.level().isClientSide()) {
            return false;
        }

        ServerLevel sourceLevel = serverPlayer.serverLevel();

        MinecraftServer server = serverPlayer.server;

        // 检查是否允许下界
        if (!server.isNetherEnabled()) {
            return false;
        }

        if (sourceLevel.dimension() != Level.OVERWORLD && sourceLevel.dimension() != Level.NETHER) {
            return false;
        }

        // 计算目标位置
        double movementFactor = sourceLevel.dimension() == Level.OVERWORLD ? 0.125d : 8d;

        ServerLevel targetLevel = sourceLevel.dimension() == Level.OVERWORLD ?
                server.getLevel(Level.NETHER) : server.getLevel(Level.OVERWORLD);

        if (targetLevel == null) {
            return false;
        }

        BlockPos targetPos = calculateTargetPosition(serverPlayer.position(), movementFactor);

        Direction.Axis axis = (targetPos.getX() & 1) == 0 ? Direction.Axis.X : Direction.Axis.Z;

        // 创建传送门（axis是传送门朝向）
        Optional<BlockUtil.FoundRectangle> portalRect = targetLevel
                .getPortalForcer()
                .createPortal(
                        targetPos,
                        axis // 或 Direction.Axis.Z，决定传送门朝向
                );

        BlockPos spawnPos = getBlockPos(portalRect, axis, targetPos);

        createSafePlatform(targetLevel, spawnPos);
        // 准备传送
        preparePlayerForTeleport(serverPlayer);
        // 在源世界播放效果
        playTeleportEffects(sourceLevel, serverPlayer.blockPosition(), true);

        serverPlayer.teleportTo(
                targetLevel,
                spawnPos.getX(),
                spawnPos.getY(),
                spawnPos.getZ(),
                serverPlayer.getYRot(),
                serverPlayer.getXRot()
        );

        // 在目标世界播放效果
        playTeleportEffects(targetLevel, spawnPos, false);
        // 应用传送后效果
        applyPostTeleportEffects(serverPlayer);

        return true;
    }

    public static boolean backhaul(ServerPlayer player) {
        if (player == null || player.level().isClientSide()) {
            return false;
        }

        try {
            // 1. 获取玩家的重生位置（原版逻辑：优先返回床/重生锚坐标，若无效则返回世界出生点）
            BlockPos respawnPos = player.getRespawnPosition();

            // 获取重生点所在维度（如主世界、下界）
            ResourceKey<Level> respawnDimension = player.getRespawnDimension();

            MinecraftServer server = player.getServer();
            if (server == null) {
                return false;
            }

            // 2. 获取重生点对应的ServerLevel
            ServerLevel respawnLevel = server.getLevel(respawnDimension);
            if (respawnLevel == null) {
                return false;
            }

            // 3. 准备传送并播放效果（复用你现有的方法）
            preparePlayerForTeleport(player);
            playTeleportEffects((ServerLevel) player.level(), player.blockPosition(), true);


            player.teleportTo(respawnLevel,
                    respawnPos != null ? respawnPos.getX() + 0.5 : respawnLevel.getSharedSpawnPos().getX() + 0.5,
                    respawnPos != null ? respawnPos.getY() : respawnLevel.getSharedSpawnPos().getY(),
                    respawnPos != null ? respawnPos.getZ() + 0.5 : respawnLevel.getSharedSpawnPos().getZ() + 0.5,
                    player.getYRot(),
                    player.getXRot()
            );

            // 5. 传送后效果
            BlockPos actualPos = player.blockPosition();
            playTeleportEffects(respawnLevel, actualPos, false);
            applyPostTeleportEffects(player);

            return true;

        } catch (Exception e) {
            return false;
        }
    }

    /**
     * 传送玩家到末地重生平台（完全模拟原版进入末地的逻辑）
     * 会在世界出生点附近（x=100， z=0）创建或传送到5x5的黑曜石平台。
     *
     * @param player 要传送的玩家
     * @return 传送是否成功
     */
    public static boolean teleportPlayerToTheEnd(ServerPlayer player) {
        if (player == null || player.level().isClientSide()) {
            return false;
        }

        try {
            MinecraftServer server = player.getServer();
            if (server == null) {
                return false;
            }

            // 获取末地维度
            ServerLevel endLevel = server.getLevel(Level.END);
            if (endLevel == null) {
                return false;
            }

            // 准备传送
            preparePlayerForTeleport(player);
            ServerLevel sourceLevel = (ServerLevel) player.level();
            playTeleportEffects(sourceLevel, player.blockPosition(), true);

            createEndPlatform(endLevel);

            // 计算平台上的安全生成点（通常是平台中心上方）
            BlockPos safeSpawnPos = ServerLevel.END_SPAWN_POINT;

            // 执行传送
            player.teleportTo(
                    endLevel,
                    safeSpawnPos.getX() + 0.5,
                    safeSpawnPos.getY(),
                    safeSpawnPos.getZ() + 0.5,
                    0.0F, // 面向正东（原版默认朝向）
                    0.0F
            );

            // 播放目标地效果
            playTeleportEffects(endLevel, safeSpawnPos, false);

            return true;

        } catch (Exception e) {
            return false;
        }
    }

    /**
     * 传送玩家到指定位置（支持自定义朝向）
     */
    public static boolean teleportPlayerToPosition(ServerPlayer player, ServerLevel targetLevel,
                                                   BlockPos targetPos, float yaw, float pitch) {

        // 准备传送
        preparePlayerForTeleport(player);

        // 播放源世界效果
        playTeleportEffects((ServerLevel) player.level(), player.blockPosition(), true);

        // 执行传送
        player.teleportTo(
                targetLevel,
                targetPos.getX() + 0.5,
                targetPos.getY(),
                targetPos.getZ() + 0.5,
                yaw,
                pitch
        );

        // 播放目标世界效果
        playTeleportEffects(targetLevel, targetPos, false);
        applyPostTeleportEffects(player);

        return true;
    }

    public static boolean teleportPlayerToDeathLocation(ServerPlayer player) {


        if (player.getLastDeathLocation().isEmpty()) {
            return false;
        }
        GlobalPos deathPos = player.getLastDeathLocation()
                .get();

        // 准备传送
        preparePlayerForTeleport(player);

        // 播放源世界效果
        playTeleportEffects((ServerLevel) player.level(), player.blockPosition(), true);

        ServerLevel targetLevel = player.server.getLevel(deathPos.dimension());

        if (targetLevel == null) {
            return false;
        }

        // 执行传送
        player.teleportTo(
                targetLevel,
                deathPos.pos().getX(),
                deathPos.pos().getY(),
                deathPos.pos().getZ(),
                0.0f,
                0.0f
        );

        // 播放目标世界效果
        playTeleportEffects(targetLevel, deathPos.pos(), false);
        applyPostTeleportEffects(player);

        return true;
    }

    public static boolean teleportPlayerToOtherPlayer(ServerPlayer player, ServerPlayer otherPlayer) {


        if (otherPlayer == null || player == null || player.getUUID().equals(otherPlayer.getUUID())) {
            return false;
        }

        ServerLevel targetLevel = otherPlayer.serverLevel();

        BlockPos targetPos = otherPlayer.blockPosition();

        // 准备传送
        preparePlayerForTeleport(player);

        // 播放源世界效果
        playTeleportEffects((ServerLevel) player.level(), player.blockPosition(), true);

        // 执行传送
        player.teleportTo(
                targetLevel,
                targetPos.getX(),
                targetPos.getY(),
                targetPos.getZ(),
                0.0f,
                0.0f
        );

        // 播放目标世界效果
        playTeleportEffects(targetLevel, targetPos, false);
        applyPostTeleportEffects(player);

        return true;
    }

    /**
     * 直接调用原版创建末地平台的逻辑
     * 这是对原版 ServerLevel.createEndPlatform 方法的安全包装
     */
    private static void createEndPlatform(ServerLevel endLevel) {
        ServerLevel.makeObsidianPlatform(endLevel);
    }

    /**
     * 准备实体进行传送
     */
    private static void preparePlayerForTeleport(ServerPlayer player) {
        // 停止骑乘
        player.stopRiding();

        // 移除所有乘客
        player.ejectPassengers();

        // 重置速度
        player.setDeltaMovement(Vec3.ZERO);
    }

    /**
     * 计算目标位置（考虑坐标比例）
     */
    private static BlockPos calculateTargetPosition(Vec3 sourcePos, double movementFactor) {
        int x = Mth.floor(sourcePos.x * movementFactor);
        int y = Mth.floor(sourcePos.y);
        int z = Mth.floor(sourcePos.z * movementFactor);

        return new BlockPos(x, y, z);
    }

    private static @NotNull BlockPos getBlockPos(Optional<BlockUtil.FoundRectangle> portalRect, Direction.Axis axis, BlockPos targetPos) {
        BlockPos spawnPos;

        if (portalRect.isPresent()) {
            BlockUtil.FoundRectangle rect = portalRect.get();

            // 传送门中心位置（玩家生成位置）
            int spawnX = rect.minCorner.getX() + 1;
            int spawnY = rect.minCorner.getY() + 1; // 站在地面方块上
            int spawnZ = rect.minCorner.getZ() + 1;

            // 根据朝向调整
            if (axis == Direction.Axis.X) {
                spawnX = rect.minCorner.getX() + rect.axis1Size / 2;
            } else {
                spawnZ = rect.minCorner.getZ() + rect.axis2Size / 2;
            }

            spawnPos = new BlockPos(spawnX, spawnY, spawnZ);
        } else {
            spawnPos = new BlockPos(targetPos.getX(), 64, targetPos.getZ());
        }
        return spawnPos;
    }

    /**
     * 创建安全平台
     */
    private static void createSafePlatform(ServerLevel level, BlockPos center) {

        int i = center.getX();
        int j = center.getY() - 2;
        int k = center.getZ();
        BlockPos.betweenClosed(i - 2, j + 1, k - 2, i + 2, j + 4, k + 2).forEach((p_207578_) -> {
            level.setBlockAndUpdate(p_207578_, Blocks.AIR.defaultBlockState());
        });
        BlockPos.betweenClosed(i - 2, j, k - 2, i + 2, j, k + 2).forEach((p_184101_) -> {
            level.setBlockAndUpdate(p_184101_, Blocks.OBSIDIAN.defaultBlockState());
        });
    }

    /**
     * 播放传送效果
     */
    private static void playTeleportEffects(ServerLevel level, BlockPos pos, boolean isSource) {
        // 播放音效
        level.playSound(null, pos,
                SoundEvents.ENDERMAN_TELEPORT, SoundSource.NEUTRAL, 1.0F, 1.0F);

        // 生成粒子效果
        int particleCount = isSource ? 20 : 30;
        for (int i = 0; i < particleCount; i++) {
            double offsetX = (level.random.nextDouble() - 0.5) * 2.0;
            double offsetY = level.random.nextDouble() * 2.0;
            double offsetZ = (level.random.nextDouble() - 0.5) * 2.0;

            level.sendParticles(
                    ParticleTypes.PORTAL,
                    pos.getX() + 0.5,
                    pos.getY() + 1.0,
                    pos.getZ() + 0.5,
                    5, // 每组数量
                    offsetX, offsetY, offsetZ,
                    0.1
            );
        }
    }

    /**
     * 应用传送后效果
     */
    private static void applyPostTeleportEffects(Entity entity) {
        if (entity instanceof ServerPlayer serverPlayer) {
            // 给予伤害抗性
            serverPlayer.addEffect(new MobEffectInstance(
                    MobEffects.DAMAGE_RESISTANCE,
                    60, // 3秒
                    1,
                    false,
                    false,
                    true
            ));
        }

        // 防止实体立即掉落
        entity.setDeltaMovement(Vec3.ZERO);
        entity.fallDistance = 0;
    }
}