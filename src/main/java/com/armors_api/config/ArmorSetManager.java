package com.armors_api.config;

import com.armors_api.api.ArmorSetDefaults;
import com.armors_api.model.ArmorSet;
import com.armors_api.model.ArmorSet.ArmorSlot;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fml.loading.FMLPaths;
import net.minecraftforge.registries.ForgeRegistries;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

/**
 * 护甲套装管理器 —— 负责 JSON 文件的加载、保存和运行时的套装查询。
 *
 * JSON 文件存储在 config/armors_api/ 目录下，
 * 每个文件对应一个护甲套装，文件名为 {id}.json。
 */
public class ArmorSetManager {

    private static final Path CONFIG_DIR = FMLPaths.CONFIGDIR.get().resolve("armors_api");

    /** 所有已加载的套装，key = 套装 ID */
    private static final Map<String, ArmorSet> ARMOR_SETS = new LinkedHashMap<>();

    /**
     * 加载所有 JSON 配置文件。
     */
    public static void loadAll() {
        ARMOR_SETS.clear();

        try {
            Files.createDirectories(CONFIG_DIR);
        } catch (IOException e) {
            throw new RuntimeException("无法创建 config/armors_api 目录", e);
        }

        // 将代码中注册的默认套装生成为 JSON 配置文件（仅当文件不存在时）
        generateDefaults();

        try (DirectoryStream<Path> stream = Files.newDirectoryStream(CONFIG_DIR, "*.json")) {
            for (Path path : stream) {
                try {
                    String json = Files.readString(path, StandardCharsets.UTF_8);
                    ArmorSet set = ArmorSet.fromJson(json);

                    if (set.getId() == null || set.getId().isEmpty()) {
                        System.err.println("[ArmorsAPI] 跳过无效文件 (缺少 id): " + path.getFileName());
                        continue;
                    }

                    // 确保文件名与 ID 一致
                    String expectedFileName = set.getId() + ".json";
                    if (!path.getFileName().toString().equals(expectedFileName)) {
                        System.err.println("[ArmorsAPI] 警告: 文件名与 id 不匹配: "
                                + path.getFileName() + " (id=" + set.getId() + ")");
                    }

                    ARMOR_SETS.put(set.getId(), set);
                    System.out.println("[ArmorsAPI] 已加载护甲套装: " + set.getId());
                } catch (Exception e) {
                    System.err.println("[ArmorsAPI] 解析文件失败: " + path.getFileName() + " - " + e.getMessage());
                }
            }
        } catch (IOException e) {
            System.err.println("[ArmorsAPI] 读取配置目录失败: " + e.getMessage());
        }

        System.out.println("[ArmorsAPI] 共加载 " + ARMOR_SETS.size() + " 个护甲套装");
    }

    /**
     * 将 {@link ArmorSetDefaults} 中注册的默认套装生成为 JSON 配置文件。
     * 仅当对应 JSON 文件尚不存在时才会生成，已存在的文件不会被覆盖，
     * 以此保证玩家手动修改的配置不会丢失。
     */
    private static void generateDefaults() {
        for (ArmorSet defaultSet : ArmorSetDefaults.getAllDefaults()) {
            Path filePath = CONFIG_DIR.resolve(defaultSet.getId() + ".json");
            if (Files.exists(filePath)) {
                continue; // 已存在，不覆盖玩家的修改
            }
            try {
                Files.writeString(filePath, defaultSet.toJson(), StandardCharsets.UTF_8);
                System.out.println("[ArmorsAPI] 已生成默认套装配置: " + defaultSet.getId());
            } catch (IOException e) {
                System.err.println("[ArmorsAPI] 生成默认配置失败: " + defaultSet.getId() + " - " + e.getMessage());
            }
        }
    }

    /**
     * 获取指定 ID 的护甲套装。
     */
    public static Optional<ArmorSet> getArmorSet(String id) {
        return Optional.ofNullable(ARMOR_SETS.get(id));
    }

    /**
     * 获取所有已注册的套装 ID。
     */
    public static Collection<String> getAllSetIds() {
        return Collections.unmodifiableCollection(ARMOR_SETS.keySet());
    }

