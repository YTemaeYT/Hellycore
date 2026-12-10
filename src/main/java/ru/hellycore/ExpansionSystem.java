package ru.hellycore;

import org.bukkit.*;
import org.bukkit.command.*;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.*;
import org.bukkit.event.*;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.*;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.*;
import org.bukkit.NamespacedKey;
import java.util.*;

public final class ExpansionSystem implements Listener, CommandExecutor {
    private final JavaPlugin plugin;
    private final NamespacedKey relicKey;
    private final NamespacedKey kindKey;
    private static final String MERCHANT="§8ТОРГОВЕЦ • §6ЗА ДОЛЛАРЫ";
    private static final String GEMS="§8ОЛИМП • §dМАГАЗИН ГЕМОВ";
    private static final String RELICS="§8РЕЛИКВИИ • §5АРТЕФАКТЫ";
    private static final Material[] MERCHANT_ITEMS={Material.IRON_INGOT,Material.GOLD_INGOT,Material.DIAMOND,Material.EMERALD,Material.OBSIDIAN,Material.GOLDEN_APPLE,Material.ENDER_PEARL,Material.EXPERIENCE_BOTTLE,Material.TOTEM_OF_UNDYING,Material.NETHERITE_INGOT};
    private static final double[] MERCHANT_PRICES={35,60,450,250,80,180,120,45,2500,6000};
    private static final Material[] GEM_ITEMS={Material.DIAMOND_BLOCK,Material.NETHERITE_INGOT,Material.ELYTRA,Material.ENCHANTED_GOLDEN_APPLE,Material.SHULKER_BOX,Material.TOTEM_OF_UNDYING};
    private static final int[] GEM_PRICES={12,25,90,18,35,30};
    private static final String[] GEM_NAMES={"Алмазный блок","Незеритовый слиток","Элитры","Зачарованное золотое яблоко","Шалкеровый ящик","Тотем бессмертия"};

