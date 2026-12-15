# Electric Controller

A [Controller](Controller.md) powered from a cable. It runs the same programs, with the same upgrades, but takes the Memory Board and the Floppy Disk, two of the [program media](Programming.md#media). A mechanical Controller and Programmer take the Punch Card only.

## Crafting

```recipe
feedback:electric_controller
```

## Using it

Right-click with a medium to put it in; right-click with an empty hand to take it out. Link what it reads and switches to it with the [Data Connector](Data_Connector.md): select a node, then use the connector on the Electric Controller. It binds **8** nodes, and **4** more for each [Card Rack](Controller.md#memory-and-upgrades) fitted. It reaches a node only through a path of linked nodes ([Linking nodes](Data_Connector.md#linking-nodes)); with no path the device reads as lost (`none`), and the wire's grade sets how exact the reading is. A program reaches its links by name: see [Devices](Feedtape_Language.md#devices). It evaluates only while the line delivers at least half of the current it wants; with less the outputs, variables and timers hold, as a mechanical Controller's do on a dead shaft.

## Circuit slot

The [circuit](Electronic_Circuit.md) the controller was crafted with is built in and cannot be taken out or swapped. Without one the controller does not run. The program steps at the circuit's clock rate, as with the mechanical [Controller](Controller.md#circuit-slot): a fast circuit takes it up to 20 times a second, a slow one stays near the bottom, and a circuit's noise makes sensor readings wobble. A placed controller keeps its circuit, and so does the item it drops when broken. The [Engineering Table's Repair tab](Engineering_Table.md#repair-tab) takes it apart and returns the circuit.

A circuit with a [Resonator](Resonator.md) steadies the clock and the readings. A circuit with a [Lattice](Lattice.md) adds program memory (see [Capacity](Programming.md#capacity)), learns repeated readings and, unless its lattice [holds](Lattice.md#power-loss), forgets the program's variables after a long time without power. A circuit with gain lengthens a [Data Connector](Data_Connector.md#linking-nodes) link that ends at the controller. The Computer's circuit works the same way.

A powered Electric Controller warms a circuit with a [tube](Vacuum_Tube.md) with its heater, and the heater's current is added to what the controller wants from the line. See [Warming up](Electronic_Circuit.md#warming-up).

## Endernet upgrade

An [Endernet Upgrade](Endernet_Upgrade.md) makes an Electric Controller one end of an [endernet](Data_Port.md#endernet) pair, so that it reads what is linked to the pair's [Data Port](Data_Port.md) as though linked to itself. Use the upgrade on the controller to fit it. One fits per controller, it draws a small standing current while fitted, and a [Pry Bar](Pry_Bar.md) takes it off.

## Electric Programmer

A [Programmer](Programming.md#the-programmer) that takes the Memory Board and the Floppy Disk.

```recipe
feedback:electric_programmer
```

**Erase** works on a printed Memory Board or Floppy Disk (see [Media](Programming.md#media)). It needs no power.

## Computer

An Electric Programmer and an Electric Controller in one block, with a Terminal and, once installed, a graphical desktop.

```recipe
feedback:computer
```

It looks like a 1990s desktop PC: a beige case with drive slots and lamps, a CRT monitor with a blinking cursor, and a keyboard and mouse on the desk in front. The screen faces you when you place it.

The Computer takes the Electric Controller's circuit, which is built in and works as the Electric Controller's [circuit](#circuit-slot). It takes an [Endernet Upgrade](#endernet-upgrade) and a [USB Port](#usb-port).

Its drive bays and editor take the Floppy Disk, and the USB Drive once a USB Port is fitted. A Punch Card or a Memory Board does not go in; the Computer runs programs from its internal disk and its drive bays.

Right-click it to open the **Terminal**: a full-screen display made only of characters, running the [stash](Stash.md) shell. Without the Desktop installed it has no windows, icons or wallpaper. The phosphor color and screen effects are set with `set` (see [Stash](Stash.md#screen-settings)) and are the same for everyone who opens this Computer.

The Terminal has no inventory slots. The drive bays appear as `/mnt/a` to `/mnt/d`, and the internal disk is the root (see [Internal disk](#internal-disk)). `monitor`, `links`, `eject`, `install`, `print`, `erase` and `set` do there what the desktop's windows do. `edit file` opens the file in **zepto**, a text editor in the style of nano:

- **Ctrl+O** writes the file, **Ctrl+X** exits (it asks first when something is unwritten).
- **Ctrl+K** cuts the line and **Ctrl+U** pastes it.
- **Ctrl+W** searches.
- The arrow keys, Home, End, Page Up and Page Down move the cursor.

**Sneak** and right-click the Computer with an empty hand to open the **drive way** instead: a beige case front with four drive faces (A to D). A Floppy Disk dropped in a bay slides into its slot, a USB Drive goes into a socket that appears on the face once a USB Port is fitted, and the circuit slot sits to the side of the faces. Your inventory is below. Floppy Disks and USB Drives go in and out by hand, program and blob disks alike.

### Jobs and autostart

A Computer runs up to 4 programs at once as **jobs** (see [Programs](Stash.md#programs)); the Controller's limits and upgrades apply to each. A job runs while the Computer is powered. The editor works without power; programs run only while the cable delivers.

`/etc/rc` on the internal disk is a text file of stash lines, the first 32 of which run as jobs each time the Computer gets power or loads. `monitor` reads a job's top-level variables and messages.

### Desktop

The graphical desktop (windows, drive icons, wallpaper and every blob below) comes on the **Desktop Blob Disk**, researched at the [Research Table](Research_Table.md#blobs) with a Lectern as the About item. With the disk in a drive bay, or installed on the internal disk (`install` with the bay's letter, or **Install on internal disk** from a drive icon's menu), right-clicking the Computer opens the desktop instead of the Terminal; the Terminal is then one of its windows. Moving the installed `/desktop` onto a blank Floppy Disk (`mv /desktop /mnt/a`) removes it from the internal disk.

Blobs that come on a disk are dormant without the Desktop.

The desktop has no inventory slots. Down the left are icons for **drive bays A: to D:** and **INT**, the internal disk (see [Internal disk](#internal-disk)); each drive icon shows what its medium holds. Click an icon to open its **Drive** window, which shows a memory bar for the medium. Right-click a drive icon for its menu.

The Drive window offers:

- **Edit** opens the medium in an **Editor** window on the desktop. It holds the same [editor](Programming.md#the-editor) as the Programmer, with the same **Print**, **Erase**, **Save function** and **Nodes / Text** buttons. Closing the Editor window saves the edit and returns the medium to its drive.
- **Run** starts the medium's program as a job.
- **Eject** takes it into your inventory.

### Windows

Drive, Editor and every blob open as windows. Drag a window by its title bar and resize it by dragging its right or bottom edge. Each has a minimize button, a maximize button (**o**), a **fullscreen** button and a close button (**x**). Every desktop theme draws the fullscreen button. The focused window has the bright title. Windows stay inside the desktop area, clear of the drive icons, except in fullscreen.

Drag a title bar to the left or right edge of the screen area to snap the window to that half, or to the top edge to maximize it. Dragging a maximized or snapped window away restores its size. Double-click a title bar to maximize or restore.

**Fullscreen** makes the window fill the whole game screen, over the Computer's panel; its own title bar stays. JEI's item lists are hidden while it is on. The fullscreen button, the **Fullscreen** entry of the right-click menu (**Leave fullscreen** while it is on) and the same menu's restore entry, maximize, a double-click on the title bar, dragging the title bar and snapping all bring the window back to its normal size.

With a window focused:

- **Alt+Tab** cycles through the windows (Shift reverses).
- **Alt+Left** and **Alt+Right** snap to a half.
- **Alt+Up** maximizes.
- **Alt+Down** restores, or minimizes a window that is already restored.
- **Ctrl+W** closes.

Right-click opens a menu. On a title bar or a task button: minimize or restore, maximize, fullscreen, snap left, snap right, close. On the wallpaper: Files, Settings, Next wallpaper, Show desktop. On a drive icon or a Files row: Open, Edit, Run, Copy, Eject, Erase (it asks first), and **Save to internal disk** for a program or **Install on internal disk** for a blob disk.

Short **toasts** appear in the top-right corner of the work area for about 6 seconds and vanish when clicked. They report a blob disk inserted and Terminal events: a program started or stopped, a medium ejected, copied or erased, power on or lost, and refusals.

A bottom panel holds the **Menu** launcher, one task button per open window, and a tray. The Menu lists every blob that is available, in two columns. Clicking the focused window's task button minimizes it; clicking another raises or restores it. The tray shows a lamp for each bay, a power lamp, and the clock. The sliver at the far right of the panel minimizes every window.

### Blobs

**Drive**, **Editor**, **Files**, **Settings**, **Monitor**, **Links**, **Diagram** and **Terminal** are built in. Every other blob comes on a **blob disk**, a Floppy Disk that carries the blob. A blob runs while its disk sits in one of the four drive bays or is installed on the [internal disk](#internal-disk). Pull the disk and the blob disappears from the Menu and its window closes; the disk can go into another Computer and the blob is there. Some jobs, such as the Desktop, may come in more than one kind of disk: a Computer runs one at a time, and a second disk of the same job does nothing until the first is taken out. The **KOBALD Desktop Blob Disk** is a second Desktop: the panel runs along the top, the Menu opens below it as a grid, and window titles are centred. It is researched at the Research Table like the Desktop disk and takes its place; with both in, the Desktop disk runs.

Three more Desktop disks work the same way, each researched like the Desktop disk (a Lectern as its subject) and each taking the Desktop's place:

- **KED Plaster Desktop Blob Disk**: a translucent panel along the bottom with a blue accent line, and a short Menu with a search line: open the Menu, type to narrow the list, **Enter** opens the first match.
- **Honeycrisp Desktop Blob Disk**: a thin bar along the top and a **dock** of blob icons along the bottom (click an icon to open a blob, raise it, or tuck it away when it is already in front; a lamp under an icon shows it is open). A window's close, minimise, maximise and fullscreen buttons sit at the left of its title bar, and titles are centred.
- **Portholez EXP Desktop Blob Disk**: blue title bars, a green **start** button on the bottom panel and a beige face. 

Each of the four themed disks is drawn as the desktop it imitates, on any Computer (a color screen only adds the colors; without one the same shapes are drawn in the screen's two tones): Portholez EXP gets blue Luna title bars with square buttons, a blue taskbar and a green start pill; KED Plaster gets flat windows with bare glyph buttons and a floating rounded panel; Honeycrisp gets rounded shadowed windows with red, yellow and green lights, a light menu bar and a floating dock of gradient tiles; KOBALD gets big-cornered windows with round header buttons and a flat top bar. Blobs are drawn as icons in the style of the desktop they imitate (gradient tiles on Honeycrisp, flat tiles on KOBALD, thin rings on KED Plaster, bevelled tiles on Portholez EXP). The **Menu** button on Honeycrisp opens a full-area **Launchpad**: a grid of blob tiles with a search pill, type to narrow, Enter opens the first match, click away to close. Each Desktop also shows a short **boot splash** (a logo and a line, about a second and a half) when you open a Computer. Each disk also brings a wallpaper of its own (the default; pick it with **Disk's own** in Settings), and the Palette row offers **Light** and **Dark** for any of them as well as the named palettes.

Which of these runs is whichever disk is installed, the Desktop disk first, then KOBALD, KED Plaster, Honeycrisp and Portholez EXP. Without a [color screen](#color-screen) the same looks are drawn in the screen's two tones; the color screen adds the colors, the Light and Dark skins and the named palettes. A blob disk is not a program medium: the Computer cannot edit, run or copy onto it, and a [Programmer](Programming.md) will not take it. In a Drive window a blob disk shows that it runs while in a drive. The creative tab lists each blob disk.

Three **file manager disks** replace the Files window with a different way of seeing the same folders and doing the same things (open, run, edit, delete, drag a drive icon to browse it). They take effect when you open the Computer's screen, and the first installed in this order wins:

- **Dusk Commander Blob Disk**: two panes side by side. Pick a file in one and press **Copy** or **Move** to send it to the folder shown in the other; double-click a folder to go in, or the `..` row to go up.
- **Porthole'z Exploder Blob Disk**: a tree. Click a folder's `[+]` to open it in place under its parent and `[-]` to close it.
- **Seeker Blob Disk**: columns. Each column lists the folder picked in the one before it; the last three show.

Each blob disk is researched at the [Research Table](Research_Table.md#blobs): a blank Floppy Disk (no blob, no program) plus the thing the blob is about, won by breaking into a terminal.

| About item | Blob disk |
| --- | --- |
| Spyglass | Scope Blob Disk |
| Compass | Link Map Blob Disk |
| Book | Notes Blob Disk |
| Clock | Converter Blob Disk |
| Redstone | Calculator Blob Disk |
| Redstone Lamp | Power Blob Disk |
| Note Block | Arcade Blob Disk |
| Stone Button | Cabinet Blob Disk |
| Barrel | Puzzle Hall Blob Disk |
| Green Carpet | Card Table Blob Disk |
| Paper | Blueprint Blob Disk |
| Ender Pearl or Synthetic Pearl | Network Blob Disk |
| Lectern | Desktop Blob Disk (and the KOBALD, KED Plaster, Honeycrisp and Portholez EXP Desktops, the [Viz and Edmac editors](Stash.md#editor-disks-viz-and-edmac) and the file managers) |

#### Built-in blobs

A Computer with power shows sensors linked straight to it (made with the [Data Connector](Data_Connector.md): mounted instruments, channel sources such as a Driver's Seat) in the Monitor, Diagram and Scope blobs with no program running. These reads travel the data wire like a program's readings: wire reach, a poor wire's rounding and circuit read noise all apply.

- **Monitor**: a job's top-level variables and all of its [messages](Programming.md#messages). A **Linked sensors** section lists the sensors [linked](Data_Connector.md) straight to the Computer, up to 8, whether or not a program reads them.
- **Links**: the blocks linked to the Computer, with their names, positions and link colors. Click a name, type a new one and press Enter to rename the link; a program reaches the block by that name.
- **Diagram**: the [Contraption Diagram](Instruments.md#contraption-diagram) of the vehicle a Flight Sensor is on, for any Flight Sensor mounted on the Computer or joined to it by a [Data Connector](Data_Connector.md). It needs no input of a program. **Next sensor** steps between those sensors; the angle, merge and assembly controls are the same as on the sensor's own screen.
- **Terminal**: a log of what the Computer did, newest at the bottom: programs started and stopped, things its program switched on and off, switches you flipped over an endernet pair (*flipped over the pair*), power lost and back, media ejected, edited or copied, and media it refused. Below the log is a prompt that runs [stash](Stash.md), a shell for the internal disk, the media and the linked devices.
- **Files**: in the Menu. Browses the Terminal's filesystem from `/`: the internal disk's files and folders, the drive bays under `/mnt` and linked devices under `/dev`. Click a row to pick it, double-click to open a folder, run a program or edit a text. **Up** goes to the parent folder; the buttons are **Open**, **Run**, **Edit** and **Delete** (it asks first). Right-click a row for **Copy** or **Move**, then right-click in the folder you want and pick **Paste here**. Drag a row onto a folder row to move it there. A drive icon on the wallpaper opens Files at that bay; an empty bay or a blob disk opens its Drive window.
- **Internal disk**: opened from the **INT** icon. See [Internal disk](#internal-disk).
- **Settings**: see below.

#### Disk blobs

- **Scope**: a trace for each sensor linked straight to the Computer, up to four traces in all, each scaled to its own range. **Pause** freezes the traces, **1x**, **2x** and **4x** set the time scale, **Clear** wipes them. Readings arrive a few times a second, so the traces are stepped.
- **Link Map**: a plan view with the Computer in the middle and every linked block around it. Inputs are squares, outputs are crosses, and a block in an unloaded chunk is drawn hollow. Hover a mark for the block, its position and its distance.
- **Notes**: a text pad of up to 2000 characters, saved on the block and the same for everyone.
- **Converter**: converts between units in three tabs. Metal covers block, ingot, Qu and mB of melt (1 Qu is a nugget, 9 Qu make an ingot, 81 a block, and molten metal is 16 mB per Qu). Volume covers bucket (1000 mB), ingot (144 mB) and mB. Time covers day (24000 ticks), minute (1200), second (20) and tick.
- **Calculator**: handles + - * / ^ and brackets, from the buttons or the keyboard. Enter or = evaluates, and `ans` recalls the last result.
- **Power**: whether the Computer is powered, the band of its line, its current and what it wants (read to the precision of the instrument you carry), the band it is rated for, a bar showing how much of a rated packet arrives, and a half-minute trace of the packet.
- **Arcade**: Snake (arrows or WASD, space to start) and Minesweeper (click to dig, right-click to flag; 14 mines on a 14x8 field). The best Snake length and the fastest cleared field are kept on the block.
- **Cabinet**: Pong and Breakout. In Pong you play a machine paddle: drag or click, or use arrows or WASD, to move your paddle, and space serves. The score is the longest rally. In Breakout, drag the mouse or use the arrows to move the paddle and clear all 40 bricks. The best rally and the most bricks cleared are kept on the block. 
- **Puzzle Hall**: 2048 and Crates. In 2048, slide the tiles with the arrows, WASD or a swipe. In Crates, push crates onto their targets through 5 rooms; **U** undoes a move and space restarts the room. The best scores are kept on the block.
- **Card Table**: Solitaire and Blackjack. Solitaire is Klondike drawing one card: click the stock to draw, click a card and then a column to move it, and right-click a top card to send it to its foundation. In Blackjack you start with 100 chips and bet 10 a hand; the dealer stands on 17 and a blackjack pays 3:2. **H** hits, **S** stands and space deals. The best result for each is kept on the block: cards placed on foundations, and the most chips held. Cabinet, Puzzle Hall and Card Table are variants of the Arcade: one Arcade-job disk runs at a time, the first installed in the order Arcade, Cabinet, Puzzle Hall, Card Table, and the Arcade icon opens whichever runs.
- **Blueprint**: the [Blueprint Table](Blueprint_Table.md)'s drafting board in a window, in the desktop's colors: draw designs from the types, pick parts, materials and shapes, read the predicted figures, compare and pin up to three drafts. The type selector, edge selector and search stay with the window, and the board takes the window's size, showing more types when the window is wide. It cannot print onto paper and has no sample slot. The window scrolls with Ctrl plus the wheel, or by dragging the strip down its right edge.
- **Network**: the Computer's [Endernet Upgrade](Endernet_Upgrade.md) and its [channel and address](Endernet_Upgrade.md#channel-and-address). It needs the Network Blob Disk in a bay and a fitted upgrade; without an upgrade the window says so. It has four tabs.
  - **Pair**: the pair (a short tail of its id), its state (*carrying*, *far end away* or *not powered*), the far end's distance and compass side, and the count of channels the Computer's circuit can separate ([Resonator](Resonator.md)). Below, a list of what is linked to the far [Data Port](Data_Port.md), each row with its kind (machine, computer, robot or port) and, for something that switches, its state (on or off) and a **Flip** button that toggles it. The list refreshes about once a second and scrolls. Flip works only while the pair is carrying.
  - **Tune**: **-** and **+** step the channel (1 up to the count the circuit separates) and the address (none, then 1 to 99).
  - **Send**: the addressed Computers on your channel, each with its address and distance. Pick one, then **Send message** with the text you typed, or **Send file** with the bay (A to D) the button shows. See [Sending between Computers](Endernet_Upgrade.md#sending-between-computers) for costs and losses.
  - **Inbox**: the mail that arrived, with how many of the 16 places are used. Messages for you read *From*; ones you overheard read *Heard*, and files show the program's node count. **Clear** empties it.

### Internal disk

Every Computer has an internal disk of **16 files**, each at most **16 KiB**. The files stay with the Computer: break it and place the dropped item again and the files are there; a copy of the Computer gets a copy of the files.

The Internal disk window lists the files, each with a **Run**, **Edit** and **Delete** button. **Edit** opens the program in an Editor window, and closing the Editor saves it back. A right-click menu offers **Copy to** and **Move to** a drive, which needs a blank Floppy Disk (or USB Drive, with a USB Port fitted) alone in that bay. Saving a blob disk to the internal disk installs the blob and leaves the disk blank, and a blob can only be moved back onto a blank disk. A program or blob disk goes onto the internal disk from its drive icon's menu (**Save to internal disk**, **Install on internal disk**). A blob installed on the internal disk runs with no disk in a bay. A program received over the network is kept on the internal disk when there is room.

Media hold files and folders up to a capacity of 1 entry on a Punch Card, 4 on a USB Drive and 8 on a Floppy Disk; a file or a folder is one entry. The Drive window shows *x of y entries*, and the [stash](Stash.md#media) shell makes folders and files on a medium.

### Settings

- **Phosphor**: the screen color, Green, Amber, White or Blue.
- **Wallpaper**: Grid, Scans, Circuit, Horizon (a retro perspective plain) or Blank. **Next wallpaper** in the wallpaper's right-click menu steps through them.
- **Screen effects**: Scanlines, Glow, Rolling band (a slow bright band down the glass) and Boot line (a bright line that grows to fill the screen as it powers up), each on or off.
- **Desktop widgets**: Clock (the time with the day count), Scope (traces a linked sensor's reading) and Memory (a bar per drive), each on or off.
- **Icons right**: moves the drive icons to the right side; it takes effect when the desktop is reopened.

### USB Port

A socket you fit to a Computer. With it fitted, the Computer's drive bays and editor take [USB Drives](Programming.md#media) as well as Floppy Disks.

```recipe
feedback:usb_port
```

Use it on a Computer to fit it. A Computer carries one USB Port.

### Color Screen

A glass screen you fit to a Computer. Without it the Desktop is two-tone, one phosphor tint that the Phosphor setting picks. With it fitted, the Desktop is drawn in the palette of the Desktop disk it runs: the plain Desktop in a neutral dark grey with a teal accent, the KOBALD Desktop in muted slate and blue, all in flat fills without the glass effects. Blob icons, the wallpaper's dots, lines and traces, and the clock, scope and memory widgets each get their own hue from the Nord-style set of red, orange, yellow, green, cyan, blue and purple. The Settings window then hides the Phosphor and screen-effect (scanlines, glow, rolling band, boot line) controls, which do nothing on a color screen, and offers a **Palette** instead: the Desktop disk's own colors, or **Swede** (cool Nordic greys and blues), **Mochat** (soft pastels on a deep purple-blue) or **Gruvebin** (warm retro browns, oranges and greens). The choice is kept on the Computer. The bare terminal stays phosphor.

```recipe
feedback:colour_screen
```

Use it on a Computer to fit it. A Computer carries one Color Screen.
