package com.inf1nlty.carpet;

import com.google.common.eventbus.Subscribe;
import net.xiaoyu233.fml.reload.event.CommandRegisterEvent;
import com.inf1nlty.carpet.command.CommandPlayer;
import com.inf1nlty.carpet.command.CommandTick;
import com.inf1nlty.carpet.command.CommandTickHealth;

public class FMLEvents {

    @Subscribe
    public static void register(CommandRegisterEvent event) {
        event.register(new CommandPlayer());
        event.register(new CommandTick());
        event.register(new CommandTickHealth());
    }
}
