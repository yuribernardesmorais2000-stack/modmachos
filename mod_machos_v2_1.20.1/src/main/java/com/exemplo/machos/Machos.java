package com.exemplo.machos;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.monster.*;
import net.minecraft.world.entity.monster.piglin.Piglin;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.event.entity.living.BabyEntitySpawnEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fml.common.Mod;

@Mod("machos")
public class Machos {
    public Machos() {
        MinecraftForge.EVENT_BUS.addListener(this::galoNaoBotaOvo);
        MinecraftForge.EVENT_BUS.addListener(this::interagir);
        MinecraftForge.EVENT_BUS.addListener(this::soCasal);
    }

    // 50% macho, 50% femea: vem do UUID, entao nunca muda
    public static boolean ehMacho(Entity e) {
        return (e.getUUID().getLeastSignificantBits() & 1L) == 0;
    }

    private void galoNaoBotaOvo(LivingEvent.LivingTickEvent ev) {
        if (ev.getEntity() instanceof Chicken c && ehMacho(c)) c.eggTime = 6000;
    }

    // animais: so nasce filhote de macho + femea
    private void soCasal(BabyEntitySpawnEvent ev) {
        if (ehMacho(ev.getParentA()) != ehMacho(ev.getParentB())) return;
        ev.setCanceled(true);
        if (ev.getParentA() instanceof Animal a) a.resetLove();
        if (ev.getParentB() instanceof Animal b) b.resetLove();
    }

    private void interagir(PlayerInteractEvent.EntityInteract ev) {
        if (!(ev.getTarget() instanceof Mob mob) || ev.getHand() != InteractionHand.MAIN_HAND) return;
        ItemStack item = ev.getItemStack();

        if (mob.getType() == EntityType.COW && ehMacho(mob) && item.is(Items.BUCKET)) {
            ev.setCanceled(true);
            return;
        }
        // mao vazia: mostra o sexo
        if (item.isEmpty()) {
            if (!ev.getLevel().isClientSide)
                ev.getEntity().displayClientMessage(Component.literal(ehMacho(mob) ? "Macho" : "Fêmea"), true);
            return;
        }
        // mobs que nao sao animais (hostis etc.)
        if (mob instanceof Animal || mob instanceof AbstractVillager
                || mob instanceof WitherBoss || mob instanceof EnderDragon
                || mob.isBaby() || !comida(mob, item)) return;

        ev.setCanceled(true);
        ev.setCancellationResult(InteractionResult.sidedSuccess(ev.getLevel().isClientSide));
        if (!(ev.getLevel() instanceof ServerLevel level)) return;

        long agora = level.getGameTime();
        if (mob.getPersistentData().getLong("espera") > agora) return;
        mob.getPersistentData().putLong("amor", agora + 600); // 30 segundos
        mob.setPersistenceRequired();
        if (!ev.getEntity().getAbilities().instabuild) item.shrink(1);
        coracoes(level, mob);

        for (Mob par : level.getEntitiesOfClass(Mob.class, mob.getBoundingBox().inflate(8))) {
            if (par != mob && par.getType() == mob.getType() && ehMacho(par) != ehMacho(mob)
                    && !par.isBaby() && par.getPersistentData().getLong("amor") > agora) {
                nascer(level, mob, par);
                break;
            }
        }
    }

    private void nascer(ServerLevel level, Mob a, Mob b) {
        if (!(a.getType().create(level) instanceof Mob filho)) return;
        filho.moveTo(a.getX(), a.getY(), a.getZ(), a.getYRot(), 0);
        ForgeEventFactory.onFinalizeSpawn(filho, level,
                level.getCurrentDifficultyAt(filho.blockPosition()), MobSpawnType.BREEDING, null, null);
        // so zumbis e piglins tem versao bebe no jogo
        if (filho instanceof Zombie z) z.setBaby(true);
        if (filho instanceof Piglin p) p.setBaby(true);
        filho.setPersistenceRequired();
        level.addFreshEntity(filho);
        coracoes(level, filho);

        for (Mob pai : new Mob[] {a, b}) {
            pai.getPersistentData().remove("amor");
            pai.getPersistentData().putLong("espera", level.getGameTime() + 6000); // 5 minutos
        }
    }

    private boolean comida(Mob m, ItemStack i) {
        if (m instanceof AbstractSkeleton) return i.is(Items.BONE);
        if (m instanceof Spider) return i.is(Items.SPIDER_EYE);
        if (m instanceof Creeper) return i.is(Items.GUNPOWDER);
        if (m instanceof EnderMan) return i.is(Items.ENDER_PEARL);
        return i.is(Items.BEEF) || i.is(Items.PORKCHOP) || i.is(Items.MUTTON)
                || i.is(Items.CHICKEN) || i.is(Items.RABBIT) || i.is(Items.ROTTEN_FLESH);
    }

    private void coracoes(ServerLevel level, Mob m) {
        level.sendParticles(ParticleTypes.HEART, m.getX(), m.getY() + m.getBbHeight(), m.getZ(), 7, 0.4, 0.3, 0.4, 0);
    }
}
