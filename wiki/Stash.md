# Stash

Stash is the shell in the [Computer's](Electric_Controller.md) Terminal, which fills the screen when the Desktop is not installed and is a window on the desktop when it is. It lists, reads and edits the files of the [internal disk](Electric_Controller.md#internal-disk), reads the media in the drive bays, reads and switches linked devices, and starts [Feedtape](Feedtape_Language.md) programs.

## Using the Terminal

The Terminal shows the Computer's log, then what stash has printed, with a prompt `folder $` at the bottom. Type a line and press Enter. The shell needs power; without it the Terminal says so.

- **Up** and **Down** step through the last 50 lines typed.
- **Tab** completes a command or path; when several fit, it lists them.
- **Ctrl+C** stops a `watch` or `tail -f`.
- `help` lists the commands, and `man <command>` or `<command> --help` explains one.

A line is at most 240 characters, and one command prints at most 200 lines. Closing the Terminal ends a running `watch` or `tail -f`.

## Folders and files

The internal disk is the root `/`. Files hold text, or a Feedtape program when the name ends `.ft`. A name is 1 to 32 characters with no `/`, and `mnt` and `dev` are taken. The whole disk holds 16 files and 16 folders, a folder holds 16 entries, and folders nest 6 deep. A command line that would exceed a limit changes nothing. `/home` is where a session starts.

A blob installed on the internal disk sits at the top of the disk; `mv` moves it, and `cp` refuses it. A file open in the [Editor](Electric_Controller.md#internal-disk) blocks changes to the disk until it is closed.

| Command | Does |
| --- | --- |
| `ls` `cd` `pwd` | List a folder (`-l` a type letter and the size, `-a` also names starting with a dot), change folder, print the folder |
| `cat` `head` `tail` | Print files, the first or last lines (`-n`); `tail -f` follows live |
| `echo` `tee` | Print words; copy input into files and pass it on |
| `touch` `mkdir` `rmdir` | Make an empty file, make folders (`-p`), remove empty folders |
| `cp` `mv` `rm` | Copy (`-r` for folders), move or rename, remove (`-r`, `-f`) |
| `wc` `grep` `sort` `uniq` `cut` `sed` | Count, match lines (`-i` `-n` `-v`), sort (`-r` `-n` `-u`), collapse repeats (`-c`), pick columns, replace text |
| `find` | Search by `-name`, `-type f` or `d`, and `-dimension` unit |
| `xargs` | Run a command with the input lines as arguments |
| `df` `du` | Files, folders and bytes on the disk, entries used of each medium in the bays, and bytes by a path |
| `alias` `export` | Short names for commands; variables used as `$NAME` |
| `watch` | Repeat a command that only reads and show it live |
| `run` `jobs` `kill` | Start a Feedtape program, list the running ones, stop one by number |
| `every` | Schedule a line |
| `monitor` `links` | Print a job's variables and messages; list the linked blocks, or `links rename OLD NEW` |
| `eject` `install` `print` `erase` | Hand the medium in a bay (`eject a`) to yourself; install the blob on a bay's disk onto the internal disk, leaving the disk blank; print a program file onto a medium (`print FILE a`); erase a medium (`erase a`) |
| `calc` | Work out an expression with `+ - * / ^` and brackets, as the Calculator blob does (`calc 2*(3+4)`); needs the Calculator blob disk in a bay or installed |
| `convert` | `convert 3 ingot nugget` converts an amount between the mod's units; with one unit it lists the rest of its group. Metal: `block` `ingot` `nugget` `molten` (Qu); volume: `bucket` `ingot_melt` `mb`; time: `day` `minute` `second` `tick`. Needs the Converter blob disk |
| `edit` `zepto` `viz` `edmac` | Open a file in the editor; a new name starts an empty file. `edit` uses viz or edmac when their disk is installed, `zepto` always opens zepto, `viz` and `edmac` need their disk |
| `set` | Show or change the screen settings |
| `clear` `help` `man` | Empty the Terminal, list commands, explain one |

## Combining commands

- `a | b` passes the lines `a` prints to `b`, up to 8 commands in a line.
- `>` writes the output to a file and `>>` appends.
- `a && b` runs `b` if `a` worked, `a || b` if it failed, and `a ; b` either way.
- `*` and `?` in the last part of a path match names, up to 64.
- `$NAME`, `${NAME}`, `$?` (whether the last command worked) and `$PWD` fill in; single quotes keep text as typed.
- `#` starts a comment.

`/etc/stashrc` and `/home/.stashrc` are text files whose lines (the first 32) run each time the Terminal opens; `alias` and `export` lines placed there last for the session.

## Media

A drive bay appears as `/mnt/a` to `/mnt/d`, showing what the medium in it holds. A medium holds files and folders up to its capacity: a Punch Card 1 entry, a USB Drive 4, a Floppy Disk 8, where a file or a folder is one entry each and a folder's contents count too. `mkdir`, `touch`, `cp`, `mv`, `rm` and `>` work inside a bay as on the disk, and `df` shows the entries used of each medium. A command that would pass the capacity says the medium is full, a name already taken says it exists, and a file too long for the medium says it is too long.

A Punch Card is read only. A program copied onto a medium with the shell is a list file; a program is printed with `print`, the [Files blob](Electric_Controller.md#built-in-blobs) copy or the [Programmer](Programming.md). A blob disk holds its blob and nothing else, and a blob goes only onto an empty medium. `rm` on the printed program or blob of a medium leaves it blank.

## Devices

Each device [linked](Data_Connector.md) to the Computer is a folder `/dev/<link name>` (see Links in the Computer's blobs). Each reading it gives is a file in it, and `cat` prints the reading rounded to the instrument's precision, over the same wire reach and noise as a program's reads. `find /dev -dimension Tu` lists the temperature channels. A switch has an `engaged` file that takes `1` or `0`: `echo 1 > /dev/<name>/engaged`. A reading cannot be written.

## Programs

Typing the name of a `.ft` file (searched in `/bin` and the current folder, or given by path), `run name`, or `name &` starts it as a job. The words after the name fill the program's `argv` (see [Feedtape](Feedtape_Language.md#self)).

A Computer runs up to 4 jobs at once. Each has its own memory and the work each tick is split evenly between them. A fifth start says all four slots are busy. Jobs end when the Computer is reloaded; the lines of `/etc/rc` start them again.

- `name &` returns at once and the job prints into the Terminal as `[n] line`.
- `name` or `run name` without `&` waits up to about 5 seconds and passes what the program prints on, so `run name | grep text` works; a program still going after that carries on as a job.
- `jobs` lists the running jobs with their numbers and `kill N` stops one.

## Zepto

`edit file` (or `zepto file`) opens the file in an editor like nano, typed at the prompt. **Ctrl+O** writes the file, **Ctrl+X** exits and asks first when something is unwritten, **Ctrl+K** cuts the line, **Ctrl+U** pastes it and **Ctrl+W** searches. **Ctrl+P** and **Ctrl+E** ask for a bay letter and print the file onto, or erase, the medium there; **Ctrl+F** saves the text as a function onto a blank [Function Card](Programming.md#function-cards) in your hand. The arrow keys, Home, End, Page Up and Page Down move the cursor.

### Editor disks: viz and edmac

Two blob disks swap `edit` over to a different editor, and add a command of their own (`viz FILE`, `edmac FILE`) (researched at the [Research Table](Research_Table.md#blobs) with a Lectern, like the Desktop disks). If both are installed, viz wins. The same files, and the same Print, Erase and Function-card jobs, work in each.

- **Viz Editor Blob Disk**: a modal editor. It opens in Normal mode, where keys are commands: `h j k l` move, `w` and `b` jump words, `0` and `$` go to the line ends, `gg` and `G` to the file ends, `x` deletes a character, `dd` cuts a line, `yy` copies it, `p` and `P` put it back, `i a I A o O` start inserting, `/` searches and `n` repeats, `ZZ` writes and leaves. **Esc** leaves Insert mode. A colon opens a command line: `:w`, `:q`, `:q!`, `:wq`, `:print a`, `:erase a`, `:func`.
- **Edmac Editor Blob Disk**: always inserting, every command a Ctrl chord. **Ctrl+F B N P** move, **Ctrl+A** and **Ctrl+E** go to the line ends, **Ctrl+V** pages down, **Ctrl+D** deletes a character, **Ctrl+K** kills the rest of the line and **Ctrl+Y** yanks it back, **Ctrl+S** searches and **Ctrl+G** cancels. **Ctrl+X** starts a chord: **Ctrl+X Ctrl+S** writes, **Ctrl+X Ctrl+C** leaves, **Ctrl+X** then `p` prints to a bay, `e` erases a bay and `f` saves a function.

## Screen settings

`set` alone lists the settings. `set phosphor green|amber|white|blue` picks the screen color, and `set scanlines|glow|band|boot on|off` switches the screen effects.

## Autostart

`/etc/rc` is a text file whose lines (the first 32) start as jobs each time the Computer gets power or loads. A line that fails is written to the log.

## Schedule

`every 30s run name` adds the line `30s run name` to `/etc/crontab`. The period is `s` seconds, `m` minutes or `t` ticks, at least 20 ticks. The file holds 8 lines, and `every` alone lists them; `every -d N` deletes line N. Due lines run as background jobs while the Computer has power, at most two per second, and a line that fails is written to the log.
