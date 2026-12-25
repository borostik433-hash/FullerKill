package ua.killfx;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/** Купюры: видны только тебе, на сервер ничего не отправляется, подобрать их нельзя. */
public class Money {
    private static final List<Bill> BILLS = new ArrayList<>();
    private static int id = -1000000; // отрицательные id не пересекаются с серверными

    private static class Bill {
        final ItemEntity entity; int age;
        Bill(ItemEntity entity) { this.entity = entity; }
    }

    static int nextId() { return id--; }

    static void drop(ClientLevel level, double x, double y, double z) {
        if (BILLS.size() >= 90) return; // лимит ради FPS
        ItemStack stack = new ItemStack(Items.PAPER);
        stack.set(DataComponents.ITEM_MODEL, Identifier.fromNamespaceAndPath("fullerfx", "dollar"));
        ItemEntity entity = new ItemEntity(level, x, y, z, stack,
                (Math.random() - 0.5) * 0.08, 0.05, (Math.random() - 0.5) * 0.08);
        entity.setId(nextId());
        level.addEntity(entity);
        BILLS.add(new Bill(entity));
    }

    static void tick(ClientLevel level) {
        Iterator<Bill> it = BILLS.iterator();
        while (it.hasNext()) {
            Bill b = it.next();
            ItemEntity e = b.entity;
            if (++b.age > 120) { // 6 секунд
                level.removeEntity(e.getId(), Entity.RemovalReason.DISCARDED);
                it.remove();
            } else if (!e.onGround()) { // бумага падает медленно и покачивается
                double sway = Math.sin(b.age * 0.3 + e.getId()) * 0.012;
                e.setDeltaMovement(e.getDeltaMovement().x * 0.95 + sway,
                        Math.max(e.getDeltaMovement().y, -0.07),
                        e.getDeltaMovement().z * 0.95 - sway);
            }
        }
    }

    static void clear() { BILLS.clear(); }
}
