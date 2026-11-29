package com.example.waypoints;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;

import java.util.LinkedHashMap;
import java.util.Map;

public class WaypointClient implements ClientModInitializer {
    private static final Map<String, BlockPos> POINTS = new LinkedHashMap<>();
    private static final String[] RIGHT = {"↑", "↗", "→", "↘", "↓"};
    private static final String[] LEFT = {"↑", "↖", "←", "↙", "↓"};

    private static int hudX = 10;
    private static int hudY = 50;

    @Override
    public void onInitializeClient() {
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
            dispatcher.register(ClientCommandManager.literal("wp")
                .then(ClientCommandManager.literal("add")
                    .then(ClientCommandManager.argument("name", StringArgumentType.word())
                        .executes(ctx -> {
                            String name = StringArgumentType.getString(ctx, "name");
                            BlockPos pos = ctx.getSource().getPlayer().getBlockPos();
                            save(ctx.getSource(), name, pos);
                            return 1;
                        })
                        .then(ClientCommandManager.argument("x", IntegerArgumentType.integer())
                            .then(ClientCommandManager.argument("y", IntegerArgumentType.integer())
                                .then(ClientCommandManager.argument("z", IntegerArgumentType.integer())
                                    .executes(ctx -> {
                                        String name = StringArgumentType.getString(ctx, "name");
                                        BlockPos pos = new BlockPos(
                                            IntegerArgumentType.getInteger(ctx, "x"),
                                            IntegerArgumentType.getInteger(ctx, "y"),
                                            IntegerArgumentType.getInteger(ctx, "z"));
                                        save(ctx.getSource(), name, pos);
                                        return 1;
                                    }))))))
                .then(ClientCommandManager.literal("remove")
                    .then(ClientCommandManager.argument("name", StringArgumentType.word())
                        .executes(ctx -> {
                            String name = StringArgumentType.getString(ctx, "name");
                            boolean ok = POINTS.remove(name) != null;
                            ctx.getSource().sendFeedback(Text.literal(
                                ok ? "Метка удалена: " + name : "Нет метки: " + name));
                            return 1;
                        })))
                .then(ClientCommandManager.literal("list")
                    .executes(ctx -> {
                        if (POINTS.isEmpty()) {
                            ctx.getSource().sendFeedback(Text.literal("Меток нет"));
                        }
                        for (Map.Entry<String, BlockPos> e : POINTS.entrySet()) {
                            BlockPos p = e.getValue();
                            ctx.getSource().sendFeedback(Text.literal(
                                e.getKey() + ": " + p.getX() + " " + p.getY() + " " + p.getZ()));
                        }
                        return 1;
                    }))
                .then(ClientCommandManager.literal("pos")
                    .then(ClientCommandManager.argument("x", IntegerArgumentType.integer(0))
                        .then(ClientCommandManager.argument("y", IntegerArgumentType.integer(0))
                            .executes(ctx -> {
                                hudX = IntegerArgumentType.getInteger(ctx, "x");
                                hudY = IntegerArgumentType.getInteger(ctx, "y");
                                ctx.getSource().sendFeedback(Text.literal(
                                    "Позиция: " + hudX + " " + hudY));
                                return 1;
                            }))))));

        HudRenderCallback.EVENT.register((context, tickCounter) -> {
            MinecraftClient mc = MinecraftClient.getInstance();
            if (mc.player == null || mc.options.hudHidden) return;
            int y = hudY;
            for (Map.Entry<String, BlockPos> e : POINTS.entrySet()) {
                BlockPos p = e.getValue();
                double dx = p.getX() + 0.5 - mc.player.getX();
                double dz = p.getZ() + 0.5 - mc.player.getZ();
                int dist = (int) Math.sqrt(dx * dx + dz * dz);
                double target = Math.toDegrees(Math.atan2(-dx, dz));
                double rel = MathHelper.wrapDegrees(target - mc.player.getYaw());
                String text = arrowFor(rel) + " " + e.getKey() + " " + dist + " м";
                int x = mc.getWindow().getScaledWidth() - mc.textRenderer.getWidth(text) - hudX;
                context.drawTextWithShadow(mc.textRenderer, text, x, y, 0xFFFFFF);
                y += 12;
            }
        });
    }

    private static void save(FabricClientCommandSource src, String name, BlockPos pos) {
        POINTS.put(name, pos);
        src.sendFeedback(Text.literal("Метка " + name + ": "
            + pos.getX() + " " + pos.getY() + " " + pos.getZ()));
    }

    private static String arrowFor(double rel) {
        int idx = (int) Math.round(Math.abs(rel) / 45.0);
        if (idx > 4) idx = 4;
        return rel >= 0 ? RIGHT[idx] : LEFT[idx];
    }
}
