// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.control.controller;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import io.github.soundgoodizerfan.feedback.control.Analog;
import io.github.soundgoodizerfan.feedback.control.ControlTuning;
import io.github.soundgoodizerfan.feedback.control.Steppable;
import io.github.soundgoodizerfan.feedback.control.Switchable;
import io.github.soundgoodizerfan.feedback.control.data.DataLinkStore;
import io.github.soundgoodizerfan.feedback.control.data.DataNode;
import io.github.soundgoodizerfan.feedback.control.data.DataNodeRef;
import io.github.soundgoodizerfan.feedback.control.data.DataRequest;
import io.github.soundgoodizerfan.feedback.control.data.DataSpec;
import io.github.soundgoodizerfan.feedback.control.data.Publisher;
import io.github.soundgoodizerfan.feedback.control.data.Signals;
import io.github.soundgoodizerfan.feedback.control.feedtape.Dim;
import io.github.soundgoodizerfan.feedback.control.feedtape.Host;
import io.github.soundgoodizerfan.feedback.control.feedtape.Runtime;
import io.github.soundgoodizerfan.feedback.control.feedtape.Values;
import io.github.soundgoodizerfan.feedback.instrument.Instrument;
import io.github.soundgoodizerfan.feedback.instrument.Instruments;
import io.github.soundgoodizerfan.feedback.instrument.Quantity;
import io.github.soundgoodizerfan.feedback.robot.RobotChannel;
import io.github.soundgoodizerfan.feedback.suit.WearerChannel;

import org.jetbrains.annotations.Nullable;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;

/**
 * What a Feedtape program on a {@link ControllerCore} reaches (spec §12): its links by name, their readings through the
 * {@link Publisher} (so a reading only wakes {@code when} conditions when it changes), the generic actuator verbs, and
 * {@code self}. A reading is the last value the publisher took for it, at the instrument's publish rate; the first call
 * subscribes and samples at once.
 */
final class FeedtapeHost implements Host, Publisher.Subscriber {

    private final ControllerCore core;

    /** The host's links by the names this controller gives them; rebuilt when the bindings change. */
    private final Map<String, DataRequest.Candidate> byName = new LinkedHashMap<>();
    private boolean stale = true;

    /** One watched reading: its publisher subscription, what an adapting circuit learned of it, and the history sites it feeds. */
    private static final class Watch {
        final Publisher.Subscription sub;
        final Dim dim;
        float learned;
        final List<Integer> sites = new ArrayList<>();

        Watch(Publisher.Subscription sub, Dim dim) {
            this.sub = sub;
            this.dim = dim;
        }
    }

    private final Map<String, Watch> watches = new HashMap<>();
    private final Map<Publisher.Subscription, Watch> bySub = new HashMap<>();

    FeedtapeHost(ControllerCore core) {
        this.core = core;
    }

    /** The program this host serves when it is a background job's, else null (the core's own program). */
    @Nullable
    Runtime own;
    /** Ticks a job's clock has been run ahead of the core's while a shell waited on it. */
    long skew;

    private Runtime rt() {
        return own != null ? own : core.runtime();
    }

    private long clock() {
        return core.clock + skew;
    }

    // --- units --------------------------------------------------------------------------------

    private static final Map<Quantity, Dim> DIMS = new EnumMap<>(Quantity.class);

    static {
        // shortcut: only quantities whose figure is already in a base unit carry it; rates (Tu/s, Ru·s) read plain until they need it.
        put(Quantity.TEMPERATURE, "Tu");
        put(Quantity.SPEED, "RPM");
        put(Quantity.LOAD, "Su");
        put(Quantity.WORK, "Wu");
        put(Quantity.PRESSURE, "Pu");
        put(Quantity.MASS, "Mu");
        put(Quantity.FORCE, "Fu");
        put(Quantity.CURRENT, "A");
        put(Quantity.LENGTH, "mm");
        put(Quantity.EXPERIENCE, "XPu");
        put(Quantity.DEPOSIT, "Qu");
        put(Quantity.RADIATION, "Ru");
    }

    private static void put(Quantity q, String symbol) {
        DIMS.put(q, Dim.unit(symbol).dim());
    }

    static Dim dimOf(@Nullable Quantity q) {
        return q == null ? Dim.NONE : DIMS.getOrDefault(q, Dim.NONE);
    }

    // --- lifecycle ----------------------------------------------------------------------------

    /** The bindings changed (a link made, broken or renamed): names are looked up again on next use. */
    void rebound() {
        stale = true;
    }

