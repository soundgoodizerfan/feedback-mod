# Tire

A ring of rubber that is fitted to a [Tire Hub](#tire-hub), the part that makes a wheel. Each rubber makes its own tire, such as a *Natural Rubber Tire* or a *Synthetic Rubber Tire*, and the wheel grips, wears and rolls by that rubber's figures. The item is a ring, tinted by the rubber.

## Obtaining

Hammer an ingot of a material with the **tire** trait into a tire: in your hand with a [Hammer](Hammer.md), or under a [Mechanical Hammer](Mechanical_Hammer.md) or [Mechanical Press](Mechanical_Press.md). The [Smithing Table](Smithing_Table.md) and [Anvil](Anvil.md) refuse rubber. Natural rubber and synthetic rubber have the trait ([Polymer Materials](Polymer_Materials.md)).

## Using it

- **Use** a tire on a [Tire Hub](#tire-hub) to fit it.
- **Sneak-use** the hub with an empty hand to take the tire off.
- Breaking the hub gives the tire back.
- Use a tire on the [Rotary Bearing](Rotary_Bearing.md) voxel of a [finespace wheel](#finespace-hub) to replace the tire and reset the tread wear.

## How it works

The rubber's friction sets the grip. Its hardness sets how soft the tire is: a softer tire wears faster and rolls harder. See [Wheels](Vehicles.md#wheels) for wear, braking and the effect of the ground.

## Tire Hub

The part that makes a wheel. It comes in three sizes, **Small**, **Medium** and **Large Tire Hub**, and sets the wheel's radius.

The hub is a round flange on a short bronze stub axle along its axis, with a ring of bolt heads painted on the flange: four on the small, six on the medium, eight on the large. The large flange is steel, the others iron. The outline follows the flange and axle.

```recipe
feedback:tire_hub_small
feedback:tire_hub_medium
feedback:tire_hub_large
```

**Use** a tire on a hub to fit it. A hub comes with no tire. **Sneak-use** the hub with an empty hand to take the tire off. Breaking the hub gives the tire back.

The hub declares the wheel's radius, from the axle to the tread:

| Hub | In ordinary space | In finespace |
| --- | --- | --- |
| Small | about 0.75 blocks | 0.25 blocks |
| Medium | 1 block | 0.375 blocks |
| Large | 1.5 blocks | 0.5 blocks |

The tire is drawn as a true cylinder about the axle, with darker stripes across the tread that show it turning. How the wheel grips and rolls is in [Wheels](Vehicles.md#wheels).

### Full-size hub

A hub placed as a block is a [rotation](Rotation.md) part: a shaft joins either end of its axle. With a tire fitted, on a physics body, it drives that body on the ground, with no bearing. The road pulls the shaft toward the wheel's rolling speed, limited by grip: a shaft cannot run above the speed the wheel rolls at, a stuck or slow vehicle brakes the line, and a vehicle rolling downhill with the engine off turns the shaft with the wheel. The vehicle rides on a spring that takes hold about 0.5 blocks beyond the tread, so it can sit that much higher than the radius. An axle standing upright has no tread on the ground. A full-size hub has no brake and its tread does not wear.

### Finespace hub

A hub placed as a voxel makes a wheel on a body that a role 0 [Rotary Bearing](Rotary_Bearing.md#roles) turns:

1. Build the body the bearing turns, and put the hub voxel on its axle.
2. Fit a tire to the hub.
3. Assemble the bearing. The body is a wheel.

A hub has no suspension joint built in. For a softer ride, build a [Slider Joint](Joints.md#slider-joint) into the mount.

## Tire Rubber

A block of pressed [synthetic rubber](Polymer_Materials.md): a soft, grippy building block. Wheels are made with a [Tire Hub](#tire-hub) fitted with a tire.

```recipe
feedback:tire_rubber
```

Place it as a block, or cut it into [motes](Finespace.md#motes) and place them in [finespace](Finespace.md). Rubber has a friction of 1.2, so it grips more than most blocks.
