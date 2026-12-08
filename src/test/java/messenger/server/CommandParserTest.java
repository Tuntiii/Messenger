package messenger.server;

import messenger.exception.InvalidCommandException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class CommandParserTest {
    private CommandParser parser;

    @BeforeEach
    void setUp() {
        parser = new CommandParser();
    }

    @Test
    void registerParses() throws Exception {
        Command c = parser.parse("REGISTER giorgi 1234");
        assertEquals("REGISTER", c.getName());
        assertEquals(List.of("giorgi", "1234"), c.getArgs());
    }

    @Test
    void loginParses() throws Exception {
        Command c = parser.parse("LOGIN giorgi 1234");
        assertEquals("LOGIN", c.getName());
        assertEquals("giorgi", c.getArg(0));
        assertEquals("1234", c.getArg(1));
    }

    @Test
    void joinParses() throws Exception {
        Command c = parser.parse("JOIN games");
        assertEquals("JOIN", c.getName());
        assertEquals(List.of("games"), c.getArgs());
    }

    @Test
    void commandsWithoutArgumentsParse() throws Exception {
        for (String name : List.of("HISTORY", "USERS", "QUIT", "ROOMS")) {
            Command c = parser.parse(name);
            assertEquals(name, c.getName());
            assertTrue(c.getArgs().isEmpty());
        }
    }

    @Test
    void lowercaseCommandWorks() throws Exception {
        Command c = parser.parse("login giorgi 1234");
        assertEquals("LOGIN", c.getName());
    }

    @Test
    void msgKeepsSpacesInText() throws Exception {
        Command c = parser.parse("MSG hello everyone");
        assertEquals("MSG", c.getName());
        assertEquals(List.of("hello everyone"), c.getArgs());
    }

    @Test
    void wKeepsSpacesInText() throws Exception {
        Command c = parser.parse("W nino see you");
        assertEquals("W", c.getName());
        assertEquals(List.of("nino", "see you"), c.getArgs());
    }

    @Test
    void emptyLineThrows() {
        InvalidCommandException e = assertThrows(InvalidCommandException.class,
                () -> parser.parse(""));
        assertEquals("Empty command", e.getMessage());
    }

    @Test
    void unknownCommandThrows() {
        InvalidCommandException e = assertThrows(InvalidCommandException.class,
                () -> parser.parse("HELLO"));
        assertEquals("Unknown command: HELLO", e.getMessage());
    }

    @Test
    void tooFewArgumentsThrows() {
        InvalidCommandException e = assertThrows(InvalidCommandException.class,
                () -> parser.parse("LOGIN giorgi"));
        assertEquals("Usage: LOGIN <username> <password>", e.getMessage());
    }

    @Test
    void tooManyArgumentsThrows() {
        assertThrows(InvalidCommandException.class, () -> parser.parse("LOGIN giorgi 1234 extra"));
        assertThrows(InvalidCommandException.class, () -> parser.parse("QUIT now"));
    }
}