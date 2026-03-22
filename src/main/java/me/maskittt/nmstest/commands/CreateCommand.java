package me.maskittt.nmstest.commands;

import com.mojang.authlib.GameProfile;
import me.maskittt.nmstest.NMSTest;
import me.maskittt.nmstest.entities.EntityGuard;
import net.minecraft.server.v1_16_R3.*;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.craftbukkit.v1_16_R3.CraftServer;
import org.bukkit.craftbukkit.v1_16_R3.CraftWorld;
import org.bukkit.entity.Player;

import javax.annotation.ParametersAreNonnullByDefault;
import java.util.UUID;

public class CreateCommand implements CommandExecutor {

    @ParametersAreNonnullByDefault
    @Override
    public boolean onCommand(CommandSender sender, Command command, String label,
                             String[] args) {
        if (sender instanceof Player) {
            Player p = (Player) sender;
            World world = p.getWorld();
            MinecraftServer nmsServer = ((CraftServer) Bukkit.getServer()).getServer();
            WorldServer nmsWorld = ((CraftWorld) world).getHandle();
            //хз че это
            PlayerInteractManager interactManager = new PlayerInteractManager(nmsWorld);
            String NPCnickname = "NPC"; //мы его все равно скроем
            GameProfile gameProfile = new GameProfile(UUID.randomUUID(), NPCnickname);
            EntityGuard npc;
            npc = new EntityGuard(nmsServer, nmsWorld, gameProfile, interactManager, p,
                    args.length == 0 ? "" : args[0]);
            NMSTest.getPlugin().getNpcs().add(npc);
        }
        return true;
    }
}