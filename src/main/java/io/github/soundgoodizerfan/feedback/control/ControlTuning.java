// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.control;

import io.github.soundgoodizerfan.feedback.core.unit.Su;
import io.github.soundgoodizerfan.feedback.core.unit.Tu;
import java.util.List;

/**
 * Tuning constants for the control code.
 * Every figure is a placeholder or invented unless its comment says it comes from the slice design.
 */
public final class ControlTuning {

    private ControlTuning() {
    }
    /**
     * Invented. How far a bimetallic strip must bend to snap over, as a difference of expansion times the Tu it has warmed past
     * ambient: the strip trips at ambient plus this over the pair's difference. Set so copper on wrought iron trips at about 1440 Tu.
     */
    public static final float BIMETALLIC_BEND = 0.006674f;

    /** Invented. The least difference in expansion, per Tu, that bends a strip over at any temperature. */
    public static final float BIMETALLIC_MIN_DIFFERENCE = 0.000001f;


    // --- control --------------------------------------------------------------------------

    /**
     * How long one wind of the Timer lasts, in ticks.
     * <p>
     * A short list of positions rather than a free number (§3). There is no correct value hiding
     * in here to be ground out -- the run being timed is not repeatable enough for one to exist
     * -- but a device with a scalar on it teaches players to hunt for one anyway, and that is a
     * habit worth not teaching.
     * <p>
     * The range is set against beat 1: a water wheel lands roughly a blow a second, and a plate
     * is five blows on the gentle crank. So the useful settings sit either side of that, and the
     * long ones exist mostly to demonstrate what overrun looks like.
     */
    public static final List<Integer> TIMER_SETTINGS = List.of(40, 100, 200, 400);


    // --- controller -------------------------------------------------------------------------

    /** A Controller's flat draw while turning -- reading and switching costs a little Su. */
    public static final Su CONTROLLER_LOAD_SU = new Su(2f);

    /** Files a Computer's internal disk holds. Invented. */
    public static final int INTERNAL_DISK_FILES = 16;

    /** The most bytes (of a file's compressed saved form) one file may take on a medium: removable media carry files in an item component. Invented. */
    public static final int FILE_MAX_BYTES = 16384;

    /** Folders a Computer's internal disk holds (they cost no file slot), the entries one folder holds and how deep folders nest. Invented. */
    public static final int INTERNAL_DISK_FOLDERS = 16, FOLDER_ENTRIES_MAX = 16, FOLDER_DEPTH_MAX = 6;

    /**
     * The stash shell: the longest line it takes, the lines one command line may print, the lines the Terminal keeps, commands in one
     * pipeline, names one glob may match, results of one {@code find}, lines of an rc file run on open, programs a Computer runs at once (the running slot's and the shell's), ticks a foreground run waits on its program, crontab lines, the shortest
     * period a crontab line may have and how many lines a pass of the schedule runs, and how often a followed command is run again. Invented.
     */
    public static final int STASH_LINE_MAX = 240, STASH_OUT_LINES = 200, STASH_SCROLLBACK = 120, STASH_PIPE_MAX = 8, STASH_GLOB_MAX = 64,
            STASH_FIND_MAX = 100, STASH_RC_LINES = 32, PROGRAM_SLOTS = 4, STASH_RUN_TICKS = 100, CRON_MAX_LINES = 8, CRON_MIN_TICKS = 20, CRON_PER_PASS = 2, STASH_FOLLOW_TICKS = 10;

    /** The longest name a file keeps. */
    public static final int FILE_NAME_MAX = 32;

    /** How long a placed internal disk may go unclaimed in a loaded chunk before its Computer is taken to be gone, in ticks. */
    public static final int COMPUTER_ORPHAN_TICKS = 200;

    /** Data nodes a bare Controller binds. Invented; each Card Rack adds {@link #CARD_RACK_LINKS}. */
    public static final int CONTROLLER_BASE_LINKS = 8;

