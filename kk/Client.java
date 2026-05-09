import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Insets;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;

public class Client {

    private static final String SERVER_ADDRESS = "127.0.0.1";
    private static final int SERVER_PORT = 20211;

    // Theme Colors
    private static final Color BG_COLOR = new Color(30, 30, 46);
    private static final Color PANEL_BG = new Color(24, 24, 37);
    private static final Color TEXT_COLOR = new Color(205, 214, 244);
    private static final Color ACCENT_COLOR = new Color(137, 180, 250);
    private static final Color ACCENT_HOVER = new Color(116, 155, 230);
    private static final Color INPUT_BG = new Color(49, 50, 68);

    // GUI Components
    private JFrame frame;
    private JTextArea chatArea;
    private JTextField inputField;
    private JButton sendButton;

    // Network Components
    private Socket connection;
    private PrintWriter outputStream;
    private BufferedReader inputStream;

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            Client client = new Client();
            client.initializeGUI();
            client.connectToServer();
        });
    }

    private void initializeGUI() {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception e) {
            // Ignore
        }

        frame = new JFrame("Modern Chat Client");
        frame.setSize(600, 700);
        frame.setLayout(new BorderLayout());
        frame.getContentPane().setBackground(PANEL_BG);

        // Header
        JPanel headerPanel = new JPanel(new BorderLayout());
        headerPanel.setBackground(PANEL_BG);
        headerPanel.setBorder(BorderFactory.createEmptyBorder(20, 25, 20, 25));
        
        JLabel titleLabel = new JLabel("Global Chat Room");
        titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 22));
        titleLabel.setForeground(TEXT_COLOR);
        headerPanel.add(titleLabel, BorderLayout.WEST);
        
        JLabel statusLabel = new JLabel("Connecting...");
        statusLabel.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        statusLabel.setForeground(new Color(166, 227, 161)); // Greenish
        headerPanel.add(statusLabel, BorderLayout.EAST);
        
        frame.add(headerPanel, BorderLayout.NORTH);

        // Chat Area
        chatArea = new JTextArea();
        chatArea.setEditable(false);
        chatArea.setFont(new Font("Segoe UI", Font.PLAIN, 15));
        chatArea.setLineWrap(true);
        chatArea.setWrapStyleWord(true);
        chatArea.setBackground(BG_COLOR);
        chatArea.setForeground(TEXT_COLOR);
        chatArea.setMargin(new Insets(15, 15, 15, 15));
        chatArea.setCaretColor(BG_COLOR); // Hide caret
        
        JScrollPane scrollPane = new JScrollPane(chatArea);
        scrollPane.setBorder(BorderFactory.createEmptyBorder());
        scrollPane.getViewport().setBackground(BG_COLOR);
        
        JPanel centerPanel = new JPanel(new BorderLayout());
        centerPanel.setBackground(PANEL_BG);
        centerPanel.setBorder(BorderFactory.createEmptyBorder(0, 25, 10, 25));
        centerPanel.add(scrollPane, BorderLayout.CENTER);
        
        frame.add(centerPanel, BorderLayout.CENTER);

        // Bottom Input Area
        JPanel bottomPanel = new JPanel(new BorderLayout(15, 0));
        bottomPanel.setBackground(PANEL_BG);
        bottomPanel.setBorder(BorderFactory.createEmptyBorder(10, 25, 25, 25));
        
        inputField = new JTextField();
        inputField.setFont(new Font("Segoe UI", Font.PLAIN, 15));
        inputField.setBackground(INPUT_BG);
        inputField.setForeground(TEXT_COLOR);
        inputField.setCaretColor(TEXT_COLOR);
        inputField.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(INPUT_BG, 2, true),
            BorderFactory.createEmptyBorder(10, 15, 10, 15)
        ));
        bottomPanel.add(inputField, BorderLayout.CENTER);
        
        sendButton = new JButton("Send");
        sendButton.setFont(new Font("Segoe UI", Font.BOLD, 15));
        sendButton.setBackground(ACCENT_COLOR);
        sendButton.setForeground(new Color(17, 17, 27)); // Very dark text
        sendButton.setFocusPainted(false);
        sendButton.setBorder(BorderFactory.createEmptyBorder(10, 25, 10, 25));
        sendButton.setCursor(new Cursor(Cursor.HAND_CURSOR));
        
        // Hover effect
        sendButton.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                sendButton.setBackground(ACCENT_HOVER);
            }
            @Override
            public void mouseExited(MouseEvent e) {
                sendButton.setBackground(ACCENT_COLOR);
            }
        });
        
        bottomPanel.add(sendButton, BorderLayout.EAST);
        
        frame.add(bottomPanel, BorderLayout.SOUTH);

        // Event Listeners
        ActionListener sendAction = new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                sendMessage();
            }
        };
        sendButton.addActionListener(sendAction);
        inputField.addActionListener(sendAction);

        frame.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                disconnect();
                System.exit(0);
            }
        });

        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
    }

    private void connectToServer() {
        new Thread(() -> {
            try {
                appendMessage("--- Starting Chat Client ---");
                connection = new Socket(SERVER_ADDRESS, SERVER_PORT);
                outputStream = new PrintWriter(connection.getOutputStream(), true);
                inputStream = new BufferedReader(new InputStreamReader(connection.getInputStream()));

                appendMessage("Successfully connected to " + SERVER_ADDRESS + ":" + SERVER_PORT);
                appendMessage("Start typing your messages...\n");

                String serverMsg;
                while ((serverMsg = inputStream.readLine()) != null) {
                    appendMessage(serverMsg);
                }
            } catch (IOException ex) {
                appendMessage("\n--- Disconnected from the server ---");
                appendMessage("Connection Error: " + ex.getMessage());
                appendMessage("Please ensure the Server is running on port " + SERVER_PORT);
            } finally {
                disconnect();
            }
        }).start();
    }

    private void sendMessage() {
        String userText = inputField.getText();
        if (userText != null && !userText.trim().isEmpty()) {
            if ("quit".equalsIgnoreCase(userText.trim())) {
                if (outputStream != null) {
                    outputStream.println("quit");
                }
                appendMessage("Exiting the chat application...");
                disconnect();
                System.exit(0);
            } else {
                if (outputStream != null) {
                    outputStream.println(userText);
                }
            }
            inputField.setText("");
        }
    }

    private void appendMessage(String message) {
        SwingUtilities.invokeLater(() -> {
            chatArea.append(message + "\n");
            chatArea.setCaretPosition(chatArea.getDocument().getLength());
        });
    }

    private void disconnect() {
        try {
            if (outputStream != null) {
                outputStream.close();
            }
            if (inputStream != null) {
                inputStream.close();
            }
            if (connection != null && !connection.isClosed()) {
                connection.close();
            }
        } catch (IOException e) {
            // Ignore
        }
    }
}