package com.armors_api;

import com.armors_api.command.ArmorsApiCommand;
import com.armors_api.config.ArmorSetManager;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.server.ServerStartingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod(ArmorsApi.MODID)
public class ArmorsApi {

    public static final String MODID = "armors_api";

    public ArmorsApi() {
        MinecraftForge.EVENT_BUS.register(this);
    }

    /**
     * 服务端启动时加载所有护甲套装配置。
     */
    @SubscribeEvent
    public void onServerStarting(ServerStartingEvent event) {
        ArmorSetManager.loadAll();
    }

    /**
     * 注册 /armors_api 命令。
     */
    @SubscribeEvent
    public void onRegisterCommands(RegisterCommandsEvent event) {
        ArmorsApiCommand.register(event.getDispatcher());
    }
}
