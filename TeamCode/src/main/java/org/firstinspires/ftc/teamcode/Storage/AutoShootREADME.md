# Auto Shooting: shootAll()

`shootAll()` in `BIOBUZZ_AUTO.java` shoots every ball the robot is holding, then returns. Call it once the robot is in its shooting spot:

```java
robot.drive(12, 0.70, 0.25);
shootAll();
```

## What it does

1. Spins the shooter up to `SHOOT_RPM` with `ShooterPID`, the same PID as TeleOp, and keeps it at that speed the whole time.
2. Waits until the shooter first gets within `READY_TOLERANCE` RPM of the target, then turns on the transfer and intake. They keep running nonstop until shooting is done. The PID keeps correcting the shooter speed between shots.
3. Uses the color sensor to tell when it's done. Once feeding has started, if the sensor reads WHITE (no ball) for `EMPTY_TIME` seconds straight, every ball is gone. Any YELLOW reading restarts the count.
4. Stops the shooter, transfer and intake.

The turret holds where it pointed at Init the whole auto, so face it the right way before Init.

## Safety limits

- **Spin-up limit:** if the shooter never gets within `READY_TOLERANCE` (for example, because the PID isn't tuned), it starts feeding anyway after `SPINUP_TIMEOUT` seconds.
- **Time limit:** `shootAll()` always stops after `SHOOT_TIMEOUT` seconds, even if the color sensor still sees a ball.

## Settings

Tune them in FTC Dashboard under `BIOBUZZ_AUTO`. Dashboard changes are lost when the robot restarts, so copy the final values into the code.

| Setting | Default | What it does |
|---------|---------|--------------|
| `SHOOT_RPM` | `2600` | Shooter speed for auto shots |
| `READY_TOLERANCE` | `75` | How close to `SHOOT_RPM` the shooter must get before the transfer starts. Same as the TeleOp indicator light |
| `SHOT_DROP_RPM` | `150` | How far the RPM must dip to count as a shot. Only used for the `Shots Fired` telemetry line |
| `TRANSFER_POWER` | `1` | Transfer power while feeding |
| `INTAKE_POWER` | `0.8` | Intake power while feeding, to push the balls behind up into the transfer |
| `EMPTY_TIME` | `2.0` | Seconds the sensor must read WHITE in a row before shooting ends |
| `SPINUP_TIMEOUT` | `3` | Seconds to wait for spin-up before feeding anyway |
| `SHOOT_TIMEOUT` | `8` | Most seconds `shootAll()` can take |

## Testing

Load the balls, put the robot on blocks, and run `BIOBUZZ AUTO`. Watch telemetry:

| Line | What to check |
|------|---------------|
| `Shooter RPM` | Climbs to `SHOOT_RPM` and dips a little on each shot |
| `Feeding` | Turns `true` once the shooter is up to speed and stays `true` until the end |
| `Ball At Top` | `true` when a ball sits at the sensor, `false` once they're gone |
| `Shots Fired` | Should match the number of balls you loaded |
| `Empty For` | Counts up after the last ball, and auto shooting ends at `EMPTY_TIME` |

## Troubleshooting

| What you see | Fix |
|--------------|-----|
| It ends before the last ball is shot | Raise `EMPTY_TIME`. The gap between balls is longer than it allows |
| It waits a long time after the last shot | Lower `EMPTY_TIME` |
| Later balls shoot short | The shooter can't recover between balls. Tune `ShooterPID` or lower `TRANSFER_POWER` |
| It always runs until `SHOOT_TIMEOUT` | `Ball At Top` is stuck `true`. Check the color sensor and its YELLOW thresholds |
| `Shots Fired` is wrong | Change `SHOT_DROP_RPM`. It only affects telemetry |
| Shots are short or long | Change `SHOOT_RPM` |
