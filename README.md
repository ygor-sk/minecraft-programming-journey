# Programming Journey

A Minecraft mod (Fabric, Minecraft 26.4) that teaches programming through quests.
Each programming concept is a **code brick**: a block you place and configure. Completing a
quest unlocks the next one.

## Current state (POC)

| Brick | Represents | Right-click |
|-------|------------|-------------|
| String Brick | a text value, like `"hello"` | Edit the text (**Save** / **Close**) |
| Connection Brick | passes a value from one brick to another | Shows in chat what value it carries |
| println Brick | `System.out.println(input);` | Shows the code with its current input; **Run** prints it to chat as `[Console] ...` |

Wiring rules:

- A connection brick is a thin wire. It reaches out to every neighboring brick, so it bends around corners and branches by itself.
- Connection bricks that touch each other form one longer connection.
- A connection is **green** when it touches exactly one String and at least one println: the value flows to all of them.
- A connection is **red** when it touches two or more Strings (a value can only come from one place).
- A connection is **grey** when it has no String or no println yet.
- A println accepts only one input. If more than one connection brick touches it, it turns **red**, and right-clicking it says "Only one input possible."
- A String can be connected on all 6 sides.

| # | Quest | Goal |
|---|-------|------|
| 1 | Hello, World! | Build String → connection → println, set the String to `hello`, and Run the println (case, surrounding spaces and quotes are ignored). |

On the first join the player hears a Slovak welcome ("Vitaj vo svete programovania…"), gets the starter bricks (1 String, 8 connections, 1 println) and the quest intro in chat.
Commands: `/quest` shows the current quest, `/quest restart` starts the journey over and hands out the bricks again.
Progress is saved per player, in the world save.

## Playing it in Prism Launcher

One-time setup of the `26.4` instance:

1. In Prism, select the **26.4** instance → **Edit** → **Version** → **Install Fabric** and pick loader **0.20.1** (or newer).
2. Make sure the instance's `mods` folder contains:
   - `fabric-api-0.169.4+26.4.jar` (Fabric API, which the mod needs)
   - `programming-journey-<version>.jar` (this mod)

   Both were copied there already. To get Fabric API from scratch, use **Edit → Mods → Download mods**, search "Fabric API".
3. Launch, create a **new world** (Creative is easiest for testing), and follow the chat.

All bricks are also in the **Functional Blocks** creative tab.

## Building

Minecraft 26.4 needs **JDK 25**. Prism comes with one, so use that:

```bash
export JAVA_HOME=~/.var/app/org.prismlauncher.PrismLauncher/data/PrismLauncher/java/java-runtime-epsilon
```

| Command | What it does |
|---------|--------------|
| `./gradlew build` | Builds `build/libs/programming-journey-<version>.jar` |
| `./gradlew deployToPrism` | Builds and copies the jar into the Prism `26.4` instance, replacing older copies (override the folder with `-PprismMods=/path/to/mods`) |
| `./gradlew runClient` | Starts a dev Minecraft with the mod, no Prism needed |
| `./gradlew runGameTest` | Runs the automated in-world tests in `src/gametest` (wiring colors and println inputs) |

## Code tour

```
src/main/java/dev/progjourney/
  ProgrammingJourney.java          mod entry point
  brick/ModBricks.java             registers bricks (block + item + block entity)
  brick/StringBrickBlock(+Entity)  String brick, stores its text in the world
  brick/ConnectionBrickBlock       connection wire (arms per side), color = ConnectionStatus (grey/green/red)
  brick/PrintlnBrickBlock          println brick, red (ERROR) with more than one input
  circuit/Circuit.java             the wiring rules: recoloring, what a println receives
  network/                         client <-> server messages (open screens, run, save text)
  quest/Quests.java                the quest line: add new quests to the end of ALL
  quest/QuestManager.java          per-player progress, join intro, /quest, rewards
  ModSounds.java                   voice lines (assets/progjourney/sounds, sounds.json)
src/client/java/dev/progjourney/client/
  PrintlnScreen.java               System.out.println("hello");  + Run / Close
  StringEditScreen.java            "[ text box ]"  + Save / Close
src/gametest/                      automated in-world tests
```

Adding a quest: add a `Quest` to `Quests.ALL`. Its `solvedBy` check gets each printed message;
`kit` lists the items given when the quest starts.

## Voice lines

Generated with [Piper](https://github.com/OHF-Voice/piper1-gpl) and the Slovak voice `sk_SK-lili-medium`, then converted to Ogg:

```bash
echo "Vitaj vo svete programovania.  Dokážeš splniť všetky úlohy?" | piper -m ~/.local/share/piper/voices/sk_SK-lili-medium.onnx --length-scale 1.1 -f voice/vitaj_sk.wav
ffmpeg -i voice/vitaj_sk.wav -ac 1 -c:a libvorbis src/main/resources/assets/progjourney/sounds/welcome_sk.ogg
```

Then register the sound in `ModSounds` and `sounds.json`.
