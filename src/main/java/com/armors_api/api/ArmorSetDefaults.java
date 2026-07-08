package com.armors_api.api;

import com.armors_api.model.ArmorSet;
import com.armors_api.model.ArmorSet.ArmorSlot;

import java.util.*;

/**
 * 默认护甲套装注册 API —— 供开发者在模组代码中内置默认套装组合。
 *
 * <p>通过代码注册的默认套装会在服务端首次启动时自动生成为 JSON 配置文件，
 * 之后系统始终从 JSON 文件读取套装数据。玩家可以手动修改 JSON 文件来调整套装规则，
 * 已存在的 JSON 文件不会被代码覆盖。</p>
 *
 * <h3>使用示例</h3>
 * <pre>{@code
 * // 方式一：使用 Builder
 * ArmorSetDefaults.register(
 *     ArmorSetDefaults.builder()
 *         .helmet("minecraft:diamond_helmet")
 *         .chestplate("minecraft:diamond_chestplate")
 *         .leggings("minecraft:diamond_leggings")
 *         .boots("minecraft:diamond_boots")
 *         .build("my_diamond_set")
 * );
 *
 * // 方式二：直接传入 ArmorSet 对象
 * ArmorSet set = new ArmorSet("custom_set");
 * set.addToSlot(ArmorSlot.HELMET, "minecraft:iron_helmet");
 * set.addToSlot(ArmorSlot.CHESTPLATE, "minecraft:iron_chestplate");
 * ArmorSetDefaults.register(set);
 * }</pre>
 */
public final class ArmorSetDefaults {

    private static final Map<String, ArmorSet> DEFAULTS = new LinkedHashMap<>();

    private ArmorSetDefaults() {
    }

    /**
     * 注册一个默认护甲套装。
     * 如果对应 JSON 文件尚不存在，启动时会自动生成。
     *
     * @param set 要注册的套装对象
     */
    public static void register(ArmorSet set) {
        if (set.getId() == null || set.getId().isEmpty()) {
            throw new IllegalArgumentException("ArmorSet id cannot be null or empty");
        }
        DEFAULTS.put(set.getId(), set);
    }

    /**
     * 使用 Builder 快捷注册一个默认护甲套装。
     *
     * @param id      套装唯一标识符
     * @param builder 已配置好的 Builder
     */
    public static void register(String id, Builder builder) {
        register(builder.build(id));
    }

    /**
     * 获取所有已注册的默认套装（内部使用）。
     */
    static Collection<ArmorSet> getAllDefaults() {
        return Collections.unmodifiableCollection(DEFAULTS.values());
    }

    /**
     * 创建一个新的 Builder 实例。
     */
    public static Builder builder() {
        return new Builder();
    }

    /**
     * 护甲套装 Builder，支持链式调用。
     */
    public static class Builder {

        private final List<String> helmet = new ArrayList<>();
        private final List<String> chestplate = new ArrayList<>();
        private final List<String> leggings = new ArrayList<>();
        private final List<String> boots = new ArrayList<>();

        /** 添加头盔物品（可多次调用累加） */
        public Builder helmet(String... items) {
            Collections.addAll(this.helmet, items);
            return this;
        }

        /** 添加胸甲物品（可多次调用累加） */
        public Builder chestplate(String... items) {
            Collections.addAll(this.chestplate, items);
            return this;
        }

        /** 添加护腿物品（可多次调用累加） */
        public Builder leggings(String... items) {
            Collections.addAll(this.leggings, items);
            return this;
        }

        /** 添加靴子物品（可多次调用累加） */
        public Builder boots(String... items) {
            Collections.addAll(this.boots, items);
            return this;
        }

        /**
         * 构建指定 ID 的 ArmorSet 对象。
         *
         * @param id 套装唯一标识符
         * @return 构建好的 ArmorSet
         */
        public ArmorSet build(String id) {
            ArmorSet set = new ArmorSet(id);
            for (String item : helmet) set.addToSlot(ArmorSlot.HELMET, item);
            for (String item : chestplate) set.addToSlot(ArmorSlot.CHESTPLATE, item);
            for (String item : leggings) set.addToSlot(ArmorSlot.LEGGINGS, item);
            for (String item : boots) set.addToSlot(ArmorSlot.BOOTS, item);
            return set;
        }
    }
}