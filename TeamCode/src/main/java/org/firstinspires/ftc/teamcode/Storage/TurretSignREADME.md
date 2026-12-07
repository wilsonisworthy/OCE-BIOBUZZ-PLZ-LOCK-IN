# Setting TURRET_SIGN

`TURRET_SIGN` decides whether the turret turns **toward** the hive or **away** from it when it locks on. If it's wrong, the turret turns away, loses the hive, and stops in a random spot.

Change it in FTC Dashboard under `BIOBUZZ_TELEOP`. It can only be `1` or `-1`.

## Find the right value

Run `BIOBUZZ TELEOP` with the robot on blocks.

1. Set `automatic` to `false`.
2. Put the hive a little to the **left** of the camera. Write down whether `Hive Angle` is positive or negative.
3. Push gamepad 2's stick to turn the turret **left**, toward the hive. Watch `Turret Current Deg`.

| `Hive Angle` | `Turret Current Deg` while turning left | `TURRET_SIGN` |
|--------------|-----------------------------------------|---------------|
| positive | goes up | `1` |
| positive | goes down | `-1` |
| negative | goes up | `-1` |
| negative | goes down | `1` |

## Check it

1. Set `automatic` to `true` and `TURRET_MAX_POWER` to `0.3`.
2. Put the hive a little to one side.
3. The turret should turn toward it and stop with `Hive Angle` near 0. If it turns away, flip the sign.
4. Set `TURRET_MAX_POWER` back to `0.8`.

## Save it

Dashboard changes are lost when the robot restarts. Put the final value in `BIOBUZZ_TELEOP.java` and redeploy:

```java
public static double TURRET_SIGN = -1;
```
