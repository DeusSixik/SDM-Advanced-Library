package dev.sixik.sdmal.api.event;

import org.openjdk.jmh.annotations.*;

import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

/**
 * Measures delivery through a class lookup and through a cached typed channel.
 */
@BenchmarkMode(Mode.AverageTime)
@OutputTimeUnit(TimeUnit.NANOSECONDS)
@State(Scope.Thread)
@Warmup(iterations = 5, time = 1)
@Measurement(iterations = 5, time = 1)
@Fork(1)
public class EventBusBenchmark {
    /**
     * Number of distinct callbacks registered for the event under test.
     */
    @Param({"0", "1", "4"})
    public int listenerCount;

    /**
     * Bus used for posts that look up the exact event class.
     */
    private EventBus bus;
    /**
     * Pre-resolved channel for direct posts.
     */
    private EventBus.Channel<Tick> channel;
    /**
     * Input reused for every post to exclude event construction.
     */
    private Tick event;

    /**
     * Prepares the inputs and registers different callback implementations.
     */
    @Setup
    public void setup() {
        bus = new EventBus();
        channel = bus.channel(Tick.class);
        event = new Tick();
        List<Consumer<Tick>> callbacks = List.of(
                tick -> tick.checksum++,
                tick -> tick.checksum += 2,
                tick -> tick.checksum += 3,
                tick -> tick.checksum += 4);
        for (int index = 0; index < listenerCount; index++) {
            channel.subscribe(callbacks.get(index));
        }
    }

    /**
     * Publishes through the bus.
     *
     * @return accumulated listener output
     */
    @Benchmark
    public int postByClass() {
        bus.post(event);
        return event.checksum;
    }

    /**
     * Publishes through the cached typed channel.
     *
     * @return accumulated listener output
     */
    @Benchmark
    public int postByChannel() {
        channel.post(event);
        return event.checksum;
    }

    /**
     * Mutable input with observable results from listener calls.
     */
    private static final class Tick {
        /**
         * Running sum of callbacks' increments.
         */
        private int checksum;
    }
}
