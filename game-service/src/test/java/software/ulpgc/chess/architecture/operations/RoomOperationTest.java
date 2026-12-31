package software.ulpgc.chess.architecture.operations;

import org.junit.jupiter.api.Test;
import software.ulpgc.chess.architecture.model.Player;
import software.ulpgc.chess.architecture.model.Room;
import software.ulpgc.chess.architecture.model.RoomStatus;

import static org.junit.jupiter.api.Assertions.*;

class RoomOperationTest {

    @Test
    void create_room_starts_as_waiting() {
        Player white = new Player("p1", "Alice");
        Room room = Room.create("ABC123", white, "game-1");

        assertEquals("ABC123", room.getId());
        assertEquals(white, room.getWhitePlayer());
        assertNull(room.getBlackPlayer());
        assertEquals(RoomStatus.WAITING, room.getStatus());
        assertFalse(room.isFull());
    }

    @Test
    void join_adds_second_player_and_starts_playing() {
        Room room = Room.create("ABC123", new Player("p1", "Alice"), "game-1");
        Player black = new Player("p2", "Bob");

        room.join(black);

        assertEquals(black, room.getBlackPlayer());
        assertEquals(RoomStatus.PLAYING, room.getStatus());
        assertTrue(room.isFull());
    }

    @Test
    void join_throws_when_room_is_full() {
        Room room = Room.create("ABC123", new Player("p1", "Alice"), "game-1");
        room.join(new Player("p2", "Bob"));

        assertThrows(IllegalStateException.class, () -> room.join(new Player("p3", "Charlie")));
    }

    @Test
    void create_throws_when_room_id_is_blank() {
        assertThrows(IllegalArgumentException.class, () -> Room.create("  ", new Player("p1", "Alice"), "game-1"));
    }
}
