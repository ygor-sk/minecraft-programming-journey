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
| Do Once (Urob raz) | statements running one after another | Set the speed (1–10) and **Run**: the wire lights up step by step from the brick, and each println it reaches runs |
| Do N Times (Urob n-krát) | a loop with a count | Same, but runs the line as many times as you set (1–10) |
| Do Forever (Urob donekonečna) | a loop that never ends | Same, but starts over each time it reaches the end, until stopped |

Look at any brick to see its value just below the crosshair: a String shows its text, a connection
what it carries, a println what it would print (or, in red, why it can't).

Wiring rules:

- A connection brick is a thin wire. It reaches out to every neighboring brick, so it bends around corners and branches by itself.
- Connection bricks that touch each other form one longer connection. There are two kinds:
  - **Data** connections carry a String's value to printlns. They are **blue** with exactly one String and at least one println, **red** with two or more Strings, **grey** when not fully connected.
  - **Do** connections start at a Do brick (once, n times, forever) and run printlns in order. They are a main line with **any number of branches**, but a branch may not branch again (red), and the wires may not form a loop (red). Everything runs one after another, never at the same time: at each spot first the bricks attached directly, then the branches (left before right, seen in the direction of the run), then the main line goes on. The main line is the way that branches further, or else the way straight ahead. Green when valid and reaching a println, grey when not reaching one yet, **yellow** while the run passes through.
- A connection touching both a String and a Do brick is red: keep blue data wires and green Do wires apart.
- A println accepts one data connection and one Do connection. With more, it turns **red** ("Only one input possible.").
- A Do brick accepts one connection, or two when it is nested (see below); with more, it turns red.
- A String can be connected on all 6 sides.
- Speed 1 is one wire piece per second, speed 10 is ten per second.
- While a Do brick runs, right-click it and press **Stop** to end it. Do N Times also stops by itself after its last round.
- **Nesting:** a Do brick can hang on another Do brick's line (at its end, or on a branch). It then has two connections: the line it hangs on, and its own line. When the outer line reaches it, its whole line runs first (with its own speed and count), then the outer line continues. Example: Do Forever → Do N Times (3) → println prints three times, then again three times, forever.
- Only the **topmost** Do brick can be started and stopped. On a nested one the Run button is greyed out and the screen explains why.
- Two topmost Do bricks on one connection are red: give the inner one its own connection to what it repeats.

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
  brick/ConnectionBrickBlock       connection wire (arms per side), color = ConnectionStatus (grey/green/blue/red/lit)
  brick/PrintlnBrickBlock          println brick, red (ERROR) with more than one input
  brick/SequenceBrickBlock(+Entity) Do bricks (DoMode: once, n times, forever): speed, count, running, stop
                                   (ids stay sequence_brick / repeat_brick / loop_brick)
  circuit/Circuit.java             the wiring rules: recoloring, what a println receives, sequence plans
  circuit/Runner.java              executes a println (output goes to the player's chat)
  network/                         client <-> server messages (open screens, run, save text)
  quest/Quests.java                the quest line: add new quests to the end of ALL
  quest/QuestManager.java          per-player progress, join intro, /quest, rewards
  ModSounds.java                   voice lines (assets/progjourney/sounds, sounds.json)
src/client/java/dev/progjourney/client/
  LookAtValueHud.java              shows the looked-at brick's value under the crosshair
  PrintlnScreen.java               print("hello")  + Run / Close
  SequenceScreen.java              speed (and count) − / + and Run (or Stop) / Close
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