    public ExpansionSystem(JavaPlugin plugin){
        this.plugin=plugin; this.relicKey=new NamespacedKey(plugin,"helly_relic"); this.kindKey=new NamespacedKey(plugin,"helly_kind");
        plugin.getServer().getPluginManager().registerEvents(this,plugin);
        for(String c:new String[]{"merchant","shop","relics"}) if(plugin.getCommand(c)!=null) plugin.getCommand(c).setExecutor(this);
    }
    private String moneyPath(Player p){return "players."+p.getUniqueId()+".balance";}
    private String gemsPath(Player p){return "players."+p.getUniqueId()+".gems";}
    private double money(Player p){return plugin.getConfig().getDouble(moneyPath(p),plugin.getConfig().getDouble("settings.start-balance",100));}
    private int gems(Player p){return plugin.getConfig().getInt(gemsPath(p),0);}
    private ItemStack named(Material m,String name,String lore){ItemStack i=new ItemStack(m);ItemMeta x=i.getItemMeta();x.setDisplayName(name);x.setLore(Arrays.asList(lore.split("\\n")));i.setItemMeta(x);return i;}
    private ItemStack relic(Material m,String name,String kind,String lore){
        ItemStack i=named(m,name,lore);ItemMeta x=i.getItemMeta();x.getPersistentDataContainer().set(relicKey,PersistentDataType.BYTE,(byte)1);x.getPersistentDataContainer().set(kindKey,PersistentDataType.STRING,kind);
        if(kind.equals("stormblade")){enchant(x,"sharpness",6);enchant(x,"fire_aspect",2);enchant(x,"unbreaking",5);}
        if(kind.equals("voidpick")){enchant(x,"efficiency",6);enchant(x,"fortune",4);enchant(x,"unbreaking",5);}
        if(kind.equals("guardian")){enchant(x,"protection",5);enchant(x,"unbreaking",5);}
        i.setItemMeta(x);return i;
    }
    private void enchant(ItemMeta m,String key,int level){Enchantment e=Enchantment.getByKey(NamespacedKey.minecraft(key));if(e!=null)m.addEnchant(e,level,true);}
    private void open(Player p,String title,ItemStack[] items){Inventory inv=Bukkit.createInventory(null,27,title);for(int i=0;i<items.length;i++)inv.setItem(10+i,items[i]);p.openInventory(inv);}
    private void openMerchant(Player p){ItemStack[] a=new ItemStack[10];for(int i=0;i<a.length;i++){a[i]=named(MERCHANT_ITEMS[i], "§e"+MERCHANT_ITEMS[i].name(),"§7Цена: §6"+(int)MERCHANT_PRICES[i]+"$\n§aНажми, чтобы купить");}open(p,MERCHANT,a);}
    private void openGems(Player p){ItemStack[] a=new ItemStack[6];for(int i=0;i<a.length;i++)a[i]=named(GEM_ITEMS[i],"§d"+GEM_NAMES[i],"§7Цена: §d"+GEM_PRICES[i]+" гемов\n§aНажми, чтобы купить");open(p,GEMS,a);}
    private void openRelics(Player p){ItemStack[] a={
        relic(Material.NETHERITE_SWORD,"§5Меч Бури","stormblade","§7Легендарный клинок\n§7Острый удар и огонь."),
        relic(Material.NETHERITE_PICKAXE,"§3Кирка Пустоты","voidpick","§7Инструмент шахтёра\n§7Улучшенная добыча."),
        relic(Material.NETHERITE_CHESTPLATE,"§bДоспех Стража","guardian","§7Защита древнего ордена."),
        relic(Material.TOTEM_OF_UNDYING,"§dАвтототем","autototem","§7Автоматически спасает владельца\n§7из инвентаря."),
        relic(Material.TOTEM_OF_UNDYING,"§cТотем Исцеления","healing","§7При спасении восстанавливает здоровье."),
        relic(Material.AMETHYST_SHARD,"§5Комбо-тотем","combo","§7Спасение, лечение и временная защита.")
    };open(p,RELICS,a);}
    private boolean buy(Player p,Material m,double price){if(money(p)<price){p.sendMessage("§cНедостаточно долларов.");return false;}plugin.getConfig().set(moneyPath(p),money(p)-price);plugin.saveConfig();give(p,new ItemStack(m));p.sendMessage("§aПокупка успешна.");return true;}
    private void give(Player p,ItemStack item){Map<Integer,ItemStack> extra=p.getInventory().addItem(item);for(ItemStack x:extra.values())p.getWorld().dropItemNaturally(p.getLocation(),x);}
    private void buyGems(Player p,int index){int price=GEM_PRICES[index];if(gems(p)<price){p.sendMessage("§cНедостаточно гемов. Баланс: "+gems(p));return;}plugin.getConfig().set(gemsPath(p),gems(p)-price);plugin.saveConfig();give(p,new ItemStack(GEM_ITEMS[index]));p.sendMessage("§aПокупка за гемы выполнена.");}
    private void buyRelic(Player p,int index){ItemStack item;switch(index){
        case 0:item=relic(Material.NETHERITE_SWORD,"§5Меч Бури","stormblade","§7Легендарный клинок");break;
        case 1:item=relic(Material.NETHERITE_PICKAXE,"§3Кирка Пустоты","voidpick","§7Легендарный инструмент");break;
        case 2:item=relic(Material.NETHERITE_CHESTPLATE,"§bДоспех Стража","guardian","§7Древняя броня");break;
        case 3:item=relic(Material.TOTEM_OF_UNDYING,"§dАвтототем","autototem","§7Автоматическое спасение");break;
        case 4:item=relic(Material.TOTEM_OF_UNDYING,"§cТотем Исцеления","healing","§7Исцеление при спасении");break;
        default:item=relic(Material.AMETHYST_SHARD,"§5Комбо-тотем","combo","§7Полный защитный эффект");break;
    }give(p,item);p.sendMessage("§dАртефакт получен.");}
    @Override public boolean onCommand(CommandSender s,Command c,String label,String[] args){if(!(s instanceof Player p)){s.sendMessage("Только игрок.");return true;}switch(c.getName().toLowerCase(Locale.ROOT)){case "merchant":openMerchant(p);break;case "shop":openGems(p);break;case "relics":openRelics(p);break;}return true;}
    @EventHandler public void click(InventoryClickEvent e){if(!(e.getWhoClicked() instanceof Player p))return;String title=e.getView().getTitle();if(!title.equals(MERCHANT)&&!title.equals(GEMS)&&!title.equals(RELICS))return;e.setCancelled(true);int slot=e.getRawSlot()-10;if(slot<0)return;
        if(title.equals(MERCHANT)&&slot<MERCHANT_ITEMS.length)buy(p,MERCHANT_ITEMS[slot],MERCHANT_PRICES[slot]);
        else if(title.equals(GEMS)&&slot<GEM_ITEMS.length)buyGems(p,slot);
        else if(title.equals(RELICS)&&slot<6)buyRelic(p,slot);
    }
    @EventHandler public void relicHit(EntityDamageByEntityEvent e){if(!(e.getDamager() instanceof Player p))return;ItemStack hand=p.getInventory().getItemInMainHand();if(!hand.hasItemMeta())return;String k=hand.getItemMeta().getPersistentDataContainer().get(kindKey,PersistentDataType.STRING);if("stormblade".equals(k)&&e.getEntity() instanceof LivingEntity target){target.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS,50,1));target.setFireTicks(60);}}
    @EventHandler(priority=EventPriority.HIGHEST) public void autoTotem(EntityDamageByEntityEvent e){if(!(e.getEntity() instanceof Player p)||e.isCancelled()||p.getHealth()-e.getFinalDamage()>0)return;int found=-1;String kind=null;ItemStack[] contents=p.getInventory().getContents();for(int i=0;i<contents.length;i++){ItemStack it=contents[i];if(it==null||!it.hasItemMeta())continue;String k=it.getItemMeta().getPersistentDataContainer().get(kindKey,PersistentDataType.STRING);if(k!=null&&(k.equals("autototem")||k.equals("healing")||k.equals("combo"))){found=i;kind=k;break;}}if(found<0)return;
        e.setCancelled(true);p.setHealth(1.0);contents[found].setAmount(contents[found].getAmount()-1);p.getInventory().setContents(contents);
        p.addPotionEffect(new PotionEffect(PotionEffectType.REGENERATION,kind.equals("autototem")?100:200,kind.equals("combo")?2:1));p.addPotionEffect(new PotionEffect(PotionEffectType.ABSORPTION,kind.equals("combo")?2400:100,kind.equals("combo")?2:1));p.addPotionEffect(new PotionEffect(PotionEffectType.FIRE_RESISTANCE,kind.equals("combo")?2400:800,0));p.sendMessage("§d✦ Артефакт спас тебя от гибели!");
    }
}