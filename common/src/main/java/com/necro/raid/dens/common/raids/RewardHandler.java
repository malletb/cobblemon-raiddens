package com.necro.raid.dens.common.raids;

import com.cobblemon.mod.common.item.PokeBallItem;
import com.cobblemon.mod.common.pokemon.Pokemon;
import com.cobblemon.mod.common.util.PlayerExtensionsKt;
import com.necro.raid.dens.common.CobblemonRaidDens;
import com.necro.raid.dens.common.advancements.RaidDenCriteriaTriggers;
import com.necro.raid.dens.common.compat.ModCompat;
import com.necro.raid.dens.common.compat.cobbledollars.RaidDensCobbleDollarsCompat;
import com.necro.raid.dens.common.components.ModComponents;
import com.necro.raid.dens.common.data.raid.RaidBoss;
import com.necro.raid.dens.common.events.RaidEvents;
import com.necro.raid.dens.common.events.RewardPokemonEvent;
import com.necro.raid.dens.common.items.ModItems;
import com.necro.raid.dens.common.network.RaidDenNetworkMessages;
import com.necro.raid.dens.common.config.RaidConfig;
import com.necro.raid.dens.common.raids.helpers.RaidHelper;
import com.necro.raid.dens.common.util.ComponentUtils;
import me.shedaniel.autoconfig.AutoConfig;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;

import java.util.List;

public class RewardHandler {
    private final RaidBoss raidBoss;
    private final ServerPlayer player;
    private final boolean isCatchable;
    private final Pokemon cachedReward;

    private boolean captureAttempted = false;

    public RewardHandler(RaidBoss raidBoss, ServerPlayer player, boolean isCatchable, Pokemon cachedReward) {
        this.raidBoss = raidBoss;
        this.player = player;
        this.isCatchable = isCatchable;
        this.cachedReward = cachedReward == null ? null : cachedReward.clone(true, null);
    }

    public RewardHandler(RaidBoss raidBoss, ServerPlayer player, boolean isCatchable) {
        this(raidBoss, player, isCatchable, null);
    }

    public enum CaptureOutcome { ALREADY_TRIED, NOT_CATCHABLE, SUCCESS, FAIL }

    private boolean markCaptureAttempted() {
        if (captureAttempted) return false;
        captureAttempted = true;
        return true;
    }

    private int getCaptureChancePercent() {
        int chance = CobblemonRaidDens.CONFIG.getCaptureChance(this.raidBoss.getTier().name());
        return Math.max(0, Math.min(100, chance));
    }


    public CaptureOutcome attemptCapture() {
        if (!this.isCatchable) return CaptureOutcome.NOT_CATCHABLE;
        if (!markCaptureAttempted()) return CaptureOutcome.ALREADY_TRIED;

        int chance = getCaptureChancePercent();
        int roll = this.player.getRandom().nextInt(100); // 0..99
        boolean success = roll < chance;

        CobblemonRaidDens.LOGGER.info(
                "[CRD] CAPTURE_ROLL player={} tier={} chance={} roll={} success={}",
                player.getGameProfile().getName(),
                this.raidBoss.getTier().name(),
                chance,
                roll,
                success
        );

        if (!success) return CaptureOutcome.FAIL;

        boolean given = givePokemonToPlayer();
        return given ? CaptureOutcome.SUCCESS : CaptureOutcome.FAIL;
    }


    public void sendRewardMessage() {
        CobblemonRaidDens.LOGGER.error("[CRD] sendRewardMessage CALLED catchable={} tier={}",
                this.isCatchable, this.raidBoss.getTier());
        if (this.raidBoss.getDisplaySpecies() == null) this.raidBoss.createDisplayAspects();
        String speciesName = ((TranslatableContents) this.raidBoss.getDisplaySpecies().getTranslatedName().getContents()).getKey();
        int chance = this.isCatchable ? getCaptureChancePercent() : 0;
        CobblemonRaidDens.LOGGER.info("[CRD] sendRewardMessage -> {} catchable={} chance={}%",
                speciesName, this.isCatchable, chance);
        RaidDenNetworkMessages.REWARD_PACKET.accept(this.player, this.isCatchable, speciesName, chance);
        RaidHelper.REWARD_QUEUE.put(this.player.getUUID(), this);
    }

    public boolean givePokemonToPlayer() {
        if (!(this.player.getMainHandItem().getItem() instanceof PokeBallItem pokeBallItem)) {
            this.player.sendSystemMessage(ComponentUtils.getSystemMessage("message.cobblemonraiddens.reward.reward_not_pokeball"));
            return false;
        }

        Pokemon pokemon = this.cachedReward == null ? this.raidBoss.getRewardPokemon(this.player) : this.cachedReward;
        pokemon.setCaughtBall(pokeBallItem.getPokeBall());

        if (!RaidEvents.REWARD_POKEMON.postWithResult(new RewardPokemonEvent(this.player, pokemon))) return false;
        else if (!this.giveItemToPlayer()) return false;

        PlayerExtensionsKt.party(player).add(pokemon);
        this.player.getMainHandItem().consume(1, this.player);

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
}
