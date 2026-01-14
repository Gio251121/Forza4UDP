import java.net.*;
import java.util.*;

public class F4UDPServer {

    private static class Player {
        InetAddress address;
        int port;
        String name;
        char symbol;
        int lastSeq = -1;
    }

    private final int rows, cols;
    private final char[][] grid;
    private final Player[] players = new Player[2];
    private int connected = 0;
    private int currentTurn = 0;
    private int globalSeq = 0;
    private String lastState = "";

    public F4UDPServer(int r, int c, char s1, char s2) {
        rows = r;
        cols = c;
        grid = new char[r][c];
        for (char[] row : grid) Arrays.fill(row, '.');

        players[0] = new Player();
        players[0].symbol = s1;
        players[1] = new Player();
        players[1].symbol = s2;
    }

    public void start(int port) throws Exception {
        DatagramSocket socket = new DatagramSocket(port);
        System.out.println("F4UDPServer avviato sulla porta " + port);

        byte[] buffer = new byte[4096];

        while (true) {
            DatagramPacket packet = new DatagramPacket(buffer, buffer.length);
            socket.receive(packet);

            String msg = new String(packet.getData(), 0, packet.getLength()).trim();
            String[] p = msg.split(" ");

            switch (p[0]) {
                case "JOIN":
                    handleJoin(p, packet, socket);
                    break;
                case "MOVE":
                    handleMove(p, socket);
                    break;
                case "RESYNC":
                    send(packet.getAddress(), packet.getPort(), lastState, socket);
                    break;
            }
        }
    }

    private void handleJoin(String[] p, DatagramPacket pkt, DatagramSocket s) throws Exception {
        if (connected >= 2) return;

        Player pl = players[connected];
        pl.name = p[1];
        pl.address = pkt.getAddress();
        pl.port = pkt.getPort();

        String welcome = "WELCOME " + connected + " " + pl.symbol + " " + rows + " " + cols + " " + currentTurn;
        send(pl.address, pl.port, welcome, s);

        System.out.println("Giocatore " + pl.name + " connesso come ID " + connected);
        connected++;

        if (connected == 2) {
            broadcastState("RUNNING", s);
        }
    }

    private void handleMove(String[] p, DatagramSocket s) throws Exception {
        int id = Integer.parseInt(p[1]);
        int seq = Integer.parseInt(p[2]);
        int col = Integer.parseInt(p[3]);

        Player pl = players[id];

        if (id != currentTurn || seq <= pl.lastSeq) return;
        pl.lastSeq = seq;

        int row = drop(col, pl.symbol);
        if (row == -1) return;

        String status = "RUNNING";
        if (checkWin(row, col, pl.symbol)) status = "WIN_" + id;
        else if (isFull()) status = "DRAW";
        else currentTurn = 1 - currentTurn;

        broadcastState(status, s);
    }

    private void broadcastState(String status, DatagramSocket s) throws Exception {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < rows; i++) {
            sb.append(new String(grid[i]));
            if (i < rows - 1) sb.append(";");
        }

        lastState = "STATE " + globalSeq++ + " " + currentTurn + " " + status + " " + sb;
        for (Player p : players)
            send(p.address, p.port, lastState, s);
    }

    private int drop(int col, char sym) {
        if (col < 0 || col >= cols) return -1;
        for (int r = rows - 1; r >= 0; r--) {
            if (grid[r][col] == '.') {
                grid[r][col] = sym;
                return r;
            }
        }
        return -1;
    }

    private boolean checkWin(int r, int c, char s) {
        int count = 0;
        for (int i = 0; i < cols; i++) {
            count = (grid[r][i] == s) ? count + 1 : 0;
            if (count == 4) return true;
        }
        count = 0;
        for (int i = 0; i < rows; i++) {
            count = (grid[i][c] == s) ? count + 1 : 0;
            if (count == 4) return true;
        }
        return false;
    }

    private boolean isFull() {
        for (int c = 0; c < cols; c++)
            if (grid[0][c] == '.') return false;
        return true;
    }

    private void send(InetAddress a, int p, String m, DatagramSocket s) throws Exception {
        byte[] b = m.getBytes();
        s.send(new DatagramPacket(b, b.length, a, p));
    }

    public static void main(String[] args) throws Exception {
        if (args.length != 5) {
            System.out.println("Uso: F4UDPServer righe colonne s1 s2 porta");
            return;
        }
        new F4UDPServer(
                Integer.parseInt(args[0]),
                Integer.parseInt(args[1]),
                args[2].charAt(0),
                args[3].charAt(0)
        ).start(Integer.parseInt(args[4]));
    }
}
