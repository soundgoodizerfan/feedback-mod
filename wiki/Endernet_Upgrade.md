# Endernet Upgrade

An antenna bonded to a [Data Port](Data_Port.md) pair. Fitted to an Electric Controller or a Computer, it makes that block the other end of the pair, so it reads whatever is linked to the far Data Port as though it were linked to itself. Used on a robot or in the air in a suit, it sends that robot's senses or the suit's scan to the far port. Seated in an [Exo Bracer](Exo_Bracer.md), it carries [pages](Exo_Bracer.md#pager) to the wrist and posts the bracer's scans.

## Crafting

```recipe
feedback:endernet_upgrade
```

Any plate works, and the [Data Port](Data_Port.md) must be bonded. The port is used up; the upgrade carries its bond, and the port's partner stays a port.

## Using it

- **Use it on an [Electric Controller](Electric_Controller.md#endernet-upgrade) or a [Computer](Computer.md).** It fits there; one fits per block. An upgrade with no bond does nothing, and its tooltip says so.
- **Use it on a [robot](Robots.md#endernet-leash)** to leash it to the bonded port, or **in the air while wearing an [Exosuit](Exosuit.md#sharing-a-scan)** to share the suit's scan with it.
- **Put a bonded one in an [Exo Bracer](Exo_Bracer.md)** at the Engineering Table to pair the bracer with the port.
- A fitted upgrade draws a small standing current from the block's line. The pair carries while both ends are powered.
- A [Pry Bar](Pry_Bar.md) takes it off, and it comes back as an upgrade with its bond.
- The [Data Port](Data_Port.md#endernet) at the other end pays for each crossing.

## Reading across the pair

Link a sensor or machine to the far Data Port with the [Data Connector](Data_Connector.md#linking-nodes), and the controller's program can read it. A Computer shows the pair and what is linked beyond it in the Network blob, and can flip what switches there ([Network](Computer.md#disk-blobs)).

## Channel and address

A fitted upgrade on a Computer has a **channel**, from 1 up to the number its circuit's [Resonator](Resonator.md) separates (1 with no circuit, 16 at most), and an **address** from 1 to 99, or none. You set both in the [Network blob](Computer.md#disk-blobs). Computers with an upgrade on one channel in one dimension share that channel's allowance with the [Data Ports](Data_Port.md#channels) tuned to it.

## Sending between Computers

The Network blob lists up to 12 other addressed Computers on your channel in the same dimension, each with its address and distance. From it you send:

- **A message** of up to 120 characters.
- **A file**: a program from one of your drive bays, up to 64 nodes long. It lands as a copy on the receiving Computer's [internal disk](Computer.md#internal-disk) when there is room.

A packet costs one signal for every 16 bytes, at least one. The signals use the channel's allowance, and the sender's pair partner [Data Port](Data_Port.md) pays teleportant and bandwidth for them over the distance. A Computer needs an address to send or to be listed.

A packet is **lost** when the channel is saturated, the port cannot pay, the far inbox is full (16 mails), or a file finds no room on the internal disk. The sender's Terminal log says which. A lost packet is not refunded.

Every other Computer on the channel overhears: it receives the text of a message, marked as overheard, and notes a file's size. Mail is kept in the inbox; mail addressed to the Computer also lands in its Terminal log.
