package net.lucihub.kazma;

import net.milkbowl.vault.economy.Economy;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.*;

public final class LuciHubKazma extends JavaPlugin implements Listener {
    private Economy economy;
    private final MiniMessage mm = MiniMessage.miniMessage();
    private NamespacedKey expiryKey, tierKey, typeKey, toolKey;
    private String title;
    private final Map<Integer, String> slotProducts = new HashMap<>();

    @Override public void onEnable() {
        saveDefaultConfig();
        expiryKey = new NamespacedKey(this, "expires_at");
        tierKey = new NamespacedKey("amethysttools", "amethyst_tier");
        typeKey = new NamespacedKey("amethysttools", "amethyst_type");
        toolKey = new NamespacedKey("amethysttools", "amethyst_tool");
        RegisteredServiceProvider<Economy> rsp = getServer().getServicesManager().getRegistration(Economy.class);
        if (rsp != null) economy = rsp.getProvider();
        if (economy == null) getLogger().severe("Vault ekonomi sağlayıcısı bulunamadı. EssentialsX Economy ve Vault yüklü olmalı.");
        title = getConfig().getString("menu-title", "✦ LUCIHUB KAZMA ✦");
        Bukkit.getPluginManager().registerEvents(this, this);
        Objects.requireNonNull(getCommand("kazma")).setExecutor(this::onCommand);
        Bukkit.getScheduler().runTaskTimer(this, this::expireOnlineTools, 20L, 20L);
        getLogger().info("LuciHubKazma etkin. Vault=" + (economy != null));
    }

