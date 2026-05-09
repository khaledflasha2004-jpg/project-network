import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;

public class ClientHandler implements Runnable {

    private final Socket clientSocket;
    private final String userId;
    private PrintWriter writer;
    private BufferedReader reader;

    public ClientHandler(Socket socket, String id) {
        this.clientSocket = socket;
        this.userId = id;
    }

    @Override
    public void run() {
        try {
            writer = new PrintWriter(clientSocket.getOutputStream(), true);
            reader = new BufferedReader(new InputStreamReader(clientSocket.getInputStream()));

            sendMessage("*** Connection Successful ***");
            sendMessage("*** Your identifier is: " + userId + " ***");
            sendMessage("*** Type 'quit' to disconnect. ***");

            Server.disseminateMessage("-> [" + Server.getCurrentTime() + "] " + userId + " has entered the room.");

            String incomingMsg;
            while ((incomingMsg = reader.readLine()) != null) {
                if ("quit".equalsIgnoreCase(incomingMsg.trim())) {
                    break;
                }
                Server.disseminateMessage("[" + Server.getCurrentTime() + "] " + userId + " : " + incomingMsg);
            }
        } catch (IOException ex) {
            Server.printLog("Error handling " + userId + ": " + ex.getMessage());
        } finally {
            terminateConnection();
        }
    }

    public void sendMessage(String content) {
        if (writer != null) {
            writer.println(content);
        }
    }

    private void terminateConnection() {
        try { 
            if (clientSocket != null && !clientSocket.isClosed()) {
                clientSocket.close(); 
            }
        } catch (IOException ignored) {}
        
        Server.dropClient(this);
        Server.disseminateMessage("<- [" + Server.getCurrentTime() + "] " + userId + " has left the room.");
        Server.printLog(userId + " disconnected.");
    }
}