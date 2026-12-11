# Stash

Stash is the shell in the [Computer's](Electric_Controller.md) Terminal window. It lists, reads and edits the files of the [internal disk](Electric_Controller.md#internal-disk), reads the media in the drive bays, reads and switches linked devices, and starts [Feedtape](Feedtape_Language.md) programs.

## Using the Terminal

The Terminal shows the Computer's log, then what stash has printed, with a prompt `folder $` at the bottom. Type a line and press Enter. The shell needs power; without it the Terminal says so.

- **Up** and **Down** step through the last 50 lines typed.
- **Tab** completes a command or path; when several fit, it lists them.
- **Ctrl+C** stops a `watch` or `tail -f`.
- `help` lists the commands, and `man <command>` or `<command> --help` explains one.

A line is at most 240 characters, and one command prints at most 200 lines. Closing the Terminal ends a running `watch` or `tail -f`.

## Folders and files

The internal disk is the root `/`. Files hold text, or a Feedtape program when the name ends `.ft`. A name is 1 to 32 characters with no `/`, and `mnt` and `dev` are taken. The whole disk holds 16 files and 16 folders, a folder holds 16 entries, and folders nest 6 deep. A command line that would exceed a limit changes nothing. `/home` is where a session starts.

An app installed on the internal disk sits at the top of the disk; `mv` moves it, and `cp` refuses it. A file open in the [Editor](Electric_Controller.md#internal-disk) blocks changes to the disk until it is closed.

| Command | Does |
| --- | --- |
| `ls` `cd` `pwd` | List a folder (`-l` kind and size, `-a`), change folder, print the folder |
| `cat` `head` `tail` | Print files, the first or last lines (`-n`); `tail -f` follows live |
| `echo` `tee` | Print words; copy input into files and pass it on |
| `touch` `mkdir` `rmdir` | Make an empty file, make folders (`-p`), remove empty folders |
| `cp` `mv` `rm` | Copy (`-r` for folders), move or rename, remove (`-r`, `-f`) |
| `wc` `grep` `sort` `uniq` `cut` `sed` | Count, match lines (`-i` `-n` `-v`), sort (`-r` `-n` `-u`), collapse repeats (`-c`), pick columns, replace text |
| `find` | Search by `-name`, `-type f` or `d`, and `-dimension` unit |
| `xargs` | Run a command with the input lines as arguments |
| `df` `du` | Space used on the disk and in the bays, and by a path |
| `alias` `export` | Short names for commands; variables used as `$NAME` |
| `watch` | Repeat a command that only reads and show it live |
| `run` | Start a Feedtape program |
| `every` | Schedule a line |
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

A drive bay appears as `/mnt/a` to `/mnt/d`, showing the file of the medium in it. A medium holds one file and no folders. `cp` or `mv` onto a bay writes the file to a blank Floppy Disk or USB Drive, and the name must end `.ft`. `rm` erases the medium, leaving it blank.

## Devices

Each device [linked](Data_Connector.md) to the Computer is a folder `/dev/<link name>` (see Links in the Computer's apps). Each reading it gives is a file in it, and `cat` prints the reading rounded to the instrument's precision, over the same wire reach and noise as a program's reads. `find /dev -dimension Tu` lists the temperature channels. A switch has an `engaged` file that takes `1` or `0`: `echo 1 > /dev/<name>/engaged`. A reading cannot be written.

## Programs

Typing the name of a `.ft` file (searched in `/bin` and the current folder, or given by path), `run name`, or `name &` starts it in the Computer's running slot. The Computer runs one program at a time, so a second start says it is busy.

## Schedule

`every 30s run name` adds the line `30s run name` to `/etc/crontab`. The period is `s` seconds, `m` minutes or `t` ticks, at least 20 ticks. The file holds 8 lines, and `every` alone lists them; `every -d N` deletes line N. Due lines run while the Computer has power, at most two per second, and a line that fails is written to the log.