    /** Data nodes one Card Rack lets a Controller bind. Invented. */
    public static final int CARD_RACK_LINKS = 4;

    // --- Feedtape capacity (spec §12, author 2026-12-10) ---------------------------------------

    /** Memory cells of a bare host, and what each Memory Drum adds; Memory Drums one host takes. */
    public static final int MEMORY_BASE_CELLS = 64, MEMORY_DRUM_CELLS = 64, MEMORY_DRUM_MAX = 3;

    /** Cells each point of a fitted circuit's memory figure adds (a sculk lattice, a memory board). */
    public static final int CIRCUIT_MEMORY_CELLS = 32;

    /** Program size in IR instructions: a bare host, and what each Card Rack adds; Card Racks one host takes. */
    public static final int PROGRAM_BASE_OPS = 256, CARD_RACK_OPS = 256, CARD_RACK_MAX = 3;

    /** Function Cards one Library Rack holds; one rack per host (Feedtape spec §12). Invented: a rack of four guides, the size of a Card Rack. */
    public static final int LIBRARY_RACK_CARDS = 4;

    /** Work a tick on an electric host: its circuit's clock rate (steps a second) times this. */
    public static final int OPS_PER_CLOCK_STEP = 5;

    /** Work a tick on the mechanical Controller: bare, and with an Escapement keeping its time. */
    public static final int MECHANICAL_OPS = 10, ESCAPEMENT_OPS = 20;

    /** How often a watched reading is published, in ticks: most quantities, electrical ones, temperature through a thermowell. */
    public static final int PUBLISH_TICKS = 4, PUBLISH_TICKS_FAST = 1, PUBLISH_TICKS_SLOW = 10;

    /**
     * Placeholder. A host with a circuit slot reads its sensors through the circuit: a quantity (not a two-state reading) is multiplied by
     * {@code 1 + u x noise x this}, u uniform in -1 to 1 and noise the circuit's (a host with none reads full noise). The heater of a tubed
     * circuit is topped up every {@link #CIRCUIT_HEAT_EVERY_TICKS} ticks.
     */
    public static final float CONTROLLER_READ_JITTER = 0.04f;

    public static final int CIRCUIT_HEAT_EVERY_TICKS = 5;

    /**
     * Placeholder. A Controller or Computer riding in a vehicle (a Sable body) is an autopilot host: its program holds {@code VEHICLE_PROGRAM_BASE}
     * instructions and {@code VEHICLE_PROGRAM_PER_ELEMENT} more for each element on the circuit seated in it, as a robot's brain does, never over a
     * fully racked Controller; a Card Rack adds nothing there.
     */
    public static final int VEHICLE_PROGRAM_BASE = 256, VEHICLE_PROGRAM_PER_ELEMENT = 64;

    // --- endernet, layer 1 (entangled pairs); placeholders ---

    /** Amps (at MV) a Data Port, and an endernet upgrade on an Electric Controller or Computer, draw while bonded: standing power at each end. */
    public static final float ENDERNET_PORT_AMPS = 0.1f, ENDERNET_UPGRADE_AMPS = 0.1f;

    /** What a Data Port carries: signals (one path search that crosses the pair) a minute of bandwidth, and teleportant mB a signal at no distance (scaled by the pair's distance as ender ports are). */
    public static final float ENDERNET_SIGNALS_PER_MIN = 3600f, ENDERNET_MB_PER_SIGNAL = 0.01f;

    /** mB of teleportant a Data Port's tank holds. */
    public static final int ENDERNET_PORT_TANK_MB = 500;

