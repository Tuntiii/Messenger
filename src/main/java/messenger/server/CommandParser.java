package messenger.server;

import messenger.exception.InvalidCommandException;

import java.util.ArrayList;
import java.util.List;

public class CommandParser {

    public Command parse(String line) throws InvalidCommandException{
        if (line == null || line.trim().isEmpty()) {
            throw new InvalidCommandException("Empty command");
        }

        String[] parts = line.trim().split("\\s+", 2);
        String name = parts[0].toUpperCase();

        String rest = "";
        if (parts.length > 1) {
            rest = parts[1];
        }


        List<String> args = new ArrayList<>();

        if (name.equals("REGISTER") || name.equals("LOGIN")) {
            if (rest.isEmpty()) {
                throw new InvalidCommandException("Usage: " + name + " <username> <password>");
            }
            String[] words = rest.split("\\s+");
            if (words.length != 2) {
                throw new InvalidCommandException("Usage: " + name + " <username> <password>");
            }
            args.add(words[0]);
            args.add(words[1]);

        } else if (name.equals("MSG")) {
            if (rest.isEmpty()) {
                throw new InvalidCommandException("Usage: MSG <text>");
            }
            args.add(rest);

        } else if (name.equals("JOIN")) {
            if (rest.isEmpty()) {
                throw new InvalidCommandException("Usage: JOIN <room>");
            }
            String[] words = rest.split("\\s+");
            if (words.length != 1) {
                throw new InvalidCommandException("Usage: JOIN <room>");
            }
            args.add(words[0]);

        } else if (name.equals("W")) {
            if (rest.isEmpty()) {
                throw new InvalidCommandException("Usage: W <username> <text>");
            }
            String[] words = rest.split("\\s+", 2);
            if (words.length != 2) {
                throw new InvalidCommandException("Usage: W <username> <text>");
            }
            args.add(words[0]);
            args.add(words[1]);

        } else if (name.equals("HISTORY") || name.equals("USERS")
                || name.equals("QUIT") || name.equals("ROOMS")) {
            if (!rest.isEmpty()) {
                throw new InvalidCommandException("Usage: " + name);
            }

        } else {
            throw new InvalidCommandException("Unknown command: " + name);
        }

        return new Command(name, args);
    }
}
