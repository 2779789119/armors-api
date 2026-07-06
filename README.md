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

## KubeJS 集成

在 `server_scripts` 中使用：

```javascript
ServerEvents.tick(event => {
    const { player } = event
    if (player && player.age % 20 === 0) {
        // 反射调用 API
        let ArmorSetAPI = Java.loadClass('com.armors_api.api.ArmorSetAPI')
        if (ArmorSetAPI.isWearingSet(player, 'my_armor_set')) {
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
