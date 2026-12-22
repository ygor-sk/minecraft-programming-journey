# Programming Journey

A Minecraft mod (Fabric, Minecraft 26.4) that teaches programming through quests.
Each programming concept is a **code brick**: a block you place and configure. Completing a
quest unlocks the next one.

## Current state (POC)

| Brick | Represents | Right-click |
|-------|------------|-------------|
| String Brick | a text value, like `"hello"` | Edit the text (**Save** / **Close**) |
| Connection Brick | passes a value from one brick to another | Shows in chat what value it carries |
| println Brick | `print(input)` | Shows the code with its current input; **Run** prints it to chat as `[Console] ...` |
| Sequence Brick | statements running one after another | Set the speed (1–10) and **Run**: the wire lights up step by step from the sequence, and each println it reaches runs |
| Forever Brick | a loop that never ends | Same as the sequence, but it starts over each time it reaches the end |

Look at any brick to see its value just below the crosshair: a String shows its text, a connection
what it carries, a println what it would print (or, in red, why it can't).

Wiring rules:

- A connection brick is a thin wire. It reaches out to every neighboring brick, so it bends around corners and branches by itself.
- Connection bricks that touch each other form one longer connection. There are two kinds:
  - **Data** connections carry a String's value to printlns. They are **green** with exactly one String and at least one println, **red** with two or more Strings, **grey** when not fully connected.
  - **Sequence** connections start at a sequence and run printlns in order. They must be one line: a println can hang off the line as a **T**, and the line continues to the next one. A three-way split (or two printlns off the same spot) would mean running things at the same time, so it is **red**. Green when valid and reaching a println, grey when not reaching one yet, **yellow** while the run passes through.
- A connection touching both a String and a sequence is red: keep data and sequence wires apart.
- A println accepts one data connection and one sequence connection. With more, it turns **red** ("Only one input possible.").
- A sequence accepts one connection; with more, it turns red.
- A String can be connected on all 6 sides.
- Speed 1 is one wire piece per second, speed 10 is ten per second.
- While a sequence or forever brick runs, right-click it and press **Stop** to end it. The forever brick follows the same line rules as the sequence.

| # | Quest | Goal |
|---|-------|------|
| 1 | Hello, World! | Build String → connection → println, set the String to `hello`, and Run the println (case, surrounding spaces and quotes are ignored). |

On the first join the player hears a Slovak welcome ("Vitaj vo svete programovania…"), gets the starter bricks (1 String, 8 connections, 1 println) and the quest intro in chat.
Commands: `/quest` shows the current quest, `/quest restart` starts the journey over and hands out the bricks again.
Progress is saved per player, in the world save.

Languages: every text the player sees is in `assets/progjourney/lang`: `sk_sk.json` when Minecraft is set to
Slovenčina, `en_us.json` for every other language. In Slovak, quest 1 asks for `ahoj`; `hello` and `ahoj` both count.
When adding a text, use `Component.translatable("progjourney....")` and add the key to both files.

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
  brick/SequenceBrickBlock(+Entity) sequence and forever bricks: speed, running the line step by step, stop
  circuit/Circuit.java             the wiring rules: recoloring, what a println receives, sequence plans
  circuit/Runner.java              executes a println (output goes to the player's chat)
  network/                         client <-> server messages (open screens, run, save text)
  quest/Quests.java                the quest line: add new quests to the end of ALL
  quest/QuestManager.java          per-player progress, join intro, /quest, rewards
  ModSounds.java                   voice lines (assets/progjourney/sounds, sounds.json)
src/client/java/dev/progjourney/client/
  LookAtValueHud.java              shows the looked-at brick's value under the crosshair
  PrintlnScreen.java               print("hello")  + Run / Close
  SequenceScreen.java              speed − / + and Run (or Stop) / Close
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
