package io.github.ike2117.wildycraft.entity.mob;

import io.github.ike2117.wildycraft.registry.ModItems;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.*;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.*;
import net.minecraft.world.level.Level;

abstract class WildyMerchant extends net.minecraft.world.entity.PathfinderMob implements Merchant {
    private Player customer;
    private MerchantOffers offers = new MerchantOffers();
    private final MerchantOffers candidates = new MerchantOffers();
    private int resetDelay;

    protected WildyMerchant(EntityType<? extends WildyMerchant> type, Level level) {
        super(type, level);
        setPersistenceRequired();
    }

    protected static AttributeSupplier.Builder stats(double health, double speed, double damage) {
        return createMobAttributes().add(Attributes.MAX_HEALTH, health).add(Attributes.MOVEMENT_SPEED, speed)
                .add(Attributes.ATTACK_DAMAGE, damage);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1, false));
        goalSelector.addGoal(6, new RandomStrollGoal(this, 1));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 8));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this).setAlertOthers());
        if (this instanceof FremennikVillagerEntity)
            targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Monster.class, true));
    }

    //? if >=26.1 {
    @Override
    protected void addAdditionalSaveData(net.minecraft.world.level.storage.ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.store("Offers", MerchantOffers.CODEC, offers);
        output.putInt("ResetDelay", resetDelay);
    }

    @Override
    protected void readAdditionalSaveData(net.minecraft.world.level.storage.ValueInput input) {
        super.readAdditionalSaveData(input);
        offers = input.read("Offers", MerchantOffers.CODEC).orElseGet(MerchantOffers::new);
        resetDelay = input.getIntOr("ResetDelay", 0);
    }
    //?} else {
    /*@Override
    public void addAdditionalSaveData(net.minecraft.nbt.CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("ResetDelay", resetDelay);
        //? if >=1.21 {
        var ops = registryAccess().createSerializationContext(net.minecraft.nbt.NbtOps.INSTANCE);
        tag.put("Offers", MerchantOffers.CODEC.encodeStart(ops, offers).getOrThrow());
        //?} else {
        /^tag.put("Offers", offers.createTag());
        ^///?}
    }

    @Override
    public void readAdditionalSaveData(net.minecraft.nbt.CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        resetDelay = tag.getInt("ResetDelay");
        if (!tag.contains("Offers")) return;
        //? if >=1.21 {
        var ops = registryAccess().createSerializationContext(net.minecraft.nbt.NbtOps.INSTANCE);
        offers = MerchantOffers.CODEC.parse(ops, tag.get("Offers")).result().orElseGet(MerchantOffers::new);
        //?} else {
        /^offers = new MerchantOffers(tag.getCompound("Offers"));
        ^///?}
    }
    *///?}

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (!isAlive() || customer != null || player.isShiftKeyDown() || player.getItemInHand(hand).getItem() instanceof net.minecraft.world.item.SpawnEggItem) return InteractionResult.PASS;
        if (!isClientSide() && !getOffers().isEmpty()) {
            setTradingPlayer(player);
            openTradingScreen(player, getDisplayName(), 1);
        }
        return InteractionResult.SUCCESS;
    }

    @Override public boolean isClientSide() { return level().isClientSide(); }
    @Override public void setTradingPlayer(Player player) { customer = player; }
    @Override public Player getTradingPlayer() { return customer; }
    public boolean stillValid(Player player) { return customer == player && isAlive() && distanceToSqr(player) <= 64; }
    @Override public void overrideOffers(MerchantOffers offers) { this.offers = offers; }
    @Override public void notifyTradeUpdated(ItemStack stack) {}
    @Override public int getVillagerXp() { return 0; }
    @Override public void overrideXp(int xp) {}
    @Override public boolean showProgressBar() { return false; }
    @Override public SoundEvent getNotifyTradeSound() { return SoundEvents.VILLAGER_YES; }

    @Override
    public MerchantOffers getOffers() {
        if (offers.isEmpty() && !isClientSide()) addOffer();
        return offers;
    }

    @Override
    public void notifyTrade(MerchantOffer offer) {
        offer.increaseUses();
        if (offer == offers.get(offers.size() - 1)) resetDelay = 40;
    }

    @Override
    public void tick() {
        super.tick();
        if (customer != null || resetDelay <= 0 || --resetDelay != 0) return;
        for (MerchantOffer offer : offers) {
            if (offer.isOutOfStock()) offer.resetUses();
        }
        addOffer();
        addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.REGENERATION, 200));
    }

    private boolean chance(float probability) {
        float adjusted = probability + (float) Math.sqrt(offers.size()) * 0.2F;
        return random.nextFloat() < (adjusted > 0.9F ? 1.8F - adjusted : adjusted);
    }

    private void buy(Item item, int min, int max, float probability) {
        if (chance(probability)) offer(item, min + random.nextInt(Math.max(1, max - min)), null, Items.EMERALD, 1);
    }

    // Negative prices denote how many goods a single emerald buys.
    private void sell(Item item, int min, int max, float probability) {
        if (!chance(probability)) return;
        int price = min + random.nextInt(Math.max(1, max - min));
        offer(Items.EMERALD, Math.max(1, price), null, item, Math.max(1, -price));
    }

    private void offer(Item first, int count, Item second, Item result, int quantity) {
        //? if >=1.21 {
        candidates.add(new MerchantOffer(new ItemCost(first, count), java.util.Optional.ofNullable(second).map(ItemCost::new),
                new ItemStack(result, quantity), 7, 0, 0F));
        //?} else {
        /*candidates.add(new MerchantOffer(new ItemStack(first, count), second == null ? ItemStack.EMPTY : new ItemStack(second),
                new ItemStack(result, quantity), 7, 0, 0F));
        *///?}
    }

    private void addOffer() {
        candidates.clear();
        if (this instanceof CyrisusEntity) {
            offer(ModItems.SUQAH_HIDE.get(), 1, ModItems.SUQAH_TOOTH.get(), ModItems.DREAM_POTION.get(), 1);
        } else if (this instanceof LunarVillagerEntity) {
            sell(ModItems.COOK_FOOD_TABLET.get(), -16, -6, 0.6F);
            sell(ModItems.PLANK_MAKE_TABLET.get(), -10, -6, 0.6F);
            sell(ModItems.TUNE_BANE_TABLET.get(), -6, -2, 0.6F);
            if (chance(0.8F)) {
                for (Item tablet : new Item[]{ModItems.CURE_OTHER_TABLET.get(), ModItems.CURE_ME_TABLET.get(),
                        ModItems.CURE_GROUP_TABLET.get(), ModItems.FERTILE_SOIL_TABLET.get(),
                        ModItems.INSTANT_FARM_TABLET.get(), ModItems.HEAL_OTHER_TABLET.get(), ModItems.HEAL_GROUP_TABLET.get()}) {
                    offer(Items.EMERALD, 1, null, tablet, 6 + random.nextInt(12));
                }
            }
            buy(ModItems.COSMIC_RUNE.get(), 40, 56, 0.7F);
            buy(ModItems.MAGIC_PLANKS.get(), 22, 32, 0.7F);
            buy(ModItems.SAPPHIRE.get(), 3, 4, 0.6F);
            buy(ModItems.RUBY.get(), 2, 3, 0.6F);
            buy(Items.ENCHANTED_BOOK, 1, 1, 0.6F);
            buy(Items.EXPERIENCE_BOTTLE, 5, 8, 0.4F);
            buy(Items.WRITTEN_BOOK, 1, 1, 0.2F);
            sell(ModItems.ASTRAL_RUNE.get(), -12, -3, 0.6F);
            sell(ModItems.MOONCLAN_HAT.get(), 1, 1, 0.6F);
            sell(ModItems.MOONCLAN_ARMOR.get(), 3, 4, 0.6F);
            sell(ModItems.MOONCLAN_SKIRT.get(), 2, 3, 0.6F);
            sell(ModItems.MOONCLAN_BOOTS.get(), 1, 2, 0.6F);
            if (candidates.isEmpty()) offer(ModItems.CURE_OTHER_TABLET.get(), 1, null, Items.EMERALD, 1);
        } else {
            buy(Items.WHEAT, 18, 22, 0.9F);
            buy(Items.WHITE_WOOL, 14, 22, 0.5F);
            buy(Items.CHICKEN, 14, 18, 0.5F);
            buy(Items.COOKED_COD, 9, 13, 0.4F);
            sell(Items.BREAD, -4, -2, 0.9F);
            sell(Items.MELON_SLICE, -8, -4, 0.3F);
            sell(Items.FLINT_AND_STEEL, 3, 4, 0.3F);
            sell(Items.COOKED_CHICKEN, 1, 1, 0.3F);
            sell(Items.ARROW, -12, -8, 0.5F);
            sell(Items.IRON_SWORD, 7, 11, 0.5F);
            sell(Items.IRON_AXE, 6, 8, 0.3F);
            sell(Items.IRON_PICKAXE, 7, 9, 0.5F);
            sell(Items.CHAINMAIL_BOOTS, 5, 7, 0.1F);
            sell(Items.CHAINMAIL_HELMET, 5, 7, 0.1F);
            sell(Items.CHAINMAIL_CHESTPLATE, 11, 15, 0.1F);
            sell(Items.CHAINMAIL_LEGGINGS, 9, 11, 0.1F);
            sell(ModItems.RUNE_LONGSWORD.get(), 62, 64, 0.1F);
            sell(ModItems.YAKHIDE.get(), 2, 5, 0.4F);
            if (chance(0.5F)) offer(Items.GRAVEL, 10, Items.EMERALD, Items.FLINT, 4 + random.nextInt(2));
            if (candidates.isEmpty()) offer(Items.GOLD_INGOT, 8 + random.nextInt(2), null, Items.EMERALD, 1);
        }
        if (candidates.isEmpty()) return;
        MerchantOffer selected = candidates.get(random.nextInt(candidates.size()));
        for (MerchantOffer existing : offers) {
            if (existing.getCostA().getItem() == selected.getCostA().getItem()
                    && existing.getResult().getItem() == selected.getResult().getItem()) return;
        }
        offers.add(selected);
    }
}
