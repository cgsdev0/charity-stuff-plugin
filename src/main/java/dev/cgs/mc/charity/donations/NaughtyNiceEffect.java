package dev.cgs.mc.charity.donations;

import dev.cgs.mc.charity.CharityMain;
import dev.cgs.mc.charity.donations.DonationEffect.Tier;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.entity.Player;
import java.util.concurrent.ThreadLocalRandom;

import java.util.List;

@DonationEffect.Meta(key = "naughty_nice", name = "Naughty or Nice", tier = Tier.TIER_1)
public class NaughtyNiceEffect extends DonationEffect {
  public void giveRandomReward(Player player) {
    int roll = ThreadLocalRandom.current().nextInt(100); // 0-99

    Material reward;
    if (roll < 50)      reward = Material.COAL;
    else if (roll < 70) reward = Material.IRON_INGOT;
    else if (roll < 85) reward = Material.GOLD_INGOT;
    else if (roll < 95) reward = Material.DIAMOND;
    else                reward = Material.NETHERITE_INGOT;

    player.give(new ItemStack(reward));
  }

  @Override
  public void start(CharityMain plugin) {
    var onlinePlayers = plugin.getServer().getOnlinePlayers();
    onlinePlayers.forEach(player -> giveRandomReward(player));
  }
}
