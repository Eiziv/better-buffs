# Better Buffs

A [RuneLite](https://runelite.net) plugin that draws RuneLite's buff boxes (infoboxes) its own way.

![Six example setups](docs/preview.png)

- **Layout:** boxes and lines grow in any direction, so a group can grow up from the bottom.
- **Groups:** up to four, each with its own place, size, order and limit.
- **Look:** background, border, corners, icon sizes, font, text position and time format.
- **Time left:** a cooldown sweep, a bar or a draining border.
- **Warnings:** a colour and a flash when a buff is about to run out.

It takes RuneLite's own boxes off the screen while it's on and puts them back when it's off. It only draws: it adds no
information about bosses or other players, and sends nothing to the game.

## Using it

- Turn on **Preview** to see the buffs each group lists without needing them. A ? is a name it doesn't know.
- Alt-drag a group's first box to move the group.
- Shift-right-click a buff to hide it or move it to another group.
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
