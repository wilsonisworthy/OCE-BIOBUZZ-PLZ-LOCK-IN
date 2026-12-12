# Turret Auto Aim Setup

What to check and tune before the turret aims itself at the hive. Do the steps in order. The early ones keep the turret from spinning out of control.

The code is in three files:

- `AprilTag.java` finds your team's hive with the camera. It reports the angle to the hive, whether the hive is UP or DOWN, and which alliance it belongs to.
- `HiveTracker.java` tracks where the robot is on the field with the odometry pods and the IMU, and remembers where the hive is.
- `turretControl()` in `BIOBUZZ_TELEOP.java` aims the turret at the hive using a PID.

When `automatic` is `true` and the camera sees your hive, the robot saves where the hive is on the field. From then on, the turret aims at that spot every loop, even when the camera can't see the hive, so it keeps aiming while you drive and turn. Each new camera sighting corrects the saved spot.

Gamepad 2 controls:

| Control | What it does |
|---------|--------------|
| Left stick | Always turns the turret, even while it's aiming. Let go and it goes back to aiming |
| Right stick, camera sees the hive | Nothing. The camera is in charge |
| Right stick, camera doesn't see the hive | Forgets the saved hive spot and turns the turret by hand. Use it when the aim is wrong, or after you switch sides of the field |
| D-pad left | Sends the turret to the middle of its range, when it isn't aiming |

After the right stick forgets the hive, the turret stays under the driver's control until the camera sees the hive again.

Set `automatic` to `false` to turn lock-on off completely, so the driver always controls the turret. You can switch in Dashboard while the robot runs. If lock-on misbehaves during a test, switch it off.

## Settings

The settings are at the top of `BIOBUZZ_TELEOP.java`. You can change them live in FTC Dashboard under `BIOBUZZ_TELEOP`, the same way as the shooter gains.

| Setting | Default | What it does |
|---------|---------|--------------|
| `automatic` | `true` | `true` locks onto the hive when the camera sees it, and the driver controls the turret otherwise. `false` means the driver always controls it |
| `team` | `RED` | Which alliance's hive to aim at. Not in Dashboard. Run the `TEAM SELECT` OpMode and press X = BLUE, B = RED |
| `CAMERA_ON_TURRET` | `true` | `true` if the camera spins with the turret, `false` if it's bolted to the robot body |
| `TURRET_SIGN` | `1` | `1` or `-1`. Flips which way the turret turns to face the hive. See `TurretSignREADME.md` |
| `TURRET_MIN` | `-70` | Farthest the turret may turn to the negative side, in degrees from where it faced at Init |
| `TURRET_MAX` | `170` | Farthest the turret may turn to the positive side, in degrees from where it faced at Init |
| `WRAP_MARGIN` | `10` | How far past the limit the hive can be before the turret spins the long way around |
| `TURRET_kP` | `0.02` | Power per degree of error |
| `TURRET_kD` | `0.0005` | Brakes the turret when it moves faster than it should, so it doesn't overshoot |
| `TURRET_kS` | `0.05` | Extra power that gets the turret moving against friction |
| `TURRET_kS_RAMP` | `2` | Degrees of error over which `TURRET_kS` fades in. Bigger is gentler near the target |
| `TURRET_kV` | `0.0015` | Power per degree per second of stick speed, so the turret keeps up with the stick |
| `TURRET_MAX_POWER` | `0.8` | Most power the turret can use |
| `TURRET_STICK_SPEED` | `200` | Turret speed in degrees per second with the stick pushed all the way |
| `SHOW_TRACKING` | `false` | `true` adds robot position and hive position lines to telemetry, for setting up `HiveTracker` |

`HiveTracker` settings are in Dashboard under `HiveTracker`:

| Setting | Default | What it does |
|---------|---------|--------------|
| `ODOM_INCHES_PER_COUNT` | `0.001979` | goBILDA 4-Bar (compact) pod, 32mm wheel |
| `INVERT_DRIVE_ODOMETRY` | `false` | Flip if Robot X goes down when driving forward |
| `INVERT_STRAFE_ODOMETRY` | `true` | Flip if Robot Y goes down when strafing left |
| `DRIVE_POD_LEFT_OFFSET` | `0` | Inches the forward/back pod sits left of the robot's center (negative = right) |
| `STRAFE_POD_FORWARD_OFFSET` | `0` | Inches the sideways pod sits in front of the robot's center (negative = behind) |
| `TURRET_FORWARD_OFFSET` | `0` | Inches the turret's spin axis sits in front of the robot's center |
| `TURRET_LEFT_OFFSET` | `0` | Inches the turret's spin axis sits left of the robot's center |
| `HIVE_SMOOTHING` | `0.3` | How much each camera sighting moves the saved hive spot. `1` = trust each frame fully, lower = steadier |
| `HIVE_RELEARN_TIME` | `1.0` | If the hive hasn't been seen for this many seconds, the next sighting replaces the saved spot outright, so any odometry drift is cleared right away |
| `HIVE_RELEARN_JUMP` | `12` | If a sighting is more than this many inches from the saved spot, it replaces the spot right away instead of blending in |
| `MEMORY_MAX_DISTANCE` | `120` | Forget the saved spot after driving this many inches without seeing the hive |

## Indicator light

The `color` light tells the driver how much to trust the turret's aim. It only reports; it never changes what the turret does.

