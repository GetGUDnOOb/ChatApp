package com.chatapp.client;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.net.UnknownHostException;

public class Client {

    private static final String SERVER_ADDRESS = "localhost";
    private static final int SERVER_PORT = 5000;

    // GUI Components
    private JFrame frame = new JFrame("ChatApp");
    private JTextArea messageArea = new JTextArea(20, 50);
    private JTextField textField = new JTextField(40);
    private JButton sendButton = new JButton("Send");

    // --- CHANGED AREA 1: Network I/O are now class fields ---
    // This allows them to "live" outside the startChat() method.
    private Socket socket;
    private BufferedReader in;
    private PrintWriter out;
    private String username;
    // --- End of CHANGED AREA 1 ---

    public Client() {
        // --- Setup the GUI ---
        messageArea.setEditable(false);
        messageArea.setLineWrap(true);
        messageArea.setWrapStyleWord(true);
        frame.add(new JScrollPane(messageArea), BorderLayout.CENTER);

        JPanel inputPanel = new JPanel();
        inputPanel.setLayout(new BorderLayout());
        inputPanel.add(textField, BorderLayout.CENTER);
        inputPanel.add(sendButton, BorderLayout.EAST);
        frame.add(inputPanel, BorderLayout.SOUTH);

        // --- Add Action Listeners ---
        sendButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                sendMessage();
            }
        });

        textField.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                sendMessage();
            }
        });

        // --- Finalize Frame ---
        // We add a window listener to gracefully close the socket
        // when the user clicks the 'X' button.
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.addWindowListener(new java.awt.event.WindowAdapter() {
            @Override
            public void windowClosing(java.awt.event.WindowEvent windowEvent) {
                try {
                    if (out != null) out.close();
                    if (in != null) in.close();
                    if (socket != null) socket.close();
                } catch (IOException e) {
                    System.err.println("Error closing resources: " + e.getMessage());
                }
            }
        });

        frame.pack();
        frame.setLocationRelativeTo(null);
    }

    // --- CHANGED AREA 2: Rewritten startChat() method ---
    /**
     * Connects to the server and starts the message-listening thread.
     */
    private void startChat() {
        try {
            // We NO LONGER use try-with-resources.
            // We initialize the class fields instead.
            this.socket = new Socket(SERVER_ADDRESS, SERVER_PORT);
            this.in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            this.out = new PrintWriter(socket.getOutputStream(), true);

            // --- Start a new thread for listening to server messages ---
            Thread listenerThread = new Thread(new Runnable() {
                @Override
                public void run() {
                    try {
                        String serverMessage;
                        while ((serverMessage = in.readLine()) != null) {
                            final String message = serverMessage;
                            SwingUtilities.invokeLater(new Runnable() {
                                @Override
                                public void run() {
                                    messageArea.append(message + "\n");
                                    messageArea.setCaretPosition(messageArea.getDocument().getLength());
                                }
                            });
                        }
                    } catch (IOException e) {
                        SwingUtilities.invokeLater(() -> {
                            messageArea.append("Disconnected from server.\n");
                            textField.setEnabled(false);
                            sendButton.setEnabled(false);
                        });
                    }
                }
            });
            listenerThread.start();
            // --- End of listener thread ---

            // --- Username Logic (unchanged from last fix) ---
            String serverPrompt = in.readLine();
            if (serverPrompt == null) {
                throw new IOException("Disconnected before username prompt.");
            }

            this.username = JOptionPane.showInputDialog(
                    frame,
                    serverPrompt,
                    "Username",
                    JOptionPane.PLAIN_MESSAGE
            );

            if (this.username == null || this.username.trim().isEmpty()) {
                System.exit(0);
            }

            out.println(this.username);
            frame.setTitle("ChatApp - " + this.username);
            frame.setVisible(true);

        } catch (UnknownHostException e) {
            JOptionPane.showMessageDialog(null, "Server not found: " + e.getMessage(), "Connection Error", JOptionPane.ERROR_MESSAGE);
            System.exit(1);
        } catch (IOException e) {
            JOptionPane.showMessageDialog(null, "Connection error: " + e.getMessage(), "Connection Error", JOptionPane.ERROR_MESSAGE);
            System.exit(1);
        }
        // The method now ends, but since the socket is a class field,
        // it STAYS OPEN. This is the correct behavior.
    }
    // --- End of CHANGED AREA 2 ---

    // --- CHANGED AREA 3: Robust sendMessage() ---
    /**
     * Gets text from the text field and sends it to the server.
     */
    private void sendMessage() {
        String message = textField.getText();
        // Check if 'out' is initialized and message is not empty
        if (out != null && !message.trim().isEmpty()) {
            out.println(message);
            textField.setText("");
        }
    }
    // --- End of CHANGED AREA 3 ---

    public static void main(String[] args) {
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                Client client = new Client();
                client.startChat();
            }
        });
    }
}