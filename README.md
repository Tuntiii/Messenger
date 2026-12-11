# Messenger

A console-based multi-client chat server and client built in Java with TCP sockets, threads, JDBC, MySQL, and JUnit 5.

## How to Run

1. **Set up the database:** Run `sql/schema.sql` in MySQL to create the `messenger` and `messenger_test` databases (with the default `general` room).
2. **Start the server:** Run `messenger.server.ChatServer` (listens on `localhost:5000`).
3. **Start clients:** Enable multiple instances for `messenger.client.ChatClient` in your IDE and launch one client window per user.
4. **Run tests:** Execute `mvn test`.

## Commands

- `REGISTER <username> <password>` — Create an account (before login).
- `LOGIN <username> <password>` — Log in and enter `general` (before login).
- `MSG <text>` — Send a message to everyone in your current room.
- `HISTORY` — Show up to the last 20 messages in your current room (oldest first).
- `USERS` — List online users across all rooms (`A -> Z`) with their current room.
- `JOIN <room>` — Switch to a room (lowercased; creates it if new) and view its recent history.
- `ROOMS` — List all existing rooms (`A -> Z`).
- `W <username> <text>` — Send a private message to an online user.
- `QUIT` — Disconnect cleanly.

## Screenshots

![Server and clients session](docs/screenshot-1.png)
Server running and multiple clients registering/logging in.

![Rooms and messaging session](docs/screenshot-2.png)
Room switching (`JOIN`), room/user listings (`ROOMS`, `USERS`), and room/private messaging.