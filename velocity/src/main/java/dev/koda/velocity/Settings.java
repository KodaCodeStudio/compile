package dev.koda.velocity;

import java.nio.file.*;
import java.io.*;
import java.util.Properties;
import net.fabricmc.loader.api.FabricLoader;

public final class Settings {
    private static final Properties P = new Properties();
    static {
        Path path = FabricLoader.getInstance().getConfigDir().resolve("koda-velocity.properties");
        try {
            if (Files.exists(path)) {
                try (var in = Files.newInputStream(path)) { P.load(in); }
            } else {
                Files.createDirectories(path.getParent());
                Files.writeString(path, """
                    # Server settings. Natural spawning changes farm rates and mob distribution.
                    visibleSpawns=true
                    visibleSpawners=true
                    verticalFov=75
                    aspectPercent=178
                    # Client settings. 100 disables the world render scale pass.
                    scale=75
                    adaptive=false
                    targetFps=60
                    entityWalls=true
                    blockEntityWalls=true
                    particles=true
                    particlesPerFrame=600
                    wallChecksPerFrame=120
                    blockProbesPerFrame=1200
                    prioritizeChunks=true
                    metrics=false
                    """, StandardOpenOption.CREATE_NEW);
            }
        } catch (IOException | IllegalArgumentException ex) {
            System.err.println("Koda Velocity config: " + ex);
        }
    }
    public static boolean flag(String key, boolean fallback) {
        return Boolean.parseBoolean(P.getProperty(key, Boolean.toString(fallback)));
    }
    public static int number(String key, int fallback, int min, int max) {
        try { return Math.clamp(Integer.parseInt(P.getProperty(key,"")),min,max); }
        catch (NumberFormatException e) { return fallback; }
    }
    public static final boolean SPAWNS = flag("visibleSpawns",true);
    public static final boolean SPAWNERS = flag("visibleSpawners",true);
    public static final int FOV = number("verticalFov",75,30,120);
    public static final double ASPECT = number("aspectPercent",178,50,500)/100.0;
}
