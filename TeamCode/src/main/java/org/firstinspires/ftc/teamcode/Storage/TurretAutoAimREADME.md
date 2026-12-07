# Turret Auto Aim Setup

What to check and tune before the turret aims itself at the hive. Do the steps in order. The early ones keep the turret from spinning out of control.

The code is in two files:

- `AprilTag.java` finds your team's hive with the camera. It reports the angle to the hive, whether the hive is UP or DOWN, and which alliance it belongs to.
- `turretControl()` in `BIOBUZZ_TELEOP.java` aims the turret at the hive using a PID.

When `automatic` is `true`, the turret locks onto your team's hive whenever the camera sees it. When it can't see the hive, the driver controls the turret: gamepad 2's right stick turns it, and D-pad left sends it to the middle of its range, halfway between `TURRET_MIN` and `TURRET_MAX`. Gamepad 2's left stick turns the turret at any time, even while it's locked on.

Set `automatic` to `false` to turn lock-on off completely, so the driver always controls the turret. You can switch in Dashboard while the robot runs. If lock-on misbehaves during a test, switch it off.

## Settings

The settings are at the top of `BIOBUZZ_TELEOP.java`. You can change them live in FTC Dashboard under `BIOBUZZ_TELEOP`, the same way as the shooter gains.

| Setting | Default | What it does |
|---------|---------|--------------|
| `automatic` | `true` | `true` locks onto the hive when the camera sees it, and the driver controls the turret otherwise. `false` means the driver always controls it |
| `team` | `RED` | Which alliance's hive to aim at. Not in Dashboard. Run the `TEAM SELECT` OpMode and press X = BLUE, B = RED |
| `CAMERA_ON_TURRET` | `true` | `true` if the camera spins with the turret, `false` if it's bolted to the robot body |
| `TURRET_SIGN` | `-1` | `1` or `-1`. Flips which way the turret turns to face the hive |
| `TURRET_MIN` | `-160` | Farthest the turret may turn to the negative side, in degrees from where it faced at Init |
| `TURRET_MAX` | `160` | Farthest the turret may turn to the positive side, in degrees from where it faced at Init |
| `WRAP_MARGIN` | `5` | How far past the limit the hive can be before the turret spins the long way around |
| `TURRET_kP` | `0.02` | Power per degree of error |
| `TURRET_kD` | `0.0005` | Brakes the turret when it moves faster than it should, so it doesn't overshoot |
| `TURRET_kS` | `0.05` | Extra power that gets the turret moving against friction |
| `TURRET_kS_RAMP` | `2` | Degrees of error over which `TURRET_kS` fades in. Bigger is gentler near the target |
| `TURRET_kV` | `0.0015` | Power per degree per second of stick speed, so the turret keeps up with the stick |
| `TURRET_MAX_POWER` | `0.8` | Most power the turret can use |
| `TURRET_STICK_SPEED` | `200` | Turret speed in degrees per second with the stick pushed all the way |
| `TURRET_AIM_SMOOTHING` | `0.5` | How much each new camera frame moves the aim. `1` = no smoothing, lower = smoother but slower to react |

**Dashboard changes are lost when the robot restarts.** Copy your final values into `BIOBUZZ_TELEOP.java` and redeploy.

## Before you start

- Put the robot on blocks, with nothing near the turret.
- Be ready to press Stop on the Driver Station.
- **Face the turret straight forward before you press Init.** The encoder resets at Init, so wherever the turret points then becomes 0°.

## Step 1: Check the webcam name

The code looks for a webcam called `Webcam 1`. Open the robot configuration on the Driver Station and check that the name matches exactly. If it doesn't, change the name in this line in `init()`:

```java
hive = new AprilTag(hardwareMap, "Webcam 1");
```

## Step 2: Check the turret's degrees

Do this with the hive out of the camera's view, so the gamepad controls the turret.

1. Start the TeleOp and use gamepad 2's right stick to turn the turret a quarter turn.
2. `Turret Current Deg` should read about 90 (or -90). If it's far off, fix `TURRET_TICKS_PER_REV`. It should be the encoder ticks for one full turn of the turret, not of the motor.

## Step 2b: Set the turret's range

The wiring lets the turret turn farther one way than the other, so the two limits don't have to be equal.

