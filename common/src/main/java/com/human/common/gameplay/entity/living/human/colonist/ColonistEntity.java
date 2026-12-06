package com.human.common.gameplay.entity.living.human.colonist;

import com.human.common.gameplay.entity.living.human.AbstractHuman;
import com.human.common.gameplay.entity.living.human.HumanFeatureManager;
import com.human.common.gameplay.util.EyeColorGenerator;
import com.human.common.gameplay.util.HairColorGenerator;
import com.human.common.gameplay.util.SkinColorGenerator;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundMerchantOffersPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.Merchant;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * The colonist: an ordinary human settler who takes a job from a workstation. [stated] Sep 30: the colonist mob belongs
 * to avp_human; the dropship mod was written before avp_human had one, and its navigator becomes a profession
 * registered here ({@link ColonistProfessions}). Ported from the dropship's colonist, with the navigator-specific parts
 * moved out into the profession API.
 * <h2>THE JOB</h2>
 * <ul>
 * <li>A colonist without a job looks for a free workstation of ANY registered profession within
 * {@value #WORKSTATION_SEARCH_RADIUS} blocks every few seconds, claims it, and puts on that profession's outfit.</li>
 * <li>It walks back when it wanders more than 6 blocks from the station.</li>
 * <li>It loses the job - and the outfit - when the station is broken, or claimed by another colonist.</li>
 * <li>Right-click trades with it through vanilla's merchant screen. It restocks while at its station.</li>
 * </ul>
 * <h2>APPEARANCE</h2> The same tinted skin, eyes, hair and beard as the marines ({@link AbstractHuman}), with the
 * colonist's own model, skin and clothes ({@link ColonistFeatureManager}).
 */
public class ColonistEntity extends AbstractHuman implements Merchant {

    /**
     * [stated] Nov 26 - "colonists are having trouble assigning their jobs with workstations". How far a jobless
     * colonist looks for a free workstation: 16 blocks across and 4 up or down (it was 8 and 2, so a station in the
     * next room or on the floor above was never seen). Kept inside the colonist's follow range, so the walk check can
     * reach it.
     */
    public static final int WORKSTATION_SEARCH_RADIUS = 16;

    public static final int WORKSTATION_SEARCH_HEIGHT = 4;

    /** How many of the nearest free stations one scan checks a walking path to - each check is a path search. */
    private static final int WORKSTATION_PATH_CHECKS = 4;

    /**
     * Nov 26 - who holds each workstation, per dimension: a claim no longer depends on the holder standing within 32
     * blocks of its station, only on it being alive and loaded. Weak references, so an unloaded colonist is never kept
     * in memory by its claim.
     */
    private static final java.util.Map<net.minecraft.resources.ResourceKey<Level>, java.util.Map<BlockPos, java.lang.ref.WeakReference<ColonistEntity>>> CLAIMS =
        new java.util.HashMap<>();

    private static final double RETURN_DISTANCE_SQR = 36.0D;

    private static final String NBT_PROFESSION = "ColonistProfession";

    private static final String NBT_WORKSTATION = "ColonistWorkstation";

    private static final String NBT_OFFERS = "ColonistOffers";

    private static final String NBT_PROFESSION_DATA = "ColonistProfessionData";

    private static final String NBT_LAST_RESTOCK = "ColonistLastRestock";

    private static final String NBT_BED = "ColonistBed";

    private static final String NBT_TRADED_WITH = "ColonistTradedWith";

    /** [stated] Oct 23 - how far a colonist looks for a free bed to claim, in blocks. */
    public static final int BED_SEARCH_RADIUS = 32;

    /** Bed time, as villagers keep it: from dusk (12000) to the end of the night. */
    private static final long SLEEP_FROM = 12000L;

    private static final long SLEEP_UNTIL = 24000L;

    private final ColonistFeatureManager colonistFeatureManager;

    private @Nullable Player tradingPlayer;

    private @Nullable MerchantOffers offers;

    /** Whether offers loaded from a save have been checked against the profession's current list this session. */
    private boolean offersReconciled;

    private @Nullable ResourceLocation professionId;

    private @Nullable BlockPos workstationPos;

    private CompoundTag professionData = new CompoundTag();

    private long lastRestock;

    /**
     * [stated] Nov 26 - colonists keep their job like villagers do: once a player has traded with one, losing its
     * workstation no longer costs it the profession, the outfit or the trades. It only looks for a new station of the
     * same kind, and restocks again once it has one. Cleared when the job itself ends.
     */
    private boolean tradedWith;

    private int workstationScanCooldown;

    private int workstationReturnCooldown;

    /**
     * The bed this colonist has claimed, or null.
     * <p>
     * [stated] Oct 23 - colonists "assign to beds like villagers do." Claimed through vanilla's own point-of-interest
     * system - the same HOME ticket a villager takes - so a colonist and a villager can never claim the same bed, and
     * the claim survives the chunk unloading exactly as a villager's does. Released when the colonist dies or is
     * removed; dropped (and a new one sought) when the bed is broken.
     * </p>
     */
    private @Nullable BlockPos bedPos;

    private int bedScanCooldown;

    public ColonistEntity(EntityType<? extends PathfinderMob> entityType, Level level) {
        super(entityType, level);
        this.colonistFeatureManager = new ColonistFeatureManager(this);
    }

    /**
     * Dec 4 - a colonist's movement speed. [stated] "Colonists should match the Players speed but be a small bit
     * slower. They are human afterall". A mob walking to a point covers 2.1586 x (speed x modifier) squared blocks a
     * tick, so at modifier 1.0 this is 4.0 blocks a second against a walking player's 4.3, and in a panic
     * ({@link #PANIC_SPEED_MODIFIER}) 5.3 against a sprinting player's 5.6. (It was 0.26 with modifiers of 0.7 and
     * 0.85: 1.4 and 2.1 blocks a second, half a villager's pace.)
     * <p>
     * ⚠ A mob's base speed is saved with it, so colonists already in a world - and the ones in structure files - kept
     * the old one: it is put back on this every time a colonist is loaded. Anything that should make one colonist
     * faster or slower must be an attribute modifier, never a new base value.
     * </p>
     */
    public static final double WALK_SPEED = 0.3044D;

    /** Walking and wandering: the full {@link #WALK_SPEED}. */
    public static final double WALK_SPEED_MODIFIER = 1.0D;

    /** Running from danger: 5.3 blocks a second. */
    public static final double PANIC_SPEED_MODIFIER = 1.15D;

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
            .add(Attributes.MAX_HEALTH, 20.0D)
            .add(Attributes.MOVEMENT_SPEED, WALK_SPEED)
            .add(Attributes.FOLLOW_RANGE, 20.0D)
            .add(Attributes.ARMOR, 0.0D)
            .add(Attributes.ATTACK_DAMAGE, 1.0D);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new PanicGoal(this, PANIC_SPEED_MODIFIER));
        // [stated] Oct 23 - to bed at night. Above the stroll and look goals, which it sets aside while it runs.
        this.goalSelector.addGoal(3, new ColonistSleepGoal(this));
        this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, WALK_SPEED_MODIFIER));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    @Override
    public @Nullable SpawnGroupData finalizeSpawn(
        @NotNull ServerLevelAccessor level,
        @NotNull DifficultyInstance difficulty,
        @NotNull MobSpawnType spawnType,
        @Nullable SpawnGroupData spawnGroupData
    ) {
        // Once, when it first spawns - a world reload reads the saved NBT and never calls this, so the looks it rolls
        // here stay. [stated] Nov 18: every NPC with varied looks re-rolls when a structure first places it.
        randomizeAppearance();
        if (spawnType == net.minecraft.world.entity.MobSpawnType.STRUCTURE) {
            forgetSavedWorld();
        }
        return super.finalizeSpawn(level, difficulty, spawnType, spawnGroupData);
    }

    /**
     * A colonist placed by a structure piece arrives with the NBT of the colonist saved into it, in the builder's test
     * world - possibly with a claimed bed and a job there. Those positions are far away and unloaded here, and an
     * unloaded bed or workstation is never judged gone (see {@link #isBedStillThere} and updateProfession), so it would
     * keep both forever, never claim the camp's own, and walk off toward the old station. Both are dropped before it is
     * added to the world; it claims a bed and a station from the camp around it, as a fresh colonist does. The bed is
     * not released: its ticket belongs to the test world, and a point of interest at the same position here would be
     * someone else's.
     */
    private void forgetSavedWorld() {
        bedPos = null;
        clearProfession();
    }

    private void randomizeAppearance() {
        var random = getRandom();

        this.isMale.set(random.nextBoolean());

        var male = this.isMale.get();

        if (male) {
            this.setBeardVariant(random.nextInt(3));
        } else {
            this.beardVariant.set(0);
        }

        this.eyeColor.set(EyeColorGenerator.random(random));
        this.hairColor.set(HairColorGenerator.random(random));
        this.hairVariant.set(random.nextInt(male ? 5 : 6));
        this.skinColor.set(SkinColorGenerator.random(random));
        this.resetTicksUntilBored();
    }

    @Override
    public HumanFeatureManager getHumanFeatureManager() {
        return colonistFeatureManager;
    }

    @Override
    public void runAttackAnimations() {
        // Colonists do not fight.
    }

    // ------------------------------------------------------------------------------------------------------------
    // The job
    // ------------------------------------------------------------------------------------------------------------

    public @Nullable ColonistProfession getProfession() {
        return ColonistProfessions.byId(professionId);
    }

    public @Nullable BlockPos getWorkstationPos() {
        return workstationPos;
    }

    /** Per-colonist state a profession keeps (a trade tab, sold counters) - saved with the colonist. */
    public CompoundTag getProfessionData() {
        return professionData;
    }

    /** Throws the offers away so the profession builds them again - e.g. after a trade tab changes. */
    public void rebuildOffers() {
        this.offers = null;
    }

    @Override
    public void tick() {
        super.tick();

        if (level() instanceof ServerLevel serverLevel) {
            if (--workstationScanCooldown <= 0) {
                workstationScanCooldown = 80 + getRandom().nextInt(40);
                updateProfession(serverLevel);
            }

            tickBedClaim(serverLevel);
            // At night a colonist with a bed - or, lacking one, a bunk - goes to it; the walk back to the workstation
            // waits
            // for the morning.
            if (!(isSleepTime() && (bedPos != null || getBunkPos() != null))) {
                tickReturnToWorkstation(serverLevel);
            }
        }
    }

    private void updateProfession(ServerLevel level) {
        var profession = getProfession();

        if (profession != null) {
            // The station's chunk unloaded (the colonist wandered to a chunk edge): keep the job until it can be
            // checked,
            // rather than load that chunk - or worse, judge an unloaded station "gone" and strip the job.
            if (workstationPos != null && !level.isLoaded(workstationPos)) {
                return;
            }

            var stationGone = workstationPos == null || !profession.isWorkstation(level.getBlockState(workstationPos))
                || isClaimedByAnother(level, workstationPos, this);

            if (!stationGone) {
                // Re-taken after every load, so the claim stands however far this colonist then wanders.
                claim(level, workstationPos);
                tryRestock(level, profession);
                return;
            }

            // Like a villager: never traded with, it goes back to being a plain colonist; traded with, it keeps the
            // profession, the outfit and the trades, and looks for a new station of the SAME kind.
            if (!tradedWith) {
                clearProfession();
                return;
            }

            releaseClaim();
            workstationPos = null;

            var replacement = findFreeWorkstation(level, profession);

            if (replacement != null) {
                workstationPos = replacement;
                claim(level, replacement);
                celebrateNewJob(level, replacement);
            }
            return;
        }

        // An unknown saved profession (its mod removed) is simply no job: look for a new one.
        professionId = null;

        var found = findFreeWorkstation(level, null);

        if (found == null) {
            return;
        }

        var newProfession = ColonistProfessions.forWorkstation(level.getBlockState(found));

        if (newProfession != null) {
            setProfession(newProfession, found);
            claim(level, found);
            celebrateNewJob(level, found);
        }
    }

    /**
     * Nov 26 - green sparkles over the colonist and its station and a chime, as a villager shows when it takes a job,
     * so a player can see the job was taken (before, the outfit simply changed).
     */
    private void celebrateNewJob(ServerLevel level, BlockPos station) {
        level.sendParticles(
            net.minecraft.core.particles.ParticleTypes.HAPPY_VILLAGER,
            getX(),
            getY() + getBbHeight() + 0.2D,
            getZ(),
            8,
            0.35D,
            0.25D,
            0.35D,
            0.0D
        );
        level.sendParticles(
            net.minecraft.core.particles.ParticleTypes.HAPPY_VILLAGER,
            station.getX() + 0.5D,
            station.getY() + 1.1D,
            station.getZ() + 0.5D,
            6,
            0.3D,
            0.2D,
            0.3D,
            0.0D
        );
        level.playSound(null, blockPosition(), SoundEvents.NOTE_BLOCK_CHIME.value(), getSoundSource(), 0.6F, 1.3F);
    }

    private void claim(ServerLevel level, BlockPos station) {
        CLAIMS.computeIfAbsent(level.dimension(), key -> new java.util.HashMap<>())
            .put(station.immutable(), new java.lang.ref.WeakReference<>(this));
    }

    /** Drops this colonist's claim, if it still holds one. */
    private void releaseClaim() {
        if (workstationPos == null) {
            return;
        }
        var claims = CLAIMS.get(level().dimension());
        if (claims == null) {
            return;
        }
        var holder = claims.get(workstationPos);
        if (holder != null && (holder.get() == null || holder.get() == this)) {
            claims.remove(workstationPos);
        }
        if (claims.isEmpty()) {
            CLAIMS.remove(level().dimension());
        }
    }

    /** The other colonist holding this station through the claim table, or null when nobody else does. */
    private static @Nullable ColonistEntity claimHolder(ServerLevel level, BlockPos pos, @Nullable ColonistEntity self) {
        var claims = CLAIMS.get(level.dimension());
        if (claims == null) {
            return null;
        }
        var reference = claims.get(pos);
        var holder = reference == null ? null : reference.get();
        if (
            holder == null || holder == self || holder.isRemoved() || !holder.isAlive() || holder.professionId == null
                || !pos.equals(holder.workstationPos)
        ) {
            if (reference != null && holder != self) {
                claims.remove(pos);
            }
            return null;
        }
        return holder;
    }

    private void setProfession(ColonistProfession profession, BlockPos workstation) {
        this.professionId = profession.id();
        this.workstationPos = workstation.immutable();
        this.professionData = new CompoundTag();
        this.offers = null;
        this.lastRestock = level().getGameTime();

        for (var entry : profession.outfit().entrySet()) {
            setItemSlot(entry.getKey(), entry.getValue().copy());
            setDropChance(entry.getKey(), 0.0F);
        }
    }

    private void clearProfession() {
        if (!level().isClientSide) {
            releaseClaim();
        }
        var profession = getProfession();

        if (profession != null) {
            // Take off only what the job put on - anything else it wears stays.
            for (var entry : profession.outfit().entrySet()) {
                if (ItemStack.isSameItem(getItemBySlot(entry.getKey()), entry.getValue())) {
                    setItemSlot(entry.getKey(), ItemStack.EMPTY);
                }
            }
        }

        // Losing the job mid-trade closes the trade screen (ServerPlayer's closeContainer is the public one).
        if (tradingPlayer instanceof ServerPlayer serverPlayer) {
            serverPlayer.closeContainer();
        }

        setTradingPlayer(null);

        this.professionId = null;
        this.workstationPos = null;
        this.professionData = new CompoundTag();
        this.offers = null;
        this.tradedWith = false;
    }

    private void tryRestock(ServerLevel level, ColonistProfession profession) {
        // Dec 4 - the same fault as Penny's milking: a colonist saved in a structure file carries the build world's
        // clock, which can be hundreds of days ahead of a new world's, and one "restocked in the future" never
        // restocked again. Counted from now instead.
        if (lastRestock > level.getGameTime()) {
            lastRestock = level.getGameTime();
        }

        if (offers == null || workstationPos == null || level.getGameTime() - lastRestock < profession.restockIntervalTicks()) {
            return;
        }

        if (distanceToSqr(workstationPos.getX() + 0.5D, workstationPos.getY() + 0.5D, workstationPos.getZ() + 0.5D) > RETURN_DISTANCE_SQR) {
            return;
        }

        lastRestock = level.getGameTime();

        for (var offer : offers) {
            offer.resetUses();
        }
    }

    /**
     * Nov 26 - the NEAREST free workstation this colonist can walk to. Every free station within reach is listed and
     * sorted by distance, and the closest few are checked for a walking path; one right beside the colonist always
     * counts. Before, the first one found in scan order was taken, even behind a wall, and the colonist then tried to
     * walk to it for ever and never restocked.
     */
    private @Nullable BlockPos findFreeWorkstation(ServerLevel level, @Nullable ColonistProfession only) {
        var center = blockPosition();
        var r = WORKSTATION_SEARCH_RADIUS;
        var h = WORKSTATION_SEARCH_HEIGHT;
        var maxDistanceSqr = (double) (r * r + h * h);
        var cursor = new BlockPos.MutableBlockPos();
        var candidates = new java.util.ArrayList<BlockPos>();

        for (var x = -r; x <= r; x++) {
            for (var z = -r; z <= r; z++) {
                // One chunk lookup per column, and never a chunk load (getChunkNow is null when it is not loaded).
                var chunk = level.getChunkSource().getChunkNow((center.getX() + x) >> 4, (center.getZ() + z) >> 4);

                if (chunk == null) {
                    continue;
                }

                for (var y = -h; y <= h; y++) {
                    cursor.set(center.getX() + x, center.getY() + y, center.getZ() + z);

                    if (cursor.distSqr(center) > maxDistanceSqr) {
                        continue;
                    }

                    var job = ColonistProfessions.forWorkstation(chunk.getBlockState(cursor));

                    if (job != null && (only == null || job == only)) {
                        candidates.add(cursor.immutable());
                    }
                }
            }
        }

        if (candidates.isEmpty()) {
            return null;
        }

        candidates.sort(java.util.Comparator.comparingDouble(pos -> pos.distToCenterSqr(getX(), getY(), getZ())));

        var checked = 0;

        for (var pos : candidates) {
            if (isClaimedByAnother(level, pos, this)) {
                continue;
            }

            // Right beside it: no path needed.
            if (pos.distToCenterSqr(getX(), getY(), getZ()) <= 6.25D) {
                return pos;
            }

            if (checked++ >= WORKSTATION_PATH_CHECKS) {
                break;
            }

            var path = getNavigation().createPath(pos, 1);

            if (path != null && path.canReach()) {
                return pos;
            }
        }

        // Stations are near but none can be walked to: look again later, not every few seconds.
        workstationScanCooldown = 300 + getRandom().nextInt(100);
        return null;
    }

    private static boolean isClaimedByAnother(ServerLevel level, BlockPos pos, @Nullable ColonistEntity self) {
        if (claimHolder(level, pos, self) != null) {
            return true;
        }

        // A colonist nearby that holds it but has not re-taken its claim since loading.
        for (var colonist : level.getEntitiesOfClass(ColonistEntity.class, new AABB(pos).inflate(32.0D, 8.0D, 32.0D))) {
            if (colonist != self && colonist.isAlive() && pos.equals(colonist.workstationPos) && colonist.professionId != null) {
                return true;
            }
        }

        return false;
    }

    // ------------------------------------------------------------------------------------------------------------
    // Bed
    // ------------------------------------------------------------------------------------------------------------

    public @Nullable BlockPos getBedPos() {
        return bedPos;
    }

    /** [stated] Oct 31 - a colonist sleeps in a real bed when it has one, and in a free bunk only when it does not. */
    @Override
    public boolean wantsBunk() {
        return bedPos == null;
    }

    /** Night, in a dimension where beds work (never in the Nether or the End, where a bed is a bomb). */
    public boolean isSleepTime() {
        if (!level().dimensionType().bedWorks()) {
            return false;
        }
        var time = level().getDayTime() % 24000L;
        return time >= SLEEP_FROM && time < SLEEP_UNTIL;
    }

    /** Whether the claimed bed is still a bed. An unloaded bed counts as there: it is never judged gone unseen. */
    public boolean isBedStillThere() {
        if (bedPos == null) {
            return false;
        }
        if (!level().isLoaded(bedPos)) {
            return true;
        }
        return level().getBlockState(bedPos).getBlock() instanceof net.minecraft.world.level.block.BedBlock;
    }

    /**
     * Claims a free bed when it has none, and lets go of one that has been broken. Every five to ten seconds - beds do
     * not move, and the claim itself is a lookup in vanilla's point-of-interest index, not a block scan.
     */
    private void tickBedClaim(ServerLevel level) {
        if (--bedScanCooldown > 0) {
            return;
        }
        bedScanCooldown = 100 + getRandom().nextInt(100);

        if (bedPos != null) {
            if (!isBedStillThere()) {
                // The bed (and with it its point of interest) is gone; there is no ticket left to hand back.
                bedPos = null;
            }
            return;
        }

        level.getPoiManager()
            .take(
                type -> type.is(net.minecraft.world.entity.ai.village.poi.PoiTypes.HOME),
                (type, pos) -> true,
                blockPosition(),
                BED_SEARCH_RADIUS
            )
            .ifPresent(pos -> bedPos = pos.immutable());
    }

    /**
     * Hands the bed back so a villager or another colonist can claim it.
     * <p>
     * ⚠ Only if the bed's point of interest still exists: vanilla's {@code PoiManager.release} THROWS for a position
     * with none ("POI never registered"), which is what a broken bed leaves. Villagers guard their release the same
     * way.
     * </p>
     */
    private void releaseBed() {
        if (bedPos != null && level() instanceof ServerLevel serverLevel) {
            var poi = serverLevel.getPoiManager();
            if (poi.getType(bedPos).isPresent()) {
                poi.release(bedPos);
            }
        }
        bedPos = null;
    }

    @Override
    public void die(@NotNull net.minecraft.world.damagesource.DamageSource damageSource) {
        releaseBed();
        super.die(damageSource);
    }

    @Override
    public void remove(@NotNull net.minecraft.world.entity.Entity.RemovalReason removalReason) {
        // Killed or discarded, not merely unloaded: an unloaded colonist keeps its bed, as a villager does.
        if (!level().isClientSide && removalReason.shouldDestroy()) {
            releaseBed();
        }
        // Nov 26 - a colonist that is gone, even just unloaded, no longer holds its station in the claim table. It
        // takes the claim again when it loads, if the station is still free.
        if (!level().isClientSide) {
            releaseClaim();
        }
        super.remove(removalReason);
    }

    private void tickReturnToWorkstation(ServerLevel level) {
        if (workstationPos == null || getProfession() == null || --workstationReturnCooldown > 0) {
            return;
        }

        workstationReturnCooldown = 60 + getRandom().nextInt(60);

        var distance = distanceToSqr(workstationPos.getX() + 0.5D, workstationPos.getY() + 0.5D, workstationPos.getZ() + 0.5D);

        if (distance > RETURN_DISTANCE_SQR) {
            getNavigation().moveTo(workstationPos.getX() + 0.5D, workstationPos.getY(), workstationPos.getZ() + 0.5D, WALK_SPEED_MODIFIER);
        }
    }

    // ------------------------------------------------------------------------------------------------------------
    // Trading
    // ------------------------------------------------------------------------------------------------------------

    @Override
    protected @NotNull InteractionResult mobInteract(@NotNull Player player, @NotNull InteractionHand hand) {
        var profession = getProfession();

        // A sleeping colonist does not trade, as a sleeping villager does not.
        if (profession == null || !isAlive() || isSleeping() || tradingPlayer != null && tradingPlayer != player) {
            return super.mobInteract(player, hand);
        }

        if (level().isClientSide) {
            return InteractionResult.SUCCESS;
        }

        if (!(player instanceof ServerPlayer serverPlayer) || getOffers().isEmpty()) {
            return InteractionResult.CONSUME;
        }

        // ⚠ From the dropship's colonist, kept as-is: set the trading player AFTER openMenu returns. openMenu closes
        // the
        // player's previous container first, and if that was this colonist's merchant menu, closing it calls
        // setTradingPlayer(null) - which would undo a trading player set beforehand and close the new screen next tick.
        serverPlayer.openMenu(
            new SimpleMenuProvider(
                (containerId, inventory, menuPlayer) -> new MerchantMenu(containerId, inventory, this),
                profession.title()
            )
        ).ifPresent(containerId -> {
            setTradingPlayer(serverPlayer);
            serverPlayer.connection.send(
                new ClientboundMerchantOffersPacket(containerId, getOffers(), 1, getVillagerXp(), showProgressBar(), canRestock())
            );
        });

        return InteractionResult.CONSUME;
    }

    @Override
    public void setTradingPlayer(@Nullable Player player) {
        this.tradingPlayer = player;
    }

    @Override
    public @Nullable Player getTradingPlayer() {
        return tradingPlayer;
    }

    @Override
    public @NotNull MerchantOffers getOffers() {
        if (offers == null) {
            var profession = getProfession();

            offers = profession == null ? new MerchantOffers() : profession.createOffers(this);
            offersReconciled = true;
        } else if (!offersReconciled) {
            offersReconciled = true;
            addMissingOffers();
        }

        return offers;
    }

    /**
     * A saved trade list never changes on its own, so a trade added to a profession later would never reach a colonist
     * already in the world. [stated] Oct 13: the electrician gained the W-Y faction license. Any offer the profession
     * makes now whose result the saved list does not have is appended.
     * <p>
     * [stated] Nov 26 - "update ... colonist sales to reflect the new recipes and costs": a saved offer for the SAME
     * trade (same thing given, same thing taken) whose price or amounts have since changed is brought up to date,
     * keeping how often it has been used since the last restock. Everything else saved is left alone.
     * </p>
     */
    private void addMissingOffers() {
        var profession = getProfession();

        if (profession == null || offers == null) {
            return;
        }

        for (var fresh : profession.createOffers(this)) {
            var known = false;

            for (int index = 0; index < offers.size(); index++) {
                var saved = offers.get(index);

                if (
                    ItemStack.isSameItemSameComponents(saved.getResult(), fresh.getResult())
                        && saved.getItemCostA().item().equals(fresh.getItemCostA().item())
                ) {
                    known = true;

                    if (
                        saved.getItemCostA().count() != fresh.getItemCostA().count()
                            || saved.getResult().getCount() != fresh.getResult().getCount()
                            || !saved.getItemCostB().equals(fresh.getItemCostB())
                    ) {
                        offers.set(
                            index,
                            new MerchantOffer(
                                fresh.getItemCostA(),
                                fresh.getItemCostB(),
                                fresh.getResult().copy(),
                                saved.getUses(),
                                fresh.getMaxUses(),
                                fresh.getXp(),
                                fresh.getPriceMultiplier(),
                                saved.getDemand()
                            )
                        );
                    }
                    break;
                }
            }

            if (!known) {
                offers.add(fresh);
            }
        }
    }

    @Override
    public void overrideOffers(@NotNull MerchantOffers offers) {
        this.offers = offers;
    }

    @Override
    public void notifyTrade(@NotNull MerchantOffer offer) {
        offer.increaseUses();
        tradedWith = true;

        // [stated] Dec 3 - a bucket paid in a trade comes back empty.
        if (tradingPlayer != null && !level().isClientSide) {
            ColonistTrades.returnContainers(tradingPlayer, offer);
        }

        var profession = getProfession();

        if (profession != null) {
            profession.onTrade(this, offer);
        }
    }

    @Override
    public void notifyTradeUpdated(@NotNull ItemStack stack) {}

    @Override
    public int getVillagerXp() {
        return 0;
    }

    @Override
    public void overrideXp(int xp) {}

    @Override
    public boolean showProgressBar() {
        return false;
    }

    @Override
    public @NotNull SoundEvent getNotifyTradeSound() {
        return SoundEvents.VILLAGER_YES;
    }

    @Override
    public boolean isClientSide() {
        return level().isClientSide;
    }

    /** Shown in the trade screen: out-of-stock trades say they will come back. */
    @Override
    public boolean canRestock() {
        return getProfession() != null;
    }

    // ------------------------------------------------------------------------------------------------------------
    // Save
    // ------------------------------------------------------------------------------------------------------------

    @Override
    public void addAdditionalSaveData(@NotNull CompoundTag compound) {
        super.addAdditionalSaveData(compound);

        if (professionId != null) {
            compound.putString(NBT_PROFESSION, professionId.toString());
        }

        if (workstationPos != null) {
            compound.putLong(NBT_WORKSTATION, workstationPos.asLong());
        }

        compound.put(NBT_PROFESSION_DATA, professionData.copy());
        compound.putLong(NBT_LAST_RESTOCK, lastRestock);

        if (bedPos != null) {
            compound.putLong(NBT_BED, bedPos.asLong());
        }

        compound.putBoolean(NBT_TRADED_WITH, tradedWith);

        if (offers != null) {
            MerchantOffers.CODEC.encodeStart(registryAccess().createSerializationContext(NbtOps.INSTANCE), offers)
                .result()
                .ifPresent(tag -> compound.put(NBT_OFFERS, tag));
        }
    }

    @Override
    public void readAdditionalSaveData(@NotNull CompoundTag compound) {
        super.readAdditionalSaveData(compound);

        // Dec 4 - the saved base speed is the old, slower one on every colonist made before the change (see
        // WALK_SPEED).
        var walkSpeed = getAttribute(Attributes.MOVEMENT_SPEED);

        if (walkSpeed != null && walkSpeed.getBaseValue() != WALK_SPEED) {
            walkSpeed.setBaseValue(WALK_SPEED);
        }

        professionId = compound.contains(NBT_PROFESSION) ? ResourceLocation.tryParse(compound.getString(NBT_PROFESSION)) : null;
        workstationPos = compound.contains(NBT_WORKSTATION) ? BlockPos.of(compound.getLong(NBT_WORKSTATION)) : null;
        professionData = compound.getCompound(NBT_PROFESSION_DATA).copy();
        lastRestock = compound.getLong(NBT_LAST_RESTOCK);
        bedPos = compound.contains(NBT_BED) ? BlockPos.of(compound.getLong(NBT_BED)) : null;
        offers = null;

        if (compound.contains(NBT_OFFERS)) {
            MerchantOffers.CODEC.parse(registryAccess().createSerializationContext(NbtOps.INSTANCE), compound.get(NBT_OFFERS))
                .result()
                .ifPresent(saved -> offers = saved);
        }

        // A colonist saved before Nov 26 has no flag: a trade used since its last restock still shows it was traded.
        tradedWith = compound.getBoolean(NBT_TRADED_WITH);
        if (!tradedWith && offers != null && professionId != null) {
            for (var offer : offers) {
                if (offer.getUses() > 0) {
                    tradedWith = true;
                    break;
                }
            }
        }
    }

    @Override
    public @NotNull Component getTypeName() {
        var profession = getProfession();

        return profession != null ? profession.title() : super.getTypeName();
    }
}
