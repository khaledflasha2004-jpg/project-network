import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import javax.swing.BorderFactory;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.plaf.ColorUIResource;

public class Server {

    private static final int SERVER_PORT = 20211;
    // Using a thread-safe set instead of synchronized list
    private static final Set<ClientHandler> activeClients = ConcurrentHashMap.newKeySet();
    private static final ExecutorService threadPool = Executors.newCachedThreadPool();
    private static int connectionCount = 0;
    
    // GUI Components
    private static JTextArea logArea;
    private static JLabel statusLabel;
    private static JFrame frame;

    // Theme Colors
    private static final Color BG_COLOR = new Color(30, 30, 46);
    private static final Color PANEL_BG = new Color(24, 24, 37);
    private static final Color TEXT_COLOR = new Color(166, 227, 161); // Greenish for logs
    private static final Color STATUS_TEXT = new Color(205, 214, 244);

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> initializeGUI());

        // Start server logic in a new thread
        new Thread(() -> startServer()).start();
    }
    
    private static void initializeGUI() {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception e) {
            // Ignore
        }

        frame = new JFrame("Chat Server Administrator");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setSize(600, 450);
        frame.setLayout(new BorderLayout());
        frame.getContentPane().setBackground(PANEL_BG);

        // Top Header
        JPanel headerPanel = new JPanel(new BorderLayout());
        headerPanel.setBackground(PANEL_BG);
        headerPanel.setBorder(BorderFactory.createEmptyBorder(15, 20, 15, 20));
        
        JLabel titleLabel = new JLabel("Server Logs");
        titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 18));
        titleLabel.setForeground(STATUS_TEXT);
        headerPanel.add(titleLabel, BorderLayout.WEST);
        
        statusLabel = new JLabel("Status: Starting server...");
        statusLabel.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        statusLabel.setForeground(STATUS_TEXT);
        headerPanel.add(statusLabel, BorderLayout.EAST);
        
        frame.add(headerPanel, BorderLayout.NORTH);

        // Log Area
        logArea = new JTextArea();
        logArea.setEditable(false);
        logArea.setFont(new Font("Consolas", Font.PLAIN, 14));
        logArea.setBackground(BG_COLOR);
       logArea.setForeground(TEXT_COLOR);
        logArea.setMargin(new java.awt.Insets(10, 10, 10, 10));
        logArea.setCaretColor(BG_COLOR); // Hide caret
        
        JScrollPane scrollPane = new JScrollPane(logArea);
        scrollPane.setBorder(BorderFactory.createEmptyBorder());
        scrollPane.getViewport().setBackground(BG_COLOR);
        
        JPanel centerPanel = new JPanel(new BorderLayout());
        centerPanel.setBackground(PANEL_BG);
        centerPanel.setBorder(BorderFactory.createEmptyBorder(0, 20, 20, 20));
        centerPanel.add(scrollPane, BorderLayout.CENTER);
        
        frame.add(centerPanel, BorderLayout.CENTER);
        
        frame.setLocationRelativeTo(null); // Center on screen
        frame.setVisible(true);
    }
    
    private static void startServer() {
        printLog(">>> Starting Chat Server on Port: " + SERVER_PORT + " <<<");
        
        try (ServerSocket serverSocket = new ServerSocket(SERVER_PORT)) {
            printLog(">>> Server is up and listening for incoming connections...");
            updateStatus("Listening on port " + SERVER_PORT);
            
            while (true) {
                Socket clientSocket = serverSocket.accept();
                connectionCount++;
                String clientIdentifier = "User#" + connectionCount;
                
                printLog("Connection established: " + clientIdentifier + " @ " + clientSocket.getInetAddress());
                
                ClientHandler clientWorker = new ClientHandler(clientSocket, clientIdentifier);
                activeClients.add(clientWorker);
                threadPool.execute(clientWorker);
                updateStatus("Active Users: " + activeClients.size());
            }
        } catch (IOException ex) {
            printLog("Server Exception: " + ex.getMessage());
            updateStatus("Server Error");
        }
    }

    public static void disseminateMessage(String msg) {
        printLog(msg); 
        for (ClientHandler client : activeClients) {
            client.sendMessage(msg);
        }
    }

    public static void dropClient(ClientHandler clientWorker) {
        activeClients.remove(clientWorker);
        printLog("Total active users: " + activeClients.size());
        updateStatus("Active Users: " + activeClients.size());
    }

    public static String getCurrentTime() {
        return LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss"));
    }

    public static void printLog(String info) {
        String formattedLog = "[SYS-" + getCurrentTime() + "] " + info + "\n";
        System.out.print(formattedLog); // Keep console logging as fallback
        
        // Update GUI safely
        if (logArea != null) {
            SwingUtilities.invokeLater(() -> {
                logArea.append(formattedLog);
                logArea.setCaretPosition(logArea.getDocument().getLength());
            });
        }
    }
    
    private static void updateStatus(String status) {
        if (statusLabel != null) {
            SwingUtilities.invokeLater(() -> statusLabel.setText("Status: " + status));
        }
    }
}
