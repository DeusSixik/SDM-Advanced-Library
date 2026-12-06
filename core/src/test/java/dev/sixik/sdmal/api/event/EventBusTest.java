package dev.sixik.sdmal.api.event;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.*;

class EventBusTest {
    /**
     * Checks descending priority and stable order among equal priorities.
     */
    @Test
    void post_mixedPriorities_preservesRegistrationOrderWithinPriority() {
        EventBus bus = new EventBus();
        List<String> calls = new ArrayList<>();
        bus.subscribe(String.class, value -> calls.add("first default"));
        bus.subscribe(String.class, Integer.MIN_VALUE, value -> calls.add("low"));
        bus.subscribe(String.class, Integer.MAX_VALUE, value -> calls.add("high"));
        bus.subscribe(String.class, value -> calls.add("second default"));

        bus.post("event");

        assertEquals(List.of("high", "first default", "second default", "low"), calls);
    }

    /**
     * Checks exact class routing and explicit dispatch to the channel of a supertype.
     */
    @Test
    void post_subtype_dispatchesOnlyToSelectedChannel() {
        EventBus bus = new EventBus();
        EventBus.Channel<CharSequence> channel = bus.channel(CharSequence.class);
        List<CharSequence> events = new ArrayList<>();
        channel.subscribe(events::add);
        bus.subscribe(String.class, value -> events.add("string " + value));

        bus.post("event");
        bus.post(42);
        channel.post("event");

        assertSame(channel, bus.channel(CharSequence.class));
        assertEquals(List.of("string event", "event"), events);
    }

    /**
     * Checks that closing one registration leaves other registrations of the callback intact.
     */
    @Test
    void close_duplicateCallback_removesOnlyItsRegistration() {
        EventBus bus = new EventBus();
        List<String> calls = new ArrayList<>();
        Consumer<String> listener = calls::add;
        EventBus.Subscription first = bus.subscribe(String.class, listener);
        EventBus.Subscription second = bus.subscribe(String.class, listener);

        first.close();
        first.close();
        bus.post("first event");
        second.close();
        bus.post("second event");

        assertEquals(List.of("first event"), calls);
    }

    /**
     * Checks that subscription changes made during dispatch affect the next post.
     */
    @Test
    void post_subscriptionChangesDuringDispatch_keepCurrentSnapshot() {
        EventBus bus = new EventBus();
        List<String> calls = new ArrayList<>();
        EventBus.Subscription removed = bus.subscribe(String.class, value -> calls.add("old " + value));
        bus.subscribe(String.class, 1, value -> {
            removed.close();
            bus.subscribe(String.class, next -> calls.add("new " + next));
        });

        bus.post("first");
        bus.post("second");

        assertEquals(List.of("old first", "new second"), calls);
    }

    /**
     * Checks that dispatch stops at the failing listener and propagates its exception.
     */
    @Test
    void post_listenerThrows_propagatesOriginalFailure() {
        EventBus bus = new EventBus();
        IllegalStateException failure = new IllegalStateException("listener failed");
        bus.subscribe(String.class, value -> {
            throw failure;
        });
        bus.subscribe(String.class, value -> {
            throw new AssertionError("dispatch must stop");
        });

        assertSame(failure, assertThrows(IllegalStateException.class, () -> bus.post("event")));
    }

    /**
     * Checks that subscriptions are scoped to the bus that owns them.
     */
    @Test
    void post_independentBuses_deliversOnlyToOwnSubscribers() {
        EventBus first = new EventBus();
        EventBus second = new EventBus();
        List<String> calls = new ArrayList<>();
        first.subscribe(String.class, calls::add);

        second.post("second bus");
        first.post("first bus");

        assertEquals(List.of("first bus"), calls);
    }
}
