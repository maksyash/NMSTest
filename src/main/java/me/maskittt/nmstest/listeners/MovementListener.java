package me.maskittt.nmstest.listeners;

import me.maskittt.nmstest.NMSTest;
import net.minecraft.server.v1_16_R3.*;
import org.bukkit.Location;
import org.bukkit.craftbukkit.v1_16_R3.entity.CraftPlayer;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerMoveEvent;

public class MovementListener implements Listener {

    @EventHandler
    public void onPlayerMove(PlayerMoveEvent e){
        Player player = e.getPlayer();
        NMSTest.getPlugin().getNpcs()
                .forEach(npc -> {
                    Location loc = npc.getBukkitEntity().getLocation();
                    loc.setDirection(player.getLocation().subtract(loc).toVector());
                    float yaw = loc.getYaw();
                    float pitch = loc.getPitch();
                    PlayerConnection pc = ((CraftPlayer) player).getHandle().playerConnection;
                    pc.sendPacket(new PacketPlayOutEntityHeadRotation(npc, (byte) ((yaw%360)*256/360)));
                    pc.sendPacket(new PacketPlayOutEntity.PacketPlayOutRelEntityMoveLook(npc.getBukkitEntity().getEntityId(),
                            (short) 0, (short) 0, (short) 0,
                            (byte) ((yaw%360.)*256/360), (byte) ((pitch%360.)*256/360), false));
                });
    }
}