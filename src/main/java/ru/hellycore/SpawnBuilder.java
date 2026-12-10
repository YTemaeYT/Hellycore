package ru.hellycore;

import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.block.Sign;
import org.bukkit.command.*;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

public final class SpawnBuilder implements CommandExecutor {
    private final JavaPlugin plugin;
    public SpawnBuilder(JavaPlugin plugin) {
        this.plugin=plugin;
        if(plugin.getCommand("spawnbuild")!=null) plugin.getCommand("spawnbuild").setExecutor(this);
    }
    private void put(World w,int x,int y,int z,Material m){w.getBlockAt(x,y,z).setType(m,false);}
    private void fill(World w,int x1,int x2,int z1,int z2,int y,Material m){
        for(int x=x1;x<=x2;x++)for(int z=z1;z<=z2;z++)put(w,x,y,z,m);
    }
    private void line(World w,int x1,int z1,int x2,int z2,int y,Material m){
        int dx=Integer.compare(x2,x1),dz=Integer.compare(z2,z1),x=x1,z=z1;
        while(true){put(w,x,y,z,m);if(x==x2&&z==z2)break;if(x!=x2)x+=dx;if(z!=z2)z+=dz;}
    }
    private void ring(World w,int cx,int cz,int y,int rx,int rz,Material m){
        for(int x=-rx;x<=rx;x++)for(int z=-rz;z<=rz;z++){
            double v=(double)x*x/(rx*rx)+(double)z*z/(rz*rz);
            if(v<=1.08&&v>=0.88)put(w,cx+x,y,cz+z,m);
        }
    }
    private void stairs(World w,int cx,int z,int y,int width,int depth,boolean orange){
        for(int d=0;d<depth;d++)for(int x=-width/2;x<=width/2;x++){
            put(w,cx+x,y+d/2,z+d,Material.QUARTZ_STAIRS);
            if(orange&&Math.abs(x)<=1)put(w,cx+x,y+d/2,z+d,Material.ORANGE_CONCRETE);
        }
    }
    private void pillar(World w,int x,int y,int z,int h){
        for(int i=0;i<h;i++){put(w,x,y+i,z,Material.QUARTZ_PILLAR);if(i%4==0)put(w,x,y+i+1,z,Material.SMOOTH_QUARTZ);}
    }
    private void sakura(World w,int x,int y,int z){
        for(int i=0;i<5;i++)put(w,x,y+i,z,Material.CHERRY_LOG);
        for(int dx=-3;dx<=3;dx++)for(int dz=-3;dz<=3;dz++)for(int dy=3;dy<=6;dy++)
            if(Math.abs(dx)+Math.abs(dz)+Math.abs(dy-4)<=7)put(w,x+dx,y+dy,z+dz,Material.CHERRY_LEAVES);
    }
    private void board(World w,int x,int y,int z,String title,String line){
        Block b=w.getBlockAt(x,y,z);b.setType(Material.OAK_SIGN,false);
        if(b.getState() instanceof Sign s){s.setLine(0,"§6§l"+title);s.setLine(1,"§f"+line);s.setLine(2,"§7HellyCore");s.update(true,false);}
    }
    private void booth(World w,int x,int y,int z,Material roof,String title,String cmd){
        fill(w,x-3,x+3,z-3,z+3,y,Material.SMOOTH_QUARTZ);
        for(int dx:new int[]{-3,3})for(int dz:new int[]{-3,3})pillar(w,x+dx,y+1,z+dz,4);
        fill(w,x-3,x+3,z-3,z+3,y+5,roof);
        put(w,x,y+1,z,Material.BARREL);board(w,x,y+2,z+2,title,cmd);
        for(int dx=-2;dx<=2;dx++)put(w,x+dx,y+1,z-3,Material.QUARTZ_SLAB);
    }
    private void buildArena(World w,int cx,int y,int cz){
        int ax=cx+78,az=cz+5;
        for(int x=ax-43;x<=ax+43;x++)for(int z=az-43;z<=az+43;z++)
            if((x-ax)*(x-ax)+(z-az)*(z-az)<=43*43)put(w,x,y,z,Material.POLISHED_BLACKSTONE);
        disk(w,ax,y+1,az,38,Material.POLISHED_BLACKSTONE_BRICKS);
        disk(w,ax,y+2,az,34,Material.CRIMSON_NYLIUM);
        ring(w,ax,az,y+3,43,43,Material.SMOOTH_QUARTZ);
        ring(w,ax,az,y+4,41,41,Material.ORANGE_CONCRETE);
        ring(w,ax,az,y+5,43,43,Material.QUARTZ_BLOCK);
        for(int a=0;a<360;a+=10){
            double r=Math.toRadians(a);int x=ax+(int)Math.round(Math.cos(r)*41),z=az+(int)Math.round(Math.sin(r)*41);
            pillar(w,x,y+4,z,8);
        }
        line(w,cx+22,cz+5,ax-43,az,y+2,Material.SMOOTH_QUARTZ);
        line(w,cx+22,cz+6,ax-43,az+1,y+2,Material.ORANGE_CONCRETE);
        board(w,ax,y+6,az-38,"ЗОНА ИСПЫТАНИЙ","Паркур без боя");
    }
    private void disk(World w,int cx,int y,int cz,int r,Material m){
        for(int x=-r;x<=r;x++)for(int z=-r;z<=r;z++)if(x*x+z*z<=r*r)put(w,cx+x,y,cz+z,m);
    }
    private void buildCasino(World w,int cx,int y,int cz){
        int kx=cx-78,kz=cz+5;
        for(int x=kx-28;x<=kx+28;x++)for(int z=kz-24;z<=kz+24;z++)
            if((x-kx)*(x-kx)+(z-kz)*(z-kz)<=28*28)put(w,x,y,z,Material.SMOOTH_QUARTZ);
        ring(w,kx,kz,y+1,28,24,Material.ORANGE_CONCRETE);
        ring(w,kx,kz,y+2,26,22,Material.QUARTZ_BLOCK);
        for(int x=kx-20;x<=kx+20;x+=10)booth(w,x,y+1,kz,Material.ORANGE_CONCRETE,"АРКАДА","/quests");
        board(w,kx,y+5,kz-18,"АРКАДА","Мини-игры без ставок");
        line(w,cx-22,cz+5,kx+28,kz,y+1,Material.SMOOTH_QUARTZ);
    }
    private void build(Player p){
        World w=p.getWorld();int cx=p.getLocation().getBlockX(),cz=p.getLocation().getBlockZ(),y=p.getLocation().getBlockY()-1;
        // Two-level central plaza: white floor, orange geometric inlays, stairs and side terraces.
        fill(w,cx-34,cx+34,cz-38,cz+38,y,Material.SMOOTH_QUARTZ);
        fill(w,cx-30,cx+30,cz-34,cz+34,y+1,Material.WHITE_CONCRETE);
        for(int r=4;r<=25;r+=4)ring(w,cx,cz,y+2,r,r,Material.ORANGE_CONCRETE);
        fill(w,cx-2,cx+2,cz-33,cz+33,y+2,Material.ORANGE_CONCRETE);
        fill(w,cx-1,cx+1,cz-33,cz+33,y+2,Material.SMOOTH_QUARTZ);
        // rear upper platform with leaderboards
        fill(w,cx-28,cx+28,cz-66,cz-39,y+5,Material.SMOOTH_QUARTZ);
        fill(w,cx-24,cx+24,cz-62,cz-43,y+6,Material.WHITE_CONCRETE);
        stairs(w,cx,cz-39,y+1,13,9,true);
        for(int side:new int[]{-1,1})for(int n=0;n<3;n++){
            int bx=cx+side*(20+n*3),bz=cz-55;
            pillar(w,bx,y+7,bz,5);board(w,bx,y+12,bz,"ТОП "+(n+1),"Игроки");
        }
        // NPC / merchant row toward the front
        for(int x=cx-24;x<=cx+24;x+=8)booth(w,x,y+2,cz+25,Material.ORANGE_CONCRETE,"ТОРГОВЕЦ","/merchant");
        booth(w,cx-15,y+2,cz+8,Material.PURPLE_CONCRETE,"КВЕСТЫ","/quests");
        booth(w,cx+15,y+2,cz+8,Material.ORANGE_CONCRETE,"МАГАЗИН","/shop");
        booth(w,cx,y+2,cz+8,Material.GOLD_BLOCK,"ДОНАТ","/don");
        // symmetric lower side platforms and stair links
        for(int side:new int[]{-1,1}){
            int sx=cx+side*43;
            fill(w,sx-12,sx+12,cz-8,cz+18,y+1,Material.SMOOTH_QUARTZ);
            ring(w,sx,cz+5,y+2,12,13,Material.ORANGE_CONCRETE);
            for(int x=sx-8;x<=sx+8;x+=4)put(w,x,y+2,cz+5,Material.LIGHT_GRAY_CONCRETE);
            line(w,cx+side*25,cz+7,sx,cz+7,y+1,Material.QUARTZ_BLOCK);
            stairs(w,sx,cz+18,y+1,9,7,true);
        }
        // connected casino on the left and colosseum PvP arena on the right
        buildCasino(w,cx,y,cz);buildArena(w,cx,y,cz);
        // Cherry trees, hedges and perimeter lighting
        for(int dx:new int[]{-58,-43,-28,28,43,58})for(int dz:new int[]{-76,-25,38})sakura(w,cx+dx,y+1,cz+dz);
        for(int x=cx-32;x<=cx+32;x+=4)for(int z:new int[]{cz-37,cz+37}){
            put(w,x,y+2,z,Material.QUARTZ_BLOCK);put(w,x,y+3,z,Material.LANTERN);
        }
        Location spawn=new Location(w,cx+0.5,y+3,cz+31.5,180,0);w.setSpawnLocation(spawn);
        plugin.getConfig().set("spawn.world",w.getName());plugin.getConfig().set("spawn.x",spawn.getX());plugin.getConfig().set("spawn.y",spawn.getY());plugin.getConfig().set("spawn.z",spawn.getZ());plugin.getConfig().set("spawn.yaw",spawn.getYaw());plugin.getConfig().set("spawn.pitch",spawn.getPitch());
        String q="zones.spawn.";plugin.getConfig().set(q+"world",w.getName());plugin.getConfig().set(q+"x1",cx-125);plugin.getConfig().set(q+"x2",cx+125);plugin.getConfig().set(q+"y1",w.getMinHeight());plugin.getConfig().set(q+"y2",w.getMaxHeight());plugin.getConfig().set(q+"z1",cz-100);plugin.getConfig().set(q+"z2",cz+100);plugin.saveConfig();
        p.teleport(spawn);p.sendMessage("§dHellyCore: §fсвязанная зона спавна, казино и PvP-арены построена.");
    }
    @Override public boolean onCommand(CommandSender s,Command c,String label,String[] args){
        if(!(s instanceof Player p)){s.sendMessage("Только игрок.");return true;}
        if(!p.hasPermission("hellycore.admin")){p.sendMessage("Нет прав.");return true;}
        if(args.length==0||!args[0].equalsIgnoreCase("confirm")){
            p.sendMessage("§eВнимание: постройка займёт большую территорию (примерно 260×210 блоков) и заменит блоки в этой зоне. Освободи ровную площадку, затем /spawnbuild confirm");return true;
        }
        build(p);return true;
    }
}