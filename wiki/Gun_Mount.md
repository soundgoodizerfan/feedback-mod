# Gun Mount

A block that holds one gun and fires it along the way it faces while it is switched on. It fires on its own; on a turning body it turns with it.

## Crafting

```recipe
feedback:gun_mount
```

The circuit is built into the block. See [Engineering Table](Engineering_Table.md).

## Using it

- **Place it** against a face: the muzzle points away from that face. It faces any of the six directions.
- **Seat a gun** by right-clicking the block with a gun built with a [Mount Grip](Gun_Parts.md); the gun goes into the mount and does not aim. A gun without that grip shows the message *This gun needs a mount grip to sit in a mount*.
- **Take it out** with an empty hand while sneaking. Breaking the block drops the gun.
- **Status.** An empty-hand right-click says whether the mount is empty, the gun is seated with the trigger released, or the trigger is pulled.

## Firing

- **Trigger.** The mount fires while it is switched on: a redstone signal, a [Timer](Timer.md), or a [Controller](Controller.md) program. A [Data Connector](Data_Connector.md) links it to a Controller as it does a [Thruster](Thruster.md).
- **Rate.** It fires at the gun's own cycle rate.
- **Ammunition.** It uses the gun's own feed. When that is empty, a container directly behind the mount, such as a chest or hopper, supplies loose rounds.
- **Shooter.** Shots count as fired by the player who placed it.
- **Recoil.** Each shot's recoil pushes the [vehicle](Vehicles.md) the mount is part of, at the muzzle.

## Aiming

The built-in circuit turns the muzzle up to 30 degrees off the facing, toward the nearest hostile mob in sight within 32 blocks. Its shots land wide of the target by the circuit's noise.

The seated gun is not drawn on the block.

## Turret

A Gun Mount placed on a body turned by a driven [Rotary Bearing](Rotary_Bearing.md) is a turret: the mount's aim and recoil turn with the body. Aiming is yours to build: a full-size bearing turns at its shaft's speed and holds when stopped, so a [Controller](Controller.md) program that starts and stops the drive points the mount. A steering bearing in finespace (role 1 on the [Rotary Bearing](Rotary_Bearing.md) page) takes its angle straight from a program.
