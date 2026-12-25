# Mahdi's Excavator 1.0.0 (Minecraft 26.4.1, Fabric)

STATUS: source only. It has NOT been compiled or tested in game.

## Build the JAR on GitHub (nothing to install)
1. Create a new GitHub repository.
2. Upload everything in this folder to the repository root.
3. Create .github/workflows/build.yml if the upload skipped it
   (Add file > Create new file, then paste the contents).
4. Open Actions > build. When it succeeds, download the MahdisExcavator-JAR artifact.
   It is a zip holding the JAR. If it fails, copy the red error lines.

## Or build on a PC (JDK 25 and internet)
    ./gradlew build        (Windows: gradlew.bat build)
The JAR appears in build/libs/MahdisExcavator-1.0.0.jar

## Install
Put the JAR and Fabric API 0.170.1+26.4.1 in your mods folder (Fabric Loader 0.20.1+).

## Controls
- Get it from the Tools & Utilities creative tab, or /give @s mahdis_excavator:excavator
- Place: use the item on the ground. Enter: right-click. Exit: Shift.
- Drive: W/S. Steer: A/D.
- Mouse look: swing the cab (left/right), move the boom (up/down)
- Left/right mouse button: curl / open the bucket
- Space: dig a 3x3 layer ahead (look down = one lower, look up = one higher)
- Storage (54 slots): Shift + right-click from outside
- Pick up: Shift + left-click an empty excavator
