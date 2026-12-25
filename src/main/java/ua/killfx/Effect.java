package ua.killfx;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.*;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

import java.util.concurrent.ThreadLocalRandom;

public enum Effect {
    BURN("Сжигание", "Чернеет и рассыпается в пепел", 1),
    LIGHTNING("Молния", "Настоящая молния и волна искр", 20),
    SOUL("Душа", "Душа улетает по тройной спирали", 45),
    BLOOD("Кровь", "Брызги, дымка и пятна", 16),
    FROST("Лёд", "Тело разлетается на осколки", 24),
    FIRE("Инферно", "Взрыв, огонь и дым", 40),
    MELLSTROY("Меллстрой", "Дождь из долларов", 50);

    public final String title, info;
    public final int duration;

    Effect(String title, String info, int duration) {
        this.title = title; this.info = info; this.duration = duration;
    }

    public void tick(ClientLevel level, Vec3 p, int t) {
        double x = p.x, y = p.y, z = p.z;
        switch (this) {
            case BURN -> {
                sound(level, p, SoundEvents.FIRECHARGE_USE, 1f, 0.6f);
                Burn.start(level, p);
            }
            case LIGHTNING -> {
                if (t == 0 || t == 7) bolt(level, p); // настоящая ванильная молния: вспышка и гром, без урона
                if (t == 0) {
                    ring(level, ParticleTypes.ELECTRIC_SPARK, x, y + 0.1, z, 40, 0.3, 0.6);
                    ring(level, ParticleTypes.CLOUD, x, y + 0.1, z, 24, 0.3, 0.2);
                }
                for (int i = 0; i < n(5); i++)
                    add(level, ParticleTypes.ELECTRIC_SPARK, x + rnd(0.8), y + rnd(1.8), z + rnd(0.8), rnd(0.8), rnd(0.8), rnd(0.8));
                if (t > 6 && t % 2 == 0) add(level, ParticleTypes.SMOKE, x + rnd(0.6), y + 0.1, z + rnd(0.6), 0, 0.05, 0);
            }
            case SOUL -> {
                if (t == 0) {
                    sound(level, p, SoundEvents.BEACON_DEACTIVATE, 0.8f, 1.6f);
                    ring(level, ParticleTypes.SOUL_FIRE_FLAME, x, y + 0.1, z, 32, 0.4, 0.12);
                }
                double a = t * 0.4, r = 0.7 * (1 - t / 60.0), h = y + 0.3 + t * 0.065;
                for (int k = 0; k < 3; k++) {
                    double ak = a + k * Math.PI * 2 / 3;
                    add(level, ParticleTypes.SOUL_FIRE_FLAME, x + Math.cos(ak) * r, h, z + Math.sin(ak) * r, 0, 0.005, 0);
                    add(level, new DustColorTransitionOptions(0x9FF5FF, 0x1B4DFF, 0.8f),
                            x + Math.cos(ak - 0.5) * r, h - 0.25, z + Math.sin(ak - 0.5) * r, 0, 0, 0);
                }
                add(level, ParticleTypes.END_ROD, x + rnd(0.2), h, z + rnd(0.2), rnd(0.02), 0.03, rnd(0.02));
                if (t % 4 == 0) add(level, ParticleTypes.SOUL, x, h, z, 0, 0.06, 0);
                if (t == duration - 1) burst(level, ParticleTypes.END_ROD, x, h, z, 30, 0.25);
            }
            case BLOOD -> {
                ParticleOptions drop = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.REDSTONE_BLOCK.defaultBlockState());
                if (t == 0) {
                    sound(level, p, SoundEvents.PLAYER_HURT, 1f, 0.6f);
                    for (int i = 0; i < n(45); i++)
                        add(level, drop, x + rnd(0.4), y + 0.8 + rnd(0.8), z + rnd(0.4), rnd(4), Math.random() * 2, rnd(4));
                    for (int i = 0; i < n(20); i++)
                        add(level, new DustParticleOptions(0x7A0000, 1.2f + (float) Math.random()),
                                x + rnd(0.9), y + 1 + rnd(0.9), z + rnd(0.9), 0, 0, 0);
                }
                // оседающая дымка и пятна на земле
                if (t < 14) {
                    double r = 0.2 + t * 0.09;
                    for (int i = 0; i < n(3); i++) {
                        double ang = Math.random() * Math.PI * 2, d = Math.random() * r;
                        add(level, new DustParticleOptions(0x4A0000, 1f), x + Math.cos(ang) * d, y + 0.05, z + Math.sin(ang) * d, 0, 0, 0);
                    }
                    add(level, drop, x + rnd(0.5), y + 0.6, z + rnd(0.5), 0, 0, 0);
                }
            }
            case FROST -> {
                if (t == 0) {
                    sound(level, p, SoundEvents.GLASS_BREAK, 1f, 0.7f);
                    sound(level, p, SoundEvents.GLASS_BREAK, 0.8f, 1.5f);
                    ParticleOptions blue = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.BLUE_ICE.defaultBlockState());
                    ParticleOptions ice = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.ICE.defaultBlockState());
                    for (int i = 0; i < n(35); i++) {
                        add(level, blue, x + rnd(0.5), y + 0.9 + rnd(1.6), z + rnd(0.5), rnd(2.5), rnd(2.5), rnd(2.5));
                        add(level, ice, x + rnd(0.5), y + 0.9 + rnd(1.6), z + rnd(0.5), rnd(2.5), rnd(2.5), rnd(2.5));
                    }
                    ring(level, ParticleTypes.SNOWFLAKE, x, y + 0.2, z, 36, 0.3, 0.25);
                    ring(level, ParticleTypes.CLOUD, x, y + 0.1, z, 20, 0.2, 0.1);
                }
                for (int i = 0; i < n(3); i++)
                    add(level, ParticleTypes.SNOWFLAKE, x + rnd(1.6), y + 1 + rnd(1.6), z + rnd(1.6), rnd(0.03), -0.02, rnd(0.03));
            }
            case FIRE -> {
                if (t == 0) {
                    sound(level, p, SoundEvents.GENERIC_EXPLODE.value(), 0.8f, 0.9f);
                    add(level, ParticleTypes.EXPLOSION, x, y + 1, z, 0, 0, 0);
                    ring(level, ParticleTypes.FLAME, x, y + 0.15, z, 40, 0.3, 0.3);
                    burst(level, ParticleTypes.LAVA, x, y + 0.5, z, 10, 0);
                }
                if (t < 20) for (int i = 0; i < n(6); i++)
                    add(level, i % 3 == 0 ? ParticleTypes.SMALL_FLAME : ParticleTypes.FLAME,
                            x + rnd(0.6), y + rnd(0.3), z + rnd(0.6), rnd(0.03), 0.05 + Math.random() * 0.15, rnd(0.03));
                if (t % 3 == 0) add(level, ParticleTypes.LARGE_SMOKE, x + rnd(0.4), y + 1.6, z + rnd(0.4), rnd(0.03), 0.08, rnd(0.03));
                if (t > 16 && t % 4 == 0) add(level, ParticleTypes.CAMPFIRE_COSY_SMOKE, x + rnd(0.5), y + 0.2, z + rnd(0.5), 0, 0.06, 0);
            }
            case MELLSTROY -> {
                if (t == 0) {
                    sound(level, p, SoundEvents.PLAYER_LEVELUP, 1f, 1f);
                    burst(level, ParticleTypes.TOTEM_OF_UNDYING, x, y + 1, z, 40, 0.5);
                }
                if (t % 6 == 0) sound(level, p, SoundEvents.EXPERIENCE_ORB_PICKUP, 0.6f, 0.8f + t / 80f);
                if (t < 30) for (int i = 0; i < n(2); i++)
                    Money.drop(level, x + rnd(1.6), y + 2.6 + rnd(1), z + rnd(1.6));
                add(level, new DustColorTransitionOptions(0xFFF2A0, 0xFFB000, 0.9f), x + rnd(2), y + rnd(2.5), z + rnd(2), 0, 0, 0);
            }
        }
    }

    private static void bolt(ClientLevel level, Vec3 p) {
        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level, EntitySpawnReason.TRIGGERED);
        if (bolt == null) return;
        bolt.setId(Money.nextId());
        bolt.snapTo(p.x, p.y, p.z);
        bolt.setVisualOnly(true);
        level.addEntity(bolt);
    }

    /** ударная волна по кругу */
    private static void ring(ClientLevel l, ParticleOptions o, double x, double y, double z, int count, double radius, double speed) {
        int total = n(count);
        for (int i = 0; i < total; i++) {
            double a = Math.PI * 2 * i / total, cos = Math.cos(a), sin = Math.sin(a);
            add(l, o, x + cos * radius, y, z + sin * radius, cos * speed, 0.01, sin * speed);
        }
    }

    private static void burst(ClientLevel l, ParticleOptions o, double x, double y, double z, int count, double speed) {
        for (int i = 0; i < n(count); i++)
            add(l, o, x + rnd(0.2), y + rnd(0.2), z + rnd(0.2), rnd(speed * 2), rnd(speed * 2), rnd(speed * 2));
    }

    /** случайное число от -s/2 до s/2 */
    private static double rnd(double s) { return (ThreadLocalRandom.current().nextDouble() - 0.5) * s; }

    /** количество частиц с учётом настройки качества */
    private static int n(int base) { return Math.max(1, base * Config.quality / 2); }

    private static void add(ClientLevel l, ParticleOptions o, double x, double y, double z, double vx, double vy, double vz) {
        l.addParticle(o, true, true, x, y, z, vx, vy, vz);
    }

    private static void sound(ClientLevel l, Vec3 p, SoundEvent s, float volume, float pitch) {
        l.playLocalSound(p.x, p.y, p.z, s, SoundSource.PLAYERS, volume, pitch, false);
    }
}
