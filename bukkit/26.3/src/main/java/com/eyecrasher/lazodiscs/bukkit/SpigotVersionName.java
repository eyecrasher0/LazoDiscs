package com.eyecrasher.lazodiscs.bukkit;

import com.eyecrasher.lazodiscs.LazoDiscs;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Modifier;
import java.lang.reflect.Proxy;
import org.bukkit.Bukkit;

/**
 * Recent Spigot 1.21.11 builds call themselves "1.21.11 Unobfuscated". Plasmo Voice reads the text after
 * the last space as the version and fails to start, so give the server its plain version name.
 */
public final class SpigotVersionName {
    private static final String SUFFIX = " Unobfuscated";

    private SpigotVersionName() {}

    /** Call from onLoad: Plasmo Voice reads the version while it is enabled. */
    public static void normalize() {
        if (!Bukkit.getVersion().endsWith(SUFFIX + ")")) return;
        try {
            for (Field field : Class.forName("net.minecraft.SharedConstants").getDeclaredFields()) {
                Class<?> type = field.getType();
                if (!Modifier.isStatic(field.getModifiers()) || !type.isInterface()
                        || !type.getName().equals("net.minecraft.WorldVersion")) continue;
                field.setAccessible(true);
                Object original = field.get(null);
                field.set(null, Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[] {type},
                        (proxy, method, arguments) -> {
                            try {
                                Object value = method.invoke(original, arguments);
                                return value instanceof String text && text.endsWith(SUFFIX)
                                        ? text.substring(0, text.length() - SUFFIX.length()) : value;
                            } catch (InvocationTargetException error) {
                                throw error.getCause();
                            }
                        }));
                return;
            }
            throw new NoSuchFieldException("net.minecraft.WorldVersion");
        } catch (ReflectiveOperationException | RuntimeException error) {
            LazoDiscs.LOGGER.warn("Could not correct the server version name, Plasmo Voice may not start: {}",
                    error.toString());
        }
    }
}