    /** The program stopped or changed: every subscription ends. */
    void reset() {
        for (Watch w : watches.values())
            w.sub.drop();
        watches.clear();
        bySub.clear();
    }

    /** After a load: the history the saved program kept is fed again. */
    void resubscribe(Runtime runtime) {
        runtime.historySites().forEach((site, watch) -> history(site, watch.getKey(), watch.getValue()));
    }

    private Map<String, DataRequest.Candidate> names() {
        List<DataRequest.Candidate> bound = core.bindings();
        if (stale && core.level() instanceof ServerLevel level && core.selfRef() != null) {
            byName.clear();
            for (DataRequest.Candidate c : bound)
                byName.put(DataLinkStore.nameOf(level, core.selfRef(), c.ref(), kindOf(c)), c);
            stale = false;
        }
        return byName;
    }

    /** What this host's program calls each of its links; for the Links window. */
    Map<DataNodeRef, String> namesByRef() {
        Map<DataNodeRef, String> out = new HashMap<>();
        names().forEach((name, c) -> out.put(c.ref(), name));
        return out;
    }

    private static String kindOf(DataRequest.Candidate c) {
        for (ResourceLocation kind : c.spec().kinds())
            return kind.getPath().substring(DataSpec.KIND_PREFIX.length());
        return BuiltInRegistries.BLOCK.getKey(c.node().getNodeOwner().getBlockState().getBlock()).getPath();
    }

    @Nullable
    private DataRequest.Candidate live(String name) {
        DataRequest.Candidate c = names().get(name);
        return c == null || !c.node().isNodeValid() ? null : c;
    }

    // --- the Computer's stash: devices as files -----------------------------------------------

    /** The linked devices by the names this host gives them, each with the channels it reads (and the one it may be driven by). */
    Map<String, List<ControllerCore.DeviceChannel>> devices() {
        Map<String, List<ControllerCore.DeviceChannel>> out = new LinkedHashMap<>();
        names().forEach((name, c) -> {
            if (!c.node().isNodeValid())
                return;
            List<ControllerCore.DeviceChannel> channels = new ArrayList<>();
            for (ResourceLocation s : c.spec().reads()) {
                Dim dim = dimOf(Signals.quantity(s));
                channels.add(new ControllerCore.DeviceChannel(s.getPath(), Signals.isBoolean(s) || dim.plain() ? "-" : dim.symbol(), false));
            }
            if (c.spec().writes() && c.node() instanceof Switchable)
                channels.add(new ControllerCore.DeviceChannel("engaged", "-", true));
            out.put(name, channels);
        });
        return out;
    }

    /** A channel as text through the instrument's resolution, or null for a device or reading that is not there. */
    @Nullable
    String readChannel(String device, String channel) {
        DataRequest.Candidate c = live(device);
        if (c == null)
            return null;
        if (channel.equals("engaged") && c.spec().writes() && c.node() instanceof Switchable sw)
            return sw.isEngaged() ? "true" : "false";
        ResourceLocation signal = signalNamed(c, channel);
        if (signal == null)
            return null;
        int ch = c.node() instanceof io.github.soundgoodizerfan.feedback.control.ChannelSource source ? source.defaultChannel() : 0;
        float v = core.readOne(c.node(), signal, ch);
        if (Float.isNaN(v))
            return null;
        if (Signals.isBoolean(signal))
            return v >= 0.5f ? "true" : "false";
        return format(v, dimOf(Signals.quantity(signal)), resolution(c.node(), signal));
    }

    /** Drives the writable channel; null when done, else why not (a lang key tail). */
    @Nullable
    String writeChannel(String device, String channel, String value) {
        DataRequest.Candidate c = live(device);
        if (c == null)
            return "device_gone";
        if (!channel.equals("engaged") || !c.spec().writes() || !(c.node() instanceof Switchable))
            return signalNamed(c, channel) != null ? "readonly_channel" : "no_such";
        boolean on;
        switch (value.toLowerCase(Locale.ROOT)) {
            case "1", "on", "true" -> on = true;
            case "0", "off", "false" -> on = false;
            default -> {
                return "bad_value";
            }
        }
        if (c.node().writeSignal(0, on) != 0)
            switched(on, device);
        return null;
    }

    /** Something changed state on this circuit's word. */
    private void switched(boolean on, String device) {
        core.events.accept(on ? "switch_on" : "switch_off", device);
        if (core.host instanceof ElectricControllerBlockEntity c && c.getLevel() instanceof net.minecraft.server.level.ServerLevel server)
            c.switched(server);
    }

