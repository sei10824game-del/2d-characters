package com.example.battlemobs;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.item.*;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.*;

@Mod(BattleMobs.ID)
public class BattleMobs {
    public static final String ID = "battlemobs";
    static final DeferredRegister<EntityType<?>> ENT = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, ID);
    static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, ID);
    static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, ID);

    static <T extends Entity> RegistryObject<EntityType<T>> reg(String n, EntityType.EntityFactory<T> f, float w, float h, int track) {
        return ENT.register(n, () -> EntityType.Builder.of(f, MobCategory.MISC).sized(w, h).clientTrackingRange(track).updateInterval(1).build(ID + ":" + n));
    }
    public static final RegistryObject<EntityType<ShogiMob>> SHOGI = reg("shogi", ShogiMob::new, .9f, .5f, 10);
    public static final RegistryObject<EntityType<WeaponBall>> BALL = reg("weapon_ball", WeaponBall::new, .9f, .9f, 10);
    public static final RegistryObject<EntityType<AgarCell>> AGAR = reg("agar_cell", AgarCell::new, 1f, 1f, 16);
    public static final RegistryObject<EntityType<AgarPellet>> PELLET = reg("agar_pellet", AgarPellet::new, .3f, .3f, 8);
    public static final RegistryObject<EntityType<SlitherMob>> SLITHER = reg("slither", SlitherMob::new, .8f, .8f, 16);
    public static final RegistryObject<EntityType<ArrasMob>> ARRAS = reg("arras", ArrasMob::new, .9f, .7f, 16);
    public static final RegistryObject<EntityType<BProj>> PROJ = reg("projectile", BProj::new, .3f, .3f, 10);
    public static final RegistryObject<Item> CARD = ITEMS.register("spawn_card", SpawnCard::new);
    public static final RegistryObject<CreativeModeTab> TAB = TABS.register("main", () -> CreativeModeTab.builder()
        .title(Component.literal("Battle Mobs")).icon(() -> new ItemStack(CARD.get()))
        .displayItems((p, out) -> {
            for (String fam : Spawn.FAMILIES) for (String v : Spawn.variants(fam)) {
                int n = fam.equals("arras") ? (ArrasForms.get(v).defTeam >= 0 ? 1 : 4) : Spawn.teams(fam);
                for (int t = 0; t < n; t++) out.accept(SpawnCard.of(fam, v, t));
            }
        }).build());

    public BattleMobs() {
        var bus = FMLJavaModLoadingContext.get().getModEventBus();
        ENT.register(bus); ITEMS.register(bus); TABS.register(bus);
        bus.addListener(this::attrs);
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(this);
    }

    void attrs(EntityAttributeCreationEvent e) {
        e.put(SHOGI.get(), ShogiMob.attrs().build()); e.put(BALL.get(), WeaponBall.attrs().build()); e.put(AGAR.get(), AgarCell.attrs().build());
        e.put(SLITHER.get(), SlitherMob.attrs().build()); e.put(ARRAS.get(), ArrasMob.attrs().build());
    }

    /** Every vanilla/other-mod mob that can attack (has an attack attribute) now hunts our mobs; sheep etc. stay passive. */
    @SubscribeEvent public void join(EntityJoinLevelEvent e) {
        if (e.getLevel().isClientSide || !(e.getEntity() instanceof Mob m) || m instanceof BMob) return;
        if (m.getAttributes().hasAttribute(Attributes.ATTACK_DAMAGE)) m.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(m, BMob.class, true));
    }

    @SubscribeEvent public void death(LivingDeathEvent e) {
        if (e.getSource().getEntity() instanceof BMob b && b != e.getEntity()) b.onKill(e.getEntity());
    }

    @SubscribeEvent public void cmd(RegisterCommandsEvent e) {
        e.getDispatcher().register(Commands.literal("bm").requires(s -> s.hasPermission(2))
            .then(Commands.argument("family", StringArgumentType.word()).suggests((c, b) -> SharedSuggestionProvider.suggest(Spawn.FAMILIES, b))
            .then(Commands.argument("variant", StringArgumentType.word()).suggests((c, b) -> SharedSuggestionProvider.suggest(Spawn.variants(StringArgumentType.getString(c, "family")), b))
                .executes(c -> run(c.getSource(), StringArgumentType.getString(c, "family"), StringArgumentType.getString(c, "variant"), 0, 1))
                .then(Commands.argument("team", IntegerArgumentType.integer(0, 3))
                    .executes(c -> run(c.getSource(), StringArgumentType.getString(c, "family"), StringArgumentType.getString(c, "variant"), IntegerArgumentType.getInteger(c, "team"), 1))
                .then(Commands.argument("count", IntegerArgumentType.integer(1, 50))
                    .executes(c -> run(c.getSource(), StringArgumentType.getString(c, "family"), StringArgumentType.getString(c, "variant"), IntegerArgumentType.getInteger(c, "team"), IntegerArgumentType.getInteger(c, "count"))))))));
    }
    static int run(CommandSourceStack s, String fam, String var, int team, int n) {
        if (!Spawn.variants(fam).contains(var.toLowerCase())) { s.sendFailure(Component.literal("unknown variant")); return 0; }
        for (int i = 0; i < n; i++) {
            Entity en = Spawn.make(s.getLevel(), fam, var, team); if (en == null) return 0;
            double x = s.getPosition().x + (n > 1 ? (s.getLevel().random.nextDouble() - .5) * 8 : 0), z = s.getPosition().z + (n > 1 ? (s.getLevel().random.nextDouble() - .5) * 8 : 0);
            if (en instanceof ShogiMob) { x = Math.floor(x) + .5; z = Math.floor(z) + .5; }
            en.moveTo(x, s.getPosition().y, z, 0, 0); s.getLevel().addFreshEntity(en);
        }
        return n;
    }
}
