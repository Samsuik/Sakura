package me.samsuik.sakura.configuration;

import io.papermc.paper.configuration.Configuration;
import io.papermc.paper.configuration.ConfigurationPart;
import io.papermc.paper.configuration.NestedSetting;
import io.papermc.paper.configuration.PaperConfigurations;
import io.papermc.paper.configuration.type.time.Duration;
import io.papermc.paper.configuration.type.number.DoubleOr;
import io.papermc.paper.configuration.type.number.IntOr;
import it.unimi.dsi.fastutil.objects.Reference2ObjectOpenHashMap;
import me.samsuik.sakura.SakuraFeatureHooks;
import me.samsuik.sakura.entity.TntSpread;
import me.samsuik.sakura.entity.merge.MergeLevel;
import me.samsuik.sakura.explosion.durable.DurableMaterial;
import me.samsuik.sakura.mechanics.MinecraftMechanicsTarget;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import org.spongepowered.configurate.objectmapping.meta.Comment;
import org.spongepowered.configurate.objectmapping.meta.PostProcess;
import org.spongepowered.configurate.objectmapping.meta.Setting;

import java.util.HashMap;
import java.util.Map;
import java.util.OptionalInt;
import java.util.Set;

@SuppressWarnings({"FieldCanBeLocal", "FieldMayBeFinal", "NotNullFieldNotInitialized", "InnerClassMayBeStatic", "RedundantSuppression"})
public final class WorldConfiguration extends ConfigurationPart {
    static final int CURRENT_VERSION = 14;

    private transient final Identifier worldIdentifier;
    WorldConfiguration(final Identifier worldIdentifier) {
        this.worldIdentifier = worldIdentifier;
    }

    public boolean isDefault() {
        return this.worldIdentifier.equals(PaperConfigurations.WORLD_DEFAULTS_KEY);
    }

    @Setting(Configuration.VERSION_FIELD)
    public int version = CURRENT_VERSION;

    public Cannons cannons;
    public final class Cannons extends ConfigurationPart {
        @Comment("""
            Cannoning entities are merged together depending on the merge level.
            
            For cannon testing servers it's recommended that merging is disabled
            or there's a plugin using the Sakura API to toggle it.
            
            - `NONE`
              Disables entity merging
            - `STRICT`
              Merges sequential entities together with the same position and state.
              This is a safe option intended as a fallback in case there are any
              issues with the more aggressive merge levels.
            - `LENIENT`
              Merges entities in any order with the same position and state.
              Since entities can merge in any order this allows entities to be merged
              together before being shoved around by pistons or tnt, which helps
              significantly reduce explosion and piston lag in cannons.
            - `SPAWN`
              For the first 10 cannons of a cannon firing this setting is identical to `LENIENT`
              merging, afterwards there's a high chance for entities to merge on spawn.
              There's randomness to discourage people abusing merging to make faster cannons."""
        )
        public MergeLevel mergeLevel = MergeLevel.LENIENT;
        public boolean tntAndSandAffectedByBubbleColumns = true;

        @Comment("""
            When cannon entities are moving faster than 64 b/pt horizontally all non full blocks are treated as a full block.
            This allows cannons to stack against cactus and fence walls."""
        )
        public boolean collideWithNonFullBlocks = false;
        @Comment("Whether cannoning entities should load chunks on movement. These chunks remain loaded for 200 ticks.")
        public boolean loadChunks = false;

        public Restrictions restrictions = new Restrictions();
        public final class Restrictions extends ConfigurationPart {
            @Comment("Amount of blocks that can be travelled before changing direction is restricted")
            public IntOr.Disabled leftShootingThreshold = IntOr.Disabled.DISABLED;
            @Comment("Maximum amount of blocks that a cannon can adjust")
            public IntOr.Disabled maxAdjustDistance = IntOr.Disabled.DISABLED;
            @Comment("""
                Maximum amount of falling blocks in the same stack that can become an
                entity in the same tick.
                
                A stack of falling blocks when updated bottom to top can all become
                an entity in the same tick.
                
                This behaviour is often used for sand compressions but can be a problem
                when nuking sand walls, all the sand becomes an entity and is then flung
                around by the nuke causing an immense amount of lag.
                
                If you want to restrict this behaviour without breaking sand compressions,
                it's recommended that this is set to 20 values lower than 14 can cause issues."""
            )
            public IntOr.Disabled instantBlockFallingLimit = IntOr.Disabled.DISABLED;
            @Comment("Removes cannoning entities at or above this Y level.")
            public IntOr.Disabled heightLimit = IntOr.Disabled.DISABLED;
        }

