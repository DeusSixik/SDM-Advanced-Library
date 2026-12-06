package dev.sixik.sdmal.api.event;

import java.util.Arrays;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

/**
 * Synchronously dispatches events to listeners in the posting thread. Each instance owns its
 * subscriptions. Concurrent posts can call the same listener concurrently.
 */
public final class EventBus {
    /**
     * Shared empty snapshot for newly created channels.
     */
    private static final Listener<?>[] EMPTY_LISTENERS = new Listener<?>[0];

    /**
     * Stable channel per requested event class for the lifetime of this bus.
     */
    private final ConcurrentHashMap<Class<?>, Channel<?>> channels = new ConcurrentHashMap<>();

    /**
     * Creates a bus with no subscriptions.
     */
    public EventBus() {
    }

    /**
     * Gets or creates the typed channel for an event class. Cache the channel to post without
     * a class lookup.
     *
     * @param eventType non-null reference type of the events
     * @param <E>       event type
     * @return this bus's channel for the given type
     * @throws NullPointerException     if the type is null
     * @throws IllegalArgumentException if the type is primitive
     */
    @SuppressWarnings("unchecked")
    public <E> Channel<E> channel(Class<E> eventType) {
        Objects.requireNonNull(eventType, "eventType");
        if (eventType.isPrimitive()) {
            throw new IllegalArgumentException("Event type must be a reference type");
        }
        return (Channel<E>) channels.computeIfAbsent(eventType, type -> new Channel<>());
    }

    /**
     * Subscribes a listener with priority zero.
     *
     * @param eventType non-null reference type to subscribe to
     * @param listener  non-null callback
     * @param <E>       event type
     * @return handle that removes this registration when closed
     * @throws NullPointerException     if either argument is null
     * @throws IllegalArgumentException if the type is primitive
     */
    public <E> Subscription subscribe(Class<E> eventType, Consumer<? super E> listener) {
        return subscribe(eventType, 0, listener);
    }

    /**
     * Subscribes a listener. Higher priorities run first, with registration order breaking ties.
     *
     * @param eventType non-null reference type to subscribe to
     * @param priority  signed priority, with zero as the default
     * @param listener  non-null callback
     * @param <E>       event type
     * @return handle that removes this registration when closed
     * @throws NullPointerException     if the type or listener is null
     * @throws IllegalArgumentException if the type is primitive
     */
    public <E> Subscription subscribe(Class<E> eventType, int priority, Consumer<? super E> listener) {
        Objects.requireNonNull(listener, "listener");
        return channel(eventType).subscribe(priority, listener);
    }

    /**
     * Posts to the channel for the event's exact runtime class. A missing channel is a no-op.
     * Any exception from a listener propagates immediately and ends this dispatch.
     *
     * @param event non-null event to deliver
     * @throws NullPointerException if the event is null
     */
    @SuppressWarnings("unchecked")
    public void post(Object event) {
        // The map key is the event's exact runtime class, so this channel can accept it.
        Channel<Object> channel = (Channel<Object>) channels.get(event.getClass());
        if (channel != null) {
            channel.post(event);
        }
    }

    /**
     * A single listener registration. Closing it more than once has the same effect as closing it once.
     */
    @FunctionalInterface
    public interface Subscription extends AutoCloseable {
        /**
         * Removes the listener from future snapshots. A post using an earlier snapshot can still call it.
         */
        @Override
        void close();
    }

    /**
     * Delivers events directly to subscribers of one declared type, including values of its subtypes.
     * Each post reads one immutable listener snapshot. Subscription changes take effect on later snapshots,
     * including posts made inside a listener after the change.
     *
     * @param <E> declared event type
     */
    public static final class Channel<E> {
        /**
         * Current listeners in descending priority and registration order within each priority.
         */
        private volatile Listener<E>[] listeners;

        /**
         * Creates a channel with an empty snapshot.
         */
        @SuppressWarnings("unchecked")
        private Channel() {
            listeners = (Listener<E>[]) EMPTY_LISTENERS;
        }

        /**
         * Subscribes a listener with priority zero.
         *
         * @param listener non-null callback
         * @return handle that removes this registration when closed
         * @throws NullPointerException if the listener is null
         */
        public Subscription subscribe(Consumer<? super E> listener) {
            return subscribe(0, listener);
        }

        /**
         * Adds a listener to a new snapshot. Higher priorities run first, with registration order breaking ties.
         *
         * @param priority signed priority, with zero as the default
         * @param listener non-null callback
         * @return handle that removes this registration when closed
         * @throws NullPointerException if the listener is null
         */
        public synchronized Subscription subscribe(int priority, Consumer<? super E> listener) {
            Listener<E> entry = new Listener<>(priority, Objects.requireNonNull(listener, "listener"));
            Listener<E>[] current = listeners;
            int index = current.length;
            while (index > 0 && current[index - 1].priority() < priority) {
                index--;
            }
            Listener<E>[] next = Arrays.copyOf(current, current.length + 1);
            System.arraycopy(current, index, next, index + 1, current.length - index);
            next[index] = entry;
            listeners = next;
            return () -> remove(entry);
        }

        /**
         * Posts the event to this channel in the calling thread, without locking or allocating a snapshot.
         * Any exception from a listener propagates immediately and ends this dispatch.
         *
         * @param event non-null event assignable to the channel's declared type
         * @throws NullPointerException if the event is null
         */
        public void post(E event) {
            Objects.requireNonNull(event, "event");
            for (Listener<E> listener : listeners) {
                listener.callback().accept(event);
            }
        }

        /**
         * Removes one registration by identity and publishes the remaining listeners.
         *
         * @param entry non-null registration to remove, which may already be absent
         */
        private synchronized void remove(Listener<E> entry) {
            Listener<E>[] current = listeners;
            for (int index = 0; index < current.length; index++) {
                if (current[index] == entry) {
                    Listener<E>[] next = Arrays.copyOf(current, current.length - 1);
                    System.arraycopy(current, index + 1, next, index, next.length - index);
                    listeners = next;
                    return;
                }
            }
        }
    }

    /**
     * Holds a single registration in a channel snapshot.
     *
     * @param priority signed dispatch priority
     * @param callback non-null handler for the event
     * @param <E>      event type
     */
    private record Listener<E>(int priority, Consumer<? super E> callback) {
    }
}
