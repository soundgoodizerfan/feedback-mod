# Exo Bracer

A forearm computer worn in the Curios bracer slot. It runs some [suit modules](Exosuit.md#upgrade-modules) and its own [blob disks](#blob-disks), with or without an [Exosuit](Exosuit.md). It takes the place of a [bracer](Accessories.md#bracer) in the slot. One is also found ready-made: the [Pip-Boy](Special_Loot.md#pip-boy).

## Crafting

The Exo Bracer is assembled at the [Engineering Table](Engineering_Table.md) and needs the Exosuits [Treatise](Treatise.md).

```recipe
feedback:exo_bracer
```

The body is shaped at the part bench for its stock (see [Making the parts](Tools_and_Weapons.md#making-the-parts)), from ingot, plate or sheet.

```recipe
feedback:exo_bracer_body
```

| Body | Disk bays | Module slots | Stock cells |
| --- | --- | --- | --- |
| Slim | 1 | 2 | 2 |
| Standard | 2 | 2 | 3 |
| Broad | 3 | 1 | 4 |

- **Strap** (hide, mat or cord), **screen** (a lens or gem) and **battery bay** (2 plates of a good electrical conductor) are required.
- **Blob disks**, **Suit Modules**, one bonded [Endernet Upgrade](Endernet_Upgrade.md) and a [Trim Plate](Trim_Plate.md) accent are optional, as is one [fitting](Bracer_Fittings.md): a Sprung Plate, Blast Chamber or Line Launcher. Add disks, modules and the fitting to empty sockets on the [Fit tab](Engineering_Table.md#fit-tab); take the bracer apart to change disks and modules.

The body gives a little armor, more from a more competent metal. The bracer's weight slows your swings, and it has no parry window of its own.

## Using it

Right-click the bracer in your inventory with a [Battery](Battery.md) on the cursor to load it, and with an empty cursor to take the battery out. This works while the bracer is worn or carried. The tooltip shows the battery and its charge. To charge the battery, take it out and seat it in a [Charger](Charger.md).

The bracer runs on its own battery. When that cannot pay, it draws on a powered exosuit. With neither, its modules and blobs stop.

### Wrist screen

Press `J` with no exosuit on, or the **Wrist** button on the Suit diagnostic screen. It shows:

- the charge, who is paying (own battery, suit or none) and the draw
- a switch for each module and each disk
- Deadman's line and cast key
- whether a program is running, stopped or stopped on error
- the program's log, with the reason for an error, and a **Pages** tab when a Pager disk is seated

## Modules

Four mechanisms work on a bracer. Each needs its usual [support part](Exosuit.md#upgrade-modules). Other modules do nothing on it. Casts sit in your cast slots like any other ([Combat](Combat.md#casts-and-stamina)).

| Module | What it gives |
| --- | --- |
| Module Optic with a circuit | **Scan**. The bracer has no Optic, Night sight or Thermal switch. |
| Module Winch | **Reel** (held): a body lighter than you comes to you; a heavier one or a block brings you to it. |
| Module Dispenser | **Dose**: a measured dose from a vial in your pack. |
| Module Program Host | Runs the [Feedtape](Feedtape_Language.md) program on its Punch Card. |

A Module Winch also opens seven [winch casts](Skills.md#winch-casts) for skills you know: Reel In, Wrecking Ball, Slingshot, String Up, Chain Gang, Rescue Line and Disarm. On a bracer they draw charge and make no heat. A winch in a powered suit chest is used first.

A Module Dispenser also opens five [dispenser casts](Skills.md#dispenser-casts) for skills you know: Mist, Slick, Needle, Cloud and Drip. On a bracer they draw charge and make no heat, and need no suit. A dispenser in a powered suit chest is used first.

A Module Program Host works as it does in a helm ([Program host](Exosuit.md#program-host)). You run one program at a time: a host in your powered helm takes over from the bracer's, which waits.

A bracer with a bonded Endernet Upgrade posts its Scan to the far [Data Port](Data_Port.md), as a suit does ([Sharing a scan](Exosuit.md#sharing-a-scan)).

## Blob disks

Blob disks are written at the [Research Table](Research_Table.md#blobs). A disk runs while it is seated, switched on and the bracer is powered. On a [Computer](Computer.md) its window only says that it runs on a bracer. A [Desktop disk](Computer.md#desktop) is not needed on the bracer. Targeting draws 0.3 A; the other three draw 0.1 A each.

| About item | Blob disk |
| --- | --- |
| Target | Targeting Blob Disk |
| Bell | Pager Blob Disk |
| Bread | Breadcrumbs Blob Disk |
| Glistering Melon Slice | Deadman Blob Disk |

### Targeting

Gives [Mark and Fire](Skills.md#mark-and-fire) without the skill. It has the same controls and stamina cost, and each mark also costs **30 Eu**. If you have the skill, marks cost no charge. A [program](Exosuit.md#program-host) can lay and fire the marks.

### Pager

Takes lines of text from a [Controller](Controller.md). Fit the bracer with an Endernet Upgrade bonded to a [Data Port](Data_Port.md), and link that port to the Controller with the [Data Connector](Data_Connector.md). The program then calls `page("text")`.

A page shows in the top left corner for 5 seconds as it arrives. The last 8 are kept on the Pages tab. A page holds up to 64 characters, and one arrives every 2 seconds at most. The port pays for it in teleportant and bandwidth, and must be powered and in your dimension.

### Breadcrumbs

Leaves a faint dot every 4 blocks you walk, which only you see. The last 256 are kept, older ones fainter. Walls hide them. The trail is cleared when you change dimension or log out.

### Deadman

Presses one of your five cast keys once as your health falls under a line. The line is **30%** unless you set another (10% to 90%). You pick the key on the wrist screen. The press has the same checks as your own, such as cooldown, stamina and charge. It is ready again once your health is back at or over the line. Putting the bracer on while already under the line presses nothing.
