# Turret Auto Aim Setup

What to check and tune before the turret aims itself at the hive. Do the steps in order. The early ones keep the turret from spinning out of control.

The code is in two files:

- `AprilTag.java` finds your team's hive with the camera. It reports the angle to the hive, whether the hive is UP or DOWN, and which alliance it belongs to.
- `turretControl()` in `BIOBUZZ_TELEOP.java` aims the turret at the hive using a PID.

Set `automatic` to `false` to go back to the old manual control: gamepad 2's right stick turns the turret, and D-pad left sends it back to 0°. You can switch in Dashboard while the robot runs. If auto aim misbehaves during a test, switch it off.

## Settings

The settings are at the top of `BIOBUZZ_TELEOP.java`. You can change them live in FTC Dashboard under `BIOBUZZ_TELEOP`, the same way as the shooter gains.

| Setting | Default | What it does |
|---------|---------|--------------|
| `automatic` | `true` | `true` aims at the hive by itself, `false` uses the gamepad 2 stick |
| `team` | `RED` | Which alliance's hive to aim at. Pick it during Init of `BIOBUZZ AUTO`: X = BLUE, B = RED |
| `CAMERA_ON_TURRET` | `true` | `true` if the camera spins with the turret, `false` if it's bolted to the robot body |
| `TURRET_SIGN` | `1` | `1` or `-1`. Flips which way the turret turns to face the hive |
| `TURRET_LIMIT` | `180` | Farthest the turret may turn either way, in degrees |
| `WRAP_MARGIN` | `10` | How far past the limit the hive can be before the turret spins the long way around |
| `TURRET_kP` | `0.02` | Power per degree of error |
| `TURRET_kD` | `0.0005` | Brakes the turret as it moves faster, so it doesn't overshoot |
| `TURRET_kS` | `0.05` | Minimum power that gets the turret moving |
| `TURRET_MAX_POWER` | `0.8` | Most power the turret can use |
| `TURRET_TOLERANCE` | `1` | Degrees from the target that count as close enough |

**Dashboard changes are lost when the robot restarts.** Copy your final values into `BIOBUZZ_TELEOP.java` and redeploy.

## Before you start

- Put the robot on blocks, with nothing near the turret.
- Make sure the turret's wires can handle a full 180° each way. If they can't, lower `TURRET_LIMIT` before you run anything.
- Be ready to press Stop on the Driver Station.
- **Face the turret straight forward before you press Init.** The encoder resets at Init, so wherever the turret points then becomes 0°.

## Step 1: Check the webcam name

The code looks for a webcam called `Webcam 1`. Open the robot configuration on the Driver Station and check that the name matches exactly. If it doesn't, change the name in this line in `init()`:

```java
hive = new AprilTag(hardwareMap, "Webcam 1");
```

## Step 2: Check the turret's degrees

1. In Dashboard, set `TURRET_MAX_POWER` to `0` so the turret can't move by itself.
2. Start the TeleOp and turn the turret a quarter turn to the left by hand.
3. `Turret Current Deg` should read about 90 (or -90). If it's far off, fix `TURRET_TICKS_PER_REV`. It should be the encoder ticks for one full turn of the turret, not of the motor.

## Step 3: Check the motor direction

**If you skip this step, the turret can spin until it hits its limit.**

1. Set `TURRET_MAX_POWER` to `0.2`.
2. Keep the hive out of the camera's view. Until the camera sees the hive, the turret holds at 0°.
3. Gently push the turret about 20° to one side.
4. It should pull itself back to 0°. If it speeds up away from 0° instead, press Stop right away and change this line in `init()` from `FORWARD` to `REVERSE`:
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

## Step 6: Set TURRET_SIGN

1. Keep `TURRET_MAX_POWER` at `0.2`.
2. Put the hive to the left of where the turret points.
3. The turret should turn left toward it. If it turns right, set `TURRET_SIGN` to `-1`.

## Step 7: Tune the PID

Raise `TURRET_MAX_POWER` back to `0.8`. Then move the hive, or turn the robot, and watch how the turret follows.

1. **`TURRET_kS`:** if the turret stops a few degrees short and stays there, raise it in steps of `0.02`. If it buzzes back and forth when it's on target, lower it.
2. **`TURRET_kP`:** raise it until the turret moves quickly, then stop once it starts to overshoot.
3. **`TURRET_kD`:** if it overshoots and wobbles, raise it in small steps until it settles cleanly.

In the Graph panel, select `Turret Target Deg:` and `Turret Current Deg:` to watch the two lines line up.

## Step 8: Test the 360

1. Turn the robot slowly in place, so the hive moves toward the back of the robot.
2. The turret should follow until it reaches `TURRET_LIMIT` and wait there.
3. Once the hive is `WRAP_MARGIN` past the limit, the turret should spin the long way around and pick the hive up from the other side.

If it spins back and forth when the hive is right behind the robot, raise `WRAP_MARGIN`.

## Things to know

- **Before the camera first sees the hive**, the turret faces forward.
- **When the camera loses the hive**, the turret keeps aiming using the IMU. That stays right while the robot turns in place. It drifts if the robot drives a long way without seeing the hive, and fixes itself as soon as the camera sees the hive again.
- **Gamepad 1 A** still resets the IMU. The turret's aim adjusts to match, so pressing it doesn't throw off the aim.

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
| `TURRET_LIMIT` | |
| `WRAP_MARGIN` | |
| `TURRET_kP` | |
| `TURRET_kD` | |
| `TURRET_kS` | |
| `TURRET_MAX_POWER` | |
