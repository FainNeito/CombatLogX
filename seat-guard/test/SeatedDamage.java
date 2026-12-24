package net.enthusia.seats;

import com.github.sirblobman.combatlogx.api.event.PlayerTagEvent;
import com.github.sirblobman.combatlogx.api.manager.ICombatManager;
import dev.geco.gsit.api.event.PreEntitySitEvent;
import dev.geco.gsit.api.event.PrePlayerPoseEvent;
import dev.geco.gsit.model.PoseType;
import dev.geco.gsit.model.Pose;
import dev.geco.gsit.model.StopReason;

import dev.geco.gsit.GSitMain;
import dev.geco.gsit.event.PlayerEventHandler;
import dev.geco.gsit.model.Seat;
import dev.geco.gsit.service.SitService;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.plugin.PluginManager;
import org.bukkit.util.BoundingBox;
import org.mockito.ArgumentCaptor;

import static org.mockito.Mockito.*;

// Run with GSit 3.9.0, Paper, CombatLogX and Mockito. The server movement boundary is mocked.
public final class SeatedDamage {
    public static void main(String[] args) throws Exception {
        try (var bukkit = mockStatic(Bukkit.class)) {
            PluginManager manager = mock(PluginManager.class);
            bukkit.when(Bukkit::getPluginManager).thenReturn(manager);
            GSitMain plugin = mock(GSitMain.class, RETURNS_DEEP_STUBS);
            when(plugin.getVersionService().isNewerOrVersion(1, 20, 2)).thenReturn(true);
            plugin.getConfigService().GET_UP_DAMAGE = true;
            plugin.getConfigService().GET_UP_RETURN = false;
            SitService seats = spy(new SitService(plugin));
            when(plugin.getSitService()).thenReturn(seats);
            doReturn(0d).when(seats).getSitBlockDataHeightOffset(any());
            Player player = mock(Player.class);
            when(player.isValid()).thenReturn(true);
            when(player.getLocation()).thenReturn(new Location(null, 0, 96, 0));
            when(player.getUniqueId()).thenReturn(java.util.UUID.randomUUID());
            Block block = mock(Block.class);
            when(block.getY()).thenReturn(96);
            when(block.getLocation()).thenAnswer(i -> new Location(null, 0, 96, 0));
            when(block.getBlockData()).thenReturn(mock(BlockData.class));
            Entity mount = mock(Entity.class);
            EntityDamageEvent damage = mock(EntityDamageEvent.class);
            when(damage.getEntity()).thenReturn(player);
            var handler = new PlayerEventHandler(plugin);
            ICombatManager combat = mock(ICombatManager.class);
            PlayerTagEvent tag = mock(PlayerTagEvent.class);
            when(tag.getPlayer()).thenReturn(player);
            SeatGuard guard = new SeatGuard(combat, plugin);
            when(plugin.getPoseService().getPoseByPlayer(player)).thenReturn(null);
            for (double height : new double[]{1, .5, .0625}) {
                when(block.getBoundingBox()).thenReturn(new BoundingBox(0,96,0,1,96+height,1));
                Location location = seats.getSeatLocation(block, player.getLocation(), 0, 0, 0, true);
                Seat seat = new Seat(block, location, player, mount, player.getLocation());
                seats.getAllSeats().put(player.getUniqueId(), seat);
                when(damage.getDamage()).thenReturn(0d);
                handler.entityDamageEvent(damage);
                if (!seats.isEntitySitting(player)) throw new AssertionError("Zero damage removed seat");
                when(damage.getDamage()).thenReturn(2d);
                handler.entityDamageEvent(damage);
                guard.onTag(tag);
                if (seats.isEntitySitting(player)) throw new AssertionError("Still seated");
                var target = ArgumentCaptor.forClass(Location.class);
                verify(plugin.getEntityUtil()).setEntityLocation(eq(player), target.capture(), eq(false));
                if (Math.abs(target.getValue().getY() - (96 + height)) > 1e-6)
                    throw new AssertionError("Incorrect return height");
                verify(plugin.getTaskService()).removeEntity(mount);
                clearInvocations(plugin.getTaskService(), plugin.getEntityUtil());
                System.out.println("Damage dismount passed at " + target.getValue().getY());
            }

            // The attacker can acquire the first tag without taking any damage.
            Seat active = new Seat(block, new Location(null, .5, 97.025, .5), player, mount, player.getLocation());
            seats.getAllSeats().put(player.getUniqueId(), active);
            guard.onTag(tag);
            if (seats.isEntitySitting(player)) throw new AssertionError("Seated attacker stayed mounted");
            verify(plugin.getTaskService()).removeEntity(mount);
            verify(plugin.getEntityUtil()).setEntityLocation(eq(player), any(), eq(false));
            Pose pose = mock(Pose.class);
            when(plugin.getPoseService().getPoseByPlayer(player)).thenReturn(pose);
            guard.onTag(tag);
            verify(plugin.getPoseService()).removePose(pose, StopReason.DAMAGE, true);
            for (boolean tagged : new boolean[]{false, true, false}) {
                when(combat.isInCombat(player)).thenReturn(tagged);
                var sit = new PreEntitySitEvent(player, block);
                var lay = new PrePlayerPoseEvent(player, block, PoseType.LAY);
                guard.onSit(sit);
                guard.onPose(lay);
                if (sit.isCancelled() != tagged || lay.isCancelled() != tagged)
                    throw new AssertionError("Wrong tag policy");
            }
            var mob = new PreEntitySitEvent(mock(org.bukkit.entity.LivingEntity.class), block);
            guard.onSit(mob);
            if (mob.isCancelled()) throw new AssertionError("Non-player blocked");
            System.out.println("Attacker, pose, tag expiry and non-player checks passed");
        }
    }
}