1. With the hive still out of view, turn the turret slowly with the right stick toward one end of its safe range. Stop before the wires pull tight.
2. Write down `Turret Current Deg`. Do the same for the other end.
3. Set `TURRET_MAX` to the larger number and `TURRET_MIN` to the smaller one.

The stick won't go past the limits already set, which start at -180 and 180. If the wires can't reach those, stop where it's safe.

D-pad left sends the turret to the middle of this range, halfway between `TURRET_MIN` and `TURRET_MAX`.

## Step 3: Check the motor direction

**If you skip this step, the turret can spin until it hits its limit.**

1. Set `TURRET_MAX_POWER` to `0.2`.
2. Start with the hive out of view, then bring it into view about 20° off to one side, so the turret locks on.
3. Watch `Turret Target Deg` and `Turret Current Deg`. The current angle should move toward the target, even if the turret turns away from the hive. A wrong turn direction gets fixed in Step 6.
4. If the current angle moves away from the target instead, press Stop right away and change this line in `init()` from `FORWARD` to `REVERSE`:
   ```java
   turretMotor.setDirection(DcMotorEx.Direction.FORWARD);
   ```

## Step 4: Set the camera offsets

These are at the top of `AprilTag.java`, in inches. They aren't in Dashboard, so edit the file and redeploy.

```java
public static double CAMERA_RIGHT_OFFSET = 0;
public static double CAMERA_FORWARD_OFFSET = 0;
```

Because `CAMERA_ON_TURRET` is `true`, measure from the turret's spin axis to the camera lens:

- `CAMERA_RIGHT_OFFSET`: positive if the camera sits to the right of the axis, looking the way the turret faces.
- `CAMERA_FORWARD_OFFSET`: positive if the camera sits in front of the axis.

If the camera is mounted on the robot body instead, set `CAMERA_ON_TURRET` to `false` and measure from the center of the robot.

## Step 5: Check the hive readings

Point the camera at a hive and watch telemetry:

| Line | What to check |
|------|---------------|
| `Hive` | Shows the hive's name and the right alliance |
| `Hive Position` | `UP` when the CELL can be scored, `DOWN` when it's flipped |
| `Hive Angle` | About 0 when the camera points straight at the hive, positive when the hive is to the left |
| `Hive Range` | Distance to the hive in inches |

If UP and DOWN are backwards, look at the `roll` value next to it. The code calls the hive UP when roll is between -90 and 90. A camera mounted sideways or upside down changes the roll.

Telemetry only shows your own team's hive. Set `team` to the other alliance to check theirs.

## Step 5b: Check the hive with HIVE TEST

Each hive has two CELLs, and each CELL has its own 4-tag cluster, so there are four clusters on the field (for example `RED SCORING` and `RED AUDIENCE`). A cluster's position is the center of that CELL's opening.

Tag IDs from the 2026-2027 Competition Manual (TU12), all 36h11 tags, 3.25 in. square:

| IDs | CELL |
|-----|------|
| 30-33 | Red, side opposite the audience |
| 34-37 | Red, audience side |
| 38-41 | Blue, audience side |
| 42-45 | Blue, side opposite the audience |

The SDK reports each CELL's 4 tags as one cluster with no single tag ID, so the code decides the team from the cluster's name: R = RED, B = BLUE, the way the FTC docs recommend. The ID table is for reference.

The turret only aims at your alliance's CELL that is facing UP, because that's the one you can score in. It ignores DOWN CELLs and the other alliance's clusters.

Run the `HIVE TEST` OpMode and point the camera at the hives:

- `Team` should match your alliance. It goes back to RED whenever the robot restarts, so run `TEAM SELECT` first.
- Under `All clusters`, every cluster in view gets one line. Check that every RED cluster's name says RED and every BLUE cluster's name says BLUE, and that UP/DOWN matches the real CELL.
- `Aiming At` should name your UP CELL, and `Aim Angle` should be about 0 when the camera points at the center of its opening.

A cluster only counts once at least `MIN_PERCENT_FOUND` percent of its tags are visible (default `50`, so 2 of 4 tags). One tag gives a much less accurate position. If the turret rarely locks on, lower it to `25` in Dashboard under `AprilTag`.

