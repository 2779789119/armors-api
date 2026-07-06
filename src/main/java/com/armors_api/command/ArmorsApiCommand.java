package com.armors_api.command;

import com.armors_api.config.ArmorSetManager;
import com.armors_api.model.ArmorSet;
import com.armors_api.model.ArmorSet.ArmorSlot;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.Collection;

/**
 * /armors_api 指令系统。
 *
 * 子命令:
 * - add <id> <slot>  将玩家当前护甲添加到指定套装
 * - remove <id> <slot> 从套装中移除当前穿戴的护甲
 * - reload           重新加载配置文件
 * - list             列出所有套装
 * - check <id>       检查是否穿戴了指定套装
 */
public class ArmorsApiCommand {

    private static final SuggestionProvider<CommandSourceStack> SLOT_SUGGESTIONS =
            (ctx, builder) -> SharedSuggestionProvider.suggest(
                    new String[]{"all", "helmet", "chestplate", "leggings", "boots"}, builder);

    private static final SuggestionProvider<CommandSourceStack> SET_ID_SUGGESTIONS =
            (ctx, builder) -> {
                Collection<String> ids = ArmorSetManager.getAllSetIds();
                return SharedSuggestionProvider.suggest(ids, builder);
            };

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(
                Commands.literal("armors_api")
                        .requires(source -> source.hasPermission(2))
                        .then(Commands.literal("add")
                                .then(Commands.argument("id", StringArgumentType.word())
                                        .suggests((ctx, builder) ->
                                                SharedSuggestionProvider.suggest(
                                                        ArmorSetManager.getAllSetIds(), builder))
                                        .then(Commands.argument("slot", StringArgumentType.word())
                                                .suggests(SLOT_SUGGESTIONS)
                                                .executes(ArmorsApiCommand::executeAdd))))
                        .then(Commands.literal("reload")
                                .executes(ArmorsApiCommand::executeReload))
                        .then(Commands.literal("list")
                                .executes(ArmorsApiCommand::executeList))
                        .then(Commands.literal("remove")
                                .then(Commands.literal("all_list")
                                        .executes(ArmorsApiCommand::executeRemoveAllSets))
                                .then(Commands.argument("id", StringArgumentType.word())
                                        .suggests(SET_ID_SUGGESTIONS)
                                        .executes(ArmorsApiCommand::executeRemoveSet)
                                        .then(Commands.argument("slot", StringArgumentType.word())
                                                .suggests(SLOT_SUGGESTIONS)
                                                .executes(ArmorsApiCommand::executeRemoveSlot))))
                        .then(Commands.literal("check")
                                .then(Commands.argument("id", StringArgumentType.word())
                                        .suggests(SET_ID_SUGGESTIONS)
                                        .executes(ArmorsApiCommand::executeCheck)))
        );
    }

    /**
     * /armors_api add <id> <slot>
     *
     * slot 可选值:
     *   all        - 将玩家当前穿戴的所有护甲（非空）添加到对应槽位
     *   helmet     - 仅添加头盔
     *   chestplate - 仅添加胸甲
     *   leggings   - 仅添加护腿
     *   boots      - 仅添加靴子
     */
    private static int executeAdd(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        String setId = StringArgumentType.getString(ctx, "id");
        String slotArg = StringArgumentType.getString(ctx, "slot").toLowerCase();
        ServerPlayer player = ctx.getSource().getPlayerOrException();

        // 获取或创建套装
        ArmorSet set = ArmorSetManager.getArmorSet(setId)
                .orElseGet(() -> new ArmorSet(setId));

        int addedCount = 0;
        StringBuilder summary = new StringBuilder();

        if (slotArg.equals("all")) {
            // 添加所有槽位
            for (ArmorSlot slot : ArmorSlot.values()) {
                String itemId = ArmorSetManager.getEquippedItemId(player, slot);
                if (itemId != null) {
                    if (set.addToSlot(slot, itemId)) {
                        addedCount++;
                        summary.append("\n  + [").append(slot.name()).append("] ").append(itemId);
                    }
                }
            }
        } else {
            ArmorSlot slot = ArmorSlot.fromString(slotArg);
            if (slot == null) {
                ctx.getSource().sendFailure(Component.literal(
                        "§c无效槽位: " + slotArg + "，可选: all / helmet / chestplate / leggings / boots"));
                return 0;
            }

            String itemId = ArmorSetManager.getEquippedItemId(player, slot);
            if (itemId == null) {
                ctx.getSource().sendFailure(Component.literal(
                        "§c你没有穿戴 " + slotArg + "！"));
                return 0;
            }

            if (set.addToSlot(slot, itemId)) {
                addedCount++;
                summary.append("\n  + [").append(slot.name()).append("] ").append(itemId);
            } else {
                ctx.getSource().sendFailure(Component.literal(
                        "§e该物品已在套装中: " + itemId));
                return 0;
            }
        }

        final int finalCount = addedCount;
        if (finalCount > 0) {
            ArmorSetManager.saveArmorSet(set);
            final String finalSummary = summary.toString();
            ctx.getSource().sendSuccess(() -> Component.literal(
                    "§a已更新护甲套装 §6" + setId + "§a，新增 " + finalCount + " 件物品:" + finalSummary), true);
        } else {
            ctx.getSource().sendFailure(Component.literal(
                    "§e没有检测到可添加的护甲（可能未穿戴或已存在）"));
        }
        return finalCount;
    }

    /**
     * /armors_api remove all_list
     * 删除所有护甲套装配置。
     */
    private static int executeRemoveAllSets(CommandContext<CommandSourceStack> ctx) {
        int count = ArmorSetManager.deleteAllSets();
        ctx.getSource().sendSuccess(() -> Component.literal(
                "§a已删除全部 §6" + count + " §a个护甲套装"), true);
        return count;
    }

    /**
     * /armors_api remove <id>
     * 删除指定 ID 的整个护甲套装。
     */
    private static int executeRemoveSet(CommandContext<CommandSourceStack> ctx) {
        String setId = StringArgumentType.getString(ctx, "id");

        if (ArmorSetManager.deleteSet(setId)) {
            ctx.getSource().sendSuccess(() -> Component.literal(
                    "§a已删除护甲套装 §6" + setId), true);
            return 1;
        } else {
            ctx.getSource().sendFailure(Component.literal(
                    "§c套装不存在: " + setId));
            return 0;
        }
    }

    /**
     * /armors_api remove <id> <slot>
     *
     * slot 可选值:
     *   all        - 从所有槽位移除玩家当前穿戴的对应护甲
     *   helmet     - 仅从头盔槽位移除
     *   chestplate - 仅从胸甲槽位移除
     *   leggings   - 仅从护腿槽位移除
     *   boots      - 仅从靴子槽位移除
     */
    private static int executeRemoveSlot(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        String setId = StringArgumentType.getString(ctx, "id");
        String slotArg = StringArgumentType.getString(ctx, "slot").toLowerCase();
        ServerPlayer player = ctx.getSource().getPlayerOrException();

        ArmorSet set = ArmorSetManager.getArmorSet(setId).orElse(null);
        if (set == null) {
            ctx.getSource().sendFailure(Component.literal(
                    "§c套装不存在: " + setId));
            return 0;
        }

        int removedCount = 0;
        StringBuilder summary = new StringBuilder();

        if (slotArg.equals("all")) {
            for (ArmorSlot slot : ArmorSlot.values()) {
                String itemId = ArmorSetManager.getEquippedItemId(player, slot);
                if (itemId != null) {
                    if (set.removeFromSlot(slot, itemId)) {
                        removedCount++;
                        summary.append("\n  - [").append(slot.name()).append("] ").append(itemId);
                    }
                }
            }
        } else {
            ArmorSlot slot = ArmorSlot.fromString(slotArg);
            if (slot == null) {
                ctx.getSource().sendFailure(Component.literal(
                        "§c无效槽位: " + slotArg + "，可选: all / helmet / chestplate / leggings / boots"));
                return 0;
            }

            String itemId = ArmorSetManager.getEquippedItemId(player, slot);
            if (itemId == null) {
                ctx.getSource().sendFailure(Component.literal(
                        "§c你没有穿戴 " + slotArg + "！"));
                return 0;
            }

            if (set.removeFromSlot(slot, itemId)) {
                removedCount++;
                summary.append("\n  - [").append(slot.name()).append("] ").append(itemId);
            } else {
                ctx.getSource().sendFailure(Component.literal(
                        "§e该物品不在套装中: " + itemId));
                return 0;
            }
        }

        final int finalCount = removedCount;
        if (finalCount > 0) {
            ArmorSetManager.saveArmorSet(set);
            final String finalSummary = summary.toString();
            ctx.getSource().sendSuccess(() -> Component.literal(
                    "§a已从护甲套装 §6" + setId + "§a 移除 " + finalCount + " 件物品:" + finalSummary), true);
        } else {
            ctx.getSource().sendFailure(Component.literal(
                    "§e没有可移除的护甲（未穿戴或不在此套装中）"));
        }
        return finalCount;
    }

    /**
     * /armors_api reload
     * 重新加载所有配置文件。
     */
    private static int executeReload(CommandContext<CommandSourceStack> ctx) {
        ArmorSetManager.loadAll();
        ctx.getSource().sendSuccess(() -> Component.literal(
                "§a配置文件已重新加载，当前共 §6" + ArmorSetManager.getAllSetIds().size() + " §a个套装"), true);
        return 1;
    }

    /**
     * /armors_api list
     * 列出所有已注册的护甲套装。
     */
    private static int executeList(CommandContext<CommandSourceStack> ctx) {
        Collection<String> ids = ArmorSetManager.getAllSetIds();
        if (ids.isEmpty()) {
            ctx.getSource().sendSuccess(() -> Component.literal("§e暂无已注册的护甲套装"), false);
            return 0;
        }

        StringBuilder sb = new StringBuilder("§a已注册的护甲套装 (" + ids.size() + "):");
        for (String id : ids) {
            ArmorSet set = ArmorSetManager.getArmorSet(id).orElse(null);
            if (set == null) continue;
            sb.append("\n§6  ").append(id);
            for (ArmorSlot slot : ArmorSlot.values()) {
                int count = set.getSlotList(slot).size();
                if (count > 0) {
                    sb.append(" §7| §f").append(slot.name()).append("§7×").append(count);
                }
            }
        }

        String finalMsg = sb.toString();
        ctx.getSource().sendSuccess(() -> Component.literal(finalMsg), false);
        return ids.size();
    }

    /**
     * /armors_api check <id>
     * 检查当前玩家是否穿戴了指定套装。
     */
    private static int executeCheck(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        String setId = StringArgumentType.getString(ctx, "id");
        ServerPlayer player = ctx.getSource().getPlayerOrException();

        if (!ArmorSetManager.getArmorSet(setId).isPresent()) {
            ctx.getSource().sendFailure(Component.literal(
                    "§c套装不存在: " + setId));
            return 0;
        }

        boolean wearing = ArmorSetManager.isWearingFullSet(player, setId);
        if (wearing) {
            ctx.getSource().sendSuccess(() -> Component.literal(
                    "§a✓ 你正在穿戴护甲套装 §6" + setId), false);
        } else {
            // 详细列出缺失的槽位
            ArmorSet set = ArmorSetManager.getArmorSet(setId).get();
            StringBuilder missing = new StringBuilder("§c✗ 未穿戴全套 §6" + setId + "§c，检查结果:");
            for (ArmorSlot slot : ArmorSlot.values()) {
                if (set.getSlotList(slot).isEmpty()) continue;
                String equipped = ArmorSetManager.getEquippedItemId(player, slot);
                boolean ok = set.matchesSlot(slot, equipped != null ? equipped : "");
                missing.append("\n  ").append(ok ? "§a✓" : "§c✗").append(" [").append(slot.name()).append("]");
                if (equipped != null) {
                    missing.append(" 当前: ").append(equipped);
                    if (!ok) {
                        missing.append(" §7需要: ").append(set.getSlotList(slot));
                    }
                } else if (!ok) {
                    missing.append(" §7未穿戴 §7需要: ").append(set.getSlotList(slot));
                }
            }
            final String msg = missing.toString();
            ctx.getSource().sendFailure(Component.literal(msg));
        }
        return wearing ? 1 : 0;
    }
}
