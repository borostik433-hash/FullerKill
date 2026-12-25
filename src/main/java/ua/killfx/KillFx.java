package ua.killfx;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.*;

public class KillFx implements ClientModInitializer {
    private static final List<Active> ACTIVE = new ArrayList<>();
    private static final Set<UUID> DEAD = new HashSet<>();
    private static final Map<UUID, Long> HIT = new HashMap<>();
    private static final Map<UUID, Vec3> LAST = new HashMap<>();
    private static ClientLevel lastLevel;
    private static long ticks;

    private static class Active {
        final Effect effect; final Vec3 pos; int age;
        Active(Effect effect, Vec3 pos) { this.effect = effect; this.pos = pos; }
    }

    public static void play(Effect effect, Vec3 pos) {
        if (ACTIVE.size() < 8) ACTIVE.add(new Active(effect, pos)); // лимит ради FPS
    }

    private static boolean isTarget(Entity e) {
        if (e instanceof Player) return true;
        return Config.mobs && e instanceof LivingEntity && !(e instanceof ArmorStand);
    }

    @Override
    public void onInitializeClient() {
        Config.load();
        KeyMapping key = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "FullerFx меню", InputConstants.Type.KEYSYM, 344, KeyMapping.Category.MISC)); // Right Shift

        AttackEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
            if (level.isClientSide() && isTarget(entity)) {
                HIT.put(entity.getUUID(), ticks);
                LAST.put(entity.getUUID(), entity.position());
            }
            return InteractionResult.PASS;
        });

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (key.consumeClick()) mc.setScreen(new MenuScreen());
            tick(mc);
        });
    }

    private static void tick(Minecraft mc) {
        if (mc.level != lastLevel) {
            lastLevel = mc.level;
            Money.clear(); Burn.clear(); ACTIVE.clear(); DEAD.clear(); HIT.clear(); LAST.clear();
        }
        if (mc.level == null || mc.player == null || mc.isPaused()) return;
        ticks++;
        Money.tick(mc.level);
        Burn.tick(mc.level);

        Map<UUID, LivingEntity> targets = new HashMap<>();
        for (Entity e : mc.level.entitiesForRendering())
            if (e != mc.player && isTarget(e)) targets.put(e.getUUID(), (LivingEntity) e);

        for (LivingEntity p : targets.values()) {
            UUID id = p.getUUID();
            if (!p.isDeadOrDying()) { DEAD.remove(id); continue; }
            if (!DEAD.add(id) || !Config.enabled) continue;
            Long hit = HIT.remove(id);
            if (Config.onlyMine && (hit == null || ticks - hit > 100)) continue; // удар за 5 секунд
            if (Config.effect == Effect.BURN) p.setInvisible(true); // прячем тело под обугленной фигурой
            play(Config.effect, p.position());
        }

        // серверы без экрана смерти: игрока после твоего удара телепортировало, убрало или перевело в наблюдатели
        Iterator<Map.Entry<UUID, Long>> hits = HIT.entrySet().iterator();
        while (hits.hasNext()) {
            Map.Entry<UUID, Long> e = hits.next();
            UUID id = e.getKey();
            if (ticks - e.getValue() > 60) { hits.remove(); LAST.remove(id); continue; }
            LivingEntity p = targets.get(id);
            Vec3 last = LAST.get(id);
            boolean gone = p == null || (p instanceof Player pl && pl.isSpectator()) || p.position().distanceTo(last) > 8;
            if (!gone) { LAST.put(id, p.position()); continue; }
            // только игроки из списка сервера, чтобы выход из игры не считался киллом
            boolean online = mc.getConnection() != null && mc.getConnection().getPlayerInfo(id) != null;
            if (Config.enabled && online && mc.player.position().distanceTo(last) < 32) play(Config.effect, last);
            hits.remove(); LAST.remove(id);
        }

        Iterator<Active> it = ACTIVE.iterator();
        while (it.hasNext()) {
            Active a = it.next();
            a.effect.tick(mc.level, a.pos, a.age++);
            if (a.age >= a.effect.duration) it.remove();
        }
    }
}
