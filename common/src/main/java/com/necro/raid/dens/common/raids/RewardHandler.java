package com.necro.raid.dens.common.raids;

import com.cobblemon.mod.common.item.PokeBallItem;
import com.cobblemon.mod.common.pokeball.PokeBall;
import com.cobblemon.mod.common.pokemon.Pokemon;
import com.cobblemon.mod.common.util.PlayerExtensionsKt;
import com.cobblemon.mod.common.entity.pokemon.PokemonEntity;
import com.cobblemon.mod.common.api.pokeball.catching.CatchRateModifier;
import com.necro.raid.dens.common.advancements.RaidDenCriteriaTriggers;
import com.necro.raid.dens.common.CobblemonRaidDens;
import com.necro.raid.dens.common.compat.ModCompat;
import com.necro.raid.dens.common.compat.cobbledollars.RaidDensCobbleDollarsCompat;
import com.necro.raid.dens.common.components.ModComponents;
import com.necro.raid.dens.common.events.RaidEvents;
import com.necro.raid.dens.common.events.RewardPokemonEvent;
import com.necro.raid.dens.common.items.ModItems;
import com.necro.raid.dens.common.network.RaidDenNetworkMessages;
import com.necro.raid.dens.common.network.packets.RewardPacket;
import net.minecraft.util.Mth;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.Objects;

public class RewardHandler {
    private final RaidBoss raidBoss;
    private final ServerPlayer player;
    private final boolean isCatchable;
    private final Pokemon bossPokemon;
    private final PokemonEntity bossEntity;

    private final Pokemon cachedReward;
    private int lastSentChance = -1;
    private String lastBallId = null;

    public RewardHandler(RaidBoss raidBoss, ServerPlayer player, boolean isCatchable, Pokemon cachedReward, Pokemon bossPokemon, PokemonEntity bossEntity) {
        this.raidBoss = raidBoss;
        this.player = player;
        this.isCatchable = isCatchable;
        this.cachedReward = cachedReward;
        this.bossPokemon = bossPokemon;
        this.bossEntity = bossEntity;
    }

    public RewardHandler(RaidBoss raidBoss, ServerPlayer player, boolean isCatchable) {
        this(raidBoss, player, isCatchable, null, null, null);
    }

    public void sendRewardMessage() {
        if (this.raidBoss.getDisplaySpecies() == null) this.raidBoss.createDisplayAspects();
        String speciesName = ((TranslatableContents) this.raidBoss.getDisplaySpecies().getTranslatedName().getContents()).getKey();
        RaidDenNetworkMessages.REWARD_PACKET.accept(this.player, new RewardPacket(
            this.isCatchable,
            speciesName,
            this.getCaptureChanceFor(this.player.getMainHandItem())
        ));
        RaidHelper.REWARD_QUEUE.put(this.player.getUUID(), this);
        this.tickCaptureChance();
    }

    public void handlePass() {
        this.giveItemToPlayer();
        this.player.sendSystemMessage(RaidHelper.getSystemMessage("message.cobblemonraiddens.reward.reward_item"));
        this.giveCurrency();
        RaidHelper.REWARD_QUEUE.remove(this.player.getUUID());
    }

    public void handleCatchAttempt() {
        if (!this.isCatchable) {
            this.handlePass();
            return;
        }

        ItemStack stack = this.player.getMainHandItem();
        if (!(stack.getItem() instanceof PokeBallItem pokeBallItem)) {
            this.player.sendSystemMessage(RaidHelper.getSystemMessage("message.cobblemonraiddens.reward.reward_not_pokeball"));
            return;
        }

        int roll = this.player.getRandom().nextInt(100);
        if (roll < this.getCaptureChanceFor(this.player.getMainHandItem())) {
            if (this.givePokemonToPlayer(pokeBallItem)) {
                this.consumeBall(stack);
                this.player.sendSystemMessage(RaidHelper.getSystemMessage("message.cobblemonraiddens.reward.reward_pokemon"));
            }
            else {
                this.giveItemToPlayer();
                this.consumeBall(stack);
                this.player.sendSystemMessage(RaidHelper.getSystemMessage("message.cobblemonraiddens.reward.reward_item"));
            }
        }
        else {
            this.giveItemToPlayer();
            this.consumeBall(stack);
            this.player.sendSystemMessage(RaidHelper.getSystemMessage("message.cobblemonraiddens.reward.capture_failed"));
        }

        this.giveCurrency();
        RaidHelper.REWARD_QUEUE.remove(this.player.getUUID());
    }