| Light | Meaning |
|-------|---------|
| Green | The camera sees the hive, or saw it less than `ORANGE_TIME` seconds ago |
| Orange | Aiming from memory, and it's been at least `ORANGE_TIME` seconds since the last sighting. Probably still right |
| Red | Don't trust the aim. Take control: the right stick forgets the saved spot, or the left stick overrides it for a moment |

It's red when any of these is true:

- **The turret isn't aiming by itself.** No saved spot yet, the left stick is moving it, or `automatic` is off.
- **The hive is past the turret's rotation limit.** The turret can't reach it and parks in the middle, or it's held at `TURRET_MIN` or `TURRET_MAX`.
- **You crossed to the other side of the hive.** At each sighting the robot draws a line through the hive, across your path. Crossing to the far side of that line turns it red. Coming back across turns it orange again.

A new sighting draws a new line and goes back to green.

Light settings, in Dashboard under `BIOBUZZ_TELEOP`:

| Setting | Default | What it does |
|---------|---------|--------------|
| `LIGHT_GREEN` | `0.5` | Green on the goBILDA light |
| `LIGHT_ORANGE` | `0.333` | Orange |
| `LIGHT_RED` | `0.28` | Red |
| `ORANGE_TIME` | `3` | Seconds without a sighting before green turns orange |

goBILDA light colors: off 0.0, red 0.277, orange 0.333, yellow 0.388, sage 0.444, green 0.5, azure 0.555, blue 0.611, indigo 0.666, violet 0.722, white 1.0.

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
5. **`HIVE_SMOOTHING`** (under `HiveTracker`): if the turret shivers while the camera sees a still hive, lower it toward `0.15`. If the aim is slow to correct after the camera sees the hive, raise it toward `0.6`.

Telemetry no longer shows `Turret Target Deg`. To graph it while tuning, add this line back next to the other telemetry in `loop()`:

```java
telemetry.addData("Turret Target Deg: ", turretDeg);
```

## Step 8: Test the 360

1. Turn the robot slowly in place, so the hive moves toward the back of the robot.
2. The turret should follow until it reaches `TURRET_MIN` or `TURRET_MAX` and wait there.
3. Once the hive is `WRAP_MARGIN` past the limit, the turret should spin the long way around and pick the hive up from the other side.

The camera loses the hive during the spin, but the saved hive spot keeps the turret aimed, and the camera picks the hive up again on the other side.

If it spins back and forth when the hive is right behind the robot, raise `WRAP_MARGIN`.

## Step 9: Set up the HiveTracker

The turret can only aim without the camera if the robot knows where it is. Set `SHOW_TRACKING` to `true` and keep the robot on the floor.

1. **Directions.** Press Init with the robot still. Drive forward: `Robot X` should go up. Strafe left: `Robot Y` should go up. Turn left: `Robot Heading` should go up. Flip `INVERT_DRIVE_ODOMETRY` or `INVERT_STRAFE_ODOMETRY` if X or Y goes the wrong way.
2. **Distance.** Drive straight forward 48 inches, measured with a tape. `Robot X` should read about 48.
3. **Pod offsets.** Turn the robot in place 4 full turns. `Robot X` and `Robot Y` should stay near 0. If they drift, measure where each pod sits from the robot's center of rotation and set `DRIVE_POD_LEFT_OFFSET` and `STRAFE_POD_FORWARD_OFFSET`. Then try again.
4. **Turret offset.** If the turret isn't in the middle of the robot, measure its spin axis from the robot's center and set `TURRET_FORWARD_OFFSET` and `TURRET_LEFT_OFFSET`.
5. **Hive spot.** Let the camera see the hive, then drive around. `Hive X / Y` should stay about the same while you move. If it jumps a lot every time the camera sees the hive, the steps above aren't right yet, or `TURRET_SIGN` is wrong.
6. **Aiming from memory.** Let the camera see the hive, block the camera with your hand, then drive and turn slowly. The turret should keep pointing at the hive.

Pressing gamepad 1 A to reset field-centric driving doesn't break the tracker.

## Things to know

- **The turret aims whenever it knows where the hive is**, from the camera or from memory. `Hive Seen` shows the hive's name when the camera sees it, `remembered` when it's aiming from memory, and `no` when it doesn't know.
- **The saved spot drifts a little** as the odometry wheels slip, more after hard driving or bumps. The camera fixes it every time it sees the hive.
- **Gamepad 2's left stick always wins.** It turns the turret even while it's aiming. Let go, and the turret goes back to aiming at the hive.
- **Gamepad 2's right stick, while the camera can't see the hive, forgets the saved spot** and gives the driver control. Use it if the turret is aiming at the wrong place.
- **The saved spot resets every time teleop starts.** The camera has to see the hive once before the turret can aim from memory.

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
| Aim drifts off the hive while the camera can't see it | Odometry directions, distance or pod offsets are wrong | Step 9 |
| Aims at a weird spot after driving a lot | The saved hive spot drifted | Push the right stick to forget it, or let the camera see the hive |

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
| `INVERT_DRIVE_ODOMETRY` | |
| `INVERT_STRAFE_ODOMETRY` | |
| `DRIVE_POD_LEFT_OFFSET` | |
| `STRAFE_POD_FORWARD_OFFSET` | |
| `TURRET_FORWARD_OFFSET` | |
| `TURRET_LEFT_OFFSET` | |
| `HIVE_SMOOTHING` | |
