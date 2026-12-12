package dev.cgs.mc.charity.donations;

import dev.cgs.mc.charity.CharityMain;
import dev.cgs.mc.charity.donations.DonationEffect.Tier;
import dev.cgs.mc.charity.teams.Teams;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.sound.Sound;
import org.bukkit.Bukkit;
import org.bukkit.attribute.Attributable;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.inventory.ItemStack;
import org.bukkit.Material;
import net.kyori.adventure.sound.Sound;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.enchantments.Enchantment;
import io.papermc.paper.datacomponent.item.Equippable;
import io.papermc.paper.datacomponent.DataComponentTypes;
import net.kyori.adventure.text.Component;
import org.bukkit.inventory.EquipmentSlot;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.NamespacedKey;
import net.kyori.adventure.text.format.TextDecoration;

@DonationEffect.Meta(key = "festive", name = "Mandatory Festivity", tier = Tier.TIER_1)
public class MandatoryFestiveEffect extends DonationEffect implements Listener {
  public boolean active = false;
  @Override
  public void start(CharityMain plugin) {
    lock();
    active = true;
    Teams.get().playSound(
        Sound.sound(Key.key("block.bell.use"), Sound.Source.MASTER, 0.9f, 1.0f),
        Sound.Emitter.self());
    Bukkit.getScheduler().runTaskLater(plugin, () -> {
      this.active = false;
      unlock();
      var onlinePlayers = plugin.getServer().getOnlinePlayers();
      onlinePlayers.forEach(player -> {
        // ok you are free
        removeBindingFromHat(player);
        player.playSound(
            Sound.sound(Key.key("entity.player.levelup"), Sound.Source.MASTER, 1.0f, 1.0f));
      });
    }, 20 * 60 * 5); // 5 minutes
      // give everyone a fun hat :)
      var onlinePlayers = plugin.getServer().getOnlinePlayers();
      onlinePlayers.forEach(player -> {
        ItemStack helmet = player.getInventory().getHelmet();
        if (helmet != null && !helmet.getType().isAir()) {
          player.getInventory().setHelmet(null);
          player.give(helmet);
        }
        ItemStack hat = new ItemStack(Material.STICK);
        ItemMeta meta = hat.getItemMeta();
        meta.addEnchant(Enchantment.BINDING_CURSE, 1, true);
        meta.setItemModel(new NamespacedKey("custom", "red_hat"));
        hat.setItemMeta(meta);
        hat.setData(DataComponentTypes.CUSTOM_NAME,
          Component.text("Festive Hat", NamedTextColor.GOLD)
          .decoration(TextDecoration.ITALIC, false));
        hat.setData(DataComponentTypes.EQUIPPABLE,
          Equippable.equippable(EquipmentSlot.HEAD)
          .dispensable(true)
          .swappable(true)
          .build());
        player.getInventory().setHelmet(hat);
      });
  }

  public boolean removeBindingFromHat(Player player) {
    ItemStack helmet = player.getInventory().getHelmet();
    if (helmet == null || helmet.getType().isAir()) return false;
    if (helmet.getType() != Material.STICK) return false;

    if (!helmet.containsEnchantment(Enchantment.BINDING_CURSE)) return false;

    helmet.removeEnchantment(Enchantment.BINDING_CURSE);
    player.getInventory().setHelmet(helmet);
    return true;
  }

  @EventHandler
  public void onLogin(PlayerJoinEvent event) {
    if (active) return;
    Player player = event.getPlayer();
    removeBindingFromHat(player);
  }
}