    public boolean givePokemonToPlayer(PokeBallItem pokeBallItem) {
        Pokemon pokemon = this.cachedReward == null ? this.raidBoss.getRewardPokemon(this.player) : this.cachedReward;
        pokemon.setCaughtBall(pokeBallItem.getPokeBall());

        if (!RaidEvents.REWARD_POKEMON.postWithResult(new RewardPokemonEvent(this.player, pokemon))) return false;
        else if (!this.giveItemToPlayer()) return false;

        PlayerExtensionsKt.party(player).add(pokemon);

        RaidDenCriteriaTriggers.triggerRaidShiny(this.player, pokemon);
        return true;
    }

    public boolean giveItemToPlayer() {
        ItemStack raidPouch = this.buildRaidPouch();
        List<ItemStack> rewards = this.raidBoss.getRandomRewards(this.player.serverLevel());
        rewards.addFirst(raidPouch);
        for (ItemStack item : rewards) {
            if (!this.player.getInventory().add(item)) {
                ItemEntity itemEntity = this.player.drop(item, false);
                if (itemEntity == null) continue;
                itemEntity.setNoPickUpDelay();
                itemEntity.setTarget(this.player.getUUID());
            }
        }
        return true;
    }

    public void giveCurrency() {
        if (!ModCompat.COBBLEDOLLARS.isLoaded()) return;
        else if (this.raidBoss.getCurrency() <= 0) return;
        RaidDensCobbleDollarsCompat.addCurrency(player, this.raidBoss.getCurrency());
    }

    private ItemStack buildRaidPouch() {
        ItemStack item = ModItems.RAID_POUCH.value().getDefaultInstance();
        item.set(ModComponents.TIER_COMPONENT.value(),  this.raidBoss.getTier());
        item.set(ModComponents.FEATURE_COMPONENT.value(), this.raidBoss.getFeature());
        item.set(ModComponents.TYPE_COMPONENT.value(),  this.raidBoss.getType());
        return item;
    }

    public void tickCaptureChance() {
        int chance = this.getCaptureChanceFor(this.player.getMainHandItem());
        String ballId = this.getBallId(this.player.getMainHandItem());
        if (chance == this.lastSentChance && Objects.equals(ballId, this.lastBallId)) return;
        this.lastSentChance = chance;
        this.lastBallId = ballId;
        RaidDenNetworkMessages.CAPTURE_CHANCE.accept(this.player, chance);
    }

    private int getCaptureChanceFor(ItemStack stack) {
        int base = this.getBaseCaptureChance();
        if (!(stack.getItem() instanceof PokeBallItem pokeBallItem)) return 0;

        PokeBall ball = pokeBallItem.getPokeBall();
        CatchRateModifier modifier = ball.getCatchRateModifier();
        if (modifier.isGuaranteed()) return 100;
        if (this.bossPokemon == null || this.bossEntity == null) return base;
        if (!modifier.isValid(this.bossEntity, this.bossPokemon)) return base;

        float modified = modifier.modifyCatchRate(base, this.bossEntity, this.bossPokemon);
        return Mth.clamp(Math.round(modified), 0, 100);
    }

    private void consumeBall(ItemStack stack) {
        stack.consume(1, this.player);
    }

    private String getBallId(ItemStack stack) {
        if (!(stack.getItem() instanceof PokeBallItem pokeBallItem)) return null;
        ResourceLocation name = pokeBallItem.getPokeBall().getName();
        return name == null ? null : name.toString();
    }

    private int getBaseCaptureChance() {
        int chance = CobblemonRaidDens.CONFIG.capture_chances.getOrDefault(this.raidBoss.getTier().name(), 0);
        return Mth.clamp(chance, 0, 100);
    }
}
