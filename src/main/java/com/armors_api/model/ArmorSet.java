package com.armors_api.model;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.annotations.SerializedName;

import java.util.ArrayList;
import java.util.List;

/**
 * 代表一个护甲套装定义。
 * 每个套装有一个唯一 ID，以及头盔/胸甲/护腿/靴子四个槽位的可选物品列表。
 * 玩家需要装备每个非空槽位中的至少一件物品才能视为"穿戴全套"。
 */
public class ArmorSet {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private String id;

    @SerializedName("armors_list")
    private ArmorList armorsList;

    public ArmorSet() {
        this.armorsList = new ArmorList();
    }

    public ArmorSet(String id) {
        this.id = id;
        this.armorsList = new ArmorList();
    }

    public String getId() {
        return id;
    }

    public ArmorList getArmorsList() {
        return armorsList;
    }

    /**
     * 获取指定槽位的物品注册名列表。
     */
    public List<String> getSlotList(ArmorSlot slot) {
        return switch (slot) {
            case HELMET -> armorsList.helmet;
            case CHESTPLATE -> armorsList.chestplate;
            case LEGGINGS -> armorsList.leggings;
            case BOOTS -> armorsList.boots;
        };
    }

    /**
     * 检查玩家在指定槽位穿戴的物品是否匹配此套装。
     * 如果该槽位没有定义任何物品，则视为可选（返回 true）。
     */
    public boolean matchesSlot(ArmorSlot slot, String equippedItemId) {
        List<String> candidates = getSlotList(slot);
        // 空列表 = 该槽位不做要求
        if (candidates.isEmpty()) {
            return true;
        }
        return candidates.contains(equippedItemId);
    }

    /**
     * 向指定槽位添加物品注册名（去重）。
     */
    public boolean addToSlot(ArmorSlot slot, String itemId) {
        List<String> list = getSlotList(slot);
        if (!list.contains(itemId)) {
            list.add(itemId);
            return true;
        }
        return false;
    }

    /**
     * 从指定槽位移除物品注册名。
     * @return true 如果成功移除，false 如果物品不存在
     */
    public boolean removeFromSlot(ArmorSlot slot, String itemId) {
        List<String> list = getSlotList(slot);
        return list.remove(itemId);
    }

    /**
     * 从 JSON 字符串反序列化。
     */
    public static ArmorSet fromJson(String json) {
        return GSON.fromJson(json, ArmorSet.class);
    }

    /**
     * 序列化为 JSON 字符串。
     */
    public String toJson() {
        return GSON.toJson(this);
    }

    /**
     * 护甲列表内部类，对应 JSON 中的 armors_list 字段。
     */
    public static class ArmorList {
        private List<String> helmet = new ArrayList<>();
        private List<String> chestplate = new ArrayList<>();
        private List<String> leggings = new ArrayList<>();
        private List<String> boots = new ArrayList<>();

        public List<String> getHelmet() {
            return helmet;
        }

        public List<String> getChestplate() {
            return chestplate;
        }

        public List<String> getLeggings() {
            return leggings;
        }

        public List<String> getBoots() {
            return boots;
        }
    }

    /**
     * 护甲槽位枚举。
     */
    public enum ArmorSlot {
        HELMET,
        CHESTPLATE,
        LEGGINGS,
        BOOTS;

        public static ArmorSlot fromString(String s) {
            return switch (s.toLowerCase()) {
                case "helmet", "head" -> HELMET;
                case "chestplate", "chest" -> CHESTPLATE;
                case "leggings", "legs" -> LEGGINGS;
                case "boots", "feet" -> BOOTS;
                default -> null;
            };
        }
    }
}