    // --- Host ---------------------------------------------------------------------------------

    @Override
    public long now() {
        return clock();
    }

    @Override
    public double random() {
        return core.level() == null ? Math.random() : core.level().random.nextDouble();
    }

    @Override
    public String format(double value, Dim dim, double resolution) {
        String figure = Instruments.format((float) value, (float) resolution);
        return dim.plain() ? figure : figure + " " + dim.symbol();
    }

    @Override
    public Values.Device link(String name) {
        return names().containsKey(name) ? new Values.Device(name) : null;
    }

    @Override
    public List<Values.Device> find(Values.Table filter) {
        Object dimension = filter.get("dimension"), kind = filter.get("kind"), signal = filter.get("signal"), color = filter.get("color");
        List<Values.Device> out = new ArrayList<>();
        names().forEach((name, c) -> {
            if (kind instanceof String k && !k.equals(kindOf(c)))
                return;
            if (color instanceof String col && !col.equalsIgnoreCase(colorName(c.color())))
                return;
            if (dimension != null || signal != null) {
                boolean any = false;
                for (ResourceLocation s : c.spec().reads()) {
                    if (signal instanceof String sig && !sig.equals(s.getPath()))
                        continue;
                    if (dimension instanceof String d && (Dim.parse(d) == null || Dim.parse(d).dim() != dimOf(Signals.quantity(s))))
                        continue;
                    any = true;
                }
                if (!any)
                    return;
            }
            out.add(new Values.Device(name));
        });
        return out;
    }

    private static String colorName(int color) {
        return color < 0 || color > 15 ? "" : net.minecraft.world.item.DyeColor.byId(color).getName();
    }

    @Override
    public void call(Values.Device device, String method, Args args, Out out) {
        if (method.equals("present")) {
            out.value(live(device.name()) != null);
            return;
        }
        DataRequest.Candidate c = live(device.name());
        if (c == null)
            return; // a lost device answers none
        DataNode node = c.node();
        if (node instanceof ControllerHost other && (method.equals("get") || method.equals("set"))) {
            program(other, device.name(), method, args, out);
            return;
        }
        switch (method) {
            case "name" -> out.value(device.name());
            case "kind" -> out.value(kindOf(c));
            case "signals" -> {
                Values.Table t = new Values.Table();
                c.spec().reads().forEach(s -> t.add(s.getPath()));
                out.value(t);
            }
            case "on", "off", "set" -> {
                if (!c.spec().writes() || !(node instanceof Switchable || node instanceof Analog))
                    throw new Fault("no_method", device.name() + "." + method);
                boolean on = method.equals("on") || (method.equals("set") && bool(args, 0, true));
                int changed = node.writeSignal(0, on);
                if (changed != 0)
                    switched(on, device.name());
            }
            case "engaged" -> out.value(node instanceof Switchable sw && sw.isEngaged());
            case "level" -> {
                if (!(node instanceof Analog))
                    throw new Fault("no_method", device.name() + "." + method);
                node.writeSignal(integer(args, 0), (float) Math.max(0, Math.min(1, args.count() > 1 ? args.num(1) : 0)));
            }
            case "pulse" -> {
                if (!(node instanceof Steppable))
                    throw new Fault("no_method", device.name() + "." + method);
                node.writeSignal(Math.max(1, integer(args, 0)), bool(args, 1, true));
            }
            case "channels" -> {
                String[] keys = node instanceof Analog a ? a.channelKeys() : node instanceof Steppable s ? s.channelKeys() : new String[0];
                Values.Table t = new Values.Table();
                for (String k : keys)
                    t.add(k);
                out.value(t);
            }
            case "print", "write", "clear", "width", "height" -> {
                if (!(node instanceof io.github.soundgoodizerfan.feedback.control.display.PhosphorDisplayBlockEntity screen))
                    throw new Fault("no_method", device.name() + "." + method);
                switch (method) {
                    case "print" -> screen.print(text(args, 0));
                    case "write" -> screen.write(integer(args, 0), text(args, 1));
                    case "clear" -> screen.clear();
                    case "width" -> out.number(screen.screen().cols(), Dim.NONE, 0);
                    default -> out.number(screen.screen().rows(), Dim.NONE, 0);
                }
            }
            default -> {
                String text = node.readText(method, integer(args, 0));
                if (text != null)
                    out.value(text);
                else
                    read(c, device.name(), method, integer(args, 0), out);
            }
        }
    }

