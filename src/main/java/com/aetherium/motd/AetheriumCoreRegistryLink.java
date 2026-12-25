package com.aetherium.motd;

import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.bukkit.plugin.java.JavaPlugin;

import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.List;

/**
 * Optional adapter for the AETHERIUM CORE module registry.
 *
 * CORE owns its API classes in its plugin classloader, so this module deliberately
 * discovers the service reflectively instead of bundling or linking duplicate API classes.
 */
final class AetheriumCoreRegistryLink implements AutoCloseable {
    private static final String CORE_PLUGIN_NAME = "AetheriumCore";
    private static final String MODULE_ID = "aetherium:motd";
    private static final String REQUIRED_CORE_API = "^0.4.0";

    private final JavaPlugin plugin;
    private final Object registry;
    private final Object module;

    private AetheriumCoreRegistryLink(JavaPlugin plugin, Object registry, Object module) {
        this.plugin = plugin;
        this.registry = registry;
        this.module = module;
    }

    static AetheriumCoreRegistryLink connect(JavaPlugin plugin) {
        Plugin core = plugin.getServer().getPluginManager().getPlugin(CORE_PLUGIN_NAME);
        if (core == null || !core.isEnabled()) {
            plugin.getLogger().info("AETHERIUM CORE no está disponible; MOTD funcionará de forma independiente.");
            return null;
        }

        try {
            ClassLoader coreLoader = core.getClass().getClassLoader();
            Class<?> registryType = Class.forName("io.aetherium.api.ModuleRegistry", true, coreLoader);
            RegisteredServiceProvider<?> registration =
                    plugin.getServer().getServicesManager().getRegistration(registryType);
            if (registration == null || registration.getProvider() == null) {
                plugin.getLogger().warning("CORE está activo, pero no publicó ModuleRegistry. MOTD seguirá independiente.");
                return null;
            }

            Object registry = registration.getProvider();
            Class<?> moduleType = Class.forName("io.aetherium.api.AetheriumModule", true, coreLoader);
            Class<?> platformType = Class.forName("io.aetherium.api.ModulePlatform", true, coreLoader);
            Class<?> descriptorType = Class.forName("io.aetherium.api.ModuleDescriptor", true, coreLoader);
            @SuppressWarnings({"rawtypes", "unchecked"})
            Object paperPlatform = Enum.valueOf((Class<? extends Enum>) platformType.asSubclass(Enum.class), "PAPER");
            Constructor<?> descriptorConstructor = descriptorType.getConstructor(
                    String.class, String.class, platformType, String.class, List.class);
            Object descriptor = descriptorConstructor.newInstance(
                    MODULE_ID, plugin.getDescription().getVersion(), paperPlatform, REQUIRED_CORE_API, List.of());

            InvocationHandler handler = (proxy, method, args) -> {
                if (method.getDeclaringClass() == Object.class) {
                    return switch (method.getName()) {
                        case "toString" -> "AETHERIUM-MOTD module provider";
                        case "hashCode" -> System.identityHashCode(proxy);
                        case "equals" -> proxy == (args == null ? null : args[0]);
                        default -> null;
                    };
                }
                return switch (method.getName()) {
                    case "descriptor" -> descriptor;
                    case "onEnable", "onDisable" -> null;
                    default -> throw new UnsupportedOperationException("Método CORE no soportado: " + method.getName());
                };
            };
            Object module = Proxy.newProxyInstance(coreLoader, new Class<?>[]{moduleType}, handler);

            invoke(registry, "register", moduleType, module);
            try {
                invoke(registry, "enableAll");
            } catch (ReflectiveOperationException | RuntimeException failure) {
                try {
                    invoke(registry, "unregister", moduleType, module);
                } catch (ReflectiveOperationException | RuntimeException cleanupFailure) {
                    failure.addSuppressed(cleanupFailure);
                }
                throw failure;
            }

            plugin.getLogger().info("MOTD registrado en AETHERIUM CORE como " + MODULE_ID + ".");
            return new AetheriumCoreRegistryLink(plugin, registry, module);
        } catch (ClassNotFoundException exception) {
            plugin.getLogger().warning("La versión instalada de CORE no expone la API de módulos esperada. MOTD seguirá independiente.");
        } catch (ReflectiveOperationException | LinkageError | RuntimeException exception) {
            plugin.getLogger().warning("No se pudo conectar MOTD con CORE; MOTD seguirá independiente: " + rootMessage(exception));
        }
        return null;
    }

    @Override
    public void close() {
        try {
            invoke(registry, "unregister", module.getClass().getInterfaces()[0], module);
            plugin.getLogger().info("MOTD desconectado de AETHERIUM CORE.");
        } catch (ReflectiveOperationException | RuntimeException exception) {
            plugin.getLogger().warning("No se pudo retirar el registro de MOTD en CORE: " + rootMessage(exception));
        }
    }

    private static Object invoke(Object target, String methodName, Class<?> parameterType, Object argument)
            throws ReflectiveOperationException {
        return invokeMethod(target, methodName, new Class<?>[]{parameterType}, new Object[]{argument});
    }

    private static Object invoke(Object target, String methodName) throws ReflectiveOperationException {
        return invokeMethod(target, methodName, new Class<?>[0], new Object[0]);
    }

    private static Object invokeMethod(Object target, String methodName, Class<?>[] parameterTypes, Object[] args)
            throws ReflectiveOperationException {
        Method method = target.getClass().getMethod(methodName, parameterTypes);
        try {
            return method.invoke(target, args);
        } catch (InvocationTargetException exception) {
            Throwable cause = exception.getCause();
            if (cause instanceof RuntimeException runtime) throw runtime;
            if (cause instanceof Error error) throw error;
            throw new ReflectiveOperationException(cause);
        }
    }

    private static String rootMessage(Throwable throwable) {
        Throwable current = throwable;
        while (current.getCause() != null) current = current.getCause();
        return current.getMessage() == null ? current.getClass().getSimpleName() : current.getMessage();
    }
}