        public Tnt tnt = new Tnt();
        public final class Tnt extends ConfigurationPart {
            @Comment(
                "Sends TNT position and motion updates every tick while in water.\n" +
                "This can cause players with slow internet connections to lag out."
            )
            public boolean forcePositionUpdates = false;
        }

        public Sand sand = new Sand();
        public final class Sand extends ConfigurationPart {
            @Comment("Allows falling blocks to despawn inside moving pistons")
            public boolean despawnInsideMovingPistons = true;
            @Comment("Whether concrete falling blocks should solidify in contact with water")
            public boolean concreteSolidifyInWater = true;

            @Comment("If falling blocks can stack against the border. Setting this to `false` disables border cannons.")
            public boolean canStackAgainstBorder = true;
            @Comment("If falling blocks can stack at world height. Setting this to `false` disables roof cannons.")
            public boolean canStackAtWorldHeight = true;
            @Comment("Whether falling blocks should drop items when failing to stack or timing out")
            public boolean dropItems = true;

            @Comment(
                "Replace blocks without a collision instead of dropping as an item.\n" +
                "Allows sand to replace banners, signs, redstone and other blocks without a collision."
            )
            public boolean replaceBlocksWithoutCollision = false;
        }

        public Explosion explosion = new Explosion();
        public final class Explosion extends ConfigurationPart {
            @Comment("""
                Sends a probe event to check for protected regions and protection blocks.
                If the probe event is cancelled or the block list is cleared then the region
                is deemed to be protected and explosions will not attempt to destroy blocks.
                
                This can significantly reduce lag on cannon testing servers.
                This has no effect on faction servers and may interfere with raid/cannon limits."""
            )
            public boolean optimiseProtectedRegions = false;
            @Comment("""
                Batches explosions together from the same source.
                
                This helps with data locality and allows information to be shared
                between explosions which enables other optimisations."""
            )
            public boolean batchExplosions = true;
            @Comment("""
                If no blocks that can be destroyed have been found in the last 12 explosions
                then explosions will no longer attempt to destroy blocks.
                Requires `batch-explosions` to be enabled."""
            )
            public boolean avoidRedundantBlockSearches = false;
            @Comment("""
                Reuse the block cache across explosions.
                This is incompatible with plugins that modify blocks during the explosion event.
                Requires `batch-explosions` to be enabled."""
            )
            public boolean reuseBlockCacheAcrossExplosions = false;
            @Comment("""
                Reduces exposure ray casts by performing 9 ray casts to each
                corner and the center of an entity, to quickly determine if
                the entity is completely visible or obstructed.
              
                If the entity is determined to be partially obscured then the
                remaining raycasts are performed to match vanilla behaviour.
   
                Requires `batch-explosions` to be enabled."""
            )
            public boolean reduceExposureRaycasts = false;

            public Map<Block, DurableMaterial> durableMaterials = Util.make(new Reference2ObjectOpenHashMap<>(), map -> {
                map.put(Blocks.OBSIDIAN, new DurableMaterial(4, Blocks.COBBLESTONE.getExplosionResistance(), true));
                map.put(Blocks.ANVIL, new DurableMaterial(3, Blocks.END_STONE.getExplosionResistance(), true));
                map.put(Blocks.CHIPPED_ANVIL, new DurableMaterial(3, Blocks.END_STONE.getExplosionResistance(), true));
                map.put(Blocks.DAMAGED_ANVIL, new DurableMaterial(3, Blocks.END_STONE.getExplosionResistance(), true));
            });

            public Duration durableMaterialsExpiration = Duration.of("1m");

            public boolean protectScaffoldingFromCreepers = false;
            public boolean destroyWaterloggedBlocks = false;
            @Comment("Allow explosions to explode lava. When exploding lava no block updates are provided to stop regens.")
            public boolean explodeLava = false;

