# EnthusiaSeatGuard 1.0.0

Keep GSit block seats and poses out of combat without changing vehicle, teleport or tag rules. This independent Bukkit companion targets the existing SMP binaries. It does not replace CombatLogX, its expansions or GSit. It applies whenever CombatLogX tags a player, independently of teleport configuration.

## Design and checks

Use the first tag event because an attacker may receive no damage and the combat map is populated after that event. Ask GSit to safely remove only existing seats or poses. Respect GSit stop cancellations. Reject new seats and poses until the tag expires. Ordinary vehicle and teleport events have no listeners here.

Without the guard, the seated attacker assertion failed. GSit damage dismounts already passed for full, half and one-sixteenth block heights. With the guard, all checks passed including no double cleanup, tag expiry, pose handling and non-player seating. Tests use GSit 3.9.0 event handling and seat removal with mocked movement and combat inputs. Client rendering, obstructed headroom and live server startup require separate verification.

## Standalone build

From this directory use JDK 25 with an empty output directory on the test drive. Supply a Java argument file containing -classpath and a quoted classpath with the output classes and tests, Paper 1.21.11 API and dependencies, CombatLogX 11.6.0.0.1286, BlueSlimeCore 2.9.9.529, GSit 3.9.0, PlaceholderAPI 2.12.3 and Mockito 5.20.0 with dependencies. The parent Gradle build is unnecessary.

    javac @deps.args --release 21 -proc:none -d classes src/EnthusiaSeatGuard.java src/SeatGuard.java
    javac @deps.args -proc:none -d tests test/SeatedDamage.java
    java @deps.args net.enthusia.seats.SeatedDamage
    jar --create --date=2026-12-24T00:00:00Z --file EnthusiaSeatGuard-1.0.0.jar plugin.yml -C classes .

Install the single companion in plugins. Verify it enables after both dependencies. Recheck damage, attacking while seated and reseating after expiration with a client. To roll back, move this companion outside plugins before a scheduled start.
