package dev.cgs.mc.charity.donations;

import dev.cgs.mc.charity.CharityMain;
import dev.cgs.mc.charity.donations.DonationEffect.Tier;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.entity.Slime;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.List;

@DonationEffect.Meta(key = "slime_rain", name = "Slime Rain", tier = Tier.TIER_1)
public class SlimeRainEffect extends DonationEffect {

  public void rainSlimes(Player player, int count) {
    Location center = player.getLocation();
    var random = java.util.concurrent.ThreadLocalRandom.current();

    for (int i = 0; i < count; i++) {
        double x = center.getX() + random.nextDouble(-5, 5);
        double z = center.getZ() + random.nextDouble(-5, 5);
        double y = Math.min(center.getY() + 30, center.getWorld().getMaxHeight() - 1);

        Location spawn = new Location(center.getWorld(), x, y, z);

        center.getWorld().spawn(spawn, Slime.class, slime -> {
            slime.setSize(random.nextInt(1, 4));
            slime.addPotionEffect(new PotionEffect(
                PotionEffectType.SLOW_FALLING, 20 * 30, 0));
        });
    }
  }

  @Override
  public void start(CharityMain plugin) {
    var onlinePlayers = plugin.getServer().getOnlinePlayers();
    onlinePlayers.forEach(player -> rainSlimes(player, 5));
  }
}
