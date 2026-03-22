package me.maskittt.nmstest.entities;

import com.mojang.authlib.GameProfile;
import com.mojang.authlib.properties.Property;
import com.mojang.datafixers.util.Pair;
import me.maskittt.nmstest.NMSTest;
import net.minecraft.server.v1_16_R3.*;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.craftbukkit.v1_16_R3.entity.CraftPlayer;
import org.bukkit.craftbukkit.v1_16_R3.inventory.CraftItemStack;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitRunnable;

import javax.net.ssl.HttpsURLConnection;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.lang.reflect.Field;
import java.net.URL;
import java.util.Arrays;

public class EntityGuard extends EntityPlayer {

    public EntityGuard(MinecraftServer nmsServer, WorldServer nmsWorld, GameProfile gameProfile,
                       PlayerInteractManager playerinteractmanager, Player p, String skinNickname) {
        super(nmsServer, nmsWorld, gameProfile, playerinteractmanager);
        Location location = p.getLocation();
        /*Мы будем устанавливать скин, такой сложный код из-за того, что метод
        Bukkit.getPlayerExact(skinNickname) и т.п. не работают вообще, наверно устарели*/
        //Если ник скина задан, то...
        if (!skinNickname.isEmpty()) {
            String uuid = "";
            //Получаем uuid у ника скина
            try {
                HttpsURLConnection connection = (HttpsURLConnection) new URL(
                        "https://api.mojang.com/users/profiles/minecraft/"+skinNickname).openConnection();

                if (connection.getResponseCode() == HttpsURLConnection.HTTP_OK) {
                    BufferedReader bufferedReader = new BufferedReader(new InputStreamReader(connection.getInputStream()));
                    //Говно-код, считывающий uuid
                    bufferedReader.readLine();
                    String reply = bufferedReader.readLine();
                    uuid = reply.substring(10, reply.length()-2);
                    connection.disconnect();
                } else
                    p.sendMessage("NPCPlugin: the player with the nickname for the NPC skin was not found");
            } catch (IOException e) {
                e.printStackTrace();
            }
            //Если uuid считался успешно, то...
            if (!uuid.isEmpty()) {
                /*Подключаемся к базе данных игроков майна. Там, у каждого игрока есть свои
                properties, но по факту только одна - это скин (его текстура и сигнатура).*/
                try {
                    HttpsURLConnection connection = (HttpsURLConnection) new URL(String.format(
                            "https://sessionserver.mojang.com/session/minecraft/profile/%s?unsigned=false", uuid)
                    ).openConnection(); //Ссылка должна иметь uuid без тире

                    if (connection.getResponseCode() == HttpsURLConnection.HTTP_OK) {
                        BufferedReader bufferedReader = new BufferedReader(new InputStreamReader(connection.getInputStream()));
                        //Говно-код, считывающий сначала текстуру, а потом сигнатуру. Можешь зайти на этот сайт и узнать, как они выглядят.
                        for (int i = 0; i < 5; i++)
                            bufferedReader.readLine();
                        String reply = bufferedReader.readLine();
                        String skin = reply.substring(15, reply.length()-2);
                        String reply1 = bufferedReader.readLine();
                        String signature = reply1.substring(19, reply1.length()-1);
                        //Т.к. наш gameProfile изначально не имел вообще никаких properties, мы добавляем ее и, соответственно, скин.
                        gameProfile.getProperties().put("textures", new Property("textures", skin, signature));
                        connection.disconnect();
                    } else
                        System.out.println("NPCPlugin error: "+connection.getResponseCode()+", "+connection.getResponseMessage());
                } catch (IOException e) {
                    e.printStackTrace();
                }
            }
        }

        playerConnection = new PlayerConnection(nmsServer, new NetworkManager(EnumProtocolDirection.CLIENTBOUND), this);

        setLocation(location.getX(), location.getY(), location.getZ(), location.getYaw(), location.getPitch());

        nmsWorld.addEntity(this); //Чтобы его можно было бить и убивать (необязательно)
        //Добавляем npc в список игроков (обязательно)
        PacketPlayOutPlayerInfo playerInfoAdd = new PacketPlayOutPlayerInfo(PacketPlayOutPlayerInfo.EnumPlayerInfoAction.ADD_PLAYER, this);
        //Спавним NPC
        PacketPlayOutNamedEntitySpawn namedEntitySpawn = new PacketPlayOutNamedEntitySpawn(this);
        //Второй слой скина и плащ делаем через DataWatchers, позже объясню
        try {
            Field field = EntityHuman.class.getDeclaredField("bi");
            field.setAccessible(true);
            DataWatcherObject<Byte> datawatcherobject = (DataWatcherObject<Byte>) field.get(null);
            getDataWatcher().set(datawatcherobject, (byte) (0x01 + 0x02 + 0x04 + 0x08 + 0x10 + 0x20 + 0x40));
        } catch (NoSuchFieldException | IllegalAccessException ex) {
            throw new RuntimeException(ex);
        }
        //Метадата для установки DataWatchers
        PacketPlayOutEntityMetadata entityMetadata = new PacketPlayOutEntityMetadata(getId(), getDataWatcher(), true);
        //Изначальное положение бошки у npc такое, какое было у игрока во время ввода комманды, необяз.
        PacketPlayOutEntityHeadRotation headRotation = new PacketPlayOutEntityHeadRotation(this, (byte) ((location.getYaw() * 256f) / 360f));
        //Удаляем из списка игроков
        PacketPlayOutPlayerInfo playerInfoRemove = new PacketPlayOutPlayerInfo(PacketPlayOutPlayerInfo.EnumPlayerInfoAction.REMOVE_PLAYER, this);
        //Скорборды заюзал шобы ник не было видно (даже если он пустой, будет видна полупрозр. палочка)
        ScoreboardTeam team = new ScoreboardTeam(new Scoreboard(), getName());
        team.setNameTagVisibility(ScoreboardTeamBase.EnumNameTagVisibility.NEVER);
        team.getPlayerNameSet().add(getName());

        //Отправляем текущим игрокам пакеты
        for (Player player : Bukkit.getOnlinePlayers()) {
            PlayerConnection connection = ((CraftPlayer) player).getHandle().playerConnection;
            connection.sendPacket(playerInfoAdd);
            connection.sendPacket(namedEntitySpawn);
            connection.sendPacket(entityMetadata);
            //Первый удаляет тиму, второй - заново создает (обязательно)
            connection.sendPacket(new PacketPlayOutScoreboardTeam(team, 1));
            connection.sendPacket(new PacketPlayOutScoreboardTeam(team, 0));

            connection.sendPacket(headRotation);
            org.bukkit.inventory.ItemStack item = new org.bukkit.inventory.ItemStack(org.bukkit.Material.DIAMOND_AXE);
            connection.sendPacket(new PacketPlayOutEntityEquipment(this.getBukkitEntity().getEntityId(), Arrays.asList(
                    Pair.of(EnumItemSlot.MAINHAND, CraftItemStack.asNMSCopy(item)),
                    Pair.of(EnumItemSlot.OFFHAND, CraftItemStack.asNMSCopy(item)),
                    Pair.of(EnumItemSlot.HEAD, CraftItemStack.asNMSCopy(new ItemStack(Material.GOLDEN_HELMET, 1))))));
            //Посылаю пакет с задрежкой, чтобы скин, даже на самом дохлом компе с херовым инетом, успел установиться.
            new BukkitRunnable() {
                @Override
                public void run() {
                    connection.sendPacket(playerInfoRemove);
                }
            }.runTaskLaterAsynchronously(NMSTest.getPlugin(), 200L);
        }
    }
}