    /**
     * A linked controller's top-level variables (spec §12): {@code get(name)} copies one out, {@code set(name, value)} writes one.
     * Only a controller with a Library Rack opens its variables; one with no program running reads none.
     */
    private void program(ControllerHost other, String device, String method, Args args, Out out) {
        if (other.core().libraryRack() == null)
            throw new Fault("no_library", device);
        io.github.soundgoodizerfan.feedback.control.feedtape.Runtime run = other.core().runtime();
        String name = text(args, 0);
        if (run == null)
            return;
        boolean found = method.equals("get") ? run.readGlobal(name, out)
                : args.count() > 1 && run.writeGlobal(name, args.num(1), args.tag(1), args.res(1));
        if (!found && method.equals("set"))
            throw new Fault("no_variable", device + "." + name);
    }

    /** A reading: the last value the publisher took, subscribing on first use. */
    private void read(DataRequest.Candidate c, String name, String method, int channel, Out out) {
        ResourceLocation signal = signalNamed(c, method);
        if (signal == null)
            throw new Fault("no_method", name + "." + method);
        Watch w = watch(c, name, signal, channel);
        if (w == null || Double.isNaN(w.sub.value))
            return;
        if (Signals.isBoolean(signal))
            out.value(w.sub.value >= 0.5);
        else
            out.number(w.sub.value, w.dim, resolution(c.node(), signal));
    }

    @Nullable
    private static ResourceLocation signalNamed(DataRequest.Candidate c, String method) {
        for (ResourceLocation s : c.spec().reads())
            if (s.getPath().equals(method))
                return s;
        return null;
    }

    @Nullable
    private Watch watch(DataRequest.Candidate c, String name, ResourceLocation signal, int channel) {
        if (!(core.level() instanceof ServerLevel level))
            return null;
        String key = name + "|" + signal + "|" + channel;
        Watch w = watches.get(key);
        if (w != null && w.sub.node.equals(c.ref()))
            return w;
        if (w != null) {
            // The name now reaches another device: watch that one instead.
            w.sub.drop();
            bySub.remove(w.sub);
        }
        int rate = c.node() instanceof Instrument ins ? ins.publishTicks(Signals.quantity(signal)) : ControlTuning.PUBLISH_TICKS;
        Publisher.Subscription sub = new Publisher.Subscription(this, c.ref(), signal, channel, rate);
        Watch made = new Watch(sub, dimOf(Signals.quantity(signal)));
        // In place before subscribing: the publisher samples at once.
        watches.put(key, made);
        bySub.put(sub, made);
        Publisher.subscribe(level, sub);
        return made;
    }

    private static double resolution(DataNode node, ResourceLocation signal) {
        Quantity q = Signals.quantity(signal);
        return q != null && node instanceof Instrument ins ? ins.resolution(q) : 0;
    }

    @Override
    public boolean page(String text) {
        for (DataRequest.Candidate c : names().values())
            if (c.node() instanceof io.github.soundgoodizerfan.feedback.machine.ender.DataPortBlockEntity port && port.isNodeValid()
                    && io.github.soundgoodizerfan.feedback.suit.WristBlobs.page(port, text))
                return true;
        return false;
    }

    @Override
    public void self(String method, Args args, Out out) {
        Runtime rt = rt();
        switch (method) {
            case "clock" -> {
                out.number(clock(), Dim.unit("t").dim(), 0);
                return;
            }
            case "memory" -> {
                out.number(rt == null ? 0 : core.limits().memory() - rt.memoryUsed(), Dim.NONE, 0);
                return;
            }
            case "dropped" -> {
                out.number(rt == null ? 0 : rt.dropped(), Dim.NONE, 0);
                return;
            }
            default -> {
            }
        }
        ControllerCore.Locals locals = core.locals;
        if (locals == null)
            throw new Fault("no_method", "self." + method);
        String upper = method.toUpperCase(Locale.ROOT);
        if (locals.wearer()) {
            WearerChannel ch = channel(WearerChannel.values(), upper);
            if (ch == null)
                throw new Fault("no_method", "self." + method);
            body(locals, ch.ordinal(), ch.actuator(), ch.bool(), null, args, out);
        } else {
            RobotChannel ch = channel(RobotChannel.values(), upper);
            if (ch == null)
                throw new Fault("no_method", "self." + method);
            body(locals, ch.ordinal(), ch.actuator(), ch.bool(), ch.quantity(), args, out);
        }
    }

    @Nullable
    private static <E extends Enum<E>> E channel(E[] values, String name) {
        for (E e : values)
            if (e.name().equals(name))
                return e;
        return null;
    }

