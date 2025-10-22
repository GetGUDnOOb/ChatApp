package com.chatapp.server;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;

public class ClientHandler implements Runnable {

    private Socket clientSocket;
    private Server server;
    private PrintWriter out;
    private BufferedReader in;
    private String username;

    public ClientHandler(Socket socket, Server server) {
        this.clientSocket = socket;
        this.server = server;
        try {
            this.out = new PrintWriter(clientSocket.getOutputStream(), true);
            this.in = new BufferedReader(new InputStreamReader(clientSocket.getInputStream()));
        } catch (IOException e) {
            System.err.println("Error setting up streams for client: " + e.getMessage());
        }
    }

    @Override
    public void run() {
        try {
            // First message from a client is their username
            out.println("Enter your username:");
            this.username = in.readLine();
            if (this.username == null) {
                throw new IOException("Client disconnected before sending username.");
            }
            System.out.println(username + " has joined.");
            server.broadcastMessage(username + " has joined the chat.", this);

            String clientMessage;

            // Main loop: read messages from the client and broadcast them
            while ((clientMessage = in.readLine()) != null) {
                String broadcastMessage = username + ": " + clientMessage;
                System.out.println("Broadcasting: " + broadcastMessage);
                server.broadcastMessage(broadcastMessage, this);
            }

            // ********* THIS IS THE CORRECTED BLOCK *********
            // We catch 'Exception' (which includes IOException and all others)
            // to ensure any error with this one client doesn't go uncaught.
        } catch (Exception e) {
            if (username != null) {
                System.out.println("Client " + username + " connection error: " + e.getMessage());
            } else {
                System.out.println("Client connection error (no username): " + e.getMessage());
            }
            // ********* END OF CORRECTION *********
        } finally {
            // When the loop breaks (client disconnects), clean up.
            if (username != null) {
                server.broadcastMessage(username + " has left the chat.", this);
            }
            server.removeClient(this);
            try {
                if (in != null) in.close();
                if (out != null) out.close();
                if (clientSocket != null) clientSocket.close();
            } catch (IOException e) {
                System.err.println("Error closing client resources: " + e.getMessage());
            }
        }
    }

    /**
     * Sends a message directly to this client.
     * @param message The message to send.
     */
    public void sendMessage(String message) {
        if (out != null) {
            out.println(message);
            // We can also check for errors here, which is good practice
            if (out.checkError()) {
                System.err.println("Error sending message to " + username);
            }
        }
    }

    public String getUsername() {
        return username;
    }
}