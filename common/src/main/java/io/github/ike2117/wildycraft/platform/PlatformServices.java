package io.github.ike2117.wildycraft.platform;

import java.util.ServiceLoader;

public interface PlatformServices {
    PlatformServices INSTANCE = ServiceLoader.load(PlatformServices.class)
            .findFirst()
            .orElseThrow(() -> new IllegalStateException("No PlatformServices implementation found"));

    String loaderName();

    boolean isDevelopmentEnvironment();
}
