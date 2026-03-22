package me.maskittt.nmstest;

import me.maskittt.nmstest.commands.CreateCommand;
import me.maskittt.nmstest.entities.EntityGuard;
import me.maskittt.nmstest.listeners.MovementListener;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayList;

public final class NMSTest extends JavaPlugin {

    private ArrayList<EntityGuard> npcs = new ArrayList<>();
    private static NMSTest plugin;

    @Override
    public void onEnable() {
        plugin = this;
        getCommand("npc").setExecutor(new CreateCommand());
        getServer().getPluginManager().registerEvents(new MovementListener(), this);
    }

    public ArrayList<EntityGuard> getNpcs() {
        return npcs;
    }

    public static NMSTest getPlugin() {
        return plugin;
    }
}