            @Comment(
                "Removes the randomness from explosions when destroying blocks.\n" +
                "Explosion rays are given an intensity of `radius * 1.12`."
            )
            public boolean consistentRadius = false;
            public boolean explosionsHurtPlayers = true;
            public boolean explosionsDropItems = true;
            public boolean breakBlocksWhenOutsideTheWorldBorder = true;

            @Comment("""
                Protects blocks above the configured height from explosions.
                Can be useful to protect regen caps at sky limit, and protecting the
                nether roof when bedrock is a durable-material."""
            )
            public IntOr.Disabled protectBlocksAboveY = IntOr.Disabled.DISABLED;

            @PostProcess
            private void postProcess() {
                SakuraFeatureHooks.setDurableMaterialExpiration(WorldConfiguration.this.worldIdentifier, this.durableMaterialsExpiration);
            }
        }

        @Comment("""
            All the important mechanics related to cannoning. If you're
            a server owner looking to configure cannoning on your server,
            this is what you were looking for.
            
            There are a lot of setting here you can change, but to simplify
            things, there are three main mechanic sets used across servers:
            - `Vanilla`
            - `Modern` - Like vanilla but with QOL improvements for cannoners
            - `Legacy` - 1.8 like mechanics, incompatible with modern cannons
            
            If you want to use one of these mechanic sets, each config option
            in this section has a comment listing the corresponding values."""
        )
        public Mechanics mechanics = new Mechanics();
        public final class Mechanics extends ConfigurationPart {
            @Comment("""
                Modifies the TNT spawn velocity
                - `ALL` - Vanilla behaviour
                - `Y` - Tnt has Y velocity upon spawning.
                - `NONE` - Tnt does not have any velocity upon spawning.
                
                Mechanic Sets:
                - `Vanilla` - `ALL`
                - `Modern` - `NONE`
                - `Legacy` - `Y`"""
            )
            public TntSpread tntSpread = TntSpread.ALL;
            @Comment("""
                Whether TNT can flow in water

                Mechanic Sets:
                - `Vanilla`: `true`
                - `Modern`: `false`
                - `Legacy`: `false`"""
            )
            public boolean tntFlowsInWater = true;
            @Comment("""
                This changes the point at which explosions affect falling blocks to match TNT.
                
                In vanilla, explosions affect falling blocks 0.833 blocks from the base of the entity
                while tnt is affected from the bottom. This causes tnt and sand to become separated at
                the wall.

                Mechanic Sets:
                - `Vanilla` - `false`
                - `Modern` - `true`
                - `Legacy` - `true`"""
            )
            public boolean heightParity = false;
            @Comment("""
                Workaround for falling blocks breaking below Y-0,
                due to floating point errors during movement clipping
                them inside blocks.
                
                Mechanic Sets:
                - `Vanilla` - `false`
                - `Modern` - `true`
                - `Legacy` - `true`"""
            )
            public boolean floatingPointFix = false;
            @Comment("""
                Replicate mechanics from old Minecraft versions and behaviour from
                other forks. All versions from 1.8.2 are supported.
                
                There are two special version modes:
                - `latest` - always uses the latest version if you want to stay up to date
                - `legacy` - replicates 1.8.8 paper behaviour with `fix-cannons` enabled
                
                Server Types: [`vanilla`, `spigot`, `paper`, `sake`]
                
                Mechanic Sets:
                - `Vanilla` - `latest`
                - `Modern` - `latest`
                - `Legacy` - `legacy`"""
            )
            public MinecraftMechanicsTarget mechanicsTarget = MinecraftMechanicsTarget.latest();
            @Comment("""
                Replaces the optimize-explosions option in the paper world config.
                This hurts performance in Sakura, and breaks OSRB's and bedrock level cannons.
                
                Mechanic Sets:
                - `Vanilla` - `false`
                - `Modern` - `false`
                - `Legacy` - `true`"""
            )
            public boolean brokenPaperExplosionBehaviour = false;

            public boolean useBrokenPaperExplosionBehaviour(final Level level) {
                return level.paperConfig().environment.optimizeExplosions && this.mechanicsTarget.isLegacy()
                    || this.brokenPaperExplosionBehaviour;
            }
        }
    }