    private boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player p)) { sender.sendMessage("Bu komut oyuncular içindir."); return true; }
        if (!p.hasPermission("lucihubkazma.use")) { msg(p, "no-permission"); return true; }
        openShop(p); return true;
    }

    private void openShop(Player p) {
        Inventory inv = Bukkit.createInventory(null, 27, mm.deserialize(title));
        slotProducts.clear();
        for (String tier : List.of("wooden", "stone", "iron", "golden", "diamond", "netherite")) {
            String path = "products." + tier;
            if (!getConfig().getBoolean(path + ".enabled", true)) continue;
            int slot = getConfig().getInt(path + ".slot", 10);
            Material mat = Material.matchMaterial(getConfig().getString(path + ".material", "DIAMOND_PICKAXE"));
            if (mat == null) mat = Material.DIAMOND_PICKAXE;
            ItemStack item = new ItemStack(mat);
            ItemMeta meta = item.getItemMeta();
            meta.displayName(mm.deserialize(getConfig().getString(path + ".name", tier)));
            long price = getConfig().getLong(path + ".price");
            long secs = getConfig().getLong(path + ".duration-seconds");
            meta.lore(List.of(
                mm.deserialize("<gray>Fiyat: <#C084FC>" + String.format(Locale.US, "%,d", price) + "$"),
                mm.deserialize("<gray>Süre: <white>" + duration(secs)),
                mm.deserialize("<yellow>Satın almak için tıkla")
            ));
            item.setItemMeta(meta); inv.setItem(slot, item); slotProducts.put(slot, tier);
        }
        p.openInventory(inv);
    }

    @EventHandler public void onClick(InventoryClickEvent e) {
        if (!(e.getWhoClicked() instanceof Player p)) return;
        if (e.getView().title().equals(mm.deserialize(title))) {
            e.setCancelled(true);
            if (e.getClickedInventory() == null || e.getClickedInventory() != e.getView().getTopInventory()) return;
            String tier = slotProducts.get(e.getRawSlot());
            if (tier != null) buy(p, tier);
            return;
        }
        ItemStack current = e.getCurrentItem();
        if (isTimed(current) && e.getClickedInventory() != null && (e.getClickedInventory() != e.getView().getBottomInventory() || e.isShiftClick())) e.setCancelled(true);
        if (isTimed(e.getCursor()) && e.getClickedInventory() != null && e.getClickedInventory() != e.getView().getBottomInventory()) e.setCancelled(true);
    }

    @EventHandler public void onDrag(InventoryDragEvent e) {
        if (isTimed(e.getOldCursor()) && e.getRawSlots().stream().anyMatch(s -> s < e.getView().getTopInventory().getSize())) e.setCancelled(true);
    }
    @EventHandler public void onDrop(PlayerDropItemEvent e) { if (isTimed(e.getItemDrop().getItemStack())) e.setCancelled(true); }
    @EventHandler public void onDeath(PlayerDeathEvent e) {
        e.getDrops().removeIf(this::isTimed);
        for (ItemStack it : e.getEntity().getInventory().getContents()) if (isTimed(it)) e.getEntity().getInventory().remove(it);
    }
    @EventHandler public void onJoin(PlayerJoinEvent e) { Bukkit.getScheduler().runTask(this, () -> scanAndExpire(e.getPlayer())); }

    private void buy(Player p, String tier) {
        if (economy == null) { p.sendMessage(mm.deserialize("<red>Ekonomi sistemi hazır değil.")); return; }
        if (hasTimedTool(p)) { msg(p, "already-has-tool"); return; }
        if (p.getInventory().firstEmpty() == -1) { msg(p, "inventory-full"); return; }
        String path = "products." + tier;
        double price = getConfig().getDouble(path + ".price");
        if (!economy.has(p, price)) { p.sendMessage(mm.deserialize(getConfig().getString("messages.no-money").replace("{price}", String.format(Locale.US, "%,d", (long)price)))); return; }
        economy.withdrawPlayer(p, price);
        int before = countAmethystTier(p, tier);
        Bukkit.dispatchCommand(Bukkit.getConsoleSender(), "amethysttools give " + tier + " pickaxe " + p.getName());
        Bukkit.getScheduler().runTaskLater(this, () -> {
            ItemStack found = findUntaggedTier(p, tier);
            if (found == null || countAmethystTier(p, tier) < before + 1) {
                economy.depositPlayer(p, price); msg(p, "purchase-error"); return;
            }
            long expires = System.currentTimeMillis() + getConfig().getLong(path + ".duration-seconds") * 1000L;
            found.editMeta(meta -> meta.getPersistentDataContainer().set(expiryKey, PersistentDataType.LONG, expires));
            String message = getConfig().getString("messages.purchased", "Satın alındı: {name}")
                .replace("{name}", getConfig().getString(path + ".name", tier))
                .replace("{duration}", duration(getConfig().getLong(path + ".duration-seconds")));
            p.sendMessage(mm.deserialize(message));
            p.closeInventory();
        }, 2L);
    }

    private int countAmethystTier(Player p, String tier) {
        int n = 0; for (ItemStack it : p.getInventory().getContents()) if (isAmethystTier(it, tier)) n += it.getAmount(); return n;
    }
    private ItemStack findUntaggedTier(Player p, String tier) {
        for (ItemStack it : p.getInventory().getContents()) if (isAmethystTier(it, tier) && !it.getItemMeta().getPersistentDataContainer().has(expiryKey, PersistentDataType.LONG)) return it;
        return null;
    }
    private boolean isAmethystTier(ItemStack it, String tier) {
        if (it == null || !it.hasItemMeta()) return false;
        PersistentDataContainer pdc = it.getItemMeta().getPersistentDataContainer();
        String t = pdc.get(tierKey, PersistentDataType.STRING);
        String type = pdc.get(typeKey, PersistentDataType.STRING);
        return tier.equalsIgnoreCase(t == null ? "" : t) && "pickaxe".equalsIgnoreCase(type == null ? "" : type) && pdc.has(toolKey);
    }
    private boolean isTimed(ItemStack it) { return it != null && it.hasItemMeta() && it.getItemMeta().getPersistentDataContainer().has(expiryKey, PersistentDataType.LONG); }
    private boolean hasTimedTool(Player p) { for (ItemStack it : p.getInventory().getContents()) if (isTimed(it)) return true; return false; }

    private void expireOnlineTools() { for (Player p : Bukkit.getOnlinePlayers()) scanAndExpire(p); }
    private void scanAndExpire(Player p) {
        long now = System.currentTimeMillis();
        for (int i = 0; i < p.getInventory().getSize(); i++) {
            ItemStack it = p.getInventory().getItem(i);
            if (isTimed(it) && it.getItemMeta().getPersistentDataContainer().getOrDefault(expiryKey, PersistentDataType.LONG, Long.MAX_VALUE) <= now) {
                p.getInventory().setItem(i, null); msg(p, "expired");
            }
        }
        ItemStack off = p.getInventory().getItemInOffHand();
        if (isTimed(off) && off.getItemMeta().getPersistentDataContainer().getOrDefault(expiryKey, PersistentDataType.LONG, Long.MAX_VALUE) <= now) p.getInventory().setItemInOffHand(null);
    }
    private void msg(Player p, String key) { p.sendMessage(mm.deserialize(getConfig().getString("messages." + key, "<red>İşlem başarısız."))); }
    private String duration(long s) {
        long h=s/3600, m=(s%3600)/60; return h>0 ? h+" saat"+(m>0?" "+m+" dk":"") : m+" dakika";
    }
}
