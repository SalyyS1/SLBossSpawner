package dev.salyvn.slBossSpawner.boss;

import io.lumine.mythic.core.mobs.ActiveMob;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;

import javax.annotation.Nullable;

/**
 * Safely access Bukkit entity and health attributes from MythicMobs ActiveMob.
 * Prevents NPE when entity is unloaded, despawned, or executor is null, and avoids
 * version-specific Attribute enum field differences across Paper 1.21.0 through 26.1+.
 */
public final class BossEntityHelper {
    private static final Attribute MAX_HEALTH_ATTRIBUTE = resolveMaxHealthAttribute();

    private BossEntityHelper() {}

    @Nullable
    public static Entity getBukkitEntity(@Nullable ActiveMob mob) {
        if (mob == null) return null;
        var executor = mob.getEntity();
        if (executor == null) return null;
        Entity entity = executor.getBukkitEntity();
        if (entity == null || !entity.isValid() || entity.isDead()) return null;
        return entity;
    }

    public static double getHealth(@Nullable Entity entity) {
        if (entity instanceof LivingEntity living) {
            return Math.max(0.0, living.getHealth());
        }
        return 0.0;
    }

    public static double getMaxHealth(@Nullable Entity entity) {
        if (entity instanceof LivingEntity living) {
            if (MAX_HEALTH_ATTRIBUTE != null) {
                AttributeInstance attr = living.getAttribute(MAX_HEALTH_ATTRIBUTE);
                if (attr != null && attr.getValue() > 0.0) {
                    return attr.getValue();
                }
            }
            return Math.max(0.0, living.getHealth());
        }
        return 0.0;
    }

    @Nullable
    private static Attribute resolveMaxHealthAttribute() {
        Attribute attr = Registry.ATTRIBUTE.get(NamespacedKey.minecraft("max_health"));
        if (attr != null) return attr;
        return Registry.ATTRIBUTE.get(NamespacedKey.minecraft("generic.max_health"));
    }
}