    /**
     * 检查玩家是否穿戴了指定套装的全部必需护甲。
     *
     * 逻辑：对于套装中定义的每个槽位（非空列表），
     * 玩家必须穿戴该槽位中定义的任意一件物品；
     * 未定义物品的槽位视为可选。
     */
    public static boolean isWearingFullSet(Player player, String setId) {
        ArmorSet set = ARMOR_SETS.get(setId);
        if (set == null) return false;

        return checkSlot(player, EquipmentSlot.HEAD, set, ArmorSlot.HELMET)
                && checkSlot(player, EquipmentSlot.CHEST, set, ArmorSlot.CHESTPLATE)
                && checkSlot(player, EquipmentSlot.LEGS, set, ArmorSlot.LEGGINGS)
                && checkSlot(player, EquipmentSlot.FEET, set, ArmorSlot.BOOTS);
    }

    /**
     * 查找玩家当前穿戴的护甲套装（返回第一个匹配的套装 ID）。
     * 如果没有匹配任何套装则返回 null。
     */
    public static String findMatchingSet(Player player) {
        for (ArmorSet set : ARMOR_SETS.values()) {
            if (isWearingFullSet(player, set.getId())) {
                return set.getId();
            }
        }
        return null;
    }

    private static boolean checkSlot(Player player, EquipmentSlot equipmentSlot, ArmorSet set, ArmorSlot armorSlot) {
        List<String> candidates = set.getSlotList(armorSlot);
        // 空列表 = 该槽位可选，不检查
        if (candidates.isEmpty()) {
            return true;
        }

        ItemStack equipped = player.getItemBySlot(equipmentSlot);
        if (equipped.isEmpty()) {
            return false;
        }

        ResourceLocation equippedId = ForgeRegistries.ITEMS.getKey(equipped.getItem());
        if (equippedId == null) return false;

        return candidates.contains(equippedId.toString());
    }

    /**
     * 保存（创建或更新）一个护甲套装 JSON 文件。
     */
    public static void saveArmorSet(ArmorSet set) {
        try {
            Files.createDirectories(CONFIG_DIR);
            Path filePath = CONFIG_DIR.resolve(set.getId() + ".json");
            Files.writeString(filePath, set.toJson(), StandardCharsets.UTF_8);
            ARMOR_SETS.put(set.getId(), set);
            System.out.println("[ArmorsAPI] 已保存护甲套装: " + set.getId());
        } catch (IOException e) {
            System.err.println("[ArmorsAPI] 保存失败: " + set.getId() + " - " + e.getMessage());
        }
    }

    /**
     * 删除指定 ID 的护甲套装（从内存和磁盘）。
     * @return true 如果存在并已删除
     */
    public static boolean deleteSet(String id) {
        ArmorSet removed = ARMOR_SETS.remove(id);
        if (removed != null) {
            try {
                Path filePath = CONFIG_DIR.resolve(id + ".json");
                Files.deleteIfExists(filePath);
                System.out.println("[ArmorsAPI] 已删除护甲套装: " + id);
            } catch (IOException e) {
                System.err.println("[ArmorsAPI] 删除文件失败: " + id + " - " + e.getMessage());
            }
            return true;
        }
        return false;
    }

    /**
     * 删除所有护甲套装。
     * @return 删除的数量
     */
    public static int deleteAllSets() {
        int count = ARMOR_SETS.size();
        for (String id : ARMOR_SETS.keySet().toArray(new String[0])) {
            deleteSet(id);
        }
        System.out.println("[ArmorsAPI] 已删除全部 " + count + " 个护甲套装");
        return count;
    }

    /**
     * 获取玩家当前穿戴的物品注册名。
     */
    public static String getEquippedItemId(Player player, ArmorSlot slot) {
        EquipmentSlot equipmentSlot = switch (slot) {
            case HELMET -> EquipmentSlot.HEAD;
            case CHESTPLATE -> EquipmentSlot.CHEST;
            case LEGGINGS -> EquipmentSlot.LEGS;
            case BOOTS -> EquipmentSlot.FEET;
        };

        ItemStack stack = player.getItemBySlot(equipmentSlot);
        if (stack.isEmpty()) return null;

        ResourceLocation id = ForgeRegistries.ITEMS.getKey(stack.getItem());
        return id != null ? id.toString() : null;
    }
}