    /**
     * Endernet layers 2 and 3 (placeholders). A channel is a number the player tunes: 1 with no circuit, more for the selectivity of a resonator
     * on the host's or port's circuit, never over {@code ENDERNET_MAX_CHANNELS}. A channel's bandwidth is one cap shared by everything on it:
     * {@code ENDERNET_CHANNEL_SIGNALS_PER_MIN} signals a minute. An address is a number from 1 to {@code ENDERNET_ADDRESS_MAX} (0 is none).
     * A packet costs one signal per {@code PACKET_BYTES_PER_SIGNAL} bytes (at least one), each paid as any crossing is. A message is cut to
     * {@code MESSAGE_MAX} characters and a file may hold {@code FILE_TEXT_MAX} characters of program text. An inbox holds
     * {@code INBOX_MAX} mails: a packet to a full one is lost. The directory lists {@code DIRECTORY_MAX} addresses. A bus slot value holds
     * {@code BUS_STALE_TICKS} and is rewritten when it is half that old.
     */
    public static final int ENDERNET_CHANNELS = 1, ENDERNET_MAX_CHANNELS = 16, ENDERNET_ADDRESS_MAX = 99, BUS_SLOTS = 4, BUS_STALE_TICKS = 1200,
            PACKET_BYTES_PER_SIGNAL = 16, MESSAGE_MAX = 120, FILE_TEXT_MAX = 4096, INBOX_MAX = 16, DIRECTORY_MAX = 12;
    public static final float ENDERNET_CHANNEL_SIGNALS_PER_MIN = 1200f;

    /** The Network app: hops walked past the far end and entries listed, and how often (ticks) a watching Computer re-lists. */
    public static final int NETWORK_MAX_HOPS = 6, NETWORK_MAX_ENTRIES = 24, NETWORK_REFRESH_TICKS = 20;
    /** Most sensors a Computer shows from its own links, with no program reading them; placeholder. */
    public static final int ATTACHED_MAX = 8;

    /** Invented. Amps an Electric Controller and a Computer want from the line. */
    public static final float CONTROLLER_ELECTRIC_AMPS = 0.3f, COMPUTER_AMPS = 0.6f;

    /**
     * Placeholder. How far from a frame block, in blocks, a vehicle part may stand and still be
     * named as an offset from that frame by a card (vehicles spec section 5); farther, it is a
     * plain position.
     */
    public static final int CARD_FRAME_REACH = 48;

    /** Invented. Data wire (control/data/DataWires): the blocks a link may span on poor (copper) and good (redstone-chromium) wire, the links an end may carry before good wire quenches, and the ticks a quenched line stays dark. */
    /** Links per end a wire carries per unit of its material's ampacity (the redstone filament's 1.74 gives about 3, the superconductor's 6.25 about 11). */
    public static final float WIRE_LINKS_PER_AMPACITY = 1.75f;
    /** Placeholder [OPEN]. The rise in a wire's critical current per Tu its surroundings are below the room's, and the most it rises. */
    public static final float WIRE_COLD_GAIN_PER_TU = 0.01f, WIRE_COLD_GAIN_MAX = 3f;
    public static final int WIRE_RANGE_POOR = 8, WIRE_RANGE_GOOD = 32, WIRE_CRITICAL_LINKS = 3, WIRE_QUENCH_TICKS = 200;
    /** Placeholder. Loss in dB a fibre link may carry before its reading starts to degrade, with a perfect crystal at both ends. */
    public static final float FIBRE_LOSS_BUDGET_DB = 20f;
    /** Placeholder. The most a clean fibre run reaches, however pure the glass (blocks): silica glass would otherwise reach for ever. */
    public static final float FIBRE_CAP_BLOCKS = 512f;
    /** Placeholder. A terminal's loss budget scales by {@code FLOOR + SLOPE x rectifying} of its crystal (the weaker end of the pair counts). */
    public static final float FIBRE_CRYSTAL_FLOOR = 0.4f, FIBRE_CRYSTAL_SLOPE = 0.6f;
    /** Past this many times its clean reach a fibre reading is lost; between 1 and 2 it rounds to two figures, after that to one. */
    public static final float FIBRE_DEAD_RATIO = 8f, FIBRE_ONE_FIGURE_RATIO = 2f;
    /** Placeholder. Standing current of an optical terminal with a crystal seated (amps, at its LV band). */
    public static final float OPTICAL_TERMINAL_AMPS = 0.05f;
}