## Step 6: Set TURRET_SIGN

1. Keep `TURRET_MAX_POWER` at `0.2`.
2. Put the hive to the left of where the turret points.
3. The turret should turn left toward it. If it turns right, set `TURRET_SIGN` to `-1`.

## Step 7: Tune the PID

Raise `TURRET_MAX_POWER` back to `0.8`. Then move the hive, or turn the robot, and watch how the turret follows.

The same controller runs the turret all the time: locked on, moved with the stick, or holding still. There's no mode switching, so tuning it once fixes all three.

1. **`TURRET_kS`:** if the turret stops a few degrees short and stays there, raise it in steps of `0.02`. If it buzzes when it's on target, lower it or raise `TURRET_kS_RAMP`.
2. **`TURRET_kP`:** raise it until the turret moves quickly, then stop once it starts to overshoot.
3. **`TURRET_kD`:** if it overshoots and wobbles, raise it in small steps until it settles cleanly.
4. **`TURRET_kV`:** push the stick halfway and hold it. If the turret falls behind and keeps moving after you let go, raise it. If it surges ahead, lower it.
5. **`TURRET_AIM_SMOOTHING`:** if the turret shivers while locked on a still hive, lower it toward `0.3`. If it's slow to follow when the robot turns, raise it toward `1`.

Telemetry no longer shows `Turret Target Deg`. To graph it while tuning, add this line back next to the other telemetry in `loop()`:

```java
telemetry.addData("Turret Target Deg: ", turretDeg);
```

## Step 8: Test the 360

1. Turn the robot slowly in place, so the hive moves toward the back of the robot.
2. The turret should follow until it reaches `TURRET_MIN` or `TURRET_MAX` and wait there.
3. Once the hive is `WRAP_MARGIN` past the limit, the turret should spin the long way around and pick the hive up from the other side.

The camera loses the hive during the spin, so the driver code finishes the move to the last target, and the turret locks on again when the hive comes back into view.

If it spins back and forth when the hive is right behind the robot, raise `WRAP_MARGIN`.

## Things to know

- **The turret only locks on while the camera sees your team's hive.** Every loop it doesn't, gamepad 2's right stick controls the turret, the same as with `automatic` set to `false`.
- **When the camera loses the hive**, the turret finishes moving to the last place it aimed and stays there until the driver moves it.
- **Gamepad 2's left stick always wins.** Pushing it left or right turns the turret even while it's locked on. Let go, and the turret locks back onto the hive if the camera still sees it.
- **Gamepad 2's right stick only works while the turret isn't locked on.**

## Troubleshooting

| What you see | Likely cause | Fix |
|--------------|--------------|-----|
| Turret spins off and hits its limit | Motor direction is backwards | Step 3 |
| Turret turns away from the hive | `TURRET_SIGN` is wrong | Step 6 |
| `Hive: not found` with the hive in view | Wrong `team`, wrong webcam name, or the tags are blurry | Check `team` and Step 1. Move slower |
| Aims a little to one side of the hive | Camera offsets are wrong | Step 4 |
| UP and DOWN are swapped | Camera is mounted rotated | Step 5 |
| Turret wobbles around the target | `TURRET_kP` too high or `TURRET_kD` too low | Step 7 |
| Turret stops short of the target | `TURRET_kS` too low | Step 7 |
| Turret is facing the wrong way after Init | It wasn't facing forward at Init | Face it forward, then Init again |

## Final values

Fill this in once the turret is tuned, and copy the values into the code.

| Value | Result |
|-------|--------|
| `TURRET_TICKS_PER_REV` | |
| Motor direction | |
| `CAMERA_RIGHT_OFFSET` | |
| `CAMERA_FORWARD_OFFSET` | |
| `TURRET_SIGN` | |
| `TURRET_MIN` | |
| `TURRET_MAX` | |
| `WRAP_MARGIN` | |
| `TURRET_kP` | |
| `TURRET_kD` | |
| `TURRET_kS` | |
| `TURRET_kS_RAMP` | |
| `TURRET_kV` | |
| `TURRET_MAX_POWER` | |
| `TURRET_STICK_SPEED` | |
| `TURRET_AIM_SMOOTHING` | |
