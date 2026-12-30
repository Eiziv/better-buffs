# Better Buffs

A [RuneLite](https://runelite.net) plugin that adds buff boxes with far more settings than the standard ones (infoboxes).

![Six example setups](docs/preview.png)

- **Layout:** boxes and lines grow in any direction, so a group can grow up from the bottom.
- **Groups:** up to four, each with its own place, size, order and limit.
- **Look:** background, border, corners, icon sizes, font, text position and time format.
- **Time left:** a cooldown sweep, a bar or a draining border.
- **Warnings:** a colour and a flash when a buff is about to run out.

It draws its own boxes from the same buffs. While a frame is drawn, the buffs it shows are taken out of RuneLite's info box
manager so they aren't on screen twice, and put back right after, so other plugins still find them. RuneLite's overlay is left
alone, and shows whatever you leave to it. Turn off **Replace RuneLite's boxes** to see both. It only draws: it adds no information about bosses or other players, and sends nothing to the game.

## Using it

- Turn on **Preview** to see the buffs each group lists without needing them. A ? is a name it doesn't know.
- Turn off **Show everything else** in group 1 to only show the buffs you list.
- Alt-drag a group's first box to move the group.
- Shift-right-click a buff to hide it here or move it to another group.
- The buff lists take names separated by commas, and `*` matches anything. Turn on
  **Names in tooltips** and point at a buff to see its name.

## Building

`./gradlew run` starts RuneLite with the plugin. On Linux, with a JDK and RuneLite installed:

- `./build.sh` builds a jar and puts it in `~/.runelite/sideloaded-plugins`, which RuneLite loads in developer mode.
- `./test.sh` checks the rules and draws `build/preview.png`.
- `./test-client.sh` tries it in a hidden RuneLite with a throwaway profile. Needs gamescope.

The settings are listed in `gen-config.py`, which writes `BetterBuffsConfig.java` and `GroupConfig.java`.

## About the code

Written by Claude, an AI coding assistant, under Eiziv's direction.
