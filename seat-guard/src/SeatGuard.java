package net.enthusia.seats;

import com.github.sirblobman.combatlogx.api.event.PlayerTagEvent;
import com.github.sirblobman.combatlogx.api.manager.ICombatManager;
import dev.geco.gsit.GSitMain;
import dev.geco.gsit.api.event.PreEntitySitEvent;
import dev.geco.gsit.api.event.PrePlayerPoseEvent;
import dev.geco.gsit.model.Pose;
import dev.geco.gsit.model.Seat;
import dev.geco.gsit.model.StopReason;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;

final class SeatGuard implements Listener {
    private final ICombatManager combat;
    private final GSitMain gsit;

    SeatGuard(ICombatManager combat, GSitMain gsit) {
        this.combat = combat;
        this.gsit = gsit;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onSit(PreEntitySitEvent event) {
        if (event.getEntity() instanceof Player player && combat.isInCombat(player)) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPose(PrePlayerPoseEvent event) {
        if (combat.isInCombat(event.getPlayer())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onTag(PlayerTagEvent event) {
        // The first tag fires before the combat map is populated. Attackers may
        // still be sitting even after GSit has cleaned up the damaged player.
        Player player = event.getPlayer();
        Seat seat = gsit.getSitService().getSeatByEntity(player);
        if (seat != null) {
            gsit.getSitService().removeSeat(seat, StopReason.DAMAGE, true);
        }
        Pose pose = gsit.getPoseService().getPoseByPlayer(player);
        if (pose != null) {
            gsit.getPoseService().removePose(pose, StopReason.DAMAGE, true);
        }
    }
}
