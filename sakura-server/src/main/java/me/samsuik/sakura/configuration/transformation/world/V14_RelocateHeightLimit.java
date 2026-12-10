package me.samsuik.sakura.configuration.transformation.world;

import me.samsuik.sakura.configuration.transformation.ConfigurationTransformations;
import org.spongepowered.configurate.NodePath;
import org.spongepowered.configurate.transformation.ConfigurationTransformation;

import static me.samsuik.sakura.configuration.transformation.ConfigurationTransformations.move;
import static org.spongepowered.configurate.NodePath.path;

public final class V14_RelocateHeightLimit {
    private static final NodePath OLD_PATH = path("cannons", "mechanics", "height-limit");
    private static final NodePath NEW_PATH = path("cannons", "restrictions", "height-limit");

    private static final int VERSION = 14;

    public static void apply(final ConfigurationTransformation.VersionedBuilder builder) {
        builder.addVersion(VERSION, ConfigurationTransformations.transform(OLD_PATH, move(NEW_PATH)));
    }
}