    public Technical technical;
    public final class Technical extends ConfigurationPart {
        public boolean dispenserRandomItemSelection = true;
        @Comment(
            "Puts hoppers to sleep when items cannot be moved.\n" +
            "This can cause issues with redstone contraptions that rely on DUD's to detect when hoppers fail to move items."
        )
        public boolean optimiseIdleHopperTicking = true;

        public Redstone redstone = new Redstone();
        public final class Redstone extends ConfigurationPart {
            public boolean redstoneCache = true;
            @Comment("If fluids should break redstone components. When disabled this also protects carpets from fluids.")
            public boolean fluidsBreakRedstone = true;
        }

        @Comment("""
            Allow TNT duplication when `allow-piston-duplication` is disabled.
            This exists so servers can enable TNT duplication without reintroducing
            other forms of piston duplication."""
        )
        public boolean allowTntDuplication = false;

        @Comment(
            "Reduces redstone and piston updates around auto farms.\n" +
            "This changes the redstone update order and improves the efficiency of auto farms."
        )
        public boolean optimiseAutoFarms = false;
    }

    public Players players;
    public final class Players extends ConfigurationPart {
        public Combat combat = new Combat();
        public final class Combat extends ConfigurationPart {
            @Comment("Reverts the attack cooldown and damage calculations to 1.8 behaviour")
            public boolean legacyCombatMechanics = false;
            public boolean allowSweepAttacks = true;
            @Comment("Allows 50% of the damage received to pass through an active shield, similar to sword blocking.")
            public boolean shieldDamageReduction = false;
            @Comment("Reverts strength and weakness potion effects to 1.8 behaviour")
            public boolean oldPotionEffects = false;
            @Comment("Reverts enchanted golden apples to 1.8 behaviour")
            public boolean oldEnchantedGoldenApple = false;
            @Comment("Disables damage indicator particles and combat sound effects")
            public boolean oldSoundsAndParticleEffects = false;
            @Comment("Whether health should regenerate quickly when fully saturated.")
            public boolean fastHealthRegen = true;

            @Comment(
                "A cooldown for the lunge enchantment in milliseconds.\n" +
                "`disabled` disables the lunge enchantment, 0 is for no delay (vanilla)."
            )
            public IntOr.Disabled lungeCooldown = new IntOr.Disabled(OptionalInt.of(0));

            @Comment(
                "The maximum damage a player can take in a single hit.\n" +
                "This can prevent arrows and maces instantly killing players."
            )
            public DoubleOr.Disabled maxDamage = DoubleOr.Disabled.DISABLED;
            @Comment("Maximum damage armour can receive at once")
            public IntOr.Default maxArmourDamage = IntOr.Default.USE_DEFAULT;
            @Comment("""
                Override the base attack damage of any item.
                item-attack-damage-override:
                  stone: 1000
                  diamond_sword: 7
                  netherite_sword: 10"""
            )
            public Map<Item, Double> itemAttackDamageOverride = new HashMap<>();

            @PostProcess
            public void postProcess() {
                // Nerf the lunge enchantment when legacy combat is enabled
                if (this.lungeCooldown.enabled() && this.legacyCombatMechanics) {
                    final int cooldown = Math.max(650, this.lungeCooldown.or(-1));
                    this.lungeCooldown = new IntOr.Disabled(OptionalInt.of(cooldown));
                }
            }
        }

        public Knockback knockback = new Knockback();
        public final class Knockback extends ConfigurationPart {
            public DoubleOr.Default knockbackVertical = DoubleOr.Default.USE_DEFAULT;
            public double knockbackVerticalLimit = 0.4;
            public boolean verticalKnockbackRequireGround = true;
            public double baseKnockback = 0.4;
            @Comment("Knockback caused by sweeping edge")
            public double sweepingEdgeKnockback = 0.4;

            public Sprinting sprinting = new Sprinting();
            public final class Sprinting extends ConfigurationPart {
                @Comment("Extra knockback requires a fully charged attack")
                public boolean requireFullAttack = true;
                public double extraKnockback = 0.5;
                @Comment("Delay between extra knockback hits in milliseconds")
                public IntOr.Default knockbackDelay = IntOr.Default.USE_DEFAULT;
            }

