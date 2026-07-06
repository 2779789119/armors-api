package com.armors_api.api;

import com.armors_api.config.ArmorSetManager;
import com.armors_api.model.ArmorSet;
import net.minecraft.world.entity.player.Player;

import java.util.Collection;
import java.util.Optional;

/**
 * 护甲 API 的公共接口 —— 供其他模组调用。
 *
 * 使用示例：
 * <pre>{@code
 * // 检查玩家是否穿戴了指定的护甲套装
 * if (ArmorSetAPI.isWearingSet(player, "my_diamond_set")) {
 *     // 给予套装加成...
 * }
 *
 * // 查找玩家当前穿戴的套装
 * String setId = ArmorSetAPI.findWornSet(player);
 * if (setId != null) {
 *     // 玩家正在穿戴套装: setId
 * }
 * }</pre>
 */
public final class ArmorSetAPI {

    private ArmorSetAPI() {
    }

    /**
     * 检查玩家是否穿戴了指定 ID 的护甲套装的全部必需部件。
     *
     * @param player 要检查的玩家
     * @param setId  护甲套装 ID（对应 JSON 文件中的 id 字段）
     * @return true 如果玩家穿戴了该套装的所有必需护甲
     */
    public static boolean isWearingSet(Player player, String setId) {
        return ArmorSetManager.isWearingFullSet(player, setId);
    }

    /**
     * 查找玩家当前匹配的护甲套装。
     *
     * @param player 要检查的玩家
     * @return 匹配的套装 ID，如果没有则返回 null
     */
    public static String findWornSet(Player player) {
        return ArmorSetManager.findMatchingSet(player);
    }

    /**
     * 获取指定 ID 的护甲套装数据。
     *
     * @param setId 护甲套装 ID
     * @return Optional 包装的 ArmorSet，不存在则为 empty
     */
    public static Optional<ArmorSet> getArmorSet(String setId) {
        return ArmorSetManager.getArmorSet(setId);
    }

    /**
     * 获取所有已注册的护甲套装 ID。
     *
     * @return 所有套装 ID 的不可变集合
     */
    public static Collection<String> getAllSetIds() {
        return ArmorSetManager.getAllSetIds();
    }

    /**
     * 检查指定套装 ID 是否已存在。
     */
    public static boolean setExists(String setId) {
        return ArmorSetManager.getArmorSet(setId).isPresent();
    }
}
