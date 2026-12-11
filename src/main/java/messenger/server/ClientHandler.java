package messenger.server;

import messenger.db.MessageDao;
import messenger.db.RoomDao;
import messenger.db.UserDao;
import messenger.exception.InvalidCommandException;
import messenger.exception.UsernameTakenException;
import messenger.model.Message;
import messenger.model.Room;
import messenger.model.User;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.sql.SQLException;
import java.util.List;

public class ClientHandler implements Runnable, Recipient {
    private Socket socket;
    private BufferedReader in;
    private PrintWriter out;
    private ChatService chat;
    private UserDao users;
    private RoomDao rooms;
    private MessageDao messages;
    private CommandParser parser = new CommandParser();

    private volatile User user;
    private volatile Room currentRoom;

    public ClientHandler(Socket socket, ChatService chat, UserDao users,
                         RoomDao rooms, MessageDao messages) throws IOException {
        this.socket = socket;
        this.chat = chat;
        this.users = users;
        this.rooms = rooms;
        this.messages = messages;
        this.in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
        this.out = new PrintWriter(socket.getOutputStream(), true);
    }

    @Override
    public void run() {
        try {
            String line;
            while ((line = in.readLine()) != null) {
                if (line.trim().isEmpty()) {
                    continue;
                }
                try {
                    Command c = parser.parse(line);
                    String name = c.getName();

                    if (user == null && !name.equals("REGISTER")
                            && !name.equals("LOGIN") && !name.equals("QUIT")) {
                        send("ERROR Please log in first");
                        continue;
                    }

                    if (name.equals("REGISTER")) {
                        handleRegister(c);
                    } else if (name.equals("LOGIN")) {
                        handleLogin(c);
                    } else if (name.equals("MSG")) {
                        handleMsg(c);
                    } else if (name.equals("HISTORY")) {
                        handleHistory(c);
                    } else if (name.equals("USERS")) {
                        handleUsers(c);
                    } else if (name.equals("ROOMS")) {
                        handleRooms(c);
                    } else if (name.equals("JOIN")) {
                        handleJoin(c);
                    } else if (name.equals("W")) {
                        handleWhisper(c);
                    } else if (name.equals("QUIT")) {
                        handleQuit(c);
                        break;
                    }
                    else {
                        send("ERROR Not available yet");
                    }
                } catch (InvalidCommandException e) {
                    send("ERROR " + e.getMessage());
                } catch (SQLException e) {
                    send("ERROR Database error");
                }
            }
        } catch (IOException e) {
        } finally {
            logout();
            try {
                socket.close();
            } catch (IOException e) {
            }
        }
    }

    @Override
    public void send(String line) {
        out.println(line);
    }

    @Override
    public String getUsername() {
        if (user == null) {
            return null;
        }
        return user.getUsername();
    }

    @Override
    public String getCurrentRoom() {
        if (currentRoom == null) {
            return null;
        }
        return currentRoom.getName();
    }

    private void handleRegister(Command c) throws SQLException {
        if (user != null) {
            send("ERROR You are already logged in");
            return;
        }
        String username = c.getArg(0);
        String password = c.getArg(1);

        if (!username.matches("[A-Za-z0-9_]{3,30}")) {
            send("ERROR Username must be 3-30 characters");
            return;
        }
        if (password.length() < 4) {
            send("ERROR Password must be at least 4 characters");
            return;
        }
        try {
            users.register(username, password);
            send("OK Registered. Please log in.");
        } catch (UsernameTakenException e) {
            send("ERROR " + e.getMessage());
        }
    }

    private void handleLogin(Command c) throws SQLException {
        if (user != null) {
            send("ERROR You are already logged in");
            return;
        }
        User found = users.checkLogin(c.getArg(0), c.getArg(1));
        if (found == null) {
            send("ERROR Wrong username or password");
            return;
        }

        user = found;
        currentRoom = rooms.findOrCreate("general");

        if (!chat.addOnline(this)) {
            String name = user.getUsername();
            user = null;
            currentRoom = null;
            send("ERROR " + name + " is already logged in");
            return;
        }

        send("OK Welcome " + user.getUsername() + "! You are in " + currentRoom.getName()
                + ". " + chat.countInRoom(currentRoom.getName()) + " online here.");
        sendLastMessages();
        chat.broadcastToRoom(currentRoom.getName(),
                "INFO " + user.getUsername() + " joined " + currentRoom.getName(),
                user.getUsername());
    }

    private void handleMsg(Command c) throws SQLException {
        String text = c.getArg(0);
        if (text.length() > 500) {
            send("ERROR Message is too long (max 500)");
            return;
        }
        Message saved = messages.saveRoomMessage(user.getId(), currentRoom.getId(), text);
        chat.broadcastToRoom(currentRoom.getName(), "MSG " + saved.format(), null);
    }

    private void handleHistory(Command c) throws SQLException {
        List<Message> last = messages.findLastInRoom(currentRoom.getId(), 20);
        if (last.isEmpty()) {
            send("INFO No messages yet");
        } else {
            sendLastMessages();
        }
    }

    private void handleUsers(Command c) {
        send("OK Online: " + String.join(", ", chat.onlineUsers()));
    }

    private void handleQuit(Command c) {
        send("OK Bye!");
    }

    private void handleJoin(Command c) throws SQLException {
        String targetName = c.getArg(0).toLowerCase();
        if (!targetName.matches("[a-z0-9-]{2,30}")){
            send("ERROR Room name must be 2-30 characters");
            return;
        }

        if(currentRoom.getName().equals(targetName)){
            send("ERROR You are already in " + targetName);
            return;
        }

        Room newRoom = rooms.findOrCreate(targetName);
        String oldRoomName=currentRoom.getName();
        String username=user.getUsername();

        chat.broadcastToRoom(oldRoomName, "INFO " + username + " left " + oldRoomName, username);
        currentRoom = newRoom;
    }

    private void handleRooms(Command c) throws SQLException {
        List <Room> allRooms=rooms.findAll();
        StringBuilder sb = new StringBuilder();
        for(Room room : allRooms) {
            sb.append(room.getName()).append(", ");
        }
        if (sb.length() >= 2) {
            sb.setLength(sb.length() - 2);
        }
        send("OK Rooms: " + sb);
    }

    private void handleWhisper(Command c) throws SQLException {
        String targetUsername = c.getArg(0);
        String text = c.getArg(1);

        if(targetUsername.equals(user.getUsername())){
            send("ERROR You cannot message yourself");
            return;
        }

        User targetUser=users.findByUsername(targetUsername);
        if(targetUser==null){
            send("ERROR User " + targetUsername + " not found");
            return;
        }

        if(!chat.isOnline(targetUsername)){
            send("ERROR " + targetUsername + " is not online" );
            return;
        }

        if(text.length() > 500){
            send("ERROR Message is too long (max 500)");
            return;
        }

        Message saved=messages.savePrivateMessage(user.getId(), targetUser.getId(), text);
        chat.sendPrivate(targetUsername, "PRIVATE " + saved.format());
        send("OK Sent to " + targetUsername);
    }
    
    private void sendLastMessages() throws SQLException {
        for (Message m : messages.findLastInRoom(currentRoom.getId(), 20)) {
            send("MSG " + m.format());
        }
    }

    private void logout() {
        if (user == null) {
            return;
        }
        String name = user.getUsername();
        String room = currentRoom.getName();
        chat.removeOnline(name);
        user = null;
        currentRoom = null;
        chat.broadcastToRoom(room, "INFO " + name + " left " + room, null);
    }
}