            @NestedSetting({"projectiles", "fishing-hooks-apply-knockback"})
            public boolean fishingHooksApplyKnockback;

            @Comment("Knockback resistance attribute modifier")
            public double knockbackResistanceModifier = 1.0;
            @Comment("Received by attacking a shielded enemy")
            public double shieldHitKnockback = 0.5;
        }

        @Comment("Prevent players swimming, crawling, riptide or using elytra to move through 1 block tall gaps.")
        public boolean posesShrinkCollisionBox = true;
        public boolean fishingHooksPullEntities = true;
        public boolean preventPlacingSpawnEggsInsideBlocks = false;

        @Comment("If there's a full block on top of a cobweb this will prevent players moving inside the cobweb.")
        public boolean collideWithCobwebs = false;
    }

    public Entity entity;
    public final class Entity extends ConfigurationPart {
        @Comment("Disables the awareness of mobs when they spawn. This is permanent, any mobs spawned will remain unaware.")
        public boolean disableMobAi = false;
        public boolean waterSensitivity = true;
        public boolean instantDeathAnimation = false;
        public boolean ironGolemsTakeFalldamage = false;
        @Comment(
            "Try to insert items into hoppers below mobs when they die.\n" +
            "Items are directly inserted into hoppers, and only added to the world if they could not fit."
        )
        public boolean insertItemsIntoHoppersOnDeath = false;
        @Comment("Prevent spawner nerfed mobs pushing entities")
        public boolean nerfedMobsCanPushEntities = false;

        public Items items = new Items();
        public final class Items extends ConfigurationPart {
            public BlastResistant blastResistant = new BlastResistant();
            public final class BlastResistant extends ConfigurationPart {
                public Set<Item> items = Set.of();
                public boolean whitelist = false;
            }

            public ExplosionItemDrops explosionItemDrops = new ExplosionItemDrops();
            public final class ExplosionItemDrops extends ConfigurationPart {
                public Set<Item> items = Set.of();
                public boolean whitelist = false;
            }
        }

        @Comment("Entity travel distance limits")
        public Map<EntityType<?>, Integer> chunkTravelLimit = Util.make(new Reference2ObjectOpenHashMap<>(), map -> {
            map.put(EntityTypes.ENDER_PEARL, 8);
        });

        public ThrownPotion thrownPotion = new ThrownPotion();
        public final class ThrownPotion extends ConfigurationPart {
            public double horizontalSpeed = 1.0;
            public double verticalSpeed = 1.0;
            @Comment("Allows potions to break inside the player. This reverts behaviour back to how it was on 1.8")
            public boolean allowBreakingInsideEntities = false;
            public boolean disableRelativePotionVelocity = false;
        }

        public EnderPearl enderPearl = new EnderPearl();
        public final class EnderPearl extends ConfigurationPart {
            @Comment("Enderpearls collide with fencegates, cobwebs and string")
            public boolean useOutlineForCollision = false;
            @Comment("Prevent players using enderpearls to glitch through blocks")
            public boolean preventTeleportingInsideBlocks = false;
            public boolean slowedDownByWater = true;
            public boolean randomSpreadWhenThrown = true;
        }
    }

    public Environment environment;
    public final class Environment extends ConfigurationPart {
        public boolean allowWaterInTheNether = false;
        public boolean disableFastNetherLava = false;
        public boolean disableFluidsFlowingThroughTheWorldBorder = false;

        public BlockGeneration blockGeneration = new BlockGeneration();
        public final class BlockGeneration extends ConfigurationPart {
            @Comment("Reverts the lava/water interaction back to 1.8 behaviour")
            public boolean legacyBlockFormation = false;
        }

        public Crops crops = new Crops();
        public final class Crops extends ConfigurationPart {
            @Comment("Makes crops use a random chance to grow instead of aging")
            public boolean useRandomChanceToGrow = false;
            public IntOr.Default minCactusFlowerGrowthHeight = IntOr.Default.USE_DEFAULT;
        }

        public MobSpawner mobSpawner = new MobSpawner();
        public final class MobSpawner extends ConfigurationPart {
            public boolean checkSpawnConditions = true;
            public boolean requireNearbyPlayer = true;
            public boolean ignoreEntityLimit = false;
        }
    }
}
