package ua.killfx;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/** Обугленная фигура: темнеет, горит и осыпается сверху вниз. Видна только тебе. */
public class Burn {
    private static final List<Body> BODIES = new ArrayList<>();

    private static class Body {
        final ArmorStand stand; final Vec3 pos; int age;
        Body(ArmorStand stand, Vec3 pos) { this.stand = stand; this.pos = pos; }
    }

    static void start(ClientLevel level, Vec3 p) {
        if (BODIES.size() >= 6) return;
        ArmorStand stand = new ArmorStand(level, p.x, p.y, p.z);
        stand.setId(Money.nextId());
        stand.setInvisible(true); // видно только «обугленную» броню и череп
        stand.setNoGravity(true);
        stand.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.WITHER_SKELETON_SKULL));
        dye(stand, 0x7A4A32);
        level.addEntity(stand);
        BODIES.add(new Body(stand, p));
    }

    private static void dye(ArmorStand stand, int color) {
        stand.setItemSlot(EquipmentSlot.CHEST, piece(new ItemStack(Items.LEATHER_CHESTPLATE), color));
        stand.setItemSlot(EquipmentSlot.LEGS, piece(new ItemStack(Items.LEATHER_LEGGINGS), color));
        stand.setItemSlot(EquipmentSlot.FEET, piece(new ItemStack(Items.LEATHER_BOOTS), color));
    }

    private static ItemStack piece(ItemStack stack, int color) {
        stack.set(DataComponents.DYED_COLOR, new DyedItemColor(color));
        return stack;
    }

    static void tick(ClientLevel level) {
        Iterator<Body> it = BODIES.iterator();
        while (it.hasNext()) {
            Body b = it.next();
            int t = ++b.age;
            Vec3 p = b.pos;
            // 1. горит и чернеет
            if (t == 8) dye(b.stand, 0x3A241A);
            if (t == 16) dye(b.stand, 0x1A1210);
            if (t == 24) dye(b.stand, 0x050505);
            if (t < 34) {
                puff(level, t < 24 ? ParticleTypes.FLAME : ParticleTypes.SMOKE, p, 0.9, 1.6, 3);
                if (t % 3 == 0) puff(level, ParticleTypes.LARGE_SMOKE, p, 1.7, 0.4, 1);
            }
            // 2. рассыпается сверху вниз
            if (t == 34) crumble(level, b, EquipmentSlot.HEAD, 1.7);
            if (t == 41) crumble(level, b, EquipmentSlot.CHEST, 1.15);
            if (t == 48) crumble(level, b, EquipmentSlot.LEGS, 0.65);
            if (t == 55) crumble(level, b, EquipmentSlot.FEET, 0.15);
            // 3. пепел
            if (t > 34 && t < 90) puff(level, ParticleTypes.ASH, p, 0.6, 1.4, 6);
            if (t >= 56) {
                level.removeEntity(b.stand.getId(), Entity.RemovalReason.DISCARDED);
                it.remove();
            }
        }
    }

    private static void crumble(ClientLevel level, Body b, EquipmentSlot slot, double height) {
        b.stand.setItemSlot(slot, ItemStack.EMPTY);
        ParticleOptions coal = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.COAL_BLOCK.defaultBlockState());
        ParticleOptions black = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.BLACK_CONCRETE.defaultBlockState());
        puff(level, coal, b.pos, height, 0.4, 14);
        puff(level, black, b.pos, height, 0.4, 14);
        puff(level, ParticleTypes.SMOKE, b.pos, height, 0.3, 6);
        level.playLocalSound(b.pos.x, b.pos.y, b.pos.z, net.minecraft.sounds.SoundEvents.SAND_BREAK,
                net.minecraft.sounds.SoundSource.PLAYERS, 1f, 0.7f, false);
    }

    private static void puff(ClientLevel level, ParticleOptions o, Vec3 p, double height, double spread, int count) {
        int total = Math.max(1, count * Config.quality / 2);
        for (int i = 0; i < total; i++)
            level.addParticle(o, true, true,
                    p.x + (Math.random() - 0.5) * 0.6, p.y + height + (Math.random() - 0.5) * spread,
                    p.z + (Math.random() - 0.5) * 0.6, 0, 0.01, 0);
    }

    static void clear() { BODIES.clear(); }
}
