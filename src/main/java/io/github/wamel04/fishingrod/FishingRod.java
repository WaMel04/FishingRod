package io.github.wamel04.fishingrod;

import com.sk89q.worldguard.LocalPlayer;
import com.sk89q.worldguard.bukkit.WorldGuardPlugin;
import com.sk89q.worldguard.protection.ApplicableRegionSet;
import com.sk89q.worldguard.protection.flags.DefaultFlag;
import com.sk89q.worldguard.protection.managers.RegionManager;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.*;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.ProjectileHitEvent;
import org.bukkit.event.player.PlayerFishEvent;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.util.Vector;

public final class FishingRod extends JavaPlugin implements Listener {

    private WorldGuardPlugin worldGuardPlugin;

    @Override
    public void onEnable() {
        Plugin worldGuardPlugin = getServer().getPluginManager().getPlugin("WorldGuard");

        if (!(worldGuardPlugin instanceof WorldGuardPlugin)) {
            setEnabled(false);
            return;
        }

        this.worldGuardPlugin = (WorldGuardPlugin) worldGuardPlugin;

        getServer().getPluginManager().registerEvents(this, this);
    }

    @Override
    public void onDisable() {
    }


    // OldCombatMechanics 수정
    @EventHandler(priority = EventPriority.MONITOR)
    public void onRodLand(ProjectileHitEvent e) {
        Entity hitEntity;
        Projectile projectile = e.getEntity();
        World world = projectile.getWorld();

        if (e.getEntityType() != EntityType.FISHING_HOOK)
            return;
        try {
            hitEntity = e.getHitEntity();
        } catch (NoSuchMethodError e1) {
            hitEntity = world.getNearbyEntities(projectile.getLocation(), 0.25D, 0.25D, 0.25D).stream().filter(entity -> entity instanceof Player).findFirst().orElse(null);
        }
        if (hitEntity == null)
            return;
        if (!(hitEntity instanceof Player))
            return;
        if (hitEntity.hasMetadata("NPC"))
            return;
        FishHook hook = (FishHook)projectile;
        Player rodder = (Player)hook.getShooter();
        Player player = (Player)hitEntity;

        RegionManager manager = worldGuardPlugin.getRegionManager(rodder.getWorld());

        // 낚은 사람 조건 따지기
        {
            LocalPlayer lPlayer = worldGuardPlugin.wrapPlayer(rodder);
            ApplicableRegionSet set = manager.getApplicableRegions(rodder.getLocation());
            if (!set.testState(lPlayer, DefaultFlag.PVP) || set.testState(lPlayer, DefaultFlag.INVINCIBILITY))
                return;
        }
        // 낚인 사람 조건 따지기
        {
            LocalPlayer lPlayer = worldGuardPlugin.wrapPlayer(player);
            ApplicableRegionSet set = manager.getApplicableRegions(player.getLocation());
            if (!set.testState(lPlayer, DefaultFlag.PVP) || set.testState(lPlayer, DefaultFlag.INVINCIBILITY))
                return;
        }

        if (player.equals(rodder))
            return;
        if (player.getGameMode().equals(GameMode.CREATIVE))
            return;
        if (player.getNoDamageTicks() > player.getMaximumNoDamageTicks() / 2.0F)
            return;


        double damage = 0.2D;

        player.damage(damage);
        player.setVelocity(calculateKnockbackVelocity(player.getVelocity(), player.getLocation(), hook.getLocation()));
    }

    private Vector calculateKnockbackVelocity(Vector currentVelocity, Location player, Location hook) {
        double xDistance = hook.getX() - player.getX();
        double zDistance = hook.getZ() - player.getZ();
        while (xDistance * xDistance + zDistance * zDistance < 1.0E-4D) {
            xDistance = (Math.random() - Math.random()) * 0.01D;
            zDistance = (Math.random() - Math.random()) * 0.01D;
        }
        double distance = Math.sqrt(xDistance * xDistance + zDistance * zDistance);
        double y = currentVelocity.getY() / 2.0D;
        double x = currentVelocity.getX() / 2.0D;
        double z = currentVelocity.getZ() / 2.0D;
        x -= xDistance / distance * 0.4D;
        y += 0.4D;
        z -= zDistance / distance * 0.4D;
        if (y >= 0.4D)
            y = 0.4D;
        return new Vector(x, y, z);
    }

    @EventHandler
    private void onReelIn(PlayerFishEvent e) {
        if (e.getState() != PlayerFishEvent.State.CAUGHT_ENTITY)
            return;

        e.getHook().remove();
        e.setCancelled(true);
    }
}
