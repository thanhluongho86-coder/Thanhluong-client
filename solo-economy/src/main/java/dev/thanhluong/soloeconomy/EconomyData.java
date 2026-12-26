package dev.thanhluong.soloeconomy;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.WorldSavePath;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Set;
import java.util.Map;
import java.util.UUID;

/** Per-world economy storage. The JSON file lives inside the world's save folder. */
public final class EconomyData {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final String FILE_NAME = "solo-economy.json";
    private final Map<String, Long> balances = new HashMap<>();
    private final Map<String, Long> playTicks = new HashMap<>();
    private final Set<String> welcomed = new HashSet<>();
    private final Map<String, HomeData> homes = new HashMap<>();

    public static final class HomeData {
        public String dimension;
        public double x, y, z;
        public float yaw, pitch;
        public HomeData() {}
        public HomeData(String dimension, double x, double y, double z, float yaw, float pitch) {
            this.dimension = dimension; this.x = x; this.y = y; this.z = z; this.yaw = yaw; this.pitch = pitch;
        }
    }
    public HomeData home(UUID id) { return homes.get(id.toString()); }
    public void setHome(UUID id, HomeData home) { homes.put(id.toString(), home); }
    public boolean removeHome(UUID id) { return homes.remove(id.toString()) != null; }

    public long balance(UUID id) { return balances.getOrDefault(id.toString(), 500L); }
    public void setBalance(UUID id, long value) { balances.put(id.toString(), Math.max(0L, value)); }
    public boolean charge(UUID id, long amount) {
        if (amount < 0 || balance(id) < amount) return false;
        setBalance(id, balance(id) - amount);
        return true;
    }
    public void credit(UUID id, long amount) {
        if (amount > 0) setBalance(id, Math.addExact(balance(id), amount));
    }
    public long playTicks(UUID id) { return playTicks.getOrDefault(id.toString(), 0L); }
    public void addPlayTick(UUID id) { playTicks.merge(id.toString(), 1L, Long::sum); }
    public boolean markWelcomed(UUID id) { return welcomed.add(id.toString()); }

    public static EconomyData load(MinecraftServer server) {
        Path file = server.getSavePath(WorldSavePath.ROOT).resolve(FILE_NAME);
        if (Files.exists(file)) {
            try {
                EconomyData loaded = GSON.fromJson(Files.readString(file), EconomyData.class);
                if (loaded != null) return loaded;
            } catch (Exception e) {
                SoloEconomy.LOGGER.error("Could not load Solo Economy data; starting with defaults.", e);
            }
        }
        return new EconomyData();
    }

    public void save(MinecraftServer server) {
        Path file = server.getSavePath(WorldSavePath.ROOT).resolve(FILE_NAME);
        try {
            Files.createDirectories(file.getParent());
            Files.writeString(file, GSON.toJson(this));
        } catch (IOException e) {
            SoloEconomy.LOGGER.error("Could not save Solo Economy data.", e);
        }
    }
}
