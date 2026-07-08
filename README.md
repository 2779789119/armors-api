# Armors API - 护甲套装API模组

Minecraft 1.20.1 Forge 护甲套装管理 API。通过 JSON 定义护甲套装，提供指令快速配置，其他模组可通过 API 读取护甲组来给予套装加成。

## JSON 配置格式

配置文件存放在 `config/armors_api/<id>.json`。

```json
{
  "id": "my_armor_set",
  "armors_list": {
    "helmet": ["minecraft:diamond_helmet", "modid:other_helmet"],
    "chestplate": ["minecraft:diamond_chestplate"],
    "leggings": ["minecraft:diamond_leggings"],
    "boots": []
  }
}
```

- `id`: 套装唯一标识符
- `armors_list`: 四个槽位各自的物品注册名列表
- **空列表 = 该槽位可选**（不检查）
- **多条物品 = 穿戴其中任意一件即可**
- 只有所有非空槽位都匹配才视为"穿戴全套"

## 指令

需要权限等级 2（OP）。

| 指令 | 说明 |
|------|------|
| `/armors_api add <id> all` | 将当前穿戴的全部护甲添加到指定套装 |
| `/armors_api add <id> helmet` | 将当前头盔添加到指定套装 |
| `/armors_api add <id> chestplate` | 将当前胸甲添加到指定套装 |
| `/armors_api add <id> leggings` | 将当前护腿添加到指定套装 |
| `/armors_api add <id> boots` | 将当前靴子添加到指定套装 |
| `/armors_api reload` | 重新加载配置文件 |
| `/armors_api list` | 列出所有已注册套装 |
| `/armors_api check <id>` | 检查当前是否穿戴指定套装 |

## 公共 API

其他模组通过 `ArmorSetAPI` 类调用：

```java
import com.armors_api.api.ArmorSetAPI;

// 检查玩家是否穿戴了指定套装
if (ArmorSetAPI.isWearingSet(player, "my_armor_set")) {
    // 给予套装加成
    player.addEffect(new MobEffectInstance(...));
}

// 查找玩家当前匹配的套装
String setId = ArmorSetAPI.findWornSet(player);

// 获取套装数据
ArmorSetAPI.getArmorSet("my_armor_set").ifPresent(set -> {
    // 读取套装配置
});

// 获取所有已注册套装ID
for (String id : ArmorSetAPI.getAllSetIds()) {
    // 遍历
}

// 检查套装是否存在
if (ArmorSetAPI.setExists("my_armor_set")) {
    // ...
}
```

## 代码注册默认套装

通过 `ArmorSetDefaults` 在模组代码中内置默认套装组合。首次启动时自动生成 JSON 配置文件，之后系统始终从 JSON 读取，玩家可手动修改 JSON 来调整套装规则（已存在的 JSON 不会被覆盖）。

```java
import com.armors_api.api.ArmorSetDefaults;
import com.armors_api.model.ArmorSet.ArmorSlot;

// 方式一：Builder 链式调用（推荐）
ArmorSetDefaults.register(
    ArmorSetDefaults.builder()
        .helmet("minecraft:diamond_helmet")
        .chestplate("minecraft:diamond_chestplate")
        .leggings("minecraft:diamond_leggings")
        .boots("minecraft:diamond_boots")
        .build("my_diamond_set")
);

// 方式二：Builder 多材质支持
ArmorSetDefaults.register(
    ArmorSetDefaults.builder()
        .helmet("minecraft:diamond_helmet", "minecraft:netherite_helmet")
        .chestplate("minecraft:diamond_chestplate", "minecraft:netherite_chestplate")
        .leggings("minecraft:diamond_leggings", "minecraft:netherite_leggings")
        .boots("minecraft:diamond_boots", "minecraft:netherite_boots")
        .build("tiered_set")
);

// 方式三：直接传入 ArmorSet 对象
ArmorSet set = new ArmorSet("custom_set");
set.addToSlot(ArmorSlot.HELMET, "minecraft:iron_helmet");
set.addToSlot(ArmorSlot.CHESTPLATE, "minecraft:iron_chestplate");
ArmorSetDefaults.register(set);
```

> **注意**：`ArmorSetDefaults.register()` 应在模组初始化阶段（如 `@Mod` 构造函数或 `FMLCommonSetupEvent`）调用，确保在服务端加载配置之前完成注册。

## KubeJS 集成

在 `startup_scripts` 或 `server_scripts` 中使用：

```javascript
// 注册默认套装（需在 startup_scripts 中调用，确保在服务端加载配置前执行）
let ArmorSetDefaults = Java.loadClass('com.armors_api.api.ArmorSetDefaults')

// 方式一：Builder 链式调用
ArmorSetDefaults.register(
    ArmorSetDefaults.builder()
        .helmet('minecraft:diamond_helmet')
        .chestplate('minecraft:diamond_chestplate')
        .leggings('minecraft:diamond_leggings')
        .boots('minecraft:diamond_boots')
        .build('my_diamond_set')
)

// 方式二：多材质混合
ArmorSetDefaults.register(
    ArmorSetDefaults.builder()
        .helmet('minecraft:diamond_helmet', 'minecraft:netherite_helmet')
        .chestplate('minecraft:diamond_chestplate', 'minecraft:netherite_chestplate')
        .leggings('minecraft:diamond_leggings', 'minecraft:netherite_leggings')
        .boots('minecraft:diamond_boots', 'minecraft:netherite_boots')
        .build('tiered_set')
)

// 查询套装穿戴状态（server_scripts）
ServerEvents.tick(event => {
    const { player } = event
    if (player && player.age % 20 === 0) {
        let ArmorSetAPI = Java.loadClass('com.armors_api.api.ArmorSetAPI')
        if (ArmorSetAPI.isWearingSet(player, 'my_diamond_set')) {
            player.potionEffects.add('minecraft:speed', 20 * 5, 0, false, true)
        }
    }
})
```

## 构建

```bash
./gradlew build
```

输出在 `build/libs/armors_api-1.0.0.jar`。
