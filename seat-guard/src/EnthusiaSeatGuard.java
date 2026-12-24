package net.enthusia.seats;

import com.github.sirblobman.combatlogx.api.ICombatLogX;
import dev.geco.gsit.GSitMain;
import org.bukkit.plugin.java.JavaPlugin;

public final class EnthusiaSeatGuard extends JavaPlugin {
    @Override
    public void onEnable() {
        var plugins = getServer().getPluginManager();
        if (!(plugins.getPlugin("CombatLogX") instanceof ICombatLogX combat)
                || !(plugins.getPlugin("GSit") instanceof GSitMain gsit)) {
            throw new IllegalStateException("CombatLogX or GSit API unavailable");
        }
        plugins.registerEvents(new SeatGuard(combat.getCombatManager(), gsit), this);
    }
}
