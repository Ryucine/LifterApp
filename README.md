# Lifter

A small desktop app for tracking weightlifting between gym sessions.
Built with Java + Swing, with workout data saved to a plain JSON file.
No external libraries or build tools required — just the JDK.

## Run

```powershell
./run.ps1
```

Or manually:

```powershell
javac -d out (Get-ChildItem -Recurse -Filter *.java -Path src).FullName
java -cp out lifter.Main
```

## What it does

- Lists your workouts (one row per session: date, number of lifts, total volume).
- Selecting a workout shows its individual lifts below.
- "Add Workout" records a whole session at once — pick a date and enter as many
  lifts as you like in the inline table.
- Data persists to `workouts.json` in the working directory.

## Project layout

```
src/lifter/
  Main.java                       entry point
  model/   WorkoutSet, Session    data classes
  storage/ Json, WorkoutRepository   JSON load/save (no dependencies)
  ui/      MainWindow, AddWorkoutDialog   Swing screens
```

## Ideas for next steps

- Personal-record highlights and a progress chart per exercise.
- Edit / delete existing sets.
- A dropdown of previously-used exercise names.
- Graduate storage to SQLite (swap out `WorkoutRepository`, keep the model).
```
