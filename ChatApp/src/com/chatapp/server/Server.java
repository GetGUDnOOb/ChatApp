package com.chatapp.server;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public class Server {

    private static final int PORT = 5000;
    private List<ClientHandler> clients = new CopyOnWriteArrayList<>();

    public static void main(String[] args) {
        new Server().startServer();
    }

    public void startServer() {
        System.out.println("Chat Server started on port: " + PORT);
        try (ServerSocket serverSocket = new ServerSocket(PORT)) {
            while (true) {
                try {
                    Socket clientSocket = serverSocket.accept();
                    System.out.println("New client connected: " + clientSocket.getInetAddress().getHostAddress());

                    ClientHandler clientHandler = new ClientHandler(clientSocket, this);
                    clients.add(clientHandler);
                    new Thread(clientHandler).start();

                } catch (IOException e) {
                    System.err.println("Error accepting client connection: " + e.getMessage());
                }
            }
        } catch (IOException e) {
            System.err.println("Could not start server on port " + PORT + ": " + e.getMessage());
        }
    }

    /**
     * Broadcasts a message to all connected clients.
     * @param message The message to broadcast.
     * @param sender The ClientHandler of the client who sent the message (we no longer use this).
     */
    // --- THIS IS THE CORRECTED METHOD ---
    public void broadcastMessage(String message, ClientHandler sender) {
        // We removed the "if (client != sender)" check.
        // Now it sends to *all* clients, including the sender.
        for (ClientHandler client : clients) {
            client.sendMessage(message);
        }
    }
    // --- END OF CORRECTION ---

    /**
     * Removes a client from the list, typically when they disconnect.
     * @param clientHandler The ClientHandler to remove.
     */
    public void removeClient(ClientHandler clientHandler) {
        clients.remove(clientHandler);
        System.out.println("Client disconnected: " + clientHandler.getUsername());
    }
}