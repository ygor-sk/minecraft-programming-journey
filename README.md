# Programming Journey

A Minecraft mod (Fabric, Minecraft 26.4) that teaches programming through quests.
Each programming concept is a **code brick**: a block you place and configure. Completing a
quest unlocks the next one.

## Current state (POC)

| Brick | Represents | What it does |
|-------|------------|--------------|
| println Brick | `System.out.println("...")` | Right-click it to open the code editor, type a message, press **Run** (or Enter). The message is printed to chat as `[Console] ...`. |

| # | Quest | Goal |
|---|-------|------|
| 1 | Hello, World! | Place the println brick and make it print `hello` (case, surrounding spaces and quotes are ignored). |

On the first join the player gets a println brick and the quest intro in chat.
Commands: `/quest` shows the current quest, `/quest restart` starts the journey over (gives a new brick).
Progress is saved per player, in the world save.

## Playing it in Prism Launcher

One-time setup of the `26.4` instance:

1. In Prism, select the **26.4** instance → **Edit** → **Version** → **Install Fabric** and pick loader **0.20.1** (or newer).
2. Make sure the instance's `mods` folder contains:
   - `fabric-api-0.169.4+26.4.jar` (Fabric API, which the mod needs)
   - `programming-journey-<version>.jar` (this mod)

   Both were copied there already. To get Fabric API from scratch, use **Edit → Mods → Download mods**, search "Fabric API".
3. Launch, create a **new world** (Creative is easiest for testing), and follow the chat.

The brick is also in the **Functional Blocks** creative tab.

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

## Code tour

```
src/main/java/dev/progjourney/
  ProgrammingJourney.java        mod entry point
  brick/ModBricks.java           registers bricks (block + item + block entity)
  brick/PrintlnBrickBlock.java   right-click → asks the client to open the editor
  brick/PrintlnBrickBlockEntity  stores the brick's message in the world
  network/                       client <-> server messages (open editor, run)
  quest/Quests.java              the quest line: add new quests to the end of ALL
  quest/QuestManager.java        per-player progress, join intro, /quest, rewards
src/client/java/dev/progjourney/client/
  PrintlnEditScreen.java         the code editor: System.out.println("[ box ]");
```

Adding a quest: add a `Quest` to `Quests.ALL`. Its `solvedBy` check gets each printed message;
`kit` lists the items given when the quest starts.
