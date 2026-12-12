# Vertical Slot Cycle (Fabric, Minecraft 26.4)

Client-side mod. The three inventory slots above your selected hotbar slot are shown in a
small column just right of the hotbar, and two keybinds rotate that column through your hand.

| Key (default) | What it does |
|---|---|
| **R** – Cycle Column Up | Everything moves up one slot. Your held item goes into the row just above the hotbar; the top-row item comes into your hand. |
| **V** – Cycle Column Down | Everything moves down one slot. The item just above your hotbar slot comes into your hand; your held item wraps to the top row. |

Rebind both under **Options → Controls → Key Binds → Vertical Slot Cycle**.

Works on any server (it uses the same swap as pressing a number key over a slot in the
inventory screen), so nothing needs installing server-side.

Requires Fabric Loader 0.20.1+ and Fabric API for 26.4.

## Building

Min reqs to compile is JDK 25. (But who needs it when you have the jar am I right.)

```
./gradlew build          # Windows: gradlew.bat build
```

Drop it in your `.minecraft/mods` folder next to Fabric API.

Command to test in a dev client first: `./gradlew runClient`.