    private static void body(ControllerCore.Locals locals, int channel, boolean actuator, boolean bool, @Nullable Quantity q, Args args, Out out) {
        if (actuator) {
            locals.write(channel, bool(args, 0, true));
            return;
        }
        float v = locals.read(channel, integer(args, 0));
        if (Float.isNaN(v))
            return;
        if (bool)
            out.value(v >= 0.5f);
        else
            out.number(v, dimOf(q), 0);
    }

    @Override
    public int history(int site, Values.Device device, String method) {
        DataRequest.Candidate c = live(device.name());
        ResourceLocation signal = c == null ? null : signalNamed(c, method);
        if (signal == null)
            return -1;
        Watch w = watch(c, device.name(), signal, 0);
        if (w == null)
            return -1;
        if (!w.sites.contains(site))
            w.sites.add(site);
        Runtime rt = rt();
        if (rt != null && !Double.isNaN(w.sub.value))
            rt.sample(site, clock(), w.sub.value, w.dim, resolution(c.node(), signal));
        return w.sub.rate;
    }

    /** An argument as the screen shows it: text as written, a number with its unit (no finer than its instrument), a truth value as a word. */
    private String text(Args args, int i) {
        if (args.count() <= i)
            return "";
        Object tag = args.tag(i);
        if (tag instanceof String s)
            return s;
        if (tag instanceof Dim d)
            return args.res(i) > 0 ? format(args.num(i), d, args.res(i)) : Values.plain(args.num(i), d);
        if (tag instanceof Boolean b)
            return b ? "true" : "false";
        return tag == Values.NONE ? "none" : Values.typeName(tag);
    }

    private static boolean bool(Args args, int i, boolean otherwise) {
        return args.count() > i && args.tag(i) instanceof Boolean b ? b : otherwise;
    }

    private static int integer(Args args, int i) {
        return args.count() > i && args.tag(i) instanceof Dim ? (int) Math.round(args.num(i)) : 0;
    }

    // --- Publisher.Subscriber -----------------------------------------------------------------

    @Override
    public boolean live() {
        return core.host == null || !core.host.isRemoved();
    }

    @Override
    public double sample(Publisher.Subscription sub) {
        Watch w = bySub.get(sub);
        DataRequest.Candidate c = null;
        for (DataRequest.Candidate b : core.bindings())
            if (b.ref().equals(sub.node)) {
                c = b;
                break;
            }
        if (c == null)
            return Double.NaN;
        float v = core.readOne(c.node(), sub.signal, sub.channel);
        if (Float.isNaN(v))
            return Double.NaN;
        if (Signals.isBoolean(sub.signal))
            return v >= 0.5f ? 1 : 0;
        if (w != null)
            v = adapt(w, v);
        return Instruments.quantise(v, (float) resolution(c.node(), sub.signal));
    }

    /**
     * What an adapting circuit (a sculk lattice) makes of a reading: it holds the last one while the new stays within
     * {@code CIRCUIT_ADAPT_BAND x adaptation x CONTROLLER_READ_JITTER} of it (relative), learning toward the new one, so noise the
     * size of the read jitter is filtered and a real change passes at once.
     */
    private float adapt(Watch w, float v) {
        float a = core.adaptation();
        float held = w.learned;
        if (a <= 0f || v == 0f || held == 0f) {
            w.learned = v;
            return v;
        }
        float band = io.github.soundgoodizerfan.feedback.process.ProcessTuning.CIRCUIT_ADAPT_BAND * a * ControlTuning.CONTROLLER_READ_JITTER * Math.abs(held);
        if (Math.abs(v - held) <= band) {
            w.learned = held + (v - held) * io.github.soundgoodizerfan.feedback.process.ProcessTuning.CIRCUIT_ADAPT_LEARN;
            return w.learned;
        }
        w.learned = v;
        return v;
    }

    @Override
    public void published(Publisher.Subscription sub) {
        Runtime rt = rt();
        if (rt == null)
            return;
        rt.readingsChanged();
        Watch w = bySub.get(sub);
        if (w == null || w.sites.isEmpty() || Double.isNaN(sub.value))
            return;
        DataRequest.Candidate c = null;
        for (DataRequest.Candidate b : core.bindings())
            if (b.ref().equals(sub.node))
                c = b;
        double res = c == null ? 0 : resolution(c.node(), sub.signal);
        for (int site : w.sites)
            rt.sample(site, clock(), sub.value, w.dim, res);
    }